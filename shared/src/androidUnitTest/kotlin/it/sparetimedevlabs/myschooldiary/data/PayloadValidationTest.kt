package it.sparetimedevlabs.myschooldiary.data

import android.content.Context
import it.sparetimedevlabs.myschooldiary.data.diario.RigaOrario
import it.sparetimedevlabs.myschooldiary.data.diario.RigaStatoFatto
import it.sparetimedevlabs.myschooldiary.model.ProfiloMateria
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class PayloadValidationTest {

    private var tempDir: File? = null
    private var db: DiarioDatabase? = null

    @AfterTest
    fun tearDown() {
        db?.close()
        tempDir?.deleteRecursively()
    }

    @Test
    fun testEsportaImportaRejectsMalformedJson() {
        val malformed = "{ questo non e un json valido "
        val errori = EsportaImporta.valida(malformed)
        assertTrue(errori.isNotEmpty())
        assertTrue(errori.any { it.contains("JSON non valido", ignoreCase = true) })
    }

    @Test
    fun testEsportaImportaRejectsNonJsonObject() {
        val nonObject = "[\"stringa\", 123]"
        val errori = EsportaImporta.valida(nonObject)
        assertTrue(errori.isNotEmpty())
        assertTrue(errori.any { it.contains("oggetto JSON", ignoreCase = true) })
    }

    @Test
    fun testEsportaImportaRejectsUnsupportedFutureVersion() {
        val futureVersion = """
            {
                "version": 99,
                "exportedAt": "2026-10-31T12:00:00Z",
                "statoFatto": [],
                "profiloMateria": []
            }
        """.trimIndent()
        val errori = EsportaImporta.valida(futureVersion)
        assertTrue(errori.isNotEmpty())
        assertTrue(errori.any { it.contains("non supportata", ignoreCase = true) })
    }

    @Test
    fun testEsportaImportaRejectsMissingRequiredFields() {
        val missingFields = """
            {
                "version": 2
            }
        """.trimIndent()
        val errori = EsportaImporta.valida(missingFields)
        assertTrue(errori.isNotEmpty())
        assertTrue(errori.any { it.contains("exportedAt", ignoreCase = true) })
        assertTrue(errori.any { it.contains("statoFatto", ignoreCase = true) })
        assertTrue(errori.any { it.contains("profiloMateria", ignoreCase = true) })
    }

    @Test
    fun testCondivisioneOrarioRejectsMalformedJson() {
        val malformed = "{ incompleto json: 123 "
        val esito = CondivisioneOrario.valida(malformed)
        assertIs<EsitoValidazioneOrario.Invalido>(esito)
        assertTrue(esito.errore.contains("JSON non valido", ignoreCase = true))
    }

    @Test
    fun testCondivisioneOrarioRejectsNonJsonObject() {
        val nonObject = "\"solo una stringa\""
        val esito = CondivisioneOrario.valida(nonObject)
        assertIs<EsitoValidazioneOrario.Invalido>(esito)
        assertTrue(esito.errore.contains("oggetto JSON", ignoreCase = true))
    }

    @Test
    fun testCondivisioneOrarioRejectsUnsupportedVersion() {
        val unsupportedV2 = """
            {
                "versione": 2,
                "orario": [
                    { "giorno": 1, "slot": 1, "materia": "Fisica" }
                ]
            }
        """.trimIndent()
        val esito = CondivisioneOrario.valida(unsupportedV2)
        assertIs<EsitoValidazioneOrario.Invalido>(esito)
        assertTrue(esito.errore.contains("non supportata", ignoreCase = true))

        val missingVersion = """
            {
                "orario": [
                    { "giorno": 1, "slot": 1, "materia": "Fisica" }
                ]
            }
        """.trimIndent()
        val esitoMissing = CondivisioneOrario.valida(missingVersion)
        assertIs<EsitoValidazioneOrario.Invalido>(esitoMissing)
        assertTrue(esitoMissing.errore.contains("versione", ignoreCase = true))
    }

    @Test
    fun testCondivisioneOrarioRejectsMissingOrMalformedOrarioArray() {
        val missingOrario = """
            {
                "versione": 1
            }
        """.trimIndent()
        val esito = CondivisioneOrario.valida(missingOrario)
        assertIs<EsitoValidazioneOrario.Invalido>(esito)
        assertTrue(esito.errore.contains("mancante", ignoreCase = true))

        val invalidElements = """
            {
                "versione": 1,
                "orario": [
                    { "giorno": "lunedi", "slot": 1, "materia": "Fisica" }
                ]
            }
        """.trimIndent()
        val esitoInvalid = CondivisioneOrario.valida(invalidElements)
        assertIs<EsitoValidazioneOrario.Invalido>(esitoInvalid)
        assertTrue(esitoInvalid.errore.contains("giorno", ignoreCase = true))
    }

    @Test
    fun testInvalidPayloadPreservesDatabaseIntegrityBeforeAnyWrite() = runBlocking {
        val dir = File(System.getProperty("java.io.tmpdir"), "payload_val_test_${System.nanoTime()}").apply { mkdirs() }
        tempDir = dir
        val database = createAndroidDiarioDatabase(TestDatabaseContext(dir))
        db = database
        val repository = RoomDiarioRepository(database)

        // Pre-populate database with existing records
        val initialStati = listOf(RigaStatoFatto(chiave = "k_existing", fatto = true, marcatoIl = 1000L))
        val initialProfili = listOf(ProfiloMateria(pkMateria = "m_existing", materia = "Arte", icona = "arte", colore = 123))
        val initialOrario = listOf(RigaOrario(giorno = 1, slot = 1, materia = "Arte"))
        repository.salvaStatiFatto(initialStati)
        repository.salvaProfilo(initialProfili[0])
        repository.sovrascriviOrario(initialOrario)

        // Validate an invalid payload
        val invalidOrarioJson = "{ invalid json payload }"
        val esitoOrario = CondivisioneOrario.valida(invalidOrarioJson)
        assertIs<EsitoValidazioneOrario.Invalido>(esitoOrario)
        // Guard check: only valid payloads may trigger a database write
        if (esitoOrario is EsitoValidazioneOrario.Valido) {
            repository.sovrascriviOrario(esitoOrario.righe)
        }

        // Validate an invalid backup
        val invalidBackupJson = "{\"version\": 999, \"exportedAt\": \"now\", \"statoFatto\": []}"
        val erroriBackup = EsportaImporta.valida(invalidBackupJson)
        assertTrue(erroriBackup.isNotEmpty())
        if (erroriBackup.isEmpty()) {
            val importati = EsportaImporta.importa(invalidBackupJson, emptyList(), emptyList())
            repository.salvaStatiFatto(importati.statiFatto)
        }

        // Assert database records remain 100% intact
        val stati = repository.tuttiStatiFatto()
        assertEquals(1, stati.size)
        assertEquals("k_existing", stati[0].chiave)

        val profili = repository.profiliMateria().first()
        assertEquals(1, profili.size)
        assertEquals("m_existing", profili[0].pkMateria)

        val orario = repository.orarioSettimana().first()
        assertEquals(1, orario.size)
        assertEquals("Arte", orario[0].materia)
    }
}
