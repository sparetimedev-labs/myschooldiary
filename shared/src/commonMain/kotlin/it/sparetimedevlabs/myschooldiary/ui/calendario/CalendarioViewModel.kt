package it.sparetimedevlabs.myschooldiary.ui.calendario

import it.sparetimedevlabs.myschooldiary.data.DiarioRepository
import it.sparetimedevlabs.myschooldiary.design.StatoCompitiGiorno
import it.sparetimedevlabs.myschooldiary.model.CompitoDiario
import it.sparetimedevlabs.myschooldiary.model.domaniScolastico
import it.sparetimedevlabs.myschooldiary.ui.ViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarioViewModel(
    private val repository: DiarioRepository,
    dataRiferimentoIniziale: LocalDate = domaniScolastico(),
    private val clock: () -> LocalDate = { Clock.System.todayIn(TimeZone.currentSystemDefault()) },
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel(dispatcher) {

    private val _anno = MutableStateFlow(dataRiferimentoIniziale.year)
    private val _mese = MutableStateFlow(dataRiferimentoIniziale.month)
    private val _giornoSelezionato = MutableStateFlow(dataRiferimentoIniziale)
    private val _tabAttiva = MutableStateFlow(CalendarioTab.GIORNO)

    val stato: StateFlow<CalendarioUiState> = combine(_anno, _mese, _giornoSelezionato) { anno, mese, giornoSelezionato ->
        Triple(anno, mese, giornoSelezionato)
    }.flatMapLatest { (anno, mese, giornoSelezionato) ->
        val primoDelMese = LocalDate(anno, mese, 1)
        val ultimoDelMese = primoDelMese.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY)
        val da = primoDelMese.toString()
        val a = ultimoDelMese.toString()

        repository.compitiIntervallo(da, a).flatMapLatest { compiti ->
            val chiavi = compiti.map { it.chiave }.toSet()
            val statiFlow = if (chiavi.isEmpty()) flowOf(emptyMap()) else repository.statiFatto(chiavi)

            combine(
                statiFlow,
                repository.meta(),
                _tabAttiva
            ) { stati, meta, tabAttiva ->
                if (meta == null || meta.ultimoSuccesso == null) {
                    CalendarioUiState.NonPronto
                } else {
                    val oggi = clock()
                    val giorni = calcolaGiorni(anno, mese, compiti, stati, oggi, giornoSelezionato)
                    val annoCorrente = oggi.year
                    val anniDisponibili = listOf(annoCorrente - 1, annoCorrente, annoCorrente + 1)
                    CalendarioUiState.Contenuto(
                        anno = anno,
                        mese = mese,
                        tabAttiva = tabAttiva,
                        giorni = giorni,
                        anniDisponibili = anniDisponibili,
                        giornoSelezionato = giornoSelezionato
                    )
                }
            }
        }
    }.flowOn(dispatcher).stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = CalendarioUiState.NonPronto
    )

    fun selezionaTab(tab: CalendarioTab) {
        _tabAttiva.value = tab
    }

    fun selezionaMese(mese: Month) {
        _mese.value = mese
        _tabAttiva.value = CalendarioTab.GIORNO
    }

    fun selezionaAnno(anno: Int) {
        _anno.value = anno
        _tabAttiva.value = CalendarioTab.MESE
    }

    fun impostaGiornoSelezionato(data: LocalDate) {
        _giornoSelezionato.value = data
        _anno.value = data.year
        _mese.value = data.month
        _tabAttiva.value = CalendarioTab.GIORNO
    }

    fun vaiADomani() {
        val domani = domaniScolastico(clock())
        _giornoSelezionato.value = domani
        _anno.value = domani.year
        _mese.value = domani.month
        _tabAttiva.value = CalendarioTab.GIORNO
    }

    companion object {
        internal fun calcolaGiorni(
            anno: Int,
            mese: Month,
            compiti: List<CompitoDiario>,
            stati: Map<String, Boolean>,
            oggi: LocalDate,
            giornoSelezionato: LocalDate = oggi
        ): List<GiornoCalendarioUi> {
            val primoDelMese = LocalDate(anno, mese, 1)
            val ultimoDelMese = primoDelMese.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY)

            val primoFeriale = when (primoDelMese.dayOfWeek) {
                DayOfWeek.SATURDAY -> primoDelMese.plus(2, DateTimeUnit.DAY)
                DayOfWeek.SUNDAY -> primoDelMese.plus(1, DateTimeUnit.DAY)
                else -> primoDelMese
            }
            val diffLunedi = primoFeriale.dayOfWeek.ordinal
            val inizioGriglia = primoFeriale.minus(diffLunedi, DateTimeUnit.DAY)

            val ultimoFeriale = when (ultimoDelMese.dayOfWeek) {
                DayOfWeek.SATURDAY -> ultimoDelMese.minus(1, DateTimeUnit.DAY)
                DayOfWeek.SUNDAY -> ultimoDelMese.minus(2, DateTimeUnit.DAY)
                else -> ultimoDelMese
            }
            val diffVenerdi = (4 - ultimoFeriale.dayOfWeek.ordinal).let { if (it < 0) it + 7 else it }
            val fineGriglia = ultimoFeriale.plus(diffVenerdi, DateTimeUnit.DAY)

            val compitiPerData = compiti.groupBy { it.dataConsegna }
            val risultato = mutableListOf<GiornoCalendarioUi>()

            var cursore = inizioGriglia
            while (cursore <= fineGriglia) {
                if (cursore.dayOfWeek != DayOfWeek.SATURDAY && cursore.dayOfWeek != DayOfWeek.SUNDAY) {
                    val nelMese = cursore.month == mese && cursore.year == anno
                    val compitiDelGiorno = if (nelMese) compitiPerData[cursore.toString()].orEmpty() else emptyList()

                    val statoCompiti = when {
                        !nelMese -> StatoCompitiGiorno.NESSUN_COMPITO
                        compitiDelGiorno.isEmpty() -> StatoCompitiGiorno.NESSUN_COMPITO
                        compitiDelGiorno.all { stati[it.chiave] == true } -> StatoCompitiGiorno.TUTTI_FATTI
                        else -> StatoCompitiGiorno.INCOMPLETI
                    }

                    risultato.add(
                        GiornoCalendarioUi(
                            data = cursore,
                            giornoDelMese = cursore.dayOfMonth,
                            nelMese = nelMese,
                            oggi = (cursore == oggi),
                            statoCompiti = statoCompiti,
                            selezionato = (nelMese && cursore == giornoSelezionato)
                        )
                    )
                }
                cursore = cursore.plus(1, DateTimeUnit.DAY)
            }

            return risultato
        }
    }
}
