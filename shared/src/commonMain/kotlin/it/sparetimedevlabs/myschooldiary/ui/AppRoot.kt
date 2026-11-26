package it.sparetimedevlabs.myschooldiary.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import it.sparetimedevlabs.myschooldiary.data.ConfigRemotaRepository
import it.sparetimedevlabs.myschooldiary.data.TemaRepository
import it.sparetimedevlabs.myschooldiary.design.DiarioTheme
import it.sparetimedevlabs.myschooldiary.di.AppContainer
import it.sparetimedevlabs.myschooldiary.didup.CatenaSso
import it.sparetimedevlabs.myschooldiary.tutorial.TutorialPrefs
import it.sparetimedevlabs.myschooldiary.ui.alert.AlertViewModel
import it.sparetimedevlabs.myschooldiary.ui.calendario.CalendarioViewModel
import it.sparetimedevlabs.myschooldiary.ui.diario.DiarioViewModel
import it.sparetimedevlabs.myschooldiary.ui.impostazioni.ImpostazioniViewModel
import it.sparetimedevlabs.myschooldiary.ui.login.LoginViewModel
import it.sparetimedevlabs.myschooldiary.ui.materie.MaterieViewModel
import it.sparetimedevlabs.myschooldiary.ui.navigazione.Navigazione
import it.sparetimedevlabs.myschooldiary.ui.navigazione.Schermata
import it.sparetimedevlabs.myschooldiary.ui.orario.OrarioViewModel
import it.sparetimedevlabs.myschooldiary.ui.settimana.SettimanaViewModel
import it.sparetimedevlabs.myschooldiary.ui.temi.TemiViewModel

@Composable
fun AppRoot(
    container: AppContainer,
    modifier: Modifier = Modifier,
    durataSplashMs: Long = 1000L,
    schermataIniziale: Schermata? = null
) {
    val temaRepository = remember(container) { TemaRepository(container.storage) }
    val temiViewModel = remember(container) { TemiViewModel(temaRepository) }
    val temaAttivo by temiViewModel.temaSelezionato.collectAsState()

    val tutorialPrefs = remember(container) { TutorialPrefs(container.storage) }
    val configRemotaRepo = remember(container) { ConfigRemotaRepository(container.storage) }
    val catenaSso = remember(container) { CatenaSso(container.httpClient, container.argoConfig) }

    val orarioViewModel = remember(container) {
        OrarioViewModel(
            repository = container.repository,
            fileGateway = container.fileGateway,
            incomingOrarioFlow = container.incomingOrarioFlow
        )
    }

    val diarioViewModel = remember(container) {
        DiarioViewModel(
            repository = container.repository,
            syncManager = container.syncManager
        )
    }

    val settimanaViewModel = remember(container) {
        SettimanaViewModel(repository = container.repository)
    }

    val alertViewModel = remember(container) {
        AlertViewModel(repository = container.repository)
    }

    val materieViewModel = remember(container) {
        MaterieViewModel(repository = container.repository)
    }

    val impostazioniViewModel = remember(container) {
        ImpostazioniViewModel(
            repository = container.repository,
            secretStore = container.secretStore,
            sessionStore = container.sessionStore,
            configRemota = configRemotaRepo,
            syncManager = container.syncManager,
            payloadGrezzoStore = container.payloadGrezzoStore,
            isDebug = container.isDebug,
            fileGateway = container.fileGateway,
            alunni = container.gestoreAlunni
        )
    }

    val loginViewModel = remember(container) {
        LoginViewModel(
            secretStore = container.secretStore,
            sessionStore = container.sessionStore,
            syncManager = container.syncManager,
            catenaSso = catenaSso,
            scambioToken = container.scambioToken,
            alunni = container.gestoreAlunni,
            elencoProfili = container.didupClient::fetchProfiliAlunni
        )
    }

    val calendarioViewModel = remember(container) {
        CalendarioViewModel(repository = container.repository)
    }

    DiarioTheme(tema = temaAttivo) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color(temaAttivo.palette.fondo))
        ) {
            Navigazione(
                sessionStore = container.sessionStore,
                diarioViewModel = diarioViewModel,
                settimanaViewModel = settimanaViewModel,
                alertViewModel = alertViewModel,
                materieViewModel = materieViewModel,
                impostazioniViewModel = impostazioniViewModel,
                loginViewModel = loginViewModel,
                calendarioViewModel = calendarioViewModel,
                orarioViewModel = orarioViewModel,
                temiViewModel = temiViewModel,
                tutorialPrefs = tutorialPrefs,
                schermataIniziale = schermataIniziale,
                durataSplashMs = durataSplashMs,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
