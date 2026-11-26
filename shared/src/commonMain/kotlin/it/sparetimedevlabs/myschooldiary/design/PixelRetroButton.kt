package it.sparetimedevlabs.myschooldiary.design

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PixelRetroButton(
    attivo: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colore: Int = PixelPalette.PULSANTE_PANNELLO_CHIARO,
    coloreBevel: Int? = null,
    coloreChiaro: Int? = null,
    coloreOmbra: Int = PixelPalette.OMBRA_GRIGIA,
    coloreContorno: Int = PixelPalette.CONTORNO,
    ombraMax: Float = StileDiarioCorrente.stile.profonditaOmbraDp,
    notchSize: Dp = StileDiarioCorrente.stile.dimensioneNotchDp.dp,
    borderWidth: Dp = StileDiarioCorrente.stile.spessoreBordoDp.dp,
    bevelHeight: Dp = StileDiarioCorrente.stile.altezzaBevelDp.dp,
    enabled: Boolean = true,
    contenuto: @Composable () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var premutoMomentaneo by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val premutoEffettivo = (attivo || isPressed || premutoMomentaneo) && enabled

    val lift by animateFloatAsState(
        targetValue = if (premutoEffettivo) 0f else 1f,
        animationSpec = tween(durationMillis = 100, easing = FastOutSlowInEasing),
        label = "pixel_retro_button_lift"
    )

    val usaPulsanteShiba = StileDiarioCorrente.stile.usaFooterIncorniciato && colore != TemaShibaInu.COLORE_PULSANTE_ICONA_CREMA
    val usaVerde = colore == TemaShibaInu.COLORE_PULSANTE_VERDE || colore == PixelPalette.ACCENTO

    val coloreFondoEffettivo = if (usaPulsanteShiba) {
        if (usaVerde) TemaShibaInu.COLORE_PULSANTE_VERDE else if (colore == PixelPalette.PULSANTE_PANNELLO_CHIARO) TemaShibaInu.COLORE_PULSANTE_NEUTRO else colore
    } else {
        colore
    }

    val effettivoColoreBevel = coloreBevel ?: run {
        if (usaPulsanteShiba) {
            if (usaVerde) TemaShibaInu.COLORE_PULSANTE_VERDE_BEVEL else TemaShibaInu.COLORE_PULSANTE_NEUTRO_BEVEL
        } else {
            PixelPalette.risolviColoreBevel(colore)
        }
    }

    val effettivoColoreChiaro = coloreChiaro ?: run {
        if (usaPulsanteShiba) {
            if (usaVerde) TemaShibaInu.COLORE_PULSANTE_VERDE_LUCE else TemaShibaInu.COLORE_PULSANTE_NEUTRO_LUCE
        } else {
            PixelPalette.risolviColoreChiaro(colore)
        }
    }

    val effettivoColoreContorno = if (usaPulsanteShiba && coloreContorno == PixelPalette.CONTORNO) {
        if (usaVerde) TemaShibaInu.COLORE_PULSANTE_VERDE_BORDO else TemaShibaInu.COLORE_PULSANTE_NEUTRO_BORDO
    } else {
        coloreContorno
    }

    val offsetX = (ombraMax * (1f - lift)).dp
    val offsetY = (ombraMax * (1f - lift)).dp
    val bevelAttuale = (1f + (bevelHeight.value - 1f) * lift).dp

    val paddingOmbraBottom = if (usaPulsanteShiba) 0.dp else ombraMax.dp
    val paddingOmbraEnd = if (usaPulsanteShiba) 0.dp else ombraMax.dp
    val shiftX = if (usaPulsanteShiba) 0.dp else offsetX
    val shiftY = if (usaPulsanteShiba) (notchSize * (1f - lift)) else offsetY
    val paddingContenutoBottom = if (usaPulsanteShiba) notchSize * 2 else 0.dp

    Box(
        modifier = modifier
            .semantics { selected = attivo }
            .drawBehind {
                if (usaPulsanteShiba) {
                    val abbassamentoShibaPx = notchSize.toPx() * (1f - lift)
                    disegnaPulsanteShiba(
                        coloreSuperficie = Color(coloreFondoEffettivo),
                        coloreBevel = Color(effettivoColoreBevel),
                        coloreChiaro = Color(effettivoColoreChiaro),
                        coloreContorno = Color(effettivoColoreContorno),
                        notch = notchSize.toPx(),
                        topOffsetY = abbassamentoShibaPx
                    )
                } else {
                    disegnaPixelBox(
                        coloreSuperficie = Color(coloreFondoEffettivo),
                        coloreBevel = Color(effettivoColoreBevel),
                        coloreContorno = Color(effettivoColoreContorno),
                        coloreOmbra = Color(coloreOmbra),
                        coloreChiaro = Color(effettivoColoreChiaro),
                        spessoreBordo = borderWidth.toPx(),
                        notch = notchSize.toPx(),
                        altezzaBevel = bevelAttuale.toPx(),
                        altezzaOmbra = ombraMax.dp.toPx(),
                        larghezzaOmbra = ombraMax.dp.toPx(),
                        offsetX = offsetX.toPx(),
                        offsetY = offsetY.toPx()
                    )
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = {
                    if (!attivo) {
                        coroutineScope.launch {
                            premutoMomentaneo = true
                            delay(120)
                            premutoMomentaneo = false
                        }
                    }
                    onClick()
                }
            )
            .padding(bottom = paddingOmbraBottom, end = paddingOmbraEnd),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer {
                    translationX = shiftX.toPx()
                    translationY = shiftY.toPx()
                }
                .padding(bottom = paddingContenutoBottom),
            contentAlignment = Alignment.Center
        ) {
            contenuto()
        }
    }
}

@Composable
fun PixelRetroButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colore: Int = PixelPalette.PULSANTE_PANNELLO_CHIARO,
    coloreBevel: Int? = null,
    coloreChiaro: Int? = null,
    coloreOmbra: Int = PixelPalette.OMBRA_GRIGIA,
    coloreContorno: Int = PixelPalette.CONTORNO,
    ombraMax: Float = StileDiarioCorrente.stile.profonditaOmbraDp,
    notchSize: Dp = StileDiarioCorrente.stile.dimensioneNotchDp.dp,
    borderWidth: Dp = StileDiarioCorrente.stile.spessoreBordoDp.dp,
    bevelHeight: Dp = StileDiarioCorrente.stile.altezzaBevelDp.dp,
    enabled: Boolean = true,
    contenuto: @Composable () -> Unit
) {
    PixelRetroButton(
        attivo = false,
        onClick = onClick,
        modifier = modifier,
        colore = colore,
        coloreBevel = coloreBevel,
        coloreChiaro = coloreChiaro,
        coloreOmbra = coloreOmbra,
        coloreContorno = coloreContorno,
        ombraMax = ombraMax,
        notchSize = notchSize,
        borderWidth = borderWidth,
        bevelHeight = bevelHeight,
        enabled = enabled,
        contenuto = contenuto
    )
}
