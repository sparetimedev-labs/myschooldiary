package it.sparetimedevlabs.myschooldiary.tutorial

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import it.sparetimedevlabs.myschooldiary.data.Sincronizzatore
import it.sparetimedevlabs.myschooldiary.design.DiarioTab
import it.sparetimedevlabs.myschooldiary.model.domaniScolastico
import it.sparetimedevlabs.myschooldiary.model.oggi
import it.sparetimedevlabs.myschooldiary.ui.AlertViewModel
import it.sparetimedevlabs.myschooldiary.ui.CalendarioScreen
import it.sparetimedevlabs.myschooldiary.ui.CalendarioViewModel
import it.sparetimedevlabs.myschooldiary.ui.DiarioScreen
import it.sparetimedevlabs.myschooldiary.ui.DiarioViewModel
import it.sparetimedevlabs.myschooldiary.ui.MenuScreen
import it.sparetimedevlabs.myschooldiary.ui.OrarioScreen
import it.sparetimedevlabs.myschooldiary.ui.OrarioViewModel
import it.sparetimedevlabs.myschooldiary.ui.SettimanaViewModel
import it.sparetimedevlabs.myschooldiary.ui.SplashScreen
import it.sparetimedevlabs.myschooldiary.ui.ZainoScreen
import it.sparetimedevlabs.myschooldiary.ui.ZainoViewModel
import it.sparetimedevlabs.myschooldiary.ui.navigazione.PlatformBackHandler

/**
 * Host del tutorial guidato con Haru.
 *
 * Utilizza [RepositoryTutorial] in memoria con dati caricati da risorse JSON e ViewModel
 * completamente isolati dai dati reali e dal database Room.
 * Mostra le schermate reali dell'applicazione all'interno del [TutorialOverlay].
 */
@Composable
fun TutorialHost(
    onFine: () -> Unit,
    modifier: Modifier = Modifier,
    datiTutorial: DatiTutorial? = null,
    copione: List<PassoTutorial>? = null
) {
    var datiCaricati by remember { mutableStateOf(datiTutorial) }
    var copioneCaricato by remember { mutableStateOf(copione) }

    LaunchedEffect(datiTutorial, copione) {
        if (datiCaricati == null) {
            datiCaricati = try {
                DatiTutorial.carica()
            } catch (_: Exception) {
                DatiTutorial.VUOTO
            }
        }
        if (copioneCaricato == null) {
            copioneCaricato = try {
                CopioneTutorial.carica()
            } catch (_: Exception) {
                emptyList()
            }
        }
    }

    val dati = datiCaricati
    val passi = copioneCaricato

    if (dati == null || passi == null) {
        return
    }

    if (passi.isEmpty()) {
        LaunchedEffect(Unit) {
            onFine()
        }
        return
    }

    PlatformBackHandler(enabled = true, onBack = onFine)

    val repository = remember(dati) { RepositoryTutorial(dati) }
    val syncManager: Sincronizzatore = remember { SyncManagerTutorial() }

    val diarioVm = remember(repository, syncManager) {
        DiarioViewModel(
            repository = repository,
            syncManager = syncManager,
            giornoIniziale = domaniScolastico()
        )
    }
    val settimanaVm = remember(repository) {
        SettimanaViewModel(
            repository = repository,
            settimanaIniziale = domaniScolastico()
        )
    }
    val calendarioVm = remember(repository) {
        CalendarioViewModel(
            repository = repository,
            dataRiferimentoIniziale = domaniScolastico()
        )
    }
    val orarioVm = remember(repository) {
        OrarioViewModel(
            repository = repository,
            dataIniziale = domaniScolastico()
        )
    }
    val zainoVm = remember(repository) {
        ZainoViewModel(
            repository = repository
        ).apply {
            impostaDataOggi(oggi())
        }
    }
    val alertVm = remember(repository) {
        AlertViewModel(repository = repository)
    }

    val stato = rememberSaveable(saver = TutorialState.Saver(passi)) {
        TutorialState(passi)
    }
    val registro = remember { RegistroBersagli() }

    var schermataAttiva by rememberSaveable { mutableStateOf(stato.passo.schermata) }

    TutorialOverlay(
        stato = stato,
        registro = registro,
        onSchermata = { schermata ->
            schermataAttiva = schermata
        },
        onFine = onFine,
        modifier = modifier
    ) {
        when (schermataAttiva) {
            "settimana" -> {
                DiarioScreen(
                    viewModel = diarioVm,
                    settimanaViewModel = settimanaVm,
                    tabIniziale = DiarioTab.SETTIMANA,
                    onTabSelezionata = {},
                    onPassaASettimana = {},
                    onApriMenu = {},
                    onToggleCalendario = {},
                    calendarioAttivo = false,
                    zainoAttivo = false,
                    onToggleZaino = {},
                    menuAttivo = false,
                    modifier = Modifier.fillMaxSize()
                )
            }
            "calendario" -> {
                CalendarioScreen(
                    viewModel = calendarioVm,
                    onGiornoSelezionato = {},
                    onChiudiCalendario = {},
                    onVaiAZaino = {},
                    onVaiADomani = {},
                    onApriMenu = {},
                    modifier = Modifier.fillMaxSize()
                )
            }
            "zaino" -> {
                ZainoScreen(
                    viewModel = zainoVm,
                    onApriMenu = {},
                    modifier = Modifier.fillMaxSize(),
                    onChiudiZaino = {},
                    onToggleCalendario = {},
                    menuAttivo = false,
                    onCondividi = null
                )
            }
            "orario" -> {
                OrarioScreen(
                    viewModel = orarioVm,
                    onApriMenu = {},
                    onChiudiOrario = {},
                    onToggleCalendario = {},
                    dataOggi = domaniScolastico(),
                    provenienzaDaMenu = false,
                    modifier = Modifier.fillMaxSize()
                )
            }
            "menu" -> {
                val badgeAlert by alertVm.badgeNonLetti.collectAsState()
                MenuScreen(
                    badgeAlert = badgeAlert,
                    onSelezionaDestinazione = {},
                    onChiudiMenu = {},
                    dataOggi = domaniScolastico(),
                    modifier = Modifier.fillMaxSize()
                )
            }
            "splash" -> {
                SplashScreen(
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                DiarioScreen(
                    viewModel = diarioVm,
                    settimanaViewModel = settimanaVm,
                    tabIniziale = DiarioTab.GIORNO,
                    onTabSelezionata = {},
                    onPassaASettimana = {},
                    onApriMenu = {},
                    onToggleCalendario = {},
                    calendarioAttivo = false,
                    zainoAttivo = false,
                    onToggleZaino = {},
                    menuAttivo = false,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
