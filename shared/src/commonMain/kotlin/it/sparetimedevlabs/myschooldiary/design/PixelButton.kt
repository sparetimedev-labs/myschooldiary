package it.sparetimedevlabs.myschooldiary.design

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

import androidx.compose.ui.text.font.FontWeight

@Composable
fun PixelButton(
    testo: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primario: Boolean = true,
    attivo: Boolean = false
) {
    val usaShiba = StileDiarioCorrente.stile.usaFooterIncorniciato

    val coloreFondo = when {
        usaShiba && !enabled -> TemaShibaInu.COLORE_PULSANTE_NEUTRO
        usaShiba && !primario -> TemaShibaInu.COLORE_PULSANTE_NEUTRO
        !enabled -> PixelPalette.GRIGIO_FATTO
        usaShiba && primario -> TemaShibaInu.COLORE_PULSANTE_VERDE
        else -> PixelPalette.ACCENTO
    }
    val coloreBevel = when {
        usaShiba && !enabled -> TemaShibaInu.COLORE_PULSANTE_NEUTRO_BEVEL
        usaShiba && !primario -> TemaShibaInu.COLORE_PULSANTE_NEUTRO_BEVEL
        !enabled -> null
        usaShiba && primario -> TemaShibaInu.COLORE_PULSANTE_VERDE_BEVEL
        else -> null
    }
    val coloreChiaro = when {
        usaShiba && !enabled -> null
        usaShiba && !primario -> TemaShibaInu.COLORE_PULSANTE_NEUTRO_LUCE
        !enabled -> null
        usaShiba && primario -> TemaShibaInu.COLORE_PULSANTE_VERDE_LUCE
        else -> null
    }
    val coloreContorno = when {
        usaShiba && !enabled -> TemaShibaInu.COLORE_PULSANTE_NEUTRO_BORDO
        usaShiba && primario && enabled -> TemaShibaInu.COLORE_PULSANTE_VERDE_BORDO
        usaShiba -> TemaShibaInu.COLORE_PULSANTE_NEUTRO_BORDO
        else -> PixelPalette.CONTORNO
    }
    val coloreTesto = when {
        usaShiba && !enabled -> Color(PixelPalette.TESTO_ATTENUATO)
        usaShiba && !primario -> Color(PixelPalette.TESTO)
        !enabled -> Color(PixelPalette.TESTO_ATTENUATO)
        usaShiba && primario -> Color(TemaShibaInu.COLORE_PULSANTE_VERDE_BORDO)
        else -> Color(PixelPalette.INCHIOSTRO)
    }

    PixelRetroButton(
        attivo = attivo,
        onClick = onClick,
        enabled = enabled,
        colore = coloreFondo,
        coloreBevel = coloreBevel,
        coloreChiaro = coloreChiaro,
        coloreContorno = coloreContorno,
        modifier = modifier.alpha(if (!enabled && usaShiba) 0.6f else 1f)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            if (usaShiba) {
                TestoPixelNitido(
                    text = testo,
                    color = coloreTesto,
                    targetFontSizeSp = UiFontSizes.testoPulsante,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Text(
                    text = testo,
                    style = MaterialTheme.typography.labelMedium,
                    color = coloreTesto
                )
            }
        }
    }
}
