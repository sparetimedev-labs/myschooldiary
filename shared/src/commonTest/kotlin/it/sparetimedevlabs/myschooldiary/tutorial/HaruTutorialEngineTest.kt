package it.sparetimedevlabs.myschooldiary.tutorial

import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HaruTutorialEngineTest {

    private val sampleCopioneJson = """
        [
          {
            "testo": "Ciao! Sono Haru, il tuo compagno di studio.",
            "schermata": "diario",
            "bersaglio": null,
            "azione": "nessuna",
            "sfocato": true
          },
          {
            "testo": "Tocca il diario per vedere i compiti.",
            "schermata": "diario",
            "bersaglio": "tab_giorno",
            "azione": "tap",
            "sfocato": false
          }
        ]
    """.trimIndent()

    private val sampleDatiJson = """
        {
          "materie": [
            { "pk": "MAT1", "nome": "Matematica", "colore": "#E84A5F", "icona": "calcolatrice" }
          ],
          "compiti": [
            { "pkMateria": "MAT1", "testo": "Esercizi pag 42", "docente": "Prof. Rossi", "giornoRelativo": 1, "fatto": false }
          ],
          "orario": [
            { "giorno": 1, "slot": 1, "materia": "MAT1" }
          ],
          "alert": [
            { "tipo": "COMPITO_SENZA_SCADENZA", "testo": "Verifica compito", "letto": false }
          ]
        }
    """.trimIndent()

    @Test
    fun parseCopioneValidoEdErrori() {
        val passi = CopioneTutorial.parse(sampleCopioneJson)
        assertEquals(2, passi.size)
        assertEquals("diario", passi[0].schermata)
        assertEquals(AzioneTutorial.NESSUNA, passi[0].azione)
        assertTrue(passi[0].sfocato)

        assertEquals("tab_giorno", passi[1].bersaglio)
        assertEquals(AzioneTutorial.TAP, passi[1].azione)
        assertFalse(passi[1].sfocato)

        assertFailsWith<IllegalArgumentException> {
            CopioneTutorial.parse("")
        }
        assertFailsWith<IllegalArgumentException> {
            CopioneTutorial.parse("{\"not\": \"an array\"}")
        }
    }

    @Test
    fun parseDatiTutorialValidi() {
        val dati = DatiTutorial.parse(sampleDatiJson)
        assertEquals(1, dati.materie.size)
        assertEquals("Matematica", dati.materie[0].nome)
        assertEquals(1, dati.compiti.size)
        assertEquals("Esercizi pag 42", dati.compiti[0].testo)
        assertEquals(1, dati.orario.size)
        assertEquals(1, dati.alert.size)
    }

    @Test
    fun parseColoreHexSupporta6e8Caratteri() {
        assertEquals(0xFFE84A5F.toInt(), parseColoreHex("#E84A5F"))
        assertEquals(0xFFE84A5F.toInt(), parseColoreHex("E84A5F"))
        assertEquals(0x80E84A5F.toInt(), parseColoreHex("#80E84A5F"))
        assertFailsWith<IllegalArgumentException> {
            parseColoreHex("#123")
        }
    }

    @Test
    fun avanzamentoStatoTutorialESaver() {
        val passi = CopioneTutorial.parse(sampleCopioneJson)
        val state = TutorialState(passi)

        assertTrue(state.primo)
        assertEquals(0, state.indice)
        assertEquals("diario", state.passo.schermata)

        // Avanzamento al 2° passo
        val finitoAlPrimo = state.avanti()
        assertFalse(finitoAlPrimo)
        assertEquals(1, state.indice)
        assertFalse(state.primo)

        // Avanzamento oltre la fine
        val finitoAlSecondo = state.avanti()
        assertTrue(finitoAlSecondo, "Arrivato all'ultimo passo avanti() deve restituire true")
        assertEquals(1, state.indice)

        // Indietro
        state.indietro()
        assertEquals(0, state.indice)
        assertTrue(state.primo)

        // Indietro oltre l'inizio non deve andare sotto 0
        state.indietro()
        assertEquals(0, state.indice)

        // Test Saver
        state.avanti()
        val saver = TutorialState.Saver(passi)
        val saverScope = object : androidx.compose.runtime.saveable.SaverScope {
            override fun canBeSaved(value: Any): Boolean = true
        }
        val salvato = with(saver) { saverScope.save(state) }
        assertEquals(1, salvato)
        val ripristinato = saver.restore(salvato!!)
        assertEquals(1, ripristinato?.indice)
    }

    @Test
    fun repositoryTutorialOperaIsolatoInMemoria() = runTest {
        val dati = DatiTutorial.parse(sampleDatiJson)
        val oggi = LocalDate(2026, 10, 31)
        val repo = RepositoryTutorial(dati = dati, oggi = oggi)

        val profili = repo.profiliMateria().first()
        assertEquals(1, profili.size)
        assertEquals("MAT1", profili[0].pkMateria)

        // Compito relativo +1 giorno -> 2026-11-01
        val dataDomani = "2026-11-01"
        val compiti = repo.compitiPerData(dataDomani).first()
        assertEquals(1, compiti.size)
        val compito = compiti[0]
        assertEquals("Esercizi pag 42", compito.testo)

        // Test segnaFatto
        val statiIniziali = repo.statiFatto(setOf(compito.chiave)).first()
        assertEquals(false, statiIniziali[compito.chiave])

        repo.segnaFatto(compito.chiave, true)
        val statiAggiornati = repo.statiFatto(setOf(compito.chiave)).first()
        assertEquals(true, statiAggiornati[compito.chiave])

        // Test alert
        val alertAttivi = repo.alertAttivi().first()
        assertEquals(1, alertAttivi.size)
        repo.segnaAlertLetto(alertAttivi[0].chiave)
        val alertLetti = repo.alertAttivi().first()
        assertTrue(alertLetti[0].letto)
    }

    @Test
    fun caratteriVisibiliHaruDialog() {
        val testo = "Ciao Haru"
        assertEquals(0, caratteriVisibili(testo, 0L))
        assertEquals(0, caratteriVisibili(testo, -50L))
        assertEquals(1, caratteriVisibili(testo, 35L, 35L))
        assertEquals(2, caratteriVisibili(testo, 70L, 35L))
        assertEquals(testo.length, caratteriVisibili(testo, 1000L, 35L))
        assertEquals(testo.length, caratteriVisibili(testo, 50L, 0L))
    }

    @Test
    fun geometriaERotazioneManina() {
        assertEquals(0f, calcolaRotazioneManina(200f, 400f))
        assertEquals(-20f, calcolaRotazioneManina(0f, 400f))
        assertEquals(20f, calcolaRotazioneManina(400f, 400f))

        val target = Offset(100f, 200f)
        val offset = calcolaOffsetManina(target, dimensionePx = 40f, offsetClickPx = 6f)
        assertEquals(80f, offset.x)
        assertEquals(206f, offset.y)

        assertEquals("1/5", calcolaTestoContatore(0, 5))
        assertEquals("5/5", calcolaTestoContatore(4, 5))
    }

    @Test
    fun posizionamentoDialogAltoBassoInBaseAlBersaglio() {
        val altezzaSchermo = 2000f
        // Nessun bersaglio -> dialog in basso
        assertFalse(devePosizionareDialogInAlto(null, altezzaSchermo))

        // Bersaglio nella parte alta (center.y = 300 <= 900) -> dialog in basso
        val bersaglioAlto = androidx.compose.ui.geometry.Rect(100f, 250f, 300f, 350f)
        assertFalse(devePosizionareDialogInAlto(bersaglioAlto, altezzaSchermo))

        // Bersaglio nella parte bassa (center.y = 1800 > 900) -> dialog in alto
        val bersaglioBasso = androidx.compose.ui.geometry.Rect(100f, 1750f, 300f, 1850f)
        assertTrue(devePosizionareDialogInAlto(bersaglioBasso, altezzaSchermo))
    }
}
