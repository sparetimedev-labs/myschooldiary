package it.sparetimedevlabs.myschooldiary.security

import it.sparetimedevlabs.myschooldiary.didup.SessioneToken
import kotlinx.serialization.Serializable

@Serializable
data class SessionAccount(
    val codiceScuola: String,
    val username: String,
)

@Serializable
data class QuickUnlockEnrollment(
    val enrolledQuickUnlock: Boolean,
    val enrolledMode: String? = null,
    val enrolledDomainState: String? = null,
)

interface SessionStore {
    fun salvaSessione(sessione: SessioneToken)
    fun leggiSessione(): SessioneToken?
    fun cancellaSessione()

    fun salvaAccount(codiceScuola: String, username: String)
    fun leggiAccount(): SessionAccount?
    fun cancellaAccount()

    fun salvaQuickUnlock(enrolledQuickUnlock: Boolean, enrolledMode: String? = null, enrolledDomainState: String? = null)
    fun leggiQuickUnlock(): QuickUnlockEnrollment

    fun cancella()
}

fun SessionStore.leggi(): SessioneToken? = leggiSessione()
fun SessionStore.salva(sessione: SessioneToken) = salvaSessione(sessione)
