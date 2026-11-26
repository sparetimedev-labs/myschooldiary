package it.sparetimedevlabs.myschooldiary.design

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.sparetimedevlabs.myschooldiary.tutorial.tutorialTarget

/**
 * Metriche geometriche per il rendering del faldone/schedario retro con linguette integrate.
 */
data class FolderLayoutMetrics(
    val width: Float,
    val height: Float,
    val tabHeight: Float,
    val stripHeight: Float,
    val notch: Float,
    val shadowDepth: Float,
    val activeTab: DiarioTab,
    val tabInsetX: Float = 0f
) {
    val halfWidth: Float get() = if (width > 0f) width / 2f else 0f
    val tabStartX: Float get() = minOf(maxOf(0f, tabInsetX), width / 4f)
    val tabEndX: Float get() = maxOf(tabStartX, width - tabStartX)
    val tabCenterX: Float get() = halfWidth
}

/**
 * Geometria calcolata della scrollbar estetica laterale del faldone.
 */
data class FolderScrollbarGeometria(
    val trackLeft: Float,
    val trackTop: Float,
    val trackWidth: Float,
    val trackHeight: Float,
    val thumbTop: Float,
    val thumbHeight: Float
)

/**
 * Calcola le coordinate della scrollbar estetica nel montante destro del faldone.
 */
fun calcolaGeometriaScrollbarFolder(
    metrics: FolderLayoutMetrics,
    scrollProgress: Float,
    thumbFraction: Float = 0.28f,
    trackWidth: Float,
    paddingDestro: Float,
    paddingVerticale: Float
): FolderScrollbarGeometria {
    val bodyTop = metrics.tabHeight + metrics.stripHeight
    val trackLeft = maxOf(0f, metrics.width - paddingDestro - trackWidth)
    val trackTop = bodyTop + paddingVerticale
    val trackHeight = maxOf(1f, (metrics.height - bodyTop) - paddingVerticale * 2f)
    val clampedFraction = thumbFraction.coerceIn(0.12f, 1f)
    val thumbHeight = maxOf(trackWidth * 1.5f, trackHeight * clampedFraction).coerceAtMost(trackHeight)
    val clampedProgress = scrollProgress.coerceIn(0f, 1f)
    val escursione = maxOf(0f, trackHeight - thumbHeight)
    val thumbTop = trackTop + escursione * clampedProgress

    return FolderScrollbarGeometria(
        trackLeft = trackLeft,
        trackTop = trackTop,
        trackWidth = trackWidth,
        trackHeight = trackHeight,
        thumbTop = thumbTop,
        thumbHeight = thumbHeight
    )
}

/**
 * Calcola la sequenza di punti del poligono perimetrale del faldone (linguette + corpo).
 * Quando [FolderLayoutMetrics.tabInsetX] > 0 e l'altezza del tab è sufficiente,
 * i 4 angoli superiori delle linguette usano una scalettatura a 3 gradini (n, n2, n3 = n * 3f).
 */
fun calcolaSegmentiPerimetroFolder(metrics: FolderLayoutMetrics): List<Pair<Float, Float>> {
    val w = metrics.width
    val h = metrics.height
    if (w <= 0f || h <= 0f) return emptyList()

    val tabH = metrics.tabHeight
    val halfW = metrics.tabCenterX
    val tLeft = metrics.tabStartX
    val tRight = metrics.tabEndX
    val n = calcolaNotchSicuro(w, h, metrics.notch)
    val n2 = n * 2f
    val n3 = n * 3f

    val punti = mutableListOf<Pair<Float, Float>>()
    val usaTreGradini = tLeft >= n2 && tabH > n3 * 2f

    if (usaTreGradini) {
        // Raccordo diagonale a 2 gradini (1u + 1u) tra il fianco del box e il fianco del tab sinistro (tLeft = 3u)
        punti.add(Pair(0f, tabH + n2))
        punti.add(Pair(n, tabH + n2))
        punti.add(Pair(n, tabH + n))
        punti.add(Pair(n2, tabH + n))
        punti.add(Pair(n2, tabH))
        punti.add(Pair(tLeft, tabH))

        // Salita lato sinistro tab GIORNO e angolo alto-sinistra a 3 gradini (n, n2, n3)
        punti.add(Pair(tLeft, n3))
        punti.add(Pair(tLeft + n, n3))
        punti.add(Pair(tLeft + n, n2))
        punti.add(Pair(tLeft + n2, n2))
        punti.add(Pair(tLeft + n2, n))
        punti.add(Pair(tLeft + n3, n))
        punti.add(Pair(tLeft + n3, 0f))

        // Bordo superiore tab GIORNO
        punti.add(Pair(halfW - n3, 0f))

        // Angolo alto-destra tab GIORNO verso la gola centrale (3 gradini)
        punti.add(Pair(halfW - n3, n))
        punti.add(Pair(halfW - n2, n))
        punti.add(Pair(halfW - n2, n2))
        punti.add(Pair(halfW - n, n2))
        punti.add(Pair(halfW - n, n3))
        punti.add(Pair(halfW, n3))

        // Angolo alto-sinistra tab SETTIMANA risalendo dalla gola centrale (3 gradini)
        punti.add(Pair(halfW + n, n3))
        punti.add(Pair(halfW + n, n2))
        punti.add(Pair(halfW + n2, n2))
        punti.add(Pair(halfW + n2, n))
        punti.add(Pair(halfW + n3, n))
        punti.add(Pair(halfW + n3, 0f))

        // Bordo superiore tab SETTIMANA
        punti.add(Pair(tRight - n3, 0f))

        // Angolo alto-destra tab SETTIMANA (3 gradini)
        punti.add(Pair(tRight - n3, n))
        punti.add(Pair(tRight - n2, n))
        punti.add(Pair(tRight - n2, n2))
        punti.add(Pair(tRight - n, n2))
        punti.add(Pair(tRight - n, n3))
        punti.add(Pair(tRight, n3))
    } else {
        punti.add(Pair(0f, tabH))

        // Salita lato sinistro tab GIORNO e angolo alto-sinistra a 2 gradini (1u + 1u)
        punti.add(Pair(tLeft, n2))
        punti.add(Pair(tLeft + n, n2))
        punti.add(Pair(tLeft + n, n))
        punti.add(Pair(tLeft + n2, n))
        punti.add(Pair(tLeft + n2, 0f))

        // Bordo superiore tab GIORNO
        punti.add(Pair(halfW - n2, 0f))

        // Angolo alto-destra tab GIORNO verso la gola centrale (2 gradini)
        punti.add(Pair(halfW - n2, n))
        punti.add(Pair(halfW - n, n))
        punti.add(Pair(halfW - n, n2))
        punti.add(Pair(halfW, n2))

        // Angolo alto-sinistra tab SETTIMANA risalendo dalla gola centrale (2 gradini)
        punti.add(Pair(halfW + n, n2))
        punti.add(Pair(halfW + n, n))
        punti.add(Pair(halfW + n2, n))
        punti.add(Pair(halfW + n2, 0f))

        // Bordo superiore tab SETTIMANA
        punti.add(Pair(tRight - n2, 0f))

        // Angolo alto-destra tab SETTIMANA (2 gradini)
        punti.add(Pair(tRight - n2, n))
        punti.add(Pair(tRight - n, n))
        punti.add(Pair(tRight - n, n2))
        punti.add(Pair(tRight, n2))
    }

    if (tRight <= w - n2 && tabH > n3 * 2f) {
        // Raccordo diagonale a 2 gradini tra il fianco del tab destro (tRight = w - 3u) e il fianco destro del box
        punti.add(Pair(tRight, tabH))
        punti.add(Pair(w - n2, tabH))
        punti.add(Pair(w - n2, tabH + n))
        punti.add(Pair(w - n, tabH + n))
        punti.add(Pair(w - n, tabH + n2))
        punti.add(Pair(w, tabH + n2))
    } else {
        punti.add(Pair(w, n2))
    }

    // Bordo destro corpo
    punti.add(Pair(w, h - n2))

    // Angolo basso-destra (2 gradini)
    punti.add(Pair(w - n, h - n2))
    punti.add(Pair(w - n, h - n))
    punti.add(Pair(w - n2, h - n))
    punti.add(Pair(w - n2, h))

    // Bordo inferiore
    punti.add(Pair(n2, h))

    // Angolo basso-sinistra (2 gradini)
    punti.add(Pair(n2, h - n))
    punti.add(Pair(n, h - n))
    punti.add(Pair(n, h - n2))
    punti.add(Pair(0f, h - n2))

    return punti
}

/**
 * Crea il percorso del perimetro esterno dell'intero faldone (linguette + corpo).
 * Se [FolderLayoutMetrics.tabInsetX] > 0, i tab sono più stretti del box sottostante
 * e il box presenta spalle arrotondate a sinistra e a destra sotto i tab.
 */
fun creaPercorsoPerimetroFolder(metrics: FolderLayoutMetrics): Path {
    val path = Path()
    val punti = calcolaSegmentiPerimetroFolder(metrics)
    if (punti.isEmpty()) return path

    path.moveTo(punti[0].first, punti[0].second)
    for (i in 1 until punti.size) {
        path.lineTo(punti[i].first, punti[i].second)
    }
    path.close()
    return path
}

/**
 * Disegna la grafica del faldone a pixel art: ombra rigida, riempimenti colorati,
 * contorno bombato 3D fedele a shiba_dettaglio_angoli.jpeg, pozzo interno con tacca 1u e scrollbar estetica.
 */
fun DrawScope.disegnaFolderBox(
    metrics: FolderLayoutMetrics,
    spessoreBordo: Float = 2.dp.toPx(),
    mostraScrollbar: Boolean = false,
    scrollProgress: Float = 0f,
    scrollThumbFraction: Float = 0.28f
) {
    val perimetro = creaPercorsoPerimetroFolder(metrics)
    if (perimetro.isEmpty) return

    val w = metrics.width
    val h = metrics.height
    val halfW = metrics.tabCenterX
    val tLeft = metrics.tabStartX
    val tRight = metrics.tabEndX
    val tabH = metrics.tabHeight
    val stripH = metrics.stripHeight
    val contorno = if (mostraScrollbar) Color(TemaShibaInu.COLORE_FALDONE_BORDO_CARAMELLO) else Color(PixelPalette.CONTORNO)
    val gialloAttivo = Color(PixelPalette.TAB_ATTIVO_GIALLO)
    val grigioInattivo = Color(PixelPalette.TAB_INATTIVO_GRIGIO)
    val azzurroCorpo = Color(PixelPalette.BODY_FRAME_AZZURRO)
    val n = calcolaNotchSicuro(w, h, metrics.notch)
    val n2 = n * 2f

    // 1. Ombra rigida perimetrale proiettata in basso (e a destra)
    translate(left = if (mostraScrollbar) 0f else metrics.shadowDepth, top = metrics.shadowDepth) {
        drawPath(perimetro, color = if (mostraScrollbar) Color(TemaShibaInu.COLORE_FALDONE_OMBRA) else contorno)
    }

    if (mostraScrollbar) {
        val u = n.coerceAtLeast(1f)
        val u2 = u * 2f
        val u3 = u * 3f
        val u4 = u * 4f
        val u6 = u * 6f
        val bordoCaramello = Color(TemaShibaInu.COLORE_FALDONE_BORDO_CARAMELLO)
        val bordoTabScuro = Color(TemaShibaInu.COLORE_FALDONE_BORDO_TAB_SCURO)
        val bordoTopTabInattivo = Color(TemaShibaInu.COLORE_FALDONE_BORDO_TOP_TAB_INATTIVO)
        val gradinoAngoloTabInattivo = Color(TemaShibaInu.COLORE_FALDONE_GRADINO_ANGOLO_TAB_INATTIVO)
        val bordoBaseTabInattivo = Color(TemaShibaInu.COLORE_FALDONE_BORDO_BASE_TAB_INATTIVO)
        val luceCrema = Color(TemaShibaInu.COLORE_FALDONE_LUCE_CREMA)
        val luceTabInattivo = Color(TemaShibaInu.COLORE_FALDONE_LUCE_TAB_INATTIVO)
        val raccordoInternoTabInattivo = Color(TemaShibaInu.COLORE_FALDONE_RACCORDO_TAB_INATTIVO)
        val bevelBiscotto = Color(TemaShibaInu.COLORE_FALDONE_BEVEL_BISCOTTO)
        val tortoraInattivo = Color(PixelPalette.TAB_INATTIVO_GRIGIO)
        val beigeFaldone = Color(PixelPalette.TAB_ATTIVO_GIALLO)

        // Riempimento base con il colore del bordo caramello (per avere gradini pixel-art netti senza Stroke diagonali)
        drawPath(perimetro, color = bordoCaramello)

        clipPath(perimetro) {
            // Corpo interno beige del faldone sotto le tab (lascia 1u di bordo caramello sui 2 gradini delle spalle, fianchi e fondo)
            drawRect(beigeFaldone, Offset(u2, tabH + u), Size(maxOf(0f, w - u4), maxOf(0f, h - (tabH + u) - u)))
            drawRect(beigeFaldone, Offset(u, tabH + u2), Size(maxOf(0f, w - u2), maxOf(0f, h - (tabH + u2) - u2)))

            if (metrics.activeTab == DiarioTab.GIORNO) {
                // --- TAB ATTIVA: GIORNO (a sinistra, tra tLeft e halfW) ---
                drawRect(bordoTabScuro, Offset(tLeft + u3, 0f), Size(maxOf(0f, halfW - tLeft - u6), u))
                drawRect(bordoTabScuro, Offset(tLeft + u2, u), Size(u, u))
                drawRect(bordoTabScuro, Offset(tLeft + u, u2), Size(u, u))
                drawRect(bordoTabScuro, Offset(tLeft, u3), Size(u, maxOf(0f, tabH - u3)))
                drawRect(bordoTabScuro, Offset(halfW - u3, u), Size(u, u))
                drawRect(bordoTabScuro, Offset(halfW - u2, u2), Size(u, u))
                drawRect(bordoTabScuro, Offset(halfW - u, u3), Size(u, maxOf(0f, tabH - u4)))

                // Riempimento interno beige del tab GIORNO (sovrapposto verticalmente per evitare cuciture sub-pixel)
                drawRect(beigeFaldone, Offset(tLeft + u2, u2), Size(maxOf(0f, halfW - tLeft - u4), maxOf(0f, tabH)))
                drawRect(beigeFaldone, Offset(tLeft + u, u3), Size(maxOf(0f, halfW - tLeft - u2), maxOf(0f, tabH)))

                // Luce crema superiore, sinistra e destra (verso la gola) del tab GIORNO
                drawRect(luceCrema, Offset(tLeft + u3, u), Size(maxOf(0f, halfW - tLeft - u6), u))
                drawRect(luceCrema, Offset(tLeft + u2, u2), Size(u, u2))
                drawRect(luceCrema, Offset(tLeft + u, u3), Size(u, maxOf(0f, tabH - u3)))
                drawRect(luceCrema, Offset(halfW - u3, u2), Size(u, u2))
                drawRect(luceCrema, Offset(halfW - u2, u3), Size(u, maxOf(0f, tabH - u4)))

                // Gradini di luce crema sulla spalla sinistra (a (3u, tabH), (2u, tabH+u), (u, tabH+2u))
                drawRect(luceCrema, Offset(tLeft, tabH), Size(u, u))
                drawRect(luceCrema, Offset(u2, tabH + u), Size(u, u))
                drawRect(luceCrema, Offset(u, tabH + u2), Size(u, maxOf(0f, h - (tabH + u2) - u2)))

                // --- TAB INATTIVA: SETTIMANA (a destra, tra halfW e tRight) ---
                drawRect(bordoTopTabInattivo, Offset(halfW + u3, 0f), Size(maxOf(0f, tRight - halfW - u6), u))
                drawRect(gradinoAngoloTabInattivo, Offset(halfW + u2, u), Size(u, u))
                drawRect(gradinoAngoloTabInattivo, Offset(halfW + u, u2), Size(u, u))
                drawRect(gradinoAngoloTabInattivo, Offset(tRight - u3, u), Size(u, u))
                drawRect(gradinoAngoloTabInattivo, Offset(tRight - u2, u2), Size(u, u))
                drawRect(tortoraInattivo, Offset(halfW + u2, u2), Size(maxOf(0f, tRight - halfW - u4), maxOf(0f, tabH - u3)))
                drawRect(tortoraInattivo, Offset(halfW + u, u3), Size(maxOf(0f, tRight - halfW - u2), maxOf(0f, tabH - u4)))

                // Profilo di luce interna chiara (#E6D2B8, spesso 1u) su lato superiore e due fianchi verticali interni
                drawRect(luceTabInattivo, Offset(halfW + u3, u), Size(maxOf(0f, tRight - halfW - u6), u))
                drawRect(luceTabInattivo, Offset(halfW + u2, u2), Size(u, u))
                drawRect(raccordoInternoTabInattivo, Offset(halfW + u2, u3), Size(u, u))
                drawRect(luceTabInattivo, Offset(halfW + u, u3), Size(u, maxOf(0f, tabH - u4)))
                drawRect(luceTabInattivo, Offset(tRight - u3, u2), Size(u, u))
                drawRect(raccordoInternoTabInattivo, Offset(tRight - u3, u3), Size(u, u))
                drawRect(luceTabInattivo, Offset(tRight - u2, u3), Size(u, maxOf(0f, tabH - u4)))

                // Linea orizzontale caramello (1u) di chiusura alla base del tab inattivo (da halfW - u a tRight, a y = tabH - u)
                drawRect(bordoBaseTabInattivo, Offset(halfW - u, tabH - u), Size(maxOf(0f, tRight - (halfW - u)), u))

                // Riga orizzontale continua di luce crema (1u) a y = tabH (da halfW - u fino a tRight, lasciando il 1° gradino caramello a tRight..w-2u)
                drawRect(luceCrema, Offset(halfW - u, tabH), Size(maxOf(0f, tRight - (halfW - u)), u))

                // Gradini di luce crema sulla spalla destra (a (w-3u, tabH+u) e (w-2u, tabH+2u))
                drawRect(luceCrema, Offset(tRight, tabH + u), Size(u, u))
                drawRect(luceCrema, Offset(w - u2, tabH + u2), Size(u, u))
            } else {
                // --- TAB INATTIVA: GIORNO (a sinistra, tra tLeft e halfW) ---
                drawRect(bordoTopTabInattivo, Offset(tLeft + u3, 0f), Size(maxOf(0f, halfW - tLeft - u6), u))
                drawRect(gradinoAngoloTabInattivo, Offset(tLeft + u2, u), Size(u, u))
                drawRect(gradinoAngoloTabInattivo, Offset(tLeft + u, u2), Size(u, u))
                drawRect(gradinoAngoloTabInattivo, Offset(halfW - u3, u), Size(u, u))
                drawRect(gradinoAngoloTabInattivo, Offset(halfW - u2, u2), Size(u, u))
                drawRect(tortoraInattivo, Offset(tLeft + u2, u2), Size(maxOf(0f, halfW - tLeft - u4), maxOf(0f, tabH - u3)))
                drawRect(tortoraInattivo, Offset(tLeft + u, u3), Size(maxOf(0f, halfW - tLeft - u2), maxOf(0f, tabH - u4)))

                // Profilo di luce interna chiara (#E6D2B8, spesso 1u) su lato superiore e due fianchi verticali interni
                drawRect(luceTabInattivo, Offset(tLeft + u3, u), Size(maxOf(0f, halfW - tLeft - u6), u))
                drawRect(luceTabInattivo, Offset(tLeft + u2, u2), Size(u, u))
                drawRect(raccordoInternoTabInattivo, Offset(tLeft + u2, u3), Size(u, u))
                drawRect(luceTabInattivo, Offset(tLeft + u, u3), Size(u, maxOf(0f, tabH - u4)))
                drawRect(luceTabInattivo, Offset(halfW - u3, u2), Size(u, u))
                drawRect(raccordoInternoTabInattivo, Offset(halfW - u3, u3), Size(u, u))
                drawRect(luceTabInattivo, Offset(halfW - u2, u3), Size(u, maxOf(0f, tabH - u4)))

                // Linea orizzontale (1u) di chiusura alla base del tab inattivo (a y = tabH - u)
                drawRect(bordoBaseTabInattivo, Offset(tLeft, tabH - u), Size(maxOf(0f, halfW + u - tLeft), u))

                // Riga orizzontale continua di luce crema (1u) a y = tabH (da tLeft a halfW + u, lasciando il 1° gradino caramello a 2u..tLeft)
                drawRect(luceCrema, Offset(tLeft, tabH), Size(maxOf(0f, halfW + u - tLeft), u))

                // Gradini di luce crema sulla spalla sinistra
                drawRect(luceCrema, Offset(u2, tabH + u), Size(u, u))
                drawRect(luceCrema, Offset(u, tabH + u2), Size(u, maxOf(0f, h - (tabH + u2) - u2)))

                // --- TAB ATTIVA: SETTIMANA (a destra, tra halfW e tRight) ---
                drawRect(bordoTabScuro, Offset(halfW + u3, 0f), Size(maxOf(0f, tRight - halfW - u6), u))
                drawRect(bordoTabScuro, Offset(halfW + u2, u), Size(u, u))
                drawRect(bordoTabScuro, Offset(halfW + u, u2), Size(u, u))
                drawRect(bordoTabScuro, Offset(halfW, u3), Size(u, maxOf(0f, tabH - u4)))
                drawRect(bordoTabScuro, Offset(tRight - u3, u), Size(u, u))
                drawRect(bordoTabScuro, Offset(tRight - u2, u2), Size(u, u))
                drawRect(bordoTabScuro, Offset(tRight - u, u3), Size(u, maxOf(0f, tabH - u3)))

                // Riempimento interno beige del tab SETTIMANA (sovrapposto verticalmente per evitare cuciture sub-pixel)
                drawRect(beigeFaldone, Offset(halfW + u2, u2), Size(maxOf(0f, tRight - halfW - u4), maxOf(0f, tabH)))
                drawRect(beigeFaldone, Offset(halfW + u, u3), Size(maxOf(0f, tRight - halfW - u2), maxOf(0f, tabH)))

                // Luce crema superiore, sinistra e destra del tab SETTIMANA
                drawRect(luceCrema, Offset(halfW + u3, u), Size(maxOf(0f, tRight - halfW - u6), u))
                drawRect(luceCrema, Offset(halfW + u2, u2), Size(u, u2))
                drawRect(luceCrema, Offset(halfW + u, u3), Size(u, maxOf(0f, tabH - u4)))
                drawRect(luceCrema, Offset(tRight - u3, u2), Size(u, u2))
                drawRect(luceCrema, Offset(tRight - u2, u3), Size(u, maxOf(0f, tabH - u3)))

                // Gradini di luce crema sulla spalla destra
                drawRect(luceCrema, Offset(tRight - u, tabH), Size(u, u))
                drawRect(luceCrema, Offset(tRight, tabH + u), Size(u, u))
                drawRect(luceCrema, Offset(w - u2, tabH + u2), Size(u, u))
            }

            // Fascia bombata inferiore e destra del faldone (1u prima del bordo caramello)
            drawRect(bevelBiscotto, Offset(u, h - u2), Size(maxOf(0f, w - u2), u))
            drawRect(bevelBiscotto, Offset(u, h - u3), Size(u, u))
            drawRect(bevelBiscotto, Offset(w - u2, h - u3), Size(u, u))
            drawRect(bevelBiscotto, Offset(w - u2, tabH + u3), Size(u, maxOf(0f, h - (tabH + u3) - u2)))

            // Pozzo interno verde oliva (inizia a x = 4u, y = tabH + 3u, con tacca singola di 1u ai 4 angoli)
            val trackW = 11.dp.toPx()
            val padRightTrack = 9.dp.toPx()
            val gapWellToTrack = 8.dp.toPx()

            val wellLeft = u4
            val wellTop = tabH + u3
            val wellRight = maxOf(wellLeft + u4, w - padRightTrack - trackW - gapWellToTrack)
            val wellBottom = maxOf(wellTop + u4, h - u4)
            val wellW = wellRight - wellLeft
            val wellH = wellBottom - wellTop

            // Sfondo verde oliva del pozzo interno
            drawRect(azzurroCorpo, Offset(wellLeft, wellTop), Size(wellW, wellH))

            // Ombra nel lato superiore del pozzo interno (2u di altezza + 1 pixel 1u negli angoli interni, come in shiba_dettaglio_angoli.jpeg)
            val ombraOliva = Color(TemaShibaInu.COLORE_FALDONE_OMBRA_POZZO_OLIVA)
            drawRect(ombraOliva, Offset(wellLeft + u, wellTop), Size(maxOf(0f, wellW - u2), u))
            drawRect(ombraOliva, Offset(wellLeft, wellTop + u), Size(wellW, u))
            drawRect(ombraOliva, Offset(wellLeft, wellTop + u2), Size(u, u))
            drawRect(ombraOliva, Offset(wellRight - u, wellTop + u2), Size(u, u))

            // Ombra nel lato inferiore del pozzo interno
            drawRect(ombraOliva, Offset(wellLeft, wellBottom - u2), Size(wellW, u))
            drawRect(ombraOliva, Offset(wellLeft + u, wellBottom - u), Size(maxOf(0f, wellW - u2), u))
            drawRect(ombraOliva, Offset(wellLeft, wellBottom - u3), Size(u, u))
            drawRect(ombraOliva, Offset(wellRight - u, wellBottom - u3), Size(u, u))

            // Tacca singola 1u x 1u color beige faldone ai 4 angoli del pozzo interno
            drawRect(gialloAttivo, Offset(wellLeft, wellTop), Size(u, u))
            drawRect(gialloAttivo, Offset(wellRight - u, wellTop), Size(u, u))
            drawRect(gialloAttivo, Offset(wellLeft, wellBottom - u), Size(u, u))
            drawRect(gialloAttivo, Offset(wellRight - u, wellBottom - u), Size(u, u))

            // Scrollbar estetica sul montante destro
            val sb = calcolaGeometriaScrollbarFolder(
                metrics = metrics.copy(stripHeight = u3),
                scrollProgress = scrollProgress,
                thumbFraction = scrollThumbFraction,
                trackWidth = trackW,
                paddingDestro = padRightTrack,
                paddingVerticale = u2
            )
            val bordoSb = Color(TemaShibaInu.COLORE_SCROLLBAR_BORDO)
            val trackCol = Color(TemaShibaInu.COLORE_SCROLLBAR_TRACK)
            val thumbCol = Color(TemaShibaInu.COLORE_SCROLLBAR_THUMB)
            val sbNotch = 2.dp.toPx()

            val trackPath = creaPercorsoScalettato(
                left = sb.trackLeft,
                top = sb.trackTop,
                right = sb.trackLeft + sb.trackWidth,
                bottom = sb.trackTop + sb.trackHeight,
                notch = sbNotch
            )
            drawPath(trackPath, color = bordoSb)

            val inset = 2.dp.toPx()
            if (sb.trackWidth > inset * 2 && sb.trackHeight > inset * 2) {
                val innerTrackPath = creaPercorsoScalettato(
                    left = sb.trackLeft + inset,
                    top = sb.trackTop + inset,
                    right = sb.trackLeft + sb.trackWidth - inset,
                    bottom = sb.trackTop + sb.trackHeight - inset,
                    notch = sbNotch * 0.5f
                )
                drawPath(innerTrackPath, color = trackCol)

                val thumbTopClamped = sb.thumbTop.coerceIn(
                    sb.trackTop + inset,
                    maxOf(sb.trackTop + inset, sb.trackTop + sb.trackHeight - inset - sb.thumbHeight)
                )
                drawRect(
                    color = bordoSb,
                    topLeft = Offset(sb.trackLeft + inset * 0.5f, thumbTopClamped),
                    size = Size(sb.trackWidth - inset, sb.thumbHeight)
                )
                drawRect(
                    color = thumbCol,
                    topLeft = Offset(sb.trackLeft + inset, thumbTopClamped + inset * 0.5f),
                    size = Size(sb.trackWidth - inset * 2, maxOf(2f, sb.thumbHeight - inset))
                )
            }
        }
        return
    }

    // 2. Riempimento standard (TemaRetroPixelArt)
    clipPath(perimetro) {
        drawRect(
            color = azzurroCorpo,
            topLeft = Offset(0f, tabH + stripH),
            size = Size(w, h - (tabH + stripH))
        )
        drawRect(
            color = gialloAttivo,
            topLeft = Offset(0f, tabH),
            size = Size(w, stripH)
        )

        val highlightColore = Color.White.copy(alpha = 0.85f)
        val spessoreHighlight = 2.dp.toPx()

        if (metrics.activeTab == DiarioTab.GIORNO) {
            drawRect(
                color = gialloAttivo,
                topLeft = Offset(tLeft, 0f),
                size = Size(halfW - tLeft, tabH + spessoreBordo * 2f)
            )
            if (halfW - n2 > tLeft + n2) {
                drawLine(
                    color = highlightColore,
                    start = Offset(tLeft + n2, spessoreBordo + spessoreHighlight / 2f),
                    end = Offset(halfW - n2, spessoreBordo + spessoreHighlight / 2f),
                    strokeWidth = spessoreHighlight
                )
            }
            drawLine(
                color = highlightColore,
                start = Offset(tLeft + spessoreBordo + spessoreHighlight / 2f, n2),
                end = Offset(tLeft + spessoreBordo + spessoreHighlight / 2f, tabH),
                strokeWidth = spessoreHighlight
            )
            drawRect(
                color = grigioInattivo,
                topLeft = Offset(halfW, 0f),
                size = Size(tRight - halfW, tabH)
            )
            if (tRight - n2 > halfW + n2) {
                drawLine(
                    color = highlightColore.copy(alpha = 0.65f),
                    start = Offset(halfW + n2, spessoreBordo + spessoreHighlight / 2f),
                    end = Offset(tRight - n2, spessoreBordo + spessoreHighlight / 2f),
                    strokeWidth = spessoreHighlight
                )
            }
            drawLine(
                color = contorno,
                start = Offset(halfW, tabH),
                end = Offset(tRight, tabH),
                strokeWidth = spessoreBordo
            )
        } else {
            drawRect(
                color = grigioInattivo,
                topLeft = Offset(tLeft, 0f),
                size = Size(halfW - tLeft, tabH)
            )
            if (halfW - n2 > tLeft + n2) {
                drawLine(
                    color = highlightColore.copy(alpha = 0.65f),
                    start = Offset(tLeft + n2, spessoreBordo + spessoreHighlight / 2f),
                    end = Offset(halfW - n2, spessoreBordo + spessoreHighlight / 2f),
                    strokeWidth = spessoreHighlight
                )
            }
            drawRect(
                color = gialloAttivo,
                topLeft = Offset(halfW, 0f),
                size = Size(tRight - halfW, tabH + spessoreBordo * 2f)
            )
            if (tRight - n2 > halfW + n2) {
                drawLine(
                    color = highlightColore,
                    start = Offset(halfW + n2, spessoreBordo + spessoreHighlight / 2f),
                    end = Offset(tRight - n2, spessoreBordo + spessoreHighlight / 2f),
                    strokeWidth = spessoreHighlight
                )
            }
            drawLine(
                color = contorno,
                start = Offset(tLeft, tabH),
                end = Offset(halfW, tabH),
                strokeWidth = spessoreBordo
            )
        }

        drawLine(
            color = contorno,
            start = Offset(halfW, n2),
            end = Offset(halfW, tabH),
            strokeWidth = spessoreBordo
        )
    }

    // 3. Contorno perimetrale
    drawPath(
        path = perimetro,
        color = contorno,
        style = Stroke(width = spessoreBordo)
    )
}

/**
 * Contenitore faldone schedario con linguette integrate direttamente nella testata della cornice.
 */
@Composable
fun RetroFolderBox(
    tabAttiva: DiarioTab,
    onTabSelezionata: (DiarioTab) -> Unit,
    modifier: Modifier = Modifier,
    tabHeight: Dp = 42.5.dp,
    stripHeight: Dp = 6.dp,
    shadowDepth: Dp = StileDiarioCorrente.stile.profonditaOmbraDp.dp,
    borderWidth: Dp = StileDiarioCorrente.stile.spessoreBordoDp.dp,
    notch: Dp = StileDiarioCorrente.stile.dimensioneNotchDp.dp,
    mostraScrollbar: Boolean = StileDiarioCorrente.stile.mostraScrollbarFolder,
    scrollProgress: Float = 0f,
    scrollThumbFraction: Float = 0.28f,
    content: @Composable BoxScope.() -> Unit
) {
    val tabInsetDp = if (mostraScrollbar) 7.5.dp else 0.dp
    val effectiveStripHeight = if (mostraScrollbar) 7.5.dp else stripHeight

    Column(
        modifier = modifier
            .drawBehind {
                val metrics = FolderLayoutMetrics(
                    width = size.width - shadowDepth.toPx(),
                    height = size.height - shadowDepth.toPx(),
                    tabHeight = tabHeight.toPx(),
                    stripHeight = effectiveStripHeight.toPx(),
                    notch = notch.toPx(),
                    shadowDepth = shadowDepth.toPx(),
                    activeTab = tabAttiva,
                    tabInsetX = tabInsetDp.toPx()
                )
                disegnaFolderBox(
                    metrics = metrics,
                    spessoreBordo = borderWidth.toPx(),
                    mostraScrollbar = mostraScrollbar,
                    scrollProgress = scrollProgress,
                    scrollThumbFraction = scrollThumbFraction
                )
            }
            .padding(end = shadowDepth, bottom = shadowDepth)
    ) {
        // Riga delle linguette (più strette del box sottostante quando tabInsetDp > 0)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = tabInsetDp)
                .height(tabHeight + effectiveStripHeight)
                .padding(bottom = if (mostraScrollbar) effectiveStripHeight else 0.dp)
        ) {
            // Linguetta GIORNO
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .tutorialTarget("tab_giorno")
                    .testTag("tab_giorno")
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onTabSelezionata(DiarioTab.GIORNO) }
                    ),
                contentAlignment = Alignment.Center
            ) {
                val coloreGiorno = if (tabAttiva == DiarioTab.GIORNO) {
                    Color(PixelPalette.CONTORNO)
                } else {
                    Color(PixelPalette.GRIGIO_FATTO)
                }
                if (mostraScrollbar) {
                    TestoPixelNitido(
                        text = "GIORNO",
                        color = coloreGiorno,
                        targetFontSizeSp = UiFontSizes.tabTesto,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Text(
                        text = "GIORNO",
                        fontFamily = PixelFont.famiglia,
                        fontWeight = FontWeight.Bold,
                        fontSize = UiFontSizes.tabTesto.sp,
                        color = coloreGiorno
                    )
                }
            }

            // Linguetta SETTIMANA
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .tutorialTarget("tab_settimana")
                    .testTag("tab_settimana")
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onTabSelezionata(DiarioTab.SETTIMANA) }
                    ),
                contentAlignment = Alignment.Center
            ) {
                val coloreSettimana = if (tabAttiva == DiarioTab.SETTIMANA) {
                    Color(PixelPalette.CONTORNO)
                } else {
                    Color(PixelPalette.GRIGIO_FATTO)
                }
                if (mostraScrollbar) {
                    TestoPixelNitido(
                        text = "SETTIMANA",
                        color = coloreSettimana,
                        targetFontSizeSp = UiFontSizes.tabTesto,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Text(
                        text = "SETTIMANA",
                        fontFamily = PixelFont.famiglia,
                        fontWeight = FontWeight.Bold,
                        fontSize = UiFontSizes.tabTesto.sp,
                        color = coloreSettimana
                    )
                }
            }
        }

        // Area interna per i contenuti della cartella
        val padStart = if (mostraScrollbar) 18.dp else 12.dp
        val padEnd = if (mostraScrollbar) 34.dp else 12.dp
        val padTop = if (mostraScrollbar) 14.dp else 8.dp
        val padBottom = if (mostraScrollbar) 18.dp else 8.dp

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(start = padStart, end = padEnd, top = padTop, bottom = padBottom),
            content = content
        )
    }
}

/**
 * Disegna la grafica di un box faldone senza linguette (tabHeight = 0f), con pozzo interno verde oliva
 * e scrollbar estetica sul montante destro quando mostraScrollbar è abilitata.
 */
fun DrawScope.disegnaBoxFaldoneSenzaTab(
    width: Float,
    height: Float,
    notch: Float,
    shadowDepth: Float,
    spessoreBordo: Float = 2.dp.toPx(),
    mostraScrollbar: Boolean = false,
    mostraPozzoScuro: Boolean = true,
    scrollProgress: Float = 0f,
    scrollThumbFraction: Float = 0.28f
) {
    if (width <= 0f || height <= 0f) return
    val w = width
    val h = height
    val n = calcolaNotchSicuro(w, h, notch)
    val perimetro = creaPercorsoScalettato(0f, 0f, w, h, n)

    // Ombra rigida perimetrale
    translate(left = if (mostraScrollbar) 0f else shadowDepth, top = shadowDepth) {
        drawPath(perimetro, color = if (mostraScrollbar) Color(TemaShibaInu.COLORE_FALDONE_OMBRA) else Color(PixelPalette.CONTORNO))
    }

    if (mostraScrollbar) {
        val u = n.coerceAtLeast(1f)
        val u2 = u * 2f
        val u3 = u * 3f
        val u4 = u * 4f

        val bordoCaramello = Color(TemaShibaInu.COLORE_FALDONE_BORDO_CARAMELLO)
        val beigeFaldone = Color(PixelPalette.TAB_ATTIVO_GIALLO)
        val luceCrema = Color(TemaShibaInu.COLORE_FALDONE_LUCE_CREMA)
        val bevelBiscotto = Color(TemaShibaInu.COLORE_FALDONE_BEVEL_BISCOTTO)
        val azzurroCorpo = Color(PixelPalette.BODY_FRAME_AZZURRO)
        val ombraOliva = Color(TemaShibaInu.COLORE_FALDONE_OMBRA_POZZO_OLIVA)

        drawPath(perimetro, color = bordoCaramello)

        clipPath(perimetro) {
            // Corpo cornice beige faldone
            drawRect(beigeFaldone, Offset(u2, u), Size(maxOf(0f, w - u4), maxOf(0f, h - u2)))
            drawRect(beigeFaldone, Offset(u, u2), Size(maxOf(0f, w - u2), maxOf(0f, h - u4)))

            // Luce crema sul bordo superiore, gradini alti e parete sinistra
            drawRect(luceCrema, Offset(u2, u), Size(maxOf(0f, w - u4), u))
            drawRect(luceCrema, Offset(u, u2), Size(u, u))
            drawRect(luceCrema, Offset(w - u2, u2), Size(u, u))
            drawRect(luceCrema, Offset(u, u2), Size(u, maxOf(0f, h - u4)))

            // Bevel biscotto sul fondo, gradini bassi e parete destra
            drawRect(bevelBiscotto, Offset(u, h - u2), Size(maxOf(0f, w - u2), u))
            drawRect(bevelBiscotto, Offset(u, h - u3), Size(u, u))
            drawRect(bevelBiscotto, Offset(w - u2, h - u3), Size(u, u))
            drawRect(bevelBiscotto, Offset(w - u2, u3), Size(u, maxOf(0f, h - u3 - u2)))

            if (mostraPozzoScuro) {
                val trackW = 11.dp.toPx()
                val padRightTrack = 9.dp.toPx()
                val gapWellToTrack = 8.dp.toPx()

                // Pozzo interno verde oliva
                val wellLeft = u4
                val wellTop = u4
                val wellRight = maxOf(wellLeft + u4, w - padRightTrack - trackW - gapWellToTrack)
                val wellBottom = maxOf(wellTop + u4, h - u4)
                val wellPath = creaPercorsoScalettato(wellLeft, wellTop, wellRight, wellBottom, notch = u)
                drawPath(wellPath, color = azzurroCorpo)

                // Ombre interne nel pozzo
                drawRect(ombraOliva, Offset(wellLeft, wellTop), Size(maxOf(0f, wellRight - wellLeft), u))
                drawRect(ombraOliva, Offset(wellLeft, wellTop + u), Size(u, u))
                drawRect(ombraOliva, Offset(wellRight - u2, wellTop + u), Size(u, u))
                drawRect(ombraOliva, Offset(wellLeft + u, wellBottom - u2), Size(maxOf(0f, wellRight - wellLeft - u2), u))
                drawRect(ombraOliva, Offset(wellLeft, wellBottom - u3), Size(u, u))
                drawRect(ombraOliva, Offset(wellRight - u, wellBottom - u3), Size(u, u))

                // Tacca singola 1u x 1u color beige faldone ai 4 angoli del pozzo interno
                drawRect(beigeFaldone, Offset(wellLeft, wellTop), Size(u, u))
                drawRect(beigeFaldone, Offset(wellRight - u, wellTop), Size(u, u))
                drawRect(beigeFaldone, Offset(wellLeft, wellBottom - u), Size(u, u))
                drawRect(beigeFaldone, Offset(wellRight - u, wellBottom - u), Size(u, u))

                // Scrollbar estetica sul montante destro
                val sb = calcolaGeometriaScrollbarFolder(
                    metrics = FolderLayoutMetrics(
                        width = w,
                        height = h,
                        tabHeight = 0f,
                        stripHeight = u4,
                        notch = n,
                        shadowDepth = shadowDepth,
                        activeTab = DiarioTab.GIORNO
                    ),
                    scrollProgress = scrollProgress,
                    thumbFraction = scrollThumbFraction,
                    trackWidth = trackW,
                    paddingDestro = padRightTrack,
                    paddingVerticale = u2
                )
                val bordoSb = Color(TemaShibaInu.COLORE_SCROLLBAR_BORDO)
                val trackCol = Color(TemaShibaInu.COLORE_SCROLLBAR_TRACK)
                val thumbCol = Color(TemaShibaInu.COLORE_SCROLLBAR_THUMB)
                val sbNotch = 2.dp.toPx()

                val trackPath = creaPercorsoScalettato(
                    left = sb.trackLeft,
                    top = sb.trackTop,
                    right = sb.trackLeft + sb.trackWidth,
                    bottom = sb.trackTop + sb.trackHeight,
                    notch = sbNotch
                )
                drawPath(trackPath, color = bordoSb)

                val inset = 2.dp.toPx()
                if (sb.trackWidth > inset * 2 && sb.trackHeight > inset * 2) {
                    val innerTrackPath = creaPercorsoScalettato(
                        left = sb.trackLeft + inset,
                        top = sb.trackTop + inset,
                        right = sb.trackLeft + sb.trackWidth - inset,
                        bottom = sb.trackTop + sb.trackHeight - inset,
                        notch = sbNotch * 0.5f
                    )
                    drawPath(innerTrackPath, color = trackCol)

                    val thumbTopClamped = sb.thumbTop.coerceIn(
                        sb.trackTop + inset,
                        maxOf(sb.trackTop + inset, sb.trackTop + sb.trackHeight - inset - sb.thumbHeight)
                    )
                    drawRect(
                        color = bordoSb,
                        topLeft = Offset(sb.trackLeft + inset * 0.5f, thumbTopClamped),
                        size = Size(sb.trackWidth - inset, sb.thumbHeight)
                    )
                    drawRect(
                        color = thumbCol,
                        topLeft = Offset(sb.trackLeft + inset, thumbTopClamped + inset * 0.5f),
                        size = Size(sb.trackWidth - inset * 2, maxOf(2f, sb.thumbHeight - inset))
                    )
                }
            }
        }
        return
    }

    // Riempimento standard classico
    clipPath(perimetro) {
        drawRect(
            color = Color(PixelPalette.PANNELLO),
            topLeft = Offset.Zero,
            size = Size(w, h)
        )
    }
    drawPath(
        path = perimetro,
        color = Color(PixelPalette.CONTORNO),
        style = Stroke(width = spessoreBordo)
    )
}

/**
 * Contenitore faldone schedario senza linguette superiori con pozzo interno verde oliva
 * e scrollbar laterale destra sincronizzata (utilizzato ad esempio nella pagina Materie).
 */
@Composable
fun RetroBoxConScroll(
    modifier: Modifier = Modifier,
    shadowDepth: Dp = StileDiarioCorrente.stile.profonditaOmbraDp.dp,
    borderWidth: Dp = StileDiarioCorrente.stile.spessoreBordoDp.dp,
    notch: Dp = StileDiarioCorrente.stile.dimensioneNotchDp.dp,
    mostraScrollbar: Boolean = StileDiarioCorrente.stile.mostraScrollbarFolder,
    mostraPozzoScuro: Boolean = true,
    scrollProgress: Float = 0f,
    scrollThumbFraction: Float = 0.28f,
    content: @Composable BoxScope.() -> Unit
) {
    val padStart = if (mostraScrollbar) (if (mostraPozzoScuro) 18.dp else 16.dp) else 12.dp
    val padEnd = if (mostraScrollbar) (if (mostraPozzoScuro) 34.dp else 16.dp) else 12.dp
    val padTop = if (mostraScrollbar) 16.dp else 12.dp
    val padBottom = if (mostraScrollbar) (if (mostraPozzoScuro) 18.dp else 16.dp) else 12.dp

    Box(
        modifier = modifier
            .drawBehind {
                val w = size.width - shadowDepth.toPx()
                val h = size.height - shadowDepth.toPx()
                disegnaBoxFaldoneSenzaTab(
                    width = w,
                    height = h,
                    notch = notch.toPx(),
                    shadowDepth = shadowDepth.toPx(),
                    spessoreBordo = borderWidth.toPx(),
                    mostraScrollbar = mostraScrollbar,
                    mostraPozzoScuro = mostraPozzoScuro,
                    scrollProgress = scrollProgress,
                    scrollThumbFraction = scrollThumbFraction
                )
            }
            .padding(end = shadowDepth, bottom = shadowDepth)
            .padding(start = padStart, end = padEnd, top = padTop, bottom = padBottom),
        content = content
    )
}

