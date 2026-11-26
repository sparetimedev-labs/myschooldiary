package it.sparetimedevlabs.myschooldiary.didup

import kotlinx.serialization.Serializable

@Serializable
data class CredenzialiArgo(
    val codiceScuola: String,
    val username: String,
    val password: String,
) {
    override fun toString(): String =
        "CredenzialiArgo(codiceScuola=$codiceScuola, username=$username, password=***)"
}
