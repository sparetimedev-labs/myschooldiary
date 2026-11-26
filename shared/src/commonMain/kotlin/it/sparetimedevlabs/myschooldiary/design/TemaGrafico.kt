package it.sparetimedevlabs.myschooldiary.design

import androidx.compose.ui.text.font.FontFamily
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Astrazione delle dimensioni tipografiche di un tema grafico.
 */
data class DimensioniTestoTema(
    val bodySmall: Int = 13,
    val bodyMedium: Int = 14,
    val bodyLarge: Int = 19,
    val labelSmall: Int = 13,
    val labelMedium: Int = 14,
    val labelLarge: Int = 19,
    val tabTesto: Int = 19,
    val titoloHeader: Int = 24,
    val dataHeader: Int = 19,
    val titoloLogin: Int = 50,
    val inputLogin: Int = 18,
    val testoPulsante: Int = 22,
    val materiaRiga: Int = 20,
    val docenteRiga: Int = 14,
    val testoRiga: Int = 17,
    val timbroFatto: Int = 22,
    val giornoSettimanaHeader: Int = 19,
    val materiaSettimana: Int = 16,
    val calendarioGiorniLettera: Int = 17,
    val calendarioGiorniNumero: Int = 17,
    val calendarioMesi: Int = 19,
    val calendarioAnni: Int = 24
)

/**
 * Astrazione dei parametri geometrici e di stile dei componenti UI (bordi, ombre, rilievi, angoli).
 */
data class StileTema(
    val spessoreBordoDp: Float = 2f,
    val profonditaOmbraDp: Float = 4f,
    val dimensioneNotchDp: Float = 2f,
    val altezzaBevelDp: Float = 4f,
    val mostraPatternSfondoShiba: Boolean = false,
    val mostraScrollbarFolder: Boolean = false,
    val usaCoccarda100: Boolean = false,
    val usaFooterIncorniciato: Boolean = false,
    val usaInputIncassato: Boolean = false
)

/**
 * Contratto base per un tema grafico dell'applicazione.
 * Permette di sostituire facilmente palette, tipografia e stile geometrico dei componenti.
 */
interface TemaGrafico {
    val id: String
    val nome: String
    val descrizione: String
    val palette: PaletteTema
    val dimensioniTesto: DimensioniTestoTema
    val stile: StileTema
    val fontFamily: FontFamily
}

data class TemaPersonalizzato(
    override val id: String,
    override val nome: String,
    override val descrizione: String,
    override val palette: PaletteTema = PaletteTema(),
    override val dimensioniTesto: DimensioniTestoTema = DimensioniTestoTema(),
    override val stile: StileTema = StileTema(),
    override val fontFamily: FontFamily = PixelFont.famigliaRetro
) : TemaGrafico

object TemaRetroPixelArt : TemaGrafico {
    const val ID = "retro_pixel_art"
    const val NOME = "Retro Pixel Art"

    private var paletteConfigurata: PaletteTema = PaletteTema()
    private var dimensioniConfigurate: DimensioniTestoTema = DimensioniTestoTema(
        bodySmall = 13,
        bodyMedium = 14,
        bodyLarge = 19,
        labelSmall = 13,
        labelMedium = 14,
        labelLarge = 19,
        tabTesto = 29,
        titoloHeader = 31,
        dataHeader = 31,
        titoloLogin = 50,
        inputLogin = 18,
        testoPulsante = 29,
        materiaRiga = 24,
        docenteRiga = 14,
        testoRiga = 19,
        timbroFatto = 22,
        giornoSettimanaHeader = 19,
        materiaSettimana = 16,
        calendarioGiorniLettera = 17,
        calendarioGiorniNumero = 17,
        calendarioMesi = 19,
        calendarioAnni = 24
    )

    override val id: String = ID
    override val nome: String = NOME
    override val descrizione: String = "Stile retrò pixel art con bordi netti e ombre rigide"
    override val palette: PaletteTema get() = paletteConfigurata
    override val dimensioniTesto: DimensioniTestoTema get() = dimensioniConfigurate
    override val stile: StileTema = StileTema()
    override val fontFamily: FontFamily get() = PixelFont.famigliaRetro

    internal fun aggiornaDaConfig(
        nuovaPalette: PaletteTema,
        nuoveDimensioni: DimensioniTestoTema
    ) {
        paletteConfigurata = nuovaPalette
        dimensioniConfigurate = nuoveDimensioni
    }
}

object TemaShibaInu : TemaGrafico {
    const val ID = "shiba_inu"
    const val NOME = "Shiba Inu"

    // Colori specifici Shiba Inu oltre i token standard
    const val COLORE_PATTERN_SFONDO = 0xFF84925A.toInt()
    const val COLORE_CARD_SELEZIONATA = 0xFFD6B085.toInt()
    const val COLORE_CARD_SELEZIONATA_BEVEL = 0xFFBA9268.toInt()
    const val COLORE_BORDO_CARD_NORMALE = 0xFF8C6F4E.toInt()
    const val COLORE_BORDO_SCURO_SHIBA = 0xFF582810.toInt()
    const val COLORE_TESTO_CORPO_SHIBA = 0xFF1A120B.toInt()
    const val COLORE_SCROLLBAR_TRACK = 0xFFC89464.toInt()
    const val COLORE_SCROLLBAR_THUMB = 0xFFE3B07B.toInt()
    const val COLORE_SCROLLBAR_BORDO = 0xFF7D4E28.toInt()
    const val COLORE_PULSANTE_NEUTRO = 0xFFE6BA87.toInt()
    const val COLORE_PULSANTE_NEUTRO_LUCE = 0xFFF2C693.toInt()
    const val COLORE_PULSANTE_NEUTRO_BEVEL = 0xFFC89C69.toInt()
    const val COLORE_PULSANTE_NEUTRO_BORDO = 0xFFAA8153.toInt()
    const val COLORE_PULSANTE_VERDE = 0xFFBACA72.toInt()
    const val COLORE_PULSANTE_VERDE_LUCE = 0xFFC9DA80.toInt()
    const val COLORE_PULSANTE_VERDE_BEVEL = 0xFFA1B063.toInt()
    const val COLORE_PULSANTE_VERDE_BORDO = 0xFF848E4C.toInt()
    const val COLORE_PULSANTE_ICONA_CREMA = 0xFFF2E4CC.toInt()
    const val COLORE_PULSANTE_ICONA_BEVEL = 0xFFC8B090.toInt()
    const val COLORE_INPUT_SFONDO = 0xFFE6BA87.toInt()
    const val COLORE_INPUT_OMBRA_TOP = 0xFFC49C74.toInt()
    const val COLORE_INPUT_LUCE_BOTTOM = 0xFFF2D8B4.toInt()

    // Colori faldone Shiba Inu
    const val COLORE_FALDONE_BORDO_CARAMELLO = 0xFFBB8E65.toInt()
    const val COLORE_FALDONE_OMBRA = 0xFF7C855A.toInt()
    const val COLORE_FALDONE_BORDO_TAB_SCURO = 0xFF9B6B43.toInt()
    const val COLORE_FALDONE_BORDO_TOP_TAB_INATTIVO = 0xFFA89868.toInt()
    const val COLORE_FALDONE_GRADINO_ANGOLO_TAB_INATTIVO = 0xFFC4A281.toInt()
    const val COLORE_FALDONE_BORDO_BASE_TAB_INATTIVO = 0xFFC49870.toInt()
    const val COLORE_FALDONE_LUCE_CREMA = 0xFFF5DEB5.toInt()
    const val COLORE_FALDONE_LUCE_TAB_INATTIVO = 0xFFE6D2B8.toInt()
    const val COLORE_FALDONE_RACCORDO_TAB_INATTIVO = 0xFFDCC3A4.toInt()
    const val COLORE_FALDONE_BEVEL_BISCOTTO = 0xFFD1AA83.toInt()
    const val COLORE_FALDONE_OMBRA_POZZO_OLIVA = 0xFF8E865F.toInt()

    // Colori card Shiba Inu
    const val COLORE_CARD_OMBRA_OLIVA = 0xFF8B865E.toInt()
    const val COLORE_CARD_CUSCINETTO_BISCOTTO = 0xFFDAB589.toInt()
    const val COLORE_CARD_LUCE_TOP = 0xFFFDEED1.toInt()
    const val COLORE_CARD_SELEZIONATA_ANELLO_CARAMELLO = 0xFFB38561.toInt()
    const val COLORE_CARD_SELEZIONATA_FASCIA_LUCE = 0xFFDFBD90.toInt()

    // Colori barre incorniciate (header e footer) Shiba Inu
    const val COLORE_BARRA_INCORNICIATA_BEVEL = 0xFF965E38.toInt()
    const val COLORE_BARRA_INCORNICIATA_LUCE = 0xFFDC9E70.toInt()

    // Colori selettore icone materie Shiba Inu
    const val COLORE_SELETTORE_ICONA_BORDO_INATTIVO = 0xFFC49870.toInt()
    const val COLORE_SELETTORE_ICONA_SFONDO_ATTIVO = 0xFFD3B386.toInt()

    override val id: String = ID
    override val nome: String = NOME
    override val descrizione: String = "Stile caldo Shiba Inu con verde salvia, biscotto e coccarda 100%"

    override val palette: PaletteTema = PaletteTema(
        fondo = 0xFF92A067.toInt(),
        pannello = 0xFFECD4A8.toInt(),
        intestazione = 0xFF92A067.toInt(),
        contorno = 0xFF582810.toInt(),
        testo = 0xFF582810.toInt(),
        testoAttenuato = 0xFF6E4524.toInt(),
        testoDimostrativo = 0xFFBA936A.toInt(),
        accento = 0xFFBACA72.toInt(),
        successo = 0xFF6B8E3D.toInt(),
        errore = 0xFFC84B31.toInt(),
        grigioFatto = 0xFF6E4524.toInt(),
        inchiostro = 0xFF582810.toInt(),
        intestazioneRetro = 0xFF92A067.toInt(),
        footerRetro = 0xFFC08155.toInt(),
        bodyFrameAzzurro = 0xFFA4996B.toInt(),
        tabAttivoGiallo = 0xFFE3C496.toInt(),
        tabInattivoGrigio = 0xFFD3B998.toInt(),
        pulsantePannelloChiaro = 0xFFECD4A8.toInt(),
        oggiBevelOcra = 0xFF94AA54.toInt(),
        pulsanteChiaroBevel = 0xFFC8B088.toInt(),
        tabInattivoBevel = 0xFFBA9E7C.toInt(),
        gialloChiaroBevel = 0xFFF3DEC0.toInt(),
        ombraGrigia = 0xFF7D6B4D.toInt()
    )

    override val dimensioniTesto: DimensioniTestoTema = DimensioniTestoTema(
        bodySmall = 22,
        bodyMedium = 22,
        bodyLarge = 24,
        labelSmall = 17,
        labelMedium = 22,
        labelLarge = 24,
        tabTesto = 37,
        titoloHeader = 41,
        dataHeader = 38,
        titoloLogin = 58,
        inputLogin = 24,
        testoPulsante = 37,
        materiaRiga = 28,
        docenteRiga = 17,
        testoRiga = 24,
        timbroFatto = 22,
        giornoSettimanaHeader = 28,
        materiaSettimana = 22,
        calendarioGiorniLettera = 28,
        calendarioGiorniNumero = 28,
        calendarioMesi = 28,
        calendarioAnni = 35
    )

    override val stile: StileTema = StileTema(
        spessoreBordoDp = 2.5f,
        profonditaOmbraDp = 4f,
        dimensioneNotchDp = 2.5f,
        altezzaBevelDp = 4.5f,
        mostraPatternSfondoShiba = true,
        mostraScrollbarFolder = true,
        usaCoccarda100 = true,
        usaFooterIncorniciato = true,
        usaInputIncassato = true
    )

    override val fontFamily: FontFamily get() = PixelFont.famigliaShiba
}

object CatalogoTemi {
    val DEFAULT: TemaGrafico = TemaShibaInu

    val disponibili: List<TemaGrafico> = listOf(
        TemaShibaInu,
        TemaRetroPixelArt
    )

    fun perId(id: String?): TemaGrafico =
        disponibili.firstOrNull { it.id == id } ?: DEFAULT
}

object UiFontSizes {
    var bodySmall = 13
    var bodyMedium = 14
    var tabTesto = 19
    var titoloHeader = 24
    var dataHeader = 19
    var titoloLogin = 50
    var inputLogin = 18
    var testoPulsante = 22
    var materiaRiga = 20
    var docenteRiga = 14
    var testoRiga = 17
    var timbroFatto = 22
    var giornoSettimanaHeader = 19
    var materiaSettimana = 16
    var calendarioGiorniLettera = 17
    var calendarioGiorniNumero = 17
    var calendarioMesi = 19
    var calendarioAnni = 24

    fun applica(dimensioni: DimensioniTestoTema) {
        bodySmall = dimensioni.bodySmall
        bodyMedium = dimensioni.bodyMedium
        tabTesto = dimensioni.tabTesto
        titoloHeader = dimensioni.titoloHeader
        dataHeader = dimensioni.dataHeader
        titoloLogin = dimensioni.titoloLogin
        inputLogin = dimensioni.inputLogin
        testoPulsante = dimensioni.testoPulsante
        materiaRiga = dimensioni.materiaRiga
        docenteRiga = dimensioni.docenteRiga
        testoRiga = dimensioni.testoRiga
        timbroFatto = dimensioni.timbroFatto
        giornoSettimanaHeader = dimensioni.giornoSettimanaHeader
        materiaSettimana = dimensioni.materiaSettimana
        calendarioGiorniLettera = dimensioni.calendarioGiorniLettera
        calendarioGiorniNumero = dimensioni.calendarioGiorniNumero
        calendarioMesi = dimensioni.calendarioMesi
        calendarioAnni = dimensioni.calendarioAnni
    }
}

object GestoreTema {
    private val _temaCorrente = MutableStateFlow<TemaGrafico>(CatalogoTemi.DEFAULT)
    val temaCorrente: StateFlow<TemaGrafico> = _temaCorrente.asStateFlow()

    init {
        applica(CatalogoTemi.DEFAULT)
    }

    fun applica(tema: TemaGrafico) {
        PixelPalette.applica(tema.palette)
        UiFontSizes.applica(tema.dimensioniTesto)
        PixelFont.famiglia = tema.fontFamily
        _temaCorrente.value = tema
    }

    fun ripristinaDefault() {
        applica(CatalogoTemi.DEFAULT)
    }
}
