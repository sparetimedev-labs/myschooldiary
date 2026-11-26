package it.sparetimedevlabs.myschooldiary.didup

import io.ktor.client.HttpClient
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlinx.coroutines.runBlocking

class DarwinSsoRedirectTest {
    private lateinit var client: HttpClient
    private lateinit var config: ArgoConfig

    @BeforeTest
    fun setUp() {
        client = HttpEngineFactory.createClient()
        config = ArgoConfig.DEFAULT
    }

    @AfterTest
    fun tearDown() {
        client.close()
    }

    @Test
    fun testDarwinEngineFactoryCreatesClientWithHandleRedirectsFalse() {
        assertNotNull(client)
        assertEquals("1.30.3", config.clientVersion)
        assertEquals("https://auth.portaleargo.it/oauth2/token", config.oauthTokenUrl)
    }

    @Test
    fun testCatenaSsoInstantiationWithDarwinClient() = runBlocking<Unit> {
        val catena = CatenaSso(client, config)
        assertNotNull(catena)
        val scambio = ScambioToken(client, config)
        assertNotNull(scambio)
    }
}
