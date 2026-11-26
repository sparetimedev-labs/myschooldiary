package it.sparetimedevlabs.myschooldiary.model

enum class TipoAlert {
    COMPITO_SENZA_SCADENZA,
    SESSIONE_SCADUTA,
    ERRORE_SINCRO
}

data class Alert(
    val chiave: String,
    val tipo: TipoAlert,
    val materia: String,
    val docente: String,
    val dataLezione: String,
    val testo: String,
    val sorteggiatoIl: Long,
    val risoltoIl: Long?,
    val letto: Boolean
)
