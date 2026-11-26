package it.sparetimedevlabs.myschooldiary.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month

@Composable
fun CalendarioScreen(
    viewModel: CalendarioViewModel,
    onGiornoSelezionato: (LocalDate) -> Unit,
    onChiudiCalendario: () -> Unit,
    modifier: Modifier = Modifier,
    onVaiAZaino: () -> Unit = {},
    onVaiADomani: () -> Unit = {},
    onApriMenu: () -> Unit = {}
) {
    it.sparetimedevlabs.myschooldiary.ui.calendario.CalendarioScreen(
        viewModel = viewModel,
        onGiornoSelezionato = onGiornoSelezionato,
        onChiudiCalendario = onChiudiCalendario,
        modifier = modifier,
        onVaiAZaino = onVaiAZaino,
        onVaiADomani = onVaiADomani,
        onApriMenu = onApriMenu
    )
}

@Composable
fun CalendarioScreen(
    stato: CalendarioUiState,
    onSelezionaTab: (CalendarioTab) -> Unit,
    onSelezionaMese: (Month) -> Unit,
    onSelezionaAnno: (Int) -> Unit,
    onGiornoSelezionato: (LocalDate) -> Unit,
    onChiudiCalendario: () -> Unit,
    modifier: Modifier = Modifier,
    onVaiAZaino: () -> Unit = {},
    onVaiADomani: () -> Unit = {},
    onApriMenu: () -> Unit = {}
) {
    it.sparetimedevlabs.myschooldiary.ui.calendario.CalendarioScreen(
        stato = stato,
        onSelezionaTab = onSelezionaTab,
        onSelezionaMese = onSelezionaMese,
        onSelezionaAnno = onSelezionaAnno,
        onGiornoSelezionato = onGiornoSelezionato,
        onChiudiCalendario = onChiudiCalendario,
        modifier = modifier,
        onVaiAZaino = onVaiAZaino,
        onVaiADomani = onVaiADomani,
        onApriMenu = onApriMenu
    )
}
