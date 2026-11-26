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
import io.ktor.http.fullPath
import io.ktor.utils.io.ByteReadChannel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class CatenaSsoTest {
    private val recordedRequests = mutableListOf<HttpRequestData>()
    private val responseQueue = mutableListOf<MockHttpResponseData>()
    private var simulatedNetworkError: Throwable? = null

    private lateinit var client: HttpClient
    private lateinit var config: ArgoConfig
    private val state = "stato-di-test"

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

    private fun redirect(location: String, setCookie: String? = null): MockHttpResponseData {
        val h = HeadersBuilder()
        h.append(HttpHeaders.Location, location)
        if (setCookie != null) {
            h.append(HttpHeaders.SetCookie, setCookie)
        }
        return MockHttpResponseData(HttpStatusCode.Found, h.build(), ByteArray(0))
    }

    private fun rispostaOk(body: String = "", setCookie: String? = null): MockHttpResponseData {
        val h = HeadersBuilder()
        if (setCookie != null) {
            h.append(HttpHeaders.SetCookie, setCookie)
        }
        return MockHttpResponseData(HttpStatusCode.OK, h.build(), body.encodeToByteArray())
    }

    private fun autorizzazioneConSfida(sfida: String = "SFIDA-1"): String =
        io.ktor.http.URLBuilder("http://127.0.0.1:8080/inizio").apply {
            parameters.append(ArgoConfig.KEY_LOGIN_CHALLENGE, sfida)
        }.buildString()

    private fun redirectFinale(): String =
        "${config.redirectUri}?${ArgoConfig.KEY_CODE}=CODICE-UNO&${ArgoConfig.KEY_STATE}=$state"

    private fun enqueuesCatenaCompleta() {
        responseQueue.add(redirect(autorizzazioneConSfida()))
        responseQueue.add(redirect("http://127.0.0.1:8080/dopo-login"))
        responseQueue.add(redirect("http://127.0.0.1:8080/redirect-due"))
        responseQueue.add(redirect("http://127.0.0.1:8080/redirect-tre"))
        responseQueue.add(redirect(redirectFinale()))
    }

    private fun credenziali(
        codiceScuola: String = "scuola-1",
        password: String = "segreta",
    ) = CredenzialiArgo(codiceScuola, "mario.rossi", password)

    private fun catena() = CatenaSso(client, config)

    private fun corpoDelPost(): String {
        assertEquals(HttpMethod.Get, recordedRequests[0].method)
        val post = recordedRequests[1]
        assertEquals(HttpMethod.Post, post.method)
        val body = post.body
        return if (body is OutgoingContent.ByteArrayContent) {
            body.bytes().decodeToString()
        } else {
            error("Expected ByteArrayContent but was $body")
        }
    }

    @Test
    fun password_con_ampersand_viene_codificata() = runTest {
        enqueuesCatenaCompleta()
        val code = catena().ottieniCode(credenziali(password = "a&b"), "verifier-di-test", state)
        assertEquals("CODICE-UNO", code)
        val corpo = corpoDelPost()
        assertContains(corpo, "${ArgoConfig.KEY_PASSWORD}=a%26b")
        assertFalse(corpo.contains("${ArgoConfig.KEY_PASSWORD}=a&b"))
    }

    @Test
    fun password_con_piu_e_popolamenta() = runTest {
        enqueuesCatenaCompleta()
        catena().ottieniCode(credenziali(password = "a+b%c"), "verifier-di-test", state)
        val corpo = corpoDelPost()
        assertContains(corpo, "${ArgoConfig.KEY_PASSWORD}=a%2Bb%25c")
        assertFalse(corpo.contains("${ArgoConfig.KEY_PASSWORD}=a+b"))
    }

    @Test
    fun codice_scuola_cifrato() = runTest {
        enqueuesCatenaCompleta()
        catena().ottieniCode(credenziali(codiceScuola = "scuola&esempio"), "verifier-di-test", state)
        val corpo = corpoDelPost()
        assertContains(corpo, "${ArgoConfig.KEY_CUSTOMER_CODE}=scuola%26esempio")
        assertFalse(corpo.contains("scuola&esempio"))
    }

    @Test
    fun redirect_assente_dopo_login_da_credenziali() = runTest {
        responseQueue.add(redirect(autorizzazioneConSfida()))
        responseQueue.add(rispostaOk("pagina-di-errore"))
        val errore = assertFailsWith<DidupError.Credenziali> {
            catena().ottieniCode(credenziali(), "verifier-di-test", state)
        }
        assertEquals(200, errore.httpStatus)
    }

    @Test
    fun login_challenge_mancante_da_flusso_cambiato() = runTest {
        responseQueue.add(redirect("http://127.0.0.1:8080/inizio?foo=bar"))
        val errore = assertFailsWith<DidupError.FlussoCambiato> {
            catena().ottieniCode(credenziali(), "verifier-di-test", state)
        }
        assertEquals("login-challenge", errore.punto)
    }

    @Test
    fun redirect_assente_all_autorizzazione_da_flusso_cambiato() = runTest {
        responseQueue.add(rispostaOk("pagina-html"))
        val errore = assertFailsWith<DidupError.FlussoCambiato> {
            catena().ottieniCode(credenziali(), "verifier-di-test", state)
        }
        assertEquals("authorize", errore.punto)
    }

    @Test
    fun autorizzazione_con_status_200_da_flusso_cambiato() = runTest {
        val h = HeadersBuilder()
        h.append(HttpHeaders.Location, autorizzazioneConSfida())
        responseQueue.add(MockHttpResponseData(HttpStatusCode.OK, h.build(), "pagina-html".encodeToByteArray()))
        val errore = assertFailsWith<DidupError.FlussoCambiato> {
            catena().ottieniCode(credenziali(), "verifier-di-test", state)
        }
        assertEquals("authorize", errore.punto)
    }

    @Test
    fun location_non_http_dopo_login_da_flusso_cambiato() = runTest {
        responseQueue.add(redirect(autorizzazioneConSfida()))
        responseQueue.add(redirect("javascript:void(0)"))
        val errore = assertFailsWith<DidupError.FlussoCambiato> {
            catena().ottieniCode(credenziali(), "verifier-di-test", state)
        }
        assertEquals("redirect-1", errore.punto)
    }

    @Test
    fun location_malformata_al_secondo_redirect_da_flusso_cambiato() = runTest {
        responseQueue.add(redirect(autorizzazioneConSfida()))
        responseQueue.add(redirect("http://127.0.0.1:8080/dopo-login"))
        responseQueue.add(redirect("ht tp://malformata"))
        val errore = assertFailsWith<DidupError.FlussoCambiato> {
            catena().ottieniCode(credenziali(), "verifier-di-test", state)
        }
        assertEquals("redirect-2", errore.punto)
    }

    @Test
    fun catena_interrotta_al_primo_redirect_da_flusso_cambiato() = runTest {
        responseQueue.add(redirect(autorizzazioneConSfida()))
        responseQueue.add(redirect("http://127.0.0.1:8080/dopo-login"))
        responseQueue.add(rispostaOk("pagina-html"))
        val errore = assertFailsWith<DidupError.FlussoCambiato> {
            catena().ottieniCode(credenziali(), "verifier-di-test", state)
        }
        assertEquals("redirect-1", errore.punto)
    }

    @Test
    fun catena_interrotta_al_secondo_redirect_da_flusso_cambiato() = runTest {
        responseQueue.add(redirect(autorizzazioneConSfida()))
        responseQueue.add(redirect("http://127.0.0.1:8080/dopo-login"))
        responseQueue.add(redirect("http://127.0.0.1:8080/redirect-due"))
        responseQueue.add(rispostaOk("pagina-html"))
        val errore = assertFailsWith<DidupError.FlussoCambiato> {
            catena().ottieniCode(credenziali(), "verifier-di-test", state)
        }
        assertEquals("redirect-2", errore.punto)
    }

    @Test
    fun redirect_2_accetta_pagina_html_con_data_auth_app_redirect() = runTest {
        responseQueue.add(redirect(autorizzazioneConSfida()))
        responseQueue.add(redirect("http://127.0.0.1:8080/dopo-login"))
        responseQueue.add(redirect("http://127.0.0.1:8080/redirect-due"))
        val destinazioneConEntita = "http://127.0.0.1:8080/redirect-tre?foo=1&amp;bar=2"
        responseQueue.add(
            rispostaOk("""<html><body><a data-auth-app-redirect href="$destinazioneConEntita">continua</a></body></html>"""),
        )
        responseQueue.add(redirect(redirectFinale()))

        val code = catena().ottieniCode(credenziali(), "verifier-di-test", state)
        assertEquals("CODICE-UNO", code)

        val richiestaRedirect3 = recordedRequests[4]
        assertEquals("/redirect-tre?foo=1&bar=2", richiestaRedirect3.url.fullPath)
    }

    @Test
    fun redirect_2_accetta_attributi_in_qualsiasi_ordine_e_virgolette_singole() = runTest {
        responseQueue.add(redirect(autorizzazioneConSfida()))
        responseQueue.add(redirect("http://127.0.0.1:8080/dopo-login"))
        responseQueue.add(redirect("http://127.0.0.1:8080/redirect-due"))
        val destinazione = "http://127.0.0.1:8080/redirect-tre"
        responseQueue.add(
            rispostaOk("""<div><a href='$destinazione' class="btn primary" data-auth-app-redirect>Vai</a></div>"""),
        )
        responseQueue.add(redirect(redirectFinale()))

        val code = catena().ottieniCode(credenziali(), "verifier-di-test", state)
        assertEquals("CODICE-UNO", code)
    }

    @Test
    fun redirect_2_con_tag_data_auth_app_redirect_ma_href_vuoto_da_flusso_cambiato() = runTest {
        responseQueue.add(redirect(autorizzazioneConSfida()))
        responseQueue.add(redirect("http://127.0.0.1:8080/dopo-login"))
        responseQueue.add(redirect("http://127.0.0.1:8080/redirect-due"))
        responseQueue.add(
            rispostaOk("""<div><a data-auth-app-redirect href=""></a></div>"""),
        )
        val errore = assertFailsWith<DidupError.FlussoCambiato> {
            catena().ottieniCode(credenziali(), "verifier-di-test", state)
        }
        assertEquals("redirect-2", errore.punto)
    }

    @Test
    fun redirect_2_con_tag_data_auth_app_redirect_senza_href_da_flusso_cambiato() = runTest {
        responseQueue.add(redirect(autorizzazioneConSfida()))
        responseQueue.add(redirect("http://127.0.0.1:8080/dopo-login"))
        responseQueue.add(redirect("http://127.0.0.1:8080/redirect-due"))
        responseQueue.add(
            rispostaOk("""<div><button data-auth-app-redirect type="button">Continua</button></div>"""),
        )
        val errore = assertFailsWith<DidupError.FlussoCambiato> {
            catena().ottieniCode(credenziali(), "verifier-di-test", state)
        }
        assertEquals("redirect-2", errore.punto)
    }

    @Test
    fun estraiHrefRedirect_estrae_url_e_decodifica_ampersand() {
        val html = """
            <html>
                <body>
                    <a data-auth-app-redirect href="https://auth.argo.it/oauth2/auth?p1=1&amp;p2=2&amp;p3=3">Link</a>
                </body>
            </html>
        """.trimIndent()
        assertEquals(
            "https://auth.argo.it/oauth2/auth?p1=1&p2=2&p3=3",
            CatenaSso.estraiHrefRedirect(html),
        )
    }

    @Test
    fun estraiHrefRedirect_supporta_attributi_multiriga_valori_attributo_e_maiuscole() {
        val html = """
            <A
               CLASS="btn-action"
               DATA-AUTH-APP-REDIRECT="true"
               HREF='https://auth.argo.it/step3?consent=ok&amp;mode=auto'
            >
               Procedi
            </A>
        """.trimIndent()
        assertEquals(
            "https://auth.argo.it/step3?consent=ok&mode=auto",
            CatenaSso.estraiHrefRedirect(html),
        )
    }

    @Test
    fun estraiHrefRedirect_ignora_attributi_simili_e_href_spaziati() {
        val htmlSimile1 = """<a prefix-data-auth-app-redirect href="https://wrong.com"></a>"""
        val htmlSimile2 = """<a data-auth-app-redirect-suffix href="https://wrong.com"></a>"""
        val htmlSpaziVuoti = """<a data-auth-app-redirect href="   "></a>"""
        assertNull(CatenaSso.estraiHrefRedirect(htmlSimile1))
        assertNull(CatenaSso.estraiHrefRedirect(htmlSimile2))
        assertNull(CatenaSso.estraiHrefRedirect(htmlSpaziVuoti))
    }

    @Test
    fun estraiHrefRedirect_salta_tag_senza_href_e_trova_tag_successivo_valido() {
        val html = """
            <span data-auth-app-redirect>avviso</span>
            <a data-auth-app-redirect href="https://auth.argo.it/continua">vai</a>
        """.trimIndent()
        assertEquals(
            "https://auth.argo.it/continua",
            CatenaSso.estraiHrefRedirect(html),
        )
    }

    @Test
    fun catena_interrotta_al_terzo_redirect_da_flusso_cambiato() = runTest {
        responseQueue.add(redirect(autorizzazioneConSfida()))
        responseQueue.add(redirect("http://127.0.0.1:8080/dopo-login"))
        responseQueue.add(redirect("http://127.0.0.1:8080/redirect-due"))
        responseQueue.add(redirect("http://127.0.0.1:8080/redirect-tre"))
        responseQueue.add(rispostaOk("pagina-html"))
        val errore = assertFailsWith<DidupError.FlussoCambiato> {
            catena().ottieniCode(credenziali(), "verifier-di-test", state)
        }
        assertEquals("redirect-3", errore.punto)
    }

    @Test
    fun code_assente_da_flusso_cambiato() = runTest {
        responseQueue.add(redirect(autorizzazioneConSfida()))
        responseQueue.add(redirect("http://127.0.0.1:8080/dopo-login"))
        responseQueue.add(redirect("http://127.0.0.1:8080/redirect-due"))
        responseQueue.add(redirect("http://127.0.0.1:8080/redirect-tre"))
        responseQueue.add(redirect(config.redirectUri))
        val errore = assertFailsWith<DidupError.FlussoCambiato> {
            catena().ottieniCode(credenziali(), "verifier-di-test", state)
        }
        assertEquals("code", errore.punto)
    }

    @Test
    fun query_finale_malformata_da_flusso_cambiato() = runTest {
        responseQueue.add(redirect(autorizzazioneConSfida()))
        responseQueue.add(redirect("http://127.0.0.1:8080/dopo-login"))
        responseQueue.add(redirect("http://127.0.0.1:8080/redirect-due"))
        responseQueue.add(redirect("http://127.0.0.1:8080/redirect-tre"))
        responseQueue.add(
            redirect("${config.redirectUri}?${ArgoConfig.KEY_CODE}=CODICE%ZZ&${ArgoConfig.KEY_STATE}=$state"),
        )
        val errore = assertFailsWith<DidupError.FlussoCambiato> {
            catena().ottieniCode(credenziali(), "verifier-di-test", state)
        }
        assertEquals("code", errore.punto)
    }

    @Test
    fun state_non_corrispondente_da_flusso_cambiato() = runTest {
        responseQueue.add(redirect(autorizzazioneConSfida()))
        responseQueue.add(redirect("http://127.0.0.1:8080/dopo-login"))
        responseQueue.add(redirect("http://127.0.0.1:8080/redirect-due"))
        responseQueue.add(redirect("http://127.0.0.1:8080/redirect-tre"))
        responseQueue.add(redirect("${config.redirectUri}?${ArgoConfig.KEY_CODE}=CODICE-UNO&${ArgoConfig.KEY_STATE}=stato-diverso"))
        val errore = assertFailsWith<DidupError.FlussoCambiato> {
            catena().ottieniCode(credenziali(), "verifier-di-test", state)
        }
        assertEquals("state", errore.punto)
    }

    @Test
    fun state_assente_da_flusso_cambiato() = runTest {
        responseQueue.add(redirect(autorizzazioneConSfida()))
        responseQueue.add(redirect("http://127.0.0.1:8080/dopo-login"))
        responseQueue.add(redirect("http://127.0.0.1:8080/redirect-due"))
        responseQueue.add(redirect("http://127.0.0.1:8080/redirect-tre"))
        responseQueue.add(redirect("${config.redirectUri}?${ArgoConfig.KEY_CODE}=CODICE-UNO"))
        val errore = assertFailsWith<DidupError.FlussoCambiato> {
            catena().ottieniCode(credenziali(), "verifier-di-test", state)
        }
        assertEquals("state", errore.punto)
    }

    @Test
    fun richiesta_autorizzazione_contiene_la_query_pkce() = runTest {
        enqueuesCatenaCompleta()
        catena().ottieniCode(credenziali(), "verifier-di-test", state)
        val richiesta = recordedRequests[0]
        val url = richiesta.url
        assertEquals(config.redirectUri, url.parameters[ArgoConfig.KEY_REDIRECT_URI])
        assertEquals(config.clientId, url.parameters[ArgoConfig.KEY_CLIENT_ID])
        assertEquals("code", url.parameters[ArgoConfig.KEY_RESPONSE_TYPE])
        assertEquals("login", url.parameters[ArgoConfig.KEY_PROMPT])
        assertEquals(state, url.parameters[ArgoConfig.KEY_STATE])
        assertEquals("openid profile", url.parameters[ArgoConfig.KEY_SCOPE])
        assertEquals(Pkce.challenge("verifier-di-test"), url.parameters[ArgoConfig.KEY_CODE_CHALLENGE])
        assertEquals("S256", url.parameters[ArgoConfig.KEY_CODE_CHALLENGE_METHOD])
        val nonce = url.parameters[ArgoConfig.KEY_NONCE]
        assertNotNull(nonce)
        assertTrue(nonce.isNotBlank())
    }

    @Test
    fun sfida_con_piu_decodificata_nel_body() = runTest {
        responseQueue.add(redirect(autorizzazioneConSfida("SFIDA+1")))
        responseQueue.add(redirect("http://127.0.0.1:8080/dopo-login"))
        responseQueue.add(rispostaOk())
        val errore = assertFailsWith<DidupError.FlussoCambiato> {
            catena().ottieniCode(credenziali(), "verifier-di-test", state)
        }
        assertEquals("redirect-1", errore.punto)
        val corpo = corpoDelPost()
        assertContains(corpo, "${ArgoConfig.KEY_CHALLENGE}=SFIDA%2B1")
    }

    @Test
    fun cookie_inviati_solo_ai_due_get_sullo_stesso_host() = runTest {
        responseQueue.add(redirect(autorizzazioneConSfida(), setCookie = "SESSIONE=abc; Path=/"))
        responseQueue.add(redirect("http://127.0.0.1:8080/dopo-login"))
        responseQueue.add(redirect("http://127.0.0.1:8080/redirect-due"))
        responseQueue.add(redirect("http://127.0.0.1:8080/redirect-tre"))
        responseQueue.add(redirect(redirectFinale()))
        val code = catena().ottieniCode(credenziali(), "verifier-di-test", state)
        assertEquals("CODICE-UNO", code)
        assertNull(recordedRequests[0].headers[HttpHeaders.Cookie])
        assertNull(recordedRequests[1].headers[HttpHeaders.Cookie])
        assertEquals("SESSIONE=abc", recordedRequests[2].headers[HttpHeaders.Cookie])
        assertNull(recordedRequests[3].headers[HttpHeaders.Cookie])
        assertEquals("SESSIONE=abc", recordedRequests[4].headers[HttpHeaders.Cookie])
    }

    @Test
    fun cookie_scopati_per_host_tra_due_server() = runTest {
        val configOspiti = ArgoConfig(
            apiBase = "http://auth.test:8080/api/",
            pathDashboard = "stub/dashboard",
            oauthAuthUrl = "http://auth.test:8080/oauth2/auth",
            oauthTokenUrl = "http://auth.test:8080/oauth2/token",
            ssoLoginUrl = "http://www.test:8080/auth/sso/login",
            clientId = "client-di-test",
            redirectUri = "diario.test://callback",
            scopes = listOf("openid"),
            clientVersion = "9.9.9",
        )
        responseQueue.add(redirect("http://auth.test:8080/inizio?${ArgoConfig.KEY_LOGIN_CHALLENGE}=SFIDA-1", setCookie = "JSESSIONID=aaa; Path=/"))
        responseQueue.add(redirect("http://www.test:8080/r1", setCookie = "PHPSESSID=bbb; Path=/"))
        responseQueue.add(redirect("http://auth.test:8080/r2"))
        responseQueue.add(redirect("http://auth.test:8080/r3"))
        responseQueue.add(redirect("diario.test://callback?${ArgoConfig.KEY_CODE}=CODICE-UNO&${ArgoConfig.KEY_STATE}=$state"))

        val code = CatenaSso(client, configOspiti).ottieniCode(credenziali(), "verifier-di-test", state)
        assertEquals("CODICE-UNO", code)

        assertNull(recordedRequests[0].headers[HttpHeaders.Cookie])
        assertNull(recordedRequests[1].headers[HttpHeaders.Cookie])
        assertEquals("PHPSESSID=bbb", recordedRequests[2].headers[HttpHeaders.Cookie])
        assertNull(recordedRequests[3].headers[HttpHeaders.Cookie])
        assertEquals("JSESSIONID=aaa", recordedRequests[4].headers[HttpHeaders.Cookie])
    }

    @Test
    fun cookie_secure_non_inviato_in_chiaro() = runTest {
        responseQueue.add(redirect(autorizzazioneConSfida(), setCookie = "SID=xyz; Path=/; Secure"))
        responseQueue.add(redirect("http://127.0.0.1:8080/dopo-login"))
        responseQueue.add(redirect("http://127.0.0.1:8080/redirect-due"))
        responseQueue.add(redirect("http://127.0.0.1:8080/redirect-tre"))
        responseQueue.add(redirect(redirectFinale()))
        val code = catena().ottieniCode(credenziali(), "verifier-di-test", state)
        assertEquals("CODICE-UNO", code)
        assertNull(recordedRequests[2].headers[HttpHeaders.Cookie])
        assertNull(recordedRequests[4].headers[HttpHeaders.Cookie])
    }

    @Test
    fun set_cookie_unico_header_con_piu_cookie_separati_da_virgola() = runTest {
        responseQueue.add(
            redirect(
                autorizzazioneConSfida(),
                setCookie = "A=1; Path=/; Expires=Wed, 21 Oct 2099 07:28:00 GMT, B=2; Path=/; HttpOnly, C=3; Path=/",
            ),
        )
        responseQueue.add(redirect("http://127.0.0.1:8080/dopo-login"))
        responseQueue.add(redirect("http://127.0.0.1:8080/redirect-due"))
        responseQueue.add(redirect("http://127.0.0.1:8080/redirect-tre"))
        responseQueue.add(redirect(redirectFinale()))
        val code = catena().ottieniCode(credenziali(), "verifier-di-test", state)
        assertEquals("CODICE-UNO", code)
        assertEquals("A=1; B=2; C=3", recordedRequests[2].headers[HttpHeaders.Cookie])
    }

    @Test
    fun cookie_con_max_age_zero_rimosso() = runTest {
        responseQueue.add(redirect(autorizzazioneConSfida(), setCookie = "SESSIONE=abc; Path=/"))
        responseQueue.add(redirect("http://127.0.0.1:8080/dopo-login"))
        responseQueue.add(redirect("http://127.0.0.1:8080/redirect-due", setCookie = "SESSIONE=abc; Max-Age=0"))
        responseQueue.add(redirect("http://127.0.0.1:8080/redirect-tre"))
        responseQueue.add(redirect(redirectFinale()))
        val code = catena().ottieniCode(credenziali(), "verifier-di-test", state)
        assertEquals("CODICE-UNO", code)
        assertEquals("SESSIONE=abc", recordedRequests[2].headers[HttpHeaders.Cookie])
        assertNull(recordedRequests[4].headers[HttpHeaders.Cookie])
    }

    @Test
    fun catena_rete_assente_da_nome_classe() = runTest {
        simulatedNetworkError = Exception("dns-simulata")
        val errore = assertFailsWith<DidupError.ReteAssente> {
            catena().ottieniCode(credenziali(), "verifier-di-test", state)
        }
        assertTrue(errore.causa.matches(Regex("[A-Za-z0-9.]+")))
        assertFalse(errore.causa.contains("dns-simulata"))
    }
}
