package it.sparetimedevlabs.myschooldiary.data

import it.sparetimedevlabs.myschooldiary.didup.ArgoConfig
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ConfigRemotaRepositoryTest {
    private lateinit var storage: InMemoryKeyValueStorage

    @BeforeTest
    fun setUp() {
        storage = InMemoryKeyValueStorage()
    }

    private fun repository(): ConfigRemotaRepository =
        ConfigRemotaRepository(
            storage = storage,
        )

    @Test
    fun versione_senza_override_usa_default_argo() = runTest {
        assertEquals(ArgoConfig.DEFAULT.clientVersion, repository().versionePerHeader())
    }

    @Test
    fun override_manuale_ha_precedenza_sul_default() = runTest {
        val repo = repository()
        assertEquals(ArgoConfig.DEFAULT.clientVersion, repo.versionePerHeader())
        repo.impostaVersioneManuale("3.1.4")
        assertEquals("3.1.4", repo.versionePerHeader())
    }

    @Test
    fun versione_manuale_malformata_viene_rifiutata() = runTest {
        val repo = repository()
        repo.impostaVersioneManuale("9.9.9")
        assertEquals("9.9.9", repo.versionePerHeader())
        repo.impostaVersioneManuale("1.0.0\r\nX-Cattivo: 1")
        assertEquals("9.9.9", storage.getString("manual_argo_client_version", null))
        assertEquals("9.9.9", repo.versionePerHeader())
        storage.putString("manual_argo_client_version", "non-semver")
        assertEquals(ArgoConfig.DEFAULT.clientVersion, repo.versionePerHeader())
    }

    @Test
    fun override_manuale_sopravvive_al_riavvio_e_cancellato_dallo_logout() = runTest {
        repository().impostaVersioneManuale("4.5.6")
        assertEquals("4.5.6", repository().versionePerHeader())
        repository().cancellaVersioneManuale()
        assertEquals(ArgoConfig.DEFAULT.clientVersion, repository().versionePerHeader())
    }

    @Test
    fun versione_per_header_non_lancia_con_ogni_fallimento() = runTest {
        val throwingStorage = object : KeyValueStorage {
            override fun getString(key: String, defaultValue: String?): String? = throw RuntimeException("Boom")
            override fun putString(key: String, value: String?) = throw RuntimeException("Boom")
            override fun getBoolean(key: String, defaultValue: Boolean): Boolean = throw RuntimeException("Boom")
            override fun putBoolean(key: String, value: Boolean) = throw RuntimeException("Boom")
            override fun getInt(key: String, defaultValue: Int): Int = throw RuntimeException("Boom")
            override fun putInt(key: String, value: Int) = throw RuntimeException("Boom")
            override fun getLong(key: String, defaultValue: Long): Long = throw RuntimeException("Boom")
            override fun putLong(key: String, value: Long) = throw RuntimeException("Boom")
            override fun remove(key: String) = throw RuntimeException("Boom")
            override fun clear() = throw RuntimeException("Boom")
        }
        val conStorageRotto = ConfigRemotaRepository(
            storage = throwingStorage,
        )
        assertEquals(ArgoConfig.DEFAULT.clientVersion, conStorageRotto.versionePerHeader())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun versione_per_header_non_swallosisce_la_cancellazione() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repo = ConfigRemotaRepository(
            storage = storage,
            dispatcher = dispatcher,
        )
        var completata = false
        val job = launch(dispatcher) {
            repo.versionePerHeader()
            completata = true
        }
        job.cancel()
        advanceUntilIdle()
        assertFalse(completata)
        assertTrue(job.isCancelled)
    }
}
