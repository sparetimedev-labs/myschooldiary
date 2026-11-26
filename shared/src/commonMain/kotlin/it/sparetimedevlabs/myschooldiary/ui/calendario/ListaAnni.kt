package it.sparetimedevlabs.myschooldiary.ui.calendario

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.sparetimedevlabs.myschooldiary.design.PixelFont
import it.sparetimedevlabs.myschooldiary.design.PixelPalette
import it.sparetimedevlabs.myschooldiary.design.RetroCard
import it.sparetimedevlabs.myschooldiary.design.StileDiarioCorrente
import it.sparetimedevlabs.myschooldiary.design.TestoPixelNitido
import it.sparetimedevlabs.myschooldiary.design.UiFontSizes
import it.sparetimedevlabs.myschooldiary.ui.orario.CasellaOrario

/**
 * Vista di selezione anno del calendario con grandi pulsanti retrò centrati.
 * Mostra la lista degli anni disponibili ed evidenzia l'anno attualmente attivo.
 */
@Composable
fun ListaAnni(
    annoAttivo: Int,
    anni: List<Int>,
    onAnnoClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val usaStileShiba = StileDiarioCorrente.stile.mostraScrollbarFolder

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        anni.forEach { anno ->
            val isAttivo = anno == annoAttivo
            if (usaStileShiba) {
                CasellaOrario(
                    selezionata = isAttivo,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(0.85f)
                        .clickable { onAnnoClick(anno) }
                        .testTag("btn_anno_$anno")
                ) {
                    TestoPixelNitido(
                        text = anno.toString(),
                        color = Color(PixelPalette.CONTORNO),
                        targetFontSizeSp = UiFontSizes.calendarioAnni,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                RetroCard(
                    premuto = isAttivo,
                    onClick = { onAnnoClick(anno) },
                    coloreSuperficie = if (isAttivo) {
                        PixelPalette.TAB_ATTIVO_GIALLO
                    } else {
                        PixelPalette.PULSANTE_PANNELLO_CHIARO
                    },
                    coloreBevel = if (isAttivo) {
                        PixelPalette.OGGI_BEVEL_OCRA
                    } else {
                        PixelPalette.PULSANTE_CHIARO_BEVEL
                    },
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .testTag("btn_anno_$anno")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = anno.toString(),
                            fontFamily = PixelFont.famiglia,
                            fontWeight = FontWeight.Bold,
                            fontSize = UiFontSizes.calendarioAnni.sp,
                            color = Color(PixelPalette.CONTORNO)
                        )
                    }
                }
            }
        }
    }
}
