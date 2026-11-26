package it.sparetimedevlabs.myschooldiary.didup

import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

data class ArgoConfig(
    val apiBase: String,
    val pathDashboard: String,
    val oauthAuthUrl: String,
    val oauthTokenUrl: String,
    val ssoLoginUrl: String,
    val clientId: String,
    val redirectUri: String,
    val scopes: List<String>,
    val clientVersion: String,
    val pathLogin: String = "login",
    val pathProfilo: String = "profilo",
    val consentiTestUrl: Boolean = true,
) {
    init {
        require(isUrlValido(apiBase, consentiTestUrl)) { "apiBase non valido: $apiBase" }
        require(isUrlValido(oauthAuthUrl, consentiTestUrl)) { "oauthAuthUrl non valido: $oauthAuthUrl" }
        require(isUrlValido(oauthTokenUrl, consentiTestUrl)) { "oauthTokenUrl non valido: $oauthTokenUrl" }
        require(isUrlValido(ssoLoginUrl, consentiTestUrl)) { "ssoLoginUrl non valido: $ssoLoginUrl" }
    }

    companion object {
        const val HEADER_CLIENT_VERSION = "argo-client-version"
        const val HEADER_DATE_EXPIRY = "x-date-exp-auth"
        const val HEADER_AUTHORIZATION = "Authorization"
        const val HEADER_RETRY_AFTER = "Retry-After"
        const val HEADER_AUTH_TOKEN = "x-auth-token"
        const val HEADER_COD_MIN = "x-cod-min"
        const val ENVELOPE_DATA = "data"
        const val ENVELOPE_DATI = "dati"
        const val KEY_REGISTRO = "registro"
        const val KEY_COMPITI = "compiti"
        const val KEY_DAT_GIORNO = "dat_giorno"
        const val KEY_DAT_GIORNO_CAMEL = "datGiorno"
        const val KEY_DOCENTE = "docente"
        const val KEY_MATERIA = "materia"
        const val KEY_PK_MATERIA = "pk_materia"
        const val KEY_PK_MATERIA_CAMEL = "pkMateria"
        const val KEY_COMPITO = "compito"
        const val KEY_DATA_CONSEGNA = "data_consegna"
        const val KEY_DATA_CONSEGNA_CAMEL = "dataConsegna"
        const val KEY_RESPONSE_TYPE = "response_type"
        const val KEY_PROMPT = "prompt"
        const val KEY_STATE = "state"
        const val KEY_NONCE = "nonce"
        const val KEY_SCOPE = "scope"
        const val KEY_CODE_CHALLENGE = "code_challenge"
        const val KEY_CODE_CHALLENGE_METHOD = "code_challenge_method"
        const val KEY_REDIRECT_URI = "redirect_uri"
        const val KEY_CLIENT_ID = "client_id"
        const val KEY_LOGIN_CHALLENGE = "login_challenge"
        const val KEY_CODE = "code"
        const val KEY_CHALLENGE = "challenge"
        const val KEY_PREFILL = "prefill"
        const val KEY_CUSTOMER_CODE = "famiglia_customer_code"
        const val KEY_USERNAME = "username"
        const val KEY_PASSWORD = "password"
        const val KEY_LOGIN = "login"
        const val KEY_GRANT_TYPE = "grant_type"
        const val KEY_CODE_VERIFIER = "code_verifier"
        const val KEY_ACCESS_TOKEN = "access_token"
        const val KEY_REFRESH_TOKEN = "refresh_token"
        const val KEY_EXPIRES_IN = "expires_in"
        const val VALUE_RESPONSE_TYPE_CODE = "code"
        const val VALUE_PROMPT_LOGIN = "login"
        const val VALUE_CHALLENGE_METHOD_S256 = "S256"
        const val VALUE_PREFILL_FALSE = "false"
        const val VALUE_LOGIN_TRUE = "true"
        const val VALUE_GRANT_AUTHORIZATION_CODE = "authorization_code"
        const val VALUE_GRANT_REFRESH_TOKEN = "refresh_token"

        val DEFAULT: ArgoConfig = ArgoConfig(
            apiBase = "https://didattica.portaleargo.it/famiglia/api/",
            pathDashboard = "dashboard/dashboard",
            oauthAuthUrl = "https://auth.portaleargo.it/oauth2/auth",
            oauthTokenUrl = "https://auth.portaleargo.it/oauth2/token",
            ssoLoginUrl = "https://www.portaleargo.it/auth/sso/login",
            clientId = "72fd6dea-d0ab-4bb9-8eaa-3ac24c84886c",
            redirectUri = "it.argosoft.didup.famiglia.new://login-callback",
            scopes = listOf("openid", "offline", "profile", "user.roles", "argo"),
            clientVersion = "1.30.3",
            consentiTestUrl = false,
        )

        fun isUrlValido(url: String, consentiTest: Boolean = true): Boolean {
            val regex = Regex("""^(https?)://(\[[0-9a-fA-F:]+]|[a-zA-Z0-9.-]+)(?::(\d+))?(?:/.*)?$""")
            val match = regex.matchEntire(url) ?: return false
            val scheme = match.groupValues[1]
            val rawHost = match.groupValues[2]
            val host = rawHost.removePrefix("[").removeSuffix("]").lowercase()

            if (consentiTest) {
                val isLoopback = host == "localhost" || host == "127.0.0.1" || host == "::1" || host == "0.0.0.0" || host.endsWith(".test")
                if (isLoopback) return true
            }
            if (scheme != "https") return false
            return host == "portaleargo.it" || host.endsWith(".portaleargo.it")
        }

        fun validaHost(url: String, consentiTest: Boolean = false): Boolean = isUrlValido(url, consentiTest)

        fun dataHeader(scadenza: Instant): String {
            val dt = scadenza.toLocalDateTime(TimeZone.UTC)
            val anno = dt.year.toString().padStart(4, '0')
            val mese = dt.monthNumber.toString().padStart(2, '0')
            val giorno = dt.dayOfMonth.toString().padStart(2, '0')
            val ora = dt.hour.toString().padStart(2, '0')
            val minuto = dt.minute.toString().padStart(2, '0')
            val secondo = dt.second.toString().padStart(2, '0')
            val millis = (dt.nanosecond / 1_000_000).toString().padStart(3, '0')
            return "$anno-$mese-$giorno $ora:$minuto:$secondo.$millis"
        }
    }
}
