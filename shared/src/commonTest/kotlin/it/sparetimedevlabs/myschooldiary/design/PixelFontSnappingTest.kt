package it.sparetimedevlabs.myschooldiary.design

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PixelFontSnappingTest {

    @Test
    fun snappingMultipli16pxStandard() {
        assertEquals(16f, calcolaDimensioneSnappata(0f))
        assertEquals(16f, calcolaDimensioneSnappata(-10f))
        assertEquals(16f, calcolaDimensioneSnappata(8f))
        assertEquals(16f, calcolaDimensioneSnappata(16f))
        assertEquals(16f, calcolaDimensioneSnappata(23f))
        assertEquals(32f, calcolaDimensioneSnappata(24f))
        assertEquals(32f, calcolaDimensioneSnappata(32f))
        assertEquals(48f, calcolaDimensioneSnappata(40f))
        assertEquals(48f, calcolaDimensioneSnappata(48f))
        assertEquals(64f, calcolaDimensioneSnappata(64f))
        assertEquals(80f, calcolaDimensioneSnappata(79f))
    }

    @Test
    fun calcolaDimensioneMultiploNativoTramitePixelFont() {
        assertEquals(16f, PixelFont.calcolaDimensioneMultiploNativo(12f))
        assertEquals(32f, PixelFont.calcolaDimensioneMultiploNativo(30f))
        assertEquals(48f, PixelFont.calcolaDimensioneMultiploNativo(50f))
    }

    @Test
    fun ogniDimensioneEUnMultiploEsattoDi16px() {
        val testValues = listOf(1f, 15f, 16f, 17f, 31f, 32f, 33f, 47f, 48f, 100f, 250f)
        for (v in testValues) {
            val snappato = calcolaDimensioneSnappata(v)
            assertTrue(snappato >= 16f, "La dimensione minima deve essere almeno 16px")
            assertEquals(0f, snappato % 16f, "$snappato deve essere un multiplo esatto di 16f")
        }
    }
}
