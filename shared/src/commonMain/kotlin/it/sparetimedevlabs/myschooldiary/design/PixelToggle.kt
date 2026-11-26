package it.sparetimedevlabs.myschooldiary.design

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

@Composable
fun PixelToggle(
    premuto: Boolean,
    modifier: Modifier = Modifier,
    colore: Int = PixelPalette.PANNELLO,
    contenuto: @Composable () -> Unit
) {
    val lift by animateFloatAsState(
        targetValue = if (premuto) 0f else 1f,
        animationSpec = tween(120, easing = FastOutSlowInEasing),
        label = "pixel_toggle_lift"
    )
    val ombra = 4f * lift
    val offsetY = 4f * (1f - lift)

    PixelPanel(
        colore = colore,
        ombra = ombra,
        modifier = modifier
            .graphicsLayer {
                translationY = offsetY
            },
        contenuto = contenuto
    )
}
