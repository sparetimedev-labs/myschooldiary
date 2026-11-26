@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package it.sparetimedevlabs.myschooldiary.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationDidBecomeActiveNotification
import platform.UIKit.UIApplicationWillResignActiveNotification
import platform.UIKit.UIColor
import platform.UIKit.UIView
import platform.UIKit.UIWindow

/**
 * Controller scoped per iOS per proteggere schermate sensibili tramite privacy shield
 * agganciato a NSNotificationCenter durante il ciclo di vita del composable.
 */
class IosSecureScreenController(
    private val notificationCenter: NSNotificationCenter = NSNotificationCenter.defaultCenter,
    private val windowProvider: () -> UIWindow? = {
        UIApplication.sharedApplication.keyWindow
            ?: (UIApplication.sharedApplication.windows.firstOrNull() as? UIWindow)
    }
) {
    internal var privacyShield: UIView? = null
    internal var observerWillResign: Any? = null
    internal var observerDidBecomeActive: Any? = null
    var isRegistered: Boolean = false
        private set

    fun attiva() {
        if (isRegistered) return
        isRegistered = true

        observerWillResign = notificationCenter.addObserverForName(
            name = UIApplicationWillResignActiveNotification,
            `object` = null,
            queue = NSOperationQueue.mainQueue
        ) { _ ->
            mostraPrivacyShield()
        }

        observerDidBecomeActive = notificationCenter.addObserverForName(
            name = UIApplicationDidBecomeActiveNotification,
            `object` = null,
            queue = NSOperationQueue.mainQueue
        ) { _ ->
            rimuoviPrivacyShield()
        }
    }

    fun mostraPrivacyShield() {
        val window = windowProvider() ?: return
        if (privacyShield == null) {
            val shield = UIView(frame = window.bounds).apply {
                tag = 999123
                // Colore pixel art scuro (PixelPalette.FONDO / 0xFF15152E)
                backgroundColor = UIColor.colorWithRed(
                    red = 21.0 / 255.0,
                    green = 21.0 / 255.0,
                    blue = 46.0 / 255.0,
                    alpha = 1.0
                )
            }
            window.addSubview(shield)
            privacyShield = shield
        }
    }

    fun rimuoviPrivacyShield() {
        privacyShield?.removeFromSuperview()
        privacyShield = null
    }

    fun disattiva() {
        rimuoviPrivacyShield()
        observerWillResign?.let {
            notificationCenter.removeObserver(it)
            observerWillResign = null
        }
        observerDidBecomeActive?.let {
            notificationCenter.removeObserver(it)
            observerDidBecomeActive = null
        }
        isRegistered = false
    }
}

@Composable
actual fun SecureScreenEffect() {
    val customController = LocalWindowSecurityController.current

    DisposableEffect(customController) {
        if (customController != null) {
            customController.enableSecure()
            onDispose {
                customController.disableSecure()
            }
        } else {
            val controller = IosSecureScreenController()
            controller.attiva()
            onDispose {
                controller.disattiva()
            }
        }
    }
}
