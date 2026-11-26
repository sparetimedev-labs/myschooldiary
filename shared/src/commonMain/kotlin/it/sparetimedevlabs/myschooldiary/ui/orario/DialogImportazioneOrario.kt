package it.sparetimedevlabs.myschooldiary.ui.orario

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import it.sparetimedevlabs.myschooldiary.design.PixelFont
import it.sparetimedevlabs.myschooldiary.design.PixelPalette
import it.sparetimedevlabs.myschooldiary.design.PixelPanel
import it.sparetimedevlabs.myschooldiary.design.PixelRetroButton
import it.sparetimedevlabs.myschooldiary.design.RetroCard
import it.sparetimedevlabs.myschooldiary.design.StileDiarioCorrente
import it.sparetimedevlabs.myschooldiary.design.TemaShibaInu
import it.sparetimedevlabs.myschooldiary.design.TestoPixelNitido
import it.sparetimedevlabs.myschooldiary.design.UiFontSizes

@Composable
fun ConfermaImportazioneOrarioDialog(
    onConferma: () -> Unit,
    onAnnulla: () -> Unit,
    modifier: Modifier = Modifier
) {
    val usaStileShiba = StileDiarioCorrente.stile.mostraScrollbarFolder

    val contenutoDialog: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (usaStileShiba) {
                TestoPixelNitido(
                    text = "IMPORTA ORARIO",
                    color = Color(PixelPalette.CONTORNO),
                    targetFontSizeSp = UiFontSizes.materiaRiga,
                    fontWeight = FontWeight.Bold
                )
                TestoPixelNitido(
                    text = "Sei sicuro di voler sovrascrivere i dati?",
                    color = Color(PixelPalette.TESTO),
                    targetFontSizeSp = UiFontSizes.testoRiga,
                    modifier = Modifier.testTag("testo_conferma_sovrascrittura")
                )
            } else {
                Text(
                    text = "IMPORTA ORARIO",
                    fontFamily = PixelFont.famiglia,
                    fontWeight = FontWeight.Bold,
                    fontSize = UiFontSizes.materiaRiga.sp,
                    color = Color(PixelPalette.TAB_ATTIVO_GIALLO),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Sei sicuro di voler sovrascrivere i dati?",
                    fontFamily = PixelFont.famiglia,
                    fontWeight = FontWeight.Bold,
                    fontSize = UiFontSizes.testoRiga.sp,
                    color = Color(PixelPalette.TESTO),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("testo_conferma_sovrascrittura")
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PixelRetroButton(
                    attivo = false,
                    onClick = onAnnulla,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("btn_annulla_importazione"),
                    colore = if (usaStileShiba) TemaShibaInu.COLORE_PULSANTE_NEUTRO else PixelPalette.TAB_INATTIVO_GRIGIO,
                    coloreBevel = if (usaStileShiba) TemaShibaInu.COLORE_PULSANTE_NEUTRO_BEVEL else PixelPalette.TAB_INATTIVO_BEVEL
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        if (usaStileShiba) {
                            TestoPixelNitido(
                                text = "ANNULLA",
                                color = Color(PixelPalette.TESTO),
                                targetFontSizeSp = UiFontSizes.testoPulsante,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Text(
                                text = "ANNULLA",
                                fontFamily = PixelFont.famiglia,
                                fontWeight = FontWeight.Bold,
                                fontSize = UiFontSizes.testoPulsante.sp,
                                color = Color(PixelPalette.CONTORNO)
                            )
                        }
                    }
                }
                PixelRetroButton(
                    attivo = false,
                    onClick = onConferma,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("btn_conferma_importazione"),
                    colore = if (usaStileShiba) TemaShibaInu.COLORE_PULSANTE_NEUTRO else PixelPalette.TAB_ATTIVO_GIALLO,
                    coloreBevel = if (usaStileShiba) TemaShibaInu.COLORE_PULSANTE_NEUTRO_BEVEL else PixelPalette.OGGI_BEVEL_OCRA
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        if (usaStileShiba) {
                            TestoPixelNitido(
                                text = "CONFERMA",
                                color = Color(PixelPalette.TESTO),
                                targetFontSizeSp = UiFontSizes.testoPulsante,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Text(
                                text = "CONFERMA",
                                fontFamily = PixelFont.famiglia,
                                fontWeight = FontWeight.Bold,
                                fontSize = UiFontSizes.testoPulsante.sp,
                                color = Color(PixelPalette.CONTORNO)
                            )
                        }
                    }
                }
            }
        }
    }

    Dialog(onDismissRequest = onAnnulla) {
        if (usaStileShiba) {
            RetroCard(
                premuto = false,
                onClick = null,
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("dialog_conferma_importazione_orario")
            ) {
                contenutoDialog()
            }
        } else {
            PixelPanel(
                colore = PixelPalette.PANNELLO,
                ombra = 4f,
                modifier = modifier
                    .fillMaxWidth()
                    .border(2.dp, Color(PixelPalette.CONTORNO))
                    .testTag("dialog_conferma_importazione_orario")
            ) {
                contenutoDialog()
            }
        }
    }
}

@Composable
fun ErroreImportazioneOrarioDialog(
    messaggio: String,
    onChiudi: () -> Unit,
    modifier: Modifier = Modifier
) {
    val usaStileShiba = StileDiarioCorrente.stile.mostraScrollbarFolder

    val contenutoDialog: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (usaStileShiba) {
                TestoPixelNitido(
                    text = "ERRORE IMPORTAZIONE",
                    color = Color(PixelPalette.CONTORNO),
                    targetFontSizeSp = UiFontSizes.materiaRiga,
                    fontWeight = FontWeight.Bold
                )
                TestoPixelNitido(
                    text = messaggio,
                    color = Color(PixelPalette.TESTO),
                    targetFontSizeSp = UiFontSizes.testoRiga,
                    modifier = Modifier.testTag("testo_errore_importazione")
                )
            } else {
                Text(
                    text = "ERRORE IMPORTAZIONE",
                    fontFamily = PixelFont.famiglia,
                    fontWeight = FontWeight.Bold,
                    fontSize = UiFontSizes.materiaRiga.sp,
                    color = Color(PixelPalette.ACCENTO),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = messaggio,
                    fontFamily = PixelFont.famiglia,
                    fontSize = UiFontSizes.testoRiga.sp,
                    color = Color(PixelPalette.TESTO),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("testo_errore_importazione")
                )
            }
            PixelRetroButton(
                attivo = false,
                onClick = onChiudi,
                modifier = Modifier
                    .fillMaxWidth(0.6f)
                    .height(44.dp)
                    .testTag("btn_chiudi_errore_importazione"),
                colore = if (usaStileShiba) TemaShibaInu.COLORE_PULSANTE_NEUTRO else PixelPalette.TAB_ATTIVO_GIALLO,
                coloreBevel = if (usaStileShiba) TemaShibaInu.COLORE_PULSANTE_NEUTRO_BEVEL else PixelPalette.OGGI_BEVEL_OCRA
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (usaStileShiba) {
                        TestoPixelNitido(
                            text = "OK",
                            color = Color(PixelPalette.TESTO),
                            targetFontSizeSp = UiFontSizes.testoPulsante,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Text(
                            text = "OK",
                            fontFamily = PixelFont.famiglia,
                            fontWeight = FontWeight.Bold,
                            fontSize = UiFontSizes.testoPulsante.sp,
                            color = Color(PixelPalette.CONTORNO)
                        )
                    }
                }
            }
        }
    }

    Dialog(onDismissRequest = onChiudi) {
        if (usaStileShiba) {
            RetroCard(
                premuto = false,
                onClick = null,
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("dialog_errore_importazione_orario")
            ) {
                contenutoDialog()
            }
        } else {
            PixelPanel(
                colore = PixelPalette.PANNELLO,
                ombra = 4f,
                modifier = modifier
                    .fillMaxWidth()
                    .border(2.dp, Color(PixelPalette.CONTORNO))
                    .testTag("dialog_errore_importazione_orario")
            ) {
                contenutoDialog()
            }
        }
    }
}
