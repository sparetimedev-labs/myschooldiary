package it.sparetimedevlabs.myschooldiary.didup

sealed class DidupError(message: String? = null) : Exception(message) {
    data class Credenziali(val httpStatus: Int?) : DidupError("Credenziali non valide ($httpStatus)")
    data class FlussoCambiato(val punto: String) : DidupError("Flusso di autenticazione modificato: $punto")
    data object SessioneScaduta : DidupError("Sessione scaduta")
    data class TroppeRichieste(val retryAfterSecondi: Long?) : DidupError("Troppe richieste")
    data class VersioneObsoleta(val ricevuta: String?) : DidupError("Versione obsoleta")
    data class ReteAssente(val causa: String) : DidupError("Rete assente: $causa")
    data class SchemaDrift(val motivo: String, val campiMancanti: List<String> = emptyList()) : DidupError(motivo)
    data class Altro(val httpStatus: Int?) : DidupError("Errore HTTP $httpStatus")
}
