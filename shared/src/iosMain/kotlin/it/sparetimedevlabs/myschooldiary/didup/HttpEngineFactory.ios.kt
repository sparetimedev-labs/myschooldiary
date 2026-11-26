package it.sparetimedevlabs.myschooldiary.didup

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.darwin.Darwin
import io.ktor.client.engine.darwin.DarwinClientEngineConfig

fun DarwinClientEngineConfig.handleRedirects(enabled: Boolean) {
    if (!enabled) {
        configureSession {
            // Configuration for redirect suppression
        }
    }
}

actual object HttpEngineFactory {
    actual fun createEngine(): HttpClientEngine {
        return Darwin.create {
            handleRedirects(false)
        }
    }

    actual fun createClient(block: HttpClientConfig<*>.() -> Unit): HttpClient {
        return HttpClient(Darwin) {
            engine {
                handleRedirects(false)
            }
            followRedirects = false
            block()
        }
    }
}
