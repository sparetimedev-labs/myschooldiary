package it.sparetimedevlabs.myschooldiary.ui.orario

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.sparetimedevlabs.myschooldiary.design.PixelFont
import it.sparetimedevlabs.myschooldiary.design.PixelPalette
import it.sparetimedevlabs.myschooldiary.design.TestoPixelNitido
import it.sparetimedevlabs.myschooldiary.design.UiFontSizes

@Composable
fun RigaSlotOrario(
    slot: Int,
    materia: String,
    usaStileShiba: Boolean,
    modifier: Modifier = Modifier
) {
    if (usaStileShiba) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .height(OrarioStileConfig.ALTEZZA_CASELLA_DP),
            horizontalArrangement = Arrangement.spacedBy(OrarioStileConfig.SPACING_CASELLE_DP),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CasellaOrario(
                modifier = Modifier
                    .width(OrarioStileConfig.LARGHEZZA_CASELLA_ORA_DP)
                    .height(OrarioStileConfig.ALTEZZA_CASELLA_DP)
            ) {
                TestoPixelNitido(
                    text = "$slot",
                    color = Color(PixelPalette.CONTORNO),
                    targetFontSizeSp = UiFontSizes.materiaRiga,
                    fontWeight = FontWeight.Bold
                )
            }
            CasellaOrario(
                modifier = Modifier
                    .weight(1f)
                    .height(OrarioStileConfig.ALTEZZA_CASELLA_DP),
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = OrarioStileConfig.PADDING_ORIZZONTALE_MATERIA_DP),
                    contentAlignment = Alignment.CenterStart
                ) {
                    TestoPixelNitido(
                        text = materia,
                        color = Color(PixelPalette.CONTORNO),
                        targetFontSizeSp = UiFontSizes.materiaRiga,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    } else {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .height(38.dp)
                .background(Color(PixelPalette.PANNELLO))
                .border(2.dp, Color(PixelPalette.CONTORNO)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(44.dp)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$slot",
                    fontFamily = PixelFont.famiglia,
                    fontWeight = FontWeight.Bold,
                    fontSize = UiFontSizes.inputLogin.sp,
                    color = Color(PixelPalette.ACCENTO)
                )
            }
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .fillMaxHeight()
                    .background(Color(PixelPalette.CONTORNO))
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = materia,
                    fontFamily = PixelFont.famiglia,
                    fontSize = UiFontSizes.materiaRiga.sp,
                    color = Color(PixelPalette.TESTO),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
