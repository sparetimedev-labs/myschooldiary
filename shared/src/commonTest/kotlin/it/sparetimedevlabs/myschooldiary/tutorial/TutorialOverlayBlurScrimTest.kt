package it.sparetimedevlabs.myschooldiary.tutorial

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TutorialOverlayBlurScrimTest {

    @Test
    fun passoNonSfocatoProduceSempreScrimTrasparente() {
        val scrimConBlur = calcolaScrimTutorial(sfocato = false, supportaBlur = true)
        val scrimSenzaBlur = calcolaScrimTutorial(sfocato = false, supportaBlur = false)

        assertEquals(Color.Transparent, scrimConBlur)
        assertEquals(Color.Transparent, scrimSenzaBlur)
        assertFalse(deveApplicareBlur(sfocato = false, supportaBlur = true))
        assertFalse(deveApplicareBlur(sfocato = false, supportaBlur = false))
    }

    @Test
    fun passoSfocatoConSupportoBlurProduceScrimLeggero0x6605050C() {
        val scrim = calcolaScrimTutorial(sfocato = true, supportaBlur = true)
        val expected = Color(0x6605050C)

        assertEquals(expected, scrim)
        assertEquals(expected.alpha, scrim.alpha)
        assertEquals(expected.red, scrim.red)
        assertEquals(expected.green, scrim.green)
        assertEquals(expected.blue, scrim.blue)
        assertTrue(deveApplicareBlur(sfocato = true, supportaBlur = true))
    }

    @Test
    fun passoSfocatoSenzaSupportoBlurProduceScrimScuro0xCC05050C() {
        val scrim = calcolaScrimTutorial(sfocato = true, supportaBlur = false)
        val expected = Color(0xCC05050C)

        assertEquals(expected, scrim)
        assertEquals(expected.alpha, scrim.alpha)
        assertEquals(expected.red, scrim.red)
        assertEquals(expected.green, scrim.green)
        assertEquals(expected.blue, scrim.blue)
        assertFalse(deveApplicareBlur(sfocato = true, supportaBlur = false))
    }
}
