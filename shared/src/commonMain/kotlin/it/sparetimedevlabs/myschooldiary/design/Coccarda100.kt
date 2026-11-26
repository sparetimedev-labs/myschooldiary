package it.sparetimedevlabs.myschooldiary.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Coccarda / rosetta pixel-art verde con scritta "100%" che sostituisce il timbro "FATTO"
 * nel tema Shiba Inu (di dimensione compatta per integrarsi nell'intestazione della card).
 */
object Coccarda100 {
    private const val VERDE_BORDO = 0xFF56702E.toInt()      // D
    private const val VERDE_MEDIO = 0xFF7E9A46.toInt()      // M
    private const val VERDE_CHIARO = 0xFFA8C062.toInt()     // L
    private const val VERDE_LUCE = 0xFFC5DC82.toInt()       // H

    val SPRITE = PixelSprite(
        nome = "coccarda_100",
        griglia = listOf(
            // 012345678901234567890123 (24 colonne)
            "......DD..DDDD..DD......", // 0
            "....DDMMDDDDDDDDMMDD....", // 1
            "...DMMLLLLHHHHLLLLMMD...", // 2
            "..DMLLHHHHHHHHHHHHLLMD..", // 3
            ".DMLLHLLLLLLLLLLLLHLLMD.", // 4
            ".DMLHLLLLLLLLLLLLLLHLMD.", // 5
            "DMLLHLLLLLLLLLLLLLLHLLMD", // 6
            "DMLLLLLLLLLLLLLLLLLLLLMD", // 7
            "DMLHLLLLLLLLLLLLLLLLHLMD", // 8
            "DMLLLLLLLLLLLLLLLLLLLLMD", // 9
            "DMLLLLLLLLLLLLLLLLLLLLMD", // 10
            "DMLHLLLLLLLLLLLLLLLLHLMD", // 11
            "DMLLLLLLLLLLLLLLLLLLLLMD", // 12
            "DMLLHLLLLLLLLLLLLLLHLLMD", // 13
            ".DMLHLLLLLLLLLLLLLLHLMD.", // 14
            ".DMLLMMMMMMMMMMMMMMLLMD.", // 15
            "..DMMMMMMMMMMMMMMMMMMD..", // 16
            "...DDMMMMDDDDDDMMMMDD...", // 17
            "....DDDDD......DDDDD....", // 18
            "...DMMMMD......DMMMMD...", // 19
            "..DMMMMMD......DMMMMMD..", // 20
            "..DMMMMD........DMMMMD..", // 21
            "..DMD.DD........DD.DMD..", // 22
            "..DD................DD.."  // 23
        )
    )

    fun colorePixel(c: Char): Color = when (c) {
        'D' -> Color(VERDE_BORDO)
        'M' -> Color(VERDE_MEDIO)
        'L' -> Color(VERDE_CHIARO)
        'H' -> Color(VERDE_LUCE)
        else -> Color.Transparent
    }
}

@Composable
fun Coccarda100Badge(
    modifier: Modifier = Modifier,
    dimensione: Dp = 44.dp
) {
    Box(
        modifier = modifier.size(dimensione),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val sprite = Coccarda100.SPRITE
            val geom = sprite.geometriaIn(size.width, size.height)
            sprite.disegna(this, geom.offsetX, geom.offsetY, geom.scala) { c ->
                Coccarda100.colorePixel(c)
            }
        }
        val stileTestoBase = TextStyle(
            fontFamily = PixelFont.famiglia,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        )
        // Contorno verde scuro + riempimento bianco per "100%"
        Text(
            text = "100%",
            color = Color(0xFF3E541C),
            style = stileTestoBase.copy(
                drawStyle = Stroke(width = 3.5f)
            ),
            modifier = Modifier.offset(y = (-3).dp)
        )
        Text(
            text = "100%",
            color = Color.White,
            style = stileTestoBase,
            modifier = Modifier.offset(y = (-3).dp)
        )
    }
}
