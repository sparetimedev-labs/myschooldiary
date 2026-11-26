package it.sparetimedevlabs.myschooldiary.didup

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import it.sparetimedevlabs.myschooldiary.model.NormalizzaTesto
import it.sparetimedevlabs.myschooldiary.security.CryptoPrimitives
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.datetime.Instant
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

class DiDUPClient(
    private val client: HttpClient,
    private val config: ArgoConfig,
    private val versioni: FornitoreVersioneArgo,
    private val payloadStore: PayloadGrezzoStore,
    private val clientIdGenerator: () -> String = { generaClientId() },
) {

    /**
     * Scarica la dashboard della prima scheda dell'account (compatibilità con account a singolo alunno).
     */
    suspend fun fetchDashboard(sessione: SessioneToken): String {
        if (AccountDemo.isDemoToken(sessione.accessToken)) {
            return AccountDemo.payloadDashboardPer(AccountDemo.ID_MARCO)
        }
        val loginBody = eseguiLogin(sessione)
        val schede = estraiSchedeLogin(loginBody)
        val prima = schede.first()
        return scaricaDashboard(sessione, prima.token, prima.codMin, prima.opzioni)
    }

    /**
     * Esegue `POST /login` e restituisce tutte le schede alunno valide dell'account.
     * Nome e identificativo arrivano da `GET /profilo` (best effort: in caso di errore si usa un
     * identificativo di ripiego basato sulla posizione).
     */
    suspend fun fetchProfiliAlunni(sessione: SessioneToken): List<ProfiloAlunno> {
        if (AccountDemo.isDemoToken(sessione.accessToken)) {
            return AccountDemo.PROFILI
        }
        val schede = estraiSchedeLogin(eseguiLogin(sessione))
        val clientVersion = versioni.versionePerHeader()
        val dataScadenza = ArgoConfig.dataHeader(Instant.fromEpochMilliseconds(sessione.scadeIl))
        val profili = mutableListOf<ProfiloAlunno>()
        val visti = mutableSetOf<String>()
        for ((indice, scheda) in schede.withIndex()) {
            if (scheda.disabilitata) continue
            val anagrafica = leggiAnagrafica(sessione, scheda, clientVersion, dataScadenza)
            val alunnoId = anagrafica?.id?.let { "${scheda.codMin}_$it" }
                ?: anagrafica?.nominativo?.takeIf { it.isNotBlank() }
                    ?.let { "${scheda.codMin}_${NormalizzaTesto.normalizza(it).replace(' ', '-')}" }
                ?: "${scheda.codMin}_p$indice"
            if (!visti.add(alunnoId)) continue
            profili += ProfiloAlunno(
                alunnoId = alunnoId,
                nominativo = anagrafica?.nominativo?.takeIf { it.isNotBlank() } ?: "Alunno ${indice + 1}",
                descrizioneScuola = anagrafica?.descrizione.orEmpty(),
                token = scheda.token,
                codMin = scheda.codMin,
                opzioni = scheda.opzioni,
            )
        }
        if (profili.isEmpty()) {
            throw DidupError.SchemaDrift("Login applicativo: nessun profilo attivo", listOf("data"))
        }
        return profili
    }

    suspend fun fetchDashboard(sessione: SessioneToken, profilo: ProfiloAlunno): String {
        if (AccountDemo.isDemoToken(sessione.accessToken) || AccountDemo.isDemoToken(profilo.token)) {
            return AccountDemo.payloadDashboardPer(profilo.alunnoId)
        }
        return scaricaDashboard(sessione, profilo.token, profilo.codMin, profilo.opzioni)
    }

    private suspend fun eseguiLogin(sessione: SessioneToken): String {
        val clientVersion = versioni.versionePerHeader()
        val dataScadenza = ArgoConfig.dataHeader(Instant.fromEpochMilliseconds(sessione.scadeIl))
        val loginUrl = buildUrl(config.apiBase, config.pathLogin)
        val loginBodyJson = buildJsonObject {
            put("lista-opzioni-notifiche", JsonPrimitive("{}"))
            put("lista-x-auth-token", JsonPrimitive("[]"))
            put("clientID", JsonPrimitive(clientIdGenerator()))
        }.toString()

        val loginResponse = eseguiHttp {
            client.post(loginUrl) {
                contentType(ContentType.Application.Json)
                header(HttpHeaders.Accept, "application/json")
                header(ArgoConfig.HEADER_AUTHORIZATION, "Bearer ${sessione.accessToken}")
                header(ArgoConfig.HEADER_CLIENT_VERSION, clientVersion)
                header(ArgoConfig.HEADER_DATE_EXPIRY, dataScadenza)
                setBody(loginBodyJson)
            }
        }
        validaRispostaHttp(loginResponse)
        return eseguiHttpCorpo { loginResponse.bodyAsText() }
    }

    private suspend fun leggiAnagrafica(
        sessione: SessioneToken,
        scheda: SchedaLogin,
        clientVersion: String,
        dataScadenza: String,
    ): AnagraficaAlunno? {
        return try {
            val url = buildUrl(config.apiBase, config.pathProfilo)
            val risposta = client.get(url) {
                header(HttpHeaders.Accept, "application/json")
                header(ArgoConfig.HEADER_AUTHORIZATION, "Bearer ${sessione.accessToken}")
                header(ArgoConfig.HEADER_CLIENT_VERSION, clientVersion)
                header(ArgoConfig.HEADER_DATE_EXPIRY, dataScadenza)
                header(ArgoConfig.HEADER_AUTH_TOKEN, scheda.token)
                header(ArgoConfig.HEADER_COD_MIN, scheda.codMin)
            }
            if (risposta.status.value !in 200..299) return null
            val root = Json.parseToJsonElement(risposta.bodyAsText()) as? JsonObject ?: return null
            val alunno = ((root["data"] as? JsonObject)?.get("alunno")) as? JsonObject ?: return null
            fun campo(vararg chiavi: String): String? = chiavi.firstNotNullOfOrNull { k ->
                (alunno[k] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content?.trim()?.takeIf { it.isNotEmpty() }
            }
            val nome = campo("nome", "NOME")
            val cognome = campo("cognome", "COGNOME")
            val nominativo = campo("nominativo", "NOMINATIVO")
                ?: listOfNotNull(nome, cognome).joinToString(" ")
            AnagraficaAlunno(
                id = campo("prgAlunno", "PRG_ALUNNO", "pkAlunno", "pk", "PK_ALUNNO"),
                nominativo = nominativo,
                descrizione = campo("desClasse", "desScuola", "DES_CLASSE", "DES_SCUOLA").orEmpty(),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun scaricaDashboard(
        sessione: SessioneToken,
        token: String,
        codMin: String,
        opzioni: Map<String, String>,
    ): String {
        val clientVersion = versioni.versionePerHeader()
        val dataScadenza = ArgoConfig.dataHeader(Instant.fromEpochMilliseconds(sessione.scadeIl))
        val opzioniJsonString = JsonObject(opzioni.mapValues { JsonPrimitive(it.value) }).toString()
        val dashboardBodyJson = buildJsonObject {
            put("dataultimoaggiornamento", JsonPrimitive("2000-01-01 00:00:00.000"))
            put("opzioni", JsonPrimitive(opzioniJsonString))
        }.toString()

        val dashboardUrl = buildUrl(config.apiBase, config.pathDashboard)
        val dashboardResponse = eseguiHttp {
            client.post(dashboardUrl) {
                contentType(ContentType.Application.Json)
                header(HttpHeaders.Accept, "application/json")
                header(ArgoConfig.HEADER_AUTHORIZATION, "Bearer ${sessione.accessToken}")
                header(ArgoConfig.HEADER_CLIENT_VERSION, clientVersion)
                header(ArgoConfig.HEADER_DATE_EXPIRY, dataScadenza)
                header(ArgoConfig.HEADER_AUTH_TOKEN, token)
                header(ArgoConfig.HEADER_COD_MIN, codMin)
                setBody(dashboardBodyJson)
            }
        }

        validaRispostaHttp(dashboardResponse)
        val body = eseguiHttpCorpo { dashboardResponse.bodyAsText() }
        verificaSuccessCorpo(body)
        payloadStore.salva(body)
        return body
    }

    private fun validaRispostaHttp(response: HttpResponse) {
        val code = response.status.value
        when {
            code in 200..299 -> return
            code == 401 || code == 403 -> throw DidupError.SessioneScaduta
            code == 429 -> {
                val retryAfter = response.headers[ArgoConfig.HEADER_RETRY_AFTER]?.toLongOrNull()
                throw DidupError.TroppeRichieste(retryAfter)
            }
            code == 410 -> throw DidupError.VersioneObsoleta(null)
            else -> throw DidupError.Altro(code)
        }
    }

    private fun verificaSuccessCorpo(body: String, httpStatus: Int? = null) {
        val root = try {
            Json.parseToJsonElement(body) as? JsonObject
        } catch (_: Exception) {
            null
        } ?: return

        verificaSuccessoJson(root, httpStatus)
    }

    private suspend fun eseguiHttp(block: suspend () -> HttpResponse): HttpResponse {
        return try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: DidupError) {
            throw e
        } catch (e: Exception) {
            throw DidupError.ReteAssente(e::class.simpleName ?: "NetworkError")
        }
    }

    private suspend fun eseguiHttpCorpo(block: suspend () -> String): String {
        return try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: DidupError) {
            throw e
        } catch (e: Exception) {
            throw DidupError.ReteAssente(e::class.simpleName ?: "NetworkError")
        }
    }

    companion object {
        private const val ALPHANUMERIC = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"

        fun generaClientId(length: Int = 163): String {
            val randomBytes = CryptoPrimitives.secureRandomBytes(length)
            val sb = StringBuilder(length)
            for (i in 0 until length) {
                val idx = (randomBytes[i].toInt() and 0xFF) % ALPHANUMERIC.length
                sb.append(ALPHANUMERIC[idx])
            }
            return sb.toString()
        }

        fun buildUrl(base: String, path: String): String =
            "${base.trimEnd('/')}/${path.trimStart('/')}"
    }
}

private data class SchedaLogin(
    val token: String,
    val codMin: String,
    val opzioni: Map<String, String>,
    val disabilitata: Boolean,
)

private data class AnagraficaAlunno(
    val id: String?,
    val nominativo: String,
    val descrizione: String,
)

private fun verificaSuccessoJson(root: JsonObject, httpStatus: Int?) {
    val success = (root["success"] as? JsonPrimitive)?.content?.toBooleanStrictOrNull()
    if (success == false) {
        val msg = (root["msg"] as? JsonPrimitive)?.content.orEmpty()
        if (msg.contains("autentica", ignoreCase = true) ||
            msg.contains("session", ignoreCase = true) ||
            msg.contains("token", ignoreCase = true) ||
            msg.contains("scadut", ignoreCase = true)
        ) {
            throw DidupError.SessioneScaduta
        } else {
            throw DidupError.Altro(httpStatus)
        }
    }
}

private fun estraiSchedeLogin(body: String): List<SchedaLogin> {
    val root = try {
        Json.parseToJsonElement(body) as? JsonObject
    } catch (e: SerializationException) {
        throw DidupError.SchemaDrift("Risposta login non in formato JSON: ${e.message}", emptyList())
    } ?: throw DidupError.SchemaDrift("Risposta login non è un JSON Object", emptyList())

    verificaSuccessoJson(root, 200)

    val dataArray = root["data"] as? JsonArray
    if (dataArray == null || dataArray.isEmpty()) {
        throw DidupError.SchemaDrift("Login applicativo: nessun profilo restituito", listOf("data"))
    }
    return dataArray.map { elemento ->
        val scheda = elemento as? JsonObject
            ?: throw DidupError.SchemaDrift("Login applicativo: profilo non valido", listOf("data"))
        val token = (scheda["token"] as? JsonPrimitive)?.content
            ?: throw DidupError.SchemaDrift("Login applicativo: token assente", listOf("token"))
        val codMin = (scheda["codMin"] as? JsonPrimitive)?.content
            ?: throw DidupError.SchemaDrift("Login applicativo: codMin assente", listOf("codMin"))

        val opzioniMap = mutableMapOf<String, String>()
        val opzioniElement = scheda["opzioni"]
        if (opzioniElement is JsonArray) {
            for (elem in opzioniElement) {
                if (elem is JsonObject) {
                    val k = (elem["chiave"] as? JsonPrimitive)?.content
                    val v = (elem["valore"] as? JsonPrimitive)?.content ?: ""
                    if (!k.isNullOrBlank()) {
                        opzioniMap[k] = v
                    }
                }
            }
        }
        val disabilitata = (scheda["profiloDisabilitato"] as? JsonPrimitive)?.content?.toBooleanStrictOrNull() == true
        SchedaLogin(token, codMin, opzioniMap, disabilitata)
    }
}
