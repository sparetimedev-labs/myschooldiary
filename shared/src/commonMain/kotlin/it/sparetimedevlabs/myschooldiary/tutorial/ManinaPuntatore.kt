package it.sparetimedevlabs.myschooldiary.tutorial

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import it.sparetimedevlabs.myschooldiary.design.CatalogoSprite
import kotlin.math.roundToInt

/**
 * Componente pixel art che disegna una manina puntatore animata ([CatalogoSprite.SpriteManina]).
 *
 * Si sposta fluidamente verso il centro del [bersaglio] tramite un'animazione di circa 600ms.
 * Quando [clicca] diventa true, esegue un breve movimento verso il basso (click) di ~150ms totali.
 * Se [bersaglio] è nullo, non viene disegnato alcun elemento a schermo.
 */
@Composable
fun ManinaPuntatore(
    bersaglio: Rect?,
    clicca: Boolean,
    modifier: Modifier = Modifier,
    screenWidthPx: Float = 1080f
) {
    if (bersaglio == null) return

    val targetCenter = bersaglio.center
    val offsetAnimato by animateOffsetAsState(
        targetValue = targetCenter,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "manina_pos"
    )

    val density = LocalDensity.current
    val rotazioneTarget = remember(targetCenter.x, screenWidthPx) {
        calcolaRotazioneManina(targetCenter.x, screenWidthPx)
    }
    val rotazioneAnimata by animateFloatAsState(
        targetValue = rotazioneTarget,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "manina_rotazione"
    )

    val dimensioneManina = 40.dp
    val dimensioneManinaPx = with(density) { dimensioneManina.toPx() }
    val abbassamentoClickPx = with(density) { 6.dp.toPx() }
    val animazioneClick = remember { Animatable(0f) }

    LaunchedEffect(clicca) {
        if (clicca) {
            animazioneClick.animateTo(
                targetValue = abbassamentoClickPx,
                animationSpec = tween(durationMillis = 75, easing = FastOutSlowInEasing)
            )
            animazioneClick.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 75, easing = FastOutSlowInEasing)
            )
        } else {
            animazioneClick.snapTo(0f)
        }
    }

    Canvas(
        modifier = modifier
            .testTag("manina_puntatore")
            .offset {
                val pos = calcolaOffsetManina(
                    targetCenter = offsetAnimato,
                    dimensionePx = dimensioneManinaPx,
                    offsetClickPx = animazioneClick.value
                )
                IntOffset(
                    x = pos.x.roundToInt(),
                    y = pos.y.roundToInt()
                )
            }
            .size(dimensioneManina)
    ) {
        rotate(
            degrees = rotazioneAnimata,
            pivot = Offset(size.width / 2f, 0f)
        ) {
            val sprite = CatalogoSprite.SpriteManina
            val geom = sprite.geometriaIn(size.width, size.height)
            sprite.disegna(this, geom.offsetX, geom.offsetY, geom.scala) { c ->
                CatalogoSprite.coloreIcona(sprite, c)
            }
        }
    }
}

/**
 * Calcola l'angolo di rotazione (in gradi) della manina puntatore in base alla posizione orizzontale.
 */
fun calcolaRotazioneManina(
    targetCenterX: Float,
    screenWidthPx: Float,
    maxGradi: Float = 20f
): Float {
    if (screenWidthPx <= 0f) return 0f
    val centroSchermo = screenWidthPx / 2f
    val fattore = ((targetCenterX - centroSchermo) / centroSchermo).coerceIn(-1f, 1f)
    return fattore * maxGradi
}

/**
 * Calcola la posizione top-left dello sprite della manina rispetto al centro del bersaglio.
 */
fun calcolaOffsetManina(
    targetCenter: Offset,
    dimensionePx: Float,
    offsetClickPx: Float = 0f
): Offset {
    val ancoraggioX = dimensionePx / 2f
    return Offset(
        x = targetCenter.x - ancoraggioX,
        y = targetCenter.y + offsetClickPx
    )
}
