package it.sparetimedevlabs.myschooldiary.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import it.sparetimedevlabs.myschooldiary.design.TemaGrafico
import it.sparetimedevlabs.myschooldiary.model.oggi
import it.sparetimedevlabs.myschooldiary.ui.temi.TemiScreen as TemiScreenImpl
import it.sparetimedevlabs.myschooldiary.ui.temi.TemiViewModel
import kotlinx.datetime.LocalDate

@Composable
fun TemiScreen(
    viewModel: TemiViewModel,
    modifier: Modifier = Modifier,
    onApriMenu: () -> Unit = {},
    menuAttivo: Boolean = false,
    dataOggi: LocalDate = oggi()
) {
    TemiScreenImpl(
        viewModel = viewModel,
        modifier = modifier,
        onApriMenu = onApriMenu,
        menuAttivo = menuAttivo,
        dataOggi = dataOggi
    )
}

@Composable
fun TemiScreen(
    temi: List<TemaGrafico>,
    temaSelezionatoId: String,
    onSelezionaTema: (String) -> Unit,
    modifier: Modifier = Modifier,
    onApriMenu: () -> Unit = {},
    menuAttivo: Boolean = false,
    dataOggi: LocalDate = oggi()
) {
    TemiScreenImpl(
        temi = temi,
        temaSelezionatoId = temaSelezionatoId,
        onSelezionaTema = onSelezionaTema,
        modifier = modifier,
        onApriMenu = onApriMenu,
        menuAttivo = menuAttivo,
        dataOggi = dataOggi
    )
}
