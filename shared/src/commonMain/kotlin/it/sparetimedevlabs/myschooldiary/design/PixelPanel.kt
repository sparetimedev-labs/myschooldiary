package it.sparetimedevlabs.myschooldiary.design

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.unit.dp

@Composable
fun PixelPanel(
    modifier: Modifier = Modifier,
    colore: Int = PixelPalette.PANNELLO,
    ombra: Float = StileDiarioCorrente.stile.profonditaOmbraDp,
    contenuto: @Composable () -> Unit
) {
    val ombraDp = ombra.dp
    Box(
        modifier = modifier
            .drawBehind {
                val ombraPx = ombraDp.roundToPx()
                drawRect(
                    color = Color(colore),
                    topLeft = Offset.Zero,
                    size = Size(size.width, size.height - ombraPx),
                    style = Fill
                )
                if (ombra > 0f) {
                    drawRect(
                        color = Color(PixelPalette.CONTORNO),
                        topLeft = Offset(0f, size.height - ombraPx),
                        size = Size(size.width, ombraPx.toFloat()),
                        style = Fill
                    )
                }
            }
            .padding(bottom = ombraDp),
        contentAlignment = Alignment.TopStart
    ) {
        contenuto()
    }
}
