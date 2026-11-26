package it.sparetimedevlabs.myschooldiary.data

import it.sparetimedevlabs.myschooldiary.data.diario.RigaCompito
import it.sparetimedevlabs.myschooldiary.data.diario.RigaOrario
import it.sparetimedevlabs.myschooldiary.data.diario.RigaStatoFatto
import it.sparetimedevlabs.myschooldiary.model.ProfiloMateria
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EsportaImportaBackupTest {

    private val statiEsempio = listOf(
        RigaStatoFatto(chiave = "k1", fatto = true, marcatoIl = 1000L),
        RigaStatoFatto(chiave = "k2", fatto = false, marcatoIl = 2000L)
    )

    private val profiliEsempio = listOf(
        ProfiloMateria(pkMateria = "p1", materia = "Matematica", icona = "matematica", colore = 0xFFFF7A86.toInt()),
        ProfiloMateria(pkMateria = "p2", materia = "Italiano", icona = null, colore = 0xFFE84A5F.toInt())
    )

    private val orarioEsempio = listOf(
        RigaOrario(giorno = 1, slot = 1, materia = "Matematica"),
        RigaOrario(giorno = 1, slot = 2, materia = "Italiano")
    )

    @Test
    fun testExportExcludesSensitiveCredentialsAndHomeworkBodies() {
        val json = EsportaImporta.esporta(statiEsempio, profiliEsempio, orarioEsempio, "2026-10-31T12:00:00Z")

        // Must contain backup data
        assertTrue(json.contains("\"statoFatto\""))
        assertTrue(json.contains("\"profiloMateria\""))
        assertTrue(json.contains("\"orario\""))
        assertTrue(json.contains("\"version\": ${EsportaImporta.VERSIONE_SCHEMA}"))

        // Must exclude sensitive credentials, session tokens, and homework bodies
        assertFalse(json.contains("token", ignoreCase = true))
        assertFalse(json.contains("password", ignoreCase = true))
        assertFalse(json.contains("credenziali", ignoreCase = true))
        assertFalse(json.contains("compiti", ignoreCase = true))
        assertFalse(json.contains("testo", ignoreCase = true))
        assertFalse(json.contains("docente", ignoreCase = true))
        assertFalse(json.contains("syncMeta", ignoreCase = true))
        assertFalse(json.contains("alert", ignoreCase = true))
    }

    @Test
    fun testExportImportRoundTripZeroLoss() {
        val ora = "2026-10-31T12:00:00Z"
        val json = EsportaImporta.esporta(statiEsempio, profiliEsempio, orarioEsempio, ora)
        val errori = EsportaImporta.valida(json)
        assertTrue(errori.isEmpty(), "Validazione fallita: $errori")

        val importati = EsportaImporta.importa(json, emptyList(), emptyList(), emptyList())
        assertEquals(statiEsempio, importati.statiFatto)
        assertEquals(profiliEsempio, importati.profiliMateria)
        assertEquals(orarioEsempio, importati.orario)
    }

    @Test
    fun testImportMergesWithExistingRecords() {
        val json = EsportaImporta.esporta(statiEsempio, profiliEsempio, orarioEsempio, "2026-10-31T12:00:00Z")

        val statiPreesistenti = listOf(
            RigaStatoFatto(chiave = "k0", fatto = true, marcatoIl = 500L),
            RigaStatoFatto(chiave = "k1", fatto = false, marcatoIl = 800L) // should be overwritten by backup
        )
        val profiliPreesistenti = listOf(
            ProfiloMateria(pkMateria = "p0", materia = "Storia", icona = "storia", colore = 0xFF001122.toInt())
        )
        val orarioPreesistente = listOf(
            RigaOrario(giorno = 2, slot = 1, materia = "Storia")
        )

        val importati = EsportaImporta.importa(json, statiPreesistenti, profiliPreesistenti, orarioPreesistente)

        // k0 preserved, k1 overwritten to true
        assertEquals(3, importati.statiFatto.size)
        val k1 = importati.statiFatto.first { it.chiave == "k1" }
        assertTrue(k1.fatto)
        assertEquals(1000L, k1.marcatoIl)

        // p0 preserved, p1 and p2 added
        assertEquals(3, importati.profiliMateria.size)
        assertTrue(importati.profiliMateria.any { it.pkMateria == "p0" })
        assertTrue(importati.profiliMateria.any { it.pkMateria == "p1" })

        // orario merged
        assertEquals(3, importati.orario.size)
    }

    @Test
    fun testImportBackwardCompatibleV1WithoutOrario() {
        val jsonV1 = """
            {
                "version": 1,
                "exportedAt": "2026-10-31T12:00:00Z",
                "statoFatto": [
                    {"chiave": "k1", "fatto": true, "marcatoIl": 1000}
                ],
                "profiloMateria": [
                    {"pkMateria": "p1", "materia": "Matematica", "icona": "matematica", "colore": 12345}
                ]
            }
        """.trimIndent()
        val errori = EsportaImporta.valida(jsonV1)
        assertTrue(errori.isEmpty(), "Il vecchio backup v1 deve essere valido: $errori")

        val importati = EsportaImporta.importa(jsonV1, emptyList(), emptyList(), emptyList())
        assertEquals(1, importati.statiFatto.size)
        assertEquals(1, importati.profiliMateria.size)
        assertTrue(importati.orario.isEmpty())
        assertTrue(importati.compitiCustom.isEmpty())
    }

    @Test
    fun testExportImportRoundTripAndMergeCompitiCustom() {
        val customNelBackup = listOf(
            RigaCompito(
                chiave = "custom_1",
                dataConsegna = "2026-11-10",
                dataAssegnazione = "2026-11-08",
                pkMateria = "__custom__",
                materia = "COMPITO PERSONALE",
                testo = "Testo aggiornato da backup",
                docente = "",
                custom = true
            ),
            RigaCompito(
                chiave = "custom_2",
                dataConsegna = "2026-11-12",
                dataAssegnazione = "2026-11-09",
                pkMateria = "__custom__",
                materia = "COMPITO PERSONALE",
                testo = "Nuovo promemoria",
                docente = "",
                custom = true
            )
        )
        val json = EsportaImporta.esporta(
            stati = statiEsempio,
            profili = profiliEsempio,
            orario = orarioEsempio,
            compitiEdit = emptyList(),
            compitiCustom = customNelBackup,
            oraIso = "2026-10-31T12:00:00Z"
        )
        assertTrue(EsportaImporta.valida(json).isEmpty())

        val customPreesistenti = listOf(
            RigaCompito(
                chiave = "custom_0",
                dataConsegna = "2026-11-09",
                dataAssegnazione = "2026-11-07",
                pkMateria = "__custom__",
                materia = "COMPITO PERSONALE",
                testo = "Locale preservato",
                docente = "",
                custom = true
            ),
            RigaCompito(
                chiave = "custom_1",
                dataConsegna = "2026-11-10",
                dataAssegnazione = "2026-11-08",
                pkMateria = "__custom__",
                materia = "COMPITO PERSONALE",
                testo = "Vecchio testo",
                docente = "",
                custom = true
            )
        )

        val importati = EsportaImporta.importa(
            json = json,
            stati = emptyList(),
            profili = emptyList(),
            orario = emptyList(),
            compitiEdit = emptyList(),
            compitiCustom = customPreesistenti
        )

        assertEquals(3, importati.compitiCustom.size)
        assertTrue(importati.compitiCustom.all { it.custom })
        assertEquals("Locale preservato", importati.compitiCustom.first { it.chiave == "custom_0" }.testo)
        assertEquals("Testo aggiornato da backup", importati.compitiCustom.first { it.chiave == "custom_1" }.testo)
        assertEquals("Nuovo promemoria", importati.compitiCustom.first { it.chiave == "custom_2" }.testo)
    }
}
