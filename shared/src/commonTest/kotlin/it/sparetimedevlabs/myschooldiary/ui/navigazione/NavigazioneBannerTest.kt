package it.sparetimedevlabs.myschooldiary.ui.navigazione

import it.sparetimedevlabs.myschooldiary.ui.diario.SyncBannerCategoria
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NavigazioneBannerTest {

    @Test
    fun sessioneScadutaRisolveInMessaggioLoginEAzioneLogin() {
        val banner = risolviBanner(SyncBannerCategoria.SessioneScaduta)
        assertEquals("SESSIONE SCADUTA - LOGIN", banner?.testo)
        assertEquals(BannerAzione.VAI_A_LOGIN, banner?.azione)

        val state = NavigazioneState(destinazione = Destinazione.DIARIO)
        val aggiornato = eseguiAzioneBanner(state, banner!!.azione)
        assertTrue(aggiornato.schermata is Schermata.Login)
        assertTrue(aggiornato.provenienzaDaBanner)
    }

    @Test
    fun versioneObsoletaRisolveInAggiornaVersioneEAzioneImpostazioni() {
        val banner = risolviBanner(SyncBannerCategoria.VersioneObsoleta)
        assertEquals("AGGIORNA LA VERSIONE", banner?.testo)
        assertEquals(BannerAzione.VAI_A_IMPOSTAZIONI, banner?.azione)

        val state = NavigazioneState(destinazione = Destinazione.DIARIO)
        val aggiornato = eseguiAzioneBanner(state, banner!!.azione)
        assertEquals(Destinazione.IMPOSTAZIONI, aggiornato.destinazione)
        assertEquals(Destinazione.DIARIO, aggiornato.ultimaDestinazione)
        assertTrue(aggiornato.schermata is Schermata.Principale)
        assertEquals(Destinazione.IMPOSTAZIONI, (aggiornato.schermata as Schermata.Principale).destinazione)
    }

    @Test
    fun erroreGenericoRisolveInErroreEAzioneAlert() {
        val banner = risolviBanner(SyncBannerCategoria.ErroreGenerico("Errore sconosciuto"))
        assertEquals("ERRORE", banner?.testo)
        assertEquals(BannerAzione.VAI_A_ALERT, banner?.azione)

        val state = NavigazioneState(destinazione = Destinazione.MATERIE)
        val aggiornato = eseguiAzioneBanner(state, banner!!.azione)
        assertEquals(Destinazione.ALERT, aggiornato.destinazione)
        assertEquals(Destinazione.MATERIE, aggiornato.ultimaDestinazione)
        assertTrue(aggiornato.schermata is Schermata.Principale)
        assertEquals(Destinazione.ALERT, (aggiornato.schermata as Schermata.Principale).destinazione)
    }

    @Test
    fun offlineRisolveInSeiOfflineESenzaAzione() {
        val banner = risolviBanner(SyncBannerCategoria.Offline)
        assertEquals("SEI OFFLINE!", banner?.testo)
        assertEquals(BannerAzione.NESSUNA, banner?.azione)

        val state = NavigazioneState(destinazione = Destinazione.DIARIO)
        val aggiornato = eseguiAzioneBanner(state, banner!!.azione)
        assertEquals(state, aggiornato)
    }

    @Test
    fun nessunoRisolveInNull() {
        val banner = risolviBanner(SyncBannerCategoria.Nessuno)
        assertNull(banner)
    }
}
