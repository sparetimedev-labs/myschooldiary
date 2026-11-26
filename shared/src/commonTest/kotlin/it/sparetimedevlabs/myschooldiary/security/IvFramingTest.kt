package it.sparetimedevlabs.myschooldiary.security

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class IvFramingTest {

    @Test
    fun packAndUnpackStandard12ByteGcmIv() {
        val iv = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12)
        val ciphertext = "Hello encrypted world!".encodeToByteArray()

        val packed = IvFramingCodec.pack(iv, ciphertext)
        assertEquals(1 + 12 + ciphertext.size, packed.size)
        assertEquals(12.toByte(), packed[0])

        val unpacked = IvFramingCodec.unpack(packed)
        assertContentEquals(iv, unpacked.iv)
        assertContentEquals(ciphertext, unpacked.ciphertext)
    }

    @Test
    fun packAndUnpackWithEmptyCiphertext() {
        val iv = ByteArray(16) { it.toByte() }
        val ciphertext = ByteArray(0)

        val packed = IvFramingCodec.pack(iv, ciphertext)
        assertEquals(1 + 16, packed.size)
        assertEquals(16.toByte(), packed[0])

        val unpacked = IvFramingCodec.unpack(packed)
        assertContentEquals(iv, unpacked.iv)
        assertEquals(0, unpacked.ciphertext.size)
    }

    @Test
    fun packThrowsOnEmptyIv() {
        val iv = ByteArray(0)
        val ciphertext = "secret".encodeToByteArray()

        assertFailsWith<IllegalArgumentException> {
            IvFramingCodec.pack(iv, ciphertext)
        }
    }

    @Test
    fun packThrowsOnIvExceeding255Bytes() {
        val iv = ByteArray(256)
        val ciphertext = "secret".encodeToByteArray()

        assertFailsWith<IllegalArgumentException> {
            IvFramingCodec.pack(iv, ciphertext)
        }
    }

    @Test
    fun unpackThrowsOnEmptyPayload() {
        assertFailsWith<IllegalArgumentException> {
            IvFramingCodec.unpack(ByteArray(0))
        }
    }

    @Test
    fun unpackThrowsOnZeroIvLength() {
        val invalidPayload = byteArrayOf(0, 1, 2, 3)
        assertFailsWith<IllegalArgumentException> {
            IvFramingCodec.unpack(invalidPayload)
        }
    }

    @Test
    fun unpackThrowsOnTruncatedPayload() {
        // Declares IV length of 12, but payload total length is only 5 (1 header + 4 data)
        val truncatedPayload = byteArrayOf(12, 1, 2, 3, 4)
        assertFailsWith<IllegalArgumentException> {
            IvFramingCodec.unpack(truncatedPayload)
        }
    }
}
