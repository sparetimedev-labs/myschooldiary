package it.sparetimedevlabs.myschooldiary.ui

import it.sparetimedevlabs.myschooldiary.data.ConfigRemotaRepository
import it.sparetimedevlabs.myschooldiary.data.DiarioRepository
import it.sparetimedevlabs.myschooldiary.data.EsitoApplicazione
import it.sparetimedevlabs.myschooldiary.data.KeyValueStorage
import it.sparetimedevlabs.myschooldiary.data.diario.RigaOrario
import it.sparetimedevlabs.myschooldiary.data.diario.RigaStatoFatto
import it.sparetimedevlabs.myschooldiary.data.diario.SyncMeta
import it.sparetimedevlabs.myschooldiary.didup.CredenzialiArgo
import it.sparetimedevlabs.myschooldiary.didup.SessioneToken
import it.sparetimedevlabs.myschooldiary.model.Alert
import it.sparetimedevlabs.myschooldiary.model.CompitoDiario
import it.sparetimedevlabs.myschooldiary.model.ProfiloMateria
import it.sparetimedevlabs.myschooldiary.model.SnapshotSincronizzazione
import it.sparetimedevlabs.myschooldiary.security.AuthOutcome
import it.sparetimedevlabs.myschooldiary.security.QuickUnlockEnrollment
import it.sparetimedevlabs.myschooldiary.security.SecretStore
import it.sparetimedevlabs.myschooldiary.security.SessionAccount
import it.sparetimedevlabs.myschooldiary.security.SessionStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class ImpostazioniViewModelLogoutTest {

    private class InMemoryStorage : KeyValueStorage {
        val map = mutableMapOf<String, Any?>()

        override fun getString(key: String, default: String?): String? =
            map[key] as? String ?: default

        override fun putString(key: String, value: String?) {
            if (value == null) {
                map.remove(key)
            } else {
                map[key] = value
            }
        }

        override fun getBoolean(key: String, default: Boolean): Boolean =
            map[key] as? Boolean ?: default

        override fun putBoolean(key: String, value: Boolean) {
            map[key] = value
        }

        override fun getInt(key: String, default: Int): Int =
            map[key] as? Int ?: default

        override fun putInt(key: String, value: Int) {
            map[key] = value
        }

        override fun getLong(key: String, default: Long): Long =
            map[key] as? Long ?: default

        override fun putLong(key: String, value: Long) {
            map[key] = value
        }

        override fun remove(key: String) {
            map.remove(key)
        }

        override fun clear() {
            map.clear()
        }
    }

    private class TestSecretStore : SecretStore {
        var cancellato = false
        var credenzialiPresenti = true

        override fun haCredenziali(): Boolean = credenzialiPresenti
        override fun leggiProfiloSalvataggio(): Pair<String, String>? = if (credenzialiPresenti) Pair("SG1", "user") else null
        override suspend fun salva(credenziali: CredenzialiArgo): AuthOutcome<Unit> = AuthOutcome.Success(Unit)
        override suspend fun leggi(): AuthOutcome<CredenzialiArgo> =
            if (credenzialiPresenti) AuthOutcome.Success(CredenzialiArgo("SG1", "user", "pass"))
            else AuthOutcome.NotAvailable

        override fun cancella() {
            cancellato = true
            credenzialiPresenti = false
        }
    }

    private class TestSessionStore : SessionStore {
        var cancellato = false
        var token: SessioneToken? = SessioneToken("tok", "ref", 3600L, "openid")

        override fun salvaSessione(sessione: SessioneToken) { token = sessione }
        override fun leggiSessione(): SessioneToken? = token
        override fun cancellaSessione() { token = null }
        override fun salvaAccount(codiceScuola: String, username: String) {}
        override fun leggiAccount(): SessionAccount? = null
        override fun cancellaAccount() {}
        override fun salvaQuickUnlock(enrolledQuickUnlock: Boolean, enrolledMode: String?, enrolledDomainState: String?) {}
        override fun leggiQuickUnlock(): QuickUnlockEnrollment = QuickUnlockEnrollment(false)
        override fun cancella() {
            cancellato = true
            token = null
        }
    }

    private class EmptyDiarioRepository : DiarioRepository {
        override fun compitiPerData(data: String): Flow<List<CompitoDiario>> = flowOf(emptyList())
        override fun compitiIntervallo(da: String, a: String): Flow<List<CompitoDiario>> = flowOf(emptyList())
        override fun statiFatto(chiavi: Set<String>): Flow<Map<String, Boolean>> = flowOf(emptyMap())
        override fun profiliMateria(): Flow<List<ProfiloMateria>> = flowOf(emptyList())
        override fun alertAttivi(): Flow<List<Alert>> = flowOf(emptyList())
        override fun alertRisolti(): Flow<List<Alert>> = flowOf(emptyList())
        override fun meta(): Flow<SyncMeta?> = flowOf(null)
        override fun orarioSettimana(): Flow<List<RigaOrario>> = flowOf(emptyList())
        override suspend fun applicaSnapshot(snap: SnapshotSincronizzazione): EsitoApplicazione = EsitoApplicazione.Applicato
        override suspend fun segnaFatto(chiave: String, fatto: Boolean) {}
        override suspend fun segnaAlertLetto(chiave: String) {}
        override suspend fun salvaProfilo(profilo: ProfiloMateria) {}
        override suspend fun aggiornaMeta(meta: SyncMeta) {}
        override suspend fun salvaAlerts(alerts: List<Alert>) {}
        override suspend fun tuttiStatiFatto(): List<RigaStatoFatto> = emptyList()
        override suspend fun salvaStatiFatto(stati: List<RigaStatoFatto>) {}
    }

    @Test
    fun logout_cancellaSecretStoreSessionStoreEVersioneManuale() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val storage = InMemoryStorage()
        val configRemota = ConfigRemotaRepository(storage, testDispatcher)
        configRemota.impostaVersioneManuale("2.5.0")

        val secretStore = TestSecretStore()
        val sessionStore = TestSessionStore()
        val repo = EmptyDiarioRepository()

        val vm = ImpostazioniViewModel(
            repository = repo,
            secretStore = secretStore,
            sessionStore = sessionStore,
            configRemota = configRemota,
            dispatcher = testDispatcher
        )
        advanceUntilIdle()

        assertEquals("2.5.0", vm.versioneCorrente.value)

        vm.logout()
        advanceUntilIdle()

        assertTrue(secretStore.cancellato, "SecretStore deve essere cancellato")
        assertTrue(sessionStore.cancellato, "SessionStore deve essere cancellato")
        assertNull(storage.getString(ConfigRemotaRepository.CHIAVE_VERSIONE_MANUALE, null), "Versione manuale deve essere rimossa")
    }

    @Test
    fun esci_esegueStesseOperazioniDiLogout() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val storage = InMemoryStorage()
        val configRemota = ConfigRemotaRepository(storage, testDispatcher)
        val secretStore = TestSecretStore()
        val sessionStore = TestSessionStore()

        val vm = ImpostazioniViewModel(
            repository = EmptyDiarioRepository(),
            secretStore = secretStore,
            sessionStore = sessionStore,
            configRemota = configRemota,
            dispatcher = testDispatcher
        )
        advanceUntilIdle()

        vm.esci()
        advanceUntilIdle()

        assertTrue(secretStore.cancellato)
        assertTrue(sessionStore.cancellato)
    }
}
