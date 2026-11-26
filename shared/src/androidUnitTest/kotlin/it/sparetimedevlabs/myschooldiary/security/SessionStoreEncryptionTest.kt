package it.sparetimedevlabs.myschooldiary.security

import android.content.SharedPreferences
import it.sparetimedevlabs.myschooldiary.didup.SessioneToken
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Base64

class SessionStoreEncryptionTest {

    private lateinit var fakePrefs: FakeSharedPreferences
    private lateinit var cipherProvider: JceCipherProvider
    private lateinit var store: AndroidSessionStore

    @Before
    fun setUp() {
        fakePrefs = FakeSharedPreferences()
        cipherProvider = JceCipherProvider()
        store = AndroidSessionStore(fakePrefs, cipherProvider)
    }

    @Test
    fun sessionDataIsEncryptedWithFramedIvAndNeverStoredInPlaintext() {
        val clearAccessToken = "secret-access-token-12345"
        val clearRefreshToken = "secret-refresh-token-67890"
        val sessione = SessioneToken(
            accessToken = clearAccessToken,
            refreshToken = clearRefreshToken,
            scadeIl = 1735689600L,
            scope = "openid profile",
        )

        store.salvaSessione(sessione)

        val storedBase64 = fakePrefs.getString("session_token_encrypted", null)
        assertNotNull("Encrypted session data must be written to preferences", storedBase64)
        assertFalse(
            "Preferences must never contain plaintext access token",
            storedBase64!!.contains(clearAccessToken)
        )
        assertFalse(
            "Preferences must never contain plaintext refresh token",
            storedBase64.contains(clearRefreshToken)
        )

        // Verify the framing structure: [1-byte ivLen | iv | ciphertext]
        val rawEncrypted = Base64.getDecoder().decode(storedBase64)
        val framed = IvFramingCodec.unpack(rawEncrypted)
        assertEquals("Standard GCM IV must be 12 bytes", 12, framed.iv.size)
        assertTrue("Ciphertext with GCM auth tag must not be empty", framed.ciphertext.isNotEmpty())

        // Verify round-trip decryption
        val readBack = store.leggiSessione()
        assertNotNull(readBack)
        assertEquals(clearAccessToken, readBack?.accessToken)
        assertEquals(clearRefreshToken, readBack?.refreshToken)
        assertEquals(1735689600L, readBack?.scadeIl)
        assertEquals("openid profile", readBack?.scope)
    }

    @Test
    fun accountMetadataIsEncryptedAndNeverStoredInPlaintext() {
        val codiceScuola = "SG99999"
        val username = "prof.rossi"

        store.salvaAccount(codiceScuola, username)

        val storedBase64 = fakePrefs.getString("account_metadata_encrypted", null)
        assertNotNull(storedBase64)
        assertFalse(
            "Preferences must never contain plaintext school code",
            storedBase64!!.contains(codiceScuola)
        )
        assertFalse(
            "Preferences must never contain plaintext username",
            storedBase64.contains(username)
        )

        val rawEncrypted = Base64.getDecoder().decode(storedBase64)
        val framed = IvFramingCodec.unpack(rawEncrypted)
        assertEquals(12, framed.iv.size)
        assertTrue(framed.ciphertext.isNotEmpty())

        val readBack = store.leggiAccount()
        assertNotNull(readBack)
        assertEquals(codiceScuola, readBack?.codiceScuola)
        assertEquals(username, readBack?.username)
    }

    @Test
    fun quickUnlockTrackingIsPreserved() {
        store.salvaQuickUnlock(
            enrolledQuickUnlock = true,
            enrolledMode = "BIOMETRY",
            enrolledDomainState = "dGVzdC1kb21haW4tc3RhdGU=",
        )

        val enrollment = store.leggiQuickUnlock()
        assertTrue(enrollment.enrolledQuickUnlock)
        assertEquals("BIOMETRY", enrollment.enrolledMode)
        assertEquals("dGVzdC1kb21haW4tc3RhdGU=", enrollment.enrolledDomainState)
    }

    @Test
    fun corruptedCiphertextGracefullyReturnsNullWithoutCrashing() {
        store.salvaSessione(
            SessioneToken("tok", null, 1234L, "s")
        )

        // Corrupt the stored payload
        fakePrefs.edit().putString("session_token_encrypted", "NOT_A_VALID_BASE64_OR_ENCRYPTED_DATA!!").commit()

        val result = store.leggiSessione()
        assertNull("Corrupted payload must return null instead of throwing", result)
    }

    @Test
    fun cancellaPurgesAllStoredFields() {
        store.salvaSessione(SessioneToken("tok", null, 1234L, "s"))
        store.salvaAccount("SC1", "usr1")
        store.salvaQuickUnlock(true, "BIOMETRY", null)

        store.cancella()

        assertNull(store.leggiSessione())
        assertNull(store.leggiAccount())
        assertFalse(store.leggiQuickUnlock().enrolledQuickUnlock)
        assertTrue(fakePrefs.getAll().isEmpty())
    }
}

class FakeSharedPreferences : SharedPreferences {
    private val data = mutableMapOf<String, Any?>()

    override fun getAll(): MutableMap<String, *> = HashMap(data)
    override fun getString(key: String?, defValue: String?): String? = data[key] as? String ?: defValue
    override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
        @Suppress("UNCHECKED_CAST") (data[key] as? MutableSet<String> ?: defValues)
    override fun getInt(key: String?, defValue: Int): Int = (data[key] as? Int) ?: defValue
    override fun getLong(key: String?, defValue: Long): Long = (data[key] as? Long) ?: defValue
    override fun getFloat(key: String?, defValue: Float): Float = (data[key] as? Float) ?: defValue
    override fun getBoolean(key: String?, defValue: Boolean): Boolean = (data[key] as? Boolean) ?: defValue
    override fun contains(key: String?): Boolean = data.containsKey(key)
    override fun edit(): SharedPreferences.Editor = EditorImpl()
    override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
    override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}

    private inner class EditorImpl : SharedPreferences.Editor {
        private val pending = mutableMapOf<String, Any?>()
        private var clearRequested = false

        override fun putString(key: String?, value: String?): SharedPreferences.Editor = apply {
            if (key != null) pending[key] = value
        }
        override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor = apply {
            if (key != null) pending[key] = values
        }
        override fun putInt(key: String?, value: Int): SharedPreferences.Editor = apply {
            if (key != null) pending[key] = value
        }
        override fun putLong(key: String?, value: Long): SharedPreferences.Editor = apply {
            if (key != null) pending[key] = value
        }
        override fun putFloat(key: String?, value: Float): SharedPreferences.Editor = apply {
            if (key != null) pending[key] = value
        }
        override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor = apply {
            if (key != null) pending[key] = value
        }
        override fun remove(key: String?): SharedPreferences.Editor = apply {
            if (key != null) pending[key] = this@EditorImpl
        }
        override fun clear(): SharedPreferences.Editor = apply {
            clearRequested = true
        }
        override fun commit(): Boolean {
            apply()
            return true
        }
        override fun apply() {
            if (clearRequested) {
                data.clear()
            }
            for ((k, v) in pending) {
                if (v === this@EditorImpl) {
                    data.remove(k)
                } else {
                    data[k] = v
                }
            }
            pending.clear()
            clearRequested = false
        }
    }
}
