package it.sparetimedevlabs.myschooldiary.ui

import it.sparetimedevlabs.myschooldiary.data.DiarioRepository
import it.sparetimedevlabs.myschooldiary.data.EsitoApplicazione
import it.sparetimedevlabs.myschooldiary.data.EsitoSincronizzazione
import it.sparetimedevlabs.myschooldiary.data.Sincronizzatore
import it.sparetimedevlabs.myschooldiary.data.diario.RigaAlert
import it.sparetimedevlabs.myschooldiary.data.diario.RigaCompito
import it.sparetimedevlabs.myschooldiary.data.diario.RigaOrario
import it.sparetimedevlabs.myschooldiary.data.diario.RigaProfiloMateria
import it.sparetimedevlabs.myschooldiary.data.diario.RigaStatoFatto
import it.sparetimedevlabs.myschooldiary.data.diario.SyncMeta
import it.sparetimedevlabs.myschooldiary.didup.DidupError
import it.sparetimedevlabs.myschooldiary.model.Alert
import it.sparetimedevlabs.myschooldiary.model.CompitoDiario
import it.sparetimedevlabs.myschooldiary.model.ProfiloMateria
import it.sparetimedevlabs.myschooldiary.model.SnapshotSincronizzazione
import it.sparetimedevlabs.myschooldiary.ui.diario.DiarioUiState
import it.sparetimedevlabs.myschooldiary.ui.diario.SyncBannerCategoria
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class DiarioViewModelSyncStateTest {

    private class FakeDiarioRepository : DiarioRepository {
        val compitiMap = mutableMapOf<String, List<CompitoDiario>>()
        val statiFattoMap = mutableMapOf<String, Boolean>()
        val profiliList = mutableListOf<ProfiloMateria>()
        val metaFlow = MutableStateFlow<SyncMeta?>(null)

        override fun compitiPerData(data: String): Flow<List<CompitoDiario>> =
            flowOf(compitiMap[data].orEmpty())

        override fun compitiIntervallo(da: String, a: String): Flow<List<CompitoDiario>> =
            flowOf(compitiMap.values.flatten().filter { it.dataConsegna in da..a })

        override fun statiFatto(chiavi: Set<String>): Flow<Map<String, Boolean>> =
            flowOf(statiFattoMap.filterKeys { it in chiavi })

        override fun profiliMateria(): Flow<List<ProfiloMateria>> =
            flowOf(profiliList)

        override fun alertAttivi(): Flow<List<Alert>> = flowOf(emptyList())
        override fun alertRisolti(): Flow<List<Alert>> = flowOf(emptyList())
        override fun meta(): Flow<SyncMeta?> = metaFlow

        override suspend fun applicaSnapshot(snap: SnapshotSincronizzazione): EsitoApplicazione =
            EsitoApplicazione.Applicato

        override suspend fun segnaFatto(chiave: String, fatto: Boolean) {
            statiFattoMap[chiave] = fatto
        }

        override suspend fun segnaAlertLetto(chiave: String) {}
        override suspend fun salvaProfilo(profilo: ProfiloMateria) {}
        override suspend fun aggiornaMeta(meta: SyncMeta) {
            metaFlow.value = meta
        }

        override suspend fun salvaAlerts(alerts: List<Alert>) {}
        override suspend fun tuttiStatiFatto(): List<RigaStatoFatto> = emptyList()
        override suspend fun salvaStatiFatto(stati: List<RigaStatoFatto>) {}
    }

    private class FakeSyncManager : Sincronizzatore {
        var esitoDaRestituire: EsitoSincronizzazione =
            EsitoSincronizzazione.Ok(SnapshotSincronizzazione(emptyList(), emptyList(), emptySet()), "2.1.0")

        override suspend fun sincronizza(): EsitoSincronizzazione = esitoDaRestituire
    }

    @Test
    fun testOfflineSyncFailureProducesOfflineBannerAndPreservesCache() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeDiarioRepository()
        val syncManager = FakeSyncManager()
        val dataTest = LocalDate(2026, 10, 31)

        val compito = CompitoDiario(
            chiave = "k1",
            dataConsegna = "2026-10-31",
            dataAssegnazione = "2026-10-25",
            materia = "Matematica",
            testo = "Esercizi pag 42",
            pkMateria = "MAT_1",
            docente = "Prof. Rossi"
        )
        repository.compitiMap["2026-10-31"] = listOf(compito)
        repository.metaFlow.value = SyncMeta(
            ultimoTentativo = 1000L,
            ultimoSuccesso = 1000L,
            ultimoErrore = null,
            versioneClientArgo = "2.1.0"
        )

        val vm = DiarioViewModel(
            repository = repository,
            syncManager = syncManager,
            giornoIniziale = dataTest,
            dispatcher = dispatcher,
            clock = { 2000L }
        )
        advanceUntilIdle()

        val statoIniziale = vm.stato.value
        assertIs<DiarioUiState.Contenuto>(statoIniziale)
        assertEquals(1, statoIniziale.righe.size)
        assertEquals("k1", statoIniziale.righe.first().compito.chiave)
        assertEquals(SyncBannerCategoria.Nessuno, vm.bannerCategoria.value)

        // Simula fallimento rete
        syncManager.esitoDaRestituire = EsitoSincronizzazione.Fallito(DidupError.ReteAssente("Nessuna connessione"))
        vm.sincronizzaOra()
        advanceUntilIdle()

        // Banner diventa Offline
        assertEquals(SyncBannerCategoria.Offline, vm.bannerCategoria.value)

        // I compiti locali rimangono preservati intatti nel DiarioUiState.Contenuto
        val statoDopoErrore = vm.stato.value
        assertIs<DiarioUiState.Contenuto>(statoDopoErrore)
        assertEquals(1, statoDopoErrore.righe.size)
        assertEquals("k1", statoDopoErrore.righe.first().compito.chiave)
    }

    @Test
    fun testSessioneScadutaSyncFailureProducesSessioneScadutaBannerAndPreservesCache() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeDiarioRepository()
        val syncManager = FakeSyncManager()
        val dataTest = LocalDate(2026, 10, 31)

        val compito = CompitoDiario(
            chiave = "k2",
            dataConsegna = "2026-10-31",
            dataAssegnazione = "2026-10-25",
            materia = "Storia",
            testo = "Capitolo 5",
            pkMateria = "STO_1",
            docente = "Prof. Bianchi"
        )
        repository.compitiMap["2026-10-31"] = listOf(compito)
        repository.metaFlow.value = SyncMeta(
            ultimoTentativo = 1000L,
            ultimoSuccesso = 1000L,
            ultimoErrore = null,
            versioneClientArgo = "2.1.0"
        )

        val vm = DiarioViewModel(
            repository = repository,
            syncManager = syncManager,
            giornoIniziale = dataTest,
            dispatcher = dispatcher,
            clock = { 2000L }
        )
        advanceUntilIdle()

        syncManager.esitoDaRestituire = EsitoSincronizzazione.Fallito(DidupError.SessioneScaduta)
        vm.sincronizzaOra()
        advanceUntilIdle()

        assertEquals(SyncBannerCategoria.SessioneScaduta, vm.bannerCategoria.value)
        val stato = vm.stato.value
        assertIs<DiarioUiState.Contenuto>(stato)
        assertEquals(1, stato.righe.size)
    }

    @Test
    fun testVersioneObsoletaSyncFailureProducesVersioneObsoletaBanner() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeDiarioRepository()
        val syncManager = FakeSyncManager()
        val dataTest = LocalDate(2026, 10, 31)

        val vm = DiarioViewModel(
            repository = repository,
            syncManager = syncManager,
            giornoIniziale = dataTest,
            dispatcher = dispatcher,
            clock = { 2000L }
        )
        advanceUntilIdle()

        syncManager.esitoDaRestituire = EsitoSincronizzazione.Fallito(DidupError.VersioneObsoleta("2.0.0"))
        vm.sincronizzaOra()
        advanceUntilIdle()

        assertEquals(SyncBannerCategoria.VersioneObsoleta, vm.bannerCategoria.value)
    }

    @Test
    fun testErroreGenericoSyncFailureProducesErroreGenericoBanner() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeDiarioRepository()
        val syncManager = FakeSyncManager()
        val dataTest = LocalDate(2026, 10, 31)

        val vm = DiarioViewModel(
            repository = repository,
            syncManager = syncManager,
            giornoIniziale = dataTest,
            dispatcher = dispatcher,
            clock = { 2000L }
        )
        advanceUntilIdle()

        syncManager.esitoDaRestituire = EsitoSincronizzazione.Fallito(DidupError.Altro(500))
        vm.sincronizzaOra()
        advanceUntilIdle()

        val cat = vm.bannerCategoria.value
        assertIs<SyncBannerCategoria.ErroreGenerico>(cat)
        assertTrue(cat.messaggio.contains("500"))
    }
}
