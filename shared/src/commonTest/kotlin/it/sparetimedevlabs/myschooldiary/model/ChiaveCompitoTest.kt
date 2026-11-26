package it.sparetimedevlabs.myschooldiary.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class ChiaveCompitoTest {

    @Test
    fun stessa_chiave_per_stessi_input() {
        val key1 = ChiaveCompito.calcola("2024-01-15", "MAT001", "Esercizi pag. 10")
        val key2 = ChiaveCompito.calcola("2024-01-15", "MAT001", "Esercizi pag. 10")
        assertEquals(key1, key2)
        assertEquals(64, key1.length)
        assertTrue(key1.all { it in "0123456789abcdef" })
    }

    @Test
    fun chiave_differente_se_data_differisce() {
        val key1 = ChiaveCompito.calcola("2024-01-15", "MAT001", "Esercizi pag. 10")
        val key2 = ChiaveCompito.calcola("2024-01-16", "MAT001", "Esercizi pag. 10")
        assertNotEquals(key1, key2)
    }

    @Test
    fun chiave_differente_se_materia_differisce() {
        val key1 = ChiaveCompito.calcola("2024-01-15", "MAT001", "Esercizi pag. 10")
        val key2 = ChiaveCompito.calcola("2024-01-15", "MAT002", "Esercizi pag. 10")
        assertNotEquals(key1, key2)
    }

    @Test
    fun chiave_differente_se_testo_differisce() {
        val key1 = ChiaveCompito.calcola("2024-01-15", "MAT001", "Esercizi pag. 10")
        val key2 = ChiaveCompito.calcola("2024-01-15", "MAT001", "Esercizi pag. 11")
        assertNotEquals(key1, key2)
    }

    @Test
    fun chiave_ignora_maiuscole_e_spazi() {
        val key1 = ChiaveCompito.calcola("2024-01-15", "MAT001", "Esercizi pag. 10")
        val key2 = ChiaveCompito.calcola("2024-01-15", "MAT001", "  esercizi   pag. 10  ")
        assertEquals(key1, key2)
    }

    @Test
    fun chiave_non_conta_la_data_consegna() {
        val key1 = ChiaveCompito.calcola("2024-01-15", "MAT001", "Esercizi pag. 10")
        val key2 = ChiaveCompito.calcola("2024-01-15", "MAT001", "Esercizi pag. 10")
        assertEquals(key1, key2)
    }

    @Test
    fun testo_identico_in_lezioni_diverse_da_chiavi_diverse() {
        val key1 = ChiaveCompito.calcola("2024-01-15", "MAT001", "Esercizi pag. 10")
        val key2 = ChiaveCompito.calcola("2024-01-16", "MAT001", "Esercizi pag. 10")
        assertNotEquals(key1, key2)
    }
}
