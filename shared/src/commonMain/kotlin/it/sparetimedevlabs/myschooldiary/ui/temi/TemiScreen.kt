package it.sparetimedevlabs.myschooldiary.ui.temi

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import it.sparetimedevlabs.myschooldiary.design.ConfigScrollMetrics
import it.sparetimedevlabs.myschooldiary.design.DataHeaderFormatter
import it.sparetimedevlabs.myschooldiary.design.PixelFont
import it.sparetimedevlabs.myschooldiary.design.PixelPalette
import it.sparetimedevlabs.myschooldiary.design.rememberScrollMetrics
import it.sparetimedevlabs.myschooldiary.design.RetroBoxConScroll
import it.sparetimedevlabs.myschooldiary.design.RetroCard
import it.sparetimedevlabs.myschooldiary.design.RetroGameScaffold
import it.sparetimedevlabs.myschooldiary.design.StileDiarioCorrente
import it.sparetimedevlabs.myschooldiary.design.TemaGrafico
import it.sparetimedevlabs.myschooldiary.design.TestoPixelNitido
import it.sparetimedevlabs.myschooldiary.design.UiFontSizes
import it.sparetimedevlabs.myschooldiary.model.oggi
import kotlinx.datetime.LocalDate

@Composable
fun TemiScreen(
    viewModel: TemiViewModel,
    modifier: Modifier = Modifier,
    onApriMenu: () -> Unit = {},
    menuAttivo: Boolean = false,
    dataOggi: LocalDate = oggi()
) {
    val temi by viewModel.temiDisponibili.collectAsState()
    val temaSelezionato by viewModel.temaSelezionato.collectAsState()

    TemiScreen(
        temi = temi,
        temaSelezionatoId = temaSelezionato.id,
        onSelezionaTema = { idTema -> viewModel.selezionaTema(idTema) },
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
    val listState = rememberLazyListState()
    val (scrollProgress, scrollThumbFraction) = listState.rememberScrollMetrics(CONFIG_SCROLL)

    RetroGameScaffold(
        titolo = "TEMI",
        dataTesto = DataHeaderFormatter.formatta(dataOggi),
        usaFramePredefinito = false,
        modifier = modifier,
        onApriMenu = onApriMenu,
        menuAttivo = menuAttivo
    ) {
        RetroBoxConScroll(
            scrollProgress = scrollProgress,
            scrollThumbFraction = scrollThumbFraction,
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(temi, key = { it.id }) { tema ->
                    val selezionato = tema.id == temaSelezionatoId
                    TemaCard(
                        tema = tema,
                        selezionato = selezionato,
                        onClick = { onSelezionaTema(tema.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TemaCard(
    tema: TemaGrafico,
    selezionato: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    RetroCard(
        premuto = selezionato,
        selezionato = selezionato,
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .semantics { selected = selezionato }
            .testTag("tema_card_${tema.id}")
    ) {
        val usaStileShiba = StileDiarioCorrente.stile.mostraScrollbarFolder
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            if (usaStileShiba) {
                TestoPixelNitido(
                    text = tema.nome,
                    color = Color(PixelPalette.TESTO),
                    targetFontSizeSp = UiFontSizes.materiaRiga,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Text(
                    text = tema.nome,
                    color = Color(PixelPalette.TESTO),
                    fontFamily = PixelFont.famiglia,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (tema.descrizione.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = tema.descrizione,
                    color = Color(PixelPalette.TESTO_ATTENUATO),
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val coloriAnteprima = listOf(
                    tema.palette.fondo,
                    tema.palette.pannello,
                    tema.palette.bodyFrameAzzurro,
                    tema.palette.tabAttivoGiallo,
                    tema.palette.accento,
                    tema.palette.successo
                )
                coloriAnteprima.forEachIndexed { index, colore ->
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .background(Color(colore))
                            .border(1.dp, Color(tema.palette.contorno))
                            .testTag("anteprima_colore_${tema.id}_$index")
                    )
                }
            }
        }
    }
}

private val CONFIG_SCROLL = ConfigScrollMetrics(
    thumbMin = 0.15f,
    thumbMax = 1f,
    thumbDefault = 1f,
    usaOffsetPixel = true
)

