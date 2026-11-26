package it.sparetimedevlabs.myschooldiary.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

interface CipherProvider {
    fun encrypt(plaintext: ByteArray): ByteArray
    fun decrypt(framedPayload: ByteArray): ByteArray
}

class AndroidKeyStoreCipherProvider(
    private val keyAlias: String = DEFAULT_SESSION_KEY_ALIAS,
) : CipherProvider {

    companion object {
        const val DEFAULT_SESSION_KEY_ALIAS = "didup_session_aes_key"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val AES_GCM_NO_PADDING = "AES/GCM/NoPadding"
        private const val GCM_TAG_LENGTH_BITS = 128
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        if (keyStore.containsAlias(keyAlias)) {
            val entry = keyStore.getEntry(keyAlias, null) as? KeyStore.SecretKeyEntry
            if (entry != null) {
                return entry.secretKey
            }
        }

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()

        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    override fun encrypt(plaintext: ByteArray): ByteArray {
        val secretKey = getOrCreateKey()
        val cipher = Cipher.getInstance(AES_GCM_NO_PADDING)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val iv = cipher.iv ?: error("Keystore Cipher did not produce an IV")
        val ciphertext = cipher.doFinal(plaintext)
        return IvFramingCodec.pack(iv, ciphertext)
    }

    override fun decrypt(framedPayload: ByteArray): ByteArray {
        val framed = IvFramingCodec.unpack(framedPayload)
        val secretKey = getOrCreateKey()
        val cipher = Cipher.getInstance(AES_GCM_NO_PADDING)
        val parameterSpec = GCMParameterSpec(GCM_TAG_LENGTH_BITS, framed.iv)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, parameterSpec)
        return cipher.doFinal(framed.ciphertext)
    }

    fun deleteKey() {
        try {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            if (keyStore.containsAlias(keyAlias)) {
                keyStore.deleteEntry(keyAlias)
            }
        } catch (_: Exception) {
            // Ignorato in caso di store non inizializzato o assente
        }
    }
}

class JceCipherProvider(
    private val secretKey: SecretKey = generateJceKey(),
) : CipherProvider {

    companion object {
        private const val AES_GCM_NO_PADDING = "AES/GCM/NoPadding"
        private const val GCM_TAG_LENGTH_BITS = 128
        private const val GCM_IV_LENGTH_BYTES = 12

        fun generateJceKey(): SecretKey {
            val keyGen = KeyGenerator.getInstance("AES")
            keyGen.init(256)
            return keyGen.generateKey()
        }

        fun fromRawKey(keyBytes: ByteArray): JceCipherProvider {
            val key = SecretKeySpec(keyBytes, "AES")
            return JceCipherProvider(key)
        }
    }

    private val secureRandom = SecureRandom()

    override fun encrypt(plaintext: ByteArray): ByteArray {
        val iv = ByteArray(GCM_IV_LENGTH_BYTES)
        secureRandom.nextBytes(iv)
        val cipher = Cipher.getInstance(AES_GCM_NO_PADDING)
        val parameterSpec = GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, parameterSpec)
        val ciphertext = cipher.doFinal(plaintext)
        return IvFramingCodec.pack(iv, ciphertext)
    }

    override fun decrypt(framedPayload: ByteArray): ByteArray {
        val framed = IvFramingCodec.unpack(framedPayload)
        val cipher = Cipher.getInstance(AES_GCM_NO_PADDING)
        val parameterSpec = GCMParameterSpec(GCM_TAG_LENGTH_BITS, framed.iv)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, parameterSpec)
        return cipher.doFinal(framed.ciphertext)
    }
}
