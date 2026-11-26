package it.sparetimedevlabs.myschooldiary.ui.orario

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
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
        valore = OrarioTab.GIORNO,
        etichetta = OrarioTab.GIORNO.name,
        testTag = "orario_tab_giorno",
        peso = 1f,
    ),
    RetroTabSpec(
        valore = OrarioTab.SETTIMANA,
        etichetta = OrarioTab.SETTIMANA.name,
        testTag = "orario_tab_settimana",
        peso = 1f,
    ),
)

/**
 * Disegno classico del faldone Orario (corpo azzurro, fascetta gialla, linguetta attiva
 * più alta di 2 * spessoreBordo, linea di base per linguette inattive).
 */
private fun DrawScope.disegnaClassicoOrario(ctx: ContestoClassico) {
    val w = ctx.metrics.width
    val h = ctx.metrics.height
    val tabH = ctx.metrics.tabHeight
    val stripH = ctx.metrics.stripHeight
    val spessoreBordo = ctx.spessoreBordo
    val contorno = ctx.contorno
    val gialloAttivo = Color(PixelPalette.TAB_ATTIVO_GIALLO)
    val grigioInattivo = Color(PixelPalette.TAB_INATTIVO_GRIGIO)
    val azzurroCorpo = Color(PixelPalette.BODY_FRAME_AZZURRO)

    // Riempimento standard classico
    clipPath(ctx.perimetro) {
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

        val tabs = ctx.metrics.calcolaIntervalliTab()
        val activeIndex = ctx.metrics.indiceAttivo

        tabs.forEachIndexed { i, tab ->
            val isAct = i == activeIndex
            val col = if (isAct) gialloAttivo else grigioInattivo
            val s = tab.first
            val e = tab.second
            drawRect(
                color = col,
                topLeft = Offset(s, 0f),
                size = Size(e - s, tabH + if (isAct) spessoreBordo * 2f else 0f)
            )
            if (!isAct) {
                drawLine(
                    color = contorno,
                    start = Offset(s, tabH),
                    end = Offset(e, tabH),
                    strokeWidth = spessoreBordo
                )
            }
        }
    }
}

/**
 * Contenitore faldone schedario per l'Orario a 2 linguette integrate (GIORNO, SETTIMANA).
 */
@Composable
fun OrarioFolderBox(
    tabAttiva: OrarioTab,
    onTabSelezionata: (OrarioTab) -> Unit,
    modifier: Modifier = Modifier,
    tabHeight: Dp = 42.5.dp,
    stripHeight: Dp = 6.dp,
    shadowDepth: Dp = StileDiarioCorrente.stile.profonditaOmbraDp.dp,
    borderWidth: Dp = StileDiarioCorrente.stile.spessoreBordoDp.dp,
    notch: Dp = StileDiarioCorrente.stile.dimensioneNotchDp.dp,
    usaStileShiba: Boolean = StileDiarioCorrente.stile.mostraScrollbarFolder,
    content: @Composable BoxScope.() -> Unit,
) {
    val tabFolder = if (tabAttiva == OrarioTab.EDIT) OrarioTab.GIORNO else tabAttiva
    RetroMultiTabFolderBox(
        tabs = TABS,
        tabAttiva = tabFolder,
        onTabSelezionata = onTabSelezionata,
        disegnaClassico = { ctx -> disegnaClassicoOrario(ctx) },
        modifier = modifier,
        tabHeight = tabHeight,
        stripHeight = stripHeight,
        shadowDepth = shadowDepth,
        borderWidth = borderWidth,
        notch = notch,
        usaStileShiba = usaStileShiba,
        paddingContenutoOrizzontaleClassico = 10.dp,
        content = content,
    )
}

/**
 * Casella incassata per gli slot dell'Orario fedele a shiba_caselle.png (angoli a 1 gradino, luce e ombre incassate).
 */
@Composable
fun CasellaOrario(
    modifier: Modifier = Modifier,
    selezionata: Boolean = false,
    contentAlignment: Alignment = Alignment.Center,
    coloreSfondoClassico: Color = Color(PixelPalette.PANNELLO),
    content: @Composable BoxScope.() -> Unit
) {
    val usaStileShiba = StileDiarioCorrente.stile.mostraScrollbarFolder

    val boxModifier = if (usaStileShiba) {
        modifier.drawBehind {
            val u = 2.5.dp.toPx()
            val u2 = u * 2f
            val coloreInterno = if (selezionata) Color(0xFFCFA77B) else Color(0xFFDDBE96)

            // Riempimento interno a croce (angoli 1u x 1u lasciati trasparenti)
            drawRect(coloreInterno, Offset(u, u), Size(maxOf(0f, size.width - u2), maxOf(0f, size.height - u2)))
            drawRect(coloreInterno, Offset(0f, u2), Size(size.width, maxOf(0f, size.height - u * 4f)))

            // Bordo/ombra superiore incassata (1u)
            drawRect(Color(0xFFCEA683), Offset(u, 0f), Size(maxOf(0f, size.width - u2), u))
            drawRect(Color(0xFFCBA07E), Offset(0f, u), Size(u, u))
            drawRect(Color(0xFFCBA07E), Offset(size.width - u, u), Size(u, u))

            // Luce inferiore incassata (1u)
            drawRect(Color(0xFFF6E1BC), Offset(0f, size.height - u2), Size(u, u))
            drawRect(Color(0xFFF6E1BC), Offset(size.width - u, size.height - u2), Size(u, u))
            drawRect(Color(0xFFF2DBB5), Offset(u, size.height - u), Size(maxOf(0f, size.width - u2), u))

            // Evidenziazione se selezionata (bordo scuro marrone sui lati)
            if (selezionata) {
                val bordoSel = Color(0xFF9B6B43)
                drawRect(bordoSel, Offset(0f, u2), Size(u, maxOf(0f, size.height - u * 4f)))
                drawRect(bordoSel, Offset(size.width - u, u2), Size(u, maxOf(0f, size.height - u * 4f)))
                drawRect(bordoSel, Offset(u, 0f), Size(maxOf(0f, size.width - u2), u))
                drawRect(bordoSel, Offset(u, size.height - u), Size(maxOf(0f, size.width - u2), u))
            }
        }
    } else {
        modifier
            .background(coloreSfondoClassico)
            .border(2.dp, Color(PixelPalette.CONTORNO))
    }

    Box(
        modifier = boxModifier,
        contentAlignment = contentAlignment,
        content = content
    )
}

/**
 * Costanti di layout e stile per le caselle dell'Orario, fedeli a shiba_caselle.png.
 */
object OrarioStileConfig {
    val LARGHEZZA_CASELLA_ORA_DP: Dp = 48.dp
    val ALTEZZA_CASELLA_DP: Dp = 38.dp
    val SPACING_CASELLE_DP: Dp = 6.dp
    val PADDING_ORIZZONTALE_MATERIA_DP: Dp = 10.dp
}
