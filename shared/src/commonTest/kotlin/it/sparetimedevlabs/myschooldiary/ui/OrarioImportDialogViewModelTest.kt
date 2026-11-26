package it.sparetimedevlabs.myschooldiary.ui

import it.sparetimedevlabs.myschooldiary.data.CondivisioneOrario
import it.sparetimedevlabs.myschooldiary.data.DiarioRepository
import it.sparetimedevlabs.myschooldiary.data.EsitoApplicazione
import it.sparetimedevlabs.myschooldiary.data.PlatformFileGateway
import it.sparetimedevlabs.myschooldiary.data.diario.RigaOrario
import it.sparetimedevlabs.myschooldiary.data.diario.RigaStatoFatto
import it.sparetimedevlabs.myschooldiary.data.diario.SyncMeta
import it.sparetimedevlabs.myschooldiary.model.Alert
import it.sparetimedevlabs.myschooldiary.model.CompitoDiario
import it.sparetimedevlabs.myschooldiary.model.ProfiloMateria
import it.sparetimedevlabs.myschooldiary.model.SnapshotSincronizzazione
import it.sparetimedevlabs.myschooldiary.ui.orario.StatoImportazioneOrario
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class OrarioImportDialogViewModelTest {

    private class FakeDiarioRepository : DiarioRepository {
        val orarioFlow = MutableStateFlow<List<RigaOrario>>(emptyList())
        val profiliFlow = MutableStateFlow<List<ProfiloMateria>>(emptyList())
        val righeSalvate = mutableListOf<RigaOrario>()
        val righeEliminate = mutableListOf<Pair<Int, Int>>()
        var righeSovrascritte: List<RigaOrario>? = null

        override fun compitiPerData(data: String): Flow<List<CompitoDiario>> = flowOf(emptyList())
        override fun compitiIntervallo(da: String, a: String): Flow<List<CompitoDiario>> = flowOf(emptyList())
        override fun statiFatto(chiavi: Set<String>): Flow<Map<String, Boolean>> = flowOf(emptyMap())
        override fun profiliMateria(): Flow<List<ProfiloMateria>> = profiliFlow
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

        override suspend fun salvaMateriaOrario(riga: RigaOrario) {
            righeSalvate.add(riga)
        }

        override suspend fun eliminaMateriaOrario(giorno: Int, slot: Int) {
            righeEliminate.add(giorno to slot)
        }

        override suspend fun sovrascriviOrario(righe: List<RigaOrario>) {
            righeSovrascritte = righe
            orarioFlow.value = righe
        }
    }

    private class FakePlatformFileGateway : PlatformFileGateway {
        var condiviso: List<RigaOrario>? = null
        var nomeCondiviso: String? = null

        override suspend fun esportaBackup(json: String, nomeFilePredefinito: String): Boolean = true
        override suspend fun importaBackup(): String? = null
        override suspend fun condividiOrario(orario: List<RigaOrario>, nomeFile: String): Boolean {
            condiviso = orario
            nomeCondiviso = nomeFile
            return true
        }
        override suspend fun leggiTestoDaUri(uriString: String): String? = null
    }

    @Test
    fun testIncomingOrarioFlowTriggersRichiestaConferma() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeDiarioRepository()
        val incomingFlow = MutableSharedFlow<String>(extraBufferCapacity = 1)

        val viewModel = OrarioViewModel(
            repository = repository,
            dataIniziale = LocalDate(2026, 10, 30),
            incomingOrarioFlow = incomingFlow,
            dispatcher = dispatcher
        )
        testScheduler.runCurrent()

        val righeDaInviare = listOf(
            RigaOrario(giorno = 1, slot = 1, materia = "Matematica"),
            RigaOrario(giorno = 1, slot = 2, materia = "Fisica")
        )
        val jsonPayload = CondivisioneOrario.serializza(righeDaInviare)

        incomingFlow.emit(jsonPayload)
        testScheduler.runCurrent()

        val stato = viewModel.statoImportazione.value
        assertIs<StatoImportazioneOrario.RichiestaConferma>(stato)
        assertEquals(jsonPayload, stato.contenutoJson)
    }

    @Test
    fun testConfermaImportazioneWithValidJsonUpdatesRepositoryAndTransitionsToSuccesso() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeDiarioRepository()

        val viewModel = OrarioViewModel(
            repository = repository,
            dataIniziale = LocalDate(2026, 10, 30),
            dispatcher = dispatcher
        )

        val righe = listOf(
            RigaOrario(giorno = 2, slot = 1, materia = "Storia"),
            RigaOrario(giorno = 2, slot = 2, materia = "Filosofia")
        )
        val jsonPayload = CondivisioneOrario.serializza(righe)

        viewModel.preparaImportazioneDaJson(jsonPayload)
        advanceUntilIdle()

        assertIs<StatoImportazioneOrario.RichiestaConferma>(viewModel.statoImportazione.value)

        viewModel.confermaImportazione()
        advanceUntilIdle()

        assertIs<StatoImportazioneOrario.Successo>(viewModel.statoImportazione.value)
        assertEquals(righe, repository.righeSovrascritte)
        assertEquals(righe, repository.orarioFlow.value)
    }

    @Test
    fun testConfermaImportazioneWithInvalidJsonDoesNotTouchRepositoryAndTransitionsToErrore() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeDiarioRepository()

        val viewModel = OrarioViewModel(
            repository = repository,
            dataIniziale = LocalDate(2026, 10, 30),
            dispatcher = dispatcher
        )

        // Invalid JSON: malformed and missing version
        val invalidJson = "{ corrupt_json: 123 }"

        viewModel.preparaImportazioneDaJson(invalidJson)
        advanceUntilIdle()

        assertIs<StatoImportazioneOrario.RichiestaConferma>(viewModel.statoImportazione.value)

        viewModel.confermaImportazione()
        advanceUntilIdle()

        val stato = viewModel.statoImportazione.value
        assertIs<StatoImportazioneOrario.Errore>(stato)
        assertTrue(stato.messaggio.contains("non valido", ignoreCase = true))
        assertEquals(null, repository.righeSovrascritte)
    }

    @Test
    fun testConfermaImportazioneWithUnsupportedVersionRejects() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeDiarioRepository()

        val viewModel = OrarioViewModel(
            repository = repository,
            dataIniziale = LocalDate(2026, 10, 30),
            dispatcher = dispatcher
        )

        val unsupportedVersionJson = """{"versione": 99, "orario": []}"""

        viewModel.preparaImportazioneDaJson(unsupportedVersionJson)
        advanceUntilIdle()

        viewModel.confermaImportazione()
        advanceUntilIdle()

        val stato = viewModel.statoImportazione.value
        assertIs<StatoImportazioneOrario.Errore>(stato)
        assertTrue(stato.messaggio.contains("non supportata", ignoreCase = true))
        assertEquals(null, repository.righeSovrascritte)
    }

    @Test
    fun testAnnullaImportazioneReturnsToInattivoWithNoWrites() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeDiarioRepository()

        val viewModel = OrarioViewModel(
            repository = repository,
            dataIniziale = LocalDate(2026, 10, 30),
            dispatcher = dispatcher
        )

        val json = CondivisioneOrario.serializza(listOf(RigaOrario(giorno = 1, slot = 1, materia = "Inglese")))
        viewModel.preparaImportazioneDaJson(json)
        advanceUntilIdle()

        assertIs<StatoImportazioneOrario.RichiestaConferma>(viewModel.statoImportazione.value)

        viewModel.annullaImportazione()
        advanceUntilIdle()

        assertEquals(StatoImportazioneOrario.Inattivo, viewModel.statoImportazione.value)
        assertEquals(null, repository.righeSovrascritte)
    }

    @Test
    fun testSegnalaErroreLetturaAndChiudiNotifica() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeDiarioRepository()

        val viewModel = OrarioViewModel(
            repository = repository,
            dataIniziale = LocalDate(2026, 10, 30),
            dispatcher = dispatcher
        )

        viewModel.segnalaErroreLettura("File illeggibile o corrotto")
        advanceUntilIdle()

        val err = viewModel.statoImportazione.value
        assertIs<StatoImportazioneOrario.Errore>(err)
        assertEquals("File illeggibile o corrotto", err.messaggio)

        viewModel.chiudiNotificaImportazione()
        assertEquals(StatoImportazioneOrario.Inattivo, viewModel.statoImportazione.value)
    }

    @Test
    fun testSalvaMateriaNelloSlotAndElimina() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeDiarioRepository()

        val viewModel = OrarioViewModel(
            repository = repository,
            dataIniziale = LocalDate(2026, 10, 30),
            dispatcher = dispatcher
        )

        viewModel.salvaMateriaNelloSlot(giorno = 3, slot = 2, materia = "Chimica")
        advanceUntilIdle()

        assertEquals(1, repository.righeSalvate.size)
        assertEquals(RigaOrario(giorno = 3, slot = 2, materia = "Chimica"), repository.righeSalvate.first())

        // Blank materia triggers deletion
        viewModel.salvaMateriaNelloSlot(giorno = 3, slot = 2, materia = "   ")
        advanceUntilIdle()

        assertEquals(listOf(3 to 2), repository.righeEliminate)
    }

    @Test
    fun testCondividiOrarioInvokesFileGateway() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeDiarioRepository()
        val fileGateway = FakePlatformFileGateway()

        val orario = listOf(
            RigaOrario(giorno = 1, slot = 1, materia = "Italiano"),
            RigaOrario(giorno = 1, slot = 2, materia = "Latino")
        )
        repository.orarioFlow.value = orario

        val viewModel = OrarioViewModel(
            repository = repository,
            fileGateway = fileGateway,
            dataIniziale = LocalDate(2026, 10, 30),
            dispatcher = dispatcher
        )

        viewModel.condividiOrario()
        advanceUntilIdle()

        assertEquals(orario, fileGateway.condiviso)
        assertEquals(PlatformFileGateway.NOME_FILE_ORARIO, fileGateway.nomeCondiviso)
    }

    @Test
    fun testTabAndGiornoNavigation() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeDiarioRepository()

        val viewModel = OrarioViewModel(
            repository = repository,
            dataIniziale = LocalDate(2026, 10, 30), // Venerdì -> giorno = 5
            dispatcher = dispatcher
        )

        assertEquals(5, viewModel.giornoSelezionato.value)
        assertEquals(OrarioTab.GIORNO, viewModel.tabAttiva.value)
        assertEquals(false, viewModel.modificaAttiva.value)

        viewModel.impostaTab(OrarioTab.SETTIMANA)
        assertEquals(OrarioTab.SETTIMANA, viewModel.tabAttiva.value)
        assertEquals(false, viewModel.modificaAttiva.value)

        viewModel.impostaGiorno(3)
        assertEquals(3, viewModel.giornoSelezionato.value)

        // Invalid day (e.g. 0 or 6) is ignored
        viewModel.impostaGiorno(6)
        assertEquals(3, viewModel.giornoSelezionato.value)

        viewModel.toggleModifica()
        assertEquals(true, viewModel.modificaAttiva.value)
    }

    @Test
    fun testImportFlowWithUserMydiaryFile() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeDiarioRepository()
        val incomingFlow = MutableSharedFlow<String>(extraBufferCapacity = 1)

        val viewModel = OrarioViewModel(
            repository = repository,
            incomingOrarioFlow = incomingFlow,
            dispatcher = dispatcher
        )
        testScheduler.runCurrent()

        val json = """
        {
            "versione": 1,
            "orario": [
                { "giorno": 1, "slot": 8, "materia": "ANTOLOGIA " },
                { "giorno": 1, "slot": 9, "materia": "ANTOLOGIA " },
                { "giorno": 1, "slot": 10, "materia": "MUSICA" },
                { "giorno": 1, "slot": 11, "materia": "STORIA" },
                { "giorno": 1, "slot": 12, "materia": "ARTE (teoria)" },
                { "giorno": 1, "slot": 13, "materia": "EDUCAZIONE FISICA " },
                { "giorno": 2, "slot": 8, "materia": "INGLESE" },
                { "giorno": 2, "slot": 9, "materia": "GEOMETRIA " },
                { "giorno": 2, "slot": 10, "materia": "SCIENZE" },
                { "giorno": 2, "slot": 11, "materia": "GRAMMATICA " },
                { "giorno": 2, "slot": 12, "materia": "SPAGNOLO " },
                { "giorno": 2, "slot": 13, "materia": "GEOGRAFIA" },
                { "giorno": 3, "slot": 8, "materia": "MATEMATICA" },
                { "giorno": 3, "slot": 9, "materia": "MATEMATICA" },
                { "giorno": 3, "slot": 10, "materia": "STORIA" },
                { "giorno": 3, "slot": 11, "materia": "ARTE (carpetta)" },
                { "giorno": 3, "slot": 12, "materia": "MITO E EPICA" },
                { "giorno": 3, "slot": 13, "materia": "EDUCAZIONE FISICA " },
                { "giorno": 4, "slot": 8, "materia": "TECNOLOGIA (teoria)" },
                { "giorno": 4, "slot": 9, "materia": "RELIGIONE" },
                { "giorno": 4, "slot": 10, "materia": "GRAMMATICA " },
                { "giorno": 4, "slot": 11, "materia": "MUSICA" },
                { "giorno": 4, "slot": 12, "materia": "GEOMETRIA " },
                { "giorno": 4, "slot": 13, "materia": "SCIENZE" },
                { "giorno": 5, "slot": 8, "materia": "GEOGRAFIA" },
                { "giorno": 5, "slot": 9, "materia": "SPAGNOLO " },
                { "giorno": 5, "slot": 10, "materia": "INGLESE" },
                { "giorno": 5, "slot": 11, "materia": "INGLESE" },
                { "giorno": 5, "slot": 12, "materia": "TECNOLOGIA (pratica)" },
                { "giorno": 5, "slot": 13, "materia": "CIVICA" }
            ]
        }
        """.trimIndent()

        incomingFlow.emit(json)
        testScheduler.runCurrent()

        val statoRichiesta = viewModel.statoImportazione.value
        assertIs<StatoImportazioneOrario.RichiestaConferma>(statoRichiesta)
        assertEquals(json, statoRichiesta.contenutoJson)

        viewModel.confermaImportazione()
        testScheduler.runCurrent()

        assertIs<StatoImportazioneOrario.Successo>(viewModel.statoImportazione.value)
        val righeSalvate = repository.righeSovrascritte
        assertTrue(righeSalvate != null)
        assertEquals(30, righeSalvate.size)
        assertEquals("ANTOLOGIA", righeSalvate[0].materia)
        assertEquals("CIVICA", righeSalvate[29].materia)
    }

    @Test
    fun testProfiliMateriaDeduplicaPerNomeNormalizzato() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeDiarioRepository()
        repository.profiliFlow.value = listOf(
            ProfiloMateria(pkMateria = "pk1", materia = "STORIA", icona = null, colore = 0xFF111111.toInt()),
            ProfiloMateria(pkMateria = "pk2", materia = "Storia ", icona = "storia", colore = 0xFF222222.toInt()),
            ProfiloMateria(pkMateria = "pk3", materia = "Arte", icona = "arte", colore = 0xFF333333.toInt())
        )

        val viewModel = OrarioViewModel(
            repository = repository,
            dataIniziale = LocalDate(2026, 10, 30),
            dispatcher = dispatcher
        )
        advanceUntilIdle()

        assertEquals(2, viewModel.profiliMateria.value.size)
        assertEquals(listOf("Arte", "Storia"), viewModel.profiliMateria.value.map { it.materia })
        assertEquals("pk2", viewModel.profiliMateria.value[1].pkMateria)
    }
}
