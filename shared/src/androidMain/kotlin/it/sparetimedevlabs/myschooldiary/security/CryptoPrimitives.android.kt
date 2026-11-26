package it.sparetimedevlabs.myschooldiary.security

import java.security.MessageDigest
import java.security.SecureRandom

actual object CryptoPrimitives {
    private val secureRandom = SecureRandom()

    actual fun sha256(bytes: ByteArray): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        return digest.digest(bytes)
    }

    actual fun secureRandomBytes(size: Int): ByteArray {
        require(size >= 0) { "Size must be non-negative: $size" }
        val bytes = ByteArray(size)
        secureRandom.nextBytes(bytes)
        return bytes
    }
}
