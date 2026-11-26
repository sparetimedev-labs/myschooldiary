package it.sparetimedevlabs.myschooldiary.didup

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp

actual object HttpEngineFactory {
    actual fun createEngine(): HttpClientEngine {
        return OkHttp.create {
            config {
                followRedirects(false)
                followSslRedirects(false)
            }
        }
    }

    actual fun createClient(block: HttpClientConfig<*>.() -> Unit): HttpClient {
        return HttpClient(OkHttp) {
            engine {
                config {
                    followRedirects(false)
                    followSslRedirects(false)
                }
            }
            followRedirects = false
            block()
        }
    }
}
