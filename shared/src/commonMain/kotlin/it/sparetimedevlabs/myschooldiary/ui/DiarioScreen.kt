package it.sparetimedevlabs.myschooldiary.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import it.sparetimedevlabs.myschooldiary.design.DiarioTab
import it.sparetimedevlabs.myschooldiary.model.domaniScolastico
import it.sparetimedevlabs.myschooldiary.ui.diario.DiarioScreen as DiarioScreenImpl
import it.sparetimedevlabs.myschooldiary.ui.diario.DiarioUiState
import it.sparetimedevlabs.myschooldiary.ui.diario.DiarioViewModel
import it.sparetimedevlabs.myschooldiary.ui.settimana.SettimanaUiState
import it.sparetimedevlabs.myschooldiary.ui.settimana.SettimanaViewModel
import kotlinx.datetime.LocalDate

@Composable
fun DiarioScreen(
    viewModel: DiarioViewModel,
    modifier: Modifier = Modifier,
    settimanaViewModel: SettimanaViewModel? = null,
    tabIniziale: DiarioTab = DiarioTab.GIORNO,
    onTabSelezionata: (DiarioTab) -> Unit = {},
    onPassaASettimana: () -> Unit = {},
    onApriMenu: () -> Unit = {},
    menuAttivo: Boolean = false,
    calendarioAttivo: Boolean = false,
    onToggleCalendario: () -> Unit = {},
    zainoAttivo: Boolean = false,
    onToggleZaino: () -> Unit = {}
) {
    DiarioScreenImpl(
        viewModel = viewModel,
        modifier = modifier,
        settimanaViewModel = settimanaViewModel,
        tabIniziale = tabIniziale,
        onTabSelezionata = onTabSelezionata,
        onPassaASettimana = onPassaASettimana,
        onApriMenu = onApriMenu,
        menuAttivo = menuAttivo,
        calendarioAttivo = calendarioAttivo,
        onToggleCalendario = onToggleCalendario,
        zainoAttivo = zainoAttivo,
        onToggleZaino = onToggleZaino
    )
}

@Composable
fun DiarioScreen(
    stato: DiarioUiState,
    modifier: Modifier = Modifier,
    statoSettimana: SettimanaUiState = SettimanaUiState.NonPronto,
    giornoCorrente: LocalDate = domaniScolastico(),
    tabIniziale: DiarioTab = DiarioTab.GIORNO,
    tabAttiva: DiarioTab? = null,
    onTabSelezionata: ((DiarioTab) -> Unit)? = null,
    onGiornoSelezionato: (LocalDate) -> Unit = {},
    onAlternaFatto: (String) -> Unit = {},
    onSincronizzaOra: () -> Unit = {},
    onPassaASettimana: () -> Unit = {},
    onApriMenu: () -> Unit = {},
    menuAttivo: Boolean = false,
    calendarioAttivo: Boolean = false,
    onToggleCalendario: () -> Unit = {},
    zainoAttivo: Boolean = false,
    onToggleZaino: () -> Unit = {},
    chiaveEspansa: String? = null,
    onToggleEspansione: (String) -> Unit = {},
    onSpostaPrecedente: (String) -> Unit = {},
    onSpostaSuccessivo: (String) -> Unit = {},
    onUndo: (String) -> Unit = {},
    onSalvaCompitoCustom: (String) -> Unit = {},
    onEliminaCompitoCustom: (String) -> Unit = {}
) {
    DiarioScreenImpl(
        stato = stato,
        modifier = modifier,
        statoSettimana = statoSettimana,
        giornoCorrente = giornoCorrente,
        tabIniziale = tabIniziale,
        tabAttiva = tabAttiva,
        onTabSelezionata = onTabSelezionata,
        onGiornoSelezionato = onGiornoSelezionato,
        onAlternaFatto = onAlternaFatto,
        onSincronizzaOra = onSincronizzaOra,
        onPassaASettimana = onPassaASettimana,
        onApriMenu = onApriMenu,
        menuAttivo = menuAttivo,
        calendarioAttivo = calendarioAttivo,
        onToggleCalendario = onToggleCalendario,
        zainoAttivo = zainoAttivo,
        onToggleZaino = onToggleZaino,
        chiaveEspansa = chiaveEspansa,
        onToggleEspansione = onToggleEspansione,
        onSpostaPrecedente = onSpostaPrecedente,
        onSpostaSuccessivo = onSpostaSuccessivo,
        onUndo = onUndo,
        onSalvaCompitoCustom = onSalvaCompitoCustom,
        onEliminaCompitoCustom = onEliminaCompitoCustom
    )
}
