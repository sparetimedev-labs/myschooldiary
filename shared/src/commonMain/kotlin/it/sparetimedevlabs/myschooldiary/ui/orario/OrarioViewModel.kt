package it.sparetimedevlabs.myschooldiary.ui.orario

import it.sparetimedevlabs.myschooldiary.data.CondivisioneOrario
import it.sparetimedevlabs.myschooldiary.data.DiarioRepository
import it.sparetimedevlabs.myschooldiary.data.EsitoValidazioneOrario
import it.sparetimedevlabs.myschooldiary.data.PlatformFileGateway
import it.sparetimedevlabs.myschooldiary.data.diario.RigaOrario
import it.sparetimedevlabs.myschooldiary.model.ProfiloMateria
import it.sparetimedevlabs.myschooldiary.model.deduplicaProfiliMateria
import it.sparetimedevlabs.myschooldiary.model.domaniScolastico
import it.sparetimedevlabs.myschooldiary.ui.ViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

enum class OrarioTab {
    GIORNO,
    SETTIMANA,
    @Deprecated("Sostituito dal pulsante MODIFICA")
    EDIT
}

sealed interface StatoImportazioneOrario {
    data object Inattivo : StatoImportazioneOrario
    data class RichiestaConferma(val contenutoJson: String) : StatoImportazioneOrario
    data class Errore(val messaggio: String) : StatoImportazioneOrario
    data class Successo(val messaggio: String = "Orario importato con successo") : StatoImportazioneOrario
}

class OrarioViewModel(
    private val repository: DiarioRepository,
    private val fileGateway: PlatformFileGateway? = null,
    dataIniziale: LocalDate = domaniScolastico(),
    incomingOrarioFlow: SharedFlow<String>? = null,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel(dispatcher) {

    private val _tabAttiva = MutableStateFlow(OrarioTab.GIORNO)
    val tabAttiva: StateFlow<OrarioTab> = _tabAttiva.asStateFlow()

    private val _modificaAttiva = MutableStateFlow(false)
    val modificaAttiva: StateFlow<Boolean> = _modificaAttiva.asStateFlow()

    private val _giornoSelezionato = MutableStateFlow(calcolaGiornoDefault(dataIniziale))
    val giornoSelezionato: StateFlow<Int> = _giornoSelezionato.asStateFlow()

    val orarioSettimana: StateFlow<List<RigaOrario>> = repository.orarioSettimana().stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = emptyList()
    )

    val profiliMateria: StateFlow<List<ProfiloMateria>> = repository.profiliMateria()
        .map { lista ->
            deduplicaProfiliMateria(lista)
                .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.materia })
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    private val _statoImportazione = MutableStateFlow<StatoImportazioneOrario>(StatoImportazioneOrario.Inattivo)
    val statoImportazione: StateFlow<StatoImportazioneOrario> = _statoImportazione.asStateFlow()

    init {
        incomingOrarioFlow?.let { flow ->
            viewModelScope.launch(dispatcher) {
                flow.collect { json ->
                    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
                    (flow as? kotlinx.coroutines.flow.MutableSharedFlow<*>)?.resetReplayCache()
                    preparaImportazioneDaJson(json)
                }
            }
        }
    }

    fun toggleModifica() {
        _modificaAttiva.value = !_modificaAttiva.value
    }

    fun impostaModifica(attiva: Boolean) {
        _modificaAttiva.value = attiva
    }

    fun impostaTab(tab: OrarioTab) {
        if (tab == OrarioTab.EDIT) {
            _modificaAttiva.value = true
        } else {
            _modificaAttiva.value = false
            _tabAttiva.value = tab
        }
    }

    fun impostaGiorno(giorno: Int) {
        if (giorno in 1..5) {
            _giornoSelezionato.value = giorno
        }
    }

    fun salvaMateriaNelloSlot(giorno: Int, slot: Int, materia: String) {
        viewModelScope.launch(dispatcher) {
            if (materia.isBlank()) {
                repository.eliminaMateriaOrario(giorno, slot)
            } else {
                repository.salvaMateriaOrario(RigaOrario(giorno = giorno, slot = slot, materia = materia))
            }
        }
    }

    fun preparaImportazioneDaJson(json: String) {
        _statoImportazione.value = StatoImportazioneOrario.RichiestaConferma(json)
    }

    fun annullaImportazione() {
        _statoImportazione.value = StatoImportazioneOrario.Inattivo
    }

    fun chiudiNotificaImportazione() {
        _statoImportazione.value = StatoImportazioneOrario.Inattivo
    }

    fun segnalaErroreLettura(messaggio: String) {
        _statoImportazione.value = StatoImportazioneOrario.Errore(messaggio)
    }

    fun confermaImportazione() {
        val stato = _statoImportazione.value
        if (stato !is StatoImportazioneOrario.RichiestaConferma) return

        when (val esito = CondivisioneOrario.valida(stato.contenutoJson)) {
            is EsitoValidazioneOrario.Invalido -> {
                _statoImportazione.value = StatoImportazioneOrario.Errore(esito.errore)
            }
            is EsitoValidazioneOrario.Valido -> {
                viewModelScope.launch(dispatcher) {
                    repository.sovrascriviOrario(esito.righe)
                    _statoImportazione.value = StatoImportazioneOrario.Successo()
                }
            }
        }
    }

    fun condividiOrario() {
        fileGateway?.let { gateway ->
            viewModelScope.launch(dispatcher) {
                val righe = repository.orarioSettimana().first()
                gateway.condividiOrario(righe)
            }
        }
    }

    companion object {
        fun calcolaGiornoDefault(data: LocalDate): Int {
            val dow = data.dayOfWeek.ordinal + 1 // 1 = Lunedì .. 7 = Domenica
            return if (dow in 1..5) dow else 1
        }
    }
}
