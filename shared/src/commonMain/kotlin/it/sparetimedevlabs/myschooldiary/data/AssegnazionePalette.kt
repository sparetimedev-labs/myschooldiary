package it.sparetimedevlabs.myschooldiary.data

import it.sparetimedevlabs.myschooldiary.design.PixelPalette

object AssegnazionePalette {
    fun prossimoColore(usati: Set<Int>): Int {
        val libero = PixelPalette.COLORI_MATERIA.firstOrNull { it !in usati }
        return libero ?: PixelPalette.COLORI_MATERIA.first()
    }
}
