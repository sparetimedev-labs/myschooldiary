package it.sparetimedevlabs.myschooldiary.model

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class TempoScolasticoTest {

    @Test
    fun lunedi_diventa_martedi() {
        val lunedi = LocalDate(2024, 1, 15) // Lunedì
        assertEquals(DayOfWeek.MONDAY, lunedi.dayOfWeek)
        val domani = domaniScolastico(lunedi)
        assertEquals(LocalDate(2024, 1, 16), domani)
        assertEquals(DayOfWeek.TUESDAY, domani.dayOfWeek)
    }

    @Test
    fun giovedi_diventa_venerdi() {
        val giovedi = LocalDate(2024, 1, 18) // Giovedì
        assertEquals(DayOfWeek.THURSDAY, giovedi.dayOfWeek)
        val domani = domaniScolastico(giovedi)
        assertEquals(LocalDate(2024, 1, 19), domani)
        assertEquals(DayOfWeek.FRIDAY, domani.dayOfWeek)
    }

    @Test
    fun venerdi_diventa_lunedi() {
        val venerdi = LocalDate(2024, 1, 19) // Venerdì
        assertEquals(DayOfWeek.FRIDAY, venerdi.dayOfWeek)
        val domani = domaniScolastico(venerdi)
        assertEquals(LocalDate(2024, 1, 22), domani)
        assertEquals(DayOfWeek.MONDAY, domani.dayOfWeek)
    }

    @Test
    fun sabato_diventa_lunedi() {
        val sabato = LocalDate(2024, 1, 20) // Sabato
        assertEquals(DayOfWeek.SATURDAY, sabato.dayOfWeek)
        val domani = domaniScolastico(sabato)
        assertEquals(LocalDate(2024, 1, 22), domani)
        assertEquals(DayOfWeek.MONDAY, domani.dayOfWeek)
    }

    @Test
    fun domenica_diventa_lunedi() {
        val domenica = LocalDate(2024, 1, 21) // Domenica
        assertEquals(DayOfWeek.SUNDAY, domenica.dayOfWeek)
        val domani = domaniScolastico(domenica)
        assertEquals(LocalDate(2024, 1, 22), domani)
        assertEquals(DayOfWeek.MONDAY, domani.dayOfWeek)
    }

    @Test
    fun default_data_non_lancia_eccezioni() {
        val domani = domaniScolastico()
        assertNotNull(domani)
    }

    @Test
    fun giornoScolasticoSuccessivo_copreTuttiIGiorni() {
        // Lun -> Mar
        assertEquals(LocalDate(2024, 1, 16), giornoScolasticoSuccessivo(LocalDate(2024, 1, 15)))
        // Mar -> Mer
        assertEquals(LocalDate(2024, 1, 17), giornoScolasticoSuccessivo(LocalDate(2024, 1, 16)))
        // Mer -> Gio
        assertEquals(LocalDate(2024, 1, 18), giornoScolasticoSuccessivo(LocalDate(2024, 1, 17)))
        // Gio -> Ven
        assertEquals(LocalDate(2024, 1, 19), giornoScolasticoSuccessivo(LocalDate(2024, 1, 18)))
        // Ven -> Lun
        assertEquals(LocalDate(2024, 1, 22), giornoScolasticoSuccessivo(LocalDate(2024, 1, 19)))
        // Sab -> Lun
        assertEquals(LocalDate(2024, 1, 22), giornoScolasticoSuccessivo(LocalDate(2024, 1, 20)))
        // Dom -> Lun
        assertEquals(LocalDate(2024, 1, 22), giornoScolasticoSuccessivo(LocalDate(2024, 1, 21)))
    }

    @Test
    fun giornoScolasticoPrecedente_copreTuttiIGiorni() {
        // Ven -> Gio
        assertEquals(LocalDate(2024, 1, 18), giornoScolasticoPrecedente(LocalDate(2024, 1, 19)))
        // Gio -> Mer
        assertEquals(LocalDate(2024, 1, 17), giornoScolasticoPrecedente(LocalDate(2024, 1, 18)))
        // Mer -> Mar
        assertEquals(LocalDate(2024, 1, 16), giornoScolasticoPrecedente(LocalDate(2024, 1, 17)))
        // Mar -> Lun
        assertEquals(LocalDate(2024, 1, 15), giornoScolasticoPrecedente(LocalDate(2024, 1, 16)))
        // Lun -> Ven
        assertEquals(LocalDate(2024, 1, 12), giornoScolasticoPrecedente(LocalDate(2024, 1, 15)))
        // Sab -> Ven
        assertEquals(LocalDate(2024, 1, 19), giornoScolasticoPrecedente(LocalDate(2024, 1, 20)))
        // Dom -> Ven
        assertEquals(LocalDate(2024, 1, 19), giornoScolasticoPrecedente(LocalDate(2024, 1, 21)))
    }
}
