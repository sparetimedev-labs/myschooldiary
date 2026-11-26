package it.sparetimedevlabs.myschooldiary.di

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondOk
import it.sparetimedevlabs.myschooldiary.data.DiarioDatabase
import it.sparetimedevlabs.myschooldiary.data.KeyValueStorage
import it.sparetimedevlabs.myschooldiary.data.PlatformFileGateway
import it.sparetimedevlabs.myschooldiary.data.RoomDiarioRepository
import it.sparetimedevlabs.myschooldiary.data.diario.AlertDao
import it.sparetimedevlabs.myschooldiary.data.diario.CompitoDao
import it.sparetimedevlabs.myschooldiary.data.diario.OrarioDao
import it.sparetimedevlabs.myschooldiary.data.diario.ProfiloMateriaDao
import it.sparetimedevlabs.myschooldiary.data.diario.RigaAlert
import it.sparetimedevlabs.myschooldiary.data.diario.RigaCompito
import it.sparetimedevlabs.myschooldiary.data.diario.RigaOrario
import it.sparetimedevlabs.myschooldiary.data.diario.RigaProfiloMateria
import it.sparetimedevlabs.myschooldiary.data.diario.RigaStatoFatto
import it.sparetimedevlabs.myschooldiary.data.diario.StatoFattoDao
import it.sparetimedevlabs.myschooldiary.data.diario.SyncMeta
import it.sparetimedevlabs.myschooldiary.data.diario.SyncMetaDao
import it.sparetimedevlabs.myschooldiary.didup.ArgoConfig
import it.sparetimedevlabs.myschooldiary.didup.CredenzialiArgo
import it.sparetimedevlabs.myschooldiary.didup.SessioneToken
import it.sparetimedevlabs.myschooldiary.security.AuthOutcome
import it.sparetimedevlabs.myschooldiary.security.QuickUnlockEnrollment
import it.sparetimedevlabs.myschooldiary.security.SecretStore
import it.sparetimedevlabs.myschooldiary.security.SessionAccount
import it.sparetimedevlabs.myschooldiary.security.SessionStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class AppContainerTest {

    private class FakeKeyValueStorage : KeyValueStorage {
        val map = mutableMapOf<String, Any?>()
        override fun getString(key: String, defaultValue: String?): String? = map[key] as? String ?: defaultValue
        override fun putString(key: String, value: String?) { if (value != null) map[key] = value else map.remove(key) }
        override fun getBoolean(key: String, defaultValue: Boolean): Boolean = map[key] as? Boolean ?: defaultValue
        override fun putBoolean(key: String, value: Boolean) { map[key] = value }
        override fun getInt(key: String, defaultValue: Int): Int = map[key] as? Int ?: defaultValue
        override fun putInt(key: String, value: Int) { map[key] = value }
        override fun getLong(key: String, defaultValue: Long): Long = map[key] as? Long ?: defaultValue
        override fun putLong(key: String, value: Long) { map[key] = value }
        override fun remove(key: String) { map.remove(key) }
        override fun clear() { map.clear() }
    }

    private class FakeSessionStore : SessionStore {
        var sessione: SessioneToken? = null
        var account: SessionAccount? = null
        var enrollment: QuickUnlockEnrollment = QuickUnlockEnrollment(false)

        override fun salvaSessione(sessione: SessioneToken) { this.sessione = sessione }
        override fun leggiSessione(): SessioneToken? = sessione
        override fun cancellaSessione() { sessione = null }

        override fun salvaAccount(codiceScuola: String, username: String) { account = SessionAccount(codiceScuola, username) }
        override fun leggiAccount(): SessionAccount? = account
        override fun cancellaAccount() { account = null }

        override fun salvaQuickUnlock(enrolledQuickUnlock: Boolean, enrolledMode: String?, enrolledDomainState: String?) {
            enrollment = QuickUnlockEnrollment(enrolledQuickUnlock, enrolledMode, enrolledDomainState)
        }
        override fun leggiQuickUnlock(): QuickUnlockEnrollment = enrollment
        override fun cancella() {
            sessione = null
            account = null
            enrollment = QuickUnlockEnrollment(false)
        }
    }

    private class FakeSecretStore : SecretStore {
        override fun haCredenziali(): Boolean = false
        override fun leggiProfiloSalvataggio(): Pair<String, String>? = null
        override suspend fun salva(credenziali: CredenzialiArgo): AuthOutcome<Unit> = AuthOutcome.Success(Unit)
        override suspend fun leggi(): AuthOutcome<CredenzialiArgo> = AuthOutcome.NotAvailable
        override fun cancella() {}
    }

    private class FakeFileGateway : PlatformFileGateway {
        override suspend fun esportaBackup(json: String, nomeFilePredefinito: String): Boolean = true
        override suspend fun importaBackup(): String? = null
        override suspend fun condividiOrario(orario: List<RigaOrario>, nomeFile: String): Boolean = true
        override suspend fun leggiTestoDaUri(uriString: String): String? = null
    }

    @Test
    fun testAppContainerCreationWithPlatformDependencies() {
        val mockEngine = MockEngine { respondOk() }
        val httpClient = HttpClient(mockEngine)
        val dependencies = DefaultPlatformDependencies(
            database = createFakeDiarioDatabase(),
            storage = FakeKeyValueStorage(),
            sessionStore = FakeSessionStore(),
            secretStore = FakeSecretStore(),
            fileGateway = FakeFileGateway(),
            httpClient = httpClient
        )

        val container = AppContainer(dependencies)

        assertNotNull(container.database)
        assertNotNull(container.repository)
        assertTrue(container.repository is RoomDiarioRepository)
        assertNotNull(container.keyValueStorage)
        assertEquals(container.keyValueStorage, container.storage)
        assertNotNull(container.sessionStore)
        assertNotNull(container.secretStore)
        assertNotNull(container.httpClient)
        assertNotNull(container.scambioToken)
        assertNotNull(container.didupClient)
        assertNotNull(container.syncManager)
        assertNotNull(container.fileGateway)
        assertNotNull(container.incomingOrarioFlow)
        assertEquals(ArgoConfig.DEFAULT, container.argoConfig)

        // Verifica che le factory dei ViewModel producano istanze non nulle
        assertNotNull(container.createLoginViewModel())
        assertNotNull(container.createDiarioViewModel())
        assertNotNull(container.createSettimanaViewModel())
        assertNotNull(container.createCalendarioViewModel())
        assertNotNull(container.createZainoViewModel())
        assertNotNull(container.createOrarioViewModel())
        assertNotNull(container.createAlertViewModel())
        assertNotNull(container.createMaterieViewModel())
        assertNotNull(container.createTemiViewModel())
        assertNotNull(container.createImpostazioniViewModel())
    }

    @Test
    fun testImpostazioniViewModelWiresFileGatewayAndPayloadGrezzoStore() = kotlinx.coroutines.test.runTest {
        var exportedJson: String? = null
        var exportedFileName: String? = null
        val fakeGateway = object : PlatformFileGateway {
            override suspend fun esportaBackup(json: String, nomeFilePredefinito: String): Boolean {
                exportedJson = json
                exportedFileName = nomeFilePredefinito
                return true
            }
            override suspend fun importaBackup(): String? = """{"version":2,"exportedAt":"2026-10-31T10:00:00Z","statoFatto":[],"profiloMateria":[],"orario":[]}"""
            override suspend fun condividiOrario(orario: List<RigaOrario>, nomeFile: String): Boolean = true
            override suspend fun leggiTestoDaUri(uriString: String): String? = null
        }
        val payloadStore = it.sparetimedevlabs.myschooldiary.didup.PayloadGrezzoStore(debug = true)
        payloadStore.salva("""{"raw":"test"}""")

        val dependencies = DefaultPlatformDependencies(
            database = createFakeDiarioDatabase(),
            storage = FakeKeyValueStorage(),
            sessionStore = FakeSessionStore(),
            secretStore = FakeSecretStore(),
            fileGateway = fakeGateway,
            httpClient = HttpClient(MockEngine { respondOk() }),
            payloadGrezzoStore = payloadStore,
            isDebug = true
        )

        val container = AppContainer(dependencies)
        val impostazioniVm = container.createImpostazioniViewModel()

        assertTrue(impostazioniVm.isDebug, "isDebug deve essere propagato a ImpostazioniViewModel")
        assertEquals("""{"raw":"test"}""", impostazioniVm.leggiPayloadGrezzo())

        val exportOk = impostazioniVm.esportaConGateway()
        assertTrue(exportOk, "esportaConGateway deve delegare al fileGateway del container")
        assertNotNull(exportedJson)

        val importResult = impostazioniVm.importaConGateway()
        assertNotNull(importResult, "importaConGateway deve delegare al fileGateway del container")

        val rawOk = impostazioniVm.salvaPayloadGrezzoConGateway()
        assertTrue(rawOk, "salvaPayloadGrezzoConGateway deve esportare il payload grezzo tramite fileGateway")
        assertEquals("argo_payload_grezzo.json", exportedFileName)
        assertEquals("""{"raw":"test"}""", exportedJson)
    }

    @Test
    fun testIncomingOrarioEmittedBeforeOrarioViewModelCreationTriggersRichiestaConferma() = kotlinx.coroutines.test.runTest {
        val dependencies = DefaultPlatformDependencies(
            database = createFakeDiarioDatabase(),
            storage = FakeKeyValueStorage(),
            sessionStore = FakeSessionStore(),
            secretStore = FakeSecretStore(),
            fileGateway = FakeFileGateway(),
            httpClient = HttpClient(MockEngine { respondOk() })
        )
        val container = AppContainer(dependencies)
        val json = """{"versione": 1, "orario": [{"giorno": 1, "slot": 8, "materia": "ANTOLOGIA "}]}"""

        // Simula MainActivity.onCreate: gestisciIntentOrario emette il JSON prima che AppRoot componga e crei OrarioViewModel
        container.incomingOrarioFlow.emit(json)

        val dispatcher = kotlinx.coroutines.test.StandardTestDispatcher(testScheduler)
        val orarioVm = it.sparetimedevlabs.myschooldiary.ui.orario.OrarioViewModel(
            repository = container.repository,
            fileGateway = container.fileGateway,
            incomingOrarioFlow = container.incomingOrarioFlow,
            dispatcher = dispatcher
        )
        testScheduler.advanceUntilIdle()

        val stato = orarioVm.statoImportazione.value
        assertTrue(
            stato is it.sparetimedevlabs.myschooldiary.ui.orario.StatoImportazioneOrario.RichiestaConferma,
            "L'emissione su incomingOrarioFlow prima della creazione di OrarioViewModel (cold start da 'Apri con...') deve attivare RichiestaConferma, ma era: $stato"
        )
    }
}
