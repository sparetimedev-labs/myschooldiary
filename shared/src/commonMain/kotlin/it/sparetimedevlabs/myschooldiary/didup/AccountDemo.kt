package it.sparetimedevlabs.myschooldiary.didup

import it.sparetimedevlabs.myschooldiary.data.diario.RigaOrario
import it.sparetimedevlabs.myschooldiary.model.domaniScolastico
import it.sparetimedevlabs.myschooldiary.model.oggi
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.plus
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Gestore dell'account dimostrativo multi-alunno per ambienti di test ed emulatore.
 * Si attiva inserendo il codice scuola "DEMO" (con qualsiasi username e password).
 */
object AccountDemo {
    const val CODICE_SCUOLA = "DEMO"
    const val TOKEN_DEMO_PREFIX = "DEMO_"
    const val ID_MARCO = "DEMO_marco"
    const val ID_GIULIA = "DEMO_giulia"

    fun isDemo(codiceScuola: String?): Boolean =
        codiceScuola?.trim()?.equals(CODICE_SCUOLA, ignoreCase = true) == true

    fun isDemoToken(token: String?): Boolean =
        token?.startsWith(TOKEN_DEMO_PREFIX) == true

    val PROFILI: List<ProfiloAlunno> = listOf(
        ProfiloAlunno(
            alunnoId = ID_MARCO,
            nominativo = "Marco Rossi",
            descrizioneScuola = "Classe 2B - Scuola Secondaria",
            token = "${TOKEN_DEMO_PREFIX}marco",
            codMin = CODICE_SCUOLA,
        ),
        ProfiloAlunno(
            alunnoId = ID_GIULIA,
            nominativo = "Giulia Rossi",
            descrizioneScuola = "Classe 4A - Scuola Primaria",
            token = "${TOKEN_DEMO_PREFIX}giulia",
            codMin = CODICE_SCUOLA,
        )
    )

    fun creaSessioneDemo(): SessioneToken = SessioneToken(
        accessToken = "${TOKEN_DEMO_PREFIX}access_token",
        refreshToken = "${TOKEN_DEMO_PREFIX}refresh_token",
        scadeIl = 4102444800000L, // 2100-01-01
        scope = "openid"
    )

    fun payloadDashboardPer(alunnoId: String): String {
        val oggiData = oggi()
        val domaniData = domaniScolastico(oggiData)
        val dopodomaniData = domaniData.plus(1, DateTimeUnit.DAY)
        val ieriData = oggiData.plus(-1, DateTimeUnit.DAY)

        return when (alunnoId) {
            ID_GIULIA -> buildDashboardJson(
                lezione("ING", "Inglese", "Prof.ssa Smith", ieriData.toString(), "Unit 3: vocabulary & exercises p. 32", domaniData.toString()),
                lezione("ART", "Arte e Immagine", "Prof. Gialli", ieriData.toString(), "Disegnare paesaggio autunnale a tempera", domaniData.toString()),
                lezione("MUS", "Musica", "Prof. Verdi", oggiData.toString(), "Esercitarsi con il flauto dolce a pag. 18", dopodomaniData.toString()),
                lezione("GEO", "Geografia", "Prof. Neri", ieriData.toString(), "La regione alpina: riassunto e cartina", oggiData.toString())
            )
            else -> buildDashboardJson( // Default Marco
                lezione("MAT", "Matematica", "Prof.ssa Bianchi", ieriData.toString(), "Esercizi geometria pag. 124 n. 5, 6, 7", domaniData.toString()),
                lezione("ITA", "Italiano", "Prof. Rossi", ieriData.toString(), "Leggere cap. 4 Promessi Sposi e fare riassunto", domaniData.toString()),
                lezione("SCI", "Scienze", "Prof. Blu", oggiData.toString(), "Ripassare il sistema solare pag. 80-95", dopodomaniData.toString()),
                lezione("STO", "Storia", "Prof. Rossi", ieriData.toString(), "Studiare la Rivoluzione Francese", oggiData.toString())
            )
        }
    }

    val ORARIO_MARCO = listOf(
        RigaOrario(1, 1, "Matematica"),
        RigaOrario(1, 2, "Italiano"),
        RigaOrario(1, 3, "Scienze"),
        RigaOrario(2, 1, "Storia"),
        RigaOrario(2, 2, "Matematica"),
        RigaOrario(2, 3, "Italiano"),
        RigaOrario(3, 1, "Scienze"),
        RigaOrario(3, 2, "Storia"),
        RigaOrario(3, 3, "Matematica"),
        RigaOrario(4, 1, "Italiano"),
        RigaOrario(4, 2, "Scienze"),
        RigaOrario(4, 3, "Storia"),
        RigaOrario(5, 1, "Matematica"),
        RigaOrario(5, 2, "Italiano"),
        RigaOrario(5, 3, "Scienze"),
    )

    val ORARIO_GIULIA = listOf(
        RigaOrario(1, 1, "Inglese"),
        RigaOrario(1, 2, "Arte e Immagine"),
        RigaOrario(1, 3, "Musica"),
        RigaOrario(2, 1, "Geografia"),
        RigaOrario(2, 2, "Inglese"),
        RigaOrario(2, 3, "Arte e Immagine"),
        RigaOrario(3, 1, "Musica"),
        RigaOrario(3, 2, "Geografia"),
        RigaOrario(3, 3, "Inglese"),
        RigaOrario(4, 1, "Arte e Immagine"),
        RigaOrario(4, 2, "Musica"),
        RigaOrario(4, 3, "Geografia"),
        RigaOrario(5, 1, "Inglese"),
        RigaOrario(5, 2, "Arte e Immagine"),
        RigaOrario(5, 3, "Musica"),
    )

    private fun lezione(
        pk: String,
        materia: String,
        docente: String,
        dataAssegnazione: String,
        compito: String,
        dataConsegna: String
    ) = buildJsonObject {
        put("datGiorno", dataAssegnazione)
        put("materia", materia)
        put("pkMateria", pk)
        put("docente", docente)
        put("compiti", buildJsonArray {
            add(buildJsonObject {
                put("compito", compito)
                put("data_consegna", dataConsegna)
            })
        })
    }

    private fun buildDashboardJson(vararg lezioni: kotlinx.serialization.json.JsonObject): String = buildJsonObject {
        put("data", buildJsonObject {
            put("dati", buildJsonArray {
                add(buildJsonObject {
                    put("registro", buildJsonArray {
                        lezioni.forEach { add(it) }
                    })
                })
            })
        })
    }.toString()
}
