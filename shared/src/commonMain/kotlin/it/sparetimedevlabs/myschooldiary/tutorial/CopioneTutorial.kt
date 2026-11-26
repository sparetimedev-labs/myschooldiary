package it.sparetimedevlabs.myschooldiary.tutorial

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json

@Serializable(with = AzioneTutorialSerializer::class)
enum class AzioneTutorial {
    TAP,
    NESSUNA
}

object AzioneTutorialSerializer : KSerializer<AzioneTutorial> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("it.sparetimedevlabs.myschooldiary.tutorial.AzioneTutorial", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: AzioneTutorial) {
        encoder.encodeString(value.name.lowercase())
    }

    override fun deserialize(decoder: Decoder): AzioneTutorial {
        val s = decoder.decodeString().trim().lowercase()
        return when (s) {
            "tap" -> AzioneTutorial.TAP
            "nessuna" -> AzioneTutorial.NESSUNA
            else -> throw SerializationException("Azione tutorial non valida: '$s'. Atteso 'tap' o 'nessuna'.")
        }
    }
}

@Serializable
data class PassoTutorial(
    val testo: String,
    val schermata: String,
    val bersaglio: String? = null,
    val azione: AzioneTutorial,
    val sfocato: Boolean = false
)

object CopioneTutorial {
    private val jsonParser = Json { ignoreUnknownKeys = true }

    fun parse(json: String): List<PassoTutorial> {
        val trimmed = json.trim()
        require(trimmed.isNotEmpty()) { "Il JSON del copione non può essere vuoto" }

        return try {
            if (trimmed.startsWith("[")) {
                jsonParser.decodeFromString<List<PassoTutorial>>(trimmed)
            } else {
                throw IllegalArgumentException("Formato JSON del copione non valido: atteso un array '['")
            }
        } catch (e: Exception) {
            if (e is IllegalArgumentException && e.message?.contains("copione non valido") == true) {
                throw e
            }
            throw IllegalArgumentException("Errore durante il parsing del copione tutorial: ${e.message}", e)
        }
    }

    @OptIn(org.jetbrains.compose.resources.ExperimentalResourceApi::class)
    suspend fun carica(): List<PassoTutorial> {
        val bytes = myschooldiary.shared.generated.resources.Res.readBytes("files/tutorial.json")
        return parse(bytes.decodeToString())
    }
}
