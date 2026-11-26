@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package it.sparetimedevlabs.myschooldiary.design

import platform.Foundation.NSNotificationCenter
import platform.UIKit.UIView
import platform.UIKit.UIWindow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class IosSecureScreenEffectTest {

    @Test
    fun controllerRegistraEDisattivaObserverECancellaPrivacyShield() {
        var dummyWindow: UIWindow? = UIWindow()
        val controller = IosSecureScreenController(
            notificationCenter = NSNotificationCenter.defaultCenter,
            windowProvider = { dummyWindow }
        )

        assertFalse(controller.isRegistered)
        assertNull(controller.privacyShield)

        // 1. Attivazione
        controller.attiva()
        assertTrue(controller.isRegistered)
        assertNotNull(controller.observerWillResign)
        assertNotNull(controller.observerDidBecomeActive)

        // 2. Mostra privacy shield (simulazione willResignActive)
        controller.mostraPrivacyShield()
        assertNotNull(controller.privacyShield)
        val shieldTag = controller.privacyShield?.tag
        assertEquals(999123L, shieldTag)

        // 3. Rimuovi privacy shield (simulazione didBecomeActive)
        controller.rimuoviPrivacyShield()
        assertNull(controller.privacyShield)

        // 4. Ri-mostra prima della disattivazione
        controller.mostraPrivacyShield()
        assertNotNull(controller.privacyShield)

        // 5. Disattivazione all'uscita dal login screen (onDispose)
        controller.disattiva()
        assertFalse(controller.isRegistered)
        assertNull(controller.privacyShield)
        assertNull(controller.observerWillResign)
        assertNull(controller.observerDidBecomeActive)
    }
}
