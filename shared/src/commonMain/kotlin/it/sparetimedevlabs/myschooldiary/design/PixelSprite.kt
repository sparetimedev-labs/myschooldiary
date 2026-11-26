package it.sparetimedevlabs.myschooldiary.design

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill

data class SpriteGeometria(
    val scala: Float,
    val offsetX: Float,
    val offsetY: Float
)

class PixelSprite(
    val nome: String,
    val griglia: List<String>,
    val tag: Set<String> = setOf(nome)
) {
    init {
        require(griglia.isNotEmpty()) { "Griglia non può essere vuota" }
        val larghezzaAttesa = griglia[0].length
        require(larghezzaAttesa > 0) { "Prima riga non può essere vuota" }
        for ((index, riga) in griglia.withIndex()) {
            require(riga.length == larghezzaAttesa) { "Riga $index ha lunghezza diversa dalla prima riga" }
            for (c in riga) {
                require(c == '.' || c in 'A'..'Z') { "Carattere non ammesso: '$c'. Sono ammessi solo A-Z e ." }
            }
        }
    }

    val larghezza: Int = griglia[0].length
    val altezza: Int = griglia.size

    fun pixel(x: Int, y: Int): Char? {
        if (x < 0 || x >= larghezza || y < 0 || y >= altezza) {
            return null
        }
        return griglia[y][x]
    }

    fun geometriaIn(spazioW: Float, spazioH: Float): SpriteGeometria {
        if (spazioW <= 0f || spazioH <= 0f || larghezza <= 0 || altezza <= 0) {
            return SpriteGeometria(0f, 0f, 0f)
        }
        val scala = minOf(spazioW / larghezza, spazioH / altezza)
        val offsetX = (spazioW - larghezza * scala) / 2f
        val offsetY = (spazioH - altezza * scala) / 2f
        return SpriteGeometria(scala, offsetX, offsetY)
    }

    fun disegna(scope: DrawScope, origineX: Float, origineY: Float, scala: Float, tinta: (Char) -> Color) {
        for (y in 0 until altezza) {
            val riga = griglia[y]
            for (x in 0 until larghezza) {
                val carattere = riga[x]
                if (carattere != '.') {
                    val colore = tinta(carattere)
                    scope.drawRect(
                        color = colore,
                        topLeft = Offset(origineX + x * scala, origineY + y * scala),
                        size = Size(scala, scala),
                        style = Fill
                    )
                }
            }
        }
    }
}
