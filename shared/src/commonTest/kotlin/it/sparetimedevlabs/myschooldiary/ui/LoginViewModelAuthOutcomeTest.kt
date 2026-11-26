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
class LoginViewModelAuthOutcomeTest {

    private class TestSecretStore : SecretStore {
        var credenzialiSalvate: CredenzialiArgo? = null
        var haCredenzialiRisposta: Boolean = true
        var nextOutcome: AuthOutcome<CredenzialiArgo> = AuthOutcome.Cancelled
        var cancellaChiamato = false

        override fun haCredenziali(): Boolean = haCredenzialiRisposta

        override fun leggiProfiloSalvataggio(): Pair<String, String>? =
            credenzialiSalvate?.let { Pair(it.codiceScuola, it.username) }

        override suspend fun salva(credenziali: CredenzialiArgo): AuthOutcome<Unit> {
            credenzialiSalvate = credenziali
            haCredenzialiRisposta = true
            return AuthOutcome.Success(Unit)
        }

        override suspend fun leggi(): AuthOutcome<CredenzialiArgo> = nextOutcome

        override fun cancella() {
            cancellaChiamato = true
            credenzialiSalvate = null
            haCredenzialiRisposta = false
        }
    }

    private class TestSessionStore : SessionStore {
        var sessione: SessioneToken? = null
        var account: SessionAccount? = null
        var cancellato = false

        override fun salvaSessione(sessione: SessioneToken) {
            this.sessione = sessione
        }

        override fun leggiSessione(): SessioneToken? = sessione

        override fun cancellaSessione() {
            sessione = null
        }

        override fun salvaAccount(codiceScuola: String, username: String) {
            account = SessionAccount(codiceScuola, username)
        }

        override fun leggiAccount(): SessionAccount? = account

        override fun cancellaAccount() {
            account = null
        }

        override fun salvaQuickUnlock(enrolledQuickUnlock: Boolean, enrolledMode: String?, enrolledDomainState: String?) {}

        override fun leggiQuickUnlock(): QuickUnlockEnrollment = QuickUnlockEnrollment(true)

        override fun cancella() {
            cancellato = true
            sessione = null
            account = null
        }
    }

    private class TestSyncManager : Sincronizzatore {
        var syncCount = 0
        override suspend fun sincronizza(): EsitoSincronizzazione {
            syncCount++
            return EsitoSincronizzazione.Ok(SnapshotSincronizzazione(emptyList(), emptyList(), emptySet()), "2.1.0")
        }
    }

    @Test
    fun sbloccoBiometrico_successo_esegueLoginESincronizza() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val secretStore = TestSecretStore().apply {
            credenzialiSalvate = CredenzialiArgo("SG12345", "mario.rossi", "segreto")
            nextOutcome = AuthOutcome.Success(CredenzialiArgo("SG12345", "mario.rossi", "segreto"))
        }
        val sessionStore = TestSessionStore()
        val syncManager = TestSyncManager()

        val mockClient = HttpClient(MockEngine { respondOk() })
        val catenaSso = object : CatenaSso(mockClient, ArgoConfig.DEFAULT) {
            override suspend fun ottieniCode(credenziali: CredenzialiArgo, verifier: String, state: String): String = "code-123"
        }
        val scambioToken = object : ScambioToken(mockClient, ArgoConfig.DEFAULT) {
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
        assertFalse((vm.stato.value as LoginUiState.Riuscito).primoAccesso)
        assertEquals(1, syncManager.syncCount)
        assertEquals("acc-tok", sessionStore.sessione?.accessToken)
        assertFalse(secretStore.cancellaChiamato)
    }

    @Test
    fun sbloccoBiometrico_annullato_nonCancellaCredenzialiEMantieneSbloccoDisponibile() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val secretStore = TestSecretStore().apply {
            credenzialiSalvate = CredenzialiArgo("SG12345", "mario.rossi", "segreto")
            nextOutcome = AuthOutcome.Cancelled
        }
        val sessionStore = TestSessionStore()
        val syncManager = TestSyncManager()
        val mockClient = HttpClient(MockEngine { respondOk() })

        val vm = LoginViewModel(
            secretStore = secretStore,
            sessionStore = sessionStore,
            syncManager = syncManager,
            catenaSso = CatenaSso(mockClient, ArgoConfig.DEFAULT),
            scambioToken = ScambioToken(mockClient, ArgoConfig.DEFAULT),
            dispatcher = testDispatcher
        )
        advanceUntilIdle()

        vm.accediConCredenzialiSalvate()
        advanceUntilIdle()

        assertIs<LoginUiState.Errore>(vm.stato.value)
        assertTrue(vm.haCredenzialiSalvate.value, "Credenziali devono restare salvate dopo Cancelled")
        assertFalse(secretStore.cancellaChiamato, "secretStore.cancella non deve essere invocato")
    }

    @Test
    fun sbloccoBiometrico_lockedOut_mantieneDatiIntattiENotificaBlocco() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val secretStore = TestSecretStore().apply {
            credenzialiSalvate = CredenzialiArgo("SG12345", "mario.rossi", "segreto")
            nextOutcome = AuthOutcome.LockedOut
        }
        val sessionStore = TestSessionStore()
        val syncManager = TestSyncManager()
        val mockClient = HttpClient(MockEngine { respondOk() })

        val vm = LoginViewModel(
            secretStore = secretStore,
            sessionStore = sessionStore,
            syncManager = syncManager,
            catenaSso = CatenaSso(mockClient, ArgoConfig.DEFAULT),
            scambioToken = ScambioToken(mockClient, ArgoConfig.DEFAULT),
            dispatcher = testDispatcher
        )
        advanceUntilIdle()

        vm.accediConCredenzialiSalvate()
        advanceUntilIdle()

        assertIs<LoginUiState.Errore>(vm.stato.value)
        assertTrue(vm.haCredenzialiSalvate.value, "Credenziali devono restare salvate dopo LockedOut")
        assertFalse(secretStore.cancellaChiamato, "secretStore.cancella non deve essere invocato su LockedOut")
    }

    @Test
    fun sbloccoBiometrico_notAvailable_disabilitaCredenzialiSalvate() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val secretStore = TestSecretStore().apply {
            credenzialiSalvate = CredenzialiArgo("SG12345", "mario.rossi", "segreto")
            nextOutcome = AuthOutcome.NotAvailable
        }
        val sessionStore = TestSessionStore()
        val syncManager = TestSyncManager()
        val mockClient = HttpClient(MockEngine { respondOk() })

        val vm = LoginViewModel(
            secretStore = secretStore,
            sessionStore = sessionStore,
            syncManager = syncManager,
            catenaSso = CatenaSso(mockClient, ArgoConfig.DEFAULT),
            scambioToken = ScambioToken(mockClient, ArgoConfig.DEFAULT),
            dispatcher = testDispatcher
        )
        advanceUntilIdle()

        vm.accediConCredenzialiSalvate()
        advanceUntilIdle()

        assertIs<LoginUiState.Errore>(vm.stato.value)
        assertFalse(vm.haCredenzialiSalvate.value, "haCredenzialiSalvate deve diventare false su NotAvailable")
    }

    @Test
    fun sbloccoBiometrico_keyInvalidated_cancellaSecretStoreERichiedeLoginManuale() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val secretStore = TestSecretStore().apply {
            credenzialiSalvate = CredenzialiArgo("SG12345", "mario.rossi", "segreto")
            nextOutcome = AuthOutcome.KeyInvalidated
        }
        val sessionStore = TestSessionStore()
        val syncManager = TestSyncManager()
        val mockClient = HttpClient(MockEngine { respondOk() })

        val vm = LoginViewModel(
            secretStore = secretStore,
            sessionStore = sessionStore,
            syncManager = syncManager,
            catenaSso = CatenaSso(mockClient, ArgoConfig.DEFAULT),
            scambioToken = ScambioToken(mockClient, ArgoConfig.DEFAULT),
            dispatcher = testDispatcher
        )
        advanceUntilIdle()

        vm.aggiornaPassword("vecchia_password")
        vm.accediConCredenzialiSalvate()
        advanceUntilIdle()

        assertTrue(secretStore.cancellaChiamato, "secretStore.cancella deve essere invocato su KeyInvalidated")
        assertFalse(vm.haCredenzialiSalvate.value)
        assertEquals("", vm.password.value, "Password deve essere resettata")
        assertIs<LoginUiState.Errore>(vm.stato.value)
    }
}
