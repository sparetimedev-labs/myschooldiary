package it.sparetimedevlabs.myschooldiary.data

import it.sparetimedevlabs.myschooldiary.data.diario.RigaOrario
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@Serializable
data class PayloadCondivisioneOrario(
    val versione: Int = CondivisioneOrario.VERSIONE_CONFIGURAZIONE,
    val orario: List<RigaOrarioCondivisa>
)

@Serializable
data class RigaOrarioCondivisa(
    val giorno: Int,
    val slot: Int,
    val materia: String
)

sealed interface EsitoValidazioneOrario {
    data class Valido(val righe: List<RigaOrario>) : EsitoValidazioneOrario
    data class Invalido(val errore: String) : EsitoValidazioneOrario
}

object CondivisioneOrario {
    const val VERSIONE_CONFIGURAZIONE = 1
    const val ESTENSIONE_FILE = ".mydiary"
    const val NOME_FILE_DEFAULT = "orario_scolastico.mydiary"

    private val jsonConfig = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun serializza(orario: List<RigaOrario>): String {
        val righeCondivise = orario.map {
            RigaOrarioCondivisa(
                giorno = it.giorno,
                slot = it.slot,
                materia = it.materia
            )
        }
        val payload = PayloadCondivisioneOrario(
            versione = VERSIONE_CONFIGURAZIONE,
            orario = righeCondivise
        )
        return jsonConfig.encodeToString(payload)
    }

    fun valida(json: String): EsitoValidazioneOrario {
        val parsed = try {
            jsonConfig.parseToJsonElement(json)
        } catch (e: Exception) {
            return EsitoValidazioneOrario.Invalido("JSON non valido: ${e.message}")
        }

        if (parsed !is JsonObject) {
            return EsitoValidazioneOrario.Invalido("Il file deve contenere un oggetto JSON")
        }

        // Verifica metadato versione (supporta 'versione' e fallback 'version')
        val versioneElement = parsed["versione"]?.jsonPrimitive?.intOrNull
            ?: parsed["version"]?.jsonPrimitive?.intOrNull

        if (versioneElement == null) {
            return EsitoValidazioneOrario.Invalido("Campo 'versione' mancante o non valido")
        }

        if (versioneElement > VERSIONE_CONFIGURAZIONE) {
            return EsitoValidazioneOrario.Invalido(
                "Versione dello schema $versioneElement non supportata (versione massima: $VERSIONE_CONFIGURAZIONE): " +
                    "il file è stato creato da una versione più recente dell'app, aggiorna l'app"
            )
        }
        if (versioneElement < 1) {
            return EsitoValidazioneOrario.Invalido("Versione dello schema $versioneElement non valida")
        }

        if (!parsed.containsKey("orario")) {
            return EsitoValidazioneOrario.Invalido("Campo 'orario' mancante")
        }

        val arrayOrario = try {
            parsed["orario"]?.jsonArray
        } catch (_: Exception) {
            null
        } ?: return EsitoValidazioneOrario.Invalido("Il campo 'orario' deve essere un array")

        val righe = mutableListOf<RigaOrario>()
        for (elemento in arrayOrario) {
            val obj = try {
                elemento.jsonObject
            } catch (_: Exception) {
                return EsitoValidazioneOrario.Invalido("Gli elementi di 'orario' devono essere oggetti JSON")
            }

            val giorno = obj["giorno"]?.jsonPrimitive?.intOrNull
                ?: return EsitoValidazioneOrario.Invalido("Elemento orario senza 'giorno' valido")
            val slot = obj["slot"]?.jsonPrimitive?.intOrNull
                ?: return EsitoValidazioneOrario.Invalido("Elemento orario senza 'slot' valido")
            val materia = obj["materia"]?.jsonPrimitive?.content
                ?: return EsitoValidazioneOrario.Invalido("Elemento orario senza 'materia' valida")

            if (materia.isNotBlank()) {
                righe.add(RigaOrario(giorno = giorno, slot = slot, materia = materia.trim()))
            }
        }

        return EsitoValidazioneOrario.Valido(righe)
    }
}
