package it.sparetimedevlabs.myschooldiary.design

/**
 * Astrazione della palette cromatica di un tema grafico.
 */
data class PaletteTema(
    val fondo: Int = 0xFF15152E.toInt(),
    val pannello: Int = 0xFF232348.toInt(),
    val intestazione: Int = 0xFF1E1E3D.toInt(),
    val contorno: Int = 0xFF05050C.toInt(),
    val testo: Int = 0xFFF4F1DE.toInt(),
    val testoAttenuato: Int = 0xFFA5A5CC.toInt(),
    val testoDimostrativo: Int = 0xFF8F8FB5.toInt(),
    val accento: Int = 0xFFFFD166.toInt(),
    val successo: Int = 0xFF73EF7A.toInt(),
    val errore: Int = 0xFFE74C3C.toInt(),
    val grigioFatto: Int = 0xFF4A4A63.toInt(),
    val inchiostro: Int = 0xFF15152E.toInt(),
    val intestazioneRetro: Int = 0xFF1B2032.toInt(),
    val footerRetro: Int = 0xFF1B2032.toInt(),
    val bodyFrameAzzurro: Int = 0xFF8EC5E8.toInt(),
    val tabAttivoGiallo: Int = 0xFFFFDE00.toInt(),
    val tabInattivoGrigio: Int = 0xFFD9D9D9.toInt(),
    val pulsantePannelloChiaro: Int = 0xFFFAF6EB.toInt(),
    val oggiBevelOcra: Int = 0xFFE8AA07.toInt(),
    val pulsanteChiaroBevel: Int = 0xFFD0CCC0.toInt(),
    val tabInattivoBevel: Int = 0xFFB8B8B8.toInt(),
    val gialloChiaroBevel: Int = 0xFFFFF59C.toInt(),
    val ombraGrigia: Int = 0xFF808080.toInt(),
    val bordoQuadratinoMateria: Int = 0xFF3E2F1D.toInt(),
    val coloriMateria: List<Int> = listOf(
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
)
