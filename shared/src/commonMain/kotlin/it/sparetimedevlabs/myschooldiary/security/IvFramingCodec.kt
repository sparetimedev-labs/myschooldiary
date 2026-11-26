package it.sparetimedevlabs.myschooldiary.security

data class FramedPayload(
    val iv: ByteArray,
    val ciphertext: ByteArray,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is FramedPayload) return false
        return iv.contentEquals(other.iv) && ciphertext.contentEquals(other.ciphertext)
    }

    override fun hashCode(): Int {
        var result = iv.contentHashCode()
        result = 31 * result + ciphertext.contentHashCode()
        return result
    }
}

object IvFramingCodec {
    fun pack(iv: ByteArray, ciphertext: ByteArray): ByteArray {
        require(iv.isNotEmpty()) { "IV must not be empty" }
        require(iv.size <= 255) { "IV size (${iv.size}) exceeds maximum supported 255 bytes" }

        val result = ByteArray(1 + iv.size + ciphertext.size)
        result[0] = iv.size.toByte()
        iv.copyInto(destination = result, destinationOffset = 1)
        ciphertext.copyInto(destination = result, destinationOffset = 1 + iv.size)
        return result
    }

    fun unpack(payload: ByteArray): FramedPayload {
        require(payload.isNotEmpty()) { "Framed payload cannot be empty" }
        val ivLen = payload[0].toInt() and 0xFF
        require(ivLen > 0) { "Framed payload has invalid IV length: 0" }
        require(payload.size >= 1 + ivLen) {
            "Framed payload size (${payload.size}) smaller than header with IV (1 + $ivLen)"
        }

        val iv = payload.copyOfRange(1, 1 + ivLen)
        val ciphertext = payload.copyOfRange(1 + ivLen, payload.size)
        return FramedPayload(iv = iv, ciphertext = ciphertext)
    }
}
