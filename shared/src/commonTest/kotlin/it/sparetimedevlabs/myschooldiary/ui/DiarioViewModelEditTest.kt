package it.sparetimedevlabs.myschooldiary.ui

import it.sparetimedevlabs.myschooldiary.data.DiarioRepository
import it.sparetimedevlabs.myschooldiary.data.EsitoApplicazione
import it.sparetimedevlabs.myschooldiary.data.EsitoSincronizzazione
import it.sparetimedevlabs.myschooldiary.data.Sincronizzatore
import it.sparetimedevlabs.myschooldiary.data.diario.RigaStatoFatto
import it.sparetimedevlabs.myschooldiary.data.diario.SyncMeta
import it.sparetimedevlabs.myschooldiary.model.Alert
import it.sparetimedevlabs.myschooldiary.model.CompitoDiario
import it.sparetimedevlabs.myschooldiary.model.ProfiloMateria
import it.sparetimedevlabs.myschooldiary.model.SnapshotSincronizzazione
import it.sparetimedevlabs.myschooldiary.ui.diario.DiarioUiState
import it.sparetimedevlabs.myschooldiary.ui.diario.DiarioViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class DiarioViewModelEditTest {

    private class FakeDiarioRepository : DiarioRepository {
        val compitiFlow = MutableStateFlow<Map<String, List<CompitoDiario>>>(emptyMap())
        val statiFattoFlow = MutableStateFlow<Map<String, Boolean>>(emptyMap())
        val profiliList = mutableListOf<ProfiloMateria>()
        val metaFlow = MutableStateFlow<SyncMeta?>(
            SyncMeta(
                alunnoId = "test",
                ultimoTentativo = 1000L,
                ultimoSuccesso = 1000L,
                ultimoErrore = null,
                versioneClientArgo = "2.1.0"
            )
        )

        val spostamenti = mutableListOf<Pair<String, String>>()
        val ripristini = mutableListOf<String>()
        val eliminazioniCustom = mutableListOf<String>()
        private var customCounter = 0

        override fun compitiPerData(data: String): Flow<List<CompitoDiario>> =
            compitiFlow.map { it[data].orEmpty() }

        override fun compitiIntervallo(da: String, a: String): Flow<List<CompitoDiario>> =
            compitiFlow.map { map ->
                map.values.flatten().filter { it.dataConsegna in da..a }
            }

        override fun statiFatto(chiavi: Set<String>): Flow<Map<String, Boolean>> =
            statiFattoFlow.map { map -> map.filterKeys { it in chiavi } }

        override fun profiliMateria(): Flow<List<ProfiloMateria>> =
            flowOf(profiliList)

        override fun alertAttivi(): Flow<List<Alert>> = flowOf(emptyList())
        override fun alertRisolti(): Flow<List<Alert>> = flowOf(emptyList())
        override fun meta(): Flow<SyncMeta?> = metaFlow

        override suspend fun applicaSnapshot(snap: SnapshotSincronizzazione): EsitoApplicazione =
            EsitoApplicazione.Applicato

        override suspend fun segnaFatto(chiave: String, fatto: Boolean) {
            val current = statiFattoFlow.value.toMutableMap()
            current[chiave] = fatto
            statiFattoFlow.value = current
        }

        override suspend fun spostaCompito(chiave: String, nuovaData: String) {
            spostamenti.add(chiave to nuovaData)
            val map = compitiFlow.value.toMutableMap()
            var movedTask: CompitoDiario? = null
            for ((d, list) in map) {
                val found = list.find { it.chiave == chiave }
                if (found != null) {
                    movedTask = if (found.custom) {
                        found.copy(
                            dataConsegna = nuovaData,
                            modificato = false,
                            dataConsegnaOriginale = null
                        )
                    } else {
                        val dataOrig = found.dataConsegnaOriginale ?: found.dataConsegna
                        val modificato = nuovaData != dataOrig
                        found.copy(
                            dataConsegna = nuovaData,
                            modificato = modificato,
                            dataConsegnaOriginale = if (modificato) dataOrig else null
                        )
                    }
                    map[d] = list.filter { it.chiave != chiave }
                    break
                }
            }
            if (movedTask != null) {
                map[nuovaData] = (map[nuovaData] ?: emptyList()) + movedTask
            }
            compitiFlow.value = map
        }

        override suspend fun inserisciCompitoCustom(dataConsegna: String, testo: String): String {
            val pulito = testo.trim()
            if (pulito.isEmpty()) return ""
            val chiave = "custom_${++customCounter}"
            val compito = CompitoDiario(
                chiave = chiave,
                dataConsegna = dataConsegna,
                dataAssegnazione = dataConsegna,
                pkMateria = "__custom__",
                materia = "COMPITO PERSONALE",
                testo = pulito,
                docente = "",
                custom = true
            )
            val map = compitiFlow.value.toMutableMap()
            map[dataConsegna] = (map[dataConsegna] ?: emptyList()) + compito
            compitiFlow.value = map
            return chiave
        }

        override suspend fun eliminaCompitoCustom(chiave: String) {
            eliminazioniCustom.add(chiave)
            val map = compitiFlow.value.mapValues { (_, list) ->
                list.filter { !(it.chiave == chiave && it.custom) }
            }
            compitiFlow.value = map
        }

        override suspend fun ripristinaCompito(chiave: String) {
            ripristini.add(chiave)
            val map = compitiFlow.value.toMutableMap()
            var origTask: CompitoDiario? = null
            var destDate: String? = null
            for ((d, list) in map) {
                val found = list.find { it.chiave == chiave }
                if (found != null) {
                    val dataOrig = found.dataConsegnaOriginale ?: found.dataConsegna
                    origTask = found.copy(
                        dataConsegna = dataOrig,
                        modificato = false,
                        dataConsegnaOriginale = null
                    )
                    destDate = dataOrig
                    map[d] = list.filter { it.chiave != chiave }
                    break
                }
            }
            if (origTask != null && destDate != null) {
                map[destDate] = (map[destDate] ?: emptyList()) + origTask
            }
            compitiFlow.value = map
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
        override suspend fun sincronizza(): EsitoSincronizzazione =
            EsitoSincronizzazione.Ok(SnapshotSincronizzazione(emptyList(), emptyList(), emptySet()), "2.1.0")
    }

    @Test
    fun testSpostaCompitoGiornoSuccessivoDaVenerdiALunediEPin() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeDiarioRepository()
        val syncManager = FakeSyncManager()

        // 2026-10-09 è venerdì, il giorno scolastico successivo è 2026-10-12 (lunedì)
        val venerdi = LocalDate(2026, 10, 9)
        val lunedi = LocalDate(2026, 10, 12)

        val c1 = CompitoDiario(
            chiave = "k_storia",
            dataConsegna = "2026-10-09",
            dataAssegnazione = "2026-10-05",
            pkMateria = "sto",
            materia = "Storia",
            testo = "Capitolo 4",
            docente = "Prof Verdi"
        )
        val c2 = CompitoDiario(
            chiave = "k_mate",
            dataConsegna = "2026-10-12",
            dataAssegnazione = "2026-10-05",
            pkMateria = "mat",
            materia = "Matematica",
            testo = "Esercizi pag 100",
            docente = "Prof Rossi"
        )

        repository.compitiFlow.value = mapOf(
            "2026-10-09" to listOf(c1),
            "2026-10-12" to listOf(c2)
        )

        val vm = DiarioViewModel(repository, syncManager, venerdi, dispatcher)
        advanceUntilIdle()

        // Sposta k_storia a lunedì
        vm.spostaCompitoGiornoSuccessivo("k_storia")
        advanceUntilIdle()

        // Verifica aggiornamento data e stati
        assertEquals(lunedi, vm.giorno.value)
        assertEquals("k_storia", vm.chiavePinnata.value)
        assertEquals("k_storia", vm.chiaveEspansa.value)

        assertEquals(listOf("k_storia" to "2026-10-12"), repository.spostamenti)

        // Verifica ordinamento: k_storia (Storia) deve essere pinnato in cima (index 0) anche se
        // alfabeticamente "Matematica" viene prima di "Storia"!
        val stato = vm.stato.value
        assertIs<DiarioUiState.Contenuto>(stato)
        assertEquals(2, stato.righe.size)
        assertEquals("k_storia", stato.righe[0].compito.chiave)
        assertEquals("Storia", stato.righe[0].compito.materia)
        assertTrue(stato.righe[0].compito.modificato)
        assertEquals("k_mate", stato.righe[1].compito.chiave)
        assertEquals("Matematica", stato.righe[1].compito.materia)
    }

    @Test
    fun testSpostaCompitoGiornoPrecedenteDaLunediAVenerdi() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeDiarioRepository()
        val syncManager = FakeSyncManager()

        // 2026-10-12 è lunedì, giorno precedente è 2026-10-09 (venerdì)
        val lunedi = LocalDate(2026, 10, 12)
        val venerdi = LocalDate(2026, 10, 9)

        val c = CompitoDiario(
            chiave = "k1",
            dataConsegna = "2026-10-12",
            dataAssegnazione = "2026-10-05",
            pkMateria = "ita",
            materia = "Italiano",
            testo = "Antologia",
            docente = "Prof Bianchi"
        )
        repository.compitiFlow.value = mapOf("2026-10-12" to listOf(c))

        val vm = DiarioViewModel(repository, syncManager, lunedi, dispatcher)
        advanceUntilIdle()

        vm.spostaCompitoGiornoPrecedente("k1")
        advanceUntilIdle()

        assertEquals(venerdi, vm.giorno.value)
        assertEquals("k1", vm.chiavePinnata.value)
        assertEquals("k1", vm.chiaveEspansa.value)
        assertEquals(listOf("k1" to "2026-10-09"), repository.spostamenti)
    }

    @Test
    fun testSpostaGiorniFerialiConsecutiviEPinTemporaneo() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeDiarioRepository()
        val syncManager = FakeSyncManager()

        val lunedi = LocalDate(2026, 10, 5)
        val martedi = LocalDate(2026, 10, 6)

        val cStoria = CompitoDiario(
            chiave = "k_sto",
            dataConsegna = "2026-10-05",
            dataAssegnazione = "2026-10-01",
            pkMateria = "sto",
            materia = "Storia",
            testo = "Capitolo 1",
            docente = "Prof Rossi"
        )
        val cArte = CompitoDiario(
            chiave = "k_art",
            dataConsegna = "2026-10-06",
            dataAssegnazione = "2026-10-01",
            pkMateria = "art",
            materia = "Arte",
            testo = "Disegno",
            docente = "Prof Blu"
        )
        repository.compitiFlow.value = mapOf(
            "2026-10-05" to listOf(cStoria),
            "2026-10-06" to listOf(cArte)
        )

        val vm = DiarioViewModel(repository, syncManager, lunedi, dispatcher)
        advanceUntilIdle()

        // Sposta Storia a martedì: Storia è pinnato sopra Arte nonostante ordine alfabetico
        vm.spostaCompitoGiornoSuccessivo("k_sto")
        advanceUntilIdle()

        assertEquals(martedi, vm.giorno.value)
        assertEquals("k_sto", vm.chiavePinnata.value)
        val statoPinnato = vm.stato.value
        assertIs<DiarioUiState.Contenuto>(statoPinnato)
        assertEquals(listOf("k_sto", "k_art"), statoPinnato.righe.map { it.compito.chiave })

        // Cambiando giorno e tornando indietro, il pin temporaneo sparisce e torna ordine alfabetico
        vm.selezionaGiorno(lunedi)
        advanceUntilIdle()
        assertNull(vm.chiavePinnata.value)

        vm.selezionaGiorno(martedi)
        advanceUntilIdle()
        val statoRiordinato = vm.stato.value
        assertIs<DiarioUiState.Contenuto>(statoRiordinato)
        assertEquals(listOf("k_art", "k_sto"), statoRiordinato.righe.map { it.compito.chiave })
    }

    @Test
    fun testSelezionaGiornoRipuliscePinEEspansione() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeDiarioRepository()
        val syncManager = FakeSyncManager()

        val giorno1 = LocalDate(2026, 10, 5)
        val giorno2 = LocalDate(2026, 10, 6)

        val c = CompitoDiario(
            chiave = "k_test",
            dataConsegna = "2026-10-05",
            dataAssegnazione = "2026-10-01",
            pkMateria = "mat",
            materia = "Matematica",
            testo = "Esercizi",
            docente = "Prof Rossi"
        )
        repository.compitiFlow.value = mapOf("2026-10-05" to listOf(c))

        val vm = DiarioViewModel(repository, syncManager, giorno1, dispatcher)
        advanceUntilIdle()

        vm.spostaCompitoGiornoSuccessivo("k_test")
        advanceUntilIdle()
        assertEquals("k_test", vm.chiavePinnata.value)
        assertEquals("k_test", vm.chiaveEspansa.value)

        // Cambio data manuale
        vm.selezionaGiorno(giorno1)
        assertEquals(giorno1, vm.giorno.value)
        assertNull(vm.chiavePinnata.value)
        assertNull(vm.chiaveEspansa.value)
    }

    @Test
    fun testRipristinaCompitoUndo() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeDiarioRepository()
        val syncManager = FakeSyncManager()

        val giornoOrig = LocalDate(2026, 10, 5)
        val giornoDest = LocalDate(2026, 10, 6)
        val c = CompitoDiario(
            chiave = "k_mod",
            dataConsegna = "2026-10-05",
            dataAssegnazione = "2026-10-01",
            pkMateria = "mat",
            materia = "Matematica",
            testo = "Esercizi",
            docente = "Docente"
        )
        repository.compitiFlow.value = mapOf("2026-10-05" to listOf(c))

        val vm = DiarioViewModel(repository, syncManager, giornoOrig, dispatcher)
        advanceUntilIdle()

        vm.spostaCompitoGiornoSuccessivo("k_mod")
        advanceUntilIdle()
        assertEquals(giornoDest, vm.giorno.value)
        assertEquals("k_mod", vm.chiavePinnata.value)

        vm.ripristinaCompito("k_mod")
        advanceUntilIdle()

        assertNull(vm.chiavePinnata.value)
        assertEquals(listOf("k_mod"), repository.ripristini)
        val statoDest = vm.stato.value
        assertIs<DiarioUiState.Vuoto>(statoDest)

        vm.selezionaGiorno(giornoOrig)
        advanceUntilIdle()
        val statoOrig = vm.stato.value
        assertIs<DiarioUiState.Contenuto>(statoOrig)
        assertEquals(1, statoOrig.righe.size)
        assertFalse(statoOrig.righe[0].compito.modificato)
    }

    @Test
    fun testAlternaFattoChiudeEspansione() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeDiarioRepository()
        val syncManager = FakeSyncManager()

        val giorno = LocalDate(2026, 10, 5)
        val c = CompitoDiario(
            chiave = "k_done",
            dataConsegna = "2026-10-05",
            dataAssegnazione = "2026-10-01",
            pkMateria = "mat",
            materia = "Matematica",
            testo = "Esercizi",
            docente = "Docente"
        )
        repository.compitiFlow.value = mapOf("2026-10-05" to listOf(c))

        val vm = DiarioViewModel(repository, syncManager, giorno, dispatcher)
        advanceUntilIdle()

        vm.toggleEspansione("k_done")
        assertEquals("k_done", vm.chiaveEspansa.value)

        // Segna come fatto: l'espansione viene chiusa
        vm.alternaFatto("k_done")
        advanceUntilIdle()

        assertNull(vm.chiaveEspansa.value)
        assertEquals(true, repository.statiFattoFlow.value["k_done"])

        // Rimuovere il fatto non riapre automaticamente l'espansione
        vm.alternaFatto("k_done")
        advanceUntilIdle()
        assertNull(vm.chiaveEspansa.value)
        assertEquals(false, repository.statiFattoFlow.value["k_done"])
    }

    @Test
    fun testToggleEspansione() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeDiarioRepository()
        val syncManager = FakeSyncManager()

        val vm = DiarioViewModel(repository, syncManager, LocalDate(2026, 10, 5), dispatcher)
        advanceUntilIdle()

        // Apri card A
        vm.toggleEspansione("card_a")
        assertEquals("card_a", vm.chiaveEspansa.value)

        // Chiudi card A
        vm.toggleEspansione("card_a")
        assertNull(vm.chiaveEspansa.value)

        // Apri card A, poi apri card B: solo card B resta espansa
        vm.toggleEspansione("card_a")
        vm.toggleEspansione("card_b")
        assertEquals("card_b", vm.chiaveEspansa.value)
    }

    @Test
    fun testAggiungiCompitoCustomDaVuotoEDaMaiSincronizzatoEOrdine() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeDiarioRepository()
        val syncManager = FakeSyncManager()
        val giorno = LocalDate(2026, 10, 5)

        val vm = DiarioViewModel(repository, syncManager, giorno, dispatcher)
        advanceUntilIdle()
        assertIs<DiarioUiState.Vuoto>(vm.stato.value)

        // Espande la card speciale e poi salva un compito custom -> collassa la card speciale
        vm.toggleEspansione(DiarioViewModel.CHIAVE_INSERISCI_COMPITO)
        assertEquals(DiarioViewModel.CHIAVE_INSERISCI_COMPITO, vm.chiaveEspansa.value)

        vm.aggiungiCompitoCustom("  Portare il righello  ")
        advanceUntilIdle()

        assertNull(vm.chiaveEspansa.value)
        val statoDopoInsert = vm.stato.value
        assertIs<DiarioUiState.Contenuto>(statoDopoInsert)
        assertEquals(1, statoDopoInsert.righe.size)
        val customRow = statoDopoInsert.righe[0].compito
        assertTrue(customRow.custom)
        assertEquals("COMPITO PERSONALE", customRow.materia)
        assertEquals("Portare il righello", customRow.testo)

        // Anche senza meta sync (ultimoSuccesso == null), i compiti custom restano visibili come Contenuto
        repository.metaFlow.value = null
        advanceUntilIdle()
        assertIs<DiarioUiState.Contenuto>(vm.stato.value)

        // I compiti normali (anche con materia alfabeticamente successiva come "Storia") precedono i custom
        val storia = CompitoDiario(
            chiave = "k_storia",
            dataConsegna = "2026-10-05",
            dataAssegnazione = "2026-10-01",
            pkMateria = "sto",
            materia = "Storia",
            testo = "Ripasso",
            docente = "Prof Verdi"
        )
        repository.compitiFlow.value = repository.compitiFlow.value.toMutableMap().apply {
            put("2026-10-05", (get("2026-10-05") ?: emptyList()) + storia)
        }
        advanceUntilIdle()
        val statoOrdinato = vm.stato.value
        assertIs<DiarioUiState.Contenuto>(statoOrdinato)
        assertEquals(listOf("k_storia", customRow.chiave), statoOrdinato.righe.map { it.compito.chiave })
    }

    @Test
    fun testSpostaEdEliminaCompitoCustom() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeDiarioRepository()
        val syncManager = FakeSyncManager()
        val lunedi = LocalDate(2026, 10, 5)
        val martedi = LocalDate(2026, 10, 6)

        val vm = DiarioViewModel(repository, syncManager, lunedi, dispatcher)
        advanceUntilIdle()

        vm.aggiungiCompitoCustom("Portare fogli protocollo")
        advanceUntilIdle()

        val statoLun = vm.stato.value
        assertIs<DiarioUiState.Contenuto>(statoLun)
        val chiaveCustom = statoLun.righe.single().compito.chiave

        // Sposta al giorno successivo -> giorno aggiornato, pin/espansione impostati, nessun modificato=true
        vm.spostaCompitoGiornoSuccessivo(chiaveCustom)
        advanceUntilIdle()

        assertEquals(martedi, vm.giorno.value)
        assertEquals(chiaveCustom, vm.chiavePinnata.value)
        assertEquals(chiaveCustom, vm.chiaveEspansa.value)
        val statoMar = vm.stato.value
        assertIs<DiarioUiState.Contenuto>(statoMar)
        assertEquals(1, statoMar.righe.size)
        assertFalse(statoMar.righe[0].compito.modificato)
        assertNull(statoMar.righe[0].compito.dataConsegnaOriginale)

        // Sposta indietro al giorno precedente
        vm.spostaCompitoGiornoPrecedente(chiaveCustom)
        advanceUntilIdle()
        assertEquals(lunedi, vm.giorno.value)

        // Elimina compito custom -> pulisce espansione e pin e torna a Vuoto
        vm.eliminaCompitoCustom(chiaveCustom)
        advanceUntilIdle()

        assertNull(vm.chiaveEspansa.value)
        assertNull(vm.chiavePinnata.value)
        assertEquals(listOf(chiaveCustom), repository.eliminazioniCustom)
        assertIs<DiarioUiState.Vuoto>(vm.stato.value)
    }

    @Test
    fun testLookupProfiloMateriaFallbackPerNomeNormalizzato() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeDiarioRepository()
        val syncManager = FakeSyncManager()
        val giorno = LocalDate(2026, 10, 5)

        repository.profiliList.add(
            ProfiloMateria(pkMateria = "M1", materia = "Matematica", icona = "matematica", colore = 0xFF123456.toInt())
        )
        repository.compitiFlow.value = mapOf(
            "2026-10-05" to listOf(
                CompitoDiario(
                    chiave = "k_dup",
                    dataConsegna = "2026-10-05",
                    dataAssegnazione = "2026-10-01",
                    pkMateria = "M2",
                    materia = "MATEMATICA ",
                    testo = "Esercizi",
                    docente = "Prof"
                )
            )
        )

        val vm = DiarioViewModel(repository, syncManager, giorno, dispatcher)
        advanceUntilIdle()

        val stato = vm.stato.value
        assertIs<DiarioUiState.Contenuto>(stato)
        val profilo = stato.righe.single().profilo
        assertEquals("M1", profilo?.pkMateria)
        assertEquals("matematica", profilo?.icona)
        assertEquals(0xFF123456.toInt(), profilo?.colore)
    }
}
