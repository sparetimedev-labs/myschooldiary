package it.sparetimedevlabs.myschooldiary

import androidx.compose.ui.window.ComposeUIViewController
import it.sparetimedevlabs.myschooldiary.data.IosKeyValueStorage
import it.sparetimedevlabs.myschooldiary.data.IosPlatformFileGateway
import it.sparetimedevlabs.myschooldiary.data.createIosDiarioDatabase
import it.sparetimedevlabs.myschooldiary.di.AppContainer
import it.sparetimedevlabs.myschooldiary.di.DefaultPlatformDependencies
import it.sparetimedevlabs.myschooldiary.security.IosSecretStore
import it.sparetimedevlabs.myschooldiary.security.IosSessionStore
import it.sparetimedevlabs.myschooldiary.ui.AppRoot
import kotlinx.cinterop.ExperimentalForeignApi
import platform.UIKit.UIViewController

private var iosContainerInstance: AppContainer? = null

@OptIn(ExperimentalForeignApi::class)
fun getIosAppContainer(): AppContainer {
    return iosContainerInstance ?: run {
        val database = createIosDiarioDatabase()
        val storage = IosKeyValueStorage()
        val sessionStore = IosSessionStore()
        val secretStore = IosSecretStore()
        val fileGateway = IosPlatformFileGateway()

        val dependencies = DefaultPlatformDependencies(
            database = database,
            storage = storage,
            sessionStore = sessionStore,
            secretStore = secretStore,
            fileGateway = fileGateway
        )
        AppContainer(dependencies).also { iosContainerInstance = it }
    }
}

fun MainViewController(): UIViewController = ComposeUIViewController {
    AppRoot(container = getIosAppContainer())
}

fun forwardIncomingOrario(json: String) {
    getIosAppContainer().incomingOrarioFlow.tryEmit(json)
}
