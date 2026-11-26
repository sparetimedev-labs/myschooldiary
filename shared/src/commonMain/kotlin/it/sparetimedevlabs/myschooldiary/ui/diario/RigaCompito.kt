package it.sparetimedevlabs.myschooldiary.ui.diario

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.sparetimedevlabs.myschooldiary.design.CatalogoSprite
import it.sparetimedevlabs.myschooldiary.design.Coccarda100Badge
import it.sparetimedevlabs.myschooldiary.design.MateriaChip
import it.sparetimedevlabs.myschooldiary.design.PixelFont
import it.sparetimedevlabs.myschooldiary.design.PixelPalette
import it.sparetimedevlabs.myschooldiary.design.PixelRetroButton
import it.sparetimedevlabs.myschooldiary.design.PixelSprite
import it.sparetimedevlabs.myschooldiary.design.RetroCard
import it.sparetimedevlabs.myschooldiary.design.StileDiarioCorrente
import it.sparetimedevlabs.myschooldiary.design.TemaShibaInu
import it.sparetimedevlabs.myschooldiary.design.TestoPixelColorato
import it.sparetimedevlabs.myschooldiary.design.TestoPixelNitido
import it.sparetimedevlabs.myschooldiary.design.UiFontSizes

@Composable
fun RigaCompito(
    riga: RigaCompitoUi,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    sprite: PixelSprite? = null,
    colore: Int = riga.profilo?.colore ?: PixelPalette.ACCENTO,
    espansa: Boolean = false,
    onToggleEspansione: () -> Unit = {},
    onSpostaPrecedente: () -> Unit = {},
    onSpostaSuccessivo: () -> Unit = {},
    onUndo: () -> Unit = {},
    onEliminaCustom: () -> Unit = {}
) {
    val compito = riga.compito
    val fatto = riga.fatto
    val isCustom = compito.custom
    val usaStileShiba = StileDiarioCorrente.stile.usaCoccarda100
    val coloreVerdeAccento = if (StileDiarioCorrente.stile.usaFooterIncorniciato) {
        Color(PixelPalette.ACCENTO)
    } else {
        Color(PixelPalette.SUCCESSO)
    }
    val spriteEffettivo = if (isCustom) CatalogoSprite.IconaStella else sprite
    val coloreChipEffettivo = if (isCustom) 0xFFFFFFFF.toInt() else colore
    val coloreGlifoEffettivo = if (isCustom) coloreVerdeAccento else null
    val coloreTitoloRetro = if (isCustom) coloreVerdeAccento else Color(colore)

    RetroCard(
        premuto = fatto,
        selezionato = fatto,
        onClick = onToggle,
        coloreSuperficie = PixelPalette.PULSANTE_PANNELLO_CHIARO,
        coloreBevel = PixelPalette.PULSANTE_CHIARO_BEVEL,
        modifier = modifier
            .fillMaxWidth()
            .testTag("riga_compito_${compito.chiave}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                MateriaChip(
                    sprite = spriteEffettivo,
                    nome = compito.materia.trim(),
                    colore = coloreChipEffettivo,
                    premuto = if (usaStileShiba) false else fatto,
                    onClick = onToggle,
                    dimensione = 26.dp,
                    mostraTimbro = false,
                    coloreGlifo = coloreGlifoEffettivo
                )
                Spacer(modifier = Modifier.width(10.dp))
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    if (usaStileShiba) {
                        TestoPixelNitido(
                            text = compito.materia.trim().uppercase(),
                            color = Color(PixelPalette.CONTORNO),
                            targetFontSizeSp = UiFontSizes.materiaRiga,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        TestoPixelColorato(
                            text = compito.materia.trim(),
                            colore = coloreTitoloRetro,
                            maxLines = 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            style = TextStyle(
                                fontFamily = PixelFont.famiglia,
                                fontWeight = FontWeight.Bold,
                                fontSize = UiFontSizes.materiaRiga.sp,
                                lineHeight = 20.sp
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (compito.docente.isNotBlank()) {
                        if (usaStileShiba) {
                            TestoPixelNitido(
                                text = compito.docente.trim().uppercase(),
                                color = Color(PixelPalette.CONTORNO),
                                targetFontSizeSp = UiFontSizes.docenteRiga,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .padding(start = 8.dp)
                                    .alpha(if (fatto) 0f else 1f)
                                    .testTag("docente_compito")
                            )
                        } else {
                            Text(
                                text = compito.docente.trim(),
                                style = TextStyle(
                                    fontFamily = PixelFont.famiglia,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = UiFontSizes.docenteRiga.sp,
                                    color = Color(0xFF6B675E)
                                ),
                                modifier = Modifier
                                    .padding(start = 8.dp)
                                    .alpha(if (fatto) 0f else 1f)
                                    .testTag("docente_compito")
                            )
                        }
                    }
                }
                if (fatto) {
                    if (usaStileShiba) {
                        Box(
                            modifier = Modifier
                                .padding(start = 6.dp)
                                .testTag("timbro_fatto"),
                            contentAlignment = Alignment.Center
                        ) {
                            Coccarda100Badge(dimensione = 42.dp)
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .graphicsLayer {
                                    rotationZ = 14f
                                    alpha = 1f
                                    compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                                }
                                .testTag("timbro_fatto"),
                            contentAlignment = Alignment.Center
                        ) {
                            TestoPixelColorato(
                                text = "FATTO",
                                colore = Color(PixelPalette.SUCCESSO),
                                style = TextStyle(
                                    fontFamily = PixelFont.famiglia,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = UiFontSizes.timbroFatto.sp
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (usaStileShiba) {
                TestoPixelNitido(
                    text = compito.testo.trim(),
                    color = Color(TemaShibaInu.COLORE_TESTO_CORPO_SHIBA),
                    targetFontSizeSp = UiFontSizes.testoRiga,
                    fontWeight = FontWeight.Normal,
                    lineHeightMultiplier = 1.05f,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Text(
                    text = compito.testo.trim(),
                    style = TextStyle(
                        fontFamily = PixelFont.famiglia,
                        fontWeight = FontWeight.Normal,
                        fontSize = UiFontSizes.testoRiga.sp,
                        lineHeight = 18.sp,
                        color = Color(PixelPalette.CONTORNO).copy(alpha = if (fatto) 0.38f else 1f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            AnimatedVisibility(visible = !fatto && espansa) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Pulsante Precedente [<-]
                        PixelRetroButton(
                            onClick = onSpostaPrecedente,
                            modifier = Modifier
                                .width(44.dp)
                                .height(38.dp)
                                .testTag("btn_compito_sx_${compito.chiave}")
                        ) {
                            Canvas(modifier = Modifier.size(16.dp)) {
                                val spr = CatalogoSprite.IconaFrecciaSx
                                val geom = spr.geometriaIn(size.width, size.height)
                                spr.disegna(this, geom.offsetX, geom.offsetY, geom.scala) { c ->
                                    CatalogoSprite.coloreIcona(spr, c)
                                }
                            }
                        }

                        if (isCustom) {
                            // Pulsante Elimina [cestino] per compiti custom
                            PixelRetroButton(
                                onClick = onEliminaCustom,
                                modifier = Modifier
                                    .width(44.dp)
                                    .height(38.dp)
                                    .testTag("btn_compito_elimina_${compito.chiave}")
                            ) {
                                Canvas(modifier = Modifier.size(16.dp)) {
                                    val spr = CatalogoSprite.IconaCestino
                                    val geom = spr.geometriaIn(size.width, size.height)
                                    spr.disegna(this, geom.offsetX, geom.offsetY, geom.scala) { c ->
                                        CatalogoSprite.coloreIcona(spr, c)
                                    }
                                }
                            }
                        } else {
                            // Pulsante Undo [undo]
                            val undoAbilitato = compito.modificato
                            PixelRetroButton(
                                onClick = onUndo,
                                modifier = Modifier
                                    .width(44.dp)
                                    .height(38.dp)
                                    .alpha(if (undoAbilitato) 1f else 0.4f)
                                    .testTag("btn_compito_undo_${compito.chiave}"),
                                enabled = undoAbilitato
                            ) {
                                Canvas(modifier = Modifier.size(16.dp)) {
                                    val spr = CatalogoSprite.IconaUndo
                                    val geom = spr.geometriaIn(size.width, size.height)
                                    spr.disegna(this, geom.offsetX, geom.offsetY, geom.scala) { c ->
                                        CatalogoSprite.coloreIcona(spr, c)
                                    }
                                }
                            }
                        }

                        // Pulsante Successivo [->]
                        PixelRetroButton(
                            onClick = onSpostaSuccessivo,
                            modifier = Modifier
                                .width(44.dp)
                                .height(38.dp)
                                .testTag("btn_compito_dx_${compito.chiave}")
                        ) {
                            Canvas(modifier = Modifier.size(16.dp)) {
                                val spr = CatalogoSprite.IconaFrecciaDx
                                val geom = spr.geometriaIn(size.width, size.height)
                                spr.disegna(this, geom.offsetX, geom.offsetY, geom.scala) { c ->
                                    CatalogoSprite.coloreIcona(spr, c)
                                }
                            }
                        }
                    }
                }
            }

            if (!fatto) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (compito.modificato) {
                        val label = compito.dataConsegnaOriginale?.let { orig ->
                            val giorno = orig.takeLast(2)
                            val mese = orig.substring(5, 7)
                            "DA $giorno/$mese"
                        } ?: "MODIFICATO"
                        TestoPixelNitido(
                            text = label,
                            color = Color(TemaShibaInu.COLORE_BORDO_CARD_NORMALE),
                            targetFontSizeSp = 14,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    Box(
                        modifier = Modifier
                            .sizeIn(minWidth = 36.dp, minHeight = 26.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onToggleEspansione() }
                            .testTag("btn_espandi_compito_${compito.chiave}"),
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
}
