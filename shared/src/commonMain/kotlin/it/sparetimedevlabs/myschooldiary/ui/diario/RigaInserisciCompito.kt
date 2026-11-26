package it.sparetimedevlabs.myschooldiary.ui.diario

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.sparetimedevlabs.myschooldiary.design.CatalogoSprite
import it.sparetimedevlabs.myschooldiary.design.MateriaChip
import it.sparetimedevlabs.myschooldiary.design.PixelButton
import it.sparetimedevlabs.myschooldiary.design.PixelFont
import it.sparetimedevlabs.myschooldiary.design.PixelPalette
import it.sparetimedevlabs.myschooldiary.design.RetroCard
import it.sparetimedevlabs.myschooldiary.design.StileDiarioCorrente
import it.sparetimedevlabs.myschooldiary.design.TemaShibaInu
import it.sparetimedevlabs.myschooldiary.design.TestoPixelColorato
import it.sparetimedevlabs.myschooldiary.design.TestoPixelNitido
import it.sparetimedevlabs.myschooldiary.design.UiFontSizes

@Composable
fun RigaInserisciCompito(
    espansa: Boolean,
    onToggleEspansione: () -> Unit,
    onSalva: (String) -> Unit,
    modifier: Modifier = Modifier,
    testo: String? = null,
    onTestoChange: ((String) -> Unit)? = null,
    onAnnulla: () -> Unit = onToggleEspansione
) {
    val usaStileShiba = StileDiarioCorrente.stile.usaCoccarda100
    val usaIncassato = StileDiarioCorrente.stile.usaInputIncassato
    val coloreVerdeAccento = if (StileDiarioCorrente.stile.usaFooterIncorniciato) {
        Color(PixelPalette.ACCENTO)
    } else {
        Color(PixelPalette.SUCCESSO)
    }

    var testoFallback by remember { mutableStateOf("") }
    val testoCorrente = testo ?: testoFallback
    val impostaTesto: (String) -> Unit = onTestoChange ?: { testoFallback = it }

    RetroCard(
        premuto = false,
        selezionato = false,
        onClick = if (!espansa) onToggleEspansione else null,
        coloreSuperficie = PixelPalette.PULSANTE_PANNELLO_CHIARO,
        coloreBevel = PixelPalette.PULSANTE_CHIARO_BEVEL,
        modifier = modifier
            .fillMaxWidth()
            .testTag("riga_inserisci_compito")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (espansa) {
                            Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onToggleEspansione() }
                        } else {
                            Modifier
                        }
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MateriaChip(
                    sprite = CatalogoSprite.IconaPiu,
                    nome = "Inserisci compito",
                    colore = 0xFFFFFFFF.toInt(),
                    premuto = false,
                    dimensione = 26.dp,
                    mostraTimbro = false,
                    coloreGlifo = coloreVerdeAccento
                )
                Spacer(modifier = Modifier.width(10.dp))
                if (usaStileShiba) {
                    TestoPixelNitido(
                        text = "INSERISCI COMPITO",
                        color = Color(PixelPalette.CONTORNO),
                        targetFontSizeSp = UiFontSizes.materiaRiga,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    TestoPixelColorato(
                        text = "INSERISCI COMPITO",
                        colore = coloreVerdeAccento,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            fontFamily = PixelFont.famiglia,
                            fontWeight = FontWeight.Bold,
                            fontSize = UiFontSizes.materiaRiga.sp,
                            lineHeight = 20.sp
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            AnimatedVisibility(visible = espansa) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(10.dp))

                    val editorContainerModifier = if (usaIncassato) {
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 84.dp)
                            .drawBehind {
                                val w = size.width
                                val h = size.height
                                val b = 2.dp.toPx()
                                val bordo = Color(TemaShibaInu.COLORE_PULSANTE_NEUTRO_BORDO)
                                val ombraTop = Color(TemaShibaInu.COLORE_INPUT_OMBRA_TOP)
                                val sfondo = Color(TemaShibaInu.COLORE_INPUT_SFONDO)
                                val luceBottom = Color(TemaShibaInu.COLORE_INPUT_LUCE_BOTTOM)
                                val angoloChiaro = Color(0xFFFAF0DF)

                                drawRect(bordo, Offset(b, 0f), Size(maxOf(0f, w - b * 2f), h))
                                drawRect(bordo, Offset(0f, b), Size(w, maxOf(0f, h - b * 2f)))
                                drawRect(sfondo, Offset(b, b), Size(maxOf(0f, w - b * 2f), maxOf(0f, h - b * 2f)))
                                drawRect(ombraTop, Offset(b, b), Size(maxOf(0f, w - b * 2f), b))
                                drawRect(luceBottom, Offset(b, maxOf(b, h - b * 2f)), Size(maxOf(0f, w - b * 2f), b))
                                drawRect(angoloChiaro, Offset(b, maxOf(b, h - b * 2f)), Size(b, b))
                                drawRect(angoloChiaro, Offset(maxOf(b, w - b * 2f), maxOf(b, h - b * 2f)), Size(b, b))
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    } else {
                        val forma = RoundedCornerShape(8.dp)
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 84.dp)
                            .background(Color.White, shape = forma)
                            .border(width = 2.dp, color = Color(PixelPalette.CONTORNO), shape = forma)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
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

                    Box(
                        modifier = editorContainerModifier,
                        contentAlignment = Alignment.TopStart
                    ) {
                        if (testoCorrente.isEmpty()) {
                            if (usaIncassato) {
                                TestoPixelNitido(
                                    text = "Scrivi il compito...",
                                    color = colorePlaceholder,
                                    targetFontSizeSp = UiFontSizes.testoRiga,
                                    fontWeight = FontWeight.Normal,
                                    maxLines = 1
                                )
                            } else {
                                Text(
                                    text = "Scrivi il compito...",
                                    fontFamily = PixelFont.famiglia,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = UiFontSizes.testoRiga.sp,
                                    color = colorePlaceholder,
                                    maxLines = 1
                                )
                            }
                        }
                        BasicTextField(
                            value = testoCorrente,
                            onValueChange = impostaTesto,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 64.dp)
                                .testTag("input_compito_custom"),
                            textStyle = TextStyle(
                                fontFamily = PixelFont.famiglia,
                                fontWeight = FontWeight.Normal,
                                fontSize = UiFontSizes.testoRiga.sp,
                                lineHeight = (UiFontSizes.testoRiga * 1.15f).sp,
                                color = coloreTesto
                            ),
                            cursorBrush = SolidColor(coloreTesto),
                            singleLine = false
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PixelButton(
                            testo = "ANNULLA",
                            primario = false,
                            onClick = {
                                impostaTesto("")
                                onAnnulla()
                            },
                            modifier = Modifier.testTag("btn_annulla_compito_custom")
                        )
                        PixelButton(
                            testo = "SALVA",
                            primario = true,
                            enabled = testoCorrente.trim().isNotEmpty(),
                            onClick = {
                                val pulito = testoCorrente.trim()
                                if (pulito.isNotEmpty()) {
                                    impostaTesto("")
                                    onSalva(pulito)
                                }
                            },
                            modifier = Modifier.testTag("btn_salva_compito_custom")
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                Box(
                    modifier = Modifier
                        .sizeIn(minWidth = 36.dp, minHeight = 26.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onToggleEspansione() }
                        .testTag("btn_espandi_inserisci_compito"),
                    contentAlignment = Alignment.Center
                ) {
                    val spr = if (espansa) CatalogoSprite.IconaFrecciaSu else CatalogoSprite.IconaFrecciaGiu
                    Canvas(modifier = Modifier.size(20.dp, 16.dp)) {
                        val geom = spr.geometriaIn(size.width, size.height)
                        spr.disegna(this, geom.offsetX, geom.offsetY, geom.scala) { c ->
                            CatalogoSprite.coloreIcona(spr, c)
                        }
                    }
                }
            }
        }
    }
}
