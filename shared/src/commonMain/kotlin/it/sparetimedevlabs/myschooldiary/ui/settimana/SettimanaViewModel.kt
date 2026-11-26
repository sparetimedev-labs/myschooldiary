package it.sparetimedevlabs.myschooldiary.ui.settimana

import it.sparetimedevlabs.myschooldiary.data.DiarioRepository
import it.sparetimedevlabs.myschooldiary.design.PixelPalette
import it.sparetimedevlabs.myschooldiary.model.CompitoDiario
import it.sparetimedevlabs.myschooldiary.model.IndiceProfiliMateria
import it.sparetimedevlabs.myschooldiary.model.domaniScolastico
import it.sparetimedevlabs.myschooldiary.ui.ViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

data class IconaUi(
    val chiave: String,
    val nome: String,
    val pkMateria: String,
    val icona: String?,
    val colore: Int,
    val fatto: Boolean
)

data class GiornoUi(
    val data: LocalDate,
    val etichetta: String,
    val icone: List<IconaUi>,
    val fatti: Int,
    val totale: Int,
    val oggi: Boolean
)

sealed interface SettimanaUiState {
    data object NonPronto : SettimanaUiState
    data class Contenuto(val giorni: List<GiornoUi>, val vuota: Boolean) : SettimanaUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class SettimanaViewModel(
    private val repository: DiarioRepository,
    settimanaIniziale: LocalDate = domaniScolastico(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel(dispatcher) {

    private val _settimana = MutableStateFlow(settimanaIniziale)
    val settimana: StateFlow<LocalDate> = _settimana.asStateFlow()

    val stato: StateFlow<SettimanaUiState> = _settimana.flatMapLatest { dataRiferimento ->
        val diffLunedi = dataRiferimento.dayOfWeek.ordinal
        val lunedi = dataRiferimento.minus(diffLunedi, DateTimeUnit.DAY)
        val venerdi = lunedi.plus(4, DateTimeUnit.DAY)

        val da = lunedi.toString()
        val a = venerdi.toString()

        repository.compitiIntervallo(da, a).flatMapLatest { compiti ->
            val chiavi = compiti.map { it.chiave }.toSet()
            val statiFlow = if (chiavi.isEmpty()) flowOf(emptyMap()) else repository.statiFatto(chiavi)

            combine(
                statiFlow,
                repository.profiliMateria(),
                repository.meta()
            ) { stati, profili, meta ->
                if (meta == null || meta.ultimoSuccesso == null) {
                    SettimanaUiState.NonPronto
                } else {
                    val indiceProfili = IndiceProfiliMateria(profili)
                    val giorni = (0..4).map { offset ->
                        val dataGiorno = lunedi.plus(offset, DateTimeUnit.DAY)
                        val compitiDelGiorno = compiti
                            .filter { it.dataConsegna == dataGiorno.toString() }
                            .sortedWith(
                                compareBy<CompitoDiario, String>(String.CASE_INSENSITIVE_ORDER) { it.materia }
                                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.testo }
                            )

                        val icone = compitiDelGiorno.map { c ->
                            val prof = indiceProfili.trova(c.pkMateria, c.materia)
                            IconaUi(
                                chiave = c.chiave,
                                nome = c.materia,
                                pkMateria = c.pkMateria,
                                icona = prof?.icona,
                                colore = prof?.colore ?: PixelPalette.ACCENTO,
                                fatto = stati[c.chiave] == true
                            )
                        }

                        val etichetta = when (dataGiorno.dayOfWeek) {
                            DayOfWeek.MONDAY -> "LUN"
                            DayOfWeek.TUESDAY -> "MAR"
                            DayOfWeek.WEDNESDAY -> "MER"
                            DayOfWeek.THURSDAY -> "GIO"
                            DayOfWeek.FRIDAY -> "VEN"
                            else -> ""
                        }

                        GiornoUi(
                            data = dataGiorno,
                            etichetta = etichetta,
                            icone = icone,
                            fatti = icone.count { it.fatto },
                            totale = icone.size,
                            oggi = dataGiorno == dataRiferimento
                        )
                    }

                    val vuota = giorni.all { it.totale == 0 }
                    SettimanaUiState.Contenuto(giorni = giorni, vuota = vuota)
                }
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = SettimanaUiState.NonPronto
    )

    fun selezionaSettimana(settimana: LocalDate) {
        _settimana.value = settimana
    }

    fun alternaFatto(chiave: String) {
        viewModelScope.launch(dispatcher) {
            val currentState = stato.value
            val fattoAttuale = if (currentState is SettimanaUiState.Contenuto) {
                currentState.giorni.flatMap { it.icone }.firstOrNull { it.chiave == chiave }?.fatto ?: false
            } else {
                false
            }
            repository.segnaFatto(chiave, !fattoAttuale)
        }
    }
}
