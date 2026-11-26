package it.sparetimedevlabs.myschooldiary.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import it.sparetimedevlabs.myschooldiary.model.Alert
import it.sparetimedevlabs.myschooldiary.model.oggi
import it.sparetimedevlabs.myschooldiary.ui.alert.AlertScreen as AlertScreenImpl
import it.sparetimedevlabs.myschooldiary.ui.alert.AlertViewModel
import kotlinx.datetime.LocalDate

@Composable
fun AlertScreen(
    viewModel: AlertViewModel,
    modifier: Modifier = Modifier,
    onApriMenu: () -> Unit = {},
    menuAttivo: Boolean = false,
    dataOggi: LocalDate = oggi()
) {
    AlertScreenImpl(
        viewModel = viewModel,
        modifier = modifier,
        onApriMenu = onApriMenu,
        menuAttivo = menuAttivo,
        dataOggi = dataOggi
    )
}

@Composable
fun AlertScreen(
    attivi: List<Alert>,
    risolti: List<Alert>,
    onSegnaLetto: (String) -> Unit,
    modifier: Modifier = Modifier,
    onApriMenu: () -> Unit = {},
    menuAttivo: Boolean = false,
    dataOggi: LocalDate = oggi()
) {
    AlertScreenImpl(
        attivi = attivi,
        risolti = risolti,
        onSegnaLetto = onSegnaLetto,
        modifier = modifier,
        onApriMenu = onApriMenu,
        menuAttivo = menuAttivo,
        dataOggi = dataOggi
    )
}
