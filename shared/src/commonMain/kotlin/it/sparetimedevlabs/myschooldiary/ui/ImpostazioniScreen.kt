package it.sparetimedevlabs.myschooldiary.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import it.sparetimedevlabs.myschooldiary.model.oggi
import it.sparetimedevlabs.myschooldiary.ui.impostazioni.ImpostazioniScreen as ImpostazioniScreenImpl
import it.sparetimedevlabs.myschooldiary.ui.impostazioni.ImpostazioniViewModel
import kotlinx.datetime.LocalDate

@Composable
fun ImpostazioniScreen(
    viewModel: ImpostazioniViewModel,
    onEsci: () -> Unit,
    modifier: Modifier = Modifier,
    onApriMenu: () -> Unit = {},
    menuAttivo: Boolean = false,
    dataOggi: LocalDate = oggi(),
    onEsportaBackup: (() -> Unit)? = null,
    onImportaBackup: (() -> Unit)? = null,
    onSalvaPayloadGrezzo: (() -> Unit)? = null
) {
    ImpostazioniScreenImpl(
        viewModel = viewModel,
        onEsci = onEsci,
        modifier = modifier,
        onApriMenu = onApriMenu,
        menuAttivo = menuAttivo,
        dataOggi = dataOggi,
        onEsportaBackup = onEsportaBackup,
        onImportaBackup = onImportaBackup,
        onSalvaPayloadGrezzo = onSalvaPayloadGrezzo
    )
}
