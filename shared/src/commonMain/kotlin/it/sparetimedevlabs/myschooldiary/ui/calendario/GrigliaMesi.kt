package it.sparetimedevlabs.myschooldiary.ui.calendario

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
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
import kotlinx.datetime.Month

/**
 * Griglia 3x4 dei 12 mesi dell'anno con pulsanti retro pixel art.
 * Permette la selezione rapida di un mese e visualizza lo stato attivo.
 */
@Composable
fun GrigliaMesi(
    meseAttivo: Month,
    onMeseClick: (Month) -> Unit,
    modifier: Modifier = Modifier
) {
    val usaStileShiba = StileDiarioCorrente.stile.mostraScrollbarFolder
    val mesi = listOf(
        Month.JANUARY to "GEN",
        Month.FEBRUARY to "FEB",
        Month.MARCH to "MAR",
        Month.APRIL to "APR",
        Month.MAY to "MAG",
        Month.JUNE to "GIU",
        Month.JULY to "LUG",
        Month.AUGUST to "AGO",
        Month.SEPTEMBER to "SET",
        Month.OCTOBER to "OTT",
        Month.NOVEMBER to "NOV",
        Month.DECEMBER to "DIC"
    )

    val righe = mesi.chunked(3)

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        righe.forEach { riga ->
            Row(
                modifier = if (usaStileShiba) {
                    Modifier.weight(1f).fillMaxWidth()
                } else {
                    Modifier.fillMaxWidth()
                },
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                riga.forEach { (mese, etichetta) ->
                    val isAttivo = mese == meseAttivo
                    if (usaStileShiba) {
                        CasellaOrario(
                            selezionata = isAttivo,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable { onMeseClick(mese) }
                                .testTag("btn_mese_${mese.name}")
                        ) {
                            TestoPixelNitido(
                                text = etichetta,
                                color = Color(PixelPalette.CONTORNO),
                                targetFontSizeSp = UiFontSizes.calendarioMesi,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        RetroCard(
                            premuto = isAttivo,
                            onClick = { onMeseClick(mese) },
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
                                .weight(1f)
                                .testTag("btn_mese_${mese.name}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = etichetta,
                                    fontFamily = PixelFont.famiglia,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = UiFontSizes.calendarioMesi.sp,
                                    color = Color(PixelPalette.CONTORNO)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
