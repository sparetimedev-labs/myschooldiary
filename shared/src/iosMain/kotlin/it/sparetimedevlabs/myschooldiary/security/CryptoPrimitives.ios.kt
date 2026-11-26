package it.sparetimedevlabs.myschooldiary.security

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import platform.CoreCrypto.CC_SHA256
import platform.CoreCrypto.CC_SHA256_DIGEST_LENGTH
import platform.Security.SecRandomCopyBytes
import platform.Security.errSecSuccess
import platform.Security.kSecRandomDefault

@OptIn(ExperimentalForeignApi::class)
actual object CryptoPrimitives {
    actual fun sha256(bytes: ByteArray): ByteArray {
        val digest = ByteArray(CC_SHA256_DIGEST_LENGTH)
        digest.usePinned { pinnedDigest ->
            val outPtr = pinnedDigest.addressOf(0).reinterpret<kotlinx.cinterop.UByteVar>()
            if (bytes.isEmpty()) {
                CC_SHA256(null, 0u, outPtr)
            } else {
                bytes.usePinned { pinnedBytes ->
                    CC_SHA256(
                        pinnedBytes.addressOf(0),
                        bytes.size.toUInt(),
                        outPtr
                    )
                }
            }
        }
        return digest
    }

    actual fun secureRandomBytes(size: Int): ByteArray {
        require(size >= 0) { "Size must be non-negative: $size" }
        if (size == 0) return ByteArray(0)
        val bytes = ByteArray(size)
        bytes.usePinned { pinnedBytes ->
            val status = SecRandomCopyBytes(kSecRandomDefault, size.toULong(), pinnedBytes.addressOf(0))
            check(status == errSecSuccess) { "SecRandomCopyBytes failed with status: $status" }
        }
        return bytes
    }
}
