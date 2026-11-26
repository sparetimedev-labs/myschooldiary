package it.sparetimedevlabs.myschooldiary.design

import kotlin.test.Test
import kotlin.test.assertEquals

class TestoPixelColoratoTest {

    @Test
    fun selezionaStrategiaRenderingConAltoContrastoDisabilitato() {
        val strategia = selezionaStrategiaRendering(highContrastEnabled = false)
        assertEquals(
            StrategiaRenderingTestoColorato.DUAL_TEXT_SHADOW,
            strategia,
            "Senza alto contrasto deve utilizzare la strategia dual-text shadow"
        )
    }

    @Test
    fun selezionaStrategiaRenderingConAltoContrastoAbilitato() {
        val strategia = selezionaStrategiaRendering(highContrastEnabled = true)
        assertEquals(
            StrategiaRenderingTestoColorato.GLYPH_PATH,
            strategia,
            "Con alto contrasto abilitato deve preservare il colore disegnando i contorni del tracciato glifo (glyph path)"
        )
    }
}
