package it.sparetimedevlabs.myschooldiary.ui

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondOk
import it.sparetimedevlabs.myschooldiary.data.EsitoSincronizzazione
import it.sparetimedevlabs.myschooldiary.data.Sincronizzatore
import it.sparetimedevlabs.myschooldiary.didup.ArgoConfig
import it.sparetimedevlabs.myschooldiary.didup.CatenaSso
import it.sparetimedevlabs.myschooldiary.didup.CredenzialiArgo
import it.sparetimedevlabs.myschooldiary.didup.ScambioToken
import it.sparetimedevlabs.myschooldiary.didup.SessioneToken
import it.sparetimedevlabs.myschooldiary.model.SnapshotSincronizzazione
import it.sparetimedevlabs.myschooldiary.security.AuthOutcome
import it.sparetimedevlabs.myschooldiary.security.QuickUnlockEnrollment
import it.sparetimedevlabs.myschooldiary.security.SecretStore
import it.sparetimedevlabs.myschooldiary.security.SessionAccount
import it.sparetimedevlabs.myschooldiary.security.SessionStore
import it.sparetimedevlabs.myschooldiary.ui.login.LoginUiState
import it.sparetimedevlabs.myschooldiary.ui.login.LoginViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelResetTest {

    private class TestSecretStore : SecretStore {
        var credenzialiSalvate: CredenzialiArgo? = CredenzialiArgo("SC1", "utente", "pwd")
        var haCredenzialiRisposta: Boolean = true

        override fun haCredenziali(): Boolean = haCredenzialiRisposta
        override fun leggiProfiloSalvataggio(): Pair<String, String>? =
            credenzialiSalvate?.let { Pair(it.codiceScuola, it.username) }

        override suspend fun salva(credenziali: CredenzialiArgo): AuthOutcome<Unit> {
            credenzialiSalvate = credenziali
            haCredenzialiRisposta = true
            return AuthOutcome.Success(Unit)
        }

        override suspend fun leggi(): AuthOutcome<CredenzialiArgo> =
            credenzialiSalvate?.let { AuthOutcome.Success(it) } ?: AuthOutcome.NotAvailable

        override fun cancella() {
            credenzialiSalvate = null
            haCredenzialiRisposta = false
        }
    }

    private class TestSessionStore : SessionStore {
        var sessione: SessioneToken? = null

        override fun salvaSessione(sessione: SessioneToken) { this.sessione = sessione }
        override fun leggiSessione(): SessioneToken? = sessione
        override fun cancellaSessione() { sessione = null }
        override fun salvaAccount(codiceScuola: String, username: String) {}
        override fun leggiAccount(): SessionAccount? = null
        override fun cancellaAccount() {}
        override fun salvaQuickUnlock(enrolledQuickUnlock: Boolean, enrolledMode: String?, enrolledDomainState: String?) {}
        override fun leggiQuickUnlock() = QuickUnlockEnrollment(false)
        override fun cancella() { sessione = null }
    }

    private class TestSyncManager : Sincronizzatore {
        var sincronizzaChiamato = false

        override suspend fun sincronizza(): EsitoSincronizzazione {
            sincronizzaChiamato = true
            return EsitoSincronizzazione.Ok(SnapshotSincronizzazione(emptyList(), emptyList(), emptySet()), "2.1.0")
        }
    }

    @Test
    fun quando_login_ha_successo_consumaStatoRiuscito_reimposta_stato_iniziale() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val secretStore = TestSecretStore()
        val sessionStore = TestSessionStore()
        val syncManager = TestSyncManager()

        val mockEngine = MockEngine { request ->
            when (request.url.encodedPath) {
                "/token" -> respondOk("""{"access_token":"token123","refresh_token":"ref123","expires_in":3600,"scope":"openid"}""")
                else -> respondOk("")
            }
        }
        val httpClient = HttpClient(mockEngine)
        val argoConfig = ArgoConfig.DEFAULT
        val catenaSso = object : CatenaSso(httpClient, argoConfig) {
            override suspend fun ottieniCode(credenziali: CredenzialiArgo, verifier: String, state: String): String = "code-123"
        }
        val scambioToken = object : ScambioToken(httpClient, argoConfig) {
            override suspend fun scambia(code: String, verifier: String): SessioneToken =
                SessioneToken("acc-tok", "ref-tok", 3600L, "openid")
        }

        val vm = LoginViewModel(
            secretStore = secretStore,
            sessionStore = sessionStore,
            syncManager = syncManager,
            catenaSso = catenaSso,
            scambioToken = scambioToken,
            dispatcher = testDispatcher
        )

        advanceUntilIdle()

        // Sblocco con credenziali salvate porta a LoginUiState.Riuscito
        vm.accediConCredenzialiSalvate()
        advanceUntilIdle()

        assertIs<LoginUiState.Riuscito>(vm.stato.value)

        // Consumo dell'evento di successo deve resettare lo stato a Iniziale
        vm.consumaStatoRiuscito()
        assertEquals(LoginUiState.Iniziale, vm.stato.value)
    }

    @Test
    fun resetPerLogout_cancella_tutti_i_campi_e_reimposta_stato_iniziale() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val secretStore = TestSecretStore()
        val sessionStore = TestSessionStore()
        val syncManager = TestSyncManager()

        val mockEngine = MockEngine { respondOk("") }
        val httpClient = HttpClient(mockEngine)
        val argoConfig = ArgoConfig.DEFAULT
        val catenaSso = object : CatenaSso(httpClient, argoConfig) {
            override suspend fun ottieniCode(credenziali: CredenzialiArgo, verifier: String, state: String): String = "code-123"
        }
        val scambioToken = object : ScambioToken(httpClient, argoConfig) {
            override suspend fun scambia(code: String, verifier: String): SessioneToken =
                SessioneToken("acc-tok", "ref-tok", 3600L, "openid")
        }

        val vm = LoginViewModel(
            secretStore = secretStore,
            sessionStore = sessionStore,
            syncManager = syncManager,
            catenaSso = catenaSso,
            scambioToken = scambioToken,
            dispatcher = testDispatcher
        )

        advanceUntilIdle()
        vm.aggiornaCodiceScuola("SC12345")
        vm.aggiornaUsername("mario.rossi")
        vm.aggiornaPassword("segreto")

        // Simulazione logout
        vm.resetPerLogout()

        assertEquals(LoginUiState.Iniziale, vm.stato.value)
        assertEquals("", vm.codiceScuola.value)
        assertEquals("", vm.username.value)
        assertEquals("", vm.password.value)
        assertFalse(vm.haCredenzialiSalvate.value)
    }

    @Test
    fun preparaAccessoDaBanner_se_stato_era_riuscito_lo_riporta_a_iniziale() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val secretStore = TestSecretStore()
        val sessionStore = TestSessionStore()
        val syncManager = TestSyncManager()

        val mockEngine = MockEngine { request ->
            when (request.url.encodedPath) {
                "/token" -> respondOk("""{"access_token":"token123","refresh_token":"ref123","expires_in":3600,"scope":"openid"}""")
                else -> respondOk("")
            }
        }
        val httpClient = HttpClient(mockEngine)
        val argoConfig = ArgoConfig.DEFAULT
        val catenaSso = object : CatenaSso(httpClient, argoConfig) {
            override suspend fun ottieniCode(credenziali: CredenzialiArgo, verifier: String, state: String): String = "code-123"
        }
        val scambioToken = object : ScambioToken(httpClient, argoConfig) {
            override suspend fun scambia(code: String, verifier: String): SessioneToken =
                SessioneToken("acc-tok", "ref-tok", 3600L, "openid")
        }

        val vm = LoginViewModel(
            secretStore = secretStore,
            sessionStore = sessionStore,
            syncManager = syncManager,
            catenaSso = catenaSso,
            scambioToken = scambioToken,
            dispatcher = testDispatcher
        )

        advanceUntilIdle()
        vm.accediConCredenzialiSalvate()
        advanceUntilIdle()
        assertIs<LoginUiState.Riuscito>(vm.stato.value)

        // Se si clicca il banner offline, preparaAccessoDaBanner deve neutralizzare lo stato Riuscito residuo
        vm.preparaAccessoDaBanner()
        assertEquals(LoginUiState.Iniziale, vm.stato.value)
    }

    @Test
    fun consumaStatoRiuscito_nonModificaStatoSeNonRiuscito() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val secretStore = TestSecretStore().apply {
            credenzialiSalvate = null
            haCredenzialiRisposta = false
        }
        val sessionStore = TestSessionStore()
        val syncManager = TestSyncManager()

        val mockEngine = MockEngine { respondOk("") }
        val httpClient = HttpClient(mockEngine)
        val argoConfig = ArgoConfig.DEFAULT
        val catenaSso = object : CatenaSso(httpClient, argoConfig) {
            override suspend fun ottieniCode(credenziali: CredenzialiArgo, verifier: String, state: String): String = "code-123"
        }
        val scambioToken = object : ScambioToken(httpClient, argoConfig) {
            override suspend fun scambia(code: String, verifier: String): SessioneToken =
                SessioneToken("acc-tok", "ref-tok", 3600L, "openid")
        }

        val vm = LoginViewModel(
            secretStore = secretStore,
            sessionStore = sessionStore,
            syncManager = syncManager,
            catenaSso = catenaSso,
            scambioToken = scambioToken,
            dispatcher = testDispatcher
        )

        advanceUntilIdle()
        assertEquals(LoginUiState.Iniziale, vm.stato.value)

        // Se lo stato è Iniziale, consumaStatoRiuscito lo lascia Iniziale
        vm.consumaStatoRiuscito()
        assertEquals(LoginUiState.Iniziale, vm.stato.value)

        // Simula tentativo di sblocco fallito
        vm.accediConCredenzialiSalvate()
        advanceUntilIdle()
        assertIs<LoginUiState.Errore>(vm.stato.value)

        // Se lo stato è Errore, consumaStatoRiuscito non deve sovrascriverlo
        vm.consumaStatoRiuscito()
        assertIs<LoginUiState.Errore>(vm.stato.value)
    }
}
