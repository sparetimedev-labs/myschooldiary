package it.sparetimedevlabs.myschooldiary.design

object PixelPalette {
    var FONDO = 0xFF15152E.toInt()
    var PANNELLO = 0xFF232348.toInt()
    var INTESTAZIONE = 0xFF1E1E3D.toInt()
    var CONTORNO = 0xFF05050C.toInt()
    var TESTO = 0xFFF4F1DE.toInt()
    var TESTO_ATTENUATO = 0xFFA5A5CC.toInt()
    var TESTO_DIMOSTRATIVO = 0xFF8F8FB5.toInt()
    var ACCENTO = 0xFFFFD166.toInt()
    var SUCCESSO = 0xFF73EF7A.toInt()
    var ERRORE = 0xFFE74C3C.toInt()
    var GRIGIO_FATTO = 0xFF4A4A63.toInt()
    var INCHIOSTRO = 0xFF15152E.toInt()

    var INTESTAZIONE_RETRO = 0xFF1B2032.toInt()
    var FOOTER_RETRO = 0xFF1B2032.toInt()
    var BODY_FRAME_AZZURRO = 0xFF8EC5E8.toInt()
    var TAB_ATTIVO_GIALLO = 0xFFFFDE00.toInt()
    var TAB_INATTIVO_GRIGIO = 0xFFD9D9D9.toInt()
    var PULSANTE_PANNELLO_CHIARO = 0xFFFAF6EB.toInt()
    var OGGI_BEVEL_OCRA = 0xFFE8AA07.toInt()
    var PULSANTE_CHIARO_BEVEL = 0xFFD0CCC0.toInt()
    var TAB_INATTIVO_BEVEL = 0xFFB8B8B8.toInt()
    var GIALLO_CHIARO_BEVEL = 0xFFFFF59C.toInt()
    var OMBRA_GRIGIA = 0xFF808080.toInt()
    var BORDO_QUADRATINO_MATERIA = 0xFF3E2F1D.toInt()

    var COLORI_MATERIA: List<Int> = listOf(
        0xFFFF7A86.toInt(),
        0xFFE84A5F.toInt(),
        0xFFF4A851.toInt(),
        0xFFD46A2E.toInt(),
        0xFFCF9A73.toInt(),
        0xFFC4A053.toInt(),
        0xFFFFE082.toInt(),
        0xFFB1C066.toInt(),
        0xFF899E42.toInt(),
        0xFF4D7C32.toInt(),
        0xFF4A9086.toInt(),
        0xFF4A6D88.toInt(),
        0xFF7D5380.toInt(),
        0xFF9A6D3A.toInt(),
        0xFFFFFFFF.toInt(),
        0xFFE8CFA6.toInt()
    )

    fun applica(palette: PaletteTema) {
        FONDO = palette.fondo
        PANNELLO = palette.pannello
        INTESTAZIONE = palette.intestazione
        CONTORNO = palette.contorno
        TESTO = palette.testo
        TESTO_ATTENUATO = palette.testoAttenuato
        TESTO_DIMOSTRATIVO = palette.testoDimostrativo
        ACCENTO = palette.accento
        SUCCESSO = palette.successo
        ERRORE = palette.errore
        GRIGIO_FATTO = palette.grigioFatto
        INCHIOSTRO = palette.inchiostro
        INTESTAZIONE_RETRO = palette.intestazioneRetro
        FOOTER_RETRO = palette.footerRetro
        BODY_FRAME_AZZURRO = palette.bodyFrameAzzurro
        TAB_ATTIVO_GIALLO = palette.tabAttivoGiallo
        TAB_INATTIVO_GRIGIO = palette.tabInattivoGrigio
        PULSANTE_PANNELLO_CHIARO = palette.pulsantePannelloChiaro
        OGGI_BEVEL_OCRA = palette.oggiBevelOcra
        PULSANTE_CHIARO_BEVEL = palette.pulsanteChiaroBevel
        TAB_INATTIVO_BEVEL = palette.tabInattivoBevel
        GIALLO_CHIARO_BEVEL = palette.gialloChiaroBevel
        OMBRA_GRIGIA = palette.ombraGrigia
        BORDO_QUADRATINO_MATERIA = palette.bordoQuadratinoMateria
        COLORI_MATERIA = palette.coloriMateria
    }

    fun risolviColoreBevel(colore: Int): Int = when (colore) {
        TAB_ATTIVO_GIALLO -> OGGI_BEVEL_OCRA
        PULSANTE_PANNELLO_CHIARO -> PULSANTE_CHIARO_BEVEL
        TAB_INATTIVO_GRIGIO -> TAB_INATTIVO_BEVEL
        else -> {
            val a = (colore shr 24) and 0xFF
            val r = (((colore shr 16) and 0xFF) * 80) / 100
            val g = (((colore shr 8) and 0xFF) * 80) / 100
            val b = ((colore and 0xFF) * 80) / 100
            (a shl 24) or (r shl 16) or (g shl 8) or b
        }
    }

    fun risolviColoreChiaro(colore: Int): Int = when (colore) {
        TAB_ATTIVO_GIALLO -> GIALLO_CHIARO_BEVEL
        PULSANTE_PANNELLO_CHIARO -> 0xFFFFFFFF.toInt()
        TAB_INATTIVO_GRIGIO -> 0xFFFFFFFF.toInt()
        else -> {
            val a = (colore shr 24) and 0xFF
            val r = (colore shr 16) and 0xFF
            val g = (colore shr 8) and 0xFF
            val b = colore and 0xFF
            val newR = minOf(255, r + ((255 - r) * 45) / 100)
            val newG = minOf(255, g + ((255 - g) * 45) / 100)
            val newB = minOf(255, b + ((255 - b) * 45) / 100)
            (a shl 24) or (newR shl 16) or (newG shl 8) or newB
        }
    }
}
