package it.sparetimedevlabs.myschooldiary.didup

import it.sparetimedevlabs.myschooldiary.model.ChiaveCompito
import it.sparetimedevlabs.myschooldiary.model.CompitoDiario
import it.sparetimedevlabs.myschooldiary.model.MateriaVista
import it.sparetimedevlabs.myschooldiary.model.NormalizzaTesto
import it.sparetimedevlabs.myschooldiary.model.SnapshotSincronizzazione
import kotlinx.datetime.LocalDate
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

object DashboardParser {

    const val SCHEMA_DRIFT_THRESHOLD = 3

    fun parse(body: String): SnapshotSincronizzazione {
        val root = parseObject(body)
        val dataNode = root[ArgoConfig.ENVELOPE_DATA] as? JsonObject
            ?: throw absent(ArgoConfig.ENVELOPE_DATA)
        val entries = dataNode[ArgoConfig.ENVELOPE_DATI] as? JsonArray
            ?: throw absent(ArgoConfig.ENVELOPE_DATI)
        if (entries.isEmpty()) {
            throw DidupError.SchemaDrift(
                "elenco ${ArgoConfig.ENVELOPE_DATI} vuoto",
                listOf(ArgoConfig.ENVELOPE_DATI),
            )
        }
        if (entries.size > 1) {
            throw DidupError.SchemaDrift(
                "attesa una voce in ${ArgoConfig.ENVELOPE_DATI}, ricevute ${entries.size}",
                listOf(ArgoConfig.ENVELOPE_DATI),
            )
        }
        val dashboardEntry = entries.first() as? JsonObject
            ?: throw DidupError.SchemaDrift(
                "prima voce di ${ArgoConfig.ENVELOPE_DATI} non è un oggetto",
                listOf(ArgoConfig.ENVELOPE_DATI),
            )
        val lessons = dashboardEntry[ArgoConfig.KEY_REGISTRO] as? JsonArray
            ?: throw absent(ArgoConfig.KEY_REGISTRO)

        val compiti = mutableListOf<CompitoDiario>()
        val materie = linkedMapOf<String, MateriaVista>()
        val scadenzeMancanti = mutableSetOf<String>()

        for (lessonElement in lessons) {
            val lesson = lessonElement as? JsonObject ?: JsonObject(emptyMap())
            val missingFields = mutableListOf<String>()

            val datGiorno = lesson.stringValue(ArgoConfig.KEY_DAT_GIORNO_CAMEL)
                ?: lesson.stringValue(ArgoConfig.KEY_DAT_GIORNO)
            val dataAssegnazione = if (datGiorno.isNullOrBlank()) {
                missingFields += ArgoConfig.KEY_DAT_GIORNO
                ""
            } else {
                parseDate(datGiorno, ArgoConfig.KEY_DAT_GIORNO)
            }

            val materia = lesson.stringValue(ArgoConfig.KEY_MATERIA)
            if (materia.isNullOrBlank()) missingFields += ArgoConfig.KEY_MATERIA

            val pkMateria = lesson.stringValue(ArgoConfig.KEY_PK_MATERIA_CAMEL)
                ?: lesson.stringValue(ArgoConfig.KEY_PK_MATERIA)
            if (pkMateria.isNullOrBlank()) missingFields += ArgoConfig.KEY_PK_MATERIA

            val docente = lesson.stringValue(ArgoConfig.KEY_DOCENTE) ?: ""

            val assignments = lesson[ArgoConfig.KEY_COMPITI] as? JsonArray
                ?: throw absent(ArgoConfig.KEY_COMPITI)
            var hasDeadlineKey = true
            for (assignmentElement in assignments) {
                val assignmentText = assignmentElement.stringValue(ArgoConfig.KEY_COMPITO)
                if (assignmentText == null || NormalizzaTesto.normalizza(assignmentText).isBlank()) {
                    throw DidupError.SchemaDrift(
                        "testo del compito vuoto o assente",
                        listOf(ArgoConfig.KEY_COMPITO),
                    )
                }
                val hasKey = assignmentElement.hasKey(ArgoConfig.KEY_DATA_CONSEGNA_CAMEL) ||
                    assignmentElement.hasKey(ArgoConfig.KEY_DATA_CONSEGNA)
                if (!hasKey) {
                    hasDeadlineKey = false
                    continue
                }
                val deadline = assignmentElement.stringValue(ArgoConfig.KEY_DATA_CONSEGNA_CAMEL)
                    ?: assignmentElement.stringValue(ArgoConfig.KEY_DATA_CONSEGNA).orEmpty()
                if (deadline.isNotEmpty()) parseDate(deadline, ArgoConfig.KEY_DATA_CONSEGNA)
            }
            if (!hasDeadlineKey) missingFields += ArgoConfig.KEY_DATA_CONSEGNA

            if (missingFields.size >= SCHEMA_DRIFT_THRESHOLD) {
                throw DidupError.SchemaDrift(
                    "campi attesi mancanti oltre soglia: ${missingFields.joinToString()}",
                    missingFields,
                )
            }

            if (!materia.isNullOrBlank() && !pkMateria.isNullOrBlank()) {
                if (!materie.containsKey(pkMateria)) {
                    materie[pkMateria] = MateriaVista(pkMateria, materia)
                }
            }

            for (assignmentElement in assignments) {
                val assignment = assignmentElement as? JsonObject ?: continue
                val testo = assignment.stringValue(ArgoConfig.KEY_COMPITO) ?: continue
                val dataConsegna = assignment.stringValue(ArgoConfig.KEY_DATA_CONSEGNA_CAMEL)
                    ?: assignment.stringValue(ArgoConfig.KEY_DATA_CONSEGNA)
                    ?: ""
                val chiave = ChiaveCompito.calcola(dataAssegnazione, pkMateria ?: "", testo)
                compiti += CompitoDiario(
                    chiave = chiave,
                    dataConsegna = dataConsegna,
                    dataAssegnazione = dataAssegnazione,
                    pkMateria = pkMateria ?: "",
                    materia = materia ?: "",
                    testo = testo,
                    docente = docente,
                )
                if (dataConsegna.isEmpty()) scadenzeMancanti += chiave
            }
        }

        if (lessons.isNotEmpty() && compiti.isEmpty()) {
            throw DidupError.SchemaDrift(
                "${lessons.size} voci in ${ArgoConfig.KEY_REGISTRO} e zero compiti estratti",
                emptyList(),
            )
        }

        return SnapshotSincronizzazione(compiti, materie.values.toList(), scadenzeMancanti)
    }

    private fun parseObject(body: String): JsonObject = try {
        Json.parseToJsonElement(body) as? JsonObject
    } catch (_: SerializationException) {
        null
    } ?: throw DidupError.SchemaDrift("corpo non JSON", emptyList())

    private fun parseDate(value: String, field: String): String = try {
        LocalDate.parse(value)
        value
    } catch (_: IllegalArgumentException) {
        throw DidupError.SchemaDrift("data non parseabile: $value", listOf(field))
    }

    private fun absent(field: String): DidupError.SchemaDrift =
        DidupError.SchemaDrift("campo atteso assente: $field", listOf(field))

    private fun JsonElement.stringValue(field: String): String? {
        val json = this as? JsonObject ?: return null
        val value = json[field] ?: return null
        if (value is JsonNull) return null
        return (value as? JsonPrimitive)?.content
    }

    private fun JsonElement.hasKey(field: String): Boolean {
        val json = this as? JsonObject ?: return false
        val value = json[field]
        return value != null && value !is JsonNull
    }
}
