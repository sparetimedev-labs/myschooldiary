package it.sparetimedevlabs.myschooldiary.didup

import io.ktor.client.HttpClient
import io.ktor.client.request.forms.submitForm
import io.ktor.client.statement.bodyAsText
import io.ktor.http.parameters
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.datetime.Clock
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

open class ScambioToken(
    private val client: HttpClient,
    private val config: ArgoConfig,
    private val clock: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) {

    open suspend fun scambia(code: String, verifier: String): SessioneToken {
        if (code == "DEMO_CODE") {
            return AccountDemo.creaSessioneDemo()
        }
        val risposta = try {
            client.submitForm(
                url = config.oauthTokenUrl,
                formParameters = parameters {
                    append(ArgoConfig.KEY_CODE, code)
                    append(ArgoConfig.KEY_GRANT_TYPE, ArgoConfig.VALUE_GRANT_AUTHORIZATION_CODE)
                    append(ArgoConfig.KEY_REDIRECT_URI, config.redirectUri)
                    append(ArgoConfig.KEY_CODE_VERIFIER, verifier)
                    append(ArgoConfig.KEY_CLIENT_ID, config.clientId)
                },
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: DidupError) {
            throw e
        } catch (e: Exception) {
            throw DidupError.ReteAssente(e::class.simpleName ?: "NetworkError")
        }

        if (risposta.status.value !in 200..299) {
            throw DidupError.FlussoCambiato("token-endpoint")
        }

        val corpoRisposta = try {
            risposta.bodyAsText()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw DidupError.ReteAssente(e::class.simpleName ?: "NetworkError")
        }

        val oggetto = parseJson(corpoRisposta)
            ?: throw DidupError.Altro(risposta.status.value)
        val accessToken = oggetto.testo(ArgoConfig.KEY_ACCESS_TOKEN)
            ?: throw DidupError.FlussoCambiato("access-token")
        val expiresIn = oggetto.testo(ArgoConfig.KEY_EXPIRES_IN)?.toLongOrNull()
            ?: throw DidupError.FlussoCambiato("expires-in")
        val refreshToken = oggetto.testo(ArgoConfig.KEY_REFRESH_TOKEN)
        val scope = oggetto.testo(ArgoConfig.KEY_SCOPE) ?: ""
        val scadeIl = clock() + expiresIn * 1000
        return SessioneToken(accessToken, refreshToken, scadeIl, scope)
    }

    open suspend fun rinnova(refreshToken: String, scopePrecedente: String = ""): SessioneToken {
        val scopeDaInviare = scopePrecedente.ifBlank { config.scopes.joinToString(" ") }
        val risposta = try {
            client.submitForm(
                url = config.oauthTokenUrl,
                formParameters = parameters {
                    append(ArgoConfig.KEY_GRANT_TYPE, ArgoConfig.VALUE_GRANT_REFRESH_TOKEN)
                    append(ArgoConfig.KEY_REFRESH_TOKEN, refreshToken)
                    append(ArgoConfig.KEY_CLIENT_ID, config.clientId)
                    append(ArgoConfig.KEY_SCOPE, scopeDaInviare)
                },
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: DidupError) {
            throw e
        } catch (e: Exception) {
            throw DidupError.ReteAssente(e::class.simpleName ?: "NetworkError")
        }

        if (risposta.status.value !in 200..299) {
            val code = risposta.status.value
            if (code == 400 || code == 401 || code == 403) {
                throw DidupError.SessioneScaduta
            }
            throw DidupError.FlussoCambiato("token-refresh-endpoint")
        }

        val corpoRisposta = try {
            risposta.bodyAsText()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw DidupError.ReteAssente(e::class.simpleName ?: "NetworkError")
        }

        val oggetto = parseJson(corpoRisposta)
            ?: throw DidupError.Altro(risposta.status.value)
        val accessToken = oggetto.testo(ArgoConfig.KEY_ACCESS_TOKEN)
            ?: throw DidupError.FlussoCambiato("access-token")
        val expiresIn = oggetto.testo(ArgoConfig.KEY_EXPIRES_IN)?.toLongOrNull()
            ?: throw DidupError.FlussoCambiato("expires-in")
        val nuovoRefreshToken = oggetto.testo(ArgoConfig.KEY_REFRESH_TOKEN)?.takeIf { it.isNotBlank() } ?: refreshToken
        val nuovoScope = oggetto.testo(ArgoConfig.KEY_SCOPE)?.takeIf { it.isNotBlank() } ?: scopePrecedente
        val scadeIl = clock() + expiresIn * 1000
        return SessioneToken(accessToken, nuovoRefreshToken, scadeIl, nuovoScope)
    }

    private fun parseJson(corpo: String): JsonObject? = try {
        Json.parseToJsonElement(corpo) as? JsonObject
    } catch (_: SerializationException) {
        null
    }

    private fun JsonObject.testo(chiave: String): String? {
        val elemento = this[chiave] ?: return null
        if (elemento is JsonNull) return null
        return (elemento as? JsonPrimitive)?.content
    }
}
