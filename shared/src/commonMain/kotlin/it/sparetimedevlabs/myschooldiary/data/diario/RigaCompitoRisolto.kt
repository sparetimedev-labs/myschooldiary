package it.sparetimedevlabs.myschooldiary.data.diario

import it.sparetimedevlabs.myschooldiary.model.CompitoDiario

data class RigaCompitoRisolto(
    val chiave: String,
    val dataConsegna: String,
    val dataAssegnazione: String,
    val pkMateria: String,
    val materia: String,
    val testo: String,
    val docente: String,
    val modificato: Boolean,
    val dataConsegnaOriginale: String?,
    val custom: Boolean = false
) {
    fun aModello() = CompitoDiario(
        chiave = chiave,
        dataConsegna = dataConsegna,
        dataAssegnazione = dataAssegnazione,
        pkMateria = pkMateria,
        materia = materia,
        testo = testo,
        docente = docente,
        modificato = modificato,
        dataConsegnaOriginale = dataConsegnaOriginale,
        custom = custom
    )
}
