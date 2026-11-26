package it.sparetimedevlabs.myschooldiary.security

import it.sparetimedevlabs.myschooldiary.didup.CredenzialiArgo
import it.sparetimedevlabs.myschooldiary.didup.SessioneToken
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SecretRedactionTest {

    @Test
    fun credenzialiArgoRedactsPassword() {
        val clearPassword = "SuperSecretPassword123!"
        val credenziali = CredenzialiArgo(
            codiceScuola = "SG12345",
            username = "mario.rossi",
            password = clearPassword,
        )

        val stringRepr = credenziali.toString()

        assertEquals("CredenzialiArgo(codiceScuola=SG12345, username=mario.rossi, password=***)", stringRepr)
        assertFalse(stringRepr.contains(clearPassword), "ToString must never reveal the plaintext password")
        assertTrue(stringRepr.contains("codiceScuola=SG12345"))
        assertTrue(stringRepr.contains("username=mario.rossi"))
    }

    @Test
    fun sessioneTokenRedactsAccessTokenAndRefreshTokenWhenPresent() {
        val clearAccessToken = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.topsecret"
        val clearRefreshToken = "dGhpcy1pcy1hLXJlZnJlc2gtdG9rZW4="
        val sessione = SessioneToken(
            accessToken = clearAccessToken,
            refreshToken = clearRefreshToken,
            scadeIl = 1735689600L,
            scope = "openid profile didup",
        )

        val stringRepr = sessione.toString()

        assertEquals(
            "SessioneToken(accessToken=***, refreshToken=***, scadeIl=1735689600, scope=openid profile didup)",
            stringRepr
        )
        assertFalse(stringRepr.contains(clearAccessToken), "ToString must never reveal plaintext access token")
        assertFalse(stringRepr.contains(clearRefreshToken), "ToString must never reveal plaintext refresh token")
        assertTrue(stringRepr.contains("scadeIl=1735689600"))
        assertTrue(stringRepr.contains("scope=openid profile didup"))
    }

    @Test
    fun sessioneTokenHandlesNullRefreshTokenWithoutRedactionStars() {
        val clearAccessToken = "bearer-secret-token"
        val sessione = SessioneToken(
            accessToken = clearAccessToken,
            refreshToken = null,
            scadeIl = 1735689600L,
            scope = "openid",
        )

        val stringRepr = sessione.toString()

        assertEquals(
            "SessioneToken(accessToken=***, refreshToken=null, scadeIl=1735689600, scope=openid)",
            stringRepr
        )
        assertFalse(stringRepr.contains(clearAccessToken))
        assertTrue(stringRepr.contains("refreshToken=null"))
    }
}
