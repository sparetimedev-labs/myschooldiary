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
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

class DiDUPClientTest {
    private val recordedRequests = mutableListOf<HttpRequestData>()
    private val responseQueue = mutableListOf<MockHttpResponseData>()
    private var simulatedNetworkError: Throwable? = null

    private lateinit var client: HttpClient
    private lateinit var config: ArgoConfig
    private val sessione = SessioneToken(
        accessToken = "AT-di-test",
        refreshToken = null,
        scadeIl = 1700000000123L,
        scope = "openid",
    )
    private val suppliedVersion = object : FornitoreVersioneArgo {
        override suspend fun versionePerHeader(): String = "7.7.7"
    }

    private val sampleLoginResponse = """
        {
            "success": true,
            "data": [
                {
                    "token": "xauth-token-123",
                    "codMin": "SC12345",
                    "opzioni": [
                        {"chiave": "OPT_1", "valore": "VAL_1"}
                    ]
                }
            ]
        }
    """.trimIndent()

    private data class MockHttpResponseData(
        val status: HttpStatusCode,
        val headers: Headers,
        val body: ByteArray,
    )

    @BeforeTest
    fun setUp() {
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
            pathLogin = "login",
        )
    }

    @AfterTest
    fun tearDown() {
        client.close()
    }

    private fun clientDidup(
        http: HttpClient = client,
        store: PayloadGrezzoStore = PayloadGrezzoStore(debug = true),
        clientIdGenerator: () -> String = { "client-id-test-163-chars" },
    ): DiDUPClient = DiDUPClient(http, config, suppliedVersion, store, clientIdGenerator)

    private fun successLogin(): MockHttpResponseData {
        val h = HeadersBuilder()
        h.append(HttpHeaders.ContentType, "application/json")
        return MockHttpResponseData(HttpStatusCode.OK, h.build(), sampleLoginResponse.encodeToByteArray())
    }

    private fun successBody(body: String): MockHttpResponseData {
        val h = HeadersBuilder()
        h.append(HttpHeaders.ContentType, "application/json")
        return MockHttpResponseData(HttpStatusCode.OK, h.build(), body.encodeToByteArray())
    }

    private fun readRequestBody(index: Int): String {
        val req = recordedRequests[index]
        val body = req.body
        return if (body is OutgoingContent.ByteArrayContent) {
            body.bytes().decodeToString()
        } else {
            error("Expected ByteArrayContent but was $body")
        }
    }

    @Test
    fun dashboard_usa_header_versione_da_fornitore() = runTest {
        responseQueue.add(successLogin())
        responseQueue.add(successBody("{}"))
        clientDidup().fetchDashboard(sessione)

        val loginReq = recordedRequests[0]
        assertEquals("7.7.7", loginReq.headers[ArgoConfig.HEADER_CLIENT_VERSION])
        assertFalse(loginReq.headers[ArgoConfig.HEADER_CLIENT_VERSION].orEmpty().contains("9.9.9"))

        val dashReq = recordedRequests[1]
        assertEquals("7.7.7", dashReq.headers[ArgoConfig.HEADER_CLIENT_VERSION])
        assertFalse(dashReq.headers[ArgoConfig.HEADER_CLIENT_VERSION].orEmpty().contains("9.9.9"))
    }

    @Test
    fun dashboard_usa_header_scadenza_formattato() = runTest {
        responseQueue.add(successLogin())
        responseQueue.add(successBody("{}"))
        clientDidup().fetchDashboard(sessione)

        val loginReq = recordedRequests[0]
        assertEquals(
            "2023-11-14 22:13:20.123",
            loginReq.headers[ArgoConfig.HEADER_DATE_EXPIRY],
        )

        val dashReq = recordedRequests[1]
        assertEquals(
            "2023-11-14 22:13:20.123",
            dashReq.headers[ArgoConfig.HEADER_DATE_EXPIRY],
        )
    }

    @Test
    fun dashboard_invia_bearer_e_token_applicativi() = runTest {
        responseQueue.add(successLogin())
        responseQueue.add(successBody("""{"ping":1}"""))
        val body = clientDidup().fetchDashboard(sessione)
        assertEquals("""{"ping":1}""", body)

        val loginReq = recordedRequests[0]
        assertEquals(HttpMethod.Post, loginReq.method)
        assertEquals("/api/login", loginReq.url.encodedPath)
        assertEquals("Bearer AT-di-test", loginReq.headers[ArgoConfig.HEADER_AUTHORIZATION])

        val dashReq = recordedRequests[1]
        assertEquals(HttpMethod.Post, dashReq.method)
        assertEquals("/api/stub/dashboard", dashReq.url.encodedPath)
        assertEquals("Bearer AT-di-test", dashReq.headers[ArgoConfig.HEADER_AUTHORIZATION])
        assertEquals("xauth-token-123", dashReq.headers[ArgoConfig.HEADER_AUTH_TOKEN])
        assertEquals("SC12345", dashReq.headers[ArgoConfig.HEADER_COD_MIN])
    }

    @Test
    fun login_invia_body_con_client_id_di_163_caratteri_per_default() = runTest {
        responseQueue.add(successLogin())
        responseQueue.add(successBody("{}"))
        DiDUPClient(
            client,
            config,
            suppliedVersion,
            PayloadGrezzoStore(debug = true),
        ).fetchDashboard(sessione)

        val loginReq = recordedRequests[0]
        val json = Json.parseToJsonElement(readRequestBody(0)) as JsonObject
        assertEquals("{}", (json["lista-opzioni-notifiche"] as JsonPrimitive).content)
        assertEquals("[]", (json["lista-x-auth-token"] as JsonPrimitive).content)
        val cid = (json["clientID"] as JsonPrimitive).content
        assertEquals(163, cid.length)
    }

    @Test
    fun dashboard_invia_body_con_data_e_opzioni_serializzate() = runTest {
        responseQueue.add(successLogin())
        responseQueue.add(successBody("{}"))
        clientDidup().fetchDashboard(sessione)

        val dashReq = recordedRequests[1]
        val json = Json.parseToJsonElement(readRequestBody(1)) as JsonObject
        assertEquals("2000-01-01 00:00:00.000", (json["dataultimoaggiornamento"] as JsonPrimitive).content)
        val opzioniStr = (json["opzioni"] as JsonPrimitive).content
        val opzioniJson = Json.parseToJsonElement(opzioniStr) as JsonObject
        assertEquals("VAL_1", (opzioniJson["OPT_1"] as JsonPrimitive).content)
    }

    @Test
    fun dashboard_salva_payload_grezzo_in_debug() = runTest {
        responseQueue.add(successLogin())
        responseQueue.add(successBody("""{"ping":1}"""))
        val store = PayloadGrezzoStore(debug = true)
        clientDidup(store = store).fetchDashboard(sessione)
        assertEquals("""{"ping":1}""", store.leggi())
    }

    @Test
    fun dashboard_non_salva_payload_in_release() = runTest {
        responseQueue.add(successLogin())
        responseQueue.add(successBody("""{"ping":1}"""))
        val store = PayloadGrezzoStore(debug = false)
        DiDUPClient(
            client,
            config,
            suppliedVersion,
            store,
        ).fetchDashboard(sessione)
        assertNull(store.leggi())
    }

    @Test
    fun http_401_su_login_da_sessione_scaduta() = runTest {
        val h = HeadersBuilder()
        h.append(HttpHeaders.ContentType, "application/json")
        responseQueue.add(MockHttpResponseData(HttpStatusCode.Unauthorized, h.build(), """{"errore":"segreto"}""".encodeToByteArray()))
        val error = assertFailsWith<DidupError.SessioneScaduta> {
            clientDidup().fetchDashboard(sessione)
        }
        assertFalse(error.toString().contains("segreto"))
    }

    @Test
    fun http_401_su_dashboard_da_sessione_scaduta() = runTest {
        responseQueue.add(successLogin())
        val h = HeadersBuilder()
        h.append(HttpHeaders.ContentType, "application/json")
        responseQueue.add(MockHttpResponseData(HttpStatusCode.Unauthorized, h.build(), """{"errore":"segreto"}""".encodeToByteArray()))
        val error = assertFailsWith<DidupError.SessioneScaduta> {
            clientDidup().fetchDashboard(sessione)
        }
        assertFalse(error.toString().contains("segreto"))
    }

    @Test
    fun http_403_da_sessione_scaduta() = runTest {
        responseQueue.add(MockHttpResponseData(HttpStatusCode.Forbidden, Headers.Empty, ByteArray(0)))
        assertFailsWith<DidupError.SessioneScaduta> {
            clientDidup().fetchDashboard(sessione)
        }
    }

    @Test
    fun http_429_da_troppe_richieste_con_retry_after() = runTest {
        val h = HeadersBuilder()
        h.append(ArgoConfig.HEADER_RETRY_AFTER, "47")
        responseQueue.add(MockHttpResponseData(HttpStatusCode.TooManyRequests, h.build(), ByteArray(0)))
        val error = assertFailsWith<DidupError.TroppeRichieste> {
            clientDidup().fetchDashboard(sessione)
        }
        assertEquals(47L, error.retryAfterSecondi)
    }

    @Test
    fun http_410_da_versione_obsoleta() = runTest {
        val h = HeadersBuilder()
        h.append(HttpHeaders.ContentType, "application/json")
        responseQueue.add(MockHttpResponseData(HttpStatusCode.Gone, h.build(), """{"messaggio":"aggiorna"}""".encodeToByteArray()))
        val error = assertFailsWith<DidupError.VersioneObsoleta> {
            clientDidup().fetchDashboard(sessione)
        }
        assertFalse(error.toString().contains("aggiorna"))
    }

    @Test
    fun timeout_da_rete_assente() = runTest {
        simulatedNetworkError = Exception("SocketTimeoutException")
        val error = assertFailsWith<DidupError.ReteAssente> {
            clientDidup().fetchDashboard(sessione)
        }
        assertTrue(error.causa.matches(Regex("[A-Za-z0-9.]+")))
    }

    @Test
    fun redirect_302_non_seguito_e_genera_errore() = runTest {
        val h = HeadersBuilder()
        h.append(HttpHeaders.Location, "/login-portale")
        responseQueue.add(MockHttpResponseData(HttpStatusCode.Found, h.build(), ByteArray(0)))
        val error = assertFailsWith<DidupError.Altro> {
            clientDidup().fetchDashboard(sessione)
        }
        assertEquals(302, error.httpStatus)
    }

    @Test
    fun login_con_data_vuoto_solleva_schema_drift() = runTest {
        val h = HeadersBuilder()
        h.append(HttpHeaders.ContentType, "application/json")
        responseQueue.add(MockHttpResponseData(HttpStatusCode.OK, h.build(), """{"success":true,"data":[]}""".encodeToByteArray()))
        assertFailsWith<DidupError.SchemaDrift> {
            clientDidup().fetchDashboard(sessione)
        }
    }

    @Test
    fun login_con_success_false_e_token_scaduto_solleva_sessione_scaduta() = runTest {
        val h = HeadersBuilder()
        h.append(HttpHeaders.ContentType, "application/json")
        responseQueue.add(MockHttpResponseData(HttpStatusCode.OK, h.build(), """{"success":false,"msg":"Token scaduto"}""".encodeToByteArray()))
        assertFailsWith<DidupError.SessioneScaduta> {
            clientDidup().fetchDashboard(sessione)
        }
    }

    @Test
    fun dashboard_con_success_false_e_token_scaduto_solleva_sessione_scaduta() = runTest {
        responseQueue.add(successLogin())
        val h = HeadersBuilder()
        h.append(HttpHeaders.ContentType, "application/json")
        responseQueue.add(MockHttpResponseData(HttpStatusCode.OK, h.build(), """{"success":false,"msg":"Token non valido"}""".encodeToByteArray()))
        assertFailsWith<DidupError.SessioneScaduta> {
            clientDidup().fetchDashboard(sessione)
        }
    }
}
