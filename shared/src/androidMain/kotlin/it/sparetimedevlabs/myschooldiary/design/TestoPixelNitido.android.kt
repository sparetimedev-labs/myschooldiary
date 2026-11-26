package it.sparetimedevlabs.myschooldiary.design

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextLayoutResult
import kotlin.math.roundToInt

internal actual fun DrawScope.drawCrispBitmapLines(
    text: String,
    risultato: TextLayoutResult,
    color: Color,
    exactFontSizePx: Float,
    typeface: Any?
) {
    val androidTypeface = typeface as? Typeface
    val paint = Paint().apply {
        isAntiAlias = false
        isSubpixelText = false
        isLinearText = false
        isFilterBitmap = false
        hinting = Paint.HINTING_OFF
        this.typeface = androidTypeface
        this.textSize = exactFontSizePx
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
        nativeCanvas.drawText(testoRiga, x, y, paint)
    }
}

internal actual val DISEGNO_NITIDO_SUPPORTATO: Boolean = true
