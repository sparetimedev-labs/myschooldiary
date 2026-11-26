package it.sparetimedevlabs.myschooldiary.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import it.sparetimedevlabs.myschooldiary.ui.settimana.SettimanaContenuto as SettimanaContenutoImpl
import it.sparetimedevlabs.myschooldiary.ui.settimana.SettimanaScreen as SettimanaScreenImpl
import it.sparetimedevlabs.myschooldiary.ui.settimana.SettimanaUiState
import it.sparetimedevlabs.myschooldiary.ui.settimana.SettimanaViewModel
import kotlinx.datetime.LocalDate

@Composable
fun SettimanaScreen(
    viewModel: SettimanaViewModel,
    onPassaAGiorno: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    onApriMenu: () -> Unit = {},
    menuAttivo: Boolean = false,
    onSincronizzaOra: () -> Unit = {}
) {
    SettimanaScreenImpl(
        viewModel = viewModel,
        onPassaAGiorno = onPassaAGiorno,
        modifier = modifier,
        onApriMenu = onApriMenu,
        menuAttivo = menuAttivo,
        onSincronizzaOra = onSincronizzaOra
    )
}

@Composable
fun SettimanaContenuto(
    stato: SettimanaUiState,
    onPassaAGiorno: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    onSincronizzaOra: () -> Unit = {}
) {
    SettimanaContenutoImpl(
        stato = stato,
        onPassaAGiorno = onPassaAGiorno,
        modifier = modifier,
        onSincronizzaOra = onSincronizzaOra
    )
}
