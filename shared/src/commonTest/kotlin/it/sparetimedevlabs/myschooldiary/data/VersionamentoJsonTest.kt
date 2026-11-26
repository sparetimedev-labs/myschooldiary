package it.sparetimedevlabs.myschooldiary.data

import it.sparetimedevlabs.myschooldiary.data.diario.RigaCompito
import it.sparetimedevlabs.myschooldiary.data.diario.RigaCompitoEdit
import it.sparetimedevlabs.myschooldiary.data.diario.RigaOrario
import it.sparetimedevlabs.myschooldiary.data.diario.RigaStatoFatto
import it.sparetimedevlabs.myschooldiary.model.ProfiloMateria
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class VersionamentoJsonTest {

    private val stati = listOf(RigaStatoFatto("k1", true, 1000L))
    private val profili = listOf(ProfiloMateria("101", "Matematica", null, 5))
    private val orario = listOf(RigaOrario(1, 1, "Matematica"))
    private val compitiEdit = listOf(RigaCompitoEdit("c1", "A", "2026-11-10", "Esercizi modificati", 2000L))
    private val compitiCustom = listOf(
        RigaCompito(
            chiave = "custom_1000_1",
            dataConsegna = "2026-11-11",
            dataAssegnazione = "2026-11-09",
            pkMateria = "__custom__",
            materia = "COMPITO PERSONALE",
            testo = "Portare il goniometro",
            docente = "",
            alunnoId = "A",
            custom = true
        )
    )

    private fun backupV(alunnoId: String?, nominativo: String? = null, version: Int = EsportaImporta.VERSIONE_SCHEMA): String =
        EsportaImporta.esporta(stati, profili, orario, "2026-11-09T10:00:00Z", alunnoId, nominativo)
            .replace("\"version\": ${EsportaImporta.VERSIONE_SCHEMA}", "\"version\": $version")

    // --- Backup ---

    @Test
    fun backupV2Legacy_restaValidoESenzaAlunnoId() {
        assertTrue(EsportaImporta.valida(FixtureJsonLegacy.BACKUP_V2).isEmpty())
        assertTrue(EsportaImporta.valida(FixtureJsonLegacy.BACKUP_V2, "A").isEmpty())
        assertTrue(EsportaImporta.valida(FixtureJsonLegacy.BACKUP_V1_SENZA_ORARIO, "A").isEmpty())
        val dati = EsportaImporta.importa(FixtureJsonLegacy.BACKUP_V2, emptyList(), emptyList())
        assertEquals(1, dati.statiFatto.size)
        assertEquals(1, dati.orario.size)
    }

    @Test
    fun backupVersioneSuperiore_rifiutatoConMessaggioDedicato() {
        val errori = EsportaImporta.valida(backupV("A", version = EsportaImporta.VERSIONE_SCHEMA + 1))
        assertEquals(1, errori.size)
        assertTrue(errori.single().contains("aggiorna l'app"))
    }

    @Test
    fun backupVConAlunnoDiverso_bloccatoIndicandoNominativo() {
        val json = backupV("B", "MARCO ROSSI")
        val errori = EsportaImporta.valida(json, "A")
        assertEquals(1, errori.size)
        assertTrue(errori.single().contains("MARCO ROSSI"))
    }

    @Test
    fun backupVStessoAlunno_accettato() {
        assertTrue(EsportaImporta.valida(backupV("A", "MARCO ROSSI"), "A").isEmpty())
    }

    @Test
    fun backupSenzaAlunnoAttivo_rifiutato() {
        assertFalse(EsportaImporta.valida(FixtureJsonLegacy.BACKUP_V2, null).isEmpty())
        assertFalse(EsportaImporta.valida(FixtureJsonLegacy.BACKUP_V2, "").isEmpty())
    }

    @Test
    fun backupRoundTrip_contieneVersioneEAlunno() {
        val json = backupV("A", "MARCO ROSSI")
        val root = Json.parseToJsonElement(EsportaImporta.esporta(stati, profili, orario, "t", "A", "MARCO ROSSI")).jsonObject
        assertEquals(EsportaImporta.VERSIONE_SCHEMA, root["version"]!!.jsonPrimitive.int)
        assertEquals("A", root["alunnoId"]!!.jsonPrimitive.content)
        assertEquals("MARCO ROSSI", root["nominativo"]!!.jsonPrimitive.content)
        assertTrue(EsportaImporta.valida(json, "A").isEmpty())
        val dati = EsportaImporta.importa(json, emptyList(), emptyList())
        assertEquals(stati, dati.statiFatto)
        assertEquals(orario, dati.orario)
        assertEquals(profili, dati.profiliMateria)
    }

    @Test
    fun backupV5RoundTrip_contieneCompitoEditECompitoCustomEVersione5() {
        val json = EsportaImporta.esporta(
            stati,
            profili,
            orario,
            compitiEdit,
            compitiCustom,
            "2026-11-09T10:00:00Z",
            "A",
            "MARCO ROSSI"
        )
        val root = Json.parseToJsonElement(json).jsonObject
        assertEquals(5, EsportaImporta.VERSIONE_SCHEMA)
        assertEquals(5, root["version"]!!.jsonPrimitive.int)
        assertEquals("A", root["alunnoId"]!!.jsonPrimitive.content)
        assertEquals("MARCO ROSSI", root["nominativo"]!!.jsonPrimitive.content)
        assertTrue(root.containsKey("compitoEdit"))
        assertTrue(root.containsKey("compitoCustom"))
        assertTrue(EsportaImporta.valida(json, "A").isEmpty())

        val dati = EsportaImporta.importa(json, emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
        assertEquals(stati, dati.statiFatto)
        assertEquals(profili, dati.profiliMateria)
        assertEquals(orario, dati.orario)
        assertEquals(1, dati.compitiEdit.size)
        assertEquals("c1", dati.compitiEdit[0].chiave)
        assertEquals("2026-11-10", dati.compitiEdit[0].dataConsegna)
        assertEquals("Esercizi modificati", dati.compitiEdit[0].testo)
        assertEquals(2000L, dati.compitiEdit[0].modificatoIl)
        assertEquals(1, dati.compitiCustom.size)
        assertEquals("custom_1000_1", dati.compitiCustom[0].chiave)
        assertEquals("2026-11-11", dati.compitiCustom[0].dataConsegna)
        assertEquals("2026-11-09", dati.compitiCustom[0].dataAssegnazione)
        assertEquals("__custom__", dati.compitiCustom[0].pkMateria)
        assertEquals("COMPITO PERSONALE", dati.compitiCustom[0].materia)
        assertEquals("Portare il goniometro", dati.compitiCustom[0].testo)
        assertEquals("", dati.compitiCustom[0].docente)
        assertTrue(dati.compitiCustom[0].custom)
    }

    @Test
    fun backupV4_retrocompatibileSenzaCompitoCustom() {
        val v4Json = """
        {
          "version": 4,
          "exportedAt": "2026-11-09T10:00:00Z",
          "statoFatto": [ { "chiave": "k1", "fatto": true, "marcatoIl": 1000 } ],
          "profiloMateria": [ { "pkMateria": "101", "materia": "Matematica", "icona": null, "colore": 5 } ],
          "orario": [ { "giorno": 1, "slot": 1, "materia": "Matematica" } ],
          "compitoEdit": [ { "chiave": "c1", "dataConsegna": "2026-11-10", "testo": "Esercizi modificati", "modificatoIl": 2000 } ],
          "alunnoId": "A",
          "nominativo": "MARCO ROSSI"
        }
        """.trimIndent()
        assertTrue(EsportaImporta.valida(v4Json, "A").isEmpty())
        val dati = EsportaImporta.importa(v4Json, emptyList(), emptyList(), emptyList(), emptyList())
        assertEquals(1, dati.statiFatto.size)
        assertEquals(1, dati.orario.size)
        assertEquals(1, dati.profiliMateria.size)
        assertEquals(1, dati.compitiEdit.size)
        assertTrue(dati.compitiCustom.isEmpty())
    }

    @Test
    fun backupCompitoCustomNonArray_rifiutato() {
        val invalido = """
        {
          "version": 5,
          "exportedAt": "2026-11-09T10:00:00Z",
          "statoFatto": [],
          "profiloMateria": [],
          "compitoCustom": { "chiave": "x" }
        }
        """.trimIndent()
        val errori = EsportaImporta.valida(invalido)
        assertTrue(errori.any { it.contains("compitoCustom") })
    }

    @Test
    fun backupV3_retrocompatibileSenzaCompitoEdit() {
        val v3Json = """
        {
          "version": 3,
          "exportedAt": "2026-05-01T10:00:00Z",
          "statoFatto": [ { "chiave": "k1", "fatto": true, "marcatoIl": 1000 } ],
          "profiloMateria": [ { "pkMateria": "101", "materia": "Matematica", "icona": null, "colore": 5 } ],
          "orario": [ { "giorno": 1, "slot": 1, "materia": "Matematica" } ],
          "alunnoId": "A",
          "nominativo": "MARCO ROSSI"
        }
        """.trimIndent()
        assertTrue(EsportaImporta.valida(v3Json, "A").isEmpty())
        val dati = EsportaImporta.importa(v3Json, emptyList(), emptyList(), emptyList())
        assertEquals(1, dati.statiFatto.size)
        assertEquals(1, dati.orario.size)
        assertEquals(1, dati.profiliMateria.size)
        assertTrue(dati.compitiEdit.isEmpty())
    }

    @Test
    fun backupConCampiSconosciutiOMancanti_nessunErrore() {
        val conExtra = """
            {"version":4,"exportedAt":"t","statoFatto":[],"profiloMateria":[],"campoFuturo":{"x":1},
             "alunnoId":"A","nuovo":[1,2]}
        """.trimIndent()
        assertTrue(EsportaImporta.valida(conExtra, "A").isEmpty())
    }

    // --- Orario .mydiary ---

    @Test
    fun orarioV1EFallbackVersion_accettati() {
        assertTrue(CondivisioneOrario.valida(FixtureJsonLegacy.ORARIO_V1) is EsitoValidazioneOrario.Valido)
        assertTrue(CondivisioneOrario.valida(FixtureJsonLegacy.ORARIO_SOLO_VERSION) is EsitoValidazioneOrario.Valido)
    }

    @Test
    fun orarioVersioneSuperiore_rifiutato() {
        val esito = CondivisioneOrario.valida("""{"versione":99,"orario":[]}""")
        assertTrue(esito is EsitoValidazioneOrario.Invalido)
        assertTrue(esito.errore.contains("aggiorna l'app"))
    }

    @Test
    fun orarioRoundTrip_conVersioneSenzaAlunnoId() {
        val json = CondivisioneOrario.serializza(orario)
        val root: JsonObject = Json.parseToJsonElement(json).jsonObject
        assertEquals(CondivisioneOrario.VERSIONE_CONFIGURAZIONE, root["versione"]!!.jsonPrimitive.int)
        assertEquals(1, CondivisioneOrario.VERSIONE_CONFIGURAZIONE)
        assertFalse(root.containsKey("alunnoId"))
        assertFalse(root.containsKey("nominativo"))
        val esito = CondivisioneOrario.valida(json) as EsitoValidazioneOrario.Valido
        assertEquals(1, esito.righe.size)
    }

    @Test
    fun orarioConCampiSconosciuti_nessunErrore() {
        val json = """{"versione":1,"orario":[{"giorno":1,"slot":1,"materia":"Arte","extra":true}],"futuro":"x"}"""
        assertTrue(CondivisioneOrario.valida(json) is EsitoValidazioneOrario.Valido)
    }
}
