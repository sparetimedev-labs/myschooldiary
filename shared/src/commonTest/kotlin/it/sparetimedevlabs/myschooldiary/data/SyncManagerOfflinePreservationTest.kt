package it.sparetimedevlabs.myschooldiary.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.Headers
import io.ktor.http.HeadersBuilder
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.utils.io.ByteReadChannel
import it.sparetimedevlabs.myschooldiary.data.diario.SyncMeta
import it.sparetimedevlabs.myschooldiary.didup.ArgoConfig
import it.sparetimedevlabs.myschooldiary.didup.DiDUPClient
import it.sparetimedevlabs.myschooldiary.didup.DidupError
import it.sparetimedevlabs.myschooldiary.didup.FornitoreVersioneArgo
import it.sparetimedevlabs.myschooldiary.didup.PayloadGrezzoStore
import it.sparetimedevlabs.myschooldiary.didup.ScambioToken
import it.sparetimedevlabs.myschooldiary.didup.SessioneToken
import it.sparetimedevlabs.myschooldiary.model.CompitoDiario
import it.sparetimedevlabs.myschooldiary.model.MateriaVista
import it.sparetimedevlabs.myschooldiary.model.ProfiloMateria
import it.sparetimedevlabs.myschooldiary.model.SnapshotSincronizzazione
import it.sparetimedevlabs.myschooldiary.model.TipoAlert
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class SyncManagerOfflinePreservationTest {

    private lateinit var sessionStore: FakeSessionStore
    private lateinit var repository: FakeDiarioRepository
    private var now = 2_000_000L

    private val cachedCompito = CompitoDiario(
        chiave = "k_preesistente",
        dataConsegna = "2026-10-15",
        dataAssegnazione = "2026-10-05",
        pkMateria = "M_HIST",
        materia = "Storia",
        testo = "Studiare pagine 100-120",
        docente = "Prof. Neri",
    )

    private val cachedProfilo = ProfiloMateria(
        pkMateria = "M_HIST",
        materia = "Storia",
        icona = "libro",
        colore = 0xFF445566.toInt(),
    )

    private val previousMeta = SyncMeta(
        ultimoTentativo = 1_000_000L,
        ultimoSuccesso = 1_000_000L,
        ultimoErrore = null,
        versioneClientArgo = "2.0.0",
    )

    private val responseQueue = mutableListOf<Pair<HttpStatusCode, String>>()
    private var simulatedNetworkError: Throwable? = null
    private lateinit var mockClient: HttpClient

    @BeforeTest
    fun setUp() {
        sessionStore = FakeSessionStore(
            SessioneToken(
                accessToken = "valid-token",
                refreshToken = "valid-refresh",
                scadeIl = 3_000_000L,
                scope = "openid",
            ),
        )
        repository = FakeDiarioRepository().apply {
            compiti.add(cachedCompito)
            profili.add(cachedProfilo)
            metaCorrente = previousMeta
        }
        now = 2_000_000L
        responseQueue.clear()
        simulatedNetworkError = null

        mockClient = HttpClient(MockEngine) {
            followRedirects = false
            engine {
                addHandler { request ->
                    // GET /profilo (anagrafica alunno, best effort): non consuma la coda delle risposte
                    if (request.method == HttpMethod.Get) {
                        return@addHandler respond("{}", HttpStatusCode.NotFound)
                    }
                    simulatedNetworkError?.let { throw it }
                    if (responseQueue.isEmpty()) {
                        error("No mock response queued")
                    }
                    val (status, body) = responseQueue.removeAt(0)
                    val h = HeadersBuilder()
                    h.append(HttpHeaders.ContentType, "application/json")
                    respond(
                        content = ByteReadChannel(body),
                        status = status,
                        headers = h.build(),
                    )
                }
            }
        }
    }

    @AfterTest
    fun tearDown() {
        mockClient.close()
    }

    private fun createSyncManager(
        scambioToken: ScambioToken? = null,
    ): SyncManager {
        val config = ArgoConfig(
            apiBase = "http://127.0.0.1:8080/api/",
            pathDashboard = "stub/dashboard",
            oauthAuthUrl = "http://127.0.0.1:8080/oauth2/auth",
            oauthTokenUrl = "http://127.0.0.1:8080/oauth2/token",
            ssoLoginUrl = "http://127.0.0.1:8080/auth/sso/login",
            clientId = "test-client",
            redirectUri = "test-uri",
            scopes = listOf("openid"),
            clientVersion = "1.0.0",
        )
        val fornitore = object : FornitoreVersioneArgo {
            override suspend fun versionePerHeader(): String = "2.1.0"
        }
        val client = DiDUPClient(
            mockClient,
            config,
            fornitore,
            PayloadGrezzoStore(debug = true),
        )
        return SyncManager(
            sessionStore = sessionStore,
            client = client,
            parser = { SnapshotSincronizzazione(emptyList(), emptyList(), emptySet()) },
            repository = repository,
            versioni = fornitore,
            scambioToken = scambioToken,
            clock = { now },
        )
    }

    @Test
    fun preserva_dati_locali_su_errore_rete() = runTest {
        simulatedNetworkError = Exception("ConnectException")
        val manager = createSyncManager()

        val esito = manager.sincronizza()

        assertTrue(esito is EsitoSincronizzazione.Fallito)
        assertTrue(esito.errore is DidupError.ReteAssente)

        // Dati persistiti rimangono intatti e interrogabili
        val compitiQuery = repository.compitiPerData("2026-10-15").first()
        assertEquals(1, compitiQuery.size)
        assertEquals("k_preesistente", compitiQuery.single().chiave)
        assertEquals("Studiare pagine 100-120", compitiQuery.single().testo)

        val profili = repository.profiliMateria().first()
        assertEquals(1, profili.size)
        assertEquals("Storia", profili.single().materia)

        // Metadata aggiornato con ultimoTentativo ma preservando ultimoSuccesso
        val meta = repository.meta().first()
        assertNotNull(meta)
        assertEquals(now, meta.ultimoTentativo)
        assertEquals(1_000_000L, meta.ultimoSuccesso) // PRESERVATO!
        assertTrue(meta.ultimoErrore?.contains("Rete") == true || meta.ultimoErrore?.contains("Connect") == true)

        // Alert derivato per errore sincro
        val alert = repository.alertAttivi().first().firstOrNull { it.chiave == DerivazioneAlert.CHIAVE_ERRORE_SINCRO }
        assertNotNull(alert)
        assertEquals(TipoAlert.ERRORE_SINCRO, alert.tipo)
    }

    @Test
    fun preserva_dati_locali_su_401_non_rinnovabile() = runTest {
        // Sessione senza refresh token
        sessionStore.salvaSessione(
            SessioneToken(
                accessToken = "expired-token",
                refreshToken = null,
                scadeIl = now + 10000,
                scope = "openid",
            ),
        )

        responseQueue.add(HttpStatusCode.Unauthorized to """{"error":"expired_session"}""")
        val manager = createSyncManager()

        val esito = manager.sincronizza()

        assertTrue(esito is EsitoSincronizzazione.Fallito)
        assertTrue(esito.errore is DidupError.SessioneScaduta)

        // Dati intatti
        val compiti = repository.compitiPerData("2026-10-15").first()
        assertEquals(1, compiti.size)
        assertEquals("k_preesistente", compiti.first().chiave)

        // Metadati preservano ultimoSuccesso
        val meta = repository.meta().first()
        assertNotNull(meta)
        assertEquals(now, meta.ultimoTentativo)
        assertEquals(1_000_000L, meta.ultimoSuccesso)

        // Alert di sessione scaduta
        val alert = repository.alertAttivi().first().firstOrNull { it.chiave == DerivazioneAlert.CHIAVE_SESSIONE }
        assertNotNull(alert)
        assertEquals(TipoAlert.SESSIONE_SCADUTA, alert.tipo)
    }

    @Test
    fun preserva_dati_locali_su_410_versione_obsoleta() = runTest {
        responseQueue.add(HttpStatusCode.Gone to """{"error":"version_deprecated"}""")
        val manager = createSyncManager()

        val esito = manager.sincronizza()

        assertTrue(esito is EsitoSincronizzazione.Fallito)
        assertTrue(esito.errore is DidupError.VersioneObsoleta)

        // Dati intatti
        val compiti = repository.compitiPerData("2026-10-15").first()
        assertEquals(1, compiti.size)
        assertEquals("k_preesistente", compiti.first().chiave)

        // Metadati preservano ultimoSuccesso
        val meta = repository.meta().first()
        assertNotNull(meta)
        assertEquals(now, meta.ultimoTentativo)
        assertEquals(1_000_000L, meta.ultimoSuccesso)

        // Alert per versione obsoleta
        val alert = repository.alertAttivi().first().firstOrNull { it.chiave == DerivazioneAlert.CHIAVE_ERRORE_SINCRO }
        assertNotNull(alert)
        assertEquals(TipoAlert.ERRORE_SINCRO, alert.tipo)
        assertTrue(alert.testo.contains("obsoleta", ignoreCase = true))
    }
}
