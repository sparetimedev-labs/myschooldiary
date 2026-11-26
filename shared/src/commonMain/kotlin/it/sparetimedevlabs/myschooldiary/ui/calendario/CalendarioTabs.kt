package it.sparetimedevlabs.myschooldiary.ui.calendario

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import it.sparetimedevlabs.myschooldiary.design.ContestoClassico
import it.sparetimedevlabs.myschooldiary.design.PixelPalette
import it.sparetimedevlabs.myschooldiary.design.RetroMultiTabFolderBox
import it.sparetimedevlabs.myschooldiary.design.RetroTabSpec
import it.sparetimedevlabs.myschooldiary.design.StileDiarioCorrente

private val TABS = listOf(
    RetroTabSpec(
        valore = CalendarioTab.GIORNO,
        etichetta = CalendarioTab.GIORNO.name,
        testTag = "tab_giorno",
        peso = 1f,
    ),
    RetroTabSpec(
        valore = CalendarioTab.MESE,
        etichetta = CalendarioTab.MESE.name,
        testTag = "tab_mese",
        peso = 1f,
    ),
    RetroTabSpec(
        valore = CalendarioTab.ANNO,
        etichetta = CalendarioTab.ANNO.name,
        testTag = "tab_anno",
        peso = 1f,
    ),
)

/**
 * Disegno classico del faldone Calendario (corpo azzurro, fascetta gialla, riflessi bianchi,
 * separatori verticali a tabW e 2*tabW, bordo inferiore per tab inattive).
 */
private fun DrawScope.disegnaClassicoCalendario(ctx: ContestoClassico) {
    val w = ctx.metrics.width
    val h = ctx.metrics.height
    val tabW = if (w > 0f) w / 3f else 0f
    val tabH = ctx.metrics.tabHeight
    val stripH = ctx.metrics.stripHeight
    val contorno = ctx.contorno
    val gialloAttivo = Color(PixelPalette.TAB_ATTIVO_GIALLO)
    val grigioInattivo = Color(PixelPalette.TAB_INATTIVO_GRIGIO)
    val azzurroCorpo = Color(PixelPalette.BODY_FRAME_AZZURRO)
    val n2 = ctx.notchSicuro * 2f
    val spessoreBordo = ctx.spessoreBordo

    // Riempimento delle superfici clippate al perimetro (classico)
    clipPath(ctx.perimetro) {
        // Corpo azzurro
        drawRect(
            color = azzurroCorpo,
            topLeft = Offset(0f, tabH + stripH),
            size = Size(w, h - (tabH + stripH))
        )

        // Fascetta gialla di raccordo
        drawRect(
            color = gialloAttivo,
            topLeft = Offset(0f, tabH),
            size = Size(w, stripH)
        )

        val highlightColore = Color.White.copy(alpha = 0.85f)
        val spessoreHighlight = 2.dp.toPx()

        for (i in TABS.indices) {
            val isAttiva = i == ctx.metrics.indiceAttivo
            val xStart = i * tabW
            val xEnd = (i + 1) * tabW
            val coloreTab = if (isAttiva) gialloAttivo else grigioInattivo

            drawRect(
                color = coloreTab,
                topLeft = Offset(xStart, 0f),
                size = Size(tabW, tabH)
            )

            // Riflesso bianco in alto
            val hlStart = xStart + n2
            val hlEnd = xEnd - n2
            if (hlEnd > hlStart) {
                drawLine(
                    color = highlightColore,
                    start = Offset(hlStart, spessoreBordo + spessoreHighlight / 2f),
                    end = Offset(hlEnd, spessoreBordo + spessoreHighlight / 2f),
                    strokeWidth = spessoreHighlight
                )
            }
            // Riflesso bianco a sinistra (se prima tab)
            if (i == 0) {
                drawLine(
                    color = highlightColore,
                    start = Offset(spessoreBordo + spessoreHighlight / 2f, n2),
                    end = Offset(spessoreBordo + spessoreHighlight / 2f, tabH),
                    strokeWidth = spessoreHighlight
                )
            }

            // Bordo inferiore per le sole linguette inattive
            if (!isAttiva) {
                drawLine(
                    color = contorno,
                    start = Offset(xStart, tabH),
                    end = Offset(xEnd, tabH),
                    strokeWidth = spessoreBordo
                )
            }
        }

        // Separatori verticali tra linguette (dalle gole al fondo delle tab)
        drawLine(
            color = contorno,
            start = Offset(tabW, n2),
            end = Offset(tabW, tabH),
            strokeWidth = spessoreBordo
        )

        drawLine(
            color = contorno,
            start = Offset(2f * tabW, n2),
            end = Offset(2f * tabW, tabH),
            strokeWidth = spessoreBordo
        )
    }
}

/**
 * Contenitore faldone schedario con 3 linguette integrate (GIORNO, MESE, ANNO).
 */
@Composable
fun CalendarioTabs(
    tabAttiva: CalendarioTab,
    onTabSelezionata: (CalendarioTab) -> Unit,
    modifier: Modifier = Modifier,
    usaStileShiba: Boolean = StileDiarioCorrente.stile.mostraScrollbarFolder,
    tabHeight: Dp = if (usaStileShiba) 42.5.dp else 38.dp,
    stripHeight: Dp = 6.dp,
    shadowDepth: Dp = StileDiarioCorrente.stile.profonditaOmbraDp.dp,
    borderWidth: Dp = StileDiarioCorrente.stile.spessoreBordoDp.dp,
    notch: Dp = StileDiarioCorrente.stile.dimensioneNotchDp.dp,
    content: @Composable () -> Unit,
) {
    RetroMultiTabFolderBox(
        tabs = TABS,
        tabAttiva = tabAttiva,
        onTabSelezionata = onTabSelezionata,
        disegnaClassico = { ctx -> disegnaClassicoCalendario(ctx) },
        modifier = modifier,
        tabHeight = tabHeight,
        stripHeight = stripHeight,
        shadowDepth = shadowDepth,
        borderWidth = borderWidth,
        notch = notch,
        usaStileShiba = usaStileShiba,
        content = { content() },
    )
}
