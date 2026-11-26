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

/**
 * Specifica di una linguetta del faldone a N linguette.
 *
 * @param valore Valore associato alla linguetta (generalmente un enum o identificatore).
 * @param etichetta Testo visualizzato sulla linguetta.
 * @param testTag Tag per i test UI Compose.
 * @param peso Peso relativo per il calcolo della larghezza nel layout (deve essere > 0).
 */
data class RetroTabSpec<T>(
    val valore: T,
    val etichetta: String,
    val testTag: String,
    val peso: Float = 1f,
)

/**
 * Valida la configurazione delle linguette e restituisce l'indice della tab attiva.
 */
fun <T> validaERisolviIndiceAttivo(tabs: List<RetroTabSpec<T>>, tabAttiva: T): Int {
    require(tabs.size >= 2) { "Il faldone richiede almeno 2 linguette, trovate: ${tabs.size}" }
    require(tabs.all { it.peso > 0f }) {
        "Tutti i pesi delle linguette devono essere strettamente positivi, trovati: ${tabs.map { it.peso }}"
    }
    val index = tabs.indexOfFirst { it.valore == tabAttiva }
    require(index >= 0) { "tabAttiva ($tabAttiva) non presente nella lista dei tab: ${tabs.map { it.valore }}" }
    return index
}

/**
 * Metriche geometriche (in pixel) del faldone a N linguette.
 * Sostituisce le vecchie metriche faldone generalizzando a N linguette.
 */
data class RetroMultiTabMetrics(
    val width: Float,
    val height: Float,
    val tabHeight: Float,
    val stripHeight: Float,
    val notch: Float,
    val shadowDepth: Float,
    val pesi: List<Float>,          // size == N >= 2
    val indiceAttivo: Int,          // 0 until N
    val tabInsetX: Float = 0f,
) {
    init {
        require(pesi.size >= 2) { "pesi deve contenere almeno 2 elementi, trovato: ${pesi.size}" }
        require(pesi.all { it > 0f }) { "tutti i pesi devono essere > 0, trovato: $pesi" }
        require(indiceAttivo in pesi.indices) {
            "indiceAttivo ($indiceAttivo) non valido per ${pesi.size} linguette (atteso 0 until ${pesi.size})"
        }
    }

    val tabStartX: Float get() = minOf(maxOf(0f, tabInsetX), width / 4f)
    val tabEndX: Float get() = maxOf(tabStartX, width - tabStartX)

    /**
     * Calcola gli N intervalli [s, e] contigui per ciascuna linguetta;
     * l'ultimo intervallo termina esattamente a [tabEndX].
     */
    fun calcolaIntervalliTab(): List<Pair<Float, Float>> {
        val tabTotalW = maxOf(0f, tabEndX - tabStartX)
        val sumWeights = pesi.sum()
        if (tabTotalW <= 0f || sumWeights <= 0f) {
            return pesi.map { Pair(tabStartX, tabStartX) }
        }
        val result = ArrayList<Pair<Float, Float>>(pesi.size)
        var currentStart = tabStartX
        for (i in 0 until pesi.size - 1) {
            val currentEnd = currentStart + tabTotalW * (pesi[i] / sumWeights)
            result.add(Pair(currentStart, currentEnd))
            currentStart = currentEnd
        }
        result.add(Pair(currentStart, tabEndX))
        return result
    }
}

/**
 * Calcola i punti del perimetro esterno del faldone a N linguette.
 * Quando [RetroMultiTabMetrics.tabInsetX] > 0 e ci sono le condizioni dimensionali,
 * usa le spalle laterali a 2 gradini e gli angoli superiori delle linguette a 3 gradini (stile Shiba).
 * Altrimenti adotta il profilo classico a 2 gradini.
 */
fun calcolaSegmentiPerimetroMultiTab(metrics: RetroMultiTabMetrics): List<Pair<Float, Float>> {
    val w = metrics.width
    val h = metrics.height
    if (w <= 0f || h <= 0f) return emptyList()

    val tabH = metrics.tabHeight
    val tLeft = metrics.tabStartX
    val tRight = metrics.tabEndX
    val n = calcolaNotchSicuro(w, h, metrics.notch)
    val n2 = n * 2f
    val n3 = n * 3f

    val tabs = metrics.calcolaIntervalliTab()

    val punti = mutableListOf<Pair<Float, Float>>()
    val usaTreGradini = tLeft >= n2 && tabH > n3 * 2f

    if (usaTreGradini) {
        // Spalla sinistra a 2 gradini
        punti.add(Pair(0f, tabH + n2))
        punti.add(Pair(n, tabH + n2))
        punti.add(Pair(n, tabH + n))
        punti.add(Pair(n2, tabH + n))
        punti.add(Pair(n2, tabH))
        punti.add(Pair(tLeft, tabH))

        // Linguette a 3 gradini
        tabs.forEachIndexed { i, tab ->
            val s = tab.first
            val e = tab.second

            if (i == 0) {
                punti.add(Pair(s, n3))
            }
            // Angolo alto-sinistra (3 gradini)
            punti.add(Pair(s + n, n3))
            punti.add(Pair(s + n, n2))
            punti.add(Pair(s + n2, n2))
            punti.add(Pair(s + n2, n))
            punti.add(Pair(s + n3, n))
            punti.add(Pair(s + n3, 0f))

            // Bordo superiore
            punti.add(Pair(e - n3, 0f))

            // Angolo alto-destra (3 gradini)
            punti.add(Pair(e - n3, n))
            punti.add(Pair(e - n2, n))
            punti.add(Pair(e - n2, n2))
            punti.add(Pair(e - n, n2))
            punti.add(Pair(e - n, n3))
            punti.add(Pair(e, n3))
        }

        // Spalla destra a 2 gradini
        if (tRight <= w - n2 && tabH > n3 * 2f) {
            punti.add(Pair(tRight, tabH))
            punti.add(Pair(w - n2, tabH))
            punti.add(Pair(w - n2, tabH + n))
            punti.add(Pair(w - n, tabH + n))
            punti.add(Pair(w - n, tabH + n2))
            punti.add(Pair(w, tabH + n2))
        } else {
            punti.add(Pair(w, n2))
        }
    } else {
        // Tema classico a 2 gradini
        punti.add(Pair(0f, tabH))

        tabs.forEachIndexed { i, tab ->
            val s = tab.first
            val e = tab.second

            if (i == 0) {
                punti.add(Pair(s, n2))
            }
            punti.add(Pair(s + n, n2))
            punti.add(Pair(s + n, n))
            punti.add(Pair(s + n2, n))
            punti.add(Pair(s + n2, 0f))

            punti.add(Pair(e - n2, 0f))

            punti.add(Pair(e - n2, n))
            punti.add(Pair(e - n, n))
            punti.add(Pair(e - n, n2))
            punti.add(Pair(e, n2))
        }

        punti.add(Pair(w, n2))
    }

    // Bordo destro corpo
    punti.add(Pair(w, h - n2))

    // Angolo basso-destra (scalettato)
    punti.add(Pair(w - n, h - n2))
    punti.add(Pair(w - n, h - n))
    punti.add(Pair(w - n2, h - n))
    punti.add(Pair(w - n2, h))

    // Bordo inferiore
    punti.add(Pair(n2, h))

    // Angolo basso-sinistra (scalettato)
    punti.add(Pair(n2, h - n))
    punti.add(Pair(n, h - n))
    punti.add(Pair(n, h - n2))
    punti.add(Pair(0f, h - n2))

    return punti
}

/**
 * Crea il percorso Compose per il perimetro esterno del faldone a N linguette.
 */
fun creaPercorsoPerimetroMultiTab(metrics: RetroMultiTabMetrics): Path {
    val path = Path()
    val punti = calcolaSegmentiPerimetroMultiTab(metrics)
    if (punti.isEmpty()) return path

    path.moveTo(punti[0].first, punti[0].second)
    for (i in 1 until punti.size) {
        path.lineTo(punti[i].first, punti[i].second)
    }
    path.close()
    return path
}

/**
 * Dati passati all'hook di disegno classico (già calcolati dal disegno condiviso).
 */
data class ContestoClassico(
    val metrics: RetroMultiTabMetrics,
    val perimetro: Path,
    val spessoreBordo: Float,
    val contorno: Color,
    val notchSicuro: Float,
)

/**
 * Disegna la grafica del faldone a N linguette a pixel art:
 * 1. Ombra rigida perimetrale.
 * 2. Riempimento: se [usaStileShiba], disegno Shiba Inu condiviso; altrimenti delega a [disegnaClassico].
 * 3. Contorno perimetrale (per il tema classico).
 */
fun DrawScope.disegnaMultiTabFolderBox(
    metrics: RetroMultiTabMetrics,
    spessoreBordo: Float = 2.dp.toPx(),
    usaStileShiba: Boolean = false,
    disegnaClassico: DrawScope.(ContestoClassico) -> Unit,
) {
    val perimetro = creaPercorsoPerimetroMultiTab(metrics)
    if (perimetro.isEmpty) return

    val w = metrics.width
    val h = metrics.height
    val tLeft = metrics.tabStartX
    val tRight = metrics.tabEndX
    val tabH = metrics.tabHeight
    val contorno = if (usaStileShiba) Color(TemaShibaInu.COLORE_FALDONE_BORDO_CARAMELLO) else Color(PixelPalette.CONTORNO)
    val n = calcolaNotchSicuro(w, h, metrics.notch)

    // 1. Ombra rigida perimetrale
    translate(left = if (usaStileShiba) 0f else metrics.shadowDepth, top = metrics.shadowDepth) {
        drawPath(perimetro, color = if (usaStileShiba) Color(TemaShibaInu.COLORE_FALDONE_OMBRA) else contorno)
    }

    if (usaStileShiba) {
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

        // Riempimento base contorno caramello
        drawPath(perimetro, color = bordoCaramello)

        clipPath(perimetro) {
            // Corpo interno beige del faldone (senza pozzo verde oliva e senza scrollbar)
            drawRect(beigeFaldone, Offset(u2, tabH + u), Size(maxOf(0f, w - u4), maxOf(0f, h - (tabH + u) - u)))
            drawRect(beigeFaldone, Offset(u, tabH + u2), Size(maxOf(0f, w - u2), maxOf(0f, h - (tabH + u2) - u2)))

            val tabs = metrics.calcolaIntervalliTab()
            val activeIndex = metrics.indiceAttivo

            // Disegna prima tutte le linguette inattive
            tabs.forEachIndexed { i, tab ->
                if (i != activeIndex) {
                    val s = tab.first
                    val e = tab.second

                    drawRect(bordoTopTabInattivo, Offset(s + u3, 0f), Size(maxOf(0f, e - s - u6), u))
                    drawRect(gradinoAngoloTabInattivo, Offset(s + u2, u), Size(u, u))
                    drawRect(gradinoAngoloTabInattivo, Offset(s + u, u2), Size(u, u))
                    drawRect(gradinoAngoloTabInattivo, Offset(e - u3, u), Size(u, u))
                    drawRect(gradinoAngoloTabInattivo, Offset(e - u2, u2), Size(u, u))

                    drawRect(tortoraInattivo, Offset(s + u2, u2), Size(maxOf(0f, e - s - u4), maxOf(0f, tabH - u3)))
                    drawRect(tortoraInattivo, Offset(s + u, u3), Size(maxOf(0f, e - s - u2), maxOf(0f, tabH - u4)))

                    drawRect(luceTabInattivo, Offset(s + u3, u), Size(maxOf(0f, e - s - u6), u))
                    drawRect(luceTabInattivo, Offset(s + u2, u2), Size(u, u))
                    drawRect(raccordoInternoTabInattivo, Offset(s + u2, u3), Size(u, u))
                    drawRect(luceTabInattivo, Offset(s + u, u3), Size(u, maxOf(0f, tabH - u4)))
                    drawRect(luceTabInattivo, Offset(e - u3, u2), Size(u, u))
                    drawRect(raccordoInternoTabInattivo, Offset(e - u3, u3), Size(u, u))
                    drawRect(luceTabInattivo, Offset(e - u2, u3), Size(u, maxOf(0f, tabH - u4)))
                }
            }

            // Disegna la linguetta attiva
            val activeTab = tabs[activeIndex]
            val sAct = activeTab.first
            val eAct = activeTab.second

            val altezzaFiancoSxScuro = if (activeIndex > 0) tabH - u4 else tabH - u3
            val altezzaFiancoDxScuro = if (activeIndex < tabs.size - 1) tabH - u4 else tabH - u3
            drawRect(bordoTabScuro, Offset(sAct + u3, 0f), Size(maxOf(0f, eAct - sAct - u6), u))
            drawRect(bordoTabScuro, Offset(sAct + u2, u), Size(u, u))
            drawRect(bordoTabScuro, Offset(sAct + u, u2), Size(u, u))
            drawRect(bordoTabScuro, Offset(sAct, u3), Size(u, maxOf(0f, altezzaFiancoSxScuro)))
            drawRect(bordoTabScuro, Offset(eAct - u3, u), Size(u, u))
            drawRect(bordoTabScuro, Offset(eAct - u2, u2), Size(u, u))
            drawRect(bordoTabScuro, Offset(eAct - u, u3), Size(u, maxOf(0f, altezzaFiancoDxScuro)))

            drawRect(beigeFaldone, Offset(sAct + u2, u2), Size(maxOf(0f, eAct - sAct - u4), maxOf(0f, tabH + u2)))
            drawRect(beigeFaldone, Offset(sAct + u, u3), Size(maxOf(0f, eAct - sAct - u2), maxOf(0f, tabH + u2)))

            val altezzaFiancoSxLuce = if (activeIndex > 0) tabH - u4 else tabH - u3
            val altezzaFiancoDxLuce = if (activeIndex < tabs.size - 1) tabH - u4 else tabH - u3
            drawRect(luceCrema, Offset(sAct + u3, u), Size(maxOf(0f, eAct - sAct - u6), u))
            drawRect(luceCrema, Offset(sAct + u2, u2), Size(u, u2))
            drawRect(luceCrema, Offset(sAct + u, u3), Size(u, maxOf(0f, altezzaFiancoSxLuce)))
            drawRect(luceCrema, Offset(eAct - u3, u2), Size(u, u2))
            drawRect(luceCrema, Offset(eAct - u2, u3), Size(u, maxOf(0f, altezzaFiancoDxLuce)))

            // Chiusura alla base dei tab inattivi
            tabs.forEachIndexed { i, tab ->
                if (i != activeIndex) {
                    val s = tab.first
                    val e = tab.second
                    val baseStart = if (i == activeIndex + 1) s - u else s
                    val baseEnd = if (i == activeIndex - 1) e + u else e
                    val baseW = maxOf(0f, baseEnd - baseStart)
                    drawRect(bordoBaseTabInattivo, Offset(baseStart, tabH - u), Size(baseW, u))
                    drawRect(luceCrema, Offset(baseStart, tabH), Size(baseW, u))
                }
            }

            // Gradini luce crema su spalla sinistra
            if (activeIndex == 0) {
                drawRect(luceCrema, Offset(tLeft, tabH), Size(u, u))
            }
            drawRect(luceCrema, Offset(u2, tabH + u), Size(u, u))
            drawRect(luceCrema, Offset(u, tabH + u2), Size(u, maxOf(0f, h - (tabH + u2) - u2)))

            // Gradini luce crema su spalla destra
            if (activeIndex == tabs.size - 1) {
                drawRect(luceCrema, Offset(tRight - u, tabH), Size(u, u))
            }
            drawRect(luceCrema, Offset(tRight, tabH + u), Size(u, u))
            drawRect(luceCrema, Offset(w - u2, tabH + u2), Size(u, u))

            // Bevel biscotto sul fondo e montante destro
            drawRect(bevelBiscotto, Offset(u, h - u2), Size(maxOf(0f, w - u2), u))
            drawRect(bevelBiscotto, Offset(u, h - u3), Size(u, u))
            drawRect(bevelBiscotto, Offset(w - u2, h - u3), Size(u, u))
            drawRect(bevelBiscotto, Offset(w - u2, tabH + u3), Size(u, maxOf(0f, h - (tabH + u3) - u2)))
        }
        return
    }

    // 2. Disegno classico delegato all'hook
    val contesto = ContestoClassico(
        metrics = metrics,
        perimetro = perimetro,
        spessoreBordo = spessoreBordo,
        contorno = contorno,
        notchSicuro = n,
    )
    disegnaClassico(contesto)

    // 3. Contorno perimetrale classico
    drawPath(
        path = perimetro,
        color = contorno,
        style = Stroke(width = spessoreBordo),
    )
}

/**
 * Contenitore faldone schedario a N linguette integrate.
 *
 * Supporta larghezze tab personalizzate tramite [RetroTabSpec.peso],
 * rendering alternato Shiba Inu / Classico, e delega del disegno classico tramite [disegnaClassico].
 */
@Composable
fun <T> RetroMultiTabFolderBox(
    tabs: List<RetroTabSpec<T>>,
    tabAttiva: T,
    onTabSelezionata: (T) -> Unit,
    disegnaClassico: DrawScope.(ContestoClassico) -> Unit,
    modifier: Modifier = Modifier,
    tabHeight: Dp = 42.5.dp,
    stripHeight: Dp = 6.dp,
    shadowDepth: Dp = StileDiarioCorrente.stile.profonditaOmbraDp.dp,
    borderWidth: Dp = StileDiarioCorrente.stile.spessoreBordoDp.dp,
    notch: Dp = StileDiarioCorrente.stile.dimensioneNotchDp.dp,
    usaStileShiba: Boolean = StileDiarioCorrente.stile.mostraScrollbarFolder,
    paddingContenutoOrizzontaleClassico: Dp = 12.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val indiceAttivo = validaERisolviIndiceAttivo(tabs, tabAttiva)
    val tabInsetDp = if (usaStileShiba) 7.5.dp else 0.dp
    val effectiveStripHeight = if (usaStileShiba) 7.5.dp else stripHeight

    Column(
        modifier = modifier
            .drawBehind {
                val metrics = RetroMultiTabMetrics(
                    width = size.width - shadowDepth.toPx(),
                    height = size.height - shadowDepth.toPx(),
                    tabHeight = tabHeight.toPx(),
                    stripHeight = effectiveStripHeight.toPx(),
                    notch = notch.toPx(),
                    shadowDepth = shadowDepth.toPx(),
                    pesi = tabs.map { it.peso },
                    indiceAttivo = indiceAttivo,
                    tabInsetX = tabInsetDp.toPx(),
                )
                disegnaMultiTabFolderBox(
                    metrics = metrics,
                    spessoreBordo = borderWidth.toPx(),
                    usaStileShiba = usaStileShiba,
                    disegnaClassico = disegnaClassico,
                )
            }
            .padding(end = shadowDepth, bottom = shadowDepth)
    ) {
        // Riga delle linguette
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = tabInsetDp)
                .height(tabHeight + effectiveStripHeight)
                .padding(bottom = if (usaStileShiba) effectiveStripHeight else 0.dp)
        ) {
            tabs.forEachIndexed { index, tabSpec ->
                val isAttiva = index == indiceAttivo
                val coloreTesto = if (isAttiva) {
                    Color(PixelPalette.CONTORNO)
                } else {
                    Color(PixelPalette.GRIGIO_FATTO)
                }
                Box(
                    modifier = Modifier
                        .weight(tabSpec.peso)
                        .fillMaxHeight()
                        .testTag(tabSpec.testTag)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onTabSelezionata(tabSpec.valore) }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (usaStileShiba) {
                        TestoPixelNitido(
                            text = tabSpec.etichetta,
                            color = coloreTesto,
                            targetFontSizeSp = UiFontSizes.tabTesto,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    } else {
                        Text(
                            text = tabSpec.etichetta,
                            fontFamily = PixelFont.famiglia,
                            fontWeight = FontWeight.Bold,
                            fontSize = UiFontSizes.tabTesto.sp,
                            color = coloreTesto,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Area interna per i contenuti della cartella
        val padStart = if (usaStileShiba) 14.dp else paddingContenutoOrizzontaleClassico
        val padEnd = if (usaStileShiba) 14.dp else paddingContenutoOrizzontaleClassico
        val padTop = if (usaStileShiba) 10.dp else 8.dp
        val padBottom = if (usaStileShiba) 14.dp else 8.dp

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(start = padStart, end = padEnd, top = padTop, bottom = padBottom),
            content = content
        )
    }
}
