package it.sparetimedevlabs.myschooldiary.didup

import io.ktor.client.HttpClient
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer

class OkHttpSsoRedirectTest {
    private lateinit var server: MockWebServer
    private lateinit var client: HttpClient
    private lateinit var config: ArgoConfig
    private val state = "test-state-sso"

    @BeforeTest
    fun setUp() {
        server = MockWebServer()
        server.start()
        client = HttpEngineFactory.createClient()
        config = ArgoConfig(
            apiBase = server.url("/api/").toString(),
            pathDashboard = "stub/dashboard",
            oauthAuthUrl = server.url("/oauth2/auth").toString(),
            oauthTokenUrl = server.url("/oauth2/token").toString(),
            ssoLoginUrl = server.url("/auth/sso/login").toString(),
            clientId = "client-ok-http",
            redirectUri = "it.argosoft.didup.famiglia.new://login-callback",
            scopes = listOf("openid", "profile"),
            clientVersion = "1.30.3",
        )
    }

    @AfterTest
    fun tearDown() {
        client.close()
        server.shutdown()
    }

    private fun redirect(location: String, setCookie: String? = null): MockResponse {
        val resp = MockResponse().setResponseCode(302).setHeader("Location", location)
        if (setCookie != null) {
            resp.setHeader("Set-Cookie", setCookie)
        }
        return resp
    }

    @Test
    fun okHttp_catena_sso_intercetta_redirect_e_estrae_code() = runTest {
        val sfida = "SFIDA-OKHTTP"
        val autorizzazioneConSfida = server.url("/inizio").newBuilder()
            .addQueryParameter(ArgoConfig.KEY_LOGIN_CHALLENGE, sfida)
            .build()
            .toString()
        val redirectFinale = "${config.redirectUri}?${ArgoConfig.KEY_CODE}=AUTH-CODE-123&${ArgoConfig.KEY_STATE}=$state"

        // 1. Authorize GET -> 302 to login challenge
        server.enqueue(redirect(autorizzazioneConSfida, "SSO_SESSION=init; Path=/"))
        // 2. SSO Login POST -> 302 to redirect 1
        server.enqueue(redirect(server.url("/r1").toString(), "SSO_SESSION=logged; Path=/"))
        // 3. Hop 1 GET -> 302 to redirect 2
        server.enqueue(redirect(server.url("/r2").toString()))
        // 4. Hop 2 GET -> 302 to redirect 3
        server.enqueue(redirect(server.url("/r3").toString()))
        // 5. Hop 3 GET -> 302 to custom scheme redirectFinale
        server.enqueue(redirect(redirectFinale))

        val catena = CatenaSso(client, config)
        val credenziali = CredenzialiArgo("SG12345", "studente.test", "P@ssw0rd123")
        val code = catena.ottieniCode(credenziali, "verifier-okhttp-test", state)

        assertEquals("AUTH-CODE-123", code)
    }

    @Test
    fun okHttp_scambia_token_con_successo_su_mock_web_server() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody("""{"access_token":"AT-REAL","refresh_token":"RT-REAL","expires_in":7200,"scope":"argo"}"""),
        )

        val scambio = ScambioToken(client, config, clock = { 5000L })
        val token = scambio.scambia("AUTH-CODE-123", "verifier-okhttp-test")

        assertEquals("AT-REAL", token.accessToken)
        assertEquals("RT-REAL", token.refreshToken)
        assertEquals(7200L * 1000 + 5000L, token.scadeIl)
        assertEquals("argo", token.scope)
    }
}
