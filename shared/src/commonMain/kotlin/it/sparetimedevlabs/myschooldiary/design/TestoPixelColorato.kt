package it.sparetimedevlabs.myschooldiary.design

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class StrategiaRenderingTestoColorato {
    DUAL_TEXT_SHADOW,
    GLYPH_PATH
}

/**
 * Funzione pura per selezionare la strategia di rendering in base all'alto contrasto di sistema.
 */
fun selezionaStrategiaRendering(highContrastEnabled: Boolean): StrategiaRenderingTestoColorato {
    return if (highContrastEnabled) {
        StrategiaRenderingTestoColorato.GLYPH_PATH
    } else {
        StrategiaRenderingTestoColorato.DUAL_TEXT_SHADOW
    }
}

/**
 * Osserva se a livello di sistema operativo è attiva l'opzione "Testo ad alto contrasto".
 */
@Composable
expect fun rememberHighContrastTextEnabled(): Boolean

/**
 * Testo pixel colorato con ombra rigida opzionale, che mantiene il proprio [colore] anche con
 * "Testo ad alto contrasto" attivo.
 *
 * - Normalmente: due [Text] sovrapposti (ombra offset + testo).
 * - Con alto contrasto: il layout resta quello di un [Text] trasparente (nessun glifo disegnato,
 *   quindi HWUI non altera il colore dei glifi) e i glifi vengono disegnati come [Path]
 *   tramite `Paint.getTextPath`, percorso che HWUI non altera.
 */
@Composable
fun TestoPixelColorato(
    text: String,
    colore: Color,
    style: TextStyle,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    coloreOmbra: Color = Color(PixelPalette.CONTORNO),
    offsetOmbra: Dp = 1.5.dp
) {
    val altoContrasto = rememberHighContrastTextEnabled()
    val strategia = selezionaStrategiaRendering(altoContrasto)

    when (strategia) {
        StrategiaRenderingTestoColorato.DUAL_TEXT_SHADOW -> {
            Box(modifier = modifier) {
                Text(
                    text = text,
                    maxLines = maxLines,
                    overflow = overflow,
                    style = style.copy(color = coloreOmbra),
                    modifier = Modifier
                        .offset(x = offsetOmbra, y = offsetOmbra)
                        .clearAndSetSemantics { }
                )
                Text(
                    text = text,
                    maxLines = maxLines,
                    overflow = overflow,
                    style = style.copy(color = colore.copy(alpha = 0.99f))
                )
            }
        }
        StrategiaRenderingTestoColorato.GLYPH_PATH -> {
            TestoPixelColoratoGlyphPath(
                text = text,
                colore = colore,
                style = style,
                modifier = modifier,
                maxLines = maxLines,
                overflow = overflow,
                coloreOmbra = coloreOmbra,
                offsetOmbra = offsetOmbra
            )
        }
    }
}

@Composable
internal expect fun TestoPixelColoratoGlyphPath(
    text: String,
    colore: Color,
    style: TextStyle,
    modifier: Modifier,
    maxLines: Int,
    overflow: TextOverflow,
    coloreOmbra: Color,
    offsetOmbra: Dp
)
