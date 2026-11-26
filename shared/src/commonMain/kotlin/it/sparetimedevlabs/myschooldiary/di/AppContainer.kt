package it.sparetimedevlabs.myschooldiary.di

import io.ktor.client.HttpClient
import it.sparetimedevlabs.myschooldiary.data.ConfigRemotaRepository
import it.sparetimedevlabs.myschooldiary.data.DiarioDatabase
import it.sparetimedevlabs.myschooldiary.data.DiarioRepository
import it.sparetimedevlabs.myschooldiary.data.GestoreAlunni
import it.sparetimedevlabs.myschooldiary.data.KeyValueStorage
import it.sparetimedevlabs.myschooldiary.data.PlatformFileGateway
import it.sparetimedevlabs.myschooldiary.data.RoomDiarioRepository
import it.sparetimedevlabs.myschooldiary.data.SyncManager
import it.sparetimedevlabs.myschooldiary.data.TemaRepository
import it.sparetimedevlabs.myschooldiary.didup.ArgoConfig
import it.sparetimedevlabs.myschooldiary.didup.CatenaSso
import it.sparetimedevlabs.myschooldiary.didup.DashboardParser
import it.sparetimedevlabs.myschooldiary.didup.DiDUPClient
import it.sparetimedevlabs.myschooldiary.didup.HttpEngineFactory
import it.sparetimedevlabs.myschooldiary.didup.PayloadGrezzoStore
import it.sparetimedevlabs.myschooldiary.didup.ScambioToken
import it.sparetimedevlabs.myschooldiary.security.SecretStore
import it.sparetimedevlabs.myschooldiary.security.SessionStore
import it.sparetimedevlabs.myschooldiary.ui.AlertViewModel
import it.sparetimedevlabs.myschooldiary.ui.CalendarioViewModel
import it.sparetimedevlabs.myschooldiary.ui.DiarioViewModel
import it.sparetimedevlabs.myschooldiary.ui.ImpostazioniViewModel
import it.sparetimedevlabs.myschooldiary.ui.LoginViewModel
import it.sparetimedevlabs.myschooldiary.ui.MaterieViewModel
import it.sparetimedevlabs.myschooldiary.ui.OrarioViewModel
import it.sparetimedevlabs.myschooldiary.ui.SettimanaViewModel
import it.sparetimedevlabs.myschooldiary.ui.TemiViewModel
import it.sparetimedevlabs.myschooldiary.ui.ZainoViewModel
import kotlinx.coroutines.flow.MutableSharedFlow

open class AppContainer(
    val database: DiarioDatabase,
    val repository: DiarioRepository,
    val keyValueStorage: KeyValueStorage,
    val sessionStore: SessionStore,
    val secretStore: SecretStore,
    val httpClient: HttpClient,
    val scambioToken: ScambioToken,
    val didupClient: DiDUPClient,
    val syncManager: SyncManager,
    val fileGateway: PlatformFileGateway? = null,
    val incomingOrarioFlow: MutableSharedFlow<String> = MutableSharedFlow(replay = 1, extraBufferCapacity = 1),
    val argoConfig: ArgoConfig = ArgoConfig.DEFAULT,
    val payloadGrezzoStore: PayloadGrezzoStore = PayloadGrezzoStore(),
    val isDebug: Boolean = false,
    val gestoreAlunni: GestoreAlunni = GestoreAlunni(keyValueStorage)
) {
    /**
     * Alias per compatibilità con il codice che usa `container.storage`.
     */
    val storage: KeyValueStorage get() = keyValueStorage

    /**
     * Costruttore deterministico a partire dalle sole dipendenze native [PlatformDependencies].
     */
    constructor(
        dependencies: PlatformDependencies,
        argoConfig: ArgoConfig = ArgoConfig.DEFAULT,
        incomingOrarioFlow: MutableSharedFlow<String> = MutableSharedFlow(replay = 1, extraBufferCapacity = 1)
    ) : this(
        dependencies = dependencies,
        argoConfig = argoConfig,
        incomingOrarioFlow = incomingOrarioFlow,
        resolvedClient = dependencies.httpClient ?: dependencies.httpEngine?.let { engine ->
            HttpClient(engine) {
                followRedirects = false
            }
        } ?: HttpEngineFactory.createClient(),
        resolvedGestoreAlunni = GestoreAlunni(dependencies.storage),
        resolvedConfigRemota = ConfigRemotaRepository(dependencies.storage)
    )

    private constructor(
        dependencies: PlatformDependencies,
        argoConfig: ArgoConfig,
        incomingOrarioFlow: MutableSharedFlow<String>,
        resolvedClient: HttpClient,
        resolvedGestoreAlunni: GestoreAlunni,
        resolvedConfigRemota: ConfigRemotaRepository
    ) : this(
        dependencies = dependencies,
        argoConfig = argoConfig,
        incomingOrarioFlow = incomingOrarioFlow,
        resolvedClient = resolvedClient,
        resolvedRepo = RoomDiarioRepository(dependencies.database, resolvedGestoreAlunni.alunnoAttivoId),
        resolvedConfigRemota = resolvedConfigRemota,
        resolvedScambioToken = ScambioToken(resolvedClient, argoConfig),
        resolvedDidupClient = DiDUPClient(resolvedClient, argoConfig, resolvedConfigRemota, dependencies.payloadGrezzoStore),
        resolvedGestoreAlunni = resolvedGestoreAlunni
    )

    private constructor(
        dependencies: PlatformDependencies,
        argoConfig: ArgoConfig,
        incomingOrarioFlow: MutableSharedFlow<String>,
        resolvedClient: HttpClient,
        resolvedRepo: DiarioRepository,
        resolvedConfigRemota: ConfigRemotaRepository,
        resolvedScambioToken: ScambioToken,
        resolvedDidupClient: DiDUPClient,
        resolvedGestoreAlunni: GestoreAlunni
    ) : this(
        database = dependencies.database,
        repository = resolvedRepo,
        keyValueStorage = dependencies.storage,
        sessionStore = dependencies.sessionStore,
        secretStore = dependencies.secretStore,
        httpClient = resolvedClient,
        scambioToken = resolvedScambioToken,
        didupClient = resolvedDidupClient,
        syncManager = SyncManager(
            sessionStore = dependencies.sessionStore,
            client = resolvedDidupClient,
            parser = { DashboardParser.parse(it) },
            repository = resolvedRepo,
            versioni = resolvedConfigRemota,
            scambioToken = resolvedScambioToken,
            alunni = resolvedGestoreAlunni
        ),
        fileGateway = dependencies.fileGateway,
        incomingOrarioFlow = incomingOrarioFlow,
        argoConfig = argoConfig,
        payloadGrezzoStore = dependencies.payloadGrezzoStore,
        isDebug = dependencies.isDebug,
        gestoreAlunni = resolvedGestoreAlunni
    )

    // Factory methods per i ViewModel
    fun createLoginViewModel(catenaSso: CatenaSso = CatenaSso(httpClient, argoConfig)): LoginViewModel =
        LoginViewModel(
            secretStore = secretStore,
            sessionStore = sessionStore,
            syncManager = syncManager,
            catenaSso = catenaSso,
            scambioToken = scambioToken,
            alunni = gestoreAlunni,
            elencoProfili = didupClient::fetchProfiliAlunni
        )

    fun createDiarioViewModel(): DiarioViewModel =
        DiarioViewModel(
            repository = repository,
            syncManager = syncManager
        )

    fun createSettimanaViewModel(): SettimanaViewModel =
        SettimanaViewModel(
            repository = repository
        )

    fun createCalendarioViewModel(): CalendarioViewModel =
        CalendarioViewModel(
            repository = repository
        )

    fun createZainoViewModel(): ZainoViewModel =
        ZainoViewModel(
            repository = repository
        )

    fun createOrarioViewModel(): OrarioViewModel =
        OrarioViewModel(
            repository = repository,
            fileGateway = fileGateway,
            incomingOrarioFlow = incomingOrarioFlow
        )

    fun createAlertViewModel(): AlertViewModel =
        AlertViewModel(
            repository = repository
        )

    fun createMaterieViewModel(): MaterieViewModel =
        MaterieViewModel(
            repository = repository
        )

    fun createTemiViewModel(): TemiViewModel =
        TemiViewModel(
            temaRepository = TemaRepository(keyValueStorage)
        )

    fun createImpostazioniViewModel(): ImpostazioniViewModel =
        ImpostazioniViewModel(
            repository = repository,
            secretStore = secretStore,
            sessionStore = sessionStore,
            configRemota = ConfigRemotaRepository(keyValueStorage),
            syncManager = syncManager,
            payloadGrezzoStore = payloadGrezzoStore,
            isDebug = isDebug,
            fileGateway = fileGateway,
            alunni = gestoreAlunni
        )
}
