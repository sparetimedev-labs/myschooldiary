package it.sparetimedevlabs.myschooldiary.ui

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondOk
import it.sparetimedevlabs.myschooldiary.data.EsitoSincronizzazione
import it.sparetimedevlabs.myschooldiary.data.GestoreAlunni
import it.sparetimedevlabs.myschooldiary.data.InMemoryKeyValueStorage
import it.sparetimedevlabs.myschooldiary.data.Sincronizzatore
import it.sparetimedevlabs.myschooldiary.didup.ArgoConfig
import it.sparetimedevlabs.myschooldiary.didup.CatenaSso
import it.sparetimedevlabs.myschooldiary.didup.CredenzialiArgo
import it.sparetimedevlabs.myschooldiary.didup.ProfiloAlunno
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
import kotlin.test.assertIs
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelSelezioneAlunnoTest {

    private class Secret : SecretStore {
        override fun haCredenziali() = true
        override fun leggiProfiloSalvataggio(): Pair<String, String>? = Pair("SG1", "genitore")
        override suspend fun salva(credenziali: CredenzialiArgo): AuthOutcome<Unit> = AuthOutcome.Success(Unit)
        override suspend fun leggi(): AuthOutcome<CredenzialiArgo> =
            AuthOutcome.Success(CredenzialiArgo("SG1", "genitore", "pw"))
        override fun cancella() {}
    }

    private class Session : SessionStore {
        override fun salvaSessione(sessione: SessioneToken) {}
        override fun leggiSessione(): SessioneToken? = null
        override fun cancellaSessione() {}
        override fun salvaAccount(codiceScuola: String, username: String) {}
        override fun leggiAccount(): SessionAccount? = null
        override fun cancellaAccount() {}
        override fun salvaQuickUnlock(enrolledQuickUnlock: Boolean, enrolledMode: String?, enrolledDomainState: String?) {}
        override fun leggiQuickUnlock() = QuickUnlockEnrollment(true)
        override fun cancella() {}
    }

    private class Sync : Sincronizzatore {
        var count = 0
        override suspend fun sincronizza(): EsitoSincronizzazione {
            count++
            return EsitoSincronizzazione.Ok(SnapshotSincronizzazione(emptyList(), emptyList(), emptySet()), "1")
        }
    }

    private val anna = ProfiloAlunno("SC_1", "ANNA", codMin = "SC", token = "t1")
    private val marco = ProfiloAlunno("SC_2", "MARCO", codMin = "SC", token = "t2")

    private fun TestScope.crea(profili: List<ProfiloAlunno>, gestore: GestoreAlunni, sync: Sync): LoginViewModel {
        val http = HttpClient(MockEngine { respondOk() })
        return LoginViewModel(
            secretStore = Secret(),
            sessionStore = Session(),
            syncManager = sync,
            catenaSso = object : CatenaSso(http, ArgoConfig.DEFAULT) {
                override suspend fun ottieniCode(credenziali: CredenzialiArgo, verifier: String, state: String) = "c"
            },
            scambioToken = object : ScambioToken(http, ArgoConfig.DEFAULT) {
                override suspend fun scambia(code: String, verifier: String) = SessioneToken("a", "r", 1L, "openid")
            },
            dispatcher = StandardTestDispatcher(testScheduler),
            alunni = gestore,
            elencoProfili = { profili },
        )
    }

    @Test
    fun alunnoUnico_selezionatoAutomaticamenteESincronizza() = runTest {
        val gestore = GestoreAlunni(InMemoryKeyValueStorage())
        val sync = Sync()
        val vm = crea(listOf(anna), gestore, sync)
        advanceUntilIdle()
        vm.accediConCredenzialiSalvate()
        advanceUntilIdle()
        assertIs<LoginUiState.Riuscito>(vm.stato.value)
        assertEquals("SC_1", gestore.alunnoAttivoId.value)
        assertEquals(1, sync.count)
    }

    @Test
    fun piuAlunniSenzaScelta_mostraSelezioneEPoiSincronizzaDopoLaScelta() = runTest {
        val gestore = GestoreAlunni(InMemoryKeyValueStorage())
        val sync = Sync()
        val vm = crea(listOf(anna, marco), gestore, sync)
        advanceUntilIdle()
        vm.accediConCredenzialiSalvate()
        advanceUntilIdle()
        val stato = assertIs<LoginUiState.SelezioneAlunno>(vm.stato.value)
        assertEquals(2, stato.profili.size)
        assertEquals(0, sync.count)

        vm.selezionaAlunno("SC_2")
        advanceUntilIdle()
        assertIs<LoginUiState.Riuscito>(vm.stato.value)
        assertEquals("SC_2", gestore.alunnoAttivoId.value)
        assertEquals(1, sync.count)
    }

    @Test
    fun piuAlunniConAlunnoSalvatoValido_nonMostraIlDialog() = runTest {
        val gestore = GestoreAlunni(InMemoryKeyValueStorage()).also { it.seleziona("SC_2") }
        val sync = Sync()
        val vm = crea(listOf(anna, marco), gestore, sync)
        advanceUntilIdle()
        vm.accediConCredenzialiSalvate()
        advanceUntilIdle()
        assertIs<LoginUiState.Riuscito>(vm.stato.value)
        assertEquals("SC_2", gestore.alunnoAttivoId.value)
        assertEquals(1, sync.count)
    }

    @Test
    fun piuAlunniConAlunnoSalvatoNonPiuPresente_richiedeNuovaScelta() = runTest {
        val gestore = GestoreAlunni(InMemoryKeyValueStorage()).also { it.seleziona("SC_VECCHIO") }
        val vm = crea(listOf(anna, marco), gestore, Sync())
        advanceUntilIdle()
        vm.accediConCredenzialiSalvate()
        advanceUntilIdle()
        assertIs<LoginUiState.SelezioneAlunno>(vm.stato.value)
    }
}
