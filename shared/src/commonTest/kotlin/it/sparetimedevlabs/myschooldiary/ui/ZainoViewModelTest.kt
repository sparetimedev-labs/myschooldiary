package it.sparetimedevlabs.myschooldiary.ui

import it.sparetimedevlabs.myschooldiary.data.DiarioRepository
import it.sparetimedevlabs.myschooldiary.data.EsitoApplicazione
import it.sparetimedevlabs.myschooldiary.data.diario.RigaAlert
import it.sparetimedevlabs.myschooldiary.data.diario.RigaCompito
import it.sparetimedevlabs.myschooldiary.data.diario.RigaOrario
import it.sparetimedevlabs.myschooldiary.data.diario.RigaProfiloMateria
import it.sparetimedevlabs.myschooldiary.data.diario.RigaStatoFatto
import it.sparetimedevlabs.myschooldiary.data.diario.SyncMeta
import it.sparetimedevlabs.myschooldiary.model.Alert
import it.sparetimedevlabs.myschooldiary.model.CompitoDiario
import it.sparetimedevlabs.myschooldiary.model.ProfiloMateria
import it.sparetimedevlabs.myschooldiary.model.SnapshotSincronizzazione
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class ZainoViewModelTest {

    private class FakeDiarioRepository : DiarioRepository {
        val orarioFlow = MutableStateFlow<List<RigaOrario>>(emptyList())

        override fun compitiPerData(data: String): Flow<List<CompitoDiario>> = flowOf(emptyList())
        override fun compitiIntervallo(da: String, a: String): Flow<List<CompitoDiario>> = flowOf(emptyList())
        override fun statiFatto(chiavi: Set<String>): Flow<Map<String, Boolean>> = flowOf(emptyMap())
        override fun profiliMateria(): Flow<List<ProfiloMateria>> = flowOf(emptyList())
        override fun alertAttivi(): Flow<List<Alert>> = flowOf(emptyList())
        override fun alertRisolti(): Flow<List<Alert>> = flowOf(emptyList())
        override fun meta(): Flow<SyncMeta?> = flowOf(null)
        override fun orarioSettimana(): Flow<List<RigaOrario>> = orarioFlow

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
    fun testZainoCalcolaDomaniScolasticoDaVenerdiALunedi() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeDiarioRepository()

        // Venerdì 2026-10-30 -> domani scolastico è Lunedì 2026-11-02 (giorno = 1)
        val venerdi = LocalDate(2026, 10, 30)

        repository.orarioFlow.value = listOf(
            RigaOrario(giorno = 1, slot = 8, materia = "Matematica"),
            RigaOrario(giorno = 1, slot = 9, materia = "Fisica"),
            RigaOrario(giorno = 5, slot = 8, materia = "Filosofia")
        )

        val vm = ZainoViewModel(
            repository = repository,
            clock = { venerdi },
            dispatcher = dispatcher
        )
        advanceUntilIdle()

        val stato = vm.stato.value
        assertEquals(LocalDate(2026, 11, 2), stato.dataDomani)
        assertEquals(1, stato.giornoScolastico)
        assertEquals(6, stato.slots.size)
        assertEquals("Matematica", stato.slots[0].materia)
        assertEquals("Fisica", stato.slots[1].materia)
        assertEquals("", stato.slots[2].materia)
    }

    @Test
    fun testZainoCalcolaDomaniDaGiovediAVenerdi() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeDiarioRepository()

        // Giovedì 2026-10-29 -> domani scolastico è Venerdì 2026-10-30 (giorno = 5)
        val giovedi = LocalDate(2026, 10, 29)

        repository.orarioFlow.value = listOf(
            RigaOrario(giorno = 5, slot = 8, materia = "Storia"),
            RigaOrario(giorno = 5, slot = 10, materia = "Inglese")
        )

        val vm = ZainoViewModel(
            repository = repository,
            clock = { giovedi },
            dispatcher = dispatcher
        )
        advanceUntilIdle()

        val stato = vm.stato.value
        assertEquals(LocalDate(2026, 10, 30), stato.dataDomani)
        assertEquals(5, stato.giornoScolastico)
        assertEquals("Storia", stato.slots.find { it.slot == 8 }?.materia)
        assertEquals("", stato.slots.find { it.slot == 9 }?.materia)
        assertEquals("Inglese", stato.slots.find { it.slot == 10 }?.materia)
    }

    @Test
    fun testZainoImpostaDataOggiOverride() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeDiarioRepository()

        val lunedi = LocalDate(2026, 10, 26)
        repository.orarioFlow.value = listOf(
            RigaOrario(giorno = 2, slot = 8, materia = "Scienze") // Martedì slot 8
        )

        val vm = ZainoViewModel(
            repository = repository,
            clock = { lunedi },
            dispatcher = dispatcher
        )
        advanceUntilIdle()

        // Di default lunedì -> domani è martedì (giorno 2)
        assertEquals(2, vm.stato.value.giornoScolastico)
        assertEquals("Scienze", vm.stato.value.slots[0].materia)

        // Se impostiamo dataOggi a Martedì -> domani è mercoledì (giorno 3)
        vm.impostaDataOggi(LocalDate(2026, 10, 27))
        advanceUntilIdle()

        assertEquals(3, vm.stato.value.giornoScolastico)
        assertEquals("", vm.stato.value.slots[0].materia)
    }
}
