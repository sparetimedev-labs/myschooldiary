package it.sparetimedevlabs.myschooldiary

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.core.content.FileProvider
import androidx.test.platform.app.InstrumentationRegistry
import it.sparetimedevlabs.myschooldiary.data.CondivisioneOrario
import it.sparetimedevlabs.myschooldiary.data.EsitoValidazioneOrario
import it.sparetimedevlabs.myschooldiary.data.PlatformFileGateway
import it.sparetimedevlabs.myschooldiary.data.diario.RigaOrario
import it.sparetimedevlabs.myschooldiary.design.DiarioTheme
import it.sparetimedevlabs.myschooldiary.design.PixelPalette
import it.sparetimedevlabs.myschooldiary.model.CompitoDiario
import it.sparetimedevlabs.myschooldiary.model.ProfiloMateria
import it.sparetimedevlabs.myschooldiary.ui.OrarioScreen
import it.sparetimedevlabs.myschooldiary.ui.OrarioTab
import it.sparetimedevlabs.myschooldiary.ui.OrarioViewModel
import it.sparetimedevlabs.myschooldiary.ui.orario.StatoImportazioneOrario
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.io.FileOutputStream

class OrarioImportIntegrationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun salvaScreenshot(nomeFile: String) {
        val imageBitmap = composeRule.onRoot().captureToImage()
        val bitmap = imageBitmap.asAndroidBitmap()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dir = context.getExternalFilesDir(null) ?: context.cacheDir
        val file = File(dir, nomeFile)
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            out.flush()
        }
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val pfd1 = instrumentation.uiAutomation.executeShellCommand("cp ${file.absolutePath} /sdcard/Download/$nomeFile")
        java.io.FileInputStream(pfd1.fileDescriptor).use { it.readBytes() }
        pfd1.close()
        val pfd2 = instrumentation.uiAutomation.executeShellCommand("chmod 666 /sdcard/Download/$nomeFile")
        java.io.FileInputStream(pfd2.fileDescriptor).use { it.readBytes() }
        pfd2.close()
    }

    @Test
    fun test_importazione_completa_file_condiviso_orario_scolastico() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext

        // 1. Contenuto esatto del file orario_scolastico.mydiary
        val json = """
        {
            "versione": 1,
            "orario": [
                { "giorno": 1, "slot": 8, "materia": "ANTOLOGIA " },
                { "giorno": 1, "slot": 9, "materia": "ANTOLOGIA " },
                { "giorno": 1, "slot": 10, "materia": "MUSICA" },
                { "giorno": 1, "slot": 11, "materia": "STORIA" },
                { "giorno": 1, "slot": 12, "materia": "ARTE (teoria)" },
                { "giorno": 1, "slot": 13, "materia": "EDUCAZIONE FISICA " },
                { "giorno": 2, "slot": 8, "materia": "INGLESE" },
                { "giorno": 2, "slot": 9, "materia": "GEOMETRIA " },
                { "giorno": 2, "slot": 10, "materia": "SCIENZE" },
                { "giorno": 2, "slot": 11, "materia": "GRAMMATICA " },
                { "giorno": 2, "slot": 12, "materia": "SPAGNOLO " },
                { "giorno": 2, "slot": 13, "materia": "GEOGRAFIA" },
                { "giorno": 3, "slot": 8, "materia": "MATEMATICA" },
                { "giorno": 3, "slot": 9, "materia": "MATEMATICA" },
                { "giorno": 3, "slot": 10, "materia": "STORIA" },
                { "giorno": 3, "slot": 11, "materia": "ARTE (carpetta)" },
                { "giorno": 3, "slot": 12, "materia": "MITO E EPICA" },
                { "giorno": 3, "slot": 13, "materia": "EDUCAZIONE FISICA " },
                { "giorno": 4, "slot": 8, "materia": "TECNOLOGIA (teoria)" },
                { "giorno": 4, "slot": 9, "materia": "RELIGIONE" },
                { "giorno": 4, "slot": 10, "materia": "GRAMMATICA " },
                { "giorno": 4, "slot": 11, "materia": "MUSICA" },
                { "giorno": 4, "slot": 12, "materia": "GEOMETRIA " },
                { "giorno": 4, "slot": 13, "materia": "SCIENZE" },
                { "giorno": 5, "slot": 8, "materia": "GEOGRAFIA" },
                { "giorno": 5, "slot": 9, "materia": "SPAGNOLO " },
                { "giorno": 5, "slot": 10, "materia": "INGLESE" },
                { "giorno": 5, "slot": 11, "materia": "INGLESE" },
                { "giorno": 5, "slot": 12, "materia": "TECNOLOGIA (pratica)" },
                { "giorno": 5, "slot": 13, "materia": "CIVICA" }
            ]
        }
        """.trimIndent()

        // 2. Scrivi file in cache dir e ottieni URI tramite FileProvider
        val cacheFile = File(context.cacheDir, "condiviso_orario_scolastico.mydiary")
        cacheFile.writeText(json)
        val fileUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            cacheFile
        )
        assertNotNull("Uri FileProvider valido", fileUri)

        // 3. Simula la ricezione dell'Intent con ACTION_SEND come in MainActivity
        val intent = Intent(Intent.ACTION_SEND).apply {
            putExtra(Intent.EXTRA_STREAM, fileUri)
            type = "*/*"
        }
        val streamUri = androidx.core.content.IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, android.net.Uri::class.java)
        assertNotNull("Stream URI estratto", streamUri)

        val jsonLetto = context.contentResolver.openInputStream(streamUri!!)?.bufferedReader()?.use { it.readText() }
        assertEquals(json, jsonLetto)

        // 4. Valida il payload
        val esito = CondivisioneOrario.valida(jsonLetto!!)
        assertTrue("Esito validazione deve essere Valido", esito is EsitoValidazioneOrario.Valido)
        val righeValide = (esito as EsitoValidazioneOrario.Valido).righe
        assertEquals(30, righeValide.size)

        // 5. Verifica contenuto slot specifici (giorni 1..5, ore 8..13)
        // Lunedì (1)
        val lunedi = righeValide.filter { it.giorno == 1 }.sortedBy { it.slot }
        assertEquals(6, lunedi.size)
        assertEquals("ANTOLOGIA", lunedi[0].materia)
        assertEquals("ANTOLOGIA", lunedi[1].materia)
        assertEquals("MUSICA", lunedi[2].materia)
        assertEquals("STORIA", lunedi[3].materia)
        assertEquals("ARTE (teoria)", lunedi[4].materia)
        assertEquals("EDUCAZIONE FISICA", lunedi[5].materia)

        // Martedì (2)
        val martedi = righeValide.filter { it.giorno == 2 }.sortedBy { it.slot }
        assertEquals(6, martedi.size)
        assertEquals("INGLESE", martedi[0].materia)
        assertEquals("GEOMETRIA", martedi[1].materia)
        assertEquals("SCIENZE", martedi[2].materia)
        assertEquals("GRAMMATICA", martedi[3].materia)
        assertEquals("SPAGNOLO", martedi[4].materia)
        assertEquals("GEOGRAFIA", martedi[5].materia)

        // Mercoledì (3)
        val mercoledi = righeValide.filter { it.giorno == 3 }.sortedBy { it.slot }
        assertEquals(6, mercoledi.size)
        assertEquals("MATEMATICA", mercoledi[0].materia)
        assertEquals("MATEMATICA", mercoledi[1].materia)
        assertEquals("STORIA", mercoledi[2].materia)
        assertEquals("ARTE (carpetta)", mercoledi[3].materia)
        assertEquals("MITO E EPICA", mercoledi[4].materia)
        assertEquals("EDUCAZIONE FISICA", mercoledi[5].materia)

        // Giovedì (4)
        val giovedi = righeValide.filter { it.giorno == 4 }.sortedBy { it.slot }
        assertEquals(6, giovedi.size)
        assertEquals("TECNOLOGIA (teoria)", giovedi[0].materia)
        assertEquals("RELIGIONE", giovedi[1].materia)
        assertEquals("GRAMMATICA", giovedi[2].materia)
        assertEquals("MUSICA", giovedi[3].materia)
        assertEquals("GEOMETRIA", giovedi[4].materia)
        assertEquals("SCIENZE", giovedi[5].materia)

        // Venerdì (5)
        val venerdi = righeValide.filter { it.giorno == 5 }.sortedBy { it.slot }
        assertEquals(6, venerdi.size)
        assertEquals("GEOGRAFIA", venerdi[0].materia)
        assertEquals("SPAGNOLO", venerdi[1].materia)
        assertEquals("INGLESE", venerdi[2].materia)
        assertEquals("INGLESE", venerdi[3].materia)
        assertEquals("TECNOLOGIA (pratica)", venerdi[4].materia)
        assertEquals("CIVICA", venerdi[5].materia)

        // 6. Esegui il rendering a schermo dell'orario importato e cattura screenshot
        val profili = listOf(
            ProfiloMateria("ant", "Antologia", "antologia", 0xFFE76F51.toInt()),
            ProfiloMateria("mat", "Matematica", "matematica", 0xFF2A9D8F.toInt()),
            ProfiloMateria("ing", "Inglese", "inglese", 0xFFE9C46A.toInt()),
            ProfiloMateria("mus", "Musica", "musica", 0xFFF4A261.toInt()),
            ProfiloMateria("sto", "Storia", "storia", 0xFF264653.toInt()),
            ProfiloMateria("art", "Arte", "arte", 0xFF457B9D.toInt()),
            ProfiloMateria("mot", "Educazione Fisica", "educazione fisica", 0xFFA8DADC.toInt()),
            ProfiloMateria("geo", "Geometria", "geometria", 0xFF6B705C.toInt()),
            ProfiloMateria("sci", "Scienze", "scienze", 0xFF588157.toInt()),
            ProfiloMateria("gra", "Grammatica", "grammatica", 0xFFDDA15E.toInt()),
            ProfiloMateria("spa", "Spagnolo", "spagnolo", 0xFFBC6C25.toInt()),
            ProfiloMateria("tec", "Tecnologia", "tecnologia", 0xFF7209B7.toInt()),
            ProfiloMateria("rel", "Religione", "religione", 0xFF3F37C9.toInt()),
            ProfiloMateria("civ", "Civica", "civica", 0xFF4CC9F0.toInt())
        )

        // Cattura vista settimana completa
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
                        orario = righeValide,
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
        salvaScreenshot("schermata-orario-importato-settimana.png")
    }

    @Test
    fun test_visualizzazione_giorno_orario_scolastico() {
        val json = """
        {
            "versione": 1,
            "orario": [
                { "giorno": 1, "slot": 8, "materia": "ANTOLOGIA " },
                { "giorno": 1, "slot": 9, "materia": "ANTOLOGIA " },
                { "giorno": 1, "slot": 10, "materia": "MUSICA" },
                { "giorno": 1, "slot": 11, "materia": "STORIA" },
                { "giorno": 1, "slot": 12, "materia": "ARTE (teoria)" },
                { "giorno": 1, "slot": 13, "materia": "EDUCAZIONE FISICA " }
            ]
        }
        """.trimIndent()
        val esito = CondivisioneOrario.valida(json) as EsitoValidazioneOrario.Valido

        val profili = listOf(
            ProfiloMateria("ant", "Antologia", "antologia", 0xFFE76F51.toInt()),
            ProfiloMateria("mus", "Musica", "musica", 0xFFF4A261.toInt()),
            ProfiloMateria("sto", "Storia", "storia", 0xFF264653.toInt()),
            ProfiloMateria("art", "Arte", "arte", 0xFF457B9D.toInt()),
            ProfiloMateria("mot", "Educazione Fisica", "educazione fisica", 0xFFA8DADC.toInt())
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
                        orario = esito.righe,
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
        salvaScreenshot("schermata-orario-importato-giorno.png")
    }

    @Test
    fun test_apri_con_cold_start_mostra_dialog_conferma_e_importa() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val json = """
        {
            "versione": 1,
            "orario": [
                { "giorno": 1, "slot": 8, "materia": "ANTOLOGIA " },
                { "giorno": 1, "slot": 9, "materia": "ANTOLOGIA " },
                { "giorno": 1, "slot": 10, "materia": "MUSICA" }
            ]
        }
        """.trimIndent()

        val database = it.sparetimedevlabs.myschooldiary.data.createAndroidDiarioDatabase(context)
        val storage = it.sparetimedevlabs.myschooldiary.data.InMemoryKeyValueStorage()
        val sessionStore = object : it.sparetimedevlabs.myschooldiary.security.SessionStore {
            override fun salvaSessione(sessione: it.sparetimedevlabs.myschooldiary.didup.SessioneToken) {}
            override fun leggiSessione(): it.sparetimedevlabs.myschooldiary.didup.SessioneToken? = null
            override fun cancellaSessione() {}
            override fun salvaAccount(codiceScuola: String, username: String) {}
            override fun leggiAccount(): it.sparetimedevlabs.myschooldiary.security.SessionAccount? = null
            override fun cancellaAccount() {}
            override fun salvaQuickUnlock(enrolledQuickUnlock: Boolean, enrolledMode: String?, enrolledDomainState: String?) {}
            override fun leggiQuickUnlock(): it.sparetimedevlabs.myschooldiary.security.QuickUnlockEnrollment =
                it.sparetimedevlabs.myschooldiary.security.QuickUnlockEnrollment(false)
            override fun cancella() {}
        }
        val secretStore = object : it.sparetimedevlabs.myschooldiary.security.SecretStore {
            override fun haCredenziali(): Boolean = false
            override fun leggiProfiloSalvataggio(): Pair<String, String>? = null
            override suspend fun salva(credenziali: it.sparetimedevlabs.myschooldiary.didup.CredenzialiArgo): it.sparetimedevlabs.myschooldiary.security.AuthOutcome<Unit> =
                it.sparetimedevlabs.myschooldiary.security.AuthOutcome.Success(Unit)
            override suspend fun leggi(): it.sparetimedevlabs.myschooldiary.security.AuthOutcome<it.sparetimedevlabs.myschooldiary.didup.CredenzialiArgo> =
                it.sparetimedevlabs.myschooldiary.security.AuthOutcome.NotAvailable
            override fun cancella() {}
        }
        val deps = it.sparetimedevlabs.myschooldiary.di.DefaultPlatformDependencies(
            database = database,
            storage = storage,
            sessionStore = sessionStore,
            secretStore = secretStore
        )
        val container = it.sparetimedevlabs.myschooldiary.di.AppContainer(deps)

        // Simula esattamente MainActivity.onCreate: emissione sul flow PRIMA di setContent { AppRoot(container) }
        kotlinx.coroutines.runBlocking {
            container.incomingOrarioFlow.emit(json)
        }

        composeRule.setContent {
            it.sparetimedevlabs.myschooldiary.ui.AppRoot(
                container = container,
                durataSplashMs = 0L
            )
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule
                .onAllNodes(androidx.compose.ui.test.hasTestTag("dialog_conferma_importazione_orario"))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
    }
}



