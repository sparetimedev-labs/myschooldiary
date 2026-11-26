package it.sparetimedevlabs.myschooldiary.ui.calendario

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.sparetimedevlabs.myschooldiary.design.IndicatoreCompiti
import it.sparetimedevlabs.myschooldiary.design.PixelFont
import it.sparetimedevlabs.myschooldiary.design.PixelPalette
import it.sparetimedevlabs.myschooldiary.design.RetroCard
import it.sparetimedevlabs.myschooldiary.design.StileDiarioCorrente
import it.sparetimedevlabs.myschooldiary.design.TestoPixelNitido
import it.sparetimedevlabs.myschooldiary.design.UiFontSizes
import it.sparetimedevlabs.myschooldiary.ui.orario.CasellaOrario
import kotlinx.datetime.LocalDate

/**
 * Griglia mensile feriale a 5 colonne (Lunedì - Venerdì) in stile retro pixel art.
 * Mostra le intestazioni L, M, M, G, V, celle per i giorni del mese con indicatori compiti,
 * ed evidenzia la data odierna.
 */
@Composable
fun GrigliaMeseGiorno(
    giorni: List<GiornoCalendarioUi>,
    onGiornoClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val usaStileShiba = StileDiarioCorrente.stile.mostraScrollbarFolder
    val intestazioni = listOf("L", "M", "M", "G", "V")
    val settimane = remember(giorni) { giorni.chunked(5) }
    val spacingOrizzontale = if (usaStileShiba) 6.dp else 4.dp

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = if (usaStileShiba) Arrangement.SpaceEvenly else Arrangement.spacedBy(4.dp)
    ) {
        // Intestazione giorni della settimana
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(spacingOrizzontale)
        ) {
            intestazioni.forEach { lettera ->
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    if (usaStileShiba) {
                        TestoPixelNitido(
                            text = lettera,
                            color = Color(PixelPalette.CONTORNO),
                            targetFontSizeSp = UiFontSizes.calendarioGiorniLettera,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Text(
                            text = lettera,
                            fontFamily = PixelFont.famiglia,
                            fontWeight = FontWeight.Bold,
                            fontSize = UiFontSizes.calendarioGiorniLettera.sp,
                            color = Color(PixelPalette.CONTORNO)
                        )
                    }
                }
            }
        }

        // Righe delle settimane
        settimane.forEach { settimana ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacingOrizzontale)
            ) {
                settimana.forEach { giorno ->
                    if (giorno.nelMese) {
                        val boxOggiModifier = if (giorno.oggi) {
                            Modifier.testTag("giorno_oggi")
                        } else {
                            Modifier
                        }
                        val boxSelezionatoModifier = if (giorno.selezionato) {
                            Modifier.testTag("giorno_selezionato")
                        } else {
                            Modifier
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .then(boxOggiModifier)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(boxSelezionatoModifier)
                            ) {
                                if (usaStileShiba) {
                                    CasellaOrario(
                                        selezionata = giorno.selezionato,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f)
                                            .clickable { onGiornoClick(giorno.data) }
                                            .testTag("cella_giorno_${giorno.data}")
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            TestoPixelNitido(
                                                text = giorno.giornoDelMese.toString(),
                                                color = Color(PixelPalette.CONTORNO),
                                                targetFontSizeSp = UiFontSizes.calendarioGiorniNumero,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            IndicatoreCompiti(
                                                stato = giorno.statoCompiti,
                                                dimensione = 6.dp
                                            )
                                        }
                                    }
                                } else {
                                    RetroCard(
                                        premuto = false,
                                        onClick = { onGiornoClick(giorno.data) },
                                        coloreSuperficie = if (giorno.selezionato) {
                                            PixelPalette.TAB_ATTIVO_GIALLO
                                        } else {
                                            PixelPalette.PULSANTE_PANNELLO_CHIARO
                                        },
                                        coloreBevel = if (giorno.selezionato) {
                                            PixelPalette.OGGI_BEVEL_OCRA
                                        } else {
                                            PixelPalette.PULSANTE_CHIARO_BEVEL
                                        },
                                        ombraMax = 3f,
                                        bevelHeight = 3.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("cella_giorno_${giorno.data}")
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = giorno.giornoDelMese.toString(),
                                                fontFamily = PixelFont.famiglia,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = UiFontSizes.calendarioGiorniNumero.sp,
                                                color = Color(PixelPalette.CONTORNO)
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            IndicatoreCompiti(
                                                stato = giorno.statoCompiti,
                                                dimensione = 6.dp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Spacer(
                            modifier = if (usaStileShiba) {
                                Modifier.weight(1f).aspectRatio(1f)
                            } else {
                                Modifier.weight(1f)
                            }
                        )
                    }
                }

                // Padding nel caso la riga abbia meno di 5 giorni
                if (settimana.size < 5) {
                    repeat(5 - settimana.size) {
                        Spacer(
                            modifier = if (usaStileShiba) {
                                Modifier.weight(1f).aspectRatio(1f)
                            } else {
                                Modifier.weight(1f)
                            }
                        )
                    }
                }
            }
        }
    }
}
