package it.sparetimedevlabs.myschooldiary.didup

import kotlinx.serialization.Serializable

/**
 * Scheda alunno restituita da `POST /login` (una per figlio con account genitore).
 *
 * [alunnoId] è la chiave stabile usata per partizionare i dati locali; il [token] (x-auth-token)
 * può cambiare a ogni login e non deve mai essere usato come identificativo.
 */
@Serializable
data class ProfiloAlunno(
    val alunnoId: String,
    val nominativo: String,
    val descrizioneScuola: String = "",
    val token: String = "",
    val codMin: String,
    val opzioni: Map<String, String> = emptyMap(),
) {
    /** Copia priva di token/opzioni, adatta alla persistenza locale non cifrata. */
    fun senzaSegreti(): ProfiloAlunno = copy(token = "", opzioni = emptyMap())

    override fun toString(): String =
        "ProfiloAlunno(alunnoId=$alunnoId, nominativo=$nominativo, descrizioneScuola=$descrizioneScuola, " +
            "token=***, codMin=$codMin)"
}
