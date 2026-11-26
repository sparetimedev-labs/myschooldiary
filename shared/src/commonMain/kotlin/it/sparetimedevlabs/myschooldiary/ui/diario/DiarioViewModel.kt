package it.sparetimedevlabs.myschooldiary.ui.diario

import it.sparetimedevlabs.myschooldiary.data.DiarioRepository
import it.sparetimedevlabs.myschooldiary.data.EsitoSincronizzazione
import it.sparetimedevlabs.myschooldiary.data.Sincronizzatore
import it.sparetimedevlabs.myschooldiary.data.diario.SyncMeta
import it.sparetimedevlabs.myschooldiary.didup.DidupError
import it.sparetimedevlabs.myschooldiary.model.CompitoDiario
import it.sparetimedevlabs.myschooldiary.model.IndiceProfiliMateria
import it.sparetimedevlabs.myschooldiary.model.ProfiloMateria
import it.sparetimedevlabs.myschooldiary.model.domaniScolastico
import it.sparetimedevlabs.myschooldiary.model.giornoScolasticoPrecedente
import it.sparetimedevlabs.myschooldiary.model.giornoScolasticoSuccessivo
import it.sparetimedevlabs.myschooldiary.ui.ViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate

sealed interface DiarioUiState {
    data object MaiSincronizzato : DiarioUiState
    data object InCorso : DiarioUiState
    data object Vuoto : DiarioUiState
    data class Contenuto(val giorno: LocalDate, val righe: List<RigaCompitoUi>) : DiarioUiState
}

data class RigaCompitoUi(
    val compito: CompitoDiario,
    val fatto: Boolean,
    val profilo: ProfiloMateria? = null
)

sealed interface SyncBannerCategoria {
    data object Nessuno : SyncBannerCategoria
    data object Offline : SyncBannerCategoria
    data object SessioneScaduta : SyncBannerCategoria
    data object VersioneObsoleta : SyncBannerCategoria
    data class ErroreGenerico(val messaggio: String) : SyncBannerCategoria
}

internal fun deveSincronizzare(
    meta: SyncMeta?,
    adesso: Long,
    intervalloMs: Long = DiarioViewModel.INTERVALLO_AUTO_SYNC_MS
): Boolean {
    val ultimoSuccesso = meta?.ultimoSuccesso ?: return true
    return adesso < ultimoSuccesso || (adesso - ultimoSuccesso) >= intervalloMs
}

@OptIn(ExperimentalCoroutinesApi::class)
class DiarioViewModel(
    private val repository: DiarioRepository,
    private val syncManager: Sincronizzatore,
    giornoIniziale: LocalDate = domaniScolastico(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val clock: () -> Long = { Clock.System.now().toEpochMilliseconds() }
) : ViewModel(dispatcher) {

    companion object {
        const val INTERVALLO_AUTO_SYNC_MS: Long = 60 * 60 * 1000L
        const val CHIAVE_INSERISCI_COMPITO: String = "__inserisci_compito__"
    }

    private var syncJob: Job? = null

    private val _giorno = MutableStateFlow(giornoIniziale)
    val giorno: StateFlow<LocalDate> = _giorno.asStateFlow()

    private val _chiaveEspansa = MutableStateFlow<String?>(null)
    val chiaveEspansa: StateFlow<String?> = _chiaveEspansa.asStateFlow()

    private val _chiavePinnata = MutableStateFlow<String?>(null)
    val chiavePinnata: StateFlow<String?> = _chiavePinnata.asStateFlow()

    private val _inCorso = MutableStateFlow(false)
    val inCorso: StateFlow<Boolean> = _inCorso.asStateFlow()

    private val _ultimoEsitoSync = MutableStateFlow<EsitoSincronizzazione?>(null)
    val ultimoEsitoSync: StateFlow<EsitoSincronizzazione?> = _ultimoEsitoSync.asStateFlow()

    val bannerCategoria: StateFlow<SyncBannerCategoria> = combine(
        repository.meta(),
        _ultimoEsitoSync
    ) { meta, esito ->
        when (val err = (esito as? EsitoSincronizzazione.Fallito)?.errore) {
            is DidupError.SessioneScaduta -> SyncBannerCategoria.SessioneScaduta
            is DidupError.ReteAssente -> SyncBannerCategoria.Offline
            is DidupError.VersioneObsoleta -> SyncBannerCategoria.VersioneObsoleta
            is DidupError -> SyncBannerCategoria.ErroreGenerico(err.message ?: "Errore di sincronizzazione")
            null -> {
                val errStr = meta?.ultimoErrore
                when {
                    errStr == null -> SyncBannerCategoria.Nessuno
                    errStr.contains("Sessione", ignoreCase = true) -> SyncBannerCategoria.SessioneScaduta
                    errStr.contains("Rete", ignoreCase = true) || errStr.contains("connessione", ignoreCase = true) -> SyncBannerCategoria.Offline
                    errStr.contains("Versione", ignoreCase = true) || errStr.contains("obsoleta", ignoreCase = true) -> SyncBannerCategoria.VersioneObsoleta
                    else -> SyncBannerCategoria.ErroreGenerico(errStr)
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, SyncBannerCategoria.Nessuno)

    val stato: StateFlow<DiarioUiState> = combine(_giorno, _chiavePinnata) { dataSelezionata, pinnedChiave ->
        dataSelezionata to pinnedChiave
    }.flatMapLatest { (dataSelezionata, pinnedChiave) ->
        val dataStr = dataSelezionata.toString()
        repository.compitiPerData(dataStr).flatMapLatest { compiti ->
            val compitiOrdinati = compiti.sortedWith(
                compareByDescending<CompitoDiario> { it.chiave == pinnedChiave }
                    .thenBy { it.custom }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.materia }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.testo }
            )
            val chiavi = compitiOrdinati.map { it.chiave }.toSet()
            val statiFlow = if (chiavi.isEmpty()) flowOf(emptyMap()) else repository.statiFatto(chiavi)

            combine(
                statiFlow,
                repository.profiliMateria(),
                repository.meta(),
                _inCorso
            ) { stati, profili, meta, inCorso ->
                val indiceProfili = IndiceProfiliMateria(profili)
                val righe = compitiOrdinati.map { compito ->
                    RigaCompitoUi(
                        compito = compito,
                        fatto = stati[compito.chiave] == true,
                        profilo = indiceProfili.trova(compito.pkMateria, compito.materia)
                    )
                }

                when {
                    righe.isNotEmpty() -> DiarioUiState.Contenuto(dataSelezionata, righe)
                    meta == null || meta.ultimoSuccesso == null -> {
                        if (inCorso) DiarioUiState.InCorso else DiarioUiState.MaiSincronizzato
                    }
                    else -> DiarioUiState.Vuoto
                }
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = DiarioUiState.MaiSincronizzato
    )

    fun selezionaGiorno(giorno: LocalDate) {
        _chiavePinnata.value = null
        _chiaveEspansa.value = null
        _giorno.value = giorno
    }

    fun toggleEspansione(chiave: String) {
        _chiaveEspansa.value = if (_chiaveEspansa.value == chiave) null else chiave
    }

    fun spostaCompitoGiornoPrecedente(chiave: String) {
        val nuovaData = giornoScolasticoPrecedente(_giorno.value)
        _chiavePinnata.value = chiave
        _chiaveEspansa.value = chiave
        _giorno.value = nuovaData
        viewModelScope.launch(dispatcher) {
            repository.spostaCompito(chiave, nuovaData.toString())
        }
    }

    fun spostaCompitoGiornoSuccessivo(chiave: String) {
        val nuovaData = giornoScolasticoSuccessivo(_giorno.value)
        _chiavePinnata.value = chiave
        _chiaveEspansa.value = chiave
        _giorno.value = nuovaData
        viewModelScope.launch(dispatcher) {
            repository.spostaCompito(chiave, nuovaData.toString())
        }
    }

    fun ripristinaCompito(chiave: String) {
        if (_chiavePinnata.value == chiave) {
            _chiavePinnata.value = null
        }
        viewModelScope.launch(dispatcher) {
            repository.ripristinaCompito(chiave)
        }
    }

    fun aggiungiCompitoCustom(testo: String) {
        val testoPulito = testo.trim()
        if (testoPulito.isEmpty()) return
        val data = _giorno.value.toString()
        if (_chiaveEspansa.value == CHIAVE_INSERISCI_COMPITO) {
            _chiaveEspansa.value = null
        }
        viewModelScope.launch(dispatcher) {
            repository.inserisciCompitoCustom(data, testoPulito)
        }
    }

    fun eliminaCompitoCustom(chiave: String) {
        if (_chiaveEspansa.value == chiave) {
            _chiaveEspansa.value = null
        }
        if (_chiavePinnata.value == chiave) {
            _chiavePinnata.value = null
        }
        viewModelScope.launch(dispatcher) {
            repository.eliminaCompitoCustom(chiave)
        }
    }

    fun alternaFatto(chiave: String) {
        val currentState = stato.value
        val fattoAttuale = if (currentState is DiarioUiState.Contenuto) {
            currentState.righe.firstOrNull { it.compito.chiave == chiave }?.fatto ?: false
        } else {
            false
        }
        val nuovoFatto = !fattoAttuale
        if (nuovoFatto && _chiaveEspansa.value == chiave) {
            _chiaveEspansa.value = null
        }
        viewModelScope.launch(dispatcher) {
            repository.segnaFatto(chiave, nuovoFatto)
        }
    }

    fun sincronizzaOra() {
        if (syncJob?.isActive == true) return
        syncJob = viewModelScope.launch(dispatcher) {
            _inCorso.value = true
            try {
                val esito = syncManager.sincronizza()
                _ultimoEsitoSync.value = esito
            } finally {
                _inCorso.value = false
            }
        }
    }

    fun sincronizzaSeNecessario(intervalloMs: Long = INTERVALLO_AUTO_SYNC_MS) {
        if (syncJob?.isActive == true) return
        syncJob = viewModelScope.launch(dispatcher) {
            val meta = repository.meta().first()
            if (!deveSincronizzare(meta, clock(), intervalloMs)) return@launch
            _inCorso.value = true
            try {
                val esito = syncManager.sincronizza()
                _ultimoEsitoSync.value = esito
            } finally {
                _inCorso.value = false
            }
        }
    }
}
