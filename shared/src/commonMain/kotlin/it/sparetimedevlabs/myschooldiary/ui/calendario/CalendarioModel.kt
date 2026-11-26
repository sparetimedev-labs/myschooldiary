package it.sparetimedevlabs.myschooldiary.ui.calendario

import it.sparetimedevlabs.myschooldiary.design.StatoCompitiGiorno
import it.sparetimedevlabs.myschooldiary.model.domaniScolastico
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month

enum class CalendarioTab {
    GIORNO,
    MESE,
    ANNO
}

data class GiornoCalendarioUi(
    val data: LocalDate,
    val giornoDelMese: Int,
    val nelMese: Boolean,
    val oggi: Boolean,
    val statoCompiti: StatoCompitiGiorno,
    val selezionato: Boolean = false
)

sealed interface CalendarioUiState {
    data object NonPronto : CalendarioUiState
    data class Contenuto(
        val anno: Int,
        val mese: Month,
        val tabAttiva: CalendarioTab = CalendarioTab.GIORNO,
        val giorni: List<GiornoCalendarioUi> = emptyList(),
        val anniDisponibili: List<Int> = emptyList(),
        val giornoSelezionato: LocalDate = domaniScolastico()
    ) : CalendarioUiState
}
