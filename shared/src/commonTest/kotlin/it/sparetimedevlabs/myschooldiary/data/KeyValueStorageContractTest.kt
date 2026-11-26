package it.sparetimedevlabs.myschooldiary.data

import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

abstract class KeyValueStorageContractTest {

    protected abstract fun createStorage(): KeyValueStorage

    private lateinit var storage: KeyValueStorage

    @BeforeTest
    fun setUp() {
        storage = createStorage()
        storage.clear()
    }

    @Test
    fun string_storage_roundtrip() {
        assertNull(storage.getString("chiave"))
        assertEquals("default", storage.getString("chiave", "default"))

        storage.putString("chiave", "valore")
        assertEquals("valore", storage.getString("chiave"))

        storage.putString("chiave", null)
        assertNull(storage.getString("chiave"))
    }

    @Test
    fun boolean_storage_roundtrip() {
        assertFalse(storage.getBoolean("flag"))
        assertTrue(storage.getBoolean("flag", true))

        storage.putBoolean("flag", true)
        assertTrue(storage.getBoolean("flag"))

        storage.putBoolean("flag", false)
        assertFalse(storage.getBoolean("flag"))
    }

    @Test
    fun int_storage_roundtrip() {
        assertEquals(0, storage.getInt("numero"))
        assertEquals(42, storage.getInt("numero", 42))

        storage.putInt("numero", 123)
        assertEquals(123, storage.getInt("numero"))
    }

    @Test
    fun long_storage_roundtrip() {
        assertEquals(0L, storage.getLong("long_num"))
        assertEquals(999L, storage.getLong("long_num", 999L))

        storage.putLong("long_num", 1234567890123L)
        assertEquals(1234567890123L, storage.getLong("long_num"))
    }

    @Test
    fun remove_key() {
        storage.putString("k1", "v1")
        storage.putBoolean("k2", true)

        storage.remove("k1")
        assertNull(storage.getString("k1"))
        assertTrue(storage.getBoolean("k2"))
    }

    @Test
    fun clear_all_keys() {
        storage.putString("k1", "v1")
        storage.putBoolean("k2", true)
        storage.putInt("k3", 10)

        storage.clear()
        assertNull(storage.getString("k1"))
        assertFalse(storage.getBoolean("k2"))
        assertEquals(0, storage.getInt("k3"))
    }
}

class InMemoryKeyValueStorageContractTest : KeyValueStorageContractTest() {
    override fun createStorage(): KeyValueStorage = InMemoryKeyValueStorage()
}
