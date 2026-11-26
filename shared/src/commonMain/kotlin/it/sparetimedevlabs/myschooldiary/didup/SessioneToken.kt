package it.sparetimedevlabs.myschooldiary.didup

import kotlinx.serialization.Serializable

@Serializable
data class SessioneToken(
    val accessToken: String,
    val refreshToken: String?,
    val scadeIl: Long,
    val scope: String,
) {
    override fun toString(): String =
        "SessioneToken(accessToken=***, refreshToken=${if (refreshToken == null) "null" else "***"}, scadeIl=$scadeIl, scope=$scope)"
}
