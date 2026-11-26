package it.sparetimedevlabs.myschooldiary.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextLayoutResult
import org.jetbrains.skia.Font
import org.jetbrains.skia.FontEdging
import org.jetbrains.skia.FontHinting
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Typeface
import kotlin.math.roundToInt

internal actual fun DrawScope.drawCrispBitmapLines(
    text: String,
    risultato: TextLayoutResult,
    color: Color,
    exactFontSizePx: Float,
    typeface: Any?
) {
    val skiaTypeface = typeface as? Typeface
    val font = Font(skiaTypeface, exactFontSizePx).apply {
        edging = FontEdging.ALIAS
        hinting = FontHinting.NONE
        isSubpixel = false
    }
    val paint = Paint().apply {
        this.color = color.toArgb()
    }
    val nativeCanvas = drawContext.canvas.nativeCanvas
    for (riga in 0 until risultato.lineCount) {
        var testoRiga = text
            .substring(risultato.getLineStart(riga), risultato.getLineEnd(riga, visibleEnd = true))
            .trimEnd()
        if (risultato.isLineEllipsized(riga)) testoRiga += "..."
        val x = risultato.getLineLeft(riga).roundToInt().toFloat()
        val y = risultato.getLineBaseline(riga).roundToInt().toFloat()
        nativeCanvas.drawString(testoRiga, x, y, font, paint)
    }
}

internal actual val DISEGNO_NITIDO_SUPPORTATO: Boolean = false
