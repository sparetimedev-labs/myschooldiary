package it.sparetimedevlabs.myschooldiary.didup

import it.sparetimedevlabs.myschooldiary.model.ChiaveCompito
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject

class DashboardParserTest {

    private fun dashboardEntry(vararg lessons: JsonElement): JsonObject = buildJsonObject {
        put(
            ArgoConfig.KEY_REGISTRO,
            buildJsonArray { lessons.forEach { add(it) } },
        )
    }

    private fun body(vararg lessons: JsonElement): String = buildJsonObject {
        put(
            ArgoConfig.ENVELOPE_DATA,
            buildJsonObject {
                put(
                    ArgoConfig.ENVELOPE_DATI,
                    buildJsonArray { add(dashboardEntry(*lessons)) },
                )
            },
        )
    }.toString()

    private fun lezione(
        campi: Map<String, JsonElement?>,
        compiti: JsonElement? = null,
        extra: Map<String, JsonElement> = emptyMap(),
    ): JsonObject = buildJsonObject {
        campi.forEach { (nome, valore) -> if (valore != null) put(nome, valore) }
        extra.forEach { (nome, valore) -> put(nome, valore) }
        if (compiti != null) put(ArgoConfig.KEY_COMPITI, compiti)
    }

    private fun compiti(vararg elementi: JsonElement): JsonElement = buildJsonArray {
        elementi.forEach { add(it) }
    }

    private fun compito(
        testo: String,
        consegna: JsonElement? = JsonPrimitive("2026-10-02"),
        extra: Map<String, JsonElement> = emptyMap(),
    ): JsonObject = buildJsonObject {
        put(ArgoConfig.KEY_COMPITO, JsonPrimitive(testo))
        if (consegna != null) put(ArgoConfig.KEY_DATA_CONSEGNA, consegna)
        extra.forEach { (nome, valore) -> put(nome, valore) }
    }

    private fun lezioneCompleta(compiti: JsonElement? = null): JsonObject = lezione(
        mapOf(
            ArgoConfig.KEY_DAT_GIORNO to JsonPrimitive("2026-09-30"),
            ArgoConfig.KEY_DOCENTE to JsonPrimitive("Prof Bianchi"),
            ArgoConfig.KEY_MATERIA to JsonPrimitive("Matematica"),
            ArgoConfig.KEY_PK_MATERIA to JsonPrimitive("PK-1"),
        ),
        compiti,
    )

    private fun lezioneSenzaMateriaEPk(compiti: JsonElement): JsonObject = lezione(
        mapOf(
            ArgoConfig.KEY_DAT_GIORNO to JsonPrimitive("2026-09-30"),
            ArgoConfig.KEY_DOCENTE to JsonPrimitive("Prof Bianchi"),
            ArgoConfig.KEY_MATERIA to null,
            ArgoConfig.KEY_PK_MATERIA to null,
        ),
        compiti,
    )

    private fun parse(body: String) = DashboardParser.parse(body)

    @Test
    fun una_lezione_con_tre_compiti_produce_tre_compiti() {
        val snapshot = parse(
            body(
                lezioneCompleta(
                    compiti(
                        compito("Esercizio 1"),
                        compito("Esercizio 2", JsonPrimitive("2026-10-03")),
                        compito("Esercizio 3", JsonPrimitive("2026-10-05")),
                    ),
                ),
            ),
        )
        assertEquals(3, snapshot.compiti.size)
        assertTrue(snapshot.compiti.all { it.dataAssegnazione == "2026-09-30" })
        assertEquals(
            setOf("Esercizio 1", "Esercizio 2", "Esercizio 3"),
            snapshot.compiti.map { it.testo }.toSet(),
        )
    }

    @Test
    fun compito_senza_scadenza_viene_messo_in_scadenze_mancanti() {
        val snapshot = parse(
            body(lezioneCompleta(compiti(compito("Esercizio 1", JsonPrimitive(""))))),
        )
        assertEquals(1, snapshot.compiti.size)
        val chiave = ChiaveCompito.calcola("2026-09-30", "PK-1", "Esercizio 1")
        assertEquals(setOf(chiave), snapshot.scadenzeMancanti)
    }

    @Test
    fun appaiamento_assegna_dataassegnazione_dalla_lezione() {
        val snapshot = parse(
            body(
                lezioneCompleta(
                    compiti(
                        compito(
                            "Esercizio 1",
                            extra = mapOf(ArgoConfig.ENVELOPE_DATA to JsonPrimitive("1999-01-01")),
                        ),
                    ),
                ),
            ),
        )
        assertEquals("2026-09-30", snapshot.compiti.single().dataAssegnazione)
    }

    @Test
    fun materie_dedotte_dalle_lezioni_senza_duplicati() {
        val secondaLezione = lezione(
            mapOf(
                ArgoConfig.KEY_DAT_GIORNO to JsonPrimitive("2026-10-01"),
                ArgoConfig.KEY_DOCENTE to JsonPrimitive("Prof Bianchi"),
                ArgoConfig.KEY_MATERIA to JsonPrimitive("Matematica"),
                ArgoConfig.KEY_PK_MATERIA to JsonPrimitive("PK-1"),
            ),
            compiti(compito("Esercizio 2")),
        )
        val terzaLezione = lezione(
            mapOf(
                ArgoConfig.KEY_DAT_GIORNO to JsonPrimitive("2026-10-02"),
                ArgoConfig.KEY_DOCENTE to JsonPrimitive("Prof Verdi"),
                ArgoConfig.KEY_MATERIA to JsonPrimitive("Italiano"),
                ArgoConfig.KEY_PK_MATERIA to JsonPrimitive("PK-2"),
            ),
            compiti(compito("Esercizio 3")),
        )
        val snapshot = parse(
            body(
                lezioneCompleta(compiti(compito("Esercizio 1"))),
                secondaLezione,
                terzaLezione,
            ),
        )
        assertEquals(2, snapshot.materie.size)
        assertEquals(listOf("PK-1", "PK-2"), snapshot.materie.map { it.pkMateria })
        assertEquals(listOf("Matematica", "Italiano"), snapshot.materie.map { it.materia })
    }

    @Test
    fun compiti_da_tutte_le_lezioni_non_solo_la_prima() {
        val lezioneItaliano = lezione(
            mapOf(
                ArgoConfig.KEY_DAT_GIORNO to JsonPrimitive("2026-10-01"),
                ArgoConfig.KEY_DOCENTE to JsonPrimitive("Prof Verdi"),
                ArgoConfig.KEY_MATERIA to JsonPrimitive("Italiano"),
                ArgoConfig.KEY_PK_MATERIA to JsonPrimitive("PK-2"),
            ),
            compiti(compito("Esercizio C"), compito("Esercizio D", JsonPrimitive("2026-10-07"))),
        )
        val snapshot = parse(
            body(
                lezioneCompleta(compiti(compito("Esercizio 1"), compito("Esercizio 2"))),
                lezioneItaliano,
            ),
        )
        assertEquals(4, snapshot.compiti.size)
        assertEquals(
            setOf("Esercizio 1", "Esercizio 2", "Esercizio C", "Esercizio D"),
            snapshot.compiti.map { it.testo }.toSet(),
        )
        assertEquals(2, snapshot.compiti.count { it.dataAssegnazione == "2026-10-01" })
        assertEquals(listOf("PK-1", "PK-2"), snapshot.materie.map { it.pkMateria })
    }

    @Test
    fun envelope_mancante_da_schema_drift() {
        val bodyWithoutEntries = """{"${ArgoConfig.ENVELOPE_DATA}":{}}"""
        val error = assertFailsWith<DidupError.SchemaDrift> {
            parse(bodyWithoutEntries)
        }
        assertEquals(listOf(ArgoConfig.ENVELOPE_DATI), error.campiMancanti)
        assertEquals("campo atteso assente: ${ArgoConfig.ENVELOPE_DATI}", error.motivo)
    }

    @Test
    fun dati_vuoti_da_schema_drift() {
        val payload = """{"${ArgoConfig.ENVELOPE_DATA}":{"${ArgoConfig.ENVELOPE_DATI}":[]}}"""
        val error = assertFailsWith<DidupError.SchemaDrift> {
            parse(payload)
        }
        assertEquals("elenco ${ArgoConfig.ENVELOPE_DATI} vuoto", error.motivo)
        assertEquals(listOf(ArgoConfig.ENVELOPE_DATI), error.campiMancanti)
    }

    @Test
    fun dati_piu_voci_da_schema_drift() {
        val payload = buildJsonObject {
            put(
                ArgoConfig.ENVELOPE_DATA,
                buildJsonObject {
                    put(
                        ArgoConfig.ENVELOPE_DATI,
                        buildJsonArray {
                            add(dashboardEntry(lezioneCompleta(compiti(compito("Esercizio 1")))))
                            add(dashboardEntry(lezioneCompleta(compiti(compito("Esercizio 2")))))
                        },
                    )
                },
            )
        }.toString()
        val error = assertFailsWith<DidupError.SchemaDrift> {
            parse(payload)
        }
        assertEquals(
            "attesa una voce in ${ArgoConfig.ENVELOPE_DATI}, ricevute 2",
            error.motivo,
        )
        assertEquals(listOf(ArgoConfig.ENVELOPE_DATI), error.campiMancanti)
    }

    @Test
    fun registro_pieno_ma_zero_compiti_da_schema_drift() {
        val lezioneSenzaCompiti = lezioneCompleta(compiti())
        val error = assertFailsWith<DidupError.SchemaDrift> {
            parse(body(lezioneSenzaCompiti, lezioneSenzaCompiti))
        }
        assertTrue(error.campiMancanti.isEmpty())
        assertEquals(
            "2 voci in ${ArgoConfig.KEY_REGISTRO} e zero compiti estratti",
            error.motivo,
        )
    }

    @Test
    fun compiti_assente_su_una_lezione_da_schema_drift() {
        val withAssignments = lezioneCompleta(compiti(compito("Esercizio 1")))
        val withoutKey = lezioneCompleta()
        val error = assertFailsWith<DidupError.SchemaDrift> {
            parse(body(withAssignments, withoutKey))
        }
        assertEquals(listOf(ArgoConfig.KEY_COMPITI), error.campiMancanti)
    }

    @Test
    fun compito_senza_testo_da_schema_drift_con_motivo_distinto() {
        val elementWithoutText = buildJsonObject {
            put(ArgoConfig.KEY_DATA_CONSEGNA, JsonPrimitive("2026-10-04"))
        }
        val lessonMissingText = lezione(
            mapOf(
                ArgoConfig.KEY_DAT_GIORNO to JsonPrimitive("2026-10-01"),
                ArgoConfig.KEY_DOCENTE to JsonPrimitive("Prof Verdi"),
                ArgoConfig.KEY_MATERIA to JsonPrimitive("Italiano"),
                ArgoConfig.KEY_PK_MATERIA to JsonPrimitive("PK-2"),
            ),
            compiti(elementWithoutText),
        )
        val error = assertFailsWith<DidupError.SchemaDrift> {
            parse(body(lezioneCompleta(compiti(compito("Esercizio 1"))), lessonMissingText))
        }
        assertEquals("testo del compito vuoto o assente", error.motivo)
        assertEquals(listOf(ArgoConfig.KEY_COMPITO), error.campiMancanti)

        val blankText = assertFailsWith<DidupError.SchemaDrift> {
            parse(body(lezioneCompleta(compiti(compito("   ")))))
        }
        assertEquals("testo del compito vuoto o assente", blankText.motivo)
    }

    @Test
    fun compiti_presenti_ma_vuoti_non_da_schema_drift() {
        val withAssignments = lezioneCompleta(compiti(compito("Esercizio 1")))
        val emptyLesson = lezioneCompleta(compiti())
        val snapshot = parse(body(withAssignments, emptyLesson))
        assertEquals(1, snapshot.compiti.size)
        assertEquals("Esercizio 1", snapshot.compiti.single().testo)
    }

    @Test
    fun tre_campi_mancanti_da_schema_drift() {
        assertEquals(3, DashboardParser.SCHEMA_DRIFT_THRESHOLD)
        val lezioneScarna = lezioneSenzaMateriaEPk(compiti(compito("Esercizio 1", null)))
        val error = assertFailsWith<DidupError.SchemaDrift> { parse(body(lezioneScarna)) }
        assertEquals(
            listOf(
                ArgoConfig.KEY_MATERIA,
                ArgoConfig.KEY_PK_MATERIA,
                ArgoConfig.KEY_DATA_CONSEGNA,
            ),
            error.campiMancanti,
        )
        assertEquals(
            "campi attesi mancanti oltre soglia: " +
                "${ArgoConfig.KEY_MATERIA}, ${ArgoConfig.KEY_PK_MATERIA}, " +
                ArgoConfig.KEY_DATA_CONSEGNA,
            error.motivo,
        )
    }

    @Test
    fun due_campi_mancanti_va_a_bene() {
        val lezioneScarna = lezioneSenzaMateriaEPk(compiti(compito("Esercizio 1")))
        val snapshot = parse(body(lezioneScarna))
        assertEquals(1, snapshot.compiti.size)
        assertEquals("", snapshot.compiti.single().materia)
        assertEquals("", snapshot.compiti.single().pkMateria)
        assertTrue(snapshot.materie.isEmpty())
    }

    @Test
    fun data_consegna_vuota_non_conta_come_campo_mancante() {
        val lezioneConCampoVuoto = lezione(
            mapOf(
                ArgoConfig.KEY_DAT_GIORNO to JsonPrimitive("2026-09-30"),
                ArgoConfig.KEY_DOCENTE to JsonPrimitive("Prof Bianchi"),
                ArgoConfig.KEY_MATERIA to null,
                ArgoConfig.KEY_PK_MATERIA to null,
            ),
            compiti(compito("Esercizio 1", JsonPrimitive(""))),
        )
        val snapshot = parse(body(lezioneConCampoVuoto))
        assertEquals(1, snapshot.compiti.size)
        assertEquals(setOf(snapshot.compiti.single().chiave), snapshot.scadenzeMancanti)
    }

    @Test
    fun campo_extra_ignorado_senza_errore() {
        val snapshot = parse(
            body(
                lezione(
                    mapOf(
                        ArgoConfig.KEY_DAT_GIORNO to JsonPrimitive("2026-09-30"),
                        ArgoConfig.KEY_DOCENTE to JsonPrimitive("Prof Bianchi"),
                        ArgoConfig.KEY_MATERIA to JsonPrimitive("Matematica"),
                        ArgoConfig.KEY_PK_MATERIA to JsonPrimitive("PK-1"),
                    ),
                    compiti(compito("Esercizio 1")),
                    extra = mapOf("campo_nuovo_arrivato" to JsonPrimitive("sorpresona")),
                ),
            ),
        )
        assertEquals(1, snapshot.compiti.size)
        assertEquals("Esercizio 1", snapshot.compiti.single().testo)
    }

    @Test
    fun campo_null_ignorado_senza_errore() {
        val snapshot = parse(
            body(
                lezione(
                    mapOf(
                        ArgoConfig.KEY_DAT_GIORNO to JsonPrimitive("2026-09-30"),
                        ArgoConfig.KEY_DOCENTE to JsonNull,
                        ArgoConfig.KEY_MATERIA to JsonNull,
                        ArgoConfig.KEY_PK_MATERIA to JsonPrimitive("PK-1"),
                    ),
                    compiti(compito("Esercizio 1")),
                ),
            ),
        )
        assertEquals(1, snapshot.compiti.size)
        assertEquals("", snapshot.compiti.single().docente)
        assertEquals("", snapshot.compiti.single().materia)
    }

    @Test
    fun data_non_parseabile_da_schema_drift_con_valore_nel_messaggio() {
        val error = assertFailsWith<DidupError.SchemaDrift> {
            parse(
                body(
                    lezione(
                        mapOf(
                            ArgoConfig.KEY_DAT_GIORNO to JsonPrimitive("31/10/2026"),
                            ArgoConfig.KEY_DOCENTE to JsonPrimitive("Prof Bianchi"),
                            ArgoConfig.KEY_MATERIA to JsonPrimitive("Matematica"),
                            ArgoConfig.KEY_PK_MATERIA to JsonPrimitive("PK-1"),
                        ),
                        compiti(compito("Esercizio 1")),
                    ),
                ),
            )
        }
        assertContains(error.motivo, "31/10/2026")
        assertEquals(listOf(ArgoConfig.KEY_DAT_GIORNO), error.campiMancanti)
    }

    @Test
    fun data_consegna_non_parseabile_da_schema_drift_con_valore_nel_messaggio() {
        val error = assertFailsWith<DidupError.SchemaDrift> {
            parse(
                body(
                    lezioneCompleta(
                        compiti(compito("Esercizio 1", JsonPrimitive("31/10/2026"))),
                    ),
                ),
            )
        }
        assertContains(error.motivo, "31/10/2026")
        assertEquals(listOf(ArgoConfig.KEY_DATA_CONSEGNA), error.campiMancanti)
    }

    @Test
    fun parsing_supporta_campi_in_camel_case_dall_api_reale() {
        val payload = buildJsonObject {
            put(
                ArgoConfig.ENVELOPE_DATA,
                buildJsonObject {
                    put(
                        ArgoConfig.ENVELOPE_DATI,
                        buildJsonArray {
                            add(
                                buildJsonObject {
                                    put(
                                        ArgoConfig.KEY_REGISTRO,
                                        buildJsonArray {
                                            add(
                                                buildJsonObject {
                                                    put("datGiorno", JsonPrimitive("2026-10-04"))
                                                    put("pkMateria", JsonPrimitive("PK-101"))
                                                    put("materia", JsonPrimitive("Scienze"))
                                                    put("docente", JsonPrimitive("Prof Verdi"))
                                                    put(
                                                        "compiti",
                                                        buildJsonArray {
                                                            add(
                                                                buildJsonObject {
                                                                    put("compito", JsonPrimitive("Studiare capitolo 5"))
                                                                    put("dataConsegna", JsonPrimitive("2026-10-08"))
                                                                },
                                                            )
                                                        },
                                                    )
                                                },
                                            )
                                        },
                                    )
                                },
                            )
                        },
                    )
                },
            )
        }.toString()

        val snapshot = parse(payload)
        assertEquals(1, snapshot.compiti.size)
        val c = snapshot.compiti.single()
        assertEquals("Studiare capitolo 5", c.testo)
        assertEquals("2026-10-04", c.dataAssegnazione)
        assertEquals("2026-10-08", c.dataConsegna)
        assertEquals("PK-101", c.pkMateria)
        assertEquals("Scienze", c.materia)
        assertEquals("Prof Verdi", c.docente)
    }
}
