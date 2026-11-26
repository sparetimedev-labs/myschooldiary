package it.sparetimedevlabs.myschooldiary.tutorial

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.sparetimedevlabs.myschooldiary.design.PixelFont
import it.sparetimedevlabs.myschooldiary.design.TestoPixelColorato
import kotlinx.coroutines.delay
import myschooldiary.shared.generated.resources.Res
import myschooldiary.shared.generated.resources.haru_dialog
import org.jetbrains.compose.resources.imageResource

private const val MS_PER_CARATTERE = 35L

/**
 * Calcola in modo puro il numero di caratteri visibili in base al tempo trascorso.
 */
fun caratteriVisibili(
    testo: String,
    trascorsoMs: Long,
    msPerCarattere: Long = MS_PER_CARATTERE
): Int {
    if (trascorsoMs <= 0L || testo.isEmpty()) return 0
    if (msPerCarattere <= 0L) return testo.length
    val calcolati = (trascorsoMs / msPerCarattere).toInt()
    return calcolati.coerceIn(0, testo.length)
}

/**
 * Dialog in pixel art con la mascotte Haru (lo Shiba Inu).
 */
@Composable
fun HaruDialog(
    testo: String,
    chiaveAnimazione: Any,
    onTocco: () -> Unit,
    modifier: Modifier = Modifier
) {
    var completatoManualmente by remember(chiaveAnimazione, testo) { mutableStateOf(false) }
    var trascorsoMs by remember(chiaveAnimazione, testo) { mutableLongStateOf(0L) }
    val durataTotaleMs = remember(testo) { testo.length * MS_PER_CARATTERE }

    LaunchedEffect(chiaveAnimazione, testo) {
        completatoManualmente = false
        trascorsoMs = 0L
        val passoMs = MS_PER_CARATTERE
        while (trascorsoMs < durataTotaleMs && !completatoManualmente) {
            delay(passoMs)
            trascorsoMs = minOf(durataTotaleMs, trascorsoMs + passoMs)
        }
    }

    val numCaratteri = remember(completatoManualmente, trascorsoMs, testo) {
        if (completatoManualmente) testo.length
        else caratteriVisibili(testo, trascorsoMs)
    }
    val isCompleto = numCaratteri >= testo.length
    val testoMostrato = remember(testo, numCaratteri) { testo.take(numCaratteri) }

    BoxWithConstraints(
        modifier = modifier
            .testTag("haru_dialog")
            .semantics { contentDescription = testo }
            .aspectRatio(2560f / 848f)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    if (!isCompleto) {
                        completatoManualmente = true
                    } else {
                        onTocco()
                    }
                }
            )
    ) {
        val larghezza = maxWidth
        val altezza = maxHeight

        Image(
            bitmap = imageResource(Res.drawable.haru_dialog),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            filterQuality = FilterQuality.None,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .offset(x = larghezza * 0.26f, y = altezza * 0.10f)
                .size(width = larghezza * 0.70f, height = altezza * 0.78f),
            contentAlignment = Alignment.TopStart
        ) {
            TestoPixelColorato(
                text = testoMostrato,
                colore = Color(0xFF5A3A1E),
                style = TextStyle(
                    fontFamily = PixelFont.famigliaShiba,
                    fontSize = 22.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Normal
                ),
                coloreOmbra = Color.Transparent,
                offsetOmbra = 0.dp,
                maxLines = 5,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
