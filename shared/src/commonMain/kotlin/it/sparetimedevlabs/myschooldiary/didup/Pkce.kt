package it.sparetimedevlabs.myschooldiary.didup

import it.sparetimedevlabs.myschooldiary.security.CryptoPrimitives
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

@OptIn(ExperimentalEncodingApi::class)
object Pkce {
    private val base64Url = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT)

    fun nuovoVerifier(byteLength: Int = 32): String {
        val bytes = CryptoPrimitives.secureRandomBytes(byteLength)
        val verifier = base64Url.encode(bytes)
        require(verifier.length in 43..128) { "verifier must encode to 43..128 base64url characters" }
        return verifier
    }

    fun challenge(verifier: String): String {
        val digest = CryptoPrimitives.sha256(verifier.encodeToByteArray())
        return base64Url.encode(digest)
    }

    fun nuovoState(): String = nuovoVerifier()
}
