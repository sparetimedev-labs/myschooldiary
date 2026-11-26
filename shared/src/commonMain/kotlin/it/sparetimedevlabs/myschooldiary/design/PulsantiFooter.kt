package it.sparetimedevlabs.myschooldiary.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.sparetimedevlabs.myschooldiary.tutorial.tutorialTarget

@Composable
fun HamburgerMenuButton(
    attivo: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    PulsanteIconaFooter(
        attivo = attivo,
        onClick = onClick,
        testTag = "btn_hamburger_menu",
        tutorialTarget = "btn_menu",
        modifier = modifier
    ) { usaShiba ->
        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val barColor = if (usaShiba) Color(0xFF423C38) else Color(PixelPalette.CONTORNO)
            repeat(3) {
                Box(
                    modifier = Modifier
                        .width(22.dp)
                        .height(4.dp)
                        .background(barColor)
                )
            }
        }
    }
}

@Composable
fun CalendarioButton(
    attivo: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    PulsanteIconaFooter(
        attivo = attivo,
        onClick = onClick,
        testTag = "btn_calendario",
        tutorialTarget = "btn_calendario",
        modifier = modifier
    ) { usaShiba ->
        Canvas(modifier = Modifier.size(24.dp)) {
            val contorno = if (usaShiba) Color(0xFF2B231D) else Color(PixelPalette.CONTORNO)
            val giallo = if (usaShiba) Color(0xFFE5B93C) else Color(PixelPalette.TAB_ATTIVO_GIALLO)
            val bianco = if (usaShiba) Color(0xFFFDF7EC) else Color.White

            val w = size.width
            val u = w / 12f

            // Anelli superiori
            drawRect(contorno, topLeft = Offset(2f * u, 0f), size = Size(2f * u, 3f * u))
            drawRect(contorno, topLeft = Offset(8f * u, 0f), size = Size(2f * u, 3f * u))

            // Bordo esterno calendario
            drawRect(contorno, topLeft = Offset(1f * u, 2f * u), size = Size(10f * u, 10f * u))

            // Intestazione gialla
            drawRect(giallo, topLeft = Offset(2f * u, 3f * u), size = Size(8f * u, 2.5f * u))

            // Linea di divisione
            drawRect(contorno, topLeft = Offset(1f * u, 5.5f * u), size = Size(10f * u, 0.8f * u))

            // Corpo bianco
            drawRect(bianco, topLeft = Offset(2f * u, 6.3f * u), size = Size(8f * u, 4.7f * u))

            // 4 celle del calendario (2x2)
            drawRect(contorno, topLeft = Offset(3f * u, 7.3f * u), size = Size(1.7f * u, 1.5f * u))
            drawRect(contorno, topLeft = Offset(7.3f * u, 7.3f * u), size = Size(1.7f * u, 1.5f * u))
            drawRect(contorno, topLeft = Offset(3f * u, 9.3f * u), size = Size(1.7f * u, 1.5f * u))
            drawRect(contorno, topLeft = Offset(7.3f * u, 9.3f * u), size = Size(1.7f * u, 1.5f * u))
        }
    }
}

@Composable
fun ZainoButton(
    attivo: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    PulsanteIconaFooter(
        attivo = attivo,
        onClick = onClick,
        testTag = "btn_zaino",
        tutorialTarget = "btn_zaino",
        modifier = modifier
    ) {
        Canvas(modifier = Modifier.size(24.dp)) {
            val sprite = CatalogoSprite.IconaZaino
            val geom = sprite.geometriaIn(size.width, size.height)
            sprite.disegna(this, geom.offsetX, geom.offsetY, geom.scala) { c ->
                CatalogoSprite.coloreIcona(sprite, c)
            }
        }
    }
}

@Composable
fun DomaniButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    PulsanteTestoFooter(
        testo = "DOMANI",
        testTag = "btn_domani",
        onClick = onClick,
        modifier = modifier,
        paddingOrizzontale = 20.dp,
        minWidth = 96.dp
    )
}

@Composable
fun CondividiButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compatto: Boolean? = null
) {
    val isFooterCompact = LocalFooterCompact.current
    val usaCompatto = compatto ?: isFooterCompact

    if (usaCompatto) {
        PulsanteIconaFooter(
            attivo = false,
            onClick = onClick,
            testTag = "btn_condividi",
            modifier = modifier
        ) {
            Canvas(modifier = Modifier.size(24.dp)) {
                val sprite = CatalogoSprite.IconaCondividi
                val geom = sprite.geometriaIn(size.width, size.height)
                sprite.disegna(this, geom.offsetX, geom.offsetY, geom.scala) { c ->
                    CatalogoSprite.coloreIcona(sprite, c)
                }
            }
        }
    } else {
        PulsanteTestoFooter(
            testo = "CONDIVIDI",
            testTag = "btn_condividi",
            onClick = onClick,
            modifier = modifier,
            paddingOrizzontale = 14.dp
        )
    }
}

@Composable
private fun PulsanteIconaFooter(
    attivo: Boolean,
    onClick: () -> Unit,
    testTag: String,
    tutorialTarget: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable (usaShiba: Boolean) -> Unit
) {
    val usaShiba = StileDiarioCorrente.stile.usaFooterIncorniciato
    val coloreTasto = if (usaShiba) TemaShibaInu.COLORE_PULSANTE_ICONA_CREMA else PixelPalette.PULSANTE_PANNELLO_CHIARO
    val coloreBevel = if (usaShiba) TemaShibaInu.COLORE_PULSANTE_ICONA_BEVEL else PixelPalette.PULSANTE_CHIARO_BEVEL

    val baseModifier = modifier
        .let { if (tutorialTarget != null) it.tutorialTarget(tutorialTarget) else it }
        .testTag(testTag)
        .size(48.dp)

    PixelRetroButton(
        attivo = attivo,
        onClick = onClick,
        modifier = baseModifier,
        colore = coloreTasto,
        coloreBevel = coloreBevel
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            content(usaShiba)
        }
    }
}

@Composable
private fun PulsanteTestoFooter(
    testo: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    paddingOrizzontale: Dp = 14.dp,
    minWidth: Dp? = null
) {
    val usaShiba = StileDiarioCorrente.stile.usaFooterIncorniciato
    val coloreFondo = if (usaShiba) TemaShibaInu.COLORE_PULSANTE_NEUTRO else PixelPalette.TAB_ATTIVO_GIALLO
    val coloreBevel = if (usaShiba) TemaShibaInu.COLORE_PULSANTE_NEUTRO_BEVEL else PixelPalette.OGGI_BEVEL_OCRA
    val coloreChiaro = if (usaShiba) TemaShibaInu.COLORE_PULSANTE_NEUTRO_LUCE else null
    val coloreContorno = if (usaShiba) TemaShibaInu.COLORE_PULSANTE_NEUTRO_BORDO else PixelPalette.CONTORNO
    val coloreTesto = if (usaShiba) Color(PixelPalette.TESTO) else Color(PixelPalette.CONTORNO)

    val baseModifier = modifier
        .testTag(testTag)
        .height(48.dp)
        .let { if (minWidth != null) it.defaultMinSize(minWidth = minWidth) else it }

    PixelRetroButton(
        attivo = false,
        onClick = onClick,
        modifier = baseModifier,
        colore = coloreFondo,
        coloreBevel = coloreBevel,
        coloreChiaro = coloreChiaro,
        coloreContorno = coloreContorno
    ) {
        Box(
            modifier = Modifier.padding(horizontal = paddingOrizzontale),
            contentAlignment = Alignment.Center
        ) {
            if (usaShiba) {
                TestoPixelNitido(
                    text = testo,
                    color = coloreTesto,
                    targetFontSizeSp = UiFontSizes.testoPulsante,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Text(
                    text = testo,
                    fontFamily = PixelFont.famiglia,
                    fontWeight = FontWeight.Bold,
                    fontSize = UiFontSizes.testoPulsante.sp,
                    color = coloreTesto,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ModificaButton(
    attivo: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val usaShiba = StileDiarioCorrente.stile.usaFooterIncorniciato
    val coloreFondo = if (usaShiba) TemaShibaInu.COLORE_PULSANTE_NEUTRO else PixelPalette.TAB_ATTIVO_GIALLO
    val coloreBevel = if (usaShiba) TemaShibaInu.COLORE_PULSANTE_NEUTRO_BEVEL else PixelPalette.OGGI_BEVEL_OCRA
    val coloreChiaro = if (usaShiba) TemaShibaInu.COLORE_PULSANTE_NEUTRO_LUCE else null
    val coloreContorno = if (usaShiba) TemaShibaInu.COLORE_PULSANTE_NEUTRO_BORDO else PixelPalette.CONTORNO
    val coloreTesto = if (usaShiba) Color(PixelPalette.TESTO) else Color(PixelPalette.CONTORNO)

    PixelRetroButton(
        attivo = attivo,
        onClick = onClick,
        modifier = modifier
            .testTag("btn_modifica")
            .height(48.dp),
        colore = coloreFondo,
        coloreBevel = coloreBevel,
        coloreChiaro = coloreChiaro,
        coloreContorno = coloreContorno
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            if (usaShiba) {
                TestoPixelNitido(
                    text = "MODIFICA",
                    color = coloreTesto,
                    targetFontSizeSp = UiFontSizes.testoPulsante,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Text(
                    text = "MODIFICA",
                    fontFamily = PixelFont.famiglia,
                    fontWeight = FontWeight.Bold,
                    fontSize = UiFontSizes.testoPulsante.sp,
                    color = coloreTesto,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
