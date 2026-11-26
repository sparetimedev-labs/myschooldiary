package it.sparetimedevlabs.myschooldiary.security

import it.sparetimedevlabs.myschooldiary.didup.CredenzialiArgo

interface SecretStore {
    fun haCredenziali(): Boolean
    fun leggiProfiloSalvataggio(): Pair<String, String>?
    suspend fun salva(credenziali: CredenzialiArgo): AuthOutcome<Unit>
    suspend fun leggi(): AuthOutcome<CredenzialiArgo>
    fun cancella()
}
