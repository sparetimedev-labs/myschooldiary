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
import it.sparetimedevlabs.myschooldiary.ui.settimana.SettimanaUiState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
class SettimanaViewModelTest {

    private class FakeDiarioRepository : DiarioRepository {
        val compitiList = mutableListOf<CompitoDiario>()
        val statiFattoMap = mutableMapOf<String, Boolean>()
        val profiliList = mutableListOf<ProfiloMateria>()
        val metaFlow = MutableStateFlow<SyncMeta?>(
            SyncMeta(
                ultimoTentativo = 1000L,
                ultimoSuccesso = 1000L,
                ultimoErrore = null,
                versioneClientArgo = "2.1.0"
            )
        )

        override fun compitiPerData(data: String): Flow<List<CompitoDiario>> =
            flowOf(compitiList.filter { it.dataConsegna == data })

        override fun compitiIntervallo(da: String, a: String): Flow<List<CompitoDiario>> =
            flowOf(compitiList.filter { it.dataConsegna in da..a })

        override fun statiFatto(chiavi: Set<String>): Flow<Map<String, Boolean>> =
            flowOf(statiFattoMap.filterKeys { it in chiavi })

        override fun profiliMateria(): Flow<List<ProfiloMateria>> = flowOf(profiliList)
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

    @Test
    fun testSettimanaCalcolaLunediVenerdiECorrettaDistribuzione() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeDiarioRepository()

        // 2026-10-28 è Mercoledì
        val mercoledi = LocalDate(2026, 10, 28)

        val compitoLunedi = CompitoDiario(
            chiave = "c_lun",
            dataConsegna = "2026-10-26",
            dataAssegnazione = "2026-10-20",
            materia = "Inglese",
            testo = "Reading page 12",
            pkMateria = "ING_1",
            docente = "Prof. Smith"
        )
        val compitoVen = CompitoDiario(
            chiave = "c_ven",
            dataConsegna = "2026-10-30",
            dataAssegnazione = "2026-10-20",
            materia = "Arte",
            testo = "Disegno libero",
            pkMateria = "ART_1",
            docente = "Prof. Giotto"
        )
        repository.compitiList.addAll(listOf(compitoLunedi, compitoVen))
        repository.statiFattoMap["c_lun"] = true

        val vm = SettimanaViewModel(
            repository = repository,
            settimanaIniziale = mercoledi,
            dispatcher = dispatcher
        )
        advanceUntilIdle()

        val stato = vm.stato.value
        assertIs<SettimanaUiState.Contenuto>(stato)
        assertFalse(stato.vuota)
        assertEquals(5, stato.giorni.size)

        // Lunedì 2026-10-26
        val lunedi = stato.giorni[0]
        assertEquals(LocalDate(2026, 10, 26), lunedi.data)
        assertEquals("LUN", lunedi.etichetta)
        assertEquals(1, lunedi.totale)
        assertEquals(1, lunedi.fatti)
        assertFalse(lunedi.oggi)

        // Mercoledì 2026-10-28 (oggi)
        val merc = stato.giorni[2]
        assertEquals(LocalDate(2026, 10, 28), merc.data)
        assertEquals("MER", merc.etichetta)
        assertEquals(0, merc.totale)
        assertTrue(merc.oggi)

        // Venerdì 2026-10-30
        val venerdi = stato.giorni[4]
        assertEquals(LocalDate(2026, 10, 30), venerdi.data)
        assertEquals("VEN", venerdi.etichetta)
        assertEquals(1, venerdi.totale)
        assertEquals(0, venerdi.fatti)
        assertFalse(venerdi.oggi)
    }

    @Test
    fun testSettimanaAlternaFatto() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeDiarioRepository()
        val dataTest = LocalDate(2026, 10, 26)

        val compito = CompitoDiario(
            chiave = "c_toggle",
            dataConsegna = "2026-10-26",
            dataAssegnazione = "2026-10-20",
            materia = "Geografia",
            testo = "Mappa",
            pkMateria = "GEO_1",
            docente = "Prof. Vespucci"
        )
        repository.compitiList.add(compito)
        repository.statiFattoMap["c_toggle"] = false

        val vm = SettimanaViewModel(
            repository = repository,
            settimanaIniziale = dataTest,
            dispatcher = dispatcher
        )
        advanceUntilIdle()

        vm.alternaFatto("c_toggle")
        advanceUntilIdle()

        assertTrue(repository.statiFattoMap["c_toggle"] == true)
    }

    @Test
    fun testSettimanaVuota() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeDiarioRepository()
        val dataTest = LocalDate(2026, 10, 26)

        val vm = SettimanaViewModel(
            repository = repository,
            settimanaIniziale = dataTest,
            dispatcher = dispatcher
        )
        advanceUntilIdle()

        val stato = vm.stato.value
        assertIs<SettimanaUiState.Contenuto>(stato)
        assertTrue(stato.vuota)
        assertEquals(5, stato.giorni.size)
        assertTrue(stato.giorni.all { it.totale == 0 })
    }

    @Test
    fun testLookupProfiloMateriaFallbackPerNomeNormalizzato() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeDiarioRepository()
        val lunedi = LocalDate(2026, 10, 26)

        repository.profiliList.add(
            ProfiloMateria(pkMateria = "M1", materia = "Matematica", icona = "matematica", colore = 0xFF123456.toInt())
        )
        repository.compitiList.add(
            CompitoDiario(
                chiave = "c_dup",
                dataConsegna = "2026-10-26",
                dataAssegnazione = "2026-10-20",
                pkMateria = "M2",
                materia = "MATEMATICA ",
                testo = "Equazioni",
                docente = "Prof"
            )
        )

        val vm = SettimanaViewModel(
            repository = repository,
            settimanaIniziale = lunedi,
            dispatcher = dispatcher
        )
        advanceUntilIdle()

        val stato = vm.stato.value
        assertIs<SettimanaUiState.Contenuto>(stato)
        val icona = stato.giorni[0].icone.single()
        assertEquals("matematica", icona.icona)
        assertEquals(0xFF123456.toInt(), icona.colore)
    }
}
