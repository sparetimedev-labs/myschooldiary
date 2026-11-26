package it.sparetimedevlabs.myschooldiary.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Controller per la gestione dei flag di protezione della finestra applicativa.
 */
interface WindowSecurityController {
    fun enableSecure()
    fun disableSecure()
}

/**
 * CompositionLocal per iniettare facoltativamente un controller personalizzato di sicurezza della finestra.
 */
val LocalWindowSecurityController = staticCompositionLocalOf<WindowSecurityController?> { null }

/**
 * Effetto a ciclo di vita scoped invocato tipicamente all'interno di LoginScreen:
 * - Su Android: imposta WindowManager.LayoutParams.FLAG_SECURE sulla finestra dell'Activity
 *   e lo rimuove in onDispose.
 * - Su iOS: registra observer NSNotificationCenter per oscurare i contenuti con un privacy shield
 *   pixel art su UIApplicationWillResignActiveNotification, e rimuove observer e privacy shield
 *   in onDispose.
 */
@Composable
expect fun SecureScreenEffect()
