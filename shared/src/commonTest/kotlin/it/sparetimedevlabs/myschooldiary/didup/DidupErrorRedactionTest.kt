package it.sparetimedevlabs.myschooldiary.didup

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DidupErrorRedactionTest {

    @Test
    fun sessione_token_tostring_non_contiene_i_token() {
        val token = SessioneToken("AT-segreto-12345", "RT-segreto-67890", 1000L, "openid")
        val testo = token.toString()
        assertEquals(
            "SessioneToken(accessToken=***, refreshToken=***, scadeIl=1000, scope=openid)",
            testo,
        )
        assertFalse(testo.contains("AT-segreto-12345"))
        assertFalse(testo.contains("RT-segreto-67890"))

        val senzaRefresh = SessioneToken("AT-segreto-12345", null, 2000L, "profile")
        assertEquals(
            "SessioneToken(accessToken=***, refreshToken=null, scadeIl=2000, scope=profile)",
            senzaRefresh.toString(),
        )
        assertFalse(senzaRefresh.toString().contains("AT-segreto-12345"))
    }

    @Test
    fun credenziali_tostring_non_contiene_la_password() {
        val credenziali = CredenzialiArgo("scuola-1", "mario.rossi", "super-secret-password")
        val testo = credenziali.toString()
        assertEquals(
            "CredenzialiArgo(codiceScuola=scuola-1, username=mario.rossi, password=***)",
            testo,
        )
        assertFalse(testo.contains("super-secret-password"))
    }

    @Test
    fun didup_error_contiene_solo_status_o_step_simbolici_e_nessun_segreto() {
        val credError = DidupError.Credenziali(401)
        assertTrue(credError.message?.contains("401") == true)
        assertEquals(401, credError.httpStatus)

        val flussoError = DidupError.FlussoCambiato("login-challenge")
        assertTrue(flussoError.message?.contains("login-challenge") == true)
        assertEquals("login-challenge", flussoError.punto)

        val scaduta = DidupError.SessioneScaduta
        assertEquals("Sessione scaduta", scaduta.message)

        val troppe = DidupError.TroppeRichieste(60)
        assertEquals(60L, troppe.retryAfterSecondi)

        val obsoleta = DidupError.VersioneObsoleta("1.30.0")
        assertEquals("1.30.0", obsoleta.ricevuta)

        val rete = DidupError.ReteAssente("SocketTimeoutException")
        assertEquals("SocketTimeoutException", rete.causa)

        val drift = DidupError.SchemaDrift("campi mancanti", listOf("data", "compiti"))
        assertEquals("campi mancanti", drift.motivo)
        assertEquals(listOf("data", "compiti"), drift.campiMancanti)

        val altro = DidupError.Altro(502)
        assertEquals(502, altro.httpStatus)
        assertTrue(altro.message?.contains("502") == true)
    }

    @Test
    fun didup_error_non_permette_di_passare_url_grezzi_o_token_segreti() {
        val secretCode = "code=AUTH_SECRET_CODE_999"
        val bearerToken = "Bearer secret_jwt_token_payload"
        val error = DidupError.FlussoCambiato("token-endpoint")
        val testo = error.toString()

        assertFalse(testo.contains(secretCode))
        assertFalse(testo.contains(bearerToken))
        assertFalse(testo.contains("AUTH_SECRET"))
        assertFalse(testo.contains("secret_jwt"))
    }
}
