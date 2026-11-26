package it.sparetimedevlabs.myschooldiary.design

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Card in stile pixel art retrò per i compiti e i pannelli informativi.
 * Supporta lo stato di rilievo (idle) e premuto/selezionato (completato), con angoli e lati
 * arrotondati/bombati, costa inferiore 3D (bevel), ombra netta e variante Shiba Inu con angoli bianchi.
 */
@Composable
fun RetroCard(
    modifier: Modifier = Modifier,
    premuto: Boolean = false,
    onClick: (() -> Unit)? = null,
    selezionato: Boolean = premuto,
    coloreSuperficie: Int = PixelPalette.PULSANTE_PANNELLO_CHIARO,
    coloreBevel: Int = PixelPalette.risolviColoreBevel(coloreSuperficie),
    coloreChiaro: Int? = null,
    coloreOmbra: Int = PixelPalette.OMBRA_GRIGIA,
    coloreContorno: Int = PixelPalette.CONTORNO,
    ombraMax: Float = StileDiarioCorrente.stile.profonditaOmbraDp,
    notchSize: Dp = StileDiarioCorrente.stile.dimensioneNotchDp.dp,
    borderWidth: Dp = StileDiarioCorrente.stile.spessoreBordoDp.dp,
    bevelHeight: Dp = StileDiarioCorrente.stile.altezzaBevelDp.dp,
    contenuto: @Composable () -> Unit
) {
    val stileShiba = StileDiarioCorrente.stile.usaCoccarda100
    val abilitaAbbassamento = !stileShiba && premuto

    val lift by animateFloatAsState(
        targetValue = if (abilitaAbbassamento) 0f else 1f,
        animationSpec = tween(120, easing = FastOutSlowInEasing),
        label = "retro_card_lift"
    )

    val superficieEffettiva = if (stileShiba && selezionato) {
        TemaShibaInu.COLORE_CARD_SELEZIONATA
    } else {
        coloreSuperficie
    }
    val bevelEffettivo = if (stileShiba && selezionato) {
        TemaShibaInu.COLORE_CARD_SELEZIONATA_BEVEL
    } else {
        coloreBevel
    }
    val contornoEffettivo = if (stileShiba) {
        if (selezionato) TemaShibaInu.COLORE_BORDO_SCURO_SHIBA else TemaShibaInu.COLORE_BORDO_CARD_NORMALE
    } else {
        coloreContorno
    }
    val spessoreBordoEffettivo = if (stileShiba && selezionato) 3.5.dp else borderWidth

    val effettivoColoreChiaro = coloreChiaro ?: PixelPalette.risolviColoreChiaro(superficieEffettiva)
    val offsetX = (ombraMax * (1f - lift)).dp
    val offsetY = (ombraMax * (1f - lift)).dp
    val bevelAttuale = (1f + (bevelHeight.value - 1f) * lift).dp

    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick
        )
    } else Modifier

    Box(
        modifier = modifier
            .background(
                color = Color(superficieEffettiva),
                shape = PixelShape(notchSize, ombraMax.dp, ombraMax.dp)
            )
            .drawBehind {
                if (stileShiba) {
                    val shadowPx = ombraMax.dp.toPx()
                    val baseW = maxOf(0f, size.width - shadowPx)
                    val baseH = maxOf(0f, size.height - shadowPx)
                    val u = calcolaNotchSicuro(baseW, baseH, notchSize.toPx()).coerceAtLeast(1f)
                    val u2 = u * 2f
                    val u3 = u * 3f

                    if (!selezionato) {
                        val ombraOliva = Color(TemaShibaInu.COLORE_CARD_OMBRA_OLIVA)
                        val cuscinettoBiscotto = Color(TemaShibaInu.COLORE_CARD_CUSCINETTO_BISCOTTO)
                        val luceTop = Color(TemaShibaInu.COLORE_CARD_LUCE_TOP)
                        val corpoCrema = Color(superficieEffettiva)

                        // 1. Ombra morbida verde oliva sotto la card (con 1 pixel 1u sugli angoli bassi)
                        drawRect(ombraOliva, Offset(u2, baseH), Size(maxOf(0f, baseW - u2 * 2f), u))
                        drawRect(ombraOliva, Offset(u, baseH - u), Size(u, u))
                        drawRect(ombraOliva, Offset(baseW - u2, baseH - u), Size(u, u))

                        // 2. Corpo interno crema (righe da y=u a baseH-u2)
                        drawRect(corpoCrema, Offset(u2, u), Size(maxOf(0f, baseW - u2 * 2f), u))
                        drawRect(corpoCrema, Offset(u, u2), Size(maxOf(0f, baseW - u * 2f), maxOf(0f, baseH - u2 * 2f)))

                        // 3. Luce superiore crema chiaro (riga 0 + 1 pixel 1u negli angoli alti a (u, u) e (baseW-2u, u), come in shiba_dettaglio_angoli.jpeg)
                        drawRect(luceTop, Offset(u2, 0f), Size(maxOf(0f, baseW - u2 * 2f), u))
                        drawRect(luceTop, Offset(u, u), Size(u, u))
                        drawRect(luceTop, Offset(baseW - u2, u), Size(u, u))

                        // 4. Bordo laterale e inferiore biscotto caldo (1u sui lati da y=2u a baseH-2u, e smusso a 2 gradini sul fondo)
                        drawRect(cuscinettoBiscotto, Offset(0f, u2), Size(u, maxOf(0f, baseH - u2 * 2f)))
                        drawRect(cuscinettoBiscotto, Offset(baseW - u, u2), Size(u, maxOf(0f, baseH - u2 * 2f)))
                        drawRect(cuscinettoBiscotto, Offset(u, baseH - u2), Size(maxOf(0f, baseW - u * 2f), u))
                        drawRect(cuscinettoBiscotto, Offset(u2, baseH - u), Size(maxOf(0f, baseW - u2 * 2f), u))
                    } else {
                        val cardPath = creaPercorsoScalettato(0f, 0f, baseW, baseH, u)
                        // 1. Contorno esterno marrone cioccolato scuro (angoli a 2 gradini 1u+1u)
                        drawPath(cardPath, color = Color(TemaShibaInu.COLORE_BORDO_SCURO_SHIBA))

                        // 2. Anello interno incassato caramello (#B38561) su tutti e 4 i lati
                        val borderPx = u * 1.35f
                        val ringPath = creaPercorsoScalettato(
                            left = borderPx,
                            top = borderPx,
                            right = maxOf(borderPx + 1f, baseW - borderPx),
                            bottom = maxOf(borderPx + 1f, baseH - borderPx),
                            notch = u
                        )
                        drawPath(ringPath, color = Color(TemaShibaInu.COLORE_CARD_SELEZIONATA_ANELLO_CARAMELLO))

                        // 3. Corpo centrale biscotto (#D6B085)
                        val innerInset = u * 2.4f
                        val bodyPath = creaPercorsoScalettato(
                            left = innerInset,
                            top = innerInset,
                            right = maxOf(innerInset + 1f, baseW - innerInset),
                            bottom = maxOf(innerInset + 1f, baseH - innerInset),
                            notch = u * 0.5f
                        )
                        drawPath(bodyPath, color = Color(superficieEffettiva))

                        // 4. Fascia luminosa interna inferiore (#DFBD90) sopra l'anello caramello
                        drawRect(
                            color = Color(TemaShibaInu.COLORE_CARD_SELEZIONATA_FASCIA_LUCE),
                            topLeft = Offset(innerInset + u * 0.5f, maxOf(innerInset, baseH - innerInset - u)),
                            size = Size(maxOf(0f, baseW - (innerInset + u * 0.5f) * 2f), u)
                        )

                        // 5. Tacche bianche agli angoli a 2 gradini (1u + 1u)
                        val white = Color.White

                        // Angolo alto-sinistra
                        drawRect(white, Offset(0f, u2), Size(u, u))
                        drawRect(white, Offset(u, u), Size(u, u))
                        drawRect(white, Offset(u2, 0f), Size(u, u))

                        // Angolo alto-destra
                        drawRect(white, Offset(baseW - u3, 0f), Size(u, u))
                        drawRect(white, Offset(baseW - u2, u), Size(u, u))
                        drawRect(white, Offset(baseW - u, u2), Size(u, u))

                        // Angolo basso-sinistra
                        drawRect(white, Offset(0f, baseH - u3), Size(u, u))
                        drawRect(white, Offset(u, baseH - u2), Size(u, u))
                        drawRect(white, Offset(u2, baseH - u), Size(u, u))

                        // Angolo basso-destra
                        drawRect(white, Offset(baseW - u3, baseH - u), Size(u, u))
                        drawRect(white, Offset(baseW - u2, baseH - u2), Size(u, u))
                        drawRect(white, Offset(baseW - u, baseH - u3), Size(u, u))
                    }
                } else {
                    disegnaPixelBox(
                        coloreSuperficie = Color(superficieEffettiva),
                        coloreBevel = Color(bevelEffettivo),
                        coloreContorno = Color(contornoEffettivo),
                        coloreOmbra = Color(coloreOmbra),
                        coloreChiaro = Color(effettivoColoreChiaro),
                        spessoreBordo = spessoreBordoEffettivo.toPx(),
                        notch = notchSize.toPx(),
                        altezzaBevel = bevelAttuale.toPx(),
                        altezzaOmbra = ombraMax.dp.toPx(),
                        larghezzaOmbra = ombraMax.dp.toPx(),
                        offsetX = offsetX.toPx(),
                        offsetY = offsetY.toPx()
                    )
                }
            }
            .then(clickModifier)
            .padding(bottom = ombraMax.dp, end = ombraMax.dp),
        contentAlignment = Alignment.TopStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    translationX = offsetX.toPx()
                    translationY = offsetY.toPx()
                }
        ) {
            contenuto()
        }
    }
}
