package it.sparetimedevlabs.myschooldiary.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import it.sparetimedevlabs.myschooldiary.model.ProfiloMateria
import it.sparetimedevlabs.myschooldiary.model.oggi
import it.sparetimedevlabs.myschooldiary.ui.materie.MaterieScreen as MaterieScreenImpl
import it.sparetimedevlabs.myschooldiary.ui.materie.MaterieViewModel
import kotlinx.datetime.LocalDate

@Composable
fun MaterieScreen(
    viewModel: MaterieViewModel,
    modifier: Modifier = Modifier,
    onApriMenu: () -> Unit = {},
    menuAttivo: Boolean = false,
    dataOggi: LocalDate = oggi()
) {
    MaterieScreenImpl(
        viewModel = viewModel,
        modifier = modifier,
        onApriMenu = onApriMenu,
        menuAttivo = menuAttivo,
        dataOggi = dataOggi
    )
}

@Composable
fun MaterieScreen(
    profili: List<ProfiloMateria>,
    onCambiaIcona: (String, String?) -> Unit,
    onCambiaColore: (String, Int) -> Unit,
    modifier: Modifier = Modifier,
    onApriMenu: () -> Unit = {},
    menuAttivo: Boolean = false,
    dataOggi: LocalDate = oggi()
) {
    MaterieScreenImpl(
        profili = profili,
        onCambiaIcona = onCambiaIcona,
        onCambiaColore = onCambiaColore,
        modifier = modifier,
        onApriMenu = onApriMenu,
        menuAttivo = menuAttivo,
        dataOggi = dataOggi
    )
}
