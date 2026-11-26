package it.sparetimedevlabs.myschooldiary.design

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import myschooldiary.shared.generated.resources.Res
import myschooldiary.shared.generated.resources.m5x7
import myschooldiary.shared.generated.resources.monogram
import myschooldiary.shared.generated.resources.pixelify_sans
import org.jetbrains.compose.resources.Font
import kotlin.math.roundToInt

/**
 * Snapping di una dimensione in pixel a un multiplo di 16px
 * (dimensione nativa del font bitmap pixel art).
 */
fun calcolaDimensioneSnappata(targetPx: Float): Float {
    return maxOf(1, (targetPx / 16f).roundToInt()) * 16f
}

object PixelFont {
    const val DIMENSIONE_NATIVA_PX = 16f

    var famigliaRetro: FontFamily = FontFamily.Default
    var famigliaShiba: FontFamily = FontFamily.Default
    var famiglia: FontFamily = FontFamily.Default

    @Composable
    fun rememberFamigliaRetro(): FontFamily {
        return FontFamily(
            Font(Res.font.pixelify_sans, FontWeight.Normal),
            Font(Res.font.pixelify_sans, FontWeight.Bold)
        )
    }

    @Composable
    fun rememberFamigliaShiba(): FontFamily {
        return FontFamily(
            Font(Res.font.m5x7, FontWeight.Normal),
            Font(Res.font.monogram, FontWeight.Bold)
        )
    }

    fun calcolaDimensioneMultiploNativo(
        targetPx: Float,
        basePx: Float = DIMENSIONE_NATIVA_PX
    ): Float {
        if (basePx <= 0f) return targetPx
        return calcolaDimensioneSnappata(targetPx)
    }
}
