package it.sparetimedevlabs.myschooldiary.di

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import it.sparetimedevlabs.myschooldiary.data.DiarioDatabase
import it.sparetimedevlabs.myschooldiary.data.KeyValueStorage
import it.sparetimedevlabs.myschooldiary.data.PlatformFileGateway
import it.sparetimedevlabs.myschooldiary.didup.PayloadGrezzoStore
import it.sparetimedevlabs.myschooldiary.security.SecretStore
import it.sparetimedevlabs.myschooldiary.security.SessionStore

/**
 * Fornisce le dipendenze native di piattaforma necessarie per inizializzare [AppContainer].
 */
interface PlatformDependencies {
    val database: DiarioDatabase
    val storage: KeyValueStorage
    val sessionStore: SessionStore
    val secretStore: SecretStore
    val fileGateway: PlatformFileGateway?
    val httpEngine: HttpClientEngine? get() = null
    val httpClient: HttpClient? get() = null
    val payloadGrezzoStore: PayloadGrezzoStore get() = PayloadGrezzoStore()
    val isDebug: Boolean get() = false
}

/**
 * Implementazione predefinita di [PlatformDependencies] per piattaforme o test.
 */
data class DefaultPlatformDependencies(
    override val database: DiarioDatabase,
    override val storage: KeyValueStorage,
    override val sessionStore: SessionStore,
    override val secretStore: SecretStore,
    override val fileGateway: PlatformFileGateway? = null,
    override val httpEngine: HttpClientEngine? = null,
    override val httpClient: HttpClient? = null,
    override val payloadGrezzoStore: PayloadGrezzoStore = PayloadGrezzoStore(),
    override val isDebug: Boolean = false,
) : PlatformDependencies
