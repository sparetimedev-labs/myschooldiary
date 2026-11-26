package it.sparetimedevlabs.myschooldiary.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Campo di testo in stile retro pixel art.
 * Supporta lo stile standard e lo stile incassato (inset) del tema Shiba Inu (`text_input_fields.png`).
 */
@Composable
fun RetroTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    sprite: PixelSprite? = null,
    tintaSprite: ((Char) -> Color)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    dimensioneIcona: Dp = 24.dp,
    singleLine: Boolean = true,
    enabled: Boolean = true,
    testTag: String? = null
) {
    RetroTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = placeholder,
        modifier = modifier,
        icona = sprite?.let { spr ->
            {
                Canvas(modifier = Modifier.size(dimensioneIcona)) {
                    val geom = spr.geometriaIn(size.width, size.height)
                    spr.disegna(this, geom.offsetX, geom.offsetY, geom.scala) { c ->
                        tintaSprite?.invoke(c) ?: CatalogoSprite.coloreIcona(spr, c)
                    }
                }
            }
        },
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = singleLine,
        enabled = enabled,
        testTag = testTag
    )
}

/**
 * Sovraccarico flessibile di [RetroTextField] che accetta uno slot Composable generico per l'icona.
 */
@Composable
fun RetroTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    icona: (@Composable () -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = true,
    enabled: Boolean = true,
    testTag: String? = null
) {
    val usaIncassato = StileDiarioCorrente.stile.usaInputIncassato

    val containerModifier = if (usaIncassato) {
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .drawBehind {
                val w = size.width
                val h = size.height
                val b = 2.dp.toPx()
                val bordo = Color(TemaShibaInu.COLORE_PULSANTE_NEUTRO_BORDO)
                val ombraTop = Color(TemaShibaInu.COLORE_INPUT_OMBRA_TOP)
                val sfondo = Color(TemaShibaInu.COLORE_INPUT_SFONDO)
                val luceBottom = Color(TemaShibaInu.COLORE_INPUT_LUCE_BOTTOM)
                val angoloChiaro = Color(0xFFFAF0DF)

                // Bordo esterno scalettato a 1 gradino
                drawRect(bordo, Offset(b, 0f), Size(maxOf(0f, w - b * 2f), h))
                drawRect(bordo, Offset(0f, b), Size(w, maxOf(0f, h - b * 2f)))

                // Sfondo interno sabbia/biscotto
                drawRect(sfondo, Offset(b, b), Size(maxOf(0f, w - b * 2f), maxOf(0f, h - b * 2f)))

                // Ombra interna superiore (effetto incassato)
                drawRect(ombraTop, Offset(b, b), Size(maxOf(0f, w - b * 2f), b))

                // Luce interna inferiore e angoli bassi chiari
                drawRect(luceBottom, Offset(b, maxOf(b, h - b * 2f)), Size(maxOf(0f, w - b * 2f), b))
                drawRect(angoloChiaro, Offset(b, maxOf(b, h - b * 2f)), Size(b, b))
                drawRect(angoloChiaro, Offset(maxOf(b, w - b * 2f), maxOf(b, h - b * 2f)), Size(b, b))
            }
            .padding(horizontal = 14.dp)
    } else {
        val forma = RoundedCornerShape(8.dp)
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .background(Color.White, shape = forma)
            .border(width = 2.dp, color = Color(PixelPalette.CONTORNO), shape = forma)
            .padding(horizontal = 12.dp)
    }

    val colorePlaceholder = if (usaIncassato) {
        Color(PixelPalette.TESTO)
    } else {
        Color(PixelPalette.TESTO_DIMOSTRATIVO)
    }
    val coloreTesto = if (usaIncassato) {
        Color(PixelPalette.TESTO)
    } else {
        Color(PixelPalette.CONTORNO)
    }

    Row(
        modifier = containerModifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icona != null) {
            Box(
                modifier = Modifier.padding(end = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                icona()
            }
        }
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            if (value.isEmpty()) {
                if (usaIncassato) {
                    TestoPixelNitido(
                        text = placeholder.uppercase(),
                        color = colorePlaceholder,
                        targetFontSizeSp = UiFontSizes.inputLogin,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                } else {
                    Text(
                        text = placeholder,
                        fontFamily = PixelFont.famiglia,
                        fontWeight = FontWeight.Bold,
                        fontSize = UiFontSizes.inputLogin.sp,
                        color = colorePlaceholder,
                        maxLines = 1
                    )
                }
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
                textStyle = TextStyle(
                    fontFamily = PixelFont.famiglia,
                    fontWeight = FontWeight.Bold,
                    fontSize = UiFontSizes.inputLogin.sp,
                    color = coloreTesto
                ),
                cursorBrush = SolidColor(coloreTesto),
                singleLine = singleLine,
                enabled = enabled,
                visualTransformation = visualTransformation,
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions
            )
        }
    }
}
