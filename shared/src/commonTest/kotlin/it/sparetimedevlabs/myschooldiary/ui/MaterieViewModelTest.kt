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

@OptIn(ExperimentalCoroutinesApi::class)
class MaterieViewModelTest {

    private class FakeDiarioRepository : DiarioRepository {
        val profiliFlow = MutableStateFlow<List<ProfiloMateria>>(emptyList())
        val profiliSalvati = mutableListOf<ProfiloMateria>()

        override fun compitiPerData(data: String): Flow<List<CompitoDiario>> = flowOf(emptyList())
        override fun compitiIntervallo(da: String, a: String): Flow<List<CompitoDiario>> = flowOf(emptyList())
        override fun statiFatto(chiavi: Set<String>): Flow<Map<String, Boolean>> = flowOf(emptyMap())
        override fun profiliMateria(): Flow<List<ProfiloMateria>> = profiliFlow
        override fun alertAttivi(): Flow<List<Alert>> = flowOf(emptyList())
        override fun alertRisolti(): Flow<List<Alert>> = flowOf(emptyList())
        override fun meta(): Flow<SyncMeta?> = flowOf(null)

        override suspend fun applicaSnapshot(snap: SnapshotSincronizzazione): EsitoApplicazione = EsitoApplicazione.Applicato
        override suspend fun segnaFatto(chiave: String, fatto: Boolean) {}
        override suspend fun segnaAlertLetto(chiave: String) {}

        override suspend fun salvaProfilo(profilo: ProfiloMateria) {
            profiliSalvati.add(profilo)
            val current = profiliFlow.value.toMutableList()
            val idx = current.indexOfFirst { it.pkMateria == profilo.pkMateria }
            if (idx >= 0) {
                current[idx] = profilo
            } else {
                current.add(profilo)
            }
            profiliFlow.value = current
        }

        override suspend fun aggiornaMeta(meta: SyncMeta) {}
        override suspend fun salvaAlerts(alerts: List<Alert>) {}
        override suspend fun tuttiStatiFatto(): List<RigaStatoFatto> = emptyList()
        override suspend fun salvaStatiFatto(stati: List<RigaStatoFatto>) {}
    }

    @Test
    fun testMaterieOrdinamentoCaseInsensitive() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeDiarioRepository()

        repository.profiliFlow.value = listOf(
            ProfiloMateria(pkMateria = "1", materia = "storia", colore = 0xFF112233.toInt(), icona = null),
            ProfiloMateria(pkMateria = "2", materia = "Algebra", colore = 0xFF223344.toInt(), icona = null),
            ProfiloMateria(pkMateria = "3", materia = "italiano", colore = 0xFF334455.toInt(), icona = null)
        )

        val vm = MaterieViewModel(repository, dispatcher)
        advanceUntilIdle()

        val materie = vm.stato.value.map { it.materia }
        assertEquals(listOf("Algebra", "italiano", "storia"), materie)
    }

    @Test
    fun testCambiaIcona() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeDiarioRepository()

        val p1 = ProfiloMateria(pkMateria = "p1", materia = "Matematica", colore = 0xFF123456.toInt(), icona = null)
        repository.profiliFlow.value = listOf(p1)

        val vm = MaterieViewModel(repository, dispatcher)
        advanceUntilIdle()

        vm.cambiaIcona("p1", "matematica_sprite")
        advanceUntilIdle()

        assertEquals(1, repository.profiliSalvati.size)
        val salvato = repository.profiliSalvati.first()
        assertEquals("p1", salvato.pkMateria)
        assertEquals("matematica_sprite", salvato.icona)
        assertEquals("matematica_sprite", vm.stato.value.first().icona)
    }

    @Test
    fun testCambiaColore() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeDiarioRepository()

        val p2 = ProfiloMateria(pkMateria = "p2", materia = "Fisica", colore = 0xFF111111.toInt(), icona = "fisica")
        repository.profiliFlow.value = listOf(p2)

        val vm = MaterieViewModel(repository, dispatcher)
        advanceUntilIdle()

        vm.cambiaColore("p2", 0xFF998877.toInt())
        advanceUntilIdle()

        assertEquals(1, repository.profiliSalvati.size)
        val salvato = repository.profiliSalvati.first()
        assertEquals("p2", salvato.pkMateria)
        assertEquals(0xFF998877.toInt(), salvato.colore)
        assertEquals(0xFF998877.toInt(), vm.stato.value.first().colore)
    }

    @Test
    fun testMaterieDeduplicaPerNomeNormalizzato() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeDiarioRepository()

        repository.profiliFlow.value = listOf(
            ProfiloMateria(pkMateria = "pk1", materia = "MATEMATICA", colore = 0xFF111111.toInt(), icona = null),
            ProfiloMateria(pkMateria = "pk2", materia = "Matematica ", colore = 0xFF222222.toInt(), icona = "matematica"),
            ProfiloMateria(pkMateria = "pk3", materia = "Italiano", colore = 0xFF333333.toInt(), icona = null)
        )

        val vm = MaterieViewModel(repository, dispatcher)
        advanceUntilIdle()

        assertEquals(2, vm.stato.value.size)
        assertEquals(listOf("Italiano", "Matematica"), vm.stato.value.map { it.materia })
        assertEquals("pk2", vm.stato.value[1].pkMateria)
        assertEquals("matematica", vm.stato.value[1].icona)
    }
}
