package it.sparetimedevlabs.myschooldiary.ui.diario

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import it.sparetimedevlabs.myschooldiary.design.CalendarioButton
import it.sparetimedevlabs.myschooldiary.design.CatalogoSprite
import it.sparetimedevlabs.myschooldiary.design.ConfigScrollMetrics
import it.sparetimedevlabs.myschooldiary.design.DataHeaderFormatter
import it.sparetimedevlabs.myschooldiary.design.DiarioTab
import it.sparetimedevlabs.myschooldiary.design.DomaniButton
import it.sparetimedevlabs.myschooldiary.design.PixelButton
import it.sparetimedevlabs.myschooldiary.design.RetroFolderBox
import it.sparetimedevlabs.myschooldiary.design.RetroGameScaffold
import it.sparetimedevlabs.myschooldiary.design.StatoVuotoCompiti
import it.sparetimedevlabs.myschooldiary.design.StileDiarioCorrente
import it.sparetimedevlabs.myschooldiary.design.ZainoButton
import it.sparetimedevlabs.myschooldiary.design.rememberScrollMetrics
import it.sparetimedevlabs.myschooldiary.model.domaniScolastico
import it.sparetimedevlabs.myschooldiary.ui.settimana.SettimanaContenuto
import it.sparetimedevlabs.myschooldiary.ui.settimana.SettimanaUiState
import it.sparetimedevlabs.myschooldiary.ui.settimana.SettimanaViewModel
import kotlinx.datetime.LocalDate

@Composable
fun DiarioScreen(
    viewModel: DiarioViewModel,
    modifier: Modifier = Modifier,
    settimanaViewModel: SettimanaViewModel? = null,
    tabIniziale: DiarioTab = DiarioTab.GIORNO,
    onTabSelezionata: (DiarioTab) -> Unit = {},
    onPassaASettimana: () -> Unit = {},
    onApriMenu: () -> Unit = {},
    menuAttivo: Boolean = false,
    calendarioAttivo: Boolean = false,
    onToggleCalendario: () -> Unit = {},
    zainoAttivo: Boolean = false,
    onToggleZaino: () -> Unit = {}
) {
    val stato by viewModel.stato.collectAsState()
    val giorno by viewModel.giorno.collectAsState()
    val chiaveEspansa by viewModel.chiaveEspansa.collectAsState()
    val statoSettimana = settimanaViewModel?.stato?.collectAsState()?.value ?: SettimanaUiState.NonPronto

    LaunchedEffect(giorno) {
        settimanaViewModel?.selezionaSettimana(giorno)
    }

    DiarioScreen(
        stato = stato,
        statoSettimana = statoSettimana,
        giornoCorrente = giorno,
        tabIniziale = tabIniziale,
        onTabSelezionata = onTabSelezionata,
        onGiornoSelezionato = {
            viewModel.selezionaGiorno(it)
            settimanaViewModel?.selezionaSettimana(it)
        },
        onAlternaFatto = { viewModel.alternaFatto(it) },
        onSincronizzaOra = { viewModel.sincronizzaOra() },
        onPassaASettimana = onPassaASettimana,
        onApriMenu = onApriMenu,
        menuAttivo = menuAttivo,
        calendarioAttivo = calendarioAttivo,
        onToggleCalendario = onToggleCalendario,
        zainoAttivo = zainoAttivo,
        onToggleZaino = onToggleZaino,
        chiaveEspansa = chiaveEspansa,
        onToggleEspansione = { viewModel.toggleEspansione(it) },
        onSpostaPrecedente = { viewModel.spostaCompitoGiornoPrecedente(it) },
        onSpostaSuccessivo = { viewModel.spostaCompitoGiornoSuccessivo(it) },
        onUndo = { viewModel.ripristinaCompito(it) },
        inserisciCompitoEspanso = chiaveEspansa == DiarioViewModel.CHIAVE_INSERISCI_COMPITO,
        onToggleInserisciCompito = { viewModel.toggleEspansione(DiarioViewModel.CHIAVE_INSERISCI_COMPITO) },
        onSalvaCompitoCustom = { viewModel.aggiungiCompitoCustom(it) },
        onEliminaCompitoCustom = { viewModel.eliminaCompitoCustom(it) },
        modifier = modifier
    )
}

@Composable
fun DiarioScreen(
    stato: DiarioUiState,
    modifier: Modifier = Modifier,
    statoSettimana: SettimanaUiState = SettimanaUiState.NonPronto,
    giornoCorrente: LocalDate = domaniScolastico(),
    tabIniziale: DiarioTab = DiarioTab.GIORNO,
    tabAttiva: DiarioTab? = null,
    onTabSelezionata: ((DiarioTab) -> Unit)? = null,
    onGiornoSelezionato: (LocalDate) -> Unit = {},
    onAlternaFatto: (String) -> Unit = {},
    onSincronizzaOra: () -> Unit = {},
    onPassaASettimana: () -> Unit = {},
    onApriMenu: () -> Unit = {},
    menuAttivo: Boolean = false,
    calendarioAttivo: Boolean = false,
    onToggleCalendario: () -> Unit = {},
    zainoAttivo: Boolean = false,
    onToggleZaino: () -> Unit = {},
    chiaveEspansa: String? = null,
    onToggleEspansione: (String) -> Unit = {},
    onSpostaPrecedente: (String) -> Unit = {},
    onSpostaSuccessivo: (String) -> Unit = {},
    onUndo: (String) -> Unit = {},
    inserisciCompitoEspanso: Boolean? = null,
    onToggleInserisciCompito: (() -> Unit)? = null,
    onSalvaCompitoCustom: (String) -> Unit = {},
    onEliminaCompitoCustom: (String) -> Unit = {}
) {
    val giorno = when (stato) {
        is DiarioUiState.Contenuto -> stato.giorno
        else -> giornoCorrente
    }

    var inserisciCompitoEspansoInterno by remember(giorno) { mutableStateOf(false) }
    var testoCompitoCustom by remember(giorno) { mutableStateOf("") }
    val inserisciEspansoEffettivo = inserisciCompitoEspanso ?: inserisciCompitoEspansoInterno
    val toggleInserisciEffettivo: () -> Unit = onToggleInserisciCompito ?: {
        inserisciCompitoEspansoInterno = !inserisciCompitoEspansoInterno
    }
    val collassaInserisciEffettivo: () -> Unit = {
        if (onToggleInserisciCompito != null) {
            if (inserisciEspansoEffettivo) onToggleInserisciCompito()
        } else {
            inserisciCompitoEspansoInterno = false
        }
    }

    var tabInterna by remember(tabIniziale) { mutableStateOf(tabIniziale) }
    val tabEffettiva = tabAttiva ?: tabInterna
    val onTabEffettiva: (DiarioTab) -> Unit = { nuovaTab ->
        tabInterna = nuovaTab
        onTabSelezionata?.invoke(nuovaTab)
        if (nuovaTab == DiarioTab.SETTIMANA) {
            onPassaASettimana()
        }
    }

    val listState = rememberLazyListState()
    val (scrollProgress, scrollThumbFraction) = listState.rememberScrollMetrics(CONFIG_SCROLL)
    val imeBottomPx = WindowInsets.ime.getBottom(LocalDensity.current)
    var eraInserisciEspanso by remember { mutableStateOf(false) }
    var ultimoImeBottomPx by remember { mutableIntStateOf(0) }

    LaunchedEffect(tabEffettiva, inserisciEspansoEffettivo, imeBottomPx) {
        val appenaEspansa = inserisciEspansoEffettivo && !eraInserisciEspanso
        val imeInApertura = imeBottomPx > ultimoImeBottomPx
        eraInserisciEspanso = inserisciEspansoEffettivo
        ultimoImeBottomPx = imeBottomPx

        if (tabEffettiva == DiarioTab.GIORNO && inserisciEspansoEffettivo && (appenaEspansa || imeInApertura)) {
            val targetIndex = when (stato) {
                is DiarioUiState.Contenuto -> stato.righe.size
                is DiarioUiState.Vuoto -> 1
                else -> null
            }
            if (targetIndex != null) {
                if (imeBottomPx > 0) {
                    listState.scrollToItem(targetIndex)
                } else {
                    listState.animateScrollToItem(targetIndex)
                    delay(300)
                    listState.scrollToItem(targetIndex)
                }
            }
        }
    }

    RetroGameScaffold(
        titolo = "DIARIO",
        dataTesto = DataHeaderFormatter.formatta(giorno),
        modifier = modifier.testTag("schermata_diario"),
        usaFramePredefinito = false,
        footerAzioniSinistra = {
            CalendarioButton(
                attivo = calendarioAttivo,
                onClick = onToggleCalendario
            )
            ZainoButton(
                attivo = zainoAttivo,
                onClick = onToggleZaino
            )
            DomaniButton(
                onClick = { onGiornoSelezionato(domaniScolastico()) }
            )
        },
        onApriMenu = onApriMenu,
        menuAttivo = menuAttivo
    ) {
        RetroFolderBox(
            tabAttiva = tabEffettiva,
            onTabSelezionata = onTabEffettiva,
            scrollProgress = scrollProgress,
            scrollThumbFraction = scrollThumbFraction,
            modifier = Modifier.fillMaxSize()
        ) {
            when (tabEffettiva) {
                DiarioTab.GIORNO -> {
                    Box(modifier = Modifier.fillMaxSize()) {
                        when (stato) {
                            is DiarioUiState.MaiSincronizzato, is DiarioUiState.InCorso -> {
                                Box(modifier = Modifier.fillMaxSize())
                            }
                            is DiarioUiState.Vuoto -> {
                                val usaStileShiba = StileDiarioCorrente.stile.mostraScrollbarFolder
                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    item(key = "stato_vuoto") {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 32.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            StatoVuotoCompiti(
                                                messaggio = "Nessun compito per questa data",
                                                usaStileShiba = usaStileShiba
                                            )
                                            Spacer(modifier = Modifier.height(16.dp))
                                            PixelButton(
                                                testo = "Sincronizza ora",
                                                onClick = onSincronizzaOra,
                                                modifier = Modifier.testTag("btn_sincronizza_ora")
                                            )
                                        }
                                    }
                                    item(key = "inserisci_compito") {
                                        RigaInserisciCompito(
                                            espansa = inserisciEspansoEffettivo,
                                            onToggleEspansione = toggleInserisciEffettivo,
                                            testo = testoCompitoCustom,
                                            onTestoChange = { testoCompitoCustom = it },
                                            onAnnulla = {
                                                testoCompitoCustom = ""
                                                collassaInserisciEffettivo()
                                            },
                                            onSalva = { testoPulito ->
                                                testoCompitoCustom = ""
                                                collassaInserisciEffettivo()
                                                onSalvaCompitoCustom(testoPulito)
                                            }
                                        )
                                    }
                                }
                            }
                            is DiarioUiState.Contenuto -> {
                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(stato.righe, key = { it.compito.chiave }) { riga ->
                                        val sprite = riga.profilo?.icona?.let { CatalogoSprite.perNome(it) }
                                        RigaCompito(
                                            riga = riga,
                                            sprite = sprite,
                                            espansa = riga.compito.chiave == chiaveEspansa,
                                            onToggle = { onAlternaFatto(riga.compito.chiave) },
                                            onToggleEspansione = { onToggleEspansione(riga.compito.chiave) },
                                            onSpostaPrecedente = { onSpostaPrecedente(riga.compito.chiave) },
                                            onSpostaSuccessivo = { onSpostaSuccessivo(riga.compito.chiave) },
                                            onUndo = { onUndo(riga.compito.chiave) },
                                            onEliminaCustom = { onEliminaCompitoCustom(riga.compito.chiave) }
                                        )
                                    }
                                    item(key = "inserisci_compito") {
                                        RigaInserisciCompito(
                                            espansa = inserisciEspansoEffettivo,
                                            onToggleEspansione = toggleInserisciEffettivo,
                                            testo = testoCompitoCustom,
                                            onTestoChange = { testoCompitoCustom = it },
                                            onAnnulla = {
                                                testoCompitoCustom = ""
                                                collassaInserisciEffettivo()
                                            },
                                            onSalva = { testoPulito ->
                                                testoCompitoCustom = ""
                                                collassaInserisciEffettivo()
                                                onSalvaCompitoCustom(testoPulito)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                DiarioTab.SETTIMANA -> {
                    SettimanaContenuto(
                        stato = statoSettimana,
                        onPassaAGiorno = { dataGiorno ->
                            onGiornoSelezionato(dataGiorno)
                            onTabEffettiva(DiarioTab.GIORNO)
                        },
                        onSincronizzaOra = onSincronizzaOra,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

private val CONFIG_SCROLL = ConfigScrollMetrics(
    thumbMin = 0.18f,
    thumbMax = 0.75f,
    thumbDefault = 0.28f,
    usaOffsetPixel = false
)
