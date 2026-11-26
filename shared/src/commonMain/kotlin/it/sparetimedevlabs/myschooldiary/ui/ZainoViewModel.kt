package it.sparetimedevlabs.myschooldiary.ui

import it.sparetimedevlabs.myschooldiary.data.DiarioRepository
import it.sparetimedevlabs.myschooldiary.data.diario.RigaOrario
import it.sparetimedevlabs.myschooldiary.model.domaniScolastico
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.Clock
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

data class ZainoSlotUi(
    val slot: Int,
    val materia: String
)

data class ZainoUiState(
    val dataDomani: LocalDate,
    val giornoScolastico: Int,
    val slots: List<ZainoSlotUi>
)

val SLOTS_ORARIO: List<Int> = (8..13).toList()

class ZainoViewModel(
    private val repository: DiarioRepository,
    private val clock: () -> LocalDate = { Clock.System.todayIn(TimeZone.currentSystemDefault()) },
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel(dispatcher) {

    private val _dataOggi = MutableStateFlow<LocalDate?>(null)
    val dataOggi: StateFlow<LocalDate?> = _dataOggi.asStateFlow()

    fun impostaDataOggi(data: LocalDate) {
        _dataOggi.value = data
    }

    val orarioSettimana: StateFlow<List<RigaOrario>> = repository.orarioSettimana().stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = emptyList()
    )

    val stato: StateFlow<ZainoUiState> = combine(
        repository.orarioSettimana(),
        _dataOggi
    ) { orario, dataOverride ->
        val oggi = dataOverride ?: clock()
        val dataDomani = domaniScolastico(oggi)
        val giornoDomani = calcolaGiornoScolastico(dataDomani)
        val orarioDomani = orario.filter { it.giorno == giornoDomani }
        val slots = SLOTS_ORARIO.map { slot ->
            val riga = orarioDomani.find { it.slot == slot }
            ZainoSlotUi(slot = slot, materia = riga?.materia.orEmpty())
        }
        ZainoUiState(
            dataDomani = dataDomani,
            giornoScolastico = giornoDomani,
            slots = slots
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = calcolaStatoIniziale()
    )

    private fun calcolaStatoIniziale(): ZainoUiState {
        val oggi = clock()
        val domani = domaniScolastico(oggi)
        val giorno = calcolaGiornoScolastico(domani)
        return ZainoUiState(
            dataDomani = domani,
            giornoScolastico = giorno,
            slots = SLOTS_ORARIO.map { ZainoSlotUi(it, "") }
        )
    }

    companion object {
        fun calcolaGiornoScolastico(data: LocalDate): Int {
            val dow = data.dayOfWeek.ordinal + 1 // 1 = Monday .. 7 = Sunday
            return if (dow in 1..5) dow else 1
        }
    }
}
