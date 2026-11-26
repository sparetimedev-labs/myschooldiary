package it.sparetimedevlabs.myschooldiary.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun MateriaChip(
    sprite: PixelSprite?,
    nome: String,
    colore: Int,
    premuto: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    dimensione: Dp = 16.dp,
    mostraTimbro: Boolean = true,
    coloreBordo: Color? = Color(PixelPalette.BORDO_QUADRATINO_MATERIA),
    coloreGlifo: Color? = null
) {
    val chipColore = if (premuto) PixelPalette.GRIGIO_FATTO else colore
    val glifoColore = if (premuto) Color(PixelPalette.TESTO) else (coloreGlifo ?: Color(PixelPalette.INCHIOSTRO))
    val clickModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    PixelToggle(
        premuto = premuto,
        colore = chipColore,
        modifier = modifier
            .then(clickModifier)
            .size(dimensione)
            .semantics { contentDescription = nome },
        contenuto = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (coloreBordo != null) Modifier.border(1.dp, coloreBordo) else Modifier
                    )
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (sprite != null && sprite.larghezza > 0 && sprite.altezza > 0) {
                        val geom = sprite.geometriaIn(size.width, size.height)
                        sprite.disegna(this, geom.offsetX, geom.offsetY, geom.scala) { _ -> glifoColore }
                    }
                }
                if (premuto && mostraTimbro) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                rotationZ = 14f
                                alpha = 1f
                                compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                            },
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Text(
                            text = "FATTO",
                            fontFamily = PixelFont.famiglia,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(PixelPalette.CONTORNO),
                            modifier = Modifier
                                .offset(x = 1.dp, y = 1.dp)
                                .clearAndSetSemantics { }
                        )
                        Text(
                            text = "FATTO",
                            fontFamily = PixelFont.famiglia,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(PixelPalette.SUCCESSO).copy(alpha = 0.99f)
                        )
                    }
                }
            }
        }
    )
}
