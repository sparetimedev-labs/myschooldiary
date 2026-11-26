package it.sparetimedevlabs.myschooldiary.didup

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.datetime.Instant

class ArgoConfigTest {

    @Test
    fun dataHeader_formato_specifica_in_utc() {
        assertEquals("1970-01-01 00:00:00.000", ArgoConfig.dataHeader(Instant.fromEpochMilliseconds(0)))
        assertEquals(
            "2023-11-14 22:13:20.123",
            ArgoConfig.dataHeader(Instant.fromEpochMilliseconds(1700000000123L)),
        )
    }

    @Test
    fun default_config_usa_https_e_host_portaleargo() {
        val config = ArgoConfig.DEFAULT
        assertEquals("https://didattica.portaleargo.it/famiglia/api/", config.apiBase)
        assertTrue(config.apiBase.startsWith("https://"))
        assertTrue(config.oauthAuthUrl.startsWith("https://"))
        assertTrue(config.oauthTokenUrl.startsWith("https://"))
        assertTrue(config.ssoLoginUrl.startsWith("https://"))

        assertTrue(ArgoConfig.isUrlValido(config.apiBase, consentiTest = false))
        assertTrue(ArgoConfig.isUrlValido(config.oauthAuthUrl, consentiTest = false))
        assertTrue(ArgoConfig.isUrlValido(config.oauthTokenUrl, consentiTest = false))
        assertTrue(ArgoConfig.isUrlValido(config.ssoLoginUrl, consentiTest = false))
    }

    @Test
    fun validazione_url_rifiuta_http_per_argo() {
        assertFalse(ArgoConfig.isUrlValido("http://www.portaleargo.it/api", consentiTest = false))
        assertFalse(ArgoConfig.isUrlValido("http://auth.portaleargo.it/oauth2", consentiTest = false))
    }

    @Test
    fun validazione_url_rifiuta_domini_esterni() {
        assertFalse(ArgoConfig.isUrlValido("https://evil.com/api", consentiTest = false))
        assertFalse(ArgoConfig.isUrlValido("https://portaleargo.it.attacker.com/api", consentiTest = false))
        assertFalse(ArgoConfig.isUrlValido("https://notargo.com", consentiTest = false))
    }

    @Test
    fun validazione_url_consente_loopback_per_test() {
        assertTrue(ArgoConfig.isUrlValido("http://127.0.0.1:8080/api", consentiTest = true))
        assertTrue(ArgoConfig.isUrlValido("http://localhost:8080/api", consentiTest = true))
        assertTrue(ArgoConfig.isUrlValido("http://[::1]:8080/api", consentiTest = true))
        assertTrue(ArgoConfig.isUrlValido("http://auth.test:8080/api", consentiTest = true))

        assertFalse(ArgoConfig.isUrlValido("http://127.0.0.1:8080/api", consentiTest = false))
        assertFalse(ArgoConfig.isUrlValido("http://localhost:8080/api", consentiTest = false))
    }

    @Test
    fun costruttore_valida_gli_endpoint() {
        assertFailsWith<IllegalArgumentException> {
            ArgoConfig(
                apiBase = "https://evil.com/api",
                pathDashboard = "dashboard",
                oauthAuthUrl = "https://auth.portaleargo.it/oauth2/auth",
                oauthTokenUrl = "https://auth.portaleargo.it/oauth2/token",
                ssoLoginUrl = "https://www.portaleargo.it/auth/sso/login",
                clientId = "client-id",
                redirectUri = "app://callback",
                scopes = listOf("openid"),
                clientVersion = "1.0.0",
                consentiTestUrl = false,
            )
        }
    }
}
