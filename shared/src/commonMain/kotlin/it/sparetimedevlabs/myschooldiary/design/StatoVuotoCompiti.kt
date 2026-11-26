package it.sparetimedevlabs.myschooldiary.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun StatoVuotoCompiti(
    messaggio: String,
    usaStileShiba: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Canvas(modifier = Modifier.size(64.dp)) {
            val (scala, ox, oy) = SpriteVuoto.SPRITE.geometriaIn(size.width, size.height)
            SpriteVuoto.SPRITE.disegna(this, ox, oy, scala) { c ->
                if (c == 'A') Color(PixelPalette.TESTO_DIMOSTRATIVO) else Color(PixelPalette.CONTORNO)
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        if (usaStileShiba) {
            TestoPixelNitido(
                text = messaggio,
                color = Color(PixelPalette.CONTORNO),
                targetFontSizeSp = UiFontSizes.bodyMedium
            )
            Spacer(modifier = Modifier.height(4.dp))
            TestoPixelNitido(
                text = "Sincronizza per aggiornare.",
                color = Color(PixelPalette.TESTO_ATTENUATO),
                targetFontSizeSp = UiFontSizes.bodySmall
            )
        } else {
            Text(
                text = messaggio,
                color = Color(PixelPalette.TESTO_ATTENUATO),
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Sincronizza per aggiornare.",
                color = Color(PixelPalette.TESTO_ATTENUATO),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
