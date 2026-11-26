package it.sparetimedevlabs.myschooldiary

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import io.ktor.client.HttpClient
import it.sparetimedevlabs.myschooldiary.data.diario.RigaOrario
import it.sparetimedevlabs.myschooldiary.design.DiarioTab
import it.sparetimedevlabs.myschooldiary.design.DiarioTheme
import it.sparetimedevlabs.myschooldiary.design.PixelPalette
import it.sparetimedevlabs.myschooldiary.didup.ArgoConfig
import it.sparetimedevlabs.myschooldiary.didup.CatenaSso
import it.sparetimedevlabs.myschooldiary.didup.CredenzialiArgo
import it.sparetimedevlabs.myschooldiary.didup.ScambioToken
import it.sparetimedevlabs.myschooldiary.didup.SessioneToken
import it.sparetimedevlabs.myschooldiary.model.CompitoDiario
import it.sparetimedevlabs.myschooldiary.model.ProfiloMateria
import it.sparetimedevlabs.myschooldiary.security.AuthOutcome
import it.sparetimedevlabs.myschooldiary.security.QuickUnlockEnrollment
import it.sparetimedevlabs.myschooldiary.security.SecretStore
import it.sparetimedevlabs.myschooldiary.security.SessionAccount
import it.sparetimedevlabs.myschooldiary.security.SessionStore
import it.sparetimedevlabs.myschooldiary.ui.DiarioScreen
import it.sparetimedevlabs.myschooldiary.ui.diario.DiarioUiState
import it.sparetimedevlabs.myschooldiary.ui.settimana.GiornoUi
import it.sparetimedevlabs.myschooldiary.ui.settimana.IconaUi
import it.sparetimedevlabs.myschooldiary.ui.LoginScreen
import it.sparetimedevlabs.myschooldiary.ui.LoginViewModel
import it.sparetimedevlabs.myschooldiary.ui.OrarioScreen
import it.sparetimedevlabs.myschooldiary.ui.OrarioTab
import it.sparetimedevlabs.myschooldiary.ui.diario.RigaCompitoUi
import it.sparetimedevlabs.myschooldiary.ui.settimana.SettimanaUiState
import it.sparetimedevlabs.myschooldiary.ui.ZainoScreen
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.io.FileOutputStream

class ScreenshotVerificaTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val oggi = LocalDate(2026, 10, 5)

    private fun salvaScreenshot(nomeFile: String) {
        val imageBitmap = composeRule.onRoot().captureToImage()
        val bitmap = imageBitmap.asAndroidBitmap()
        val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val dir = context.getExternalFilesDir(null) ?: context.cacheDir
        val file = File(dir, nomeFile)
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            out.flush()
        }
        assertTrue("File screenshot $nomeFile deve esistere", file.exists() && file.length() > 0)
        val instrumentation = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
        val pfd1 = instrumentation.uiAutomation.executeShellCommand("cp ${file.absolutePath} /sdcard/Download/$nomeFile")
        java.io.FileInputStream(pfd1.fileDescriptor).use { it.readBytes() }
        pfd1.close()
        val pfd2 = instrumentation.uiAutomation.executeShellCommand("chmod 666 /sdcard/Download/$nomeFile")
        java.io.FileInputStream(pfd2.fileDescriptor).use { it.readBytes() }
        pfd2.close()
    }

    @Test
    fun cattura_schermata_login() {
        val secretStore = object : SecretStore {
            override fun haCredenziali(): Boolean = false
            override fun leggiProfiloSalvataggio(): Pair<String, String>? = null
            override suspend fun salva(credenziali: CredenzialiArgo) = AuthOutcome.Success(Unit)
            override suspend fun leggi() = AuthOutcome.Cancelled
            override fun cancella() {}
        }
        val sessionStore = object : SessionStore {
            override fun salvaSessione(sessione: SessioneToken) {}
            override fun leggiSessione(): SessioneToken? = null
            override fun cancellaSessione() {}
            override fun salvaAccount(codiceScuola: String, username: String) {}
            override fun leggiAccount(): SessionAccount? = null
            override fun cancellaAccount() {}
            override fun salvaQuickUnlock(enrolledQuickUnlock: Boolean, enrolledMode: String?, enrolledDomainState: String?) {}
            override fun leggiQuickUnlock() = QuickUnlockEnrollment(false)
            override fun cancella() {}
        }
        val syncManager = object : it.sparetimedevlabs.myschooldiary.data.Sincronizzatore {
            override suspend fun sincronizza() = it.sparetimedevlabs.myschooldiary.data.EsitoSincronizzazione.Ok(
                it.sparetimedevlabs.myschooldiary.model.SnapshotSincronizzazione(emptyList(), emptyList(), emptySet()),
                "1.0.0"
            )
        }
        val vm = LoginViewModel(
            secretStore = secretStore,
            sessionStore = sessionStore,
            syncManager = syncManager,
            catenaSso = CatenaSso(HttpClient(), ArgoConfig.DEFAULT),
            scambioToken = ScambioToken(HttpClient(), ArgoConfig.DEFAULT)
        )
        composeRule.setContent {
            DiarioTheme {
                LoginScreen(viewModel = vm, onLoginSuccess = {})
            }
        }
        composeRule.waitForIdle()
        salvaScreenshot("schermata-login.png")
    }

    @Test
    fun cattura_schermata_diario_giornaliero() {
        val c1 = CompitoDiario(
            chiave = "k1",
            dataConsegna = "2026-10-05",
            dataAssegnazione = "2026-10-01",
            pkMateria = "mat",
            materia = "Matematica",
            testo = "Esercizi geometria pag 42 n. 1, 2, 3",
            docente = "Prof Rossi"
        )
        val c2 = CompitoDiario(
            chiave = "k2",
            dataConsegna = "2026-10-05",
            dataAssegnazione = "2026-10-01",
            pkMateria = "ita",
            materia = "Italiano",
            testo = "Tema: la rivoluzione digitale a scuola",
            docente = "Prof Bianchi"
        )
        val p1 = ProfiloMateria("mat", "Matematica", "matematica", 0xFFE76F51.toInt())
        val p2 = ProfiloMateria("ita", "Italiano", "italiano", 0xFF2A9D8F.toInt())

        val righe = listOf(
            RigaCompitoUi(compito = c1, fatto = false, profilo = p1),
            RigaCompitoUi(compito = c2, fatto = true, profilo = p2)
        )

        composeRule.setContent {
            DiarioTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(PixelPalette.FONDO))
                ) {
                    DiarioScreen(
                        stato = DiarioUiState.Contenuto(giorno = oggi, righe = righe),
                        giornoCorrente = oggi
                    )
                }
            }
        }
        composeRule.waitForIdle()
        salvaScreenshot("schermata-diario.png")
    }

    @Test
    fun cattura_schermata_diario_espanso() {
        val c1 = CompitoDiario(
            chiave = "k1",
            dataConsegna = "2026-10-05",
            dataAssegnazione = "2026-10-01",
            pkMateria = "mat",
            materia = "Matematica",
            testo = "Esercizi geometria pag 42 n. 1, 2, 3",
            docente = "Prof Rossi",
            modificato = true,
            dataConsegnaOriginale = "2026-10-02"
        )
        val c2 = CompitoDiario(
            chiave = "k2",
            dataConsegna = "2026-10-05",
            dataAssegnazione = "2026-10-01",
            pkMateria = "ita",
            materia = "Italiano",
            testo = "Tema: la rivoluzione digitale a scuola",
            docente = "Prof Bianchi"
        )
        val c3 = CompitoDiario(
            chiave = "k3",
            dataConsegna = "2026-10-05",
            dataAssegnazione = "2026-10-01",
            pkMateria = "sto",
            materia = "Storia",
            testo = "Ripasso capitolo sulle guerre puniche",
            docente = "Prof Neri"
        )
        val p1 = ProfiloMateria("mat", "Matematica", "matematica", 0xFFE76F51.toInt())
        val p2 = ProfiloMateria("ita", "Italiano", "italiano", 0xFF2A9D8F.toInt())
        val p3 = ProfiloMateria("sto", "Storia", "storia", 0xFFE9C46A.toInt())

        val righe = listOf(
            RigaCompitoUi(compito = c1, fatto = false, profilo = p1),
            RigaCompitoUi(compito = c2, fatto = false, profilo = p2),
            RigaCompitoUi(compito = c3, fatto = true, profilo = p3)
        )

        composeRule.setContent {
            DiarioTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(PixelPalette.FONDO))
                ) {
                    DiarioScreen(
                        stato = DiarioUiState.Contenuto(giorno = oggi, righe = righe),
                        giornoCorrente = oggi,
                        chiaveEspansa = "k1"
                    )
                }
            }
        }
        composeRule.waitForIdle()
        salvaScreenshot("schermata-diario-espanso.png")
    }

    @Test
    fun verifica_interazioni_modifica_compito() {
        val c1 = CompitoDiario(
            chiave = "k1",
            dataConsegna = "2026-10-05",
            dataAssegnazione = "2026-10-01",
            pkMateria = "mat",
            materia = "Matematica",
            testo = "Esercizi geometria",
            docente = "Prof Rossi"
        )
        val p1 = ProfiloMateria("mat", "Matematica", "matematica", 0xFFE76F51.toInt())

        var righe by mutableStateOf(listOf(RigaCompitoUi(compito = c1, fatto = false, profilo = p1)))
        var espansa by mutableStateOf<String?>(null)
        var spostaPrecedenteChiamato = false
        var spostaSuccessivoChiamato = false
        var undoChiamato = false

        composeRule.setContent {
            DiarioTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(PixelPalette.FONDO))
                ) {
                    DiarioScreen(
                        stato = DiarioUiState.Contenuto(giorno = oggi, righe = righe),
                        giornoCorrente = oggi,
                        chiaveEspansa = espansa,
                        onToggleEspansione = {
                            espansa = if (espansa == it) null else it
                        },
                        onSpostaPrecedente = {
                            spostaPrecedenteChiamato = true
                            righe = listOf(
                                RigaCompitoUi(
                                    compito = c1.copy(modificato = true, dataConsegnaOriginale = "2026-10-05"),
                                    fatto = false,
                                    profilo = p1
                                )
                            )
                        },
                        onSpostaSuccessivo = {
                            spostaSuccessivoChiamato = true
                        },
                        onUndo = {
                            undoChiamato = true
                            righe = listOf(RigaCompitoUi(compito = c1, fatto = false, profilo = p1))
                        }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // 1. All'inizio è collassato: espandi tramite freccia_giu
        composeRule.onNodeWithTag("btn_espandi_compito_k1").performClick()
        composeRule.waitForIdle()
        assertEquals("k1", espansa)

        // 2. Ora è espanso: i pulsanti [<-], [undo], [->] sono visibili e [undo] è disabilitato prima di spostare
        composeRule.onNodeWithTag("btn_compito_sx_k1").assertIsDisplayed().assertIsEnabled()
        composeRule.onNodeWithTag("btn_compito_undo_k1").assertIsDisplayed().assertIsNotEnabled()
        composeRule.onNodeWithTag("btn_compito_dx_k1").assertIsDisplayed().assertIsEnabled()

        // 3. Tocca [<-]
        composeRule.onNodeWithTag("btn_compito_sx_k1").performClick()
        composeRule.waitForIdle()
        assertTrue("Sposta precedente deve essere stato invocato", spostaPrecedenteChiamato)
        composeRule.onNodeWithTag("btn_compito_undo_k1").assertIsEnabled()

        // 4. Tocca [undo]
        composeRule.onNodeWithTag("btn_compito_undo_k1").performClick()
        composeRule.waitForIdle()
        assertTrue("Undo deve essere stato invocato", undoChiamato)
        composeRule.onNodeWithTag("btn_compito_undo_k1").assertIsNotEnabled()

        // 5. Tocca [->]
        composeRule.onNodeWithTag("btn_compito_dx_k1").performClick()
        composeRule.waitForIdle()
        assertTrue("Sposta successivo deve essere stato invocato", spostaSuccessivoChiamato)

        // 6. Collassa tramite freccia_su
        composeRule.onNodeWithTag("btn_espandi_compito_k1").performClick()
        composeRule.waitForIdle()
        assertNull(espansa)
    }

    @Test
    fun cattura_schermata_diario_settimanale() {
        val iconeLun = listOf(
            IconaUi("k1", "Matematica", "mat", "matematica", 0xFFE76F51.toInt(), fatto = false),
            IconaUi("k2", "Italiano", "ita", "italiano", 0xFF2A9D8F.toInt(), fatto = true)
        )
        val giorni = listOf(
            GiornoUi(oggi, "LUN", iconeLun, 1, 2, oggi = true),
            GiornoUi(LocalDate(2026, 10, 6), "MAR", emptyList(), 0, 0, oggi = false),
            GiornoUi(LocalDate(2026, 10, 7), "MER", emptyList(), 0, 0, oggi = false),
            GiornoUi(LocalDate(2026, 10, 8), "GIO", emptyList(), 0, 0, oggi = false),
            GiornoUi(LocalDate(2026, 10, 9), "VEN", emptyList(), 0, 0, oggi = false)
        )

        composeRule.setContent {
            DiarioTheme {
                DiarioScreen(
                    stato = DiarioUiState.Contenuto(giorno = oggi, righe = emptyList()),
                    statoSettimana = SettimanaUiState.Contenuto(giorni = giorni, vuota = false),
                    giornoCorrente = oggi,
                    tabIniziale = DiarioTab.SETTIMANA
                )
            }
        }
        composeRule.waitForIdle()
        salvaScreenshot("schermata-settimana.png")
    }

    @Test
    fun cattura_schermata_zaino() {
        val orario = listOf(
            RigaOrario(1, 8, "Matematica"),
            RigaOrario(1, 9, "Italiano"),
            RigaOrario(1, 10, "Storia"),
            RigaOrario(2, 8, "Matematica"),
            RigaOrario(2, 9, "Fisica")
        )
        composeRule.setContent {
            DiarioTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(PixelPalette.FONDO))
                ) {
                    ZainoScreen(
                        orario = orario,
                        onApriMenu = {},
                        onChiudiZaino = {},
                        onToggleCalendario = {},
                        onCondividi = {},
                        dataOggi = oggi
                    )
                }
            }
        }
        composeRule.waitForIdle()
        salvaScreenshot("schermata-zaino.png")
    }

    @Test
    fun cattura_schermata_orario_giorno() {
        val orario = listOf(
            RigaOrario(1, 8, "Matematica"),
            RigaOrario(1, 9, "Italiano"),
            RigaOrario(1, 10, "Storia"),
            RigaOrario(1, 11, "Inglese"),
            RigaOrario(1, 12, "Scienze"),
            RigaOrario(1, 13, "Religione")
        )
        val profili = listOf(
            ProfiloMateria("mat", "Matematica", "matematica", 0xFFE76F51.toInt()),
            ProfiloMateria("ita", "Italiano", "italiano", 0xFF2A9D8F.toInt()),
            ProfiloMateria("sto", "Storia", "storia", 0xFFE9C46A.toInt())
        )
        composeRule.setContent {
            DiarioTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(PixelPalette.FONDO))
                ) {
                    OrarioScreen(
                        tabAttiva = OrarioTab.GIORNO,
                        giornoSelezionato = 1,
                        orario = orario,
                        profiliMateria = profili,
                        onTabSelezionata = {},
                        onGiornoSelezionato = {},
                        onSalvaSlot = { _, _, _ -> },
                        onApriMenu = {},
                        onCondividiOrario = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        salvaScreenshot("schermata-orario-giorno.png")
    }

    @Test
    fun cattura_schermata_orario_settimana() {
        val orario = listOf(
            RigaOrario(1, 8, "Matematica"),
            RigaOrario(1, 9, "Italiano"),
            RigaOrario(1, 10, "Storia"),
            RigaOrario(2, 8, "Inglese"),
            RigaOrario(2, 9, "Scienze"),
            RigaOrario(3, 8, "Italiano"),
            RigaOrario(4, 8, "Matematica"),
            RigaOrario(5, 8, "Storia")
        )
        val profili = listOf(
            ProfiloMateria("mat", "Matematica", "matematica", 0xFFE76F51.toInt()),
            ProfiloMateria("ita", "Italiano", "italiano", 0xFF2A9D8F.toInt()),
            ProfiloMateria("sto", "Storia", "storia", 0xFFE9C46A.toInt())
        )
        composeRule.setContent {
            DiarioTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(PixelPalette.FONDO))
                ) {
                    OrarioScreen(
                        tabAttiva = OrarioTab.SETTIMANA,
                        giornoSelezionato = 1,
                        orario = orario,
                        profiliMateria = profili,
                        onTabSelezionata = {},
                        onGiornoSelezionato = {},
                        onSalvaSlot = { _, _, _ -> },
                        onApriMenu = {},
                        onCondividiOrario = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        salvaScreenshot("schermata-orario-settimana.png")
    }

    @Test
    fun cattura_schermata_tutorial() {
        val copione = listOf(
            it.sparetimedevlabs.myschooldiary.tutorial.PassoTutorial(
                testo = "Ciao, benvenuto in My School Diary!\nQui potrai vedere i tuoi compiti in modo facile e veloce.\nIniziamo!",
                schermata = "diario",
                bersaglio = null,
                azione = it.sparetimedevlabs.myschooldiary.tutorial.AzioneTutorial.NESSUNA,
                sfocato = true
            )
        )
        val dati = it.sparetimedevlabs.myschooldiary.tutorial.DatiTutorial(
            materie = emptyList(),
            compiti = emptyList(),
            orario = emptyList(),
            alert = emptyList()
        )
        composeRule.setContent {
            DiarioTheme {
                it.sparetimedevlabs.myschooldiary.tutorial.TutorialHost(
                    onFine = {},
                    datiTutorial = dati,
                    copione = copione,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        composeRule.waitForIdle()
        salvaScreenshot("schermata-tutorial.png")
    }
}
