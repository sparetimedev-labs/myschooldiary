package it.sparetimedevlabs.myschooldiary.design

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import kotlin.random.Random

/**
 * Pattern decorativo a pixel art per lo sfondo del tema Shiba Inu:
 * inizia con uno sprite random e alterna impronte di zampa (paw prints) e foglioline diagonali.
 */
object SfondoShiba {

    val indiceInizialeRandom: Int = Random.nextInt(2)

    val SPRITE_ZAMPA = PixelSprite(
        nome = "shiba_zampa",
        griglia = listOf(
            "...AA..AA...",
            "..AAA..AAA..",
            "..AAA..AAA..",
            "AA........AA",
            "AAA......AAA",
            "AAA..AA..AAA",
            "....AAAA....",
            "..AAAAAAAA..",
            ".AAAAAAAAAA.",
            ".AAAAAAAAAA.",
            "..AAA..AAA.."
        )
    )

    val SPRITE_FOGLIA = PixelSprite(
        nome = "shiba_foglia",
        griglia = listOf(
            ".......AAAA.",
            ".....AAAAAA.",
            "....AAAAAAA.",
            "...AAAA.AAA.",
            "..AAAA.AAAA.",
            ".AAAA.AAAAA.",
            ".AAA.AAAAAA.",
            ".AA.AAAAAA..",
            ".AAAAAAAA...",
            "..AAAAAA....",
            ".AA.........",
            "AA.........."
        )
    )

    /**
     * Restituisce lo sprite per l'elemento [indice] della serie, partendo da [indiceIniziale]
     * e alternando foglia e impronta di zampa.
     */
    fun spritePerIndice(
        indice: Int,
        indiceIniziale: Int = indiceInizialeRandom
    ): PixelSprite {
        val parita = ((indice + indiceIniziale) % 2 + 2) % 2
        return if (parita == 0) SPRITE_FOGLIA else SPRITE_ZAMPA
    }

    fun DrawScope.disegnaSfondoDecorato(
        coloreFondo: Color = Color(TemaShibaInu.palette.fondo),
        colorePattern: Color = Color(TemaShibaInu.COLORE_PATTERN_SFONDO),
        indiceIniziale: Int = indiceInizialeRandom
    ) {
        drawRect(color = coloreFondo, size = size)

        val px = 3.dp.toPx().coerceAtLeast(2f)
        val cellW = 74.dp.toPx()
        val cellH = 78.dp.toPx()
        if (cellW <= 0f || cellH <= 0f) return

        val cols = (size.width / cellW).toInt() + 2
        val rows = (size.height / cellH).toInt() + 2

        // Griglia sfalsata di foglie e impronte di zampa che si alternano partendo da uno sprite random
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val shiftX = if (r % 2 == 1) cellW * 0.45f else 0f
                val x = c * cellW + shiftX + 8.dp.toPx()
                val y = r * cellH + 14.dp.toPx()
                val sprite = spritePerIndice(r + c, indiceIniziale)
                disegnaSpriteMonocromatico(sprite, x, y, px, colorePattern)
            }
        }
    }

    private fun DrawScope.disegnaSpriteMonocromatico(
        sprite: PixelSprite,
        offsetX: Float,
        offsetY: Float,
        pixelSize: Float,
        colore: Color
    ) {
        sprite.griglia.forEachIndexed { r, riga ->
            riga.forEachIndexed { c, ch ->
                if (ch != '.') {
                    val left = offsetX + c * pixelSize
                    val top = offsetY + r * pixelSize
                    if (left < size.width && top < size.height && left + pixelSize > 0f && top + pixelSize > 0f) {
                        drawRect(
                            color = colore,
                            topLeft = Offset(left, top),
                            size = Size(pixelSize, pixelSize)
                        )
                    }
                }
            }
        }
    }
}

fun Modifier.sfondoTema(
    coloreFondo: Color,
    mostraPatternShiba: Boolean
): Modifier = this.drawBehind {
    if (mostraPatternShiba) {
        with(SfondoShiba) {
            disegnaSfondoDecorato(coloreFondo = coloreFondo)
        }
    } else {
        drawRect(color = coloreFondo, size = size)
    }
}

fun Modifier.disegnaSfondoShiba(
    coloreFondo: Color = Color(PixelPalette.FONDO)
): Modifier = sfondoTema(coloreFondo = coloreFondo, mostraPatternShiba = true)
