package it.sparetimedevlabs.myschooldiary.ui.navigazione

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NavigazioneBackHandlerTest {

    @Test
    fun rootDiarioGiornoNonConsenteBackEdEInvariante() {
        val rootState = NavigazioneState(
            schermata = Schermata.Principale(Destinazione.DIARIO, vistaSettimanale = false),
            destinazione = Destinazione.DIARIO,
            vistaSettimanale = false
        )
        assertFalse(canHandleBack(rootState), "Alla radice dell'app non ci deve essere back handling abilitato")
        val reduced = handleBack(rootState)
        assertEquals(rootState, reduced)
    }

    @Test
    fun diarioSettimanaRiavvolgeAGiorno() {
        val settimanaState = NavigazioneState(
            schermata = Schermata.Principale(Destinazione.DIARIO, vistaSettimanale = true),
            destinazione = Destinazione.DIARIO,
            vistaSettimanale = true
        )
        assertTrue(canHandleBack(settimanaState))
        val reduced = handleBack(settimanaState)
        assertEquals(Destinazione.DIARIO, reduced.destinazione)
        assertFalse(reduced.vistaSettimanale, "Il back da vista settimanale deve riportare a vista giorno")
    }

    @Test
    fun menuRiavvolgeAUltimaDestinazione() {
        val state = NavigazioneState(
            schermata = Schermata.Principale(Destinazione.MENU),
            destinazione = Destinazione.MENU,
            ultimaDestinazione = Destinazione.MATERIE
        )
        assertTrue(canHandleBack(state))
        val reduced = handleBack(state)
        assertEquals(Destinazione.MATERIE, reduced.destinazione)
    }

    @Test
    fun calendarioZainoOrarioRiavvolgonoADiario() {
        val calState = NavigazioneState(
            schermata = Schermata.Principale(Destinazione.CALENDARIO),
            destinazione = Destinazione.CALENDARIO
        )
        val zainoState = NavigazioneState(
            schermata = Schermata.Principale(Destinazione.ZAINO),
            destinazione = Destinazione.ZAINO
        )
        val orarioState = NavigazioneState(
            schermata = Schermata.Principale(Destinazione.ORARIO),
            destinazione = Destinazione.ORARIO
        )

        assertTrue(canHandleBack(calState))
        assertTrue(canHandleBack(zainoState))
        assertTrue(canHandleBack(orarioState))

        assertEquals(Destinazione.DIARIO, handleBack(calState).destinazione)
        assertEquals(Destinazione.DIARIO, handleBack(zainoState).destinazione)
        assertEquals(Destinazione.DIARIO, handleBack(orarioState).destinazione)
    }

    @Test
    fun subDestinazioniRiavvolgonoAUltimaDestinazioneODiario() {
        val temiState = NavigazioneState(
            schermata = Schermata.Principale(Destinazione.TEMI),
            destinazione = Destinazione.TEMI,
            ultimaDestinazione = Destinazione.IMPOSTAZIONI
        )
        assertEquals(Destinazione.IMPOSTAZIONI, handleBack(temiState).destinazione)

        val alertState = NavigazioneState(
            schermata = Schermata.Principale(Destinazione.ALERT),
            destinazione = Destinazione.ALERT,
            ultimaDestinazione = Destinazione.ALERT // se coincide, fallback su DIARIO
        )
        assertEquals(Destinazione.DIARIO, handleBack(alertState).destinazione)
    }

    @Test
    fun loginDaBannerRiavvolgeASchermataPrincipale() {
        val state = NavigazioneState(
            schermata = Schermata.Login,
            destinazione = Destinazione.MATERIE,
            vistaSettimanale = false,
            provenienzaDaBanner = true
        )
        assertTrue(canHandleBack(state))
        val reduced = handleBack(state)
        assertTrue(reduced.schermata is Schermata.Principale)
        val principale = reduced.schermata as Schermata.Principale
        assertEquals(Destinazione.MATERIE, principale.destinazione)
        assertFalse(reduced.provenienzaDaBanner)
    }

    @Test
    fun loginRootNonConsenteBack() {
        val state = NavigazioneState(
            schermata = Schermata.Login,
            provenienzaDaBanner = false
        )
        assertFalse(canHandleBack(state))
        assertEquals(state, handleBack(state))
    }

    @Test
    fun tutorialDaMenuRiavvolgeADestinazioneProvenienza() {
        val state = NavigazioneState(
            schermata = Schermata.Tutorial,
            provenienzaTutorialDaMenu = true,
            destinazioneProvenienzaTutorial = Destinazione.IMPOSTAZIONI
        )
        assertTrue(canHandleBack(state))
        val reduced = handleBack(state)
        assertTrue(reduced.schermata is Schermata.Principale)
        assertEquals(Destinazione.IMPOSTAZIONI, reduced.destinazione)
        assertFalse(reduced.provenienzaTutorialDaMenu)
    }

    @Test
    fun saverSchermataEDestinazioneRipristinanoCorrettamente() {
        val saverScope = object : androidx.compose.runtime.saveable.SaverScope {
            override fun canBeSaved(value: Any): Boolean = true
        }

        for (dest in Destinazione.entries) {
            val saved = with(DestinazioneSaver) { saverScope.save(dest) }
            val restored = DestinazioneSaver.restore(saved!!)
            assertEquals(dest, restored)
        }

        val schermate = listOf(
            Schermata.Caricamento,
            Schermata.Login,
            Schermata.Tutorial,
            Schermata.Principale(Destinazione.CALENDARIO, vistaSettimanale = true, provenienzaOrarioDaMenu = true)
        )

        for (schermata in schermate) {
            val saved = with(SchermataSaver) { saverScope.save(schermata) }
            val restored = SchermataSaver.restore(saved!!)
            assertEquals(schermata, restored)
        }
    }
}
