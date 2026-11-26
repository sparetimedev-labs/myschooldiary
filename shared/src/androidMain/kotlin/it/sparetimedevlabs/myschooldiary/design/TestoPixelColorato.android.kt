package it.sparetimedevlabs.myschooldiary.design

import android.database.ContentObserver
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp

private const val CHIAVE_ALTO_CONTRASTO = "high_text_contrast_enabled"

private fun leggiAltoContrastoTesto(context: android.content.Context): Boolean =
    Settings.Secure.getInt(context.contentResolver, CHIAVE_ALTO_CONTRASTO, 0) == 1

@Composable
actual fun rememberHighContrastTextEnabled(): Boolean {
    val context = LocalContext.current
    var attivo by remember { mutableStateOf(leggiAltoContrastoTesto(context)) }
    DisposableEffect(context) {
        val osservatore = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                attivo = leggiAltoContrastoTesto(context)
            }
        }
        context.contentResolver.registerContentObserver(
            Settings.Secure.getUriFor(CHIAVE_ALTO_CONTRASTO), false, osservatore
        )
        attivo = leggiAltoContrastoTesto(context)
        onDispose { context.contentResolver.unregisterContentObserver(osservatore) }
    }
    return attivo
}

@Composable
internal actual fun TestoPixelColoratoGlyphPath(
    text: String,
    colore: Color,
    style: TextStyle,
    modifier: Modifier,
    maxLines: Int,
    overflow: TextOverflow,
    coloreOmbra: Color,
    offsetOmbra: Dp
) {
    val resolver = LocalFontFamilyResolver.current
    val typeface = remember(resolver, style.fontFamily, style.fontWeight, style.fontStyle) {
        resolver.resolve(
            fontFamily = style.fontFamily,
            fontWeight = style.fontWeight ?: FontWeight.Normal,
            fontStyle = style.fontStyle ?: FontStyle.Normal,
            fontSynthesis = style.fontSynthesis ?: FontSynthesis.All
        ).value as Typeface
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }

    Text(
        text = text,
        maxLines = maxLines,
        overflow = overflow,
        style = style.copy(color = Color.Transparent),
        onTextLayout = { layout = it },
        modifier = modifier.drawWithContent {
            val risultato = layout ?: return@drawWithContent
            val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                this.typeface = typeface
                textSize = style.fontSize.toPx()
            }
            val offset = offsetOmbra.toPx()
            val path = android.graphics.Path()
            for (riga in 0 until risultato.lineCount) {
                var testoRiga = text
                    .substring(risultato.getLineStart(riga), risultato.getLineEnd(riga, visibleEnd = true))
                    .trimEnd()
                if (risultato.isLineEllipsized(riga)) testoRiga += "…"
                path.reset()
                paint.getTextPath(
                    testoRiga, 0, testoRiga.length,
                    risultato.getLineLeft(riga), risultato.getLineBaseline(riga), path
                )
                val composePath = path.asComposePath()
                translate(offset, offset) { drawPath(composePath, coloreOmbra) }
                drawPath(composePath, colore)
            }
        }
    )
}
