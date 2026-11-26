package it.sparetimedevlabs.myschooldiary.didup

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine

expect object HttpEngineFactory {
    fun createEngine(): HttpClientEngine
    fun createClient(block: HttpClientConfig<*>.() -> Unit = {}): HttpClient
}
