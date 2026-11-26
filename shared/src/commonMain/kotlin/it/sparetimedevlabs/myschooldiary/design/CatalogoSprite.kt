package it.sparetimedevlabs.myschooldiary.design

import androidx.compose.ui.graphics.Color
import it.sparetimedevlabs.myschooldiary.model.NormalizzaTesto

object CatalogoSprite {
    val NOMI: List<String> = listOf(
        "matematica",
        "italiano",
        "inglese",
        "lingua",
        "storia",
        "geografia",
        "scienze",
        "fisica",
        "chimica",
        "biologia",
        "arte",
        "musica",
        "tecnologia",
        "informatica",
        "ed. civica",
        "ed. fisica",
        "laboratorio",
        "scienze motorie",
        "religione",
        "economia",
        "diritto",
        "spagnolo",
        "francese",
        "altro"
    )

    private val LISTA_SPRITE: List<PixelSprite> = listOf(
        PixelSprite("matematica", listOf(
            "..A..A..",
            ".AAAAAA.",
            "..A..A..",
            "........",
            ".AAAAAA.",
            "........",
            ".AAAAAA.",
            "........"
        ), setOf("matematica", "geometria", "algebra", "aritmetica", "mate")),
        PixelSprite("italiano", listOf(
            ".AAAAAA.",
            ".A....A.",
            ".A.AA.A.",
            ".A.AA.A.",
            ".A....A.",
            ".A.AA.A.",
            ".AAAAAA.",
            "........"
        ), setOf("italiano", "lettere", "grammatica", "antologia")),
        PixelSprite("inglese", listOf(
            ".A....A.",
            ".AA..AA.",
            ".A.AA.A.",
            ".A....A.",
            ".A....A.",
            ".A....A.",
            ".A....A.",
            "........"
        ), setOf("inglese", "lingua inglese")),
        PixelSprite("lingua", listOf(
            "..AAAA..",
            ".A....A.",
            "A..AA..A",
            "A..AA..A",
            "A......A",
            ".A....A.",
            "..AAAA..",
            "....A..."
        ), setOf("lingua", "lingue", "seconda lingua", "lingua straniera", "lingua comunitaria")),
        PixelSprite("storia", listOf(
            ".AAAAAA.",
            "..A..A..",
            "..A..A..",
            "..A..A..",
            "..A..A..",
            "..A..A..",
            ".AAAAAA.",
            ".AAAAAA."
        ), setOf("storia", "storia e geografia")),
        PixelSprite("geografia", listOf(
            "..AAAA..",
            ".A.AA.A.",
            "A..AA..A",
            "A..AA..A",
            "AAAAAA.A",
            ".A....A.",
            "..AAAA..",
            "...AA..."
        ), setOf("geografia")),
        PixelSprite("scienze", listOf(
            "...AA...",
            "...AA...",
            "..AAAA..",
            ".A....A.",
            ".A.AA.A.",
            "A..AA..A",
            "AAAAAAAA",
            "........"
        ), setOf("scienze", "scienze naturali", "scienze della terra")),
        PixelSprite("fisica", listOf(
            "...AA...",
            "..A..A..",
            ".A....A.",
            "AAAAAAAA",
            ".A....A.",
            "..A..A..",
            "...AA...",
            "........"
        ), setOf("fisica")),
        PixelSprite("chimica", listOf(
            "...AA...",
            "...AA...",
            "..AAAA..",
            ".AAAAAA.",
            "AAAAAAAA",
            "AAAAAAAA",
            ".AAAAAA.",
            "........"
        ), setOf("chimica")),
        PixelSprite("biologia", listOf(
            "....A...",
            "...AAA..",
            "..AAAAA.",
            ".AAAAAAA",
            "...AAA..",
            "....A...",
            "....A...",
            "........"
        ), setOf("biologia")),
        PixelSprite("arte", listOf(
            "..AAAA..",
            ".AAAAAA.",
            "AAAAAAAA",
            "AA.AA.AA",
            "AAAAAAAA",
            ".AAAAAA.",
            "..AAAA..",
            "...AA..."
        ), setOf("arte", "arte e immagine", "disegno", "storia dell'arte")),
        PixelSprite("musica", listOf(
            "...AAAA.",
            "...A..A.",
            "...A..A.",
            "...A..A.",
            ".AAA.AAA",
            "AAAA.AAA",
            ".AA...AA",
            "........"
        ), setOf("musica", "educazione musicale", "ed. musicale", "strumento")),
        PixelSprite("tecnologia", listOf(
            "..AAAA..",
            ".A.AA.A.",
            "AA....AA",
            "AA.AA.AA",
            "AA.AA.AA",
            "AA....AA",
            ".A.AA.A.",
            "..AAAA.."
        ), setOf("tecnologia", "ed. tecnica", "educazione tecnica", "tecnica")),
        PixelSprite("informatica", listOf(
            "AAAAAAAA",
            "A......A",
            "A.AAAA.A",
            "A......A",
            "AAAAAAAA",
            "...AA...",
            "..AAAA..",
            "........"
        ), setOf("informatica", "coding", "computer", "tecnologie informatiche")),
        PixelSprite("ed. civica", listOf(
            ".AAAAAA.",
            "A......A",
            "A.AAAA.A",
            "A.AAAA.A",
            "A.AAAA.A",
            "A......A",
            ".AAAAAA.",
            "........"
        ), setOf("ed. civica", "civica", "educazione civica", "cittadinanza", "cittadinanza e costituzione")),
        PixelSprite("ed. fisica", listOf(
            "...AA...",
            "...AA...",
            ".AAAAAA.",
            "...AA...",
            "...AA...",
            "..A..A..",
            ".A....A.",
            "........"
        ), setOf("ed. fisica", "educazione fisica", "fisica", "ginnastica")),
        PixelSprite("laboratorio", listOf(
            "..AAAA..",
            "..A..A..",
            "..A..A..",
            ".A....A.",
            "AAAAAAAA",
            "A.AAAA.A",
            "AAAAAAAA",
            "........"
        ), setOf("laboratorio")),
        PixelSprite("scienze motorie", listOf(
            "..AAAA..",
            ".A....A.",
            "..AAAA..",
            "...AA...",
            ".AAAAAA.",
            "A..AA..A",
            "..A..A..",
            ".A....A."
        ), setOf("scienze motorie", "motoria", "motorie", "scienze motorie e sportive")),
        PixelSprite("religione", listOf(
            "...AA...",
            "...AA...",
            ".AAAAAA.",
            "...AA...",
            "...AA...",
            "...AA...",
            "...AA...",
            "........"
        ), setOf("religione", "irc", "religione cattolica", "materia alternativa", "attivita alternativa")),
        PixelSprite("economia", listOf(
            "..AAAA..",
            ".A....A.",
            "..AAAA..",
            "....A.A.",
            "..AAAA..",
            "...AA...",
            "..AAAA..",
            "........"
        ), setOf("economia", "economia politica", "scienze economico-sociali")),
        PixelSprite("diritto", listOf(
            ".AAAAAA.",
            "...AA...",
            ".AAAAAA.",
            "...AA...",
            "..AAAA..",
            ".A....A.",
            "AAAAAAAA",
            "........"
        ), setOf("diritto", "diritto ed economia", "discipline giuridiche")),
        PixelSprite("spagnolo", listOf(
            "AAAAAAAA",
            "AAAAAAAA",
            "..AAAA..",
            "..AAAA..",
            "..AAAA..",
            "AAAAAAAA",
            "AAAAAAAA",
            "........"
        ), setOf("spagnolo", "lingua spagnola")),
        PixelSprite("francese", listOf(
            "AAAAAAAA",
            ".AAAAAA.",
            "..AAAA..",
            "...AA...",
            "..AAAA..",
            ".AAAAAA.",
            "AAAAAAAA",
            "........"
        ), setOf("francese", "lingua francese")),
        PixelSprite("altro", listOf(
            "..AAAA..",
            ".A....A.",
            "....AA..",
            "...AA...",
            "...AA...",
            "........",
            "...AA...",
            "........"
        ), setOf("altro"))
    )

    val SPRITE: Map<String, PixelSprite> = LISTA_SPRITE.associateBy { it.nome }

    fun perNome(nome: String): PixelSprite? = SPRITE[nome]

    private fun normalizzaPerMatch(s: String): String {
        val senzaPunti = s.replace('.', ' ')
        return NormalizzaTesto.normalizza(senzaPunti)
    }

    fun faMatch(tag: String, nomeMateria: String): Boolean {
        val t = normalizzaPerMatch(tag)
        val m = normalizzaPerMatch(nomeMateria)
        if (t.isEmpty() || m.isEmpty()) return false
        if (t == m) return true
        if (t.length <= 1 || m.length <= 1) return false
        return m.contains(t) || t.contains(m)
    }

    fun iconePerMateria(nomeMateria: String): List<PixelSprite> {
        val m = normalizzaPerMatch(nomeMateria)
        if (m.isEmpty()) return emptyList()

        val matchati = LISTA_SPRITE.filter { sprite ->
            sprite.tag.any { tag -> faMatch(tag, nomeMateria) }
        }

        return matchati.sortedWith(
            compareByDescending<PixelSprite> { sprite ->
                normalizzaPerMatch(sprite.nome) == m
            }.thenByDescending { sprite ->
                sprite.tag.any { normalizzaPerMatch(it) == m }
            }.thenBy { sprite ->
                sprite.tag.filter { faMatch(it, nomeMateria) }
                    .minOfOrNull { kotlin.math.abs(normalizzaPerMatch(it).length - m.length) } ?: 999
            }
        )
    }

    fun trovaIconaPerMateria(nomeMateria: String): PixelSprite? =
        iconePerMateria(nomeMateria).firstOrNull()

    val IconaScuola: PixelSprite = PixelSprite(
        "scuola",
        listOf(
            ".......AE.......",
            ".......AEE......",
            ".......A........",
            "......ABA.......",
            ".....ABBBA......",
            "..AAAAFBFAAAA...",
            ".ABBBAFFFAABBBA.",
            ".ABBBAFFFAABBBA.",
            "AAAAACCCCCAAAAA.",
            ".ACCCACCCCACCCA.",
            ".ACECAADDACECCA.",
            ".ACECAADDACECCA.",
            ".ACECAADDACECCA.",
            ".ACCCAADDACCCA..",
            ".ACCCAADDACCCA..",
            ".AAAAAAAAAAAAAA."
        )
    )

    val IconaUtente: PixelSprite = PixelSprite(
        "utente",
        listOf(
            ".....AAAAAA.....",
            "...AABBBBBBAA...",
            "..ABBBBBBBBBBA..",
            "..ABBBBBBBBBBA..",
            "..ABBCCCCCBBAA..",
            "..ABCCCCCCCBA...",
            "..ABCCCCCCCBA...",
            "..ACCCCCCCCCA...",
            "...ACCCCCCCA....",
            "....ACCCCCA.....",
            ".....ACCCA......",
            "...AADEEEDAA....",
            "..ADDDDDDDDDDA..",
            ".ADDDDDDDDDDDDA.",
            ".ADDDDDDDDDDDDA.",
            ".AAAAAAAAAAAAAA."
        )
    )

    val IconaChiave: PixelSprite = PixelSprite(
        "chiave",
        listOf(
            "................",
            ".......AAAAA....",
            "......ABCCCBA...",
            ".....ABCCCCCBA..",
            ".....ABCCCACBA..",
            ".....ACCCCCACA..",
            ".....ACCCCCCCA..",
            "....ABDDCCCCDA..",
            "...ABDCCCDDDA...",
            "..ABDCCDAAAA....",
            ".ABDCDBAA.......",
            ".ACDCDAA........",
            ".ADCCA..........",
            ".ADCA...........",
            ".AAA............",
            "................"
        )
    )

    val IconaZaino: PixelSprite = PixelSprite(
        "zaino",
        listOf(
            ".................AAAAAA.................",
            "................AAGGGGAA................",
            ".......AAAAAA..AAGHAAHGAA..AAAAAA.......",
            "......AACBBBBEAAHHA..AHHAAEBBBBCAA......",
            "......EDDDCCCCAAHHA..AHHAACCCCDDDE......",
            "......EDDDCCCAAAAAAAAAAAAAACCCDDDE......",
            "......EDDDCEABBBBBBBBBBBBBBAEDDDDE......",
            "......EDDAEBBBBBBBBBBBBBBBBBBEADDE......",
            "......EDDDBBBBBBBBBBBBBBBBBBBBDDDE......",
            "......ADDCCBBEEEEEEEEEEEEEEBBCCDDA......",
            "......AECBCEEBBBBBBBBBBBBBBEECBCEA......",
            ".....AECBCEBBCCCCCCCCCCCCCCBBDCBCEA.....",
            ".....ECBCDBCCCCCCCCCCCCCCCCCCBDCBCE.....",
            ".....ECBCDCCCCCCCCCCCCCCCCCCCCDCBCE.....",
            ".....EBCDCCCCCCCCCCCCCCCCCCCCCCDDCE.....",
            ".....EBCECCCCCCWWWWWWWWWWCCCCCCEDCE.....",
            ".....EBCDCCCCCCWWWWWWWWWWCCCCCCDDCE.....",
            ".....EDDCCCCCCCBBBBBBBBBBCCCCCCCDDE.....",
            ".....EDECCCCCCCCCCCCCCCCCCCCCCCCEDE.....",
            ".....EDDCCCCCCCCCCCCCCCCCCCCCCCCDDE.....",
            ".....EDDCCCCCCCCCCCCCCCCCCCCCCCCDDE.....",
            "...AAADDCCCCCCCCCCCCCCCCCCCCCCCCCDAAA...",
            "..AKHEDCCDEEEEEEEEEEEEEEEEEEEEDCCDEHKA..",
            ".AKGHEDDDHGGGGGGGGGGGGGGGGGGGGHDDDEHGKA.",
            "AKGHHEDDEHGGGGGGGGGGGGGGGGGGGGHEDDEHHGKA",
            "AKGHHEDDKHHHHHHHHHHHHHHHHHHHHHHKDDEHHGKA",
            "AKGHHEDDKHHHHHHHHHHHHHHHHHHHHHHKDDEHHGKA",
            "AAAAAEDDAAAAAAAAAAAAAAAAAAAAAAAADDEAAAAA",
            "AECDDEDDEHHHHHHHHHHHHHHHHHHHWHHEDDEDDCEA",
            "AECDDEDDEHHHHHHHHHHHHHHHHHHHWGHEDDEDDCEA",
            "AECDDEDDEHHHHHHHHHHHHHHHHHHHGGHKDDEDDCEA",
            "AECDDEDDKHHHHHHHHHHHHHHHHHHHHHHKDDEDDCEA",
            "AECDDEDDEHHHHHHHHHHHHHHHHHHHHHHEDDEDDCEA",
            "AECDDEDDEHHHHHHHHHHHHHHHHHHHHGHEDDEDDCEA",
            ".AEDDEDDEHHHHHHHHHHHHHHHHHHHGHHKDDEDDEA.",
            "..EDDEDDAHHHHHHHHHHHHHHHHHHHHHHADDEDDE..",
            "...EEEDDDEKKKKHHKKKHHKKKKHKKKKEDDDEEE...",
            "....AADDDDEEEEEEEEEEEEEEEEEEEEDDDDAA....",
            "......EDDDDDDDDDDDDDDDDDDDDDDDDDDE......",
            ".......AAAAAAAAAAAAAAAAAAAAAAAAAA......."
        )
    )

    val SpriteManina: PixelSprite = PixelSprite(
        "manina",
        listOf(
            ".....BB..BB.....",
            "....BCC..CCB....",
            "....BBB..BBB....",
            ".BB.BDD..DDB.BB.",
            "BCCBBAACCAABBCCB",
            "BBBBBCCCCCCBBBBB",
            "BDDCCCBBBBCCCDDB",
            ".AACCBBCCBBCCAA.",
            "..CCBBCCCCBBCC..",
            "..CBBBCCCCBBBC..",
            "..BBBBBBBBBBBB..",
            "..BBBBBBBBBBBB..",
            "..DBBBBBBBBBBD..",
            "...DDBBBBBBDD...",
            "...ADDDDDDDDA...",
            "....AAAAAAAA...."
        )
    )

    val IconaCondividi: PixelSprite = PixelSprite(
        "condividi",
        listOf(
            "................",
            "............AAAA",
            "..........AABBBA",
            "........AABBBBBA",
            "......AABBBBBBAA",
            "....AABBBBBBBACA",
            "..AABBBBBBBADCCA",
            "AABBBBBBBADDCCCA",
            ".AAAAABADDCCCCA.",
            ".....AADDCCCCCA.",
            ".....ADDCCCCCCA.",
            ".....ADDAACCCAA.",
            ".....AAA..AAAA..",
            "................",
            "................",
            "................"
        )
    )

    val IconaFrecciaSx: PixelSprite = PixelSprite(
        "freccia_sx",
        listOf(
            "................",
            "................",
            "......AA........",
            ".....AAA........",
            "....AAAA........",
            "...AAAAA........",
            "..AAAAAAAAAAAAAA",
            ".AAAAAAAAAAAAAAA",
            ".AAAAAAAAAAAAAAA",
            "..AAAAAAAAAAAAAA",
            "...AAAAA........",
            "....AAAA........",
            ".....AAA........",
            "......AA........",
            "................",
            "................"
        )
    )

    val IconaFrecciaDx: PixelSprite = PixelSprite(
        "freccia_dx",
        listOf(
            "................",
            "................",
            "........AA......",
            "........AAA.....",
            "........AAAA....",
            "........AAAAA...",
            "AAAAAAAAAAAAAA..",
            "AAAAAAAAAAAAAAA.",
            "AAAAAAAAAAAAAAA.",
            "AAAAAAAAAAAAAA..",
            "........AAAAA...",
            "........AAAA....",
            "........AAA.....",
            "........AA......",
            "................",
            "................"
        )
    )

    val IconaFrecciaGiu: PixelSprite = PixelSprite(
        "freccia_giu",
        listOf(
            "................",
            "................",
            ".AAAAAAAAAAAAAA.",
            "ABBBBBBBBBBBBBBA",
            "ACCCCCCCCCCCCCCA",
            "ACCCCCCCCCCCCCCA",
            ".ACCCCCCCCCCCCA.",
            "..ACCCCCCCCCCA..",
            "...ACCCCCCCCA...",
            "....ADDDDDDA....",
            ".....ADDDDA.....",
            "......AAAA......",
            "................",
            "................",
            "................",
            "................"
        )
    )

    val IconaFrecciaSu: PixelSprite = PixelSprite(
        "freccia_su",
        listOf(
            "................",
            "................",
            "................",
            "................",
            "......AAAA......",
            ".....ACCCCA.....",
            "....ACCCCCCA....",
            "...ACCCCCCCCA...",
            "..ACCCCCCCCCCA..",
            ".ACCCCCCCCCCCCA.",
            "ACCCCCCCCCCCCCCA",
            "ADDDDDDDDDDDDDDA",
            "ADDDDDDDDDDDDDDA",
            ".AAAAAAAAAAAAAA.",
            "................",
            "................"
        )
    )

    val IconaUndo: PixelSprite = PixelSprite(
        "undo",
        listOf(
            "................",
            "................",
            "................",
            "......AAAAAA....",
            "....AABBBBBBAA..",
            "...AABBBCCCCBBA.",
            "..AABBBA...AACCA",
            ".AAABBA.....ACCA",
            "AABBBBA.....ACCA",
            ".AAABBA.....ACCA",
            "..AAAA.....AACCA",
            "..........AACCCA",
            "..........AAAAA.",
            "................",
            "................",
            "................"
        )
    )

    val IconaPiu: PixelSprite = PixelSprite(
        "piu",
        listOf(
            "................",
            "................",
            "......AAAA......",
            "......AAAA......",
            "......AAAA......",
            "......AAAA......",
            "..AAAAAAAAAAAA..",
            "..AAAAAAAAAAAA..",
            "..AAAAAAAAAAAA..",
            "..AAAAAAAAAAAA..",
            "......AAAA......",
            "......AAAA......",
            "......AAAA......",
            "......AAAA......",
            "................",
            "................"
        )
    )

    val IconaStella: PixelSprite = PixelSprite(
        "stella",
        listOf(
            "................",
            ".......AA.......",
            ".......AA.......",
            "......AAAA......",
            "......AAAA......",
            ".AAAAAAAAAAAAAA.",
            "..AAAAAAAAAAAA..",
            "...AAAAAAAAAA...",
            "....AAAAAAAA....",
            "....AAAAAAAA....",
            "...AAAA..AAAA...",
            "...AAA....AAA...",
            "..AA........AA..",
            ".AA..........AA.",
            "................",
            "................"
        )
    )

    val IconaCestino: PixelSprite = PixelSprite(
        "cestino",
        listOf(
            "................",
            "......AAAA......",
            ".....AACCAA.....",
            "..AAAAAAAAAAAA..",
            ".AABBBBBBBBBBAA.",
            ".AAAAAAAAAAAAAA.",
            "...ABBBBBBBBA...",
            "...ABCACCACCA...",
            "...ABCACCACCA...",
            "...ABCACCACCA...",
            "...ABCACCACCA...",
            "...ABCACCACCA...",
            "...ABCCCCCCCA...",
            "....AAAAAAAA....",
            "................",
            "................"
        )
    )

    fun coloreIcona(sprite: PixelSprite, c: Char): Color {
        return when (sprite.nome) {
            "scuola" -> when (c) {
                'A' -> Color(PixelPalette.CONTORNO)
                'B' -> Color(0xFFC0392B) // rosso tetto
                'C' -> Color(0xFFEED9B3) // crema pareti
                'D' -> Color(0xFF795548) // marrone porta
                'E' -> Color(0xFF5DCEE8) // azzurro finestre / bandiera
                'F' -> Color.White       // bianco orologio
                else -> Color(PixelPalette.CONTORNO)
            }
            "utente" -> when (c) {
                'A' -> Color(PixelPalette.CONTORNO)
                'B' -> Color(0xFF5D4037) // castano capelli
                'C' -> Color(0xFFF5CBA7) // pelle viso
                'D' -> Color(0xFF6B8FB8) // blu maglietta
                'E' -> Color(0xFFD4E6F1) // azzurro colletto
                else -> Color(PixelPalette.CONTORNO)
            }
            "chiave" -> when (c) {
                'A' -> Color(PixelPalette.CONTORNO)
                'B' -> Color(0xFFFFEB3B) // giallo chiaro highlight
                'C' -> Color(PixelPalette.TAB_ATTIVO_GIALLO) // giallo oro
                'D' -> Color(PixelPalette.OGGI_BEVEL_OCRA)    // oro scuro bevel
                else -> Color(PixelPalette.CONTORNO)
            }
            "zaino" -> when (c) {
                'A' -> Color(PixelPalette.CONTORNO)
                'B' -> Color(0xFFCE8041) // cuoio chiaro highlight
                'C' -> Color(0xFFA95728) // cuoio medio corpo
                'D' -> Color(0xFF78341C) // cuoio scuro corpo/ombra
                'E' -> Color(0xFF411A12) // cuoio scurissimo / ombra profonda
                'G' -> Color(0xFF58B93C) // verde chiaro flap tasca e maniglia highlight
                'H' -> Color(0xFF289634) // verde medio tasca corpo
                'K' -> Color(0xFF185E24) // verde scuro ombra
                'W' -> Color.White       // bianco toppa e riflesso
                else -> Color(PixelPalette.CONTORNO)
            }
            "manina" -> when (c) {
                'A' -> Color(0xFF424242)
                'B' -> Color(0xFFC4A053)
                'C' -> Color(0xFFE8CFA6)
                'D' -> Color(0xFF9A6D3A)
                else -> Color(PixelPalette.CONTORNO)
            }
            "condividi" -> when (c) {
                'A' -> Color(PixelPalette.CONTORNO)
                'B' -> Color(0xFFFFFDF7) // ala superiore illuminata bianco/crema
                'C' -> Color(0xFFE6D7C3) // ala inferiore carta leggermente ombreggiata
                'D' -> Color(0xFFB89F80) // piega centrale in ombra
                else -> Color(PixelPalette.CONTORNO)
            }
            "freccia_sx", "freccia_dx" -> when (c) {
                'A' -> Color(PixelPalette.CONTORNO)
                else -> Color(PixelPalette.CONTORNO)
            }
            "freccia_giu", "freccia_su" -> when (c) {
                'A' -> Color(PixelPalette.CONTORNO)
                'B' -> Color(0xFFF5DEB5) // luce crema highlight
                'C' -> Color(0xFFD1AA83) // biscotto caldo fill
                'D' -> Color(0xFFBB8E65) // caramello ombra/bevel
                else -> Color(PixelPalette.CONTORNO)
            }
            "undo", "cestino" -> when (c) {
                'A' -> Color(PixelPalette.CONTORNO)
                'B' -> Color(0xFFFFFDF7) // luce bianca/crema
                'C' -> Color(0xFFE6D7C3) // tono intermedio carta/crema
                else -> Color(PixelPalette.CONTORNO)
            }
            else -> when (c) {
                'A' -> Color(PixelPalette.CONTORNO)
                else -> Color(PixelPalette.CONTORNO)
            }
        }
    }
}
