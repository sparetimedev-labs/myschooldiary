package it.sparetimedevlabs.myschooldiary.design

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Banner orizzontale retrò pixel art mostrato fisso in alto quando la sincronizzazione
 * fallisce.
 * Sfondo rosso, bordo inferiore pixel art a 2px (#05050C) e testo personalizzabile
 * (es. "SEI OFFLINE!", "SESSIONE SCADUTA - LOGIN", "AGGIORNA LA VERSIONE", "ERRORE").
 * Se [onClick] è fornito, il tocco invoca l'azione associata.
 */
@Composable
fun BannerOffline(
    testo: String = "SEI OFFLINE!",
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val usaStileShiba = StileDiarioCorrente.stile.mostraScrollbarFolder
    val spessoreBordo = StileDiarioCorrente.stile.spessoreBordoDp.dp

    val baseModifier = modifier
        .fillMaxWidth()
        .testTag("banner_offline")
        .background(Color(PixelPalette.ERRORE))
        .drawBehind {
            val bordoPx = spessoreBordo.toPx()
            drawRect(
                color = Color(PixelPalette.CONTORNO),
                topLeft = Offset(0f, size.height - bordoPx),
                size = Size(size.width, bordoPx)
            )
        }

    val boxModifier = if (onClick != null) {
        baseModifier.clickable(onClick = onClick)
    } else {
        baseModifier
    }

    Box(
        modifier = boxModifier
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(
                    WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                )
            )
            .padding(vertical = 8.dp, horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        if (usaStileShiba) {
            TestoPixelNitido(
                text = testo,
                color = Color(PixelPalette.PULSANTE_PANNELLO_CHIARO),
                targetFontSizeSp = UiFontSizes.materiaRiga,
                fontWeight = FontWeight.Bold
            )
        } else {
            Text(
                text = testo,
                color = Color.Black,
                fontFamily = PixelFont.famiglia,
                fontWeight = FontWeight.Bold,
                fontSize = UiFontSizes.testoRiga.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}
