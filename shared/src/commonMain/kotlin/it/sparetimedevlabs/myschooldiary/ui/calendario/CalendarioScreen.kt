package it.sparetimedevlabs.myschooldiary.ui.calendario

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.sparetimedevlabs.myschooldiary.design.CalendarioButton
import it.sparetimedevlabs.myschooldiary.design.DataHeaderFormatter
import it.sparetimedevlabs.myschooldiary.design.DomaniButton
import it.sparetimedevlabs.myschooldiary.design.RetroGameScaffold
import it.sparetimedevlabs.myschooldiary.design.StileDiarioCorrente
import it.sparetimedevlabs.myschooldiary.design.ZainoButton
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month

@Composable
fun CalendarioScreen(
    viewModel: CalendarioViewModel,
    onGiornoSelezionato: (LocalDate) -> Unit,
    onChiudiCalendario: () -> Unit,
    modifier: Modifier = Modifier,
    onVaiAZaino: () -> Unit = {},
    onVaiADomani: () -> Unit = {},
    onApriMenu: () -> Unit = {}
) {
    val stato by viewModel.stato.collectAsState()
    CalendarioScreen(
        stato = stato,
        onSelezionaTab = { viewModel.selezionaTab(it) },
        onSelezionaMese = { viewModel.selezionaMese(it) },
        onSelezionaAnno = { viewModel.selezionaAnno(it) },
        onGiornoSelezionato = onGiornoSelezionato,
        onChiudiCalendario = onChiudiCalendario,
        modifier = modifier,
        onVaiAZaino = onVaiAZaino,
        onVaiADomani = {
            viewModel.vaiADomani()
            onVaiADomani()
        },
        onApriMenu = onApriMenu
    )
}

@Composable
fun CalendarioScreen(
    stato: CalendarioUiState,
    onSelezionaTab: (CalendarioTab) -> Unit,
    onSelezionaMese: (Month) -> Unit,
    onSelezionaAnno: (Int) -> Unit,
    onGiornoSelezionato: (LocalDate) -> Unit,
    onChiudiCalendario: () -> Unit,
    modifier: Modifier = Modifier,
    onVaiAZaino: () -> Unit = {},
    onVaiADomani: () -> Unit = {},
    onApriMenu: () -> Unit = {}
) {
    val dataTesto = when (stato) {
        is CalendarioUiState.Contenuto -> DataHeaderFormatter.formatta(stato.giornoSelezionato)
        is CalendarioUiState.NonPronto -> ""
    }

    RetroGameScaffold(
        titolo = "CALENDARIO",
        dataTesto = dataTesto,
        modifier = modifier,
        usaFramePredefinito = false,
        footerAzioniSinistra = {
            CalendarioButton(
                attivo = true,
                onClick = onChiudiCalendario
            )
            ZainoButton(
                attivo = false,
                onClick = onVaiAZaino
            )
            DomaniButton(
                onClick = onVaiADomani
            )
        },
        onApriMenu = onApriMenu,
        menuAttivo = false
    ) {
        when (stato) {
            is CalendarioUiState.NonPronto -> {
                Box(modifier = Modifier.fillMaxSize())
            }
            is CalendarioUiState.Contenuto -> {
                val usaStileShiba = StileDiarioCorrente.stile.mostraScrollbarFolder
                val padH = if (usaStileShiba) 12.dp else 0.dp
                val padV = if (usaStileShiba) 4.dp else 0.dp

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = padH, vertical = padV)
                ) {
                    CalendarioTabs(
                        tabAttiva = stato.tabAttiva,
                        onTabSelezionata = onSelezionaTab,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        when (stato.tabAttiva) {
                            CalendarioTab.GIORNO -> {
                                GrigliaMeseGiorno(
                                    giorni = stato.giorni,
                                    onGiornoClick = onGiornoSelezionato,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            CalendarioTab.MESE -> {
                                GrigliaMesi(
                                    meseAttivo = stato.mese,
                                    onMeseClick = onSelezionaMese,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            CalendarioTab.ANNO -> {
                                ListaAnni(
                                    annoAttivo = stato.anno,
                                    anni = stato.anniDisponibili,
                                    onAnnoClick = onSelezionaAnno,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}


