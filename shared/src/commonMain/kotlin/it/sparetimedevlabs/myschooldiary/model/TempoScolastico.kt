package it.sparetimedevlabs.myschooldiary.model

import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn

/**
 * Ritorna la data odierna secondo il fuso orario di sistema corrente.
 */
fun oggi(): LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())

/**
 * Calcola il giorno scolastico successivo a partire dalla data specificata.
 * Lun-Gio -> +1 giorno; Ven -> +3 giorni (Lunedì); Sab -> +2 giorni; Dom -> +1 giorno.
 */
fun giornoScolasticoSuccessivo(data: LocalDate): LocalDate = when (data.dayOfWeek) {
    DayOfWeek.FRIDAY -> data.plus(3, DateTimeUnit.DAY)
    DayOfWeek.SATURDAY -> data.plus(2, DateTimeUnit.DAY)
    DayOfWeek.SUNDAY -> data.plus(1, DateTimeUnit.DAY)
    else -> data.plus(1, DateTimeUnit.DAY)
}

/**
 * Calcola il giorno scolastico precedente a partire dalla data specificata.
 * Mar-Ven -> -1 giorno; Lun -> -3 giorni (Venerdì); Sab -> -1 giorno; Dom -> -2 giorni.
 */
fun giornoScolasticoPrecedente(data: LocalDate): LocalDate = when (data.dayOfWeek) {
    DayOfWeek.MONDAY -> data.plus(-3, DateTimeUnit.DAY)
    DayOfWeek.SATURDAY -> data.plus(-1, DateTimeUnit.DAY)
    DayOfWeek.SUNDAY -> data.plus(-2, DateTimeUnit.DAY)
    else -> data.plus(-1, DateTimeUnit.DAY)
}

/**
 * Funzione di utilità per calcolare il "domani" scolastico a partire dalla data odierna (o da quella specificata).
 * Visto che il weekend non esiste nell'app, se il giorno successivo cade
 * di Sabato o Domenica, viene posticipato automaticamente a Lunedì.
 */
fun domaniScolastico(
    oggi: LocalDate = oggi()
): LocalDate = giornoScolasticoSuccessivo(oggi)
