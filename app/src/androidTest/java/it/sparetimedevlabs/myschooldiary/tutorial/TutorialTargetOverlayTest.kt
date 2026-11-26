package it.sparetimedevlabs.myschooldiary.tutorial

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import it.sparetimedevlabs.myschooldiary.design.DiarioTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TutorialTargetOverlayTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun tutorialTarget_mostraManinaPuntatore_eSpostaHaruDialogInBaseAllaPosizioneBersaglio() {
        val passi = listOf(
            PassoTutorial(
                testo = "Passo bersaglio in alto",
                schermata = "test",
                bersaglio = "bersaglio_alto",
                azione = AzioneTutorial.TAP,
                sfocato = false
            ),
            PassoTutorial(
                testo = "Passo bersaglio in basso",
                schermata = "test",
                bersaglio = "bersaglio_basso",
                azione = AzioneTutorial.TAP,
                sfocato = false
            )
        )
        val stato = TutorialState(passi)
        val registro = RegistroBersagli()

        composeRule.setContent {
            DiarioTheme {
                TutorialOverlay(
                    stato = stato,
                    registro = registro,
                    onSchermata = {},
                    onFine = {},
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .size(64.dp)
                                .tutorialTarget("bersaglio_alto")
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .size(64.dp)
                                .tutorialTarget("bersaglio_basso")
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        // 1. La zampetta (manina_puntatore) deve esistere ed essere visibile sul bersaglio in alto
        composeRule.onNodeWithTag("manina_puntatore").assertIsDisplayed()

        // Con bersaglio in alto, HaruDialog deve trovarsi in basso
        val dialogBoundsBasso = composeRule.onNodeWithTag("haru_dialog").fetchSemanticsNode().boundsInRoot

        // Avanza al secondo passo (bersaglio in basso)
        composeRule.onNodeWithTag("haru_dialog").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("haru_dialog").performClick()
        composeRule.waitForIdle()

        // 2. La zampetta deve ancora essere visibile sul bersaglio in basso
        composeRule.onNodeWithTag("manina_puntatore").assertIsDisplayed()

        // Con bersaglio in basso, HaruDialog deve spostarsi in alto (top più piccolo rispetto a quando era in basso)
        val dialogBoundsAlto = composeRule.onNodeWithTag("haru_dialog").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Quando il bersaglio è in basso, HaruDialog deve posizionarsi in alto (top=${dialogBoundsAlto.top} vs topInBasso=${dialogBoundsBasso.top})",
            dialogBoundsAlto.top < dialogBoundsBasso.top
        )
    }

    @Test
    fun tutorialHost_suSchermateReali_mostraZampettaESpostaDialogTraTabGiornoEPulsanteCalendario() {
        val passi = listOf(
            PassoTutorial(
                testo = "Se clicchi GIORNO potrai vedere i compiti assegnati.",
                schermata = "diario",
                bersaglio = "tab_giorno",
                azione = AzioneTutorial.TAP,
                sfocato = false
            ),
            PassoTutorial(
                testo = "Con il CALENDARIO puoi sfogliare le giornate del mese.",
                schermata = "calendario",
                bersaglio = "btn_calendario",
                azione = AzioneTutorial.TAP,
                sfocato = false
            )
        )

        composeRule.setContent {
            DiarioTheme {
                TutorialHost(
                    onFine = {},
                    datiTutorial = DatiTutorial.VUOTO,
                    copione = passi,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        composeRule.waitForIdle()

        // Passo 1 (tab_giorno in alto): zampetta visibile e dialog in basso
        composeRule.onNodeWithTag("manina_puntatore").assertIsDisplayed()
        val dialogBoundsSuTabGiorno = composeRule.onNodeWithTag("haru_dialog").fetchSemanticsNode().boundsInRoot

        // Avanza al passo 2 (btn_calendario nel footer in basso)
        composeRule.onNodeWithTag("haru_dialog").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("haru_dialog").performClick()
        composeRule.waitForIdle()

        // Passo 2 (btn_calendario in basso): zampetta visibile e dialog spostato in alto
        composeRule.onNodeWithTag("manina_puntatore").assertIsDisplayed()
        val dialogBoundsSuBtnCalendario = composeRule.onNodeWithTag("haru_dialog").fetchSemanticsNode().boundsInRoot

        assertTrue(
            "Con bersaglio btn_calendario (in basso), HaruDialog deve stare in alto rispetto a tab_giorno (top=${dialogBoundsSuBtnCalendario.top} vs ${dialogBoundsSuTabGiorno.top})",
            dialogBoundsSuBtnCalendario.top < dialogBoundsSuTabGiorno.top
        )
    }
}
