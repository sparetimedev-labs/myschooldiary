package it.sparetimedevlabs.myschooldiary.didup

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class DiDUPClientMultiAlunnoTest {

    private val sessione = SessioneToken("AT", null, 1700000000123L, "openid")
    private val versione = object : FornitoreVersioneArgo {
        override suspend fun versionePerHeader(): String = "7.7.7"
    }
    private val json = headersOf(HttpHeaders.ContentType, "application/json")

    private val config = ArgoConfig(
        apiBase = "http://127.0.0.1:8080/api/",
        pathDashboard = "dashboard/dashboard",
        oauthAuthUrl = "http://127.0.0.1:8080/oauth2/auth",
        oauthTokenUrl = "http://127.0.0.1:8080/oauth2/token",
        ssoLoginUrl = "http://127.0.0.1:8080/auth/sso/login",
        clientId = "c",
        redirectUri = "diario.test://callback",
        scopes = listOf("openid"),
        clientVersion = "9.9.9",
    )

    private val loginDueFigli = """
        {"success":true,"data":[
          {"token":"tok-anna","codMin":"SC1","opzioni":[]},
          {"token":"tok-bea","codMin":"SC1","opzioni":[{"chiave":"K","valore":"V"}]},
          {"token":"tok-off","codMin":"SC1","opzioni":[],"profiloDisabilitato":true}
        ]}
    """.trimIndent()

    private val dashboardRichieste = mutableListOf<String?>()

    private fun client(profiloStatus: HttpStatusCode = HttpStatusCode.OK) = HttpClient(MockEngine) {
        followRedirects = false
        engine {
            addHandler { req ->
                val path = req.url.encodedPath
                when {
                    req.method == HttpMethod.Post && path.endsWith("/login") ->
                        respond(loginDueFigli, HttpStatusCode.OK, json)
                    req.method == HttpMethod.Get && path.endsWith("/profilo") -> {
                        if (profiloStatus != HttpStatusCode.OK) {
                            respond("{}", profiloStatus, json)
                        } else {
                            val body = when (req.headers["x-auth-token"]) {
                                "tok-anna" -> """{"success":true,"data":{"alunno":{"nome":"Anna","cognome":"Rossi","nominativo":"Rossi Anna"}}}"""
                                else -> """{"success":true,"data":{"alunno":{"nome":"Beatrice","cognome":"Rossi","prgAlunno":7}}}"""
                            }
                            respond(body, HttpStatusCode.OK, json)
                        }
                    }
                    req.method == HttpMethod.Post && path.endsWith("/dashboard/dashboard") -> {
                        dashboardRichieste += req.headers["x-auth-token"]
                        respond("""{"success":true,"data":{"dati":[]}}""", HttpStatusCode.OK, json)
                    }
                    else -> error("Richiesta inattesa: ${req.method} $path")
                }
            }
        }
    }

    private fun didup(http: HttpClient) = DiDUPClient(http, config, versione, PayloadGrezzoStore(), { "cid" })

    @Test
    fun fetchProfiliAlunni_unoPerFiglioSenzaDisabilitati_conIdStabile() = runTest {
        val profili = didup(client()).fetchProfiliAlunni(sessione)
        assertEquals(2, profili.size)
        assertEquals("SC1_rossi-anna", profili[0].alunnoId)
        assertEquals("Rossi Anna", profili[0].nominativo)
        assertEquals("tok-anna", profili[0].token)
        assertEquals("SC1_7", profili[1].alunnoId)
        assertEquals("Beatrice Rossi", profili[1].nominativo)
        assertEquals(mapOf("K" to "V"), profili[1].opzioni)
    }

    @Test
    fun fetchProfiliAlunni_profiloNonDisponibile_usaIdDiRipiego() = runTest {
        val profili = didup(client(HttpStatusCode.InternalServerError)).fetchProfiliAlunni(sessione)
        assertEquals(listOf("SC1_p0", "SC1_p1"), profili.map { it.alunnoId })
    }

    @Test
    fun fetchDashboard_usaTokenDellaSchedaSelezionata() = runTest {
        val d = didup(client())
        val profili = d.fetchProfiliAlunni(sessione)
        d.fetchDashboard(sessione, profili[1])
        assertEquals(listOf<String?>("tok-bea"), dashboardRichieste)
        assertTrue(profili[1].toString().contains("token=***"))
    }
}
