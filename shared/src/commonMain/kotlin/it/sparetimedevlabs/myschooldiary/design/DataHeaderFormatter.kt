package it.sparetimedevlabs.myschooldiary.design

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month

object DataHeaderFormatter {
    fun formatta(data: LocalDate): String {
        val giornoStr = when (data.dayOfWeek) {
            DayOfWeek.MONDAY -> "LUN"
            DayOfWeek.TUESDAY -> "MAR"
            DayOfWeek.WEDNESDAY -> "MER"
            DayOfWeek.THURSDAY -> "GIO"
            DayOfWeek.FRIDAY -> "VEN"
            DayOfWeek.SATURDAY -> "SAB"
            DayOfWeek.SUNDAY -> "DOM"
            else -> data.dayOfWeek.name.take(3)
        }
        val meseStr = when (data.month) {
            Month.JANUARY -> "GEN"
            Month.FEBRUARY -> "FEB"
            Month.MARCH -> "MAR"
            Month.APRIL -> "APR"
            Month.MAY -> "MAG"
            Month.JUNE -> "GIU"
            Month.JULY -> "LUG"
            Month.AUGUST -> "AGO"
            Month.SEPTEMBER -> "SET"
            Month.OCTOBER -> "OTT"
            Month.NOVEMBER -> "NOV"
            Month.DECEMBER -> "DIC"
            else -> data.month.name.take(3)
        }
        return "$giornoStr ${data.dayOfMonth} $meseStr"
    }
}
