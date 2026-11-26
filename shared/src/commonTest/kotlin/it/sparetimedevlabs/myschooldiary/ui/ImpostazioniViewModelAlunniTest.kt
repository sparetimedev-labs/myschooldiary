package it.sparetimedevlabs.myschooldiary.ui

import it.sparetimedevlabs.myschooldiary.data.ConfigRemotaRepository
import it.sparetimedevlabs.myschooldiary.data.DiarioRepository
import it.sparetimedevlabs.myschooldiary.data.EsitoApplicazione
import it.sparetimedevlabs.myschooldiary.data.EsportaImporta
import it.sparetimedevlabs.myschooldiary.data.FixtureJsonLegacy
import it.sparetimedevlabs.myschooldiary.data.GestoreAlunni
import it.sparetimedevlabs.myschooldiary.data.InMemoryKeyValueStorage
import it.sparetimedevlabs.myschooldiary.data.Sincronizzatore
import it.sparetimedevlabs.myschooldiary.data.EsitoSincronizzazione
import it.sparetimedevlabs.myschooldiary.data.diario.RigaCompito
import it.sparetimedevlabs.myschooldiary.data.diario.RigaOrario
import it.sparetimedevlabs.myschooldiary.data.diario.RigaStatoFatto
import it.sparetimedevlabs.myschooldiary.data.diario.SyncMeta
import it.sparetimedevlabs.myschooldiary.didup.CredenzialiArgo
import it.sparetimedevlabs.myschooldiary.didup.DidupError
import it.sparetimedevlabs.myschooldiary.didup.ProfiloAlunno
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
import it.sparetimedevlabs.myschooldiary.ui.impostazioni.ImpostazioniViewModel
import it.sparetimedevlabs.myschooldiary.ui.impostazioni.ResultatoImport
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class ImpostazioniViewModelAlunniTest {

    private class RecordingRepository : DiarioRepository {
        var scritture = 0
        var stati = emptyList<RigaStatoFatto>()
        var compitiCustom = emptyList<RigaCompito>()
        override fun compitiPerData(data: String): Flow<List<CompitoDiario>> = flowOf(emptyList())
        override fun compitiIntervallo(da: String, a: String): Flow<List<CompitoDiario>> = flowOf(emptyList())
        override fun statiFatto(chiavi: Set<String>): Flow<Map<String, Boolean>> = flowOf(emptyMap())
        override fun profiliMateria(): Flow<List<ProfiloMateria>> = flowOf(emptyList())
        override fun alertAttivi(): Flow<List<Alert>> = flowOf(emptyList())
        override fun alertRisolti(): Flow<List<Alert>> = flowOf(emptyList())
        override fun meta(): Flow<SyncMeta?> = flowOf(null)
        override fun orarioSettimana(): Flow<List<RigaOrario>> = flowOf(emptyList())
        override suspend fun applicaSnapshot(snap: SnapshotSincronizzazione) = EsitoApplicazione.Applicato
        override suspend fun segnaFatto(chiave: String, fatto: Boolean) { scritture++ }
        override suspend fun segnaAlertLetto(chiave: String) { scritture++ }
        override suspend fun salvaProfilo(profilo: ProfiloMateria) { scritture++ }
        override suspend fun aggiornaMeta(meta: SyncMeta) { scritture++ }
        override suspend fun salvaAlerts(alerts: List<Alert>) { scritture++ }
        override suspend fun tuttiStatiFatto(): List<RigaStatoFatto> = emptyList()
        override suspend fun salvaStatiFatto(stati: List<RigaStatoFatto>) { scritture++; this.stati = stati }
        override suspend fun salvaMateriaOrario(riga: RigaOrario) { scritture++ }
        override suspend fun tuttiCompitiCustom(): List<RigaCompito> = compitiCustom
        override suspend fun salvaCompitiCustom(compiti: List<RigaCompito>) { scritture++; this.compitiCustom = compiti }
    }

    private class NoopSecretStore : SecretStore {
        override fun haCredenziali() = false
        override fun leggiProfiloSalvataggio(): Pair<String, String>? = null
        override suspend fun salva(credenziali: CredenzialiArgo): AuthOutcome<Unit> = AuthOutcome.Success(Unit)
        override suspend fun leggi(): AuthOutcome<CredenzialiArgo> = AuthOutcome.NotAvailable
        override fun cancella() {}
    }

    private class NoopSessionStore : SessionStore {
        override fun salvaSessione(sessione: SessioneToken) {}
        override fun leggiSessione(): SessioneToken? = null
        override fun cancellaSessione() {}
        override fun salvaAccount(codiceScuola: String, username: String) {}
        override fun leggiAccount(): SessionAccount? = null
        override fun cancellaAccount() {}
        override fun salvaQuickUnlock(enrolledQuickUnlock: Boolean, enrolledMode: String?, enrolledDomainState: String?) {}
        override fun leggiQuickUnlock() = QuickUnlockEnrollment(false)
        override fun cancella() {}
    }

    private class ContaSync : Sincronizzatore {
        var chiamate = 0
        override suspend fun sincronizza(): EsitoSincronizzazione {
            chiamate++
            return EsitoSincronizzazione.Fallito(DidupError.SessioneScaduta)
        }
    }

    private val a = ProfiloAlunno("SC_1", "ANNA ROSSI", codMin = "SC")
    private val b = ProfiloAlunno("SC_2", "MARCO ROSSI", codMin = "SC")

    private fun TestScope.vm(
        repo: RecordingRepository,
        gestore: GestoreAlunni,
        sync: Sincronizzatore? = null,
    ): ImpostazioniViewModel {
        val d = StandardTestDispatcher(testScheduler)
        return ImpostazioniViewModel(
            repository = repo,
            secretStore = NoopSecretStore(),
            sessionStore = NoopSessionStore(),
            configRemota = ConfigRemotaRepository(InMemoryKeyValueStorage(), d),
            syncManager = sync,
            dispatcher = d,
            alunni = gestore,
        )
    }

    private fun gestoreAttivo(id: String?): GestoreAlunni =
        GestoreAlunni(InMemoryKeyValueStorage()).also {
            it.aggiornaDisponibili(listOf(a, b))
            if (id != null) it.seleziona(id)
        }

    @Test
    fun importBackupLegacyV2_attribuitoAlAlunnoAttivo() = runTest {
        val repo = RecordingRepository()
        val vm = vm(repo, gestoreAttivo("SC_1"))
        advanceUntilIdle()
        val esito = vm.importa(FixtureJsonLegacy.BACKUP_V2)
        assertTrue(esito is ResultatoImport.Ok)
        assertEquals(1, repo.stati.size)
    }

    @Test
    fun importBackupV3AlunnoDiverso_bloccatoSenzaScritture() = runTest {
        val repo = RecordingRepository()
        val gestore = gestoreAttivo("SC_1")
        val vm = vm(repo, gestore)
        advanceUntilIdle()
        val json = EsportaImporta.esporta(emptyList(), emptyList(), emptyList(), "t", "SC_2", "MARCO ROSSI")
        val esito = vm.importa(json)
        assertTrue(esito is ResultatoImport.Rifiutato)
        assertTrue(esito.motivi.single().contains("MARCO ROSSI"))
        assertEquals(0, repo.scritture)
    }

    @Test
    fun importSenzaAlunnoAttivo_rifiutato() = runTest {
        val repo = RecordingRepository()
        val vm = vm(repo, gestoreAttivo(null))
        advanceUntilIdle()
        assertTrue(vm.importa(FixtureJsonLegacy.BACKUP_V2) is ResultatoImport.Rifiutato)
        assertEquals(0, repo.scritture)
    }

    @Test
    fun cambiaAlunno_aggiornaAttivoESincronizza() = runTest {
        val sync = ContaSync()
        val gestore = gestoreAttivo("SC_1")
        val vm = vm(RecordingRepository(), gestore, sync)
        advanceUntilIdle()
        vm.cambiaAlunno("SC_2")
        advanceUntilIdle()
        assertEquals("SC_2", gestore.alunnoAttivoId.value)
        assertEquals(1, sync.chiamate)
    }

    @Test
    fun logout_dimenticaAlunnoAttivoEdElenco() = runTest {
        val gestore = gestoreAttivo("SC_1")
        val vm = vm(RecordingRepository(), gestore)
        advanceUntilIdle()
        vm.logout()
        advanceUntilIdle()
        assertEquals("", gestore.alunnoAttivoId.value)
        assertTrue(gestore.alunniDisponibili.value.isEmpty())
    }

    @Test
    fun gestoreAlunni_persisteSenzaTokenERiletturaAlRiavvio() {
        val storage = InMemoryKeyValueStorage()
        val g1 = GestoreAlunni(storage)
        g1.aggiornaDisponibili(listOf(a.copy(token = "segreto", opzioni = mapOf("k" to "v"))))
        g1.seleziona("SC_1")
        val g2 = GestoreAlunni(storage)
        assertEquals("SC_1", g2.alunnoAttivoId.value)
        assertEquals("", g2.alunniDisponibili.value.single().token)
        assertTrue(g2.alunniDisponibili.value.single().opzioni.isEmpty())
    }

    @Test
    fun exportImportRoundTrip_includeCompitiCustomEConteggioOk() = runTest {
        val customLocale = RigaCompito(
            chiave = "custom_local_1",
            dataConsegna = "2026-11-10",
            dataAssegnazione = "2026-11-09",
            pkMateria = "__custom__",
            materia = "COMPITO PERSONALE",
            testo = "Locale",
            docente = "",
            alunnoId = "SC_1",
            custom = true
        )
        val customBackup = RigaCompito(
            chiave = "custom_backup_1",
            dataConsegna = "2026-11-12",
            dataAssegnazione = "2026-11-09",
            pkMateria = "__custom__",
            materia = "COMPITO PERSONALE",
            testo = "Da backup",
            docente = "",
            alunnoId = "SC_1",
            custom = true
        )

        val sourceRepo = RecordingRepository().apply {
            compitiCustom = listOf(customBackup)
        }
        val sourceVm = vm(sourceRepo, gestoreAttivo("SC_1"))
        advanceUntilIdle()
        val json = sourceVm.esporta()

        val targetRepo = RecordingRepository().apply {
            compitiCustom = listOf(customLocale)
        }
        val targetVm = vm(targetRepo, gestoreAttivo("SC_1"))
        advanceUntilIdle()
        val esito = targetVm.importa(json)

        assertEquals(ResultatoImport.Ok(2), esito)
        assertEquals(setOf("custom_local_1", "custom_backup_1"), targetRepo.compitiCustom.map { it.chiave }.toSet())
        assertTrue(targetRepo.compitiCustom.all { it.custom })
    }
}
