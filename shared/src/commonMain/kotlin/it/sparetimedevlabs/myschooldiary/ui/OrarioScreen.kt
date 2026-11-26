package it.sparetimedevlabs.myschooldiary.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import it.sparetimedevlabs.myschooldiary.data.diario.RigaOrario
import it.sparetimedevlabs.myschooldiary.model.ProfiloMateria
import it.sparetimedevlabs.myschooldiary.model.oggi
import it.sparetimedevlabs.myschooldiary.ui.orario.OrarioScreen as OrarioScreenImpl
import it.sparetimedevlabs.myschooldiary.ui.orario.OrarioTab
import it.sparetimedevlabs.myschooldiary.ui.orario.OrarioViewModel
import kotlinx.datetime.LocalDate

@Composable
fun OrarioScreen(
    viewModel: OrarioViewModel,
    onApriMenu: () -> Unit,
    modifier: Modifier = Modifier,
    onChiudiOrario: () -> Unit = {},
    onToggleCalendario: () -> Unit = {},
    dataOggi: LocalDate = oggi(),
    menuAttivo: Boolean = false,
    onCondividiOrario: (() -> Unit)? = null,
    provenienzaDaMenu: Boolean = false
) {
    OrarioScreenImpl(
        viewModel = viewModel,
        onApriMenu = onApriMenu,
        modifier = modifier,
        onChiudiOrario = onChiudiOrario,
        onToggleCalendario = onToggleCalendario,
        dataOggi = dataOggi,
        menuAttivo = menuAttivo,
        onCondividiOrario = onCondividiOrario,
        provenienzaDaMenu = provenienzaDaMenu
    )
}

@Composable
fun OrarioScreen(
    tabAttiva: OrarioTab,
    giornoSelezionato: Int,
    orario: List<RigaOrario>,
    profiliMateria: List<ProfiloMateria>,
    onTabSelezionata: (OrarioTab) -> Unit,
    onGiornoSelezionato: (Int) -> Unit,
    onSalvaSlot: (giorno: Int, slot: Int, materia: String) -> Unit,
    onApriMenu: () -> Unit,
    modifier: Modifier = Modifier,
    onChiudiOrario: () -> Unit = {},
    onToggleCalendario: () -> Unit = {},
    dataOggi: LocalDate = oggi(),
    menuAttivo: Boolean = false,
    onCondividiOrario: () -> Unit = {},
    provenienzaDaMenu: Boolean = false,
    modificaAttiva: Boolean = false,
    onToggleModifica: () -> Unit = {}
) {
    OrarioScreenImpl(
        tabAttiva = tabAttiva,
        giornoSelezionato = giornoSelezionato,
        orario = orario,
        profiliMateria = profiliMateria,
        onTabSelezionata = onTabSelezionata,
        onGiornoSelezionato = onGiornoSelezionato,
        onSalvaSlot = onSalvaSlot,
        onApriMenu = onApriMenu,
        modifier = modifier,
        onChiudiOrario = onChiudiOrario,
        onToggleCalendario = onToggleCalendario,
        dataOggi = dataOggi,
        menuAttivo = menuAttivo,
        onCondividiOrario = onCondividiOrario,
        provenienzaDaMenu = provenienzaDaMenu,
        modificaAttiva = modificaAttiva,
        onToggleModifica = onToggleModifica
    )
}
