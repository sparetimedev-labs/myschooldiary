package it.sparetimedevlabs.myschooldiary.didup

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class PkceTest {

    @Test
    fun challenge_e_base64url_senza_padding() {
        val challenge = Pkce.challenge("dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk")
        assertEquals("E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM", challenge)
        assertEquals(43, challenge.length)
        assertTrue(challenge.all { it in 'A'..'Z' || it in 'a'..'z' || it in '0'..'9' || it == '-' || it == '_' })
    }

    @Test
    fun challenge_e_deterministico() {
        assertEquals(Pkce.challenge("verifier-uno"), Pkce.challenge("verifier-uno"))
    }

    @Test
    fun challenge_cambia_al_cambiare_verifier() {
        assertNotEquals(Pkce.challenge("verifier-uno"), Pkce.challenge("verifier-due"))
    }

    @Test
    fun verifier_usa_alfabeto_base64url() {
        val verifier = Pkce.nuovoVerifier()
        assertEquals(43, verifier.length)
        assertTrue(verifier.all { it in 'A'..'Z' || it in 'a'..'z' || it in '0'..'9' || it == '-' || it == '_' })
        assertNotEquals(Pkce.nuovoVerifier(), Pkce.nuovoVerifier())
    }

    @Test
    fun challenge_non_contiene_piu_segno_uguale() {
        val challenge = Pkce.challenge("a+b=c&d")
        assertFalse(challenge.contains('+'))
        assertFalse(challenge.contains('='))
        repeat(10) {
            val casuale = Pkce.challenge(Pkce.nuovoVerifier())
            assertFalse(casuale.contains('+'))
            assertFalse(casuale.contains('='))
        }
    }

    @Test
    fun verifier_rispetta_il_range_rfc_7636() {
        assertFailsWith<IllegalArgumentException> { Pkce.nuovoVerifier(0) }
        assertFailsWith<IllegalArgumentException> { Pkce.nuovoVerifier(16) }
        assertFailsWith<IllegalArgumentException> { Pkce.nuovoVerifier(200) }
        assertEquals(43, Pkce.nuovoVerifier().length)
        assertEquals(128, Pkce.nuovoVerifier(96).length)
    }
}
