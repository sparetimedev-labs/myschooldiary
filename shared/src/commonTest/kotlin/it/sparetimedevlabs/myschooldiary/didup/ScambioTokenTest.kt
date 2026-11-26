package it.sparetimedevlabs.myschooldiary.didup

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.Headers
import io.ktor.http.HeadersBuilder
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.utils.io.ByteReadChannel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class ScambioTokenTest {
    private val recordedRequests = mutableListOf<HttpRequestData>()
    private val responseQueue = mutableListOf<MockHttpResponseData>()
    private var simulatedNetworkError: Throwable? = null

    private lateinit var client: HttpClient
    private lateinit var config: ArgoConfig

    private data class MockHttpResponseData(
        val status: HttpStatusCode,
        val headers: Headers,
        val body: ByteArray,
    )

    @BeforeTest
    fun prepara() {
        recordedRequests.clear()
        responseQueue.clear()
        simulatedNetworkError = null
        client = HttpClient(MockEngine) {
            followRedirects = false
            engine {
                addHandler { request ->
                    recordedRequests.add(request)
                    simulatedNetworkError?.let { throw it }
                    if (responseQueue.isEmpty()) {
                        error("No more responses queued for ${request.url}")
                    }
                    val resp = responseQueue.removeAt(0)
                    respond(
                        content = ByteReadChannel(resp.body),
                        status = resp.status,
                        headers = resp.headers,
                    )
                }
            }
        }
        config = ArgoConfig(
            apiBase = "http://127.0.0.1:8080/api/",
            pathDashboard = "stub/dashboard",
            oauthAuthUrl = "http://127.0.0.1:8080/oauth2/auth",
            oauthTokenUrl = "http://127.0.0.1:8080/oauth2/token",
            ssoLoginUrl = "http://127.0.0.1:8080/auth/sso/login",
            clientId = "client-di-test",
            redirectUri = "diario.test://callback",
            scopes = listOf("openid", "profile"),
            clientVersion = "9.9.9",
        )
    }

    @AfterTest
    fun chiudi() {
        client.close()
    }

    private fun rispostaToken(corpo: String, status: HttpStatusCode = HttpStatusCode.OK): MockHttpResponseData {
        val h = HeadersBuilder()
        h.append(HttpHeaders.ContentType, "application/json")
        return MockHttpResponseData(status, h.build(), corpo.encodeToByteArray())
    }

    private fun corpoRichiesta(index: Int = 0): String {
        val req = recordedRequests[index]
        assertEquals(HttpMethod.Post, req.method)
        val body = req.body
        return if (body is OutgoingContent.ByteArrayContent) {
            body.bytes().decodeToString()
        } else {
            error("Expected ByteArrayContent but was $body")
        }
    }

    @Test
    fun token_scambiato_con_successo() = runTest {
        responseQueue.add(
            rispostaToken(
                """{"${ArgoConfig.KEY_ACCESS_TOKEN}":"AT-1","${ArgoConfig.KEY_REFRESH_TOKEN}":"RT-1",""" +
                    """"${ArgoConfig.KEY_EXPIRES_IN}":3600,"${ArgoConfig.KEY_SCOPE}":"openid profile"}""",
            ),
        )
        val token = ScambioToken(client, config).scambia("codice-uno", "verifier-uno")
        assertEquals("AT-1", token.accessToken)
        assertEquals("RT-1", token.refreshToken)
        assertEquals("openid profile", token.scope)

        val corpo = corpoRichiesta(0)
        assertContains(corpo, "${ArgoConfig.KEY_CODE}=codice-uno")
        assertContains(
            corpo,
            "${ArgoConfig.KEY_GRANT_TYPE}=${ArgoConfig.VALUE_GRANT_AUTHORIZATION_CODE}",
        )
        assertContains(corpo, "${ArgoConfig.KEY_CODE_VERIFIER}=verifier-uno")
        assertContains(corpo, "${ArgoConfig.KEY_REDIRECT_URI}=diario.test%3A%2F%2Fcallback")
        assertContains(corpo, "${ArgoConfig.KEY_CLIENT_ID}=client-di-test")
    }

    @Test
    fun errore_oauth_rimandato_da_flusso_cambiato() = runTest {
        responseQueue.add(rispostaToken("""{"error":"invalid_grant"}""", HttpStatusCode.BadRequest))
        val errore = assertFailsWith<DidupError.FlussoCambiato> {
            ScambioToken(client, config).scambia("codice-uno", "verifier-uno")
        }
        assertEquals("token-endpoint", errore.punto)
    }

    @Test
    fun risposta_non_json_da_altro() = runTest {
        responseQueue.add(rispostaToken("questo-non-e-json"))
        val errore = assertFailsWith<DidupError.Altro> {
            ScambioToken(client, config).scambia("codice-uno", "verifier-uno")
        }
        assertEquals(200, errore.httpStatus)
        assertFalse(errore.toString().contains("questo-non-e-json"))
    }

    @Test
    fun scambio_rete_assente_da_nome_classe() = runTest {
        simulatedNetworkError = Exception("dns-simulata")
        val errore = assertFailsWith<DidupError.ReteAssente> {
            ScambioToken(client, config).scambia("codice-uno", "verifier-uno")
        }
        assertTrue(errore.causa.matches(Regex("[A-Za-z0-9.]+")))
        assertFalse(errore.causa.contains("dns-simulata"))
    }

    @Test
    fun manca_access_token_da_flusso_cambiato() = runTest {
        responseQueue.add(
            rispostaToken("""{"${ArgoConfig.KEY_EXPIRES_IN}":3600,"${ArgoConfig.KEY_REFRESH_TOKEN}":"RT-1"}"""),
        )
        val errore = assertFailsWith<DidupError.FlussoCambiato> {
            ScambioToken(client, config).scambia("codice-uno", "verifier-uno")
        }
        assertEquals("access-token", errore.punto)
    }

    @Test
    fun expires_in_trasformato_in_scadenza_assoluta() = runTest {
        responseQueue.add(
            rispostaToken("""{"${ArgoConfig.KEY_ACCESS_TOKEN}":"AT-1","${ArgoConfig.KEY_EXPIRES_IN}":3600}"""),
        )
        val token = ScambioToken(client, config, clock = { 1000L }).scambia("codice-uno", "verifier-uno")
        assertEquals(3600L * 1000 + 1000, token.scadeIl)
    }

    @Test
    fun rinnova_con_successo_mantiene_vecchio_refresh_token_se_non_inviato() = runTest {
        responseQueue.add(
            rispostaToken("""{"${ArgoConfig.KEY_ACCESS_TOKEN}":"AT-NEW","${ArgoConfig.KEY_EXPIRES_IN}":1800}"""),
        )
        val token = ScambioToken(client, config, clock = { 2000L }).rinnova("RT-OLD", "openid profile")
        assertEquals("AT-NEW", token.accessToken)
        assertEquals("RT-OLD", token.refreshToken)
        assertEquals("openid profile", token.scope)
        assertEquals(1800L * 1000 + 2000, token.scadeIl)

        val corpo = corpoRichiesta(0)
        assertContains(corpo, "${ArgoConfig.KEY_GRANT_TYPE}=refresh_token")
        assertContains(corpo, "${ArgoConfig.KEY_REFRESH_TOKEN}=RT-OLD")
        assertContains(corpo, "${ArgoConfig.KEY_CLIENT_ID}=client-di-test")
        assertContains(corpo, "${ArgoConfig.KEY_SCOPE}=openid+profile")
    }

    @Test
    fun rinnova_con_successo_aggiorna_refresh_token_e_scope_se_inviati() = runTest {
        responseQueue.add(
            rispostaToken(
                """{"${ArgoConfig.KEY_ACCESS_TOKEN}":"AT-NEW2","${ArgoConfig.KEY_REFRESH_TOKEN}":"RT-NEW2",""" +
                    """"${ArgoConfig.KEY_EXPIRES_IN}":3600,"${ArgoConfig.KEY_SCOPE}":"argo"}""",
            ),
        )
        val token = ScambioToken(client, config).rinnova("RT-OLD", "openid")
        assertEquals("AT-NEW2", token.accessToken)
        assertEquals("RT-NEW2", token.refreshToken)
        assertEquals("argo", token.scope)
    }

    @Test
    fun rinnova_usa_scope_di_default_se_precedente_blank() = runTest {
        responseQueue.add(
            rispostaToken("""{"${ArgoConfig.KEY_ACCESS_TOKEN}":"AT-NEW","${ArgoConfig.KEY_EXPIRES_IN}":1800}"""),
        )
        ScambioToken(client, config).rinnova("RT-OLD", "")
        val corpo = corpoRichiesta(0)
        assertContains(corpo, "${ArgoConfig.KEY_SCOPE}=openid+profile")
    }

    @Test
    fun rinnova_con_errore_400_o_401_o_403_lancia_sessione_scaduta() = runTest {
        listOf(HttpStatusCode.BadRequest, HttpStatusCode.Unauthorized, HttpStatusCode.Forbidden).forEach { status ->
            responseQueue.add(rispostaToken("""{"error":"invalid_grant"}""", status))
            assertFailsWith<DidupError.SessioneScaduta> {
                ScambioToken(client, config).rinnova("RT-OLD")
            }
        }
    }

    @Test
    fun rinnova_con_errore_server_500_lancia_flusso_cambiato() = runTest {
        responseQueue.add(rispostaToken("Server error", HttpStatusCode.InternalServerError))
        val errore = assertFailsWith<DidupError.FlussoCambiato> {
            ScambioToken(client, config).rinnova("RT-OLD")
        }
        assertEquals("token-refresh-endpoint", errore.punto)
    }

    @Test
    fun rinnova_manca_access_token_lancia_flusso_cambiato() = runTest {
        responseQueue.add(
            rispostaToken("""{"${ArgoConfig.KEY_EXPIRES_IN}":3600}"""),
        )
        val errore = assertFailsWith<DidupError.FlussoCambiato> {
            ScambioToken(client, config).rinnova("RT-OLD")
        }
        assertEquals("access-token", errore.punto)
    }

    @Test
    fun rinnova_manca_expires_in_lancia_flusso_cambiato() = runTest {
        responseQueue.add(
            rispostaToken("""{"${ArgoConfig.KEY_ACCESS_TOKEN}":"AT-1"}"""),
        )
        val errore = assertFailsWith<DidupError.FlussoCambiato> {
            ScambioToken(client, config).rinnova("RT-OLD")
        }
        assertEquals("expires-in", errore.punto)
    }
}
