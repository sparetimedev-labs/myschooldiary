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
import it.sparetimedevlabs.myschooldiary.data.diario.RigaAlert
import it.sparetimedevlabs.myschooldiary.data.diario.RigaCompito
import it.sparetimedevlabs.myschooldiary.data.diario.RigaOrario
import it.sparetimedevlabs.myschooldiary.data.diario.RigaProfiloMateria
import it.sparetimedevlabs.myschooldiary.data.diario.RigaStatoFatto
import it.sparetimedevlabs.myschooldiary.data.diario.SyncMeta
import it.sparetimedevlabs.myschooldiary.design.CatalogoSprite
import it.sparetimedevlabs.myschooldiary.didup.ArgoConfig
import it.sparetimedevlabs.myschooldiary.didup.DiDUPClient
import it.sparetimedevlabs.myschooldiary.didup.DidupError
import it.sparetimedevlabs.myschooldiary.didup.FornitoreVersioneArgo
import it.sparetimedevlabs.myschooldiary.didup.PayloadGrezzoStore
import it.sparetimedevlabs.myschooldiary.didup.ScambioToken
import it.sparetimedevlabs.myschooldiary.didup.SessioneToken
import it.sparetimedevlabs.myschooldiary.model.Alert
import it.sparetimedevlabs.myschooldiary.model.CompitoDiario
import it.sparetimedevlabs.myschooldiary.model.MateriaVista
import it.sparetimedevlabs.myschooldiary.model.ProfiloMateria
import it.sparetimedevlabs.myschooldiary.model.SnapshotSincronizzazione
import it.sparetimedevlabs.myschooldiary.model.TipoAlert
import it.sparetimedevlabs.myschooldiary.security.QuickUnlockEnrollment
import it.sparetimedevlabs.myschooldiary.security.SessionAccount
import it.sparetimedevlabs.myschooldiary.security.SessionStore
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest

class SyncManagerTest {

    private lateinit var sessionStore: FakeSessionStore
    private lateinit var repository: FakeDiarioRepository
    private var versioneFornitore = "2.1.0"
    private var now = 1_000_000L

    private val sessioneValida = SessioneToken(
        accessToken = "test-token",
        refreshToken = null,
        scadeIl = 2_000_000L,
        scope = "openid",
    )

    private val snapValido = SnapshotSincronizzazione(
        compiti = listOf(
            CompitoDiario(
                chiave = "k1",
                dataConsegna = "2026-10-10",
                dataAssegnazione = "2026-10-01",
                pkMateria = "M1",
                materia = "Matematica",
                testo = "Esercizi",
                docente = "Rossi",
            ),
        ),
        materie = listOf(MateriaVista("M1", "Matematica")),
        scadenzeMancanti = emptySet(),
    )

    private val sampleLoginResponse = """
        {
            "success": true,
            "data": [
                {
                    "token": "xauth-123",
                    "codMin": "SC123",
                    "opzioni": [{"chiave": "OPT_1", "valore": "VAL_1"}]
                }
            ]
        }
    """.trimIndent()

    private val responseQueue = mutableListOf<Pair<HttpStatusCode, String>>()
    private lateinit var mockClient: HttpClient

    @BeforeTest
    fun setUp() {
        sessionStore = FakeSessionStore(sessioneValida)
        repository = FakeDiarioRepository()
        versioneFornitore = "2.1.0"
        now = 1_000_000L
        responseQueue.clear()

        mockClient = HttpClient(MockEngine) {
            followRedirects = false
            engine {
                addHandler { request ->
                    // GET /profilo (anagrafica alunno, best effort): non consuma la coda delle risposte
                    if (request.method == HttpMethod.Get) {
                        return@addHandler respond("{}", HttpStatusCode.NotFound)
                    }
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

    private fun enqueueSuccessSync(dashboardBody: String = """{"ping":1}""") {
        responseQueue.add(HttpStatusCode.OK to sampleLoginResponse)
        responseQueue.add(HttpStatusCode.OK to dashboardBody)
    }

    private fun createSyncManager(
        parser: (String) -> SnapshotSincronizzazione = { snapValido },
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
            override suspend fun versionePerHeader(): String = versioneFornitore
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
            parser = parser,
            repository = repository,
            versioni = fornitore,
            scambioToken = scambioToken,
            clock = { now },
        )
    }

    @Test
    fun sincronizzazione_completa_con_successo() = runTest {
        enqueueSuccessSync()
        val manager = createSyncManager()
        val esito = manager.sincronizza()

        assertTrue(esito is EsitoSincronizzazione.Ok)
        assertEquals(snapValido, esito.snap)
        assertEquals("2.1.0", esito.versioneUsata)

        assertEquals(1, repository.compiti.size)
        assertEquals("k1", repository.compiti.first().chiave)
        assertEquals(now, repository.metaCorrente?.ultimoSuccesso)
        assertEquals(now, repository.metaCorrente?.ultimoTentativo)
        assertNull(repository.metaCorrente?.ultimoErrore)
        assertEquals("2.1.0", repository.metaCorrente?.versioneClientArgo)
    }

    @Test
    fun sessione_mancante_restituisce_fallito_e_aggiorna_meta() = runTest {
        sessionStore.cancellaSessione()
        val manager = createSyncManager()
        val esito = manager.sincronizza()

        assertTrue(esito is EsitoSincronizzazione.Fallito)
        assertTrue(esito.errore is DidupError.SessioneScaduta)
        assertEquals(now, repository.metaCorrente?.ultimoTentativo)
        assertNull(repository.metaCorrente?.ultimoSuccesso)
        assertEquals("Sessione scaduta", repository.metaCorrente?.ultimoErrore)
        val alert = repository.alerts.firstOrNull { it.chiave == DerivazioneAlert.CHIAVE_SESSIONE }
        assertNotNull(alert)
        assertEquals(TipoAlert.SESSIONE_SCADUTA, alert.tipo)
    }

    @Test
    fun token_scaduto_proattivo_viene_rinnovato_se_refresh_token_presente() = runTest {
        val sessioneScaduta = SessioneToken(
            accessToken = "expired-token",
            refreshToken = "valid-refresh-token",
            scadeIl = now - 1000,
            scope = "openid",
        )
        sessionStore.salvaSessione(sessioneScaduta)

        var rinnovaChiamato = false
        val fakeScambio = object : ScambioToken(mockClient, ArgoConfig.DEFAULT) {
            override suspend fun rinnova(refreshToken: String, scopePrecedente: String): SessioneToken {
                rinnovaChiamato = true
                assertEquals("valid-refresh-token", refreshToken)
                return SessioneToken(
                    accessToken = "refreshed-token",
                    refreshToken = "new-refresh-token",
                    scadeIl = now + 3600_000,
                    scope = scopePrecedente,
                )
            }
        }

        enqueueSuccessSync()
        val manager = createSyncManager(scambioToken = fakeScambio)
        val esito = manager.sincronizza()

        assertTrue(esito is EsitoSincronizzazione.Ok)
        assertTrue(rinnovaChiamato)
        assertEquals("refreshed-token", sessionStore.leggiSessione()?.accessToken)
        assertEquals("new-refresh-token", sessionStore.leggiSessione()?.refreshToken)
    }

    @Test
    fun token_scaduto_proattivo_senza_refresh_token_fallisce_su_api() = runTest {
        val sessioneScadutaSenzaRefresh = SessioneToken(
            accessToken = "expired-token",
            refreshToken = null,
            scadeIl = now - 1000,
            scope = "openid",
        )
        sessionStore.salvaSessione(sessioneScadutaSenzaRefresh)

        responseQueue.add(HttpStatusCode.Unauthorized to """{"error":"expired"}""")
        val manager = createSyncManager()
        val esito = manager.sincronizza()

        assertTrue(esito is EsitoSincronizzazione.Fallito)
        assertTrue(esito.errore is DidupError.SessioneScaduta)
    }

    @Test
    fun refresh_reattivo_su_401_in_fetch_dashboard() = runTest {
        val sessioneConRefresh = SessioneToken(
            accessToken = "old-token",
            refreshToken = "valid-refresh-token",
            scadeIl = now + 10000,
            scope = "openid",
        )
        sessionStore.salvaSessione(sessioneConRefresh)

        var rinnovaChiamato = false
        val fakeScambio = object : ScambioToken(mockClient, ArgoConfig.DEFAULT) {
            override suspend fun rinnova(refreshToken: String, scopePrecedente: String): SessioneToken {
                rinnovaChiamato = true
                return SessioneToken(
                    accessToken = "refreshed-token",
                    refreshToken = "valid-refresh-token",
                    scadeIl = now + 3600_000,
                    scope = scopePrecedente,
                )
            }
        }

        // Primo tentativo login fallisce con 401
        responseQueue.add(HttpStatusCode.Unauthorized to """{"error":"expired"}""")
        // Secondo tentativo (dopo refresh reattivo) ha successo
        responseQueue.add(HttpStatusCode.OK to sampleLoginResponse)
        responseQueue.add(HttpStatusCode.OK to """{"ping":1}""")

        val manager = createSyncManager(scambioToken = fakeScambio)
        val esito = manager.sincronizza()

        assertTrue(esito is EsitoSincronizzazione.Ok)
        assertTrue(rinnovaChiamato)
        assertEquals("refreshed-token", sessionStore.leggiSessione()?.accessToken)
    }

    @Test
    fun refresh_reattivo_fallisce_solo_un_tentativo_ammesso() = runTest {
        val sessioneConRefresh = SessioneToken(
            accessToken = "old-token",
            refreshToken = "valid-refresh-token",
            scadeIl = now + 10000,
            scope = "openid",
        )
        sessionStore.salvaSessione(sessioneConRefresh)

        var rinnovaCount = 0
        val fakeScambio = object : ScambioToken(mockClient, ArgoConfig.DEFAULT) {
            override suspend fun rinnova(refreshToken: String, scopePrecedente: String): SessioneToken {
                rinnovaCount++
                return SessioneToken(
                    accessToken = "refreshed-token",
                    refreshToken = "valid-refresh-token",
                    scadeIl = now + 3600_000,
                    scope = scopePrecedente,
                )
            }
        }

        // Primo tentativo 401
        responseQueue.add(HttpStatusCode.Unauthorized to """{"error":"expired"}""")
        // Secondo tentativo ancora 401
        responseQueue.add(HttpStatusCode.Unauthorized to """{"error":"expired_again"}""")

        val manager = createSyncManager(scambioToken = fakeScambio)
        val esito = manager.sincronizza()

        assertTrue(esito is EsitoSincronizzazione.Fallito)
        assertTrue(esito.errore is DidupError.SessioneScaduta)
        assertEquals(1, rinnovaCount)
    }

    @Test
    fun snapshot_vuoto_rifiutato_se_db_popolato() = runTest {
        repository.compiti.add(snapValido.compiti.first())
        enqueueSuccessSync()
        val manager = createSyncManager(parser = { SnapshotSincronizzazione(emptyList(), emptyList(), emptySet()) })
        val esito = manager.sincronizza()

        assertTrue(esito is EsitoSincronizzazione.Fallito)
        assertTrue(esito.errore is DidupError.SchemaDrift)
        assertEquals(1, repository.compiti.size) // Cached records preserved!
    }
}

class FakeSessionStore(var sessione: SessioneToken? = null) : SessionStore {
    var account: SessionAccount? = null
    var quickUnlock = QuickUnlockEnrollment(false)

    override fun salvaSessione(sessione: SessioneToken) {
        this.sessione = sessione
    }

    override fun leggiSessione(): SessioneToken? = sessione

    override fun cancellaSessione() {
        this.sessione = null
    }

    override fun salvaAccount(codiceScuola: String, username: String) {
        this.account = SessionAccount(codiceScuola, username)
    }

    override fun leggiAccount(): SessionAccount? = account

    override fun cancellaAccount() {
        this.account = null
    }

    override fun salvaQuickUnlock(enrolledQuickUnlock: Boolean, enrolledMode: String?, enrolledDomainState: String?) {
        this.quickUnlock = QuickUnlockEnrollment(enrolledQuickUnlock, enrolledMode, enrolledDomainState)
    }

    override fun leggiQuickUnlock(): QuickUnlockEnrollment = quickUnlock

    override fun cancella() {
        this.sessione = null
        this.account = null
        this.quickUnlock = QuickUnlockEnrollment(false)
    }
}

class FakeDiarioRepository : DiarioRepository {
    val compiti = mutableListOf<CompitoDiario>()
    val profili = mutableListOf<ProfiloMateria>()
    val stati = mutableMapOf<String, Boolean>()
    val alerts = mutableListOf<Alert>()
    var metaCorrente: SyncMeta? = null

    override fun compitiPerData(data: String): Flow<List<CompitoDiario>> =
        flowOf(compiti.filter { it.dataConsegna == data })

    override fun compitiIntervallo(da: String, a: String): Flow<List<CompitoDiario>> =
        flowOf(compiti)

    override fun statiFatto(chiavi: Set<String>): Flow<Map<String, Boolean>> =
        flowOf(stati.filterKeys { it in chiavi })

    override fun profiliMateria(): Flow<List<ProfiloMateria>> = flowOf(profili)

    override fun alertAttivi(): Flow<List<Alert>> = flowOf(alerts.filter { it.risoltoIl == null })

    override fun alertRisolti(): Flow<List<Alert>> = flowOf(alerts.filter { it.risoltoIl != null })

    override fun meta(): Flow<SyncMeta?> = flowOf(metaCorrente)

    override suspend fun applicaSnapshot(snap: SnapshotSincronizzazione): EsitoApplicazione {
        if (snap.compiti.isEmpty() && compiti.isNotEmpty()) {
            return EsitoApplicazione.Rifiutato
        }
        compiti.clear()
        compiti.addAll(snap.compiti)
        val pksSnapshot = snap.materie.map { it.pkMateria }.toSet()
        val esistentiMap = profili.associateBy { it.pkMateria }
        val giaNote = esistentiMap.keys
        var usati = profili
            .filter { it.pkMateria in pksSnapshot }
            .map { it.colore }
            .toSet()
        snap.materie
            .filter { it.pkMateria !in giaNote }
            .forEach { materia ->
                val colore = AssegnazionePalette.prossimoColore(usati)
                val iconaAutomatica = CatalogoSprite.trovaIconaPerMateria(materia.materia)?.nome
                profili.add(
                    ProfiloMateria(
                        pkMateria = materia.pkMateria,
                        materia = materia.materia,
                        icona = iconaAutomatica,
                        colore = colore,
                    ),
                )
                usati = usati + colore
            }
        snap.materie
            .filter { it.pkMateria in giaNote }
            .forEach { materia ->
                val esistente = esistentiMap[materia.pkMateria]
                if (esistente != null && esistente.icona == null) {
                    val iconaAutomatica = CatalogoSprite.trovaIconaPerMateria(materia.materia)?.nome
                    if (iconaAutomatica != null) {
                        val idx = profili.indexOfFirst { it.pkMateria == materia.pkMateria }
                        if (idx >= 0) {
                            profili[idx] = esistente.copy(icona = iconaAutomatica)
                        }
                    }
                }
            }
        return EsitoApplicazione.Applicato
    }

    override suspend fun segnaFatto(chiave: String, fatto: Boolean) {
        stati[chiave] = fatto
    }

    override suspend fun segnaAlertLetto(chiave: String) {
        val idx = alerts.indexOfFirst { it.chiave == chiave }
        if (idx >= 0) alerts[idx] = alerts[idx].copy(letto = true)
    }

    override suspend fun salvaProfilo(profilo: ProfiloMateria) {
        profili.removeAll { it.pkMateria == profilo.pkMateria }
        profili.add(profilo)
    }

    override suspend fun aggiornaMeta(meta: SyncMeta) {
        metaCorrente = meta
    }

    override suspend fun salvaAlerts(alerts: List<Alert>) {
        for (a in alerts) {
            this.alerts.removeAll { it.chiave == a.chiave }
            this.alerts.add(a)
        }
    }

    override suspend fun tuttiStatiFatto(): List<RigaStatoFatto> = emptyList()

    override suspend fun salvaStatiFatto(stati: List<RigaStatoFatto>) {}

    override fun orarioSettimana(): Flow<List<RigaOrario>> = flowOf(emptyList())
    override suspend fun salvaMateriaOrario(riga: RigaOrario) {}
}
