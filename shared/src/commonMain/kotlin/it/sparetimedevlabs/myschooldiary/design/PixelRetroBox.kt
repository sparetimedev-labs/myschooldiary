package it.sparetimedevlabs.myschooldiary.design

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp

/**
 * Calcola la dimensione del notch sicura per non superare i limiti della scatola.
 */
fun calcolaNotchSicuro(width: Float, height: Float, notch: Float): Float {
    if (width <= 0f || height <= 0f) return 0f
    return minOf(notch, width / 4f, height / 4f)
}

/**
 * Genera un Path con angoli scalettati a gradini ortogonali (pixel art, zero linee diagonali).
 * Se il notch è ampio (>= 2.5dp in pixel), utilizza un profilo circolare a 3 gradini (2-1-2)
 * per ottenere angoli e lati visivamente più arrotondati e bombati.
 */
fun creaPercorsoScalettato(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    notch: Float
): Path {
    val path = Path()
    val width = right - left
    val height = bottom - top
    if (width <= 0f || height <= 0f) return path

    val safeNotch = calcolaNotchSicuro(width, height, notch)
    if (safeNotch <= 0f) {
        path.addRect(androidx.compose.ui.geometry.Rect(left, top, right, bottom))
        return path
    }

    val n = safeNotch
    val n2 = safeNotch * 2f

    // Partenza dal bordo superiore, subito dopo il notch sinistro
    path.moveTo(left + n2, top)

    // Bordo superiore
    path.lineTo(right - n2, top)

    // Angolo in alto a destra: due gradini ortogonali
    path.lineTo(right - n2, top + n)
    path.lineTo(right - n, top + n)
    path.lineTo(right - n, top + n2)
    path.lineTo(right, top + n2)

    // Bordo destro
    path.lineTo(right, bottom - n2)

    // Angolo in basso a destra: due gradini ortogonali
    path.lineTo(right - n, bottom - n2)
    path.lineTo(right - n, bottom - n)
    path.lineTo(right - n2, bottom - n)
    path.lineTo(right - n2, bottom)

    // Bordo inferiore
    path.lineTo(left + n2, bottom)

    // Angolo in basso a sinistra: due gradini ortogonali
    path.lineTo(left + n2, bottom - n)
    path.lineTo(left + n, bottom - n)
    path.lineTo(left + n, bottom - n2)
    path.lineTo(left, bottom - n2)

    // Bordo sinistro
    path.lineTo(left, top + n2)

    // Angolo in alto a sinistra: due gradini ortogonali
    path.lineTo(left + n, top + n2)
    path.lineTo(left + n, top + n)
    path.lineTo(left + n2, top + n)

    path.close()
    return path
}

/**
 * Calcola i 28 vertici ortogonali di un percorso scalettato a 3 gradini (u, 2u, 3u).
 */
fun calcolaSegmentiScalettati3Gradini(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    notch: Float
): List<Pair<Float, Float>> {
    val w = right - left
    val h = bottom - top
    if (w <= 0f || h <= 0f) return emptyList()

    val safeNotch = calcolaNotchSicuro(w, h, notch)
    if (safeNotch <= 0f) {
        return listOf(
            Pair(left, top),
            Pair(right, top),
            Pair(right, bottom),
            Pair(left, bottom)
        )
    }

    val u = safeNotch
    val u2 = u * 2f
    val u3 = u * 3f

    val punti = mutableListOf<Pair<Float, Float>>()

    // Bordo superiore
    punti.add(Pair(left + u3, top))
    punti.add(Pair(right - u3, top))

    // Angolo in alto a destra: 3 gradini ortogonali
    punti.add(Pair(right - u3, top + u))
    punti.add(Pair(right - u2, top + u))
    punti.add(Pair(right - u2, top + u2))
    punti.add(Pair(right - u, top + u2))
    punti.add(Pair(right - u, top + u3))
    punti.add(Pair(right, top + u3))

    // Bordo destro
    punti.add(Pair(right, bottom - u3))

    // Angolo in basso a destra: 3 gradini ortogonali
    punti.add(Pair(right - u, bottom - u3))
    punti.add(Pair(right - u, bottom - u2))
    punti.add(Pair(right - u2, bottom - u2))
    punti.add(Pair(right - u2, bottom - u))
    punti.add(Pair(right - u3, bottom - u))
    punti.add(Pair(right - u3, bottom))

    // Bordo inferiore
    punti.add(Pair(left + u3, bottom))

    // Angolo in basso a sinistra: 3 gradini ortogonali
    punti.add(Pair(left + u3, bottom - u))
    punti.add(Pair(left + u2, bottom - u))
    punti.add(Pair(left + u2, bottom - u2))
    punti.add(Pair(left + u, bottom - u2))
    punti.add(Pair(left + u, bottom - u3))
    punti.add(Pair(left, bottom - u3))

    // Bordo sinistro
    punti.add(Pair(left, top + u3))

    // Angolo in alto a sinistra: 3 gradini ortogonali
    punti.add(Pair(left + u, top + u3))
    punti.add(Pair(left + u, top + u2))
    punti.add(Pair(left + u2, top + u2))
    punti.add(Pair(left + u2, top + u))
    punti.add(Pair(left + u3, top + u))

    return punti
}

/**
 * Genera un Path con angoli scalettati a 3 gradini ortogonali (u, 2u, 3u), fedele a pulsanti.png.
 */
fun creaPercorsoScalettato3Gradini(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    notch: Float
): Path {
    val path = Path()
    val punti = calcolaSegmentiScalettati3Gradini(left, top, right, bottom, notch)
    if (punti.isEmpty()) return path

    path.moveTo(punti[0].first, punti[0].second)
    for (i in 1 until punti.size) {
        path.lineTo(punti[i].first, punti[i].second)
    }
    path.close()
    return path
}

/**
 * Disegna la grafica del pulsante Shiba fedele a pulsanti.png (angoli a 3 gradini, zero ombra esterna,
 * parete bevel 3u inferiore e fascia di luce 1u alla base della superficie).
 */
fun DrawScope.disegnaPulsanteShiba(
    coloreSuperficie: Color,
    coloreBevel: Color,
    coloreChiaro: Color,
    coloreContorno: Color,
    notch: Float,
    topOffsetY: Float = 0f
) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return

    val u = calcolaNotchSicuro(w, h, notch).coerceAtLeast(1f)
    val u2 = u * 2f
    val u3 = u * 3f
    val u4 = u * 4f
    val u5 = u * 5f
    val u6 = u * 6f
    val topY = topOffsetY

    val perimetro3Gradini = creaPercorsoScalettato3Gradini(0f, 0f, w, h, u)

    // 1. Contorno esterno (riempie il path a 3 gradini)
    drawPath(perimetro3Gradini, color = coloreContorno)

    clipPath(perimetro3Gradini) {
        // 2. Parete 3D inferiore (coloreBevel, da h - 5u a h - u)
        drawRect(coloreBevel, Offset(u, h - u5), Size(maxOf(0f, w - u2), u3))
        drawRect(coloreBevel, Offset(u2, h - u4), Size(maxOf(0f, w - u4), u2))
        drawRect(coloreBevel, Offset(u3, h - u3), Size(maxOf(0f, w - u6), u2))

        // 3. Faccia superiore piatta (coloreSuperficie, senza highlight in alto o sui lati, da topY + u a h - 4u + topY)
        drawRect(coloreSuperficie, Offset(u3, topY + u), Size(maxOf(0f, w - u6), maxOf(0f, (h - u4) - u)))
        drawRect(coloreSuperficie, Offset(u2, topY + u2), Size(maxOf(0f, w - u4), maxOf(0f, (h - u4) - u2)))
        drawRect(coloreSuperficie, Offset(u, topY + u3), Size(maxOf(0f, w - u2), maxOf(0f, (h - u5) - u3)))

        // 4. Profilo luminoso inferiore della faccia superiore (coloreChiaro, spesso 1u con 2 gradini diagonali agli angoli bassi della faccia)
        drawRect(coloreChiaro, Offset(u, h - u6 + topY), Size(u, u))
        drawRect(coloreChiaro, Offset(w - u2, h - u6 + topY), Size(u, u))
        drawRect(coloreChiaro, Offset(u2, h - u5 + topY), Size(u, u))
        drawRect(coloreChiaro, Offset(w - u3, h - u5 + topY), Size(u, u))
        drawRect(coloreChiaro, Offset(u3, h - u4 + topY), Size(maxOf(0f, w - u6), u))

        // 5. Ripristino dei 4 pixel di bordo diagonali inferiori (coloreContorno)
        drawRect(coloreContorno, Offset(u, h - u3), Size(u, u))
        drawRect(coloreContorno, Offset(u2, h - u2), Size(u, u))
        drawRect(coloreContorno, Offset(w - u2, h - u3), Size(u, u))
        drawRect(coloreContorno, Offset(w - u3, h - u2), Size(u, u))
    }
}

/**
 * Disegna una scatola/tasto pixel art con angoli scalettati, bordo perimetrale,
 * ombra oltre il bordo (in basso e a destra), bordo interno più scuro
 * (in basso e sui fianchi) e bordo interno più chiaro (in alto e a sinistra).
 */
fun DrawScope.disegnaPixelBox(
    coloreSuperficie: Color,
    coloreBevel: Color,
    coloreContorno: Color = Color(PixelPalette.CONTORNO),
    coloreOmbra: Color = Color(PixelPalette.OMBRA_GRIGIA),
    coloreChiaro: Color? = null,
    spessoreBordo: Float = 2.dp.toPx(),
    notch: Float = 2.dp.toPx(),
    altezzaBevel: Float = 4.dp.toPx(),
    altezzaOmbra: Float = 4.dp.toPx(),
    larghezzaOmbra: Float = altezzaOmbra,
    offsetX: Float = 0f,
    offsetY: Float = 0f
) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return

    val baseW = w - larghezzaOmbra
    val baseH = h - altezzaOmbra
    if (baseW <= 0f || baseH <= 0f) return

    val xLeft = offsetX
    val xRight = offsetX + baseW
    val yTop = offsetY
    val yBottom = offsetY + baseH

    val safeNotch = minOf(notch, baseW / 4f, baseH / 4f)

    // 1. Ombra oltre il bordo (in basso e a destra)
    if (larghezzaOmbra > 0f || altezzaOmbra > 0f) {
        val shadowPath = creaPercorsoScalettato(
            left = larghezzaOmbra,
            top = altezzaOmbra,
            right = w,
            bottom = h,
            notch = safeNotch
        )
        drawPath(path = shadowPath, color = coloreOmbra)
    }

    // 2. Contorno esterno con angoli scalettati/arrotondati
    val outerPath = creaPercorsoScalettato(xLeft, yTop, xRight, yBottom, safeNotch)
    drawPath(path = outerPath, color = coloreContorno)

    // 3. Faccia interna (superficie principale)
    val innerNotch = maxOf(1f, safeNotch - spessoreBordo / 2f)
    val innerLeft = xLeft + spessoreBordo
    val innerTop = yTop + spessoreBordo
    val innerRight = xRight - spessoreBordo
    val innerBottom = yBottom - spessoreBordo
    val innerW = innerRight - innerLeft
    val innerH = innerBottom - innerTop

    if (innerW <= 0f || innerH <= 0f) return

    val innerPath = creaPercorsoScalettato(
        left = innerLeft,
        top = innerTop,
        right = innerRight,
        bottom = innerBottom,
        notch = innerNotch
    )
    drawPath(path = innerPath, color = coloreSuperficie)

    // 4. Bordi interni bombati: highlight chiaro e costa 3D (bevel) che segue il profilo arrotondato
    val effettivoColoreChiaro = coloreChiaro ?: run {
        val a = (coloreSuperficie.alpha * 255f + 0.5f).toInt().coerceIn(0, 255)
        val r = (coloreSuperficie.red * 255f + 0.5f).toInt().coerceIn(0, 255)
        val g = (coloreSuperficie.green * 255f + 0.5f).toInt().coerceIn(0, 255)
        val b = (coloreSuperficie.blue * 255f + 0.5f).toInt().coerceIn(0, 255)
        val argb = (a shl 24) or (r shl 16) or (g shl 8) or b
        Color(PixelPalette.risolviColoreChiaro(argb))
    }

    clipPath(innerPath) {
        val spessoreBevelNormale = spessoreBordo
        val topHeight = minOf(spessoreBevelNormale * 1.3f, innerH / 3f)
        val sideWidth = minOf(spessoreBevelNormale * 1.4f, innerW / 4f)
        val bottomHeight = minOf(altezzaBevel, innerH)

        // Bordo interno più chiaro: sopra e lato sinistro
        if (topHeight > 0f) {
            drawRect(
                color = effettivoColoreChiaro,
                topLeft = Offset(innerLeft, innerTop),
                size = Size(innerW, topHeight)
            )
        }
        if (sideWidth > 0f) {
            drawRect(
                color = effettivoColoreChiaro,
                topLeft = Offset(innerLeft, innerTop),
                size = Size(sideWidth, maxOf(0f, innerH - bottomHeight))
            )
        }

        // Bordo interno più scuro (bevel 3D): sotto e lato destro
        if (bottomHeight > 0f) {
            drawRect(
                color = coloreBevel,
                topLeft = Offset(innerLeft, innerBottom - bottomHeight),
                size = Size(innerW, bottomHeight)
            )
            // Linea di luce sopra il bevel inferiore (effetto bombato/pillowed come in pulsanti.png)
            if (safeNotch >= 6f && bottomHeight >= 3.dp.toPx()) {
                val hLuce = maxOf(1.5f, spessoreBordo * 0.75f)
                drawRect(
                    color = effettivoColoreChiaro,
                    topLeft = Offset(innerLeft + sideWidth, innerBottom - bottomHeight - hLuce),
                    size = Size(maxOf(0f, innerW - sideWidth * 2f), hLuce)
                )
            }
        }
        if (sideWidth > 0f) {
            drawRect(
                color = coloreBevel,
                topLeft = Offset(innerRight - sideWidth, innerTop + topHeight),
                size = Size(sideWidth, maxOf(0f, innerH - topHeight))
            )
        }

        // Raccordo morbido lungo l'anello interno per dare l'effetto di lati arrotondati
        if (safeNotch >= 6f) {
            drawPath(
                path = innerPath,
                color = coloreBevel.copy(alpha = 0.45f),
                style = Stroke(width = spessoreBordo * 1.2f)
            )
        }
    }
}
