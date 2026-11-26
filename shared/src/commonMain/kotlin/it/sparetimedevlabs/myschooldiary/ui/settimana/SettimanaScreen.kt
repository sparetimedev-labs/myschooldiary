package it.sparetimedevlabs.myschooldiary.ui.settimana

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.sparetimedevlabs.myschooldiary.design.CatalogoSprite
import it.sparetimedevlabs.myschooldiary.design.PixelButton
import it.sparetimedevlabs.myschooldiary.design.PixelFont
import it.sparetimedevlabs.myschooldiary.design.PixelPalette
import it.sparetimedevlabs.myschooldiary.design.RetroCard
import it.sparetimedevlabs.myschooldiary.design.StatoVuotoCompiti
import it.sparetimedevlabs.myschooldiary.design.StileDiarioCorrente
import it.sparetimedevlabs.myschooldiary.design.TestoPixelNitido
import it.sparetimedevlabs.myschooldiary.design.UiFontSizes
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import kotlinx.datetime.LocalDate

@Composable
fun SettimanaScreen(
    viewModel: SettimanaViewModel,
    onPassaAGiorno: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    onApriMenu: () -> Unit = {},
    menuAttivo: Boolean = false,
    onSincronizzaOra: () -> Unit = {}
) {
    val stato by viewModel.stato.collectAsState()
    SettimanaContenuto(
        stato = stato,
        onPassaAGiorno = onPassaAGiorno,
        modifier = modifier,
        onSincronizzaOra = onSincronizzaOra
    )
}

@Composable
fun SettimanaContenuto(
    stato: SettimanaUiState,
    onPassaAGiorno: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    onSincronizzaOra: () -> Unit = {}
) {
    when (stato) {
        is SettimanaUiState.NonPronto -> {
            Box(modifier = modifier.fillMaxSize())
        }
        is SettimanaUiState.Contenuto -> {
            if (stato.vuota) {
                val usaStileShiba = StileDiarioCorrente.stile.mostraScrollbarFolder
                Column(
                    modifier = modifier
                        .fillMaxSize()
                        .padding(top = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    StatoVuotoCompiti(
                        messaggio = "Nessun compito questa settimana",
                        usaStileShiba = usaStileShiba
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    PixelButton(
                        testo = "Sincronizza ora",
                        onClick = onSincronizzaOra
                    )
                }
            } else {
                GrigliaSettimana(
                    giorni = stato.giorni,
                    onPassaAGiorno = onPassaAGiorno,
                    modifier = modifier
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GrigliaSettimana(
    giorni: List<GiornoUi>,
    onPassaAGiorno: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val usaStileShiba = StileDiarioCorrente.stile.usaCoccarda100

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        giorni.forEach { giorno ->
            val coloreSuperficie = if (giorno.oggi && !usaStileShiba) {
                PixelPalette.TAB_ATTIVO_GIALLO
            } else {
                PixelPalette.PULSANTE_PANNELLO_CHIARO
            }
            val coloreBevel = if (giorno.oggi && !usaStileShiba) {
                PixelPalette.OGGI_BEVEL_OCRA
            } else {
                PixelPalette.PULSANTE_CHIARO_BEVEL
            }
            val testTagMod = if (giorno.oggi) {
                Modifier.testTag("giorno_oggi")
            } else {
                Modifier
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(testTagMod)
            ) {
                RetroCard(
                    premuto = false,
                    selezionato = giorno.oggi,
                    coloreSuperficie = coloreSuperficie,
                    coloreBevel = coloreBevel,
                    onClick = { onPassaAGiorno(giorno.data) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pannello_giorno_${giorno.data}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(48.dp)
                        ) {
                            if (usaStileShiba) {
                                TestoPixelNitido(
                                    text = giorno.etichetta,
                                    color = Color(PixelPalette.CONTORNO),
                                    targetFontSizeSp = UiFontSizes.giornoSettimanaHeader,
                                    fontWeight = FontWeight.Bold
                                )
                                TestoPixelNitido(
                                    text = giorno.data.dayOfMonth.toString(),
                                    color = Color(PixelPalette.TESTO_ATTENUATO),
                                    targetFontSizeSp = UiFontSizes.materiaSettimana,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Text(
                                    text = giorno.etichetta,
                                    style = TextStyle(
                                        fontFamily = PixelFont.famiglia,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = UiFontSizes.giornoSettimanaHeader.sp,
                                        color = Color(PixelPalette.CONTORNO)
                                    )
                                )
                                Text(
                                    text = giorno.data.dayOfMonth.toString(),
                                    style = TextStyle(
                                        fontFamily = PixelFont.famiglia,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = UiFontSizes.materiaSettimana.sp,
                                        color = Color(0xFF6B675E)
                                    )
                                )
                            }
                        }
                        FlowRow(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            giorno.icone.forEach { icona ->
                                val sprite = icona.icona?.let { CatalogoSprite.perNome(it) }
                                IconaMateria(
                                    icona = icona,
                                    sprite = sprite
                                )
                            }
                        }
                        val tuttiFatti = giorno.fatti == giorno.totale && giorno.totale > 0
                        val coloreFatti = if (tuttiFatti) Color(PixelPalette.SUCCESSO) else Color(PixelPalette.CONTORNO)
                        if (usaStileShiba) {
                            TestoPixelNitido(
                                text = "${giorno.fatti}/${giorno.totale}",
                                color = coloreFatti,
                                targetFontSizeSp = UiFontSizes.materiaSettimana,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Text(
                                text = "${giorno.fatti}/${giorno.totale}",
                                style = TextStyle(
                                    fontFamily = PixelFont.famiglia,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = UiFontSizes.materiaSettimana.sp,
                                    color = coloreFatti
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
