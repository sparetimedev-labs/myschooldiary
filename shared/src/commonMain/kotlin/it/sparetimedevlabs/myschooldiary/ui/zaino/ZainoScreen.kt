package it.sparetimedevlabs.myschooldiary.ui.zaino

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import it.sparetimedevlabs.myschooldiary.data.diario.RigaOrario
import it.sparetimedevlabs.myschooldiary.design.ConfigScrollMetrics
import it.sparetimedevlabs.myschooldiary.design.DataHeaderFormatter
import it.sparetimedevlabs.myschooldiary.design.RetroBoxConScroll
import it.sparetimedevlabs.myschooldiary.design.RetroGameScaffold
import it.sparetimedevlabs.myschooldiary.design.StileDiarioCorrente
import it.sparetimedevlabs.myschooldiary.design.ZainoButton
import it.sparetimedevlabs.myschooldiary.design.rememberScrollMetrics
import it.sparetimedevlabs.myschooldiary.model.domaniScolastico
import it.sparetimedevlabs.myschooldiary.model.oggi
import it.sparetimedevlabs.myschooldiary.ui.orario.OrarioStileConfig
import it.sparetimedevlabs.myschooldiary.ui.orario.OrarioViewModel
import it.sparetimedevlabs.myschooldiary.ui.orario.RigaSlotOrario
import it.sparetimedevlabs.myschooldiary.ui.orario.SLOTS_ORARIO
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
    val orarioSettimana by viewModel.orarioSettimana.collectAsState()

    ZainoScreen(
        orario = orarioSettimana,
        onApriMenu = onApriMenu,
        modifier = modifier,
        onChiudiZaino = onChiudiZaino,
        onToggleCalendario = onToggleCalendario,
        onCondividi = onCondividi ?: { viewModel.condividiOrario() },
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
    val dataDomani = domaniScolastico(dataOggi)
    val giornoDomani = OrarioViewModel.calcolaGiornoDefault(dataDomani)
    val orarioDomani = orario.filter { it.giorno == giornoDomani }

    val usaStileShiba = StileDiarioCorrente.stile.mostraScrollbarFolder
    val spacingRighe = if (usaStileShiba) OrarioStileConfig.SPACING_CASELLE_DP else 4.dp

    val listState = rememberLazyListState()
    val (scrollProgress, scrollThumbFraction) = listState.rememberScrollMetrics(CONFIG_SCROLL)

    RetroGameScaffold(
        titolo = "ZAINO",
        dataTesto = DataHeaderFormatter.formatta(dataDomani),
        modifier = modifier.testTag("schermata_zaino"),
        onApriMenu = onApriMenu,
        menuAttivo = menuAttivo,
        usaFramePredefinito = false,
        footerAzioniSinistra = {
            Spacer(modifier = Modifier.size(48.dp))
            ZainoButton(
                attivo = true,
                onClick = onChiudiZaino
            )
        }
    ) {
        RetroBoxConScroll(
            scrollProgress = scrollProgress,
            scrollThumbFraction = scrollThumbFraction,
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(spacingRighe)
            ) {
                items(SLOTS_ORARIO) { slot ->
                    val riga = orarioDomani.firstOrNull { it.slot == slot }
                    val materia = riga?.materia.orEmpty()
                    RigaSlotOrario(
                        slot = slot,
                        materia = materia,
                        usaStileShiba = usaStileShiba
                    )
                }
            }
        }
    }
}

private val CONFIG_SCROLL = ConfigScrollMetrics(
    thumbMin = 0.18f,
    thumbMax = 0.75f,
    thumbDefault = 0.28f,
    usaOffsetPixel = false
)
