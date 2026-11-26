package it.sparetimedevlabs.myschooldiary.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import it.sparetimedevlabs.myschooldiary.data.diario.RigaOrario
import it.sparetimedevlabs.myschooldiary.design.DiarioTheme
import it.sparetimedevlabs.myschooldiary.design.GestoreTema
import it.sparetimedevlabs.myschooldiary.design.TemaGrafico
import it.sparetimedevlabs.myschooldiary.design.TemaRetroPixelArt
import it.sparetimedevlabs.myschooldiary.design.TemaShibaInu
import it.sparetimedevlabs.myschooldiary.ui.diario.DiarioUiState
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ZainoScreenFooterTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val dataTest = LocalDate(2026, 10, 5)
    private val orarioTest = listOf(
        RigaOrario(1, 8, "Matematica"),
        RigaOrario(2, 8, "Italiano")
    )

    @After
    fun tearDown() {
        GestoreTema.ripristinaDefault()
    }

    @Test
    fun zainoScreen_footer_temaStandard_soloZainoPremutoEPosizioneCoerenteConDiario() {
        verificaFooterZaino(TemaRetroPixelArt)
    }

    @Test
    fun zainoScreen_footer_temaShiba_soloZainoPremutoEPosizioneCoerenteConDiario() {
        verificaFooterZaino(TemaShibaInu)
    }

    private fun verificaFooterZaino(tema: TemaGrafico) {
        var mostraZaino by mutableStateOf(false)

        composeRule.setContent {
            DiarioTheme(tema = tema) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (mostraZaino) {
                        ZainoScreen(
                            orario = orarioTest,
                            onApriMenu = {},
                            onChiudiZaino = {},
                            dataOggi = dataTest,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        DiarioScreen(
                            stato = DiarioUiState.Contenuto(giorno = dataTest, righe = emptyList()),
                            giornoCorrente = dataTest,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        val boundsZainoInDiario = composeRule
            .onNodeWithTag("btn_zaino")
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot

        mostraZaino = true
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("btn_calendario").assertDoesNotExist()
        composeRule.onNodeWithTag("btn_condividi").assertDoesNotExist()
        composeRule.onNodeWithTag("btn_hamburger_menu").assertIsDisplayed()

        val nodeZaino = composeRule
            .onNodeWithTag("btn_zaino")
            .assertIsDisplayed()
            .assertIsSelected()

        val boundsZainoInZaino = nodeZaino.fetchSemanticsNode().boundsInRoot
        assertEquals(
            "In ${tema.id}, btn_zaino in ZainoScreen deve avere lo stesso left di DiarioScreen",
            boundsZainoInDiario.left,
            boundsZainoInZaino.left,
            0.5f
        )
        assertEquals(
            "In ${tema.id}, btn_zaino in ZainoScreen deve avere la stessa width di DiarioScreen",
            boundsZainoInDiario.width,
            boundsZainoInZaino.width,
            0.5f
        )
    }
}
