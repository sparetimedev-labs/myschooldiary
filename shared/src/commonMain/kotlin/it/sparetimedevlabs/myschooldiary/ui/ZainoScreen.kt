package it.sparetimedevlabs.myschooldiary.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import it.sparetimedevlabs.myschooldiary.data.diario.RigaOrario
import it.sparetimedevlabs.myschooldiary.model.oggi
import it.sparetimedevlabs.myschooldiary.ui.orario.OrarioViewModel
import it.sparetimedevlabs.myschooldiary.ui.zaino.ZainoScreen as ZainoScreenImpl
import kotlinx.datetime.LocalDate

@Composable
fun ZainoScreen(
    viewModel: OrarioViewModel,
    onApriMenu: () -> Unit,
    modifier: Modifier = Modifier,
    onChiudiZaino: () -> Unit = {},
    onToggleCalendario: () -> Unit = {},
    dataOggi: LocalDate = oggi(),
    menuAttivo: Boolean = false,
    onCondividi: (() -> Unit)? = null
) {
    ZainoScreenImpl(
        viewModel = viewModel,
        onApriMenu = onApriMenu,
        modifier = modifier,
        onChiudiZaino = onChiudiZaino,
        onToggleCalendario = onToggleCalendario,
        dataOggi = dataOggi,
        menuAttivo = menuAttivo,
        onCondividi = onCondividi
    )
}

@Composable
fun ZainoScreen(
    viewModel: ZainoViewModel,
    onApriMenu: () -> Unit,
    modifier: Modifier = Modifier,
    onChiudiZaino: () -> Unit = {},
    onToggleCalendario: () -> Unit = {},
    menuAttivo: Boolean = false,
    onCondividi: (() -> Unit)? = null
) {
    val orarioSettimana by viewModel.orarioSettimana.collectAsState()
    val dataOggi = viewModel.dataOggi.collectAsState().value ?: oggi()

    ZainoScreenImpl(
        orario = orarioSettimana,
        onApriMenu = onApriMenu,
        modifier = modifier,
        onChiudiZaino = onChiudiZaino,
        onToggleCalendario = onToggleCalendario,
        onCondividi = onCondividi ?: {},
        dataOggi = dataOggi,
        menuAttivo = menuAttivo
    )
}

@Composable
fun ZainoScreen(
    orario: List<RigaOrario>,
    onApriMenu: () -> Unit,
    modifier: Modifier = Modifier,
    onChiudiZaino: () -> Unit = {},
    onToggleCalendario: () -> Unit = {},
    onCondividi: () -> Unit = {},
    dataOggi: LocalDate = oggi(),
    menuAttivo: Boolean = false
) {
    ZainoScreenImpl(
        orario = orario,
        onApriMenu = onApriMenu,
        modifier = modifier,
        onChiudiZaino = onChiudiZaino,
        onToggleCalendario = onToggleCalendario,
        onCondividi = onCondividi,
        dataOggi = dataOggi,
        menuAttivo = menuAttivo
    )
}
