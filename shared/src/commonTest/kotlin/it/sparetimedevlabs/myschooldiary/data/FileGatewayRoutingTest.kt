package it.sparetimedevlabs.myschooldiary.data

import it.sparetimedevlabs.myschooldiary.data.diario.RigaOrario
import it.sparetimedevlabs.myschooldiary.data.diario.RigaStatoFatto
import it.sparetimedevlabs.myschooldiary.model.ProfiloMateria
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class FileGatewayRoutingTest {

    private class RecordingPlatformFileGateway : PlatformFileGateway {
        var ultimoBackupEsportato: String? = null
        var nomeBackupEsportato: String? = null
        var backupDaImportare: String? = null
        var ultimoOrarioCondiviso: List<RigaOrario>? = null
        var nomeFileOrarioCondiviso: String? = null
        var testoDaUri: String? = null

        override suspend fun esportaBackup(json: String, nomeFilePredefinito: String): Boolean {
            ultimoBackupEsportato = json
            nomeBackupEsportato = nomeFilePredefinito
            return true
        }

        override suspend fun importaBackup(): String? = backupDaImportare

        override suspend fun condividiOrario(orario: List<RigaOrario>, nomeFile: String): Boolean {
            ultimoOrarioCondiviso = orario
            nomeFileOrarioCondiviso = nomeFile
            return true
        }

        override suspend fun leggiTestoDaUri(uriString: String): String? = testoDaUri
    }

    @Test
    fun testPlatformFileGatewayConstants() {
        assertEquals("orario_scolastico.mydiary", PlatformFileGateway.NOME_FILE_ORARIO)
        assertEquals("orario_scolastico.mydiary", CondivisioneOrario.NOME_FILE_DEFAULT)
        assertEquals(".mydiary", CondivisioneOrario.ESTENSIONE_FILE)
        assertEquals(1, CondivisioneOrario.VERSIONE_CONFIGURAZIONE)
    }

    @Test
    fun testIncomingOrarioFlowRouting() = runTest {
        val incomingFlow = MutableSharedFlow<String>(replay = 0, extraBufferCapacity = 2)
        val righe = listOf(
            RigaOrario(giorno = 1, slot = 1, materia = "Inglese"),
            RigaOrario(giorno = 1, slot = 2, materia = "Geografia")
        )
        val json = CondivisioneOrario.serializza(righe)

        val ricevuti = mutableListOf<String>()
        val job = launch {
            incomingFlow.collect { payload ->
                ricevuti.add(payload)
            }
        }
        testScheduler.runCurrent()

        incomingFlow.emit(json)
        testScheduler.runCurrent()

        assertEquals(1, ricevuti.size)
        assertEquals(json, ricevuti.first())

        val validazione = CondivisioneOrario.valida(ricevuti.first())
        assertIs<EsitoValidazioneOrario.Valido>(validazione)
        assertEquals(righe, validazione.righe)

        job.cancel()
    }

    @Test
    fun testCondivisioneOrarioRoundtripAndValidation() {
        val originali = listOf(
            RigaOrario(giorno = 1, slot = 1, materia = "Matematica"),
            RigaOrario(giorno = 2, slot = 3, materia = "Scienze"),
            RigaOrario(giorno = 5, slot = 6, materia = "Ed. Fisica")
        )

        val json = CondivisioneOrario.serializza(originali)
        assertTrue(json.contains("\"versione\": 1") || json.contains("\"versione\":1"))

        val esito = CondivisioneOrario.valida(json)
        assertIs<EsitoValidazioneOrario.Valido>(esito)
        assertEquals(originali, esito.righe)
    }

    @Test
    fun testCondivisioneOrarioValidazioneScarti() {
        // Not a JSON object
        assertIs<EsitoValidazioneOrario.Invalido>(CondivisioneOrario.valida("[]"))
        // Corrupt syntax
        assertIs<EsitoValidazioneOrario.Invalido>(CondivisioneOrario.valida("not a json"))
        // Missing versione
        assertIs<EsitoValidazioneOrario.Invalido>(CondivisioneOrario.valida("""{"orario": []}"""))
        // Unsupported version
        val invVersione = CondivisioneOrario.valida("""{"versione": 99, "orario": []}""")
        assertIs<EsitoValidazioneOrario.Invalido>(invVersione)
        assertTrue(invVersione.errore.contains("non supportata"))
        // Missing orario array
        assertIs<EsitoValidazioneOrario.Invalido>(CondivisioneOrario.valida("""{"versione": 1}"""))
    }

    @Test
    fun testEsportaImportaBackupValidationAndErrorReporting() {
        val validJson = EsportaImporta.esporta(
            stati = listOf(RigaStatoFatto(chiave = "c1", fatto = true, marcatoIl = 123456789L)),
            profili = listOf(ProfiloMateria(pkMateria = "p1", materia = "Italiano", icona = "penna", colore = 0xFF0000)),
            orario = listOf(RigaOrario(giorno = 1, slot = 1, materia = "Italiano")),
            oraIso = "2026-10-31T01:00:00Z"
        )

        val erroriValido = EsportaImporta.valida(validJson)
        assertTrue(erroriValido.isEmpty())

        // Test corrupt JSON
        val erroriCorrotto = EsportaImporta.valida("{{{ invalid json")
        assertTrue(erroriCorrotto.isNotEmpty())

        // Test future unsupported schema version (e.g. 99)
        val jsonVersioneFutura = """
            {
                "version": 99,
                "exportedAt": "2026-10-31T01:00:00Z",
                "statoFatto": [],
                "profiloMateria": []
            }
        """.trimIndent()
        val erroriVersione = EsportaImporta.valida(jsonVersioneFutura)
        assertTrue(erroriVersione.any { it.contains("non supportata", ignoreCase = true) })

        // Test missing exportedAt
        val jsonSenzaData = """
            {
                "version": 2,
                "statoFatto": [],
                "profiloMateria": []
            }
        """.trimIndent()
        val erroriData = EsportaImporta.valida(jsonSenzaData)
        assertTrue(erroriData.any { it.contains("exportedAt", ignoreCase = true) })
    }

    @Test
    fun testEsportaImportaMergeDataCorrectly() {
        val esistenteStati = listOf(
            RigaStatoFatto(chiave = "c1", fatto = false, marcatoIl = 100L),
            RigaStatoFatto(chiave = "c2", fatto = true, marcatoIl = 200L)
        )
        val esistenteProfili = listOf(
            ProfiloMateria(pkMateria = "p1", materia = "Matematica", icona = "calcolatrice", colore = 1)
        )
        val esistenteOrario = listOf(
            RigaOrario(giorno = 1, slot = 1, materia = "Matematica")
        )

        val backupJson = EsportaImporta.esporta(
            stati = listOf(
                RigaStatoFatto(chiave = "c1", fatto = true, marcatoIl = 300L), // update c1
                RigaStatoFatto(chiave = "c3", fatto = true, marcatoIl = 400L)  // new c3
            ),
            profili = listOf(
                ProfiloMateria(pkMateria = "p1", materia = "Matematica Avanzata", icona = "compasso", colore = 2), // update p1
                ProfiloMateria(pkMateria = "p2", materia = "Fisica", icona = "atomo", colore = 3)                 // new p2
            ),
            orario = listOf(
                RigaOrario(giorno = 2, slot = 1, materia = "Fisica")
            ),
            oraIso = "2026-10-31T01:00:00Z"
        )

        val importati = EsportaImporta.importa(
            json = backupJson,
            stati = esistenteStati,
            profili = esistenteProfili,
            orario = esistenteOrario
        )

        // c1 updated, c2 preserved, c3 added
        assertEquals(3, importati.statiFatto.size)
        val c1 = importati.statiFatto.first { it.chiave == "c1" }
        assertEquals(true, c1.fatto)
        assertEquals(300L, c1.marcatoIl)

        val c2 = importati.statiFatto.first { it.chiave == "c2" }
        assertEquals(true, c2.fatto)
        assertEquals(200L, c2.marcatoIl)

        // p1 updated, p2 added
        assertEquals(2, importati.profiliMateria.size)
        val p1 = importati.profiliMateria.first { it.pkMateria == "p1" }
        assertEquals("Matematica Avanzata", p1.materia)
        assertEquals("compasso", p1.icona)

        // orario merged with backup orario
        assertEquals(2, importati.orario.size)
        assertTrue(importati.orario.any { it.giorno == 1 && it.slot == 1 && it.materia == "Matematica" })
        assertTrue(importati.orario.any { it.giorno == 2 && it.slot == 1 && it.materia == "Fisica" })
    }

    @Test
    fun testPlatformFileGatewayDelegation() = runTest {
        val gateway = RecordingPlatformFileGateway()

        val json = """{"test": 1}"""
        val exported = gateway.esportaBackup(json, "backup_custom.json")
        assertTrue(exported)
        assertEquals(json, gateway.ultimoBackupEsportato)
        assertEquals("backup_custom.json", gateway.nomeBackupEsportato)

        val orario = listOf(RigaOrario(giorno = 3, slot = 2, materia = "Arte"))
        val shared = gateway.condividiOrario(orario, PlatformFileGateway.NOME_FILE_ORARIO)
        assertTrue(shared)
        assertEquals(orario, gateway.ultimoOrarioCondiviso)
        assertEquals(PlatformFileGateway.NOME_FILE_ORARIO, gateway.nomeFileOrarioCondiviso)
    }
}
