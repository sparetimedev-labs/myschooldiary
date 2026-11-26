package it.sparetimedevlabs.myschooldiary.model

import kotlin.test.Test
import kotlin.test.assertEquals

class NormalizzaTestoTest {

    @Test
    fun normalizza_trae_spazi_unifica() {
        assertEquals("hello world", NormalizzaTesto.normalizza("hello   world"))
        assertEquals("hello world", NormalizzaTesto.normalizza("hello\tworld"))
        assertEquals("hello world", NormalizzaTesto.normalizza("hello\nworld"))
    }

    @Test
    fun normalizza_rimuove_spazi_esterne() {
        assertEquals("hello world", NormalizzaTesto.normalizza("  hello world  "))
        assertEquals("hello world", NormalizzaTesto.normalizza("\thello world\n"))
    }

    @Test
    fun normalizza_conserva_diacritici() {
        assertEquals("città", NormalizzaTesto.normalizza("Città"))
        assertEquals("citta", NormalizzaTesto.normalizza("citta"))
    }

    @Test
    fun normalizza_lowercase() {
        assertEquals("compito di matematica", NormalizzaTesto.normalizza("COMPITO DI MATEMATICA"))
    }
}
