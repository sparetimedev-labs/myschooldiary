package it.sparetimedevlabs.myschooldiary.design

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp

@Composable
actual fun rememberHighContrastTextEnabled(): Boolean = false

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
    // Non invocato su iOS in quanto rememberHighContrastTextEnabled() restituisce sempre false.
    // L'implementazione di fallback standard è gestita a livello comune da DUAL_TEXT_SHADOW.
}
