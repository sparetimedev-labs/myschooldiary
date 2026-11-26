package it.sparetimedevlabs.myschooldiary.security

expect object CryptoPrimitives {
    fun sha256(bytes: ByteArray): ByteArray
    fun secureRandomBytes(size: Int): ByteArray
}
