package it.sparetimedevlabs.myschooldiary.model

data class CompitoDiario(
    val chiave: String,
    val dataConsegna: String,
    val dataAssegnazione: String,
    val pkMateria: String,
    val materia: String,
    val testo: String,
    val docente: String,
    val modificato: Boolean = false,
    val dataConsegnaOriginale: String? = null,
    val custom: Boolean = false
)
