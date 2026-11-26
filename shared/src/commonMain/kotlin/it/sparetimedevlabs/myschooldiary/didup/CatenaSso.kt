package it.sparetimedevlabs.myschooldiary.didup

import io.ktor.client.HttpClient
import io.ktor.client.request.forms.submitForm
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.request
import io.ktor.http.HttpHeaders
import io.ktor.http.Parameters
import io.ktor.http.URLBuilder
import io.ktor.http.URLProtocol
import io.ktor.http.Url
import io.ktor.http.fromCookieToGmtDate
import io.ktor.http.parameters
import io.ktor.http.takeFrom
import it.sparetimedevlabs.myschooldiary.security.CryptoPrimitives
import kotlin.coroutines.cancellation.CancellationException
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlinx.datetime.Clock

@OptIn(ExperimentalEncodingApi::class)
open class CatenaSso(
    private val client: HttpClient,
    private val config: ArgoConfig,
) {
    private class VoceCookie(
        val nome: String,
        val valore: String,
        val host: String,
        val secure: Boolean,
        val scadenza: Long?,
    )

    open suspend fun ottieniCode(credenziali: CredenzialiArgo, verifier: String, state: String): String {
        if (AccountDemo.isDemo(credenziali.codiceScuola)) {
            return "DEMO_CODE"
        }
        val cookie = mutableMapOf<Pair<String, String>, VoceCookie>()

        val challenge = autorizza(verifier, state, cookie)

        val rispostaSso = eseguiHttp {
            client.submitForm(
                url = config.ssoLoginUrl,
                formParameters = parameters {
                    append(ArgoConfig.KEY_CHALLENGE, challenge)
                    append(ArgoConfig.KEY_CLIENT_ID, config.clientId)
                    append(ArgoConfig.KEY_PREFILL, ArgoConfig.VALUE_PREFILL_FALSE)
                    append(ArgoConfig.KEY_CUSTOMER_CODE, credenziali.codiceScuola)
                    append(ArgoConfig.KEY_USERNAME, credenziali.username)
                    append(ArgoConfig.KEY_PASSWORD, credenziali.password)
                    append(ArgoConfig.KEY_LOGIN, ArgoConfig.VALUE_LOGIN_TRUE)
                },
            )
        }
        raccogliCookie(rispostaSso, cookie)
        val dopoLogin = rispostaSso.headers[HttpHeaders.Location]
            ?: throw DidupError.Credenziali(rispostaSso.status.value)

        var corrente = risolvi(config.ssoLoginUrl, dopoLogin, "redirect-1")
        val location2 = segui(corrente, cookie, true, "redirect-1")
        corrente = risolvi(corrente, location2, "redirect-2")
        val location3 = segui(corrente, cookie, false, "redirect-2", accettaRedirectHtml = true)
        corrente = risolvi(corrente, location3, "redirect-3")
        val locationFinale = segui(corrente, cookie, true, "redirect-3")

        val parametri = parametriQuery(locationFinale, "code")
        val code = parametri[ArgoConfig.KEY_CODE] ?: throw DidupError.FlussoCambiato("code")
        val statoRicevuto = parametri[ArgoConfig.KEY_STATE] ?: throw DidupError.FlussoCambiato("state")
        if (statoRicevuto != state) {
            throw DidupError.FlussoCambiato("state")
        }
        return code
    }

    private suspend fun autorizza(
        verifier: String,
        state: String,
        cookie: MutableMap<Pair<String, String>, VoceCookie>,
    ): String {
        val url = URLBuilder(config.oauthAuthUrl).apply {
            parameters.append(ArgoConfig.KEY_REDIRECT_URI, config.redirectUri)
            parameters.append(ArgoConfig.KEY_CLIENT_ID, config.clientId)
            parameters.append(ArgoConfig.KEY_RESPONSE_TYPE, ArgoConfig.VALUE_RESPONSE_TYPE_CODE)
            parameters.append(ArgoConfig.KEY_PROMPT, ArgoConfig.VALUE_PROMPT_LOGIN)
            parameters.append(ArgoConfig.KEY_STATE, state)
            parameters.append(ArgoConfig.KEY_NONCE, nuovoNonce())
            parameters.append(ArgoConfig.KEY_SCOPE, config.scopes.joinToString(" "))
            parameters.append(ArgoConfig.KEY_CODE_CHALLENGE, Pkce.challenge(verifier))
            parameters.append(ArgoConfig.KEY_CODE_CHALLENGE_METHOD, ArgoConfig.VALUE_CHALLENGE_METHOD_S256)
        }.build()

        val risposta = eseguiHttp {
            client.get(url)
        }
        if (risposta.status.value != 302) throw DidupError.FlussoCambiato("authorize")
        raccogliCookie(risposta, cookie)
        val location = risposta.headers[HttpHeaders.Location] ?: throw DidupError.FlussoCambiato("authorize")
        return parametriQuery(location, "login-challenge")[ArgoConfig.KEY_LOGIN_CHALLENGE]
            ?: throw DidupError.FlussoCambiato("login-challenge")
    }

    private suspend fun segui(
        partenza: String,
        cookie: MutableMap<Pair<String, String>, VoceCookie>,
        conCookie: Boolean,
        punto: String,
        accettaRedirectHtml: Boolean = false,
    ): String {
        val parsedPartenza = Url(partenza)
        val risposta = eseguiHttp {
            client.get(parsedPartenza) {
                if (conCookie) {
                    val intestazione = intestazioneCookie(cookie, parsedPartenza)
                    if (intestazione != null) {
                        header(HttpHeaders.Cookie, intestazione)
                    }
                }
            }
        }
        raccogliCookie(risposta, cookie)
        val location = risposta.headers[HttpHeaders.Location]
        return if (location != null) {
            location
        } else if (accettaRedirectHtml) {
            estraiHrefRedirect(risposta.bodyAsText()) ?: throw DidupError.FlussoCambiato(punto)
        } else {
            throw DidupError.FlussoCambiato(punto)
        }
    }

    private fun nuovoNonce(): String {
        val bytes = CryptoPrimitives.secureRandomBytes(32)
        return Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT).encode(bytes)
    }

    private fun raccogliCookie(
        risposta: HttpResponse,
        cookie: MutableMap<Pair<String, String>, VoceCookie>,
    ) {
        val url = risposta.request.url
        val ora = Clock.System.now().toEpochMilliseconds()
        val intestazioni = risposta.headers.getAll(HttpHeaders.SetCookie).orEmpty()
            .flatMap { it.split(SEPARATORE_SET_COOKIE_REGEX) }
        for (testo in intestazioni) {
            val parti = testo.split(';')
            val testa = parti.first()
            val separatore = testa.indexOf('=')
            if (separatore <= 0) continue
            val nome = testa.substring(0, separatore).trim()
            val valore = testa.substring(separatore + 1).trim()
            var secure = false
            var maxAge: Long? = null
            var expires: String? = null
            for (attributo in parti.drop(1)) {
                val sep = attributo.indexOf('=')
                val nomeAttributo = (if (sep < 0) attributo else attributo.substring(0, sep)).trim()
                val valoreAttributo = if (sep < 0) "" else attributo.substring(sep + 1).trim()
                when (nomeAttributo.lowercase()) {
                    "secure" -> secure = true
                    "max-age" -> maxAge = valoreAttributo.toLongOrNull()
                    "expires" -> expires = valoreAttributo
                }
            }
            val chiave = url.host to nome
            val scadenza = when {
                maxAge != null && maxAge <= 0L -> {
                    cookie.remove(chiave)
                    continue
                }
                maxAge != null -> {
                    val secondi = maxAge
                    if (secondi > MAX_AGE_SECONDI) Long.MAX_VALUE else ora + secondi * 1000
                }
                else -> scadenzaDaExpires(expires)
            }
            if (scadenza != null && scadenza <= ora) {
                cookie.remove(chiave)
                continue
            }
            cookie[chiave] = VoceCookie(nome, valore, url.host, secure, scadenza)
        }
    }

    private fun scadenzaDaExpires(testo: String?): Long? {
        if (testo == null) return null
        return try {
            testo.fromCookieToGmtDate().timestamp
        } catch (_: Exception) {
            null
        }
    }

    private fun intestazioneCookie(
        cookie: MutableMap<Pair<String, String>, VoceCookie>,
        url: Url,
    ): String? {
        val ora = Clock.System.now().toEpochMilliseconds()
        val it = cookie.entries.iterator()
        while (it.hasNext()) {
            val entry = it.next()
            val scadenza = entry.value.scadenza
            if (scadenza != null && scadenza <= ora) {
                it.remove()
            }
        }
        val inviabili = cookie.values.filter { voce ->
            voce.host == url.host && (!voce.secure || url.protocol == URLProtocol.HTTPS)
        }
        if (inviabili.isEmpty()) return null
        return inviabili.joinToString("; ") { "${it.nome}=${it.valore}" }
    }

    private fun risolvi(partenza: String, location: String, punto: String): String {
        return try {
            val trimmed = location.trim()
            if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                val url = Url(trimmed)
                url.toString()
            } else if (trimmed.contains("://")) {
                throw DidupError.FlussoCambiato(punto)
            } else {
                val base = Url(partenza)
                val resolved = URLBuilder(base).apply {
                    takeFrom(trimmed)
                }.build()
                if (resolved.protocol != URLProtocol.HTTP && resolved.protocol != URLProtocol.HTTPS) {
                    throw DidupError.FlussoCambiato(punto)
                }
                resolved.toString()
            }
        } catch (e: DidupError) {
            throw e
        } catch (_: Exception) {
            throw DidupError.FlussoCambiato(punto)
        }
    }

    private fun parametriQuery(indirizzo: String, punto: String): Map<String, String> {
        val query = indirizzo.substringAfter('?', "").substringBefore('#')
        if (query.isEmpty()) return emptyMap()
        return try {
            query.split('&').mapNotNull { coppia ->
                val separatore = coppia.indexOf('=')
                if (separatore < 0) {
                    null
                } else {
                    decodificaForm(coppia.substring(0, separatore)) to
                        decodificaForm(coppia.substring(separatore + 1))
                }
            }.toMap()
        } catch (_: Exception) {
            throw DidupError.FlussoCambiato(punto)
        }
    }

    private fun decodificaForm(testo: String): String {
        if (!testo.contains('%') && !testo.contains('+')) return testo
        val bytes = mutableListOf<Byte>()
        var i = 0
        while (i < testo.length) {
            val c = testo[i]
            when (c) {
                '+' -> {
                    bytes.add(' '.code.toByte())
                    i += 1
                }
                '%' -> {
                    if (i + 2 >= testo.length) throw IllegalArgumentException("percentuale incompleta")
                    val hexStr = testo.substring(i + 1, i + 3)
                    val byteVal = hexStr.toIntOrNull(16) ?: throw IllegalArgumentException("hex non valido")
                    bytes.add(byteVal.toByte())
                    i += 3
                }
                else -> {
                    val inizio = i
                    while (i < testo.length && testo[i] != '%' && testo[i] != '+') i++
                    val chunkBytes = testo.substring(inizio, i).encodeToByteArray()
                    for (b in chunkBytes) {
                        bytes.add(b)
                    }
                }
            }
        }
        return bytes.toByteArray().decodeToString()
    }

    private suspend fun eseguiHttp(block: suspend () -> HttpResponse): HttpResponse {
        return try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: DidupError) {
            throw e
        } catch (e: Exception) {
            throw DidupError.ReteAssente(e::class.simpleName ?: "NetworkError")
        }
    }

    companion object {
        private const val MAX_AGE_SECONDI = (Long.MAX_VALUE - 1) / 1000
        private val SEPARATORE_SET_COOKIE_REGEX = Regex(""",\s*(?=[^\s;,=]+=)""")
        private val TAG_HTML_REGEX = Regex("""<[a-zA-Z][a-zA-Z0-9]*\b([^>]*)>""", RegexOption.IGNORE_CASE)
        private val ATTR_REDIRECT_REGEX = Regex("""(?:\s|^)data-auth-app-redirect(?=[\s=>/]|$)""", RegexOption.IGNORE_CASE)
        private val HREF_REGEX = Regex("""(?:\s|^)href\s*=\s*(?:"([^"]*)"|'([^']*)')""", RegexOption.IGNORE_CASE)

        internal fun estraiHrefRedirect(html: String): String? {
            for (match in TAG_HTML_REGEX.findAll(html)) {
                val attributi = match.groupValues[1]
                if (ATTR_REDIRECT_REGEX.containsMatchIn(attributi)) {
                    val hrefMatch = HREF_REGEX.find(attributi) ?: continue
                    val rawHref = hrefMatch.groupValues[1].ifEmpty { hrefMatch.groupValues[2] }
                    if (rawHref.isNotBlank()) {
                        return rawHref.trim().replace("&amp;", "&")
                    }
                }
            }
            return null
        }
    }
}
