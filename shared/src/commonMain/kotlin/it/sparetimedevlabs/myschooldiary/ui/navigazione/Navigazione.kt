package it.sparetimedevlabs.myschooldiary.ui.navigazione

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import it.sparetimedevlabs.myschooldiary.data.InMemoryKeyValueStorage
import it.sparetimedevlabs.myschooldiary.design.BannerOffline
import it.sparetimedevlabs.myschooldiary.design.DiarioTab
import it.sparetimedevlabs.myschooldiary.model.domaniScolastico
import it.sparetimedevlabs.myschooldiary.model.oggi
import it.sparetimedevlabs.myschooldiary.security.SessionStore
import it.sparetimedevlabs.myschooldiary.security.leggi
import it.sparetimedevlabs.myschooldiary.tutorial.TutorialHost
import it.sparetimedevlabs.myschooldiary.tutorial.TutorialPrefs
import it.sparetimedevlabs.myschooldiary.ui.alert.AlertScreen
import it.sparetimedevlabs.myschooldiary.ui.alert.AlertViewModel
import it.sparetimedevlabs.myschooldiary.ui.calendario.CalendarioScreen
import it.sparetimedevlabs.myschooldiary.ui.calendario.CalendarioViewModel
import it.sparetimedevlabs.myschooldiary.ui.diario.DiarioScreen
import it.sparetimedevlabs.myschooldiary.ui.diario.DiarioViewModel
import it.sparetimedevlabs.myschooldiary.ui.diario.SyncBannerCategoria
import it.sparetimedevlabs.myschooldiary.ui.impostazioni.ImpostazioniScreen
import it.sparetimedevlabs.myschooldiary.ui.impostazioni.ImpostazioniViewModel
import it.sparetimedevlabs.myschooldiary.ui.login.LoginScreen
import it.sparetimedevlabs.myschooldiary.ui.login.LoginViewModel
import it.sparetimedevlabs.myschooldiary.ui.materie.MaterieScreen
import it.sparetimedevlabs.myschooldiary.ui.materie.MaterieViewModel
import it.sparetimedevlabs.myschooldiary.ui.menu.MenuScreen
import it.sparetimedevlabs.myschooldiary.ui.orario.ConfermaImportazioneOrarioDialog
import it.sparetimedevlabs.myschooldiary.ui.orario.ErroreImportazioneOrarioDialog
import it.sparetimedevlabs.myschooldiary.ui.orario.OrarioScreen
import it.sparetimedevlabs.myschooldiary.ui.orario.OrarioViewModel
import it.sparetimedevlabs.myschooldiary.ui.orario.StatoImportazioneOrario
import it.sparetimedevlabs.myschooldiary.ui.settimana.SettimanaViewModel
import it.sparetimedevlabs.myschooldiary.ui.splash.SplashScreen
import it.sparetimedevlabs.myschooldiary.ui.temi.TemiScreen
import it.sparetimedevlabs.myschooldiary.ui.temi.TemiViewModel
import it.sparetimedevlabs.myschooldiary.ui.zaino.ZainoScreen
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDate

sealed interface Schermata {
    data object Caricamento : Schermata
    data object Login : Schermata
    data class Principale(
        val destinazione: Destinazione = Destinazione.DIARIO,
        val vistaSettimanale: Boolean = false,
        val provenienzaOrarioDaMenu: Boolean = false
    ) : Schermata
    data object Tutorial : Schermata
}

fun deveAvviareTutorial(visto: Boolean): Boolean = !visto

val DestinazioneSaver: Saver<Destinazione, String> = Saver(
    save = { it.name },
    restore = { name -> runCatching { Destinazione.valueOf(name) }.getOrDefault(Destinazione.DIARIO) }
)

val SchermataSaver: Saver<Schermata?, String> = Saver(
    save = { schermata ->
        when (schermata) {
            null -> "NULL"
            is Schermata.Caricamento -> "CARICAMENTO"
            is Schermata.Login -> "LOGIN"
            is Schermata.Tutorial -> "TUTORIAL"
            is Schermata.Principale -> "PRINCIPALE|${schermata.destinazione.name}|${schermata.vistaSettimanale}|${schermata.provenienzaOrarioDaMenu}"
        }
    },
    restore = { str ->
        when {
            str == "NULL" -> null
            str == "CARICAMENTO" -> Schermata.Caricamento
            str == "LOGIN" -> Schermata.Login
            str == "TUTORIAL" -> Schermata.Tutorial
            str.startsWith("PRINCIPALE|") -> {
                val parts = str.split("|")
                val dest = runCatching { Destinazione.valueOf(parts[1]) }.getOrDefault(Destinazione.DIARIO)
                val vistaSett = parts.getOrNull(2)?.toBooleanStrictOrNull() ?: false
                val provMenu = parts.getOrNull(3)?.toBooleanStrictOrNull() ?: false
                Schermata.Principale(dest, vistaSett, provMenu)
            }
            else -> null
        }
    }
)

data class NavigazioneState(
    val schermata: Schermata = Schermata.Principale(Destinazione.DIARIO),
    val destinazione: Destinazione = Destinazione.DIARIO,
    val ultimaDestinazione: Destinazione = Destinazione.DIARIO,
    val vistaSettimanale: Boolean = false,
    val provenienzaOrarioDaMenu: Boolean = false,
    val provenienzaTutorialDaMenu: Boolean = false,
    val destinazioneProvenienzaTutorial: Destinazione = Destinazione.DIARIO,
    val provenienzaDaBanner: Boolean = false
)

enum class BannerAzione {
    VAI_A_LOGIN,
    VAI_A_IMPOSTAZIONI,
    VAI_A_ALERT,
    NESSUNA,
}

data class BannerUiModel(
    val testo: String,
    val azione: BannerAzione,
)

fun risolviBanner(categoria: SyncBannerCategoria): BannerUiModel? {
    return when (categoria) {
        is SyncBannerCategoria.Nessuno -> null
        is SyncBannerCategoria.SessioneScaduta -> BannerUiModel(
            testo = "SESSIONE SCADUTA - LOGIN",
            azione = BannerAzione.VAI_A_LOGIN,
        )
        is SyncBannerCategoria.VersioneObsoleta -> BannerUiModel(
            testo = "AGGIORNA LA VERSIONE",
            azione = BannerAzione.VAI_A_IMPOSTAZIONI,
        )
        is SyncBannerCategoria.ErroreGenerico -> BannerUiModel(
            testo = "ERRORE",
            azione = BannerAzione.VAI_A_ALERT,
        )
        is SyncBannerCategoria.Offline -> BannerUiModel(
            testo = "SEI OFFLINE!",
            azione = BannerAzione.NESSUNA,
        )
    }
}

fun eseguiAzioneBanner(state: NavigazioneState, azione: BannerAzione): NavigazioneState {
    return when (azione) {
        BannerAzione.VAI_A_LOGIN -> state.copy(
            schermata = Schermata.Login,
            provenienzaDaBanner = true,
        )
        BannerAzione.VAI_A_IMPOSTAZIONI -> state.copy(
            schermata = Schermata.Principale(Destinazione.IMPOSTAZIONI),
            ultimaDestinazione = state.destinazione.takeIf { it != Destinazione.IMPOSTAZIONI } ?: Destinazione.DIARIO,
            destinazione = Destinazione.IMPOSTAZIONI,
        )
        BannerAzione.VAI_A_ALERT -> state.copy(
            schermata = Schermata.Principale(Destinazione.ALERT),
            ultimaDestinazione = state.destinazione.takeIf { it != Destinazione.ALERT } ?: Destinazione.DIARIO,
            destinazione = Destinazione.ALERT,
        )
        BannerAzione.NESSUNA -> state
    }
}

fun canHandleBack(state: NavigazioneState): Boolean {
    return when (state.schermata) {
        is Schermata.Caricamento -> false
        is Schermata.Login -> state.provenienzaDaBanner
        is Schermata.Tutorial -> state.provenienzaTutorialDaMenu
        is Schermata.Principale -> {
            if (state.destinazione == Destinazione.DIARIO) {
                state.vistaSettimanale
            } else {
                true
            }
        }
    }
}

fun handleBack(state: NavigazioneState): NavigazioneState {
    if (!canHandleBack(state)) return state
    return when (state.schermata) {
        is Schermata.Login -> {
            if (state.provenienzaDaBanner) {
                state.copy(
                    schermata = Schermata.Principale(
                        destinazione = state.destinazione,
                        vistaSettimanale = state.vistaSettimanale,
                        provenienzaOrarioDaMenu = state.provenienzaOrarioDaMenu
                    ),
                    provenienzaDaBanner = false
                )
            } else {
                state
            }
        }
        is Schermata.Tutorial -> {
            if (state.provenienzaTutorialDaMenu) {
                state.copy(
                    schermata = Schermata.Principale(destinazione = state.destinazioneProvenienzaTutorial),
                    destinazione = state.destinazioneProvenienzaTutorial,
                    provenienzaTutorialDaMenu = false
                )
            } else {
                state
            }
        }
        is Schermata.Principale -> {
            when (state.destinazione) {
                Destinazione.DIARIO -> {
                    if (state.vistaSettimanale) {
                        state.copy(vistaSettimanale = false)
                    } else {
                        state
                    }
                }
                Destinazione.MENU -> {
                    state.copy(destinazione = state.ultimaDestinazione)
                }
                Destinazione.CALENDARIO,
                Destinazione.ZAINO,
                Destinazione.ORARIO -> {
                    state.copy(destinazione = Destinazione.DIARIO)
                }
                Destinazione.TEMI,
                Destinazione.IMPOSTAZIONI,
                Destinazione.ALERT,
                Destinazione.MATERIE -> {
                    val target = state.ultimaDestinazione.takeIf { it != state.destinazione } ?: Destinazione.DIARIO
                    state.copy(destinazione = target)
                }
                else -> state
            }
        }
        else -> state
    }
}

@Composable
fun Navigazione(
    sessionStore: SessionStore,
    diarioViewModel: DiarioViewModel,
    settimanaViewModel: SettimanaViewModel,
    alertViewModel: AlertViewModel,
    materieViewModel: MaterieViewModel,
    impostazioniViewModel: ImpostazioniViewModel,
    loginViewModel: LoginViewModel,
    modifier: Modifier = Modifier,
    calendarioViewModel: CalendarioViewModel? = null,
    orarioViewModel: OrarioViewModel? = null,
    temiViewModel: TemiViewModel = remember { TemiViewModel() },
    schermataIniziale: Schermata? = null,
    durataSplashMs: Long = 0L,
    tutorialPrefs: TutorialPrefs? = null
) {
    val prefs = remember(tutorialPrefs) {
        tutorialPrefs ?: TutorialPrefs(InMemoryKeyValueStorage())
    }
    var schermataCorrente by rememberSaveable(stateSaver = SchermataSaver) { mutableStateOf(schermataIniziale) }
    var destinazioneAttiva by rememberSaveable(stateSaver = DestinazioneSaver) {
        mutableStateOf((schermataIniziale as? Schermata.Principale)?.destinazione ?: Destinazione.DIARIO)
    }
    var ultimaDestinazione by rememberSaveable(stateSaver = DestinazioneSaver) {
        mutableStateOf(
            destinazioneAttiva.takeIf { it != Destinazione.MENU } ?: Destinazione.DIARIO
        )
    }
    var vistaSettimanaleAttiva by rememberSaveable {
        mutableStateOf((schermataIniziale as? Schermata.Principale)?.vistaSettimanale ?: false)
    }
    var provenienzaOrarioDaMenu by rememberSaveable {
        mutableStateOf((schermataIniziale as? Schermata.Principale)?.provenienzaOrarioDaMenu ?: false)
    }
    var provenienzaTutorialDaMenu by rememberSaveable { mutableStateOf(false) }
    var destinazioneProvenienzaTutorial by rememberSaveable(stateSaver = DestinazioneSaver) {
        mutableStateOf(Destinazione.DIARIO)
    }

    val bannerCategoria by diarioViewModel.bannerCategoria.collectAsState()
    var provenienzaDaBanner by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (schermataCorrente == null) {
            if (durataSplashMs > 0L) {
                delay(durataSplashMs)
            }
            val sessione = sessionStore.leggi()
            schermataCorrente = if (sessione != null) {
                Schermata.Principale(
                    destinazione = destinazioneAttiva,
                    vistaSettimanale = vistaSettimanaleAttiva,
                    provenienzaOrarioDaMenu = provenienzaOrarioDaMenu
                )
            } else {
                Schermata.Login
            }
        }
    }

    val bannerModel = remember(bannerCategoria) { risolviBanner(bannerCategoria) }

    Column(modifier = modifier.fillMaxSize()) {
        if (bannerModel != null && schermataCorrente !is Schermata.Login && schermataCorrente !is Schermata.Caricamento && schermataCorrente != null) {
            BannerOffline(
                testo = bannerModel.testo,
                onClick = when (bannerModel.azione) {
                    BannerAzione.VAI_A_LOGIN -> {
                        {
                            loginViewModel.preparaAccessoDaBanner()
                            provenienzaDaBanner = true
                            schermataCorrente = Schermata.Login
                        }
                    }
                    BannerAzione.VAI_A_IMPOSTAZIONI -> {
                        {
                            ultimaDestinazione = destinazioneAttiva.takeIf { it != Destinazione.IMPOSTAZIONI } ?: Destinazione.DIARIO
                            destinazioneAttiva = Destinazione.IMPOSTAZIONI
                            if (schermataCorrente !is Schermata.Principale) {
                                schermataCorrente = Schermata.Principale(destinazione = Destinazione.IMPOSTAZIONI)
                            }
                        }
                    }
                    BannerAzione.VAI_A_ALERT -> {
                        {
                            ultimaDestinazione = destinazioneAttiva.takeIf { it != Destinazione.ALERT } ?: Destinazione.DIARIO
                            destinazioneAttiva = Destinazione.ALERT
                            if (schermataCorrente !is Schermata.Principale) {
                                schermataCorrente = Schermata.Principale(destinazione = Destinazione.ALERT)
                            }
                        }
                    }
                    BannerAzione.NESSUNA -> null
                }
            )
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (schermataCorrente) {
                null, is Schermata.Caricamento -> {
                    SplashScreen(modifier = Modifier.fillMaxSize())
                }
                is Schermata.Login -> {
                    if (provenienzaDaBanner) {
                        PlatformBackHandler {
                            loginViewModel.resetStato()
                            provenienzaDaBanner = false
                            schermataCorrente = Schermata.Principale(destinazioneAttiva, vistaSettimanaleAttiva, provenienzaOrarioDaMenu)
                        }
                    }
                    LoginScreen(
                        viewModel = loginViewModel,
                        onLoginSuccess = { _ ->
                            loginViewModel.consumaStatoRiuscito()
                            provenienzaDaBanner = false
                            destinazioneAttiva = Destinazione.DIARIO
                            ultimaDestinazione = Destinazione.DIARIO
                            vistaSettimanaleAttiva = false
                            provenienzaOrarioDaMenu = false
                            provenienzaTutorialDaMenu = false
                            if (deveAvviareTutorial(prefs.visto)) {
                                schermataCorrente = Schermata.Tutorial
                            } else {
                                schermataCorrente = Schermata.Principale()
                            }
                            diarioViewModel.sincronizzaSeNecessario()
                        },
                        richiediSbloccoAutomatico = provenienzaDaBanner,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                is Schermata.Principale -> {
                    val lifecycleOwner = LocalLifecycleOwner.current
                    DisposableEffect(lifecycleOwner) {
                        val observer = LifecycleEventObserver { _, event ->
                            if (event == Lifecycle.Event.ON_RESUME) {
                                diarioViewModel.sincronizzaSeNecessario()
                            }
                        }
                        lifecycleOwner.lifecycle.addObserver(observer)
                        onDispose {
                            lifecycleOwner.lifecycle.removeObserver(observer)
                        }
                    }

                    val badgeAlert by alertViewModel.badgeNonLetti.collectAsState()
                    val giornoDiario by diarioViewModel.giorno.collectAsState()

                    when (destinazioneAttiva) {
                        Destinazione.DIARIO -> {
                            DiarioScreen(
                                viewModel = diarioViewModel,
                                settimanaViewModel = settimanaViewModel,
                                tabIniziale = if (vistaSettimanaleAttiva) DiarioTab.SETTIMANA else DiarioTab.GIORNO,
                                onTabSelezionata = { tab ->
                                    vistaSettimanaleAttiva = (tab == DiarioTab.SETTIMANA)
                                },
                                onPassaASettimana = { vistaSettimanaleAttiva = true },
                                onApriMenu = {
                                    ultimaDestinazione = Destinazione.DIARIO
                                    destinazioneAttiva = Destinazione.MENU
                                },
                                onToggleCalendario = {
                                    calendarioViewModel?.impostaGiornoSelezionato(diarioViewModel.giorno.value)
                                    destinazioneAttiva = Destinazione.CALENDARIO
                                },
                                calendarioAttivo = false,
                                zainoAttivo = false,
                                onToggleZaino = {
                                    destinazioneAttiva = Destinazione.ZAINO
                                },
                                menuAttivo = false,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Destinazione.ALERT -> {
                            PlatformBackHandler {
                                destinazioneAttiva = ultimaDestinazione.takeIf { it != Destinazione.ALERT } ?: Destinazione.DIARIO
                            }
                            AlertScreen(
                                viewModel = alertViewModel,
                                onApriMenu = {
                                    ultimaDestinazione = Destinazione.ALERT
                                    destinazioneAttiva = Destinazione.MENU
                                },
                                menuAttivo = false,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Destinazione.MATERIE -> {
                            MaterieScreen(
                                viewModel = materieViewModel,
                                onApriMenu = {
                                    ultimaDestinazione = Destinazione.MATERIE
                                    destinazioneAttiva = Destinazione.MENU
                                },
                                menuAttivo = false,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Destinazione.TEMI -> {
                            PlatformBackHandler {
                                destinazioneAttiva = ultimaDestinazione.takeIf { it != Destinazione.TEMI } ?: Destinazione.DIARIO
                            }
                            TemiScreen(
                                viewModel = temiViewModel,
                                onApriMenu = {
                                    ultimaDestinazione = Destinazione.TEMI
                                    destinazioneAttiva = Destinazione.MENU
                                },
                                menuAttivo = false,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Destinazione.ORARIO -> {
                            if (orarioViewModel != null) {
                                PlatformBackHandler {
                                    destinazioneAttiva = Destinazione.DIARIO
                                }
                                OrarioScreen(
                                    viewModel = orarioViewModel,
                                    onApriMenu = {
                                        ultimaDestinazione = Destinazione.ORARIO
                                        destinazioneAttiva = Destinazione.MENU
                                    },
                                    onChiudiOrario = {
                                        destinazioneAttiva = Destinazione.DIARIO
                                    },
                                    onToggleCalendario = {
                                        calendarioViewModel?.impostaGiornoSelezionato(diarioViewModel.giorno.value)
                                        destinazioneAttiva = Destinazione.CALENDARIO
                                    },
                                    dataOggi = giornoDiario,
                                    provenienzaDaMenu = provenienzaOrarioDaMenu,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        Destinazione.MENU -> {
                            MenuScreen(
                                badgeAlert = badgeAlert,
                                onSelezionaDestinazione = { nuovaDest ->
                                    if (nuovaDest == Destinazione.TUTORIAL) {
                                        provenienzaTutorialDaMenu = true
                                        destinazioneProvenienzaTutorial = ultimaDestinazione
                                        schermataCorrente = Schermata.Tutorial
                                    } else {
                                        if (nuovaDest == Destinazione.ORARIO) {
                                            provenienzaOrarioDaMenu = true
                                        }
                                        if (nuovaDest == Destinazione.MENU) {
                                            destinazioneAttiva = ultimaDestinazione
                                        } else {
                                            ultimaDestinazione = nuovaDest
                                            destinazioneAttiva = nuovaDest
                                        }
                                    }
                                },
                                onChiudiMenu = {
                                    destinazioneAttiva = ultimaDestinazione
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Destinazione.IMPOSTAZIONI -> {
                            PlatformBackHandler {
                                destinazioneAttiva = ultimaDestinazione.takeIf { it != Destinazione.IMPOSTAZIONI } ?: Destinazione.DIARIO
                            }
                            ImpostazioniScreen(
                                viewModel = impostazioniViewModel,
                                onEsci = {
                                    loginViewModel.resetPerLogout()
                                    provenienzaDaBanner = false
                                    destinazioneAttiva = Destinazione.DIARIO
                                    ultimaDestinazione = Destinazione.DIARIO
                                    vistaSettimanaleAttiva = false
                                    schermataCorrente = Schermata.Login
                                },
                                onApriMenu = {
                                    ultimaDestinazione = Destinazione.IMPOSTAZIONI
                                    destinazioneAttiva = Destinazione.MENU
                                },
                                menuAttivo = false,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Destinazione.CALENDARIO -> {
                            if (calendarioViewModel != null) {
                                PlatformBackHandler {
                                    destinazioneAttiva = Destinazione.DIARIO
                                }
                                CalendarioScreen(
                                    viewModel = calendarioViewModel,
                                    onGiornoSelezionato = { data ->
                                        calendarioViewModel.impostaGiornoSelezionato(data)
                                        diarioViewModel.selezionaGiorno(data)
                                        settimanaViewModel.selezionaSettimana(data)
                                        vistaSettimanaleAttiva = false
                                        destinazioneAttiva = Destinazione.DIARIO
                                    },
                                    onChiudiCalendario = {
                                        destinazioneAttiva = Destinazione.DIARIO
                                    },
                                    onVaiAZaino = {
                                        destinazioneAttiva = Destinazione.ZAINO
                                    },
                                    onVaiADomani = {
                                        val domani = domaniScolastico()
                                        calendarioViewModel.impostaGiornoSelezionato(domani)
                                        diarioViewModel.selezionaGiorno(domani)
                                        settimanaViewModel.selezionaSettimana(domani)
                                        vistaSettimanaleAttiva = false
                                        destinazioneAttiva = Destinazione.DIARIO
                                    },
                                    onApriMenu = {
                                        ultimaDestinazione = Destinazione.CALENDARIO
                                        destinazioneAttiva = Destinazione.MENU
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        Destinazione.ZAINO -> {
                            if (orarioViewModel != null) {
                                PlatformBackHandler {
                                    destinazioneAttiva = Destinazione.DIARIO
                                }
                                ZainoScreen(
                                    viewModel = orarioViewModel,
                                    onApriMenu = {
                                        ultimaDestinazione = Destinazione.ZAINO
                                        destinazioneAttiva = Destinazione.MENU
                                    },
                                    onChiudiZaino = {
                                        destinazioneAttiva = Destinazione.DIARIO
                                    },
                                    onToggleCalendario = {
                                        calendarioViewModel?.impostaGiornoSelezionato(diarioViewModel.giorno.value)
                                        destinazioneAttiva = Destinazione.CALENDARIO
                                    },
                                    dataOggi = oggi(),
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        else -> Unit
                    }
                }
                is Schermata.Tutorial -> {
                    TutorialHost(
                        onFine = {
                            prefs.visto = true
                            if (provenienzaTutorialDaMenu) {
                                provenienzaTutorialDaMenu = false
                                destinazioneAttiva = destinazioneProvenienzaTutorial
                                schermataCorrente = Schermata.Principale(
                                    destinazione = destinazioneProvenienzaTutorial,
                                    vistaSettimanale = vistaSettimanaleAttiva,
                                    provenienzaOrarioDaMenu = provenienzaOrarioDaMenu
                                )
                            } else {
                                destinazioneAttiva = Destinazione.DIARIO
                                ultimaDestinazione = Destinazione.DIARIO
                                vistaSettimanaleAttiva = false
                                provenienzaOrarioDaMenu = false
                                schermataCorrente = Schermata.Principale()
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }

    val statoImportazione by orarioViewModel?.statoImportazione?.collectAsState() ?: remember { mutableStateOf(null) }
    when (val stato = statoImportazione) {
        is StatoImportazioneOrario.RichiestaConferma -> {
            ConfermaImportazioneOrarioDialog(
                onConferma = {
                    orarioViewModel?.confermaImportazione()
                    provenienzaOrarioDaMenu = false
                    destinazioneAttiva = Destinazione.ORARIO
                    ultimaDestinazione = Destinazione.ORARIO
                    if (schermataCorrente is Schermata.Principale) {
                        schermataCorrente = Schermata.Principale(
                            destinazione = Destinazione.ORARIO,
                            vistaSettimanale = vistaSettimanaleAttiva,
                            provenienzaOrarioDaMenu = false
                        )
                    }
                },
                onAnnulla = {
                    orarioViewModel?.annullaImportazione()
                }
            )
        }
        is StatoImportazioneOrario.Errore -> {
            ErroreImportazioneOrarioDialog(
                messaggio = stato.messaggio,
                onChiudi = {
                    orarioViewModel?.chiudiNotificaImportazione()
                }
            )
        }
        else -> Unit
    }
}
