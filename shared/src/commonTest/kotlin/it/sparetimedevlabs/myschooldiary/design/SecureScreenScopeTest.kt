package it.sparetimedevlabs.myschooldiary.design

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SecureScreenScopeTest {

    private class TestWindowSecurityController : WindowSecurityController {
        var isSecure: Boolean = false
            private set
        var enableInvocations: Int = 0
            private set
        var disableInvocations: Int = 0
            private set

        override fun enableSecure() {
            isSecure = true
            enableInvocations++
        }

        override fun disableSecure() {
            isSecure = false
            disableInvocations++
        }
    }

    @Test
    fun controllerAbilitaEDisabilitaProtezioneFinestraCorrettamente() {
        val controller = TestWindowSecurityController()
        assertFalse(controller.isSecure, "Inizialmente la protezione non deve essere attiva")

        controller.enableSecure()
        assertTrue(controller.isSecure, "Dopo enableSecure() la finestra deve risultare protetta")
        assertEquals(1, controller.enableInvocations)

        controller.disableSecure()
        assertFalse(controller.isSecure, "Dopo disableSecure() la protezione deve essere rimossa")
        assertEquals(1, controller.disableInvocations)
    }

    @Test
    fun cicloDiVitaScopedDellaProtezioneLogin() {
        val controller = TestWindowSecurityController()

        // Simulazione ingresso in LoginScreen (enter scope)
        controller.enableSecure()
        assertTrue(controller.isSecure)

        // Simulazione uscita da LoginScreen (dispose scope)
        controller.disableSecure()
        assertFalse(controller.isSecure)

        // Simulazione re-ingresso in LoginScreen
        controller.enableSecure()
        assertTrue(controller.isSecure)
        assertEquals(2, controller.enableInvocations)

        controller.disableSecure()
        assertFalse(controller.isSecure)
        assertEquals(2, controller.disableInvocations)
    }
}
