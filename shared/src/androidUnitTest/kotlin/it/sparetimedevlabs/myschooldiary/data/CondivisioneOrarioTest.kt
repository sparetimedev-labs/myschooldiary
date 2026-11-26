package it.sparetimedevlabs.myschooldiary.data

import it.sparetimedevlabs.myschooldiary.data.diario.RigaOrario
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class CondivisioneOrarioTest {

    private val orarioEsempio = listOf(
        RigaOrario(giorno = 1, slot = 8, materia = "Matematica"),
        RigaOrario(giorno = 1, slot = 9, materia = "Italiano"),
        RigaOrario(giorno = 2, slot = 10, materia = "Storia"),
        RigaOrario(giorno = 5, slot = 13, materia = "Religione")
    )

    @Test
    fun testSerializationProducesJsonWithVersion1AndOrario() {
        val json = CondivisioneOrario.serializza(orarioEsempio)
        assertTrue(json.contains("\"versione\": 1") || json.contains("\"versione\":1"))
        assertTrue(json.contains("\"orario\""))
        assertTrue(json.contains("Matematica"))
        assertTrue(json.contains("Italiano"))
    }

    @Test
    fun testValidationSucceedsWithVersion1() {
        val json = CondivisioneOrario.serializza(orarioEsempio)
        val esito = CondivisioneOrario.valida(json)
        assertIs<EsitoValidazioneOrario.Valido>(esito)
        val righe = esito.righe
        assertEquals(4, righe.size)
        assertEquals(RigaOrario(1, 8, "Matematica"), righe[0])
    }

    @Test
    fun testValidationFallbackToVersionField() {
        val json = """
            {
                "version": 1,
                "orario": [
                    { "giorno": 1, "slot": 1, "materia": "Fisica" }
                ]
            }
        """.trimIndent()
        val esito = CondivisioneOrario.valida(json)
        assertIs<EsitoValidazioneOrario.Valido>(esito)
        assertEquals(1, esito.righe.size)
        assertEquals("Fisica", esito.righe[0].materia)
    }

    @Test
    fun testValidationTrimsWhitespaceAndIgnoresBlankSubjects() {
        val json = """
            {
                "versione": 1,
                "orario": [
                    { "giorno": 1, "slot": 1, "materia": "  Scienze  " },
                    { "giorno": 1, "slot": 2, "materia": "   " }
                ]
            }
        """.trimIndent()
        val esito = CondivisioneOrario.valida(json)
        assertIs<EsitoValidazioneOrario.Valido>(esito)
        assertEquals(1, esito.righe.size)
        assertEquals("Scienze", esito.righe[0].materia)
    }

    @Test
    fun testValidationUserProvidedMydiaryFile() {
        val file = java.io.File("/tmp/orario_scolastico.mydiary")
        if (file.exists()) {
            val json = file.readText()
            val esito = CondivisioneOrario.valida(json)
            assertIs<EsitoValidazioneOrario.Valido>(esito)
            assertEquals(30, esito.righe.size)

            val antologia = esito.righe.filter { it.giorno == 1 && (it.slot == 8 || it.slot == 9) }
            assertEquals(2, antologia.size)
            assertEquals("ANTOLOGIA", antologia[0].materia)
            assertEquals("ANTOLOGIA", antologia[1].materia)

            val edFisica = esito.righe.first { it.giorno == 1 && it.slot == 13 }
            assertEquals("EDUCAZIONE FISICA", edFisica.materia)

            val venerdiUltimaOra = esito.righe.first { it.giorno == 5 && it.slot == 13 }
            assertEquals("CIVICA", venerdiUltimaOra.materia)
        }
    }
}
