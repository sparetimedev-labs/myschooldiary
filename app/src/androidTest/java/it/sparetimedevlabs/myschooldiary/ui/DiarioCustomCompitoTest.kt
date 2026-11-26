package it.sparetimedevlabs.myschooldiary.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import it.sparetimedevlabs.myschooldiary.design.DiarioTheme
import it.sparetimedevlabs.myschooldiary.design.PixelPalette
import it.sparetimedevlabs.myschooldiary.model.CompitoDiario
import it.sparetimedevlabs.myschooldiary.model.ProfiloMateria
import it.sparetimedevlabs.myschooldiary.ui.diario.DiarioUiState
import it.sparetimedevlabs.myschooldiary.ui.diario.RigaCompitoUi
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DiarioCustomCompitoTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val giorno = LocalDate(2026, 10, 5)

    @Test
    fun inserisci_compito_presente_in_stato_vuoto_e_annulla_ripristina_vuoto_collassato() {
        var salvato = false
        composeRule.setContent {
            DiarioTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(PixelPalette.FONDO))
                ) {
                    DiarioScreen(
                        stato = DiarioUiState.Vuoto,
                        giornoCorrente = giorno,
                        onSalvaCompitoCustom = { salvato = true }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("riga_inserisci_compito").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Inserisci compito").assertIsDisplayed()
        composeRule.onNodeWithText("INSERISCI COMPITO").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_espandi_inserisci_compito").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("input_compito_custom").fetchSemanticsNodes().size)

        // Tap freccia -> espande editor + ANNULLA + SALVA
        composeRule.onNodeWithTag("btn_espandi_inserisci_compito").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("input_compito_custom").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_annulla_compito_custom").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_salva_compito_custom").assertIsDisplayed().assertIsNotEnabled()

        // Toccando SALVA quando è disabilitato l'editor resta aperto (non collassa la card)
        composeRule.onNodeWithTag("btn_salva_compito_custom").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("input_compito_custom").assertIsDisplayed()

        // Scrive testo -> SALVA si abilita; tap ANNULLA ripristina stato vuoto collassato
        composeRule.onNodeWithTag("input_compito_custom").performTextInput("Bozza da annullare")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_salva_compito_custom").assertIsEnabled()

        composeRule.onNodeWithTag("btn_annulla_compito_custom").performClick()
        composeRule.waitForIdle()

        assertTrue(!salvato)
        assertEquals(0, composeRule.onAllNodesWithTag("input_compito_custom").fetchSemanticsNodes().size)

        // Riaprendo la card, l'input è stato svuotato
        composeRule.onNodeWithTag("btn_espandi_inserisci_compito").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("input_compito_custom").assertTextEquals("")
        composeRule.onNodeWithTag("btn_salva_compito_custom").assertIsNotEnabled()
    }

    @Test
    fun salva_mostra_compito_custom_con_cestino_senza_undo_ed_elimina_rimuove() {
        val compitoNormale = CompitoDiario(
            chiave = "k_mat",
            dataConsegna = "2026-10-05",
            dataAssegnazione = "2026-10-01",
            pkMateria = "mat",
            materia = "Matematica",
            testo = "Esercizi pag 10",
            docente = "Prof Rossi"
        )
        val profiloMat = ProfiloMateria("mat", "Matematica", "matematica", 0xFFE76F51.toInt())

        var righe by mutableStateOf(
            listOf(RigaCompitoUi(compito = compitoNormale, fatto = false, profilo = profiloMat))
        )
        var espansa by mutableStateOf<String?>(null)
        var counter = 0

        composeRule.setContent {
            DiarioTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(PixelPalette.FONDO))
                ) {
                    DiarioScreen(
                        stato = if (righe.isEmpty()) DiarioUiState.Vuoto else DiarioUiState.Contenuto(giorno, righe),
                        giornoCorrente = giorno,
                        chiaveEspansa = espansa,
                        onToggleEspansione = { chiave ->
                            espansa = if (espansa == chiave) null else chiave
                        },
                        onSalvaCompitoCustom = { testo ->
                            val chiave = "custom_${++counter}"
                            val custom = CompitoDiario(
                                chiave = chiave,
                                dataConsegna = "2026-10-05",
                                dataAssegnazione = "2026-10-05",
                                pkMateria = "__custom__",
                                materia = "COMPITO PERSONALE",
                                testo = testo,
                                docente = "",
                                custom = true
                            )
                            righe = righe + RigaCompitoUi(compito = custom, fatto = false, profilo = null)
                        },
                        onEliminaCompitoCustom = { chiave ->
                            if (espansa == chiave) espansa = null
                            righe = righe.filterNot { it.compito.chiave == chiave }
                        }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // Il compito normale visibile in cima ha il docente
        assertEquals(
            1,
            composeRule.onAllNodes(
                hasTestTag("docente_compito") and hasAnyAncestor(hasTestTag("riga_compito_k_mat")),
                useUnmergedTree = true
            ).fetchSemanticsNodes().size
        )

        // Oltre l'ultimo compito c'è INSERISCI COMPITO collassata
        composeRule.onNodeWithTag("riga_inserisci_compito").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("btn_espandi_inserisci_compito").performClick()
        composeRule.waitForIdle()

        // Anche qui toccare SALVA disabilitato non deve collassare la card
        composeRule.onNodeWithTag("btn_salva_compito_custom").assertIsNotEnabled().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("input_compito_custom").assertIsDisplayed()

        composeRule.onNodeWithTag("input_compito_custom").performTextInput("Portare compasso")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_salva_compito_custom").performClick()
        composeRule.waitForIdle()

        // Card speciale collassata e compito custom mostrato
        assertEquals(0, composeRule.onAllNodesWithTag("input_compito_custom").fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("riga_compito_custom_1").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithContentDescription("COMPITO PERSONALE").assertIsDisplayed()
        composeRule.onNodeWithText("COMPITO PERSONALE").assertIsDisplayed()
        composeRule.onNodeWithText("Portare compasso").assertIsDisplayed()
        // Nessun insegnante sul compito custom
        assertEquals(
            0,
            composeRule.onAllNodes(
                hasTestTag("docente_compito") and hasAnyAncestor(hasTestTag("riga_compito_custom_1")),
                useUnmergedTree = true
            ).fetchSemanticsNodes().size
        )

        // Espande il compito custom -> sx, cestino, dx; nessun undo
        composeRule.onNodeWithTag("btn_espandi_compito_custom_1").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("btn_compito_sx_custom_1").assertIsDisplayed().assertIsEnabled()
        composeRule.onNodeWithTag("btn_compito_elimina_custom_1").assertIsDisplayed().assertIsEnabled()
        composeRule.onNodeWithTag("btn_compito_dx_custom_1").assertIsDisplayed().assertIsEnabled()
        assertEquals(0, composeRule.onAllNodesWithTag("btn_compito_undo_custom_1").fetchSemanticsNodes().size)

        // Elimina compito custom
        composeRule.onNodeWithTag("btn_compito_elimina_custom_1").performClick()
        composeRule.waitForIdle()

        assertEquals(0, composeRule.onAllNodesWithTag("riga_compito_custom_1").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("Portare compasso").fetchSemanticsNodes().size)
    }

    @Test
    fun apertura_tastiera_in_inserisci_compito_mantiene_visibili_compiti_ed_editor() {
        val compito1 = CompitoDiario(
            chiave = "k_arte",
            dataConsegna = "2026-10-05",
            dataAssegnazione = "2026-10-01",
            pkMateria = "art",
            materia = "Arte e Immagine",
            testo = "Disegnare paesaggio autunnale",
            docente = "Prof Gialli"
        )
        val compito2 = CompitoDiario(
            chiave = "k_ing",
            dataConsegna = "2026-10-05",
            dataAssegnazione = "2026-10-01",
            pkMateria = "ing",
            materia = "Inglese",
            testo = "Unit 3: exercises p. 32",
            docente = "Prof.ssa Smith"
        )
        val righe = listOf(
            RigaCompitoUi(compito1, fatto = false, profilo = ProfiloMateria("art", "Arte e Immagine", "arte", 0xFFE76F51.toInt())),
            RigaCompitoUi(compito2, fatto = false, profilo = ProfiloMateria("ing", "Inglese", "inglese", 0xFF2A9D8F.toInt()))
        )

        var tastieraAperta by mutableStateOf(false)

        composeRule.setContent {
            val view = LocalView.current
            val density = LocalDensity.current
            val statusBarPx = with(density) { 48.dp.roundToPx() }
            val navBarPx = with(density) { 24.dp.roundToPx() }
            val imePx = if (tastieraAperta) with(density) { 336.dp.roundToPx() } else 0

            LaunchedEffect(tastieraAperta, imePx) {
                val insets = WindowInsetsCompat.Builder()
                    .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, statusBarPx, 0, 0))
                    .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, navBarPx))
                    .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, imePx))
                    .build()
                ViewCompat.dispatchApplyWindowInsets(view, insets)
            }

            DiarioTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(PixelPalette.FONDO))
                ) {
                    DiarioScreen(
                        stato = DiarioUiState.Contenuto(giorno, righe),
                        giornoCorrente = giorno
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("btn_espandi_inserisci_compito").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Simula l'apertura della tastiera software (IME ~336dp)
        tastieraAperta = true
        composeRule.waitForIdle()

        // I compiti e l'editor con i pulsanti ANNULLA/SALVA devono restare visibili (non sparire)
        composeRule.onNodeWithTag("input_compito_custom").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_annulla_compito_custom").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_salva_compito_custom").assertIsDisplayed()
        composeRule.onNodeWithTag("riga_compito_k_ing").assertIsDisplayed()
    }
}
