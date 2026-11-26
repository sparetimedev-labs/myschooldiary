package it.sparetimedevlabs.myschooldiary.design

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

@Composable
fun TestoPixelNitido(
    text: String,
    color: Color,
    targetFontSizeSp: Int,
    modifier: Modifier = Modifier,
    fontFamily: FontFamily? = null,
    fontWeight: FontWeight = FontWeight.Normal,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    lineHeightMultiplier: Float = 1.05f
) {
    val density = LocalDensity.current
    val exactFontSizePx = with(density) {
        calcolaDimensioneSnappata(targetFontSizeSp.sp.toPx())
    }
    val exactFontSizeSp = with(density) { exactFontSizePx.toSp() }
    val exactLineHeightSp = with(density) { (exactFontSizePx * lineHeightMultiplier).roundToInt().toFloat().toSp() }

    val resolvedFontFamily = fontFamily ?: PixelFont.famiglia

    val resolver = LocalFontFamilyResolver.current
    val typeface = remember(resolver, resolvedFontFamily, fontWeight) {
        resolver.resolve(
            fontFamily = resolvedFontFamily,
            fontWeight = fontWeight,
            fontStyle = FontStyle.Normal,
            fontSynthesis = FontSynthesis.None
        ).value
    }

    var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    if (!DISEGNO_NITIDO_SUPPORTATO) {
        Text(
            text = text,
            maxLines = maxLines,
            overflow = overflow,
            style = TextStyle(
                fontFamily = resolvedFontFamily,
                fontWeight = fontWeight,
                fontSize = exactFontSizeSp,
                lineHeight = exactLineHeightSp,
                color = color
            ),
            modifier = modifier
        )
        return
    }

    Text(
        text = text,
        maxLines = maxLines,
        overflow = overflow,
        style = TextStyle(
            fontFamily = resolvedFontFamily,
            fontWeight = fontWeight,
            fontSize = exactFontSizeSp,
            lineHeight = exactLineHeightSp,
            color = Color.Transparent
        ),
        onTextLayout = { layoutResult = it },
        modifier = modifier.drawWithContent {
            val risultato = layoutResult ?: return@drawWithContent
            drawCrispBitmapLines(
                text = text,
                risultato = risultato,
                color = color,
                exactFontSizePx = exactFontSizePx,
                typeface = typeface
            )
        }
    )
}

internal expect fun DrawScope.drawCrispBitmapLines(
    text: String,
    risultato: TextLayoutResult,
    color: Color,
    exactFontSizePx: Float,
    typeface: Any?
)

/** Indica se la piattaforma supporta il disegno diretto dei glifi bitmap (Android sì, iOS usa Text standard). */
internal expect val DISEGNO_NITIDO_SUPPORTATO: Boolean
