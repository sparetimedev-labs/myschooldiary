package it.sparetimedevlabs.myschooldiary.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import it.sparetimedevlabs.myschooldiary.model.oggi
import it.sparetimedevlabs.myschooldiary.ui.menu.MenuScreen as MenuScreenImpl
import it.sparetimedevlabs.myschooldiary.ui.navigazione.Destinazione
import kotlinx.datetime.LocalDate

@Composable
fun MenuScreen(
    badgeAlert: Int,
    onSelezionaDestinazione: (Destinazione) -> Unit,
    onChiudiMenu: () -> Unit,
    modifier: Modifier = Modifier,
    dataOggi: LocalDate = oggi()
) {
    MenuScreenImpl(
        badgeAlert = badgeAlert,
        onSelezionaDestinazione = onSelezionaDestinazione,
        onChiudiMenu = onChiudiMenu,
        modifier = modifier,
        dataOggi = dataOggi
    )
}
