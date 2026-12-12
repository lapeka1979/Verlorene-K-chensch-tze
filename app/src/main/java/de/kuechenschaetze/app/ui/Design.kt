package de.kuechenschaetze.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import de.kuechenschaetze.app.R

/*
 * Zentrales Design-System.
 *
 * Alle Bildschirme benutzen weiterhin die bekannten Namen (Gold, Leder, Pergament, Tinte,
 * Siegelrot, TitelSchrift, …). Diese Namen sind „Rollen“: Was sie konkret sind, legt das
 * gewählte [Design] fest. So muss kein Bildschirm wissen, welches Design aktiv ist.
 *
 *  - Leder*      = Einband / Hintergrund um die Seiten
 *  - Pergament*  = die Seite selbst
 *  - Tinte*      = Schrift auf der Seite
 *  - Gold*       = Schmuckfarbe (Titel auf dem Einband, Ornamente, Rahmen)
 *  - Siegelrot   = Akzent (betonte Knöpfe, Kapitelnummern)
 */

/** Wie der Einband (Startseite) gezeichnet wird. */
enum class DeckelStil {
    LEDER, KACHELN, PAPIER, KRAFT, NACHT,
    WASHI, LEINEN, TAFEL, RETRO, KREISE, BASAR, AQUARELL, BAUHAUS, ZEITUNG, KUPFER, ZAUBER,
}

/**
 * Aufbau der App. null = das Buch (Einband, Inhaltsverzeichnis, Kapitel).
 * Sonst eine der zehn modernen Oberflächen mit eigener Startseite und Navigation.
 */
enum class Oberflaeche {
    KUECHENHELFER, KOCHMODUS, MAGAZIN, KACHELN, SUCHE, FAMILIE, REGALE, LISTE, EINHAND, SCHWARZGOLD,
}

/** Wie eine Buchseite gezeichnet wird. */
enum class SeitenStil { PERGAMENT, FLACH, KARTE, NACHT, LEINEN, TAFEL, MUSTER, AQUARELL, ZEITUNG, ZAUBER }

class Design(
    val id: String,
    val name: String,
    val beschreibung: String,
    val dunkel: Boolean,
    // Einband
    val lederHell: Color,
    val leder: Color,
    val lederDunkel: Color,
    // Seite
    val pergamentHell: Color,
    val pergament: Color,
    val pergamentRand: Color,
    // Schrift
    val tinte: Color,
    val tinteHell: Color,
    // Schmuck
    val gold: Color,
    val goldHell: Color,
    val goldMatt: Color,
    val goldDunkel: Color,
    val siegelrot: Color,
    val kerzenschein: Color,
    /** Prägeschatten unter Titeln und Ornamenten. */
    val schatten: Color = Color.Transparent,
    // Schriften
    val titelSchrift: FontFamily,
    val kapitelSchrift: FontFamily,
    val buchSchrift: FontFamily,
    // Ausstattung
    val deckel: DeckelStil,
    val seite: SeitenStil,
    /** Goldrahmen mit Eckschnörkeln und verschnörkelte Trennlinien. */
    val ornamente: Boolean = false,
    /** Aufsteigende Funken und flackerndes Kerzenlicht. */
    val kerze: Boolean = false,
    /** Schattiger Buchfalz links. */
    val falz: Boolean = false,
    /** Feine Randlinie auf der Seite. */
    val randlinie: Boolean = false,
    /** Kurzer Hinweis, der auf dem Einband zum Öffnen einlädt. */
    val oeffnenText: String,
    val schriftenHinweis: String,
    /** Metallischer Glanzverlauf in Titeln und Rahmen. */
    val glanz: Boolean = ornamente,
    /** Grundvergrößerung aller Schriften in diesem Design (1 = normal). */
    val schriftFaktor: Float = 1f,
    /** Moderne Oberfläche statt Buch (siehe [Oberflaeche]). */
    val oberflaeche: Oberflaeche? = null,
    /** Schrift auf Akzentflächen (Knöpfe in Siegelrot). */
    val aufAkzent: Color = Color.White,
    /** Zweite Akzentfarbe moderner Oberflächen. */
    val zweitfarbe: Color = siegelrot,
    /** Wahrzeichen: Zauberbuch statt Çınarbaum, dazu die Kessel-Szene mit Zauberstab. */
    val kessel: Boolean = false,
)

private object Schriftarten {
    val cinzelDecorative = FontFamily(
        Font(R.font.cinzel_decorative, FontWeight.Normal),
        Font(R.font.cinzel_decorative_bold, FontWeight.Bold),
    )
    val cinzel = FontFamily(Font(R.font.cinzel, FontWeight.Normal))
    val ebGaramond = FontFamily(
        Font(R.font.eb_garamond, FontWeight.Normal, FontStyle.Normal),
        Font(R.font.eb_garamond_italic, FontWeight.Normal, FontStyle.Italic),
    )
    val marcellus = FontFamily(Font(R.font.marcellus_400, FontWeight.Normal))
    val cormorant = FontFamily(
        Font(R.font.cormorant_garamond_400, FontWeight.Normal),
        Font(R.font.cormorant_garamond_600, FontWeight.Bold),
    )
    val cormorantKraeftig = FontFamily(Font(R.font.cormorant_garamond_600, FontWeight.Normal))
    val fraunces = FontFamily(
        Font(R.font.fraunces_500, FontWeight.Normal),
        Font(R.font.fraunces_700, FontWeight.Bold),
        Font(R.font.fraunces_400_italic, FontWeight.Normal, FontStyle.Italic),
    )
    val inter = FontFamily(
        Font(R.font.inter_400, FontWeight.Normal),
        Font(R.font.inter_600, FontWeight.Bold),
        Font(R.font.inter_400_italic, FontWeight.Normal, FontStyle.Italic),
    )
    val caveat = FontFamily(Font(R.font.caveat_700, FontWeight.Normal), Font(R.font.caveat_700, FontWeight.Bold))
    val notoSerifDisplay = FontFamily(Font(R.font.noto_serif_display_500, FontWeight.Normal))
    val lora = FontFamily(
        Font(R.font.lora_400, FontWeight.Normal),
        Font(R.font.lora_600, FontWeight.Bold),
        Font(R.font.lora_400_italic, FontWeight.Normal, FontStyle.Italic),
    )
    val architects = FontFamily(Font(R.font.architects_daughter_400, FontWeight.Normal))
    val shrikhand = FontFamily(Font(R.font.shrikhand_400, FontWeight.Normal))
    val nunito = FontFamily(
        Font(R.font.nunito_400, FontWeight.Normal),
        Font(R.font.nunito_700, FontWeight.Bold),
        Font(R.font.nunito_400_italic, FontWeight.Normal, FontStyle.Italic),
    )
    val nunitoKraeftig = FontFamily(Font(R.font.nunito_700, FontWeight.Normal), Font(R.font.nunito_700, FontWeight.Bold))
    val quicksand = FontFamily(
        Font(R.font.quicksand_500, FontWeight.Normal),
        Font(R.font.quicksand_700, FontWeight.Bold),
    )
    val amiri = FontFamily(
        Font(R.font.amiri_400, FontWeight.Normal),
        Font(R.font.amiri_700, FontWeight.Bold),
        Font(R.font.amiri_400_italic, FontWeight.Normal, FontStyle.Italic),
    )
    val playfair = FontFamily(
        Font(R.font.playfair_display_500, FontWeight.Normal),
        Font(R.font.playfair_display_500_italic, FontWeight.Normal, FontStyle.Italic),
    )
    val playfairKursiv = FontFamily(Font(R.font.playfair_display_500_italic, FontWeight.Normal))
    val archivoBlack = FontFamily(Font(R.font.archivo_black_400, FontWeight.Normal))
    val spaceGrotesk = FontFamily(
        Font(R.font.space_grotesk_400, FontWeight.Normal),
        Font(R.font.space_grotesk_700, FontWeight.Bold),
    )
    val abril = FontFamily(Font(R.font.abril_fatface_400, FontWeight.Normal))
    val caslon = FontFamily(
        Font(R.font.libre_caslon_text_400, FontWeight.Normal),
        Font(R.font.libre_caslon_text_700, FontWeight.Bold),
        Font(R.font.libre_caslon_text_400_italic, FontWeight.Normal, FontStyle.Italic),
    )
    val bodoni = FontFamily(
        Font(R.font.bodoni_moda_500, FontWeight.Normal),
        Font(R.font.bodoni_moda_500_italic, FontWeight.Normal, FontStyle.Italic),
    )
    val jost = FontFamily(
        Font(R.font.jost_400, FontWeight.Normal),
        Font(R.font.jost_500, FontWeight.Bold),
        Font(R.font.jost_400_italic, FontWeight.Normal, FontStyle.Italic),
    )
    /** Lesbare Schrift ohne schräge Kursive: das Kursiv-Feld zeigt dieselbe aufrechte Schrift. */
    private fun aufrecht(normal: Int, fett: Int) = FontFamily(
        Font(normal, FontWeight.Normal),
        Font(normal, FontWeight.Normal, FontStyle.Italic),
        Font(fett, FontWeight.Bold),
        Font(fett, FontWeight.Bold, FontStyle.Italic),
    )
    val atkinson = aufrecht(R.font.atkinson_next_400, R.font.atkinson_next_700)
    val atkinsonFett = aufrecht(R.font.atkinson_next_700, R.font.atkinson_next_700)
    val sourceSerif = aufrecht(R.font.source_serif_4_400, R.font.source_serif_4_700)
    val sourceSerifFett = aufrecht(R.font.source_serif_4_700, R.font.source_serif_4_700)
    val literata = aufrecht(R.font.literata_400, R.font.literata_700)
    val literataFett = aufrecht(R.font.literata_700, R.font.literata_700)
    val lexend = aufrecht(R.font.lexend_400, R.font.lexend_600)
    val lexendFett = aufrecht(R.font.lexend_600, R.font.lexend_600)
    val interLesbar = aufrecht(R.font.inter_400, R.font.inter_800)
    val interFett = aufrecht(R.font.inter_800, R.font.inter_800)
    val loraFett = aufrecht(R.font.lora_700, R.font.lora_700)
    val sourceSans = aufrecht(R.font.source_sans_3_400, R.font.source_sans_3_700)
    val sourceSansFett = aufrecht(R.font.source_sans_3_700, R.font.source_sans_3_700)
    val merriweather = aufrecht(R.font.merriweather_400, R.font.merriweather_900)
    val merriweatherFett = aufrecht(R.font.merriweather_900, R.font.merriweather_900)
    val baskerville = aufrecht(R.font.libre_baskerville_400, R.font.libre_baskerville_700)
    val baskervilleFett = aufrecht(R.font.libre_baskerville_700, R.font.libre_baskerville_700)

    // Schriften der modernen Oberflächen
    val figtree = aufrecht(R.font.figtree_400, R.font.figtree_700)
    val figtreeFett = aufrecht(R.font.figtree_700, R.font.figtree_700)
    val jakarta = aufrecht(R.font.plus_jakarta_400, R.font.plus_jakarta_800)
    val jakartaFett = aufrecht(R.font.plus_jakarta_800, R.font.plus_jakarta_800)
    val outfit = aufrecht(R.font.outfit_400, R.font.outfit_600)
    val outfitFett = aufrecht(R.font.outfit_600, R.font.outfit_600)
    val plex = aufrecht(R.font.ibm_plex_sans_400, R.font.ibm_plex_sans_600)
    val plexFett = aufrecht(R.font.ibm_plex_sans_600, R.font.ibm_plex_sans_600)
    val dmSans = aufrecht(R.font.dm_sans_400, R.font.dm_sans_700)
    val dmSansFett = aufrecht(R.font.dm_sans_700, R.font.dm_sans_700)
    val nunitoLesbar = aufrecht(R.font.nunito_400, R.font.nunito_700)
    val nunitoFett = aufrecht(R.font.nunito_700, R.font.nunito_700)
    val interMittel = aufrecht(R.font.inter_400, R.font.inter_600)
    val interMittelFett = aufrecht(R.font.inter_600, R.font.inter_600)

    val kalam = FontFamily(
        Font(R.font.kalam_400, FontWeight.Normal),
        Font(R.font.kalam_700, FontWeight.Bold),
    )
}

object Designs {
    val LEDERBUCH = Design(
        id = "lederbuch",
        name = "Lederbuch",
        beschreibung = "Altes Lederbuch, Pergament, Goldprägung und Kerzenlicht",
        dunkel = true,
        lederHell = Color(0xFF6E3A21), leder = Color(0xFF4A2414), lederDunkel = Color(0xFF1E0D06),
        pergamentHell = Color(0xFFF7EDD3), pergament = Color(0xFFE9D6A8), pergamentRand = Color(0xFFC9A66B),
        tinte = Color(0xFF3B2414), tinteHell = Color(0xFF6B4A2E),
        gold = Color(0xFFD4AF37), goldHell = Color(0xFFF7E7A1), goldMatt = Color(0xFFB8913A), goldDunkel = Color(0xFF7E5E1C),
        siegelrot = Color(0xFF8A2323), kerzenschein = Color(0xFFFFB35C),
        schatten = Color.Black,
        titelSchrift = Schriftarten.cinzelDecorative, kapitelSchrift = Schriftarten.cinzel, buchSchrift = Schriftarten.ebGaramond,
        deckel = DeckelStil.LEDER, seite = SeitenStil.PERGAMENT,
        ornamente = true, kerze = true, falz = true, randlinie = true,
        oeffnenText = "ZUM ÖFFNEN BERÜHREN",
        schriftenHinweis = "Cinzel & EB Garamond",
    )

    val ANATOLISCH = Design(
        id = "anatolisch",
        name = "Anatolische Küche",
        beschreibung = "Creme, Terrakotta und İznik-Blau mit Kachelmuster",
        dunkel = false,
        lederHell = Color(0xFFFBF6EC), leder = Color(0xFFF6EFE3), lederDunkel = Color(0xFFEDE3D1),
        pergamentHell = Color(0xFFFFFAF2), pergament = Color(0xFFF6EFE3), pergamentRand = Color(0xFFD9C6AD),
        tinte = Color(0xFF3B2A20), tinteHell = Color(0xFF7A5C48),
        gold = Color(0xFF1F4E79), goldHell = Color(0xFF3A6E9E), goldMatt = Color(0xFF7A5C48), goldDunkel = Color(0xFF173B5C),
        siegelrot = Color(0xFFB4472F), kerzenschein = Color(0xFFE9A548),
        schatten = Color.Transparent,
        titelSchrift = Schriftarten.marcellus, kapitelSchrift = Schriftarten.marcellus, buchSchrift = Schriftarten.cormorant,
        deckel = DeckelStil.KACHELN, seite = SeitenStil.FLACH,
        ornamente = false, kerze = false, falz = false, randlinie = false,
        oeffnenText = "AFİYET OLSUN · ÖFFNEN",
        schriftenHinweis = "Marcellus & Cormorant Garamond",
    )

    val KOCHBUCH = Design(
        id = "kochbuch",
        name = "Modernes Kochbuch",
        beschreibung = "Viel Weißraum, klare Schrift, Olivgrün",
        dunkel = false,
        lederHell = Color(0xFFFDFCFA), leder = Color(0xFFFBFAF7), lederDunkel = Color(0xFFFBFAF7),
        pergamentHell = Color(0xFFFFFFFF), pergament = Color(0xFFFBFAF7), pergamentRand = Color(0xFFE5E1D8),
        tinte = Color(0xFF161616), tinteHell = Color(0xFF6B6860),
        gold = Color(0xFF161616), goldHell = Color(0xFF5D6B3A), goldMatt = Color(0xFF6B6860), goldDunkel = Color(0xFF5D6B3A),
        siegelrot = Color(0xFF5D6B3A), kerzenschein = Color(0xFFE9B85B),
        schatten = Color.Transparent,
        titelSchrift = Schriftarten.fraunces, kapitelSchrift = Schriftarten.inter, buchSchrift = Schriftarten.inter,
        deckel = DeckelStil.PAPIER, seite = SeitenStil.FLACH,
        ornamente = false, kerze = false, falz = false, randlinie = false,
        oeffnenText = "ÖFFNEN  →",
        schriftenHinweis = "Fraunces & Inter",
    )

    val KARTEN = Design(
        id = "karten",
        name = "Omas Rezeptkarten",
        beschreibung = "Karteikarten mit Linien und Handschrift",
        dunkel = false,
        lederHell = Color(0xFFD6B78E), leder = Color(0xFFC9A67A), lederDunkel = Color(0xFFB38C5E),
        pergamentHell = Color(0xFFFDFBF4), pergament = Color(0xFFF8F4E8), pergamentRand = Color(0xFFC9D9E8),
        tinte = Color(0xFF2A3D5C), tinteHell = Color(0xFF6B6155),
        gold = Color(0xFF2A3D5C), goldHell = Color(0xFF3F5A85), goldMatt = Color(0xFF4A4238), goldDunkel = Color(0xFF2A3D5C),
        siegelrot = Color(0xFFB4472F), kerzenschein = Color(0xFFF0E6BE),
        schatten = Color.Transparent,
        titelSchrift = Schriftarten.caveat, kapitelSchrift = Schriftarten.kalam, buchSchrift = Schriftarten.kalam,
        deckel = DeckelStil.KRAFT, seite = SeitenStil.KARTE,
        ornamente = false, kerze = false, falz = false, randlinie = false,
        oeffnenText = "Kasten öffnen →",
        schriftenHinweis = "Caveat & Kalam",
    )

    val NACHTGOLD = Design(
        id = "nachtgold",
        name = "Nacht & Gold",
        beschreibung = "Tiefes Waldgrün mit feinen Goldlinien",
        dunkel = true,
        lederHell = Color(0xFF1D3A2F), leder = Color(0xFF14261F), lederDunkel = Color(0xFF0D1813),
        pergamentHell = Color(0xFF17291F), pergament = Color(0xFF12201B), pergamentRand = Color(0xFF3A4A3A),
        tinte = Color(0xFFE9E1CF), tinteHell = Color(0xFF9C9684),
        gold = Color(0xFFC9A85C), goldHell = Color(0xFFE6CC8A), goldMatt = Color(0xFFB7AD97), goldDunkel = Color(0xFFA3843F),
        siegelrot = Color(0xFFC9A85C), kerzenschein = Color(0xFFC9A85C),
        schatten = Color.Transparent,
        titelSchrift = Schriftarten.cormorant, kapitelSchrift = Schriftarten.cormorantKraeftig, buchSchrift = Schriftarten.ebGaramond,
        deckel = DeckelStil.NACHT, seite = SeitenStil.NACHT,
        ornamente = false, kerze = false, falz = false, randlinie = true,
        oeffnenText = "ZUM ÖFFNEN TIPPEN",
        schriftenHinweis = "Cormorant & EB Garamond",
    )

    val WASHI = Design(
        id = "washi", name = "Washi & Tusche",
        beschreibung = "Japanische Stille: Reispapier, Tusche, roter Stempel",
        dunkel = false,
        lederHell = Color(0xFFF8F5ED), leder = Color(0xFFF4F0E6), lederDunkel = Color(0xFFEBE5D6),
        pergamentHell = Color(0xFFFAF8F2), pergament = Color(0xFFF4F0E6), pergamentRand = Color(0xFFD8D0BF),
        tinte = Color(0xFF1D1B18), tinteHell = Color(0xFF7D766A),
        gold = Color(0xFF1D1B18), goldHell = Color(0xFF3A3732), goldMatt = Color(0xFF7D766A), goldDunkel = Color(0xFF1D1B18),
        siegelrot = Color(0xFFC0392B), kerzenschein = Color(0xFFC0392B),
        titelSchrift = Schriftarten.notoSerifDisplay, kapitelSchrift = Schriftarten.notoSerifDisplay, buchSchrift = Schriftarten.inter,
        deckel = DeckelStil.WASHI, seite = SeitenStil.FLACH,
        oeffnenText = "ÖFFNEN", schriftenHinweis = "Noto Serif Display & Inter",
    )

    val LANDHAUS = Design(
        id = "landhaus", name = "Landhaus-Leinen",
        beschreibung = "Leinen, Salbeigrün und Holz, Karten mit Steppnaht",
        dunkel = false,
        lederHell = Color(0xFFF4EFE4), leder = Color(0xFFEFE9DC), lederDunkel = Color(0xFFE4DCCB),
        pergamentHell = Color(0xFFFBF8F1), pergament = Color(0xFFF3EEE2), pergamentRand = Color(0xFFC9BFA6),
        tinte = Color(0xFF3A3A2C), tinteHell = Color(0xFF7B7A62),
        gold = Color(0xFF5F7254), goldHell = Color(0xFF7D9070), goldMatt = Color(0xFF7B7A62), goldDunkel = Color(0xFF5F7254),
        siegelrot = Color(0xFF7D9070), kerzenschein = Color(0xFFE9C98A),
        titelSchrift = Schriftarten.lora, kapitelSchrift = Schriftarten.lora, buchSchrift = Schriftarten.lora,
        deckel = DeckelStil.LEINEN, seite = SeitenStil.LEINEN,
        oeffnenText = "HEREINKOMMEN", schriftenHinweis = "Lora",
    )

    val KREIDE = Design(
        id = "kreide", name = "Kreidetafel",
        beschreibung = "Bistro-Tafel mit Kreideschrift",
        dunkel = true,
        lederHell = Color(0xFF353B37), leder = Color(0xFF2B302D), lederDunkel = Color(0xFF8A6440),
        pergamentHell = Color(0xFF343A36), pergament = Color(0xFF2B302D), pergamentRand = Color(0xFF4A514C),
        tinte = Color(0xFFF2F0E8), tinteHell = Color(0xFFB9BCB2),
        gold = Color(0xFFF2F0E8), goldHell = Color(0xFFF2C14E), goldMatt = Color(0xFFB9BCB2), goldDunkel = Color(0xFFD9D6CC),
        siegelrot = Color(0xFFF2C14E), kerzenschein = Color(0xFFF2C14E),
        titelSchrift = Schriftarten.architects, kapitelSchrift = Schriftarten.architects, buchSchrift = Schriftarten.architects,
        deckel = DeckelStil.TAFEL, seite = SeitenStil.TAFEL,
        oeffnenText = "Tafel aufklappen →", schriftenHinweis = "Architects Daughter",
    )

    val RETRO = Design(
        id = "retro", name = "Siebziger Retro",
        beschreibung = "Senfgelb, Orange und Schokobraun mit Schwung",
        dunkel = false,
        lederHell = Color(0xFFFAF0DC), leder = Color(0xFFF7EAD2), lederDunkel = Color(0xFFEBD9B8),
        pergamentHell = Color(0xFFFFF6E5), pergament = Color(0xFFF7EAD2), pergamentRand = Color(0xFFE2CFA8),
        tinte = Color(0xFF4A2C17), tinteHell = Color(0xFF8A6A4C),
        gold = Color(0xFFB24A1C), goldHell = Color(0xFFE0702A), goldMatt = Color(0xFF8A6A4C), goldDunkel = Color(0xFF4A2C17),
        siegelrot = Color(0xFFE0702A), kerzenschein = Color(0xFFE9B13B),
        titelSchrift = Schriftarten.shrikhand, kapitelSchrift = Schriftarten.nunitoKraeftig, buchSchrift = Schriftarten.nunito,
        deckel = DeckelStil.RETRO, seite = SeitenStil.FLACH,
        oeffnenText = "LOS GEHT'S", schriftenHinweis = "Shrikhand & Nunito",
    )

    val NORDISCH = Design(
        id = "nordisch", name = "Nordisch hell",
        beschreibung = "Birke, Pastellblau und Rosé, viel Licht",
        dunkel = false,
        lederHell = Color(0xFFFAF9F6), leder = Color(0xFFF6F4F0), lederDunkel = Color(0xFFEEEBE5),
        pergamentHell = Color(0xFFFFFFFF), pergament = Color(0xFFF6F4F0), pergamentRand = Color(0xFFE3E6EB),
        tinte = Color(0xFF2D3440), tinteHell = Color(0xFF8C93A0),
        gold = Color(0xFF2D3440), goldHell = Color(0xFF7FA3C6), goldMatt = Color(0xFF8C93A0), goldDunkel = Color(0xFF7FA3C6),
        siegelrot = Color(0xFF7FA3C6), kerzenschein = Color(0xFFF4E4E1),
        titelSchrift = Schriftarten.quicksand, kapitelSchrift = Schriftarten.quicksand, buchSchrift = Schriftarten.nunito,
        deckel = DeckelStil.KREISE, seite = SeitenStil.FLACH,
        oeffnenText = "ÖFFNEN", schriftenHinweis = "Quicksand & Nunito",
    )

    val BASAR = Design(
        id = "basar", name = "Gewürzbasar",
        beschreibung = "Safran, Sumachrot und Pflaumenviolett mit Sternmuster",
        dunkel = true,
        lederHell = Color(0xFF4A2840), leder = Color(0xFF3B1F33), lederDunkel = Color(0xFF2A1524),
        pergamentHell = Color(0xFF44253B), pergament = Color(0xFF3B1F33), pergamentRand = Color(0xFF6A4560),
        tinte = Color(0xFFF6E9D6), tinteHell = Color(0xFFC9AD9A),
        gold = Color(0xFFE3A83A), goldHell = Color(0xFFF0C66A), goldMatt = Color(0xFFC9AD9A), goldDunkel = Color(0xFFB8842A),
        siegelrot = Color(0xFFE9735B), kerzenschein = Color(0xFFE3A83A),
        titelSchrift = Schriftarten.amiri, kapitelSchrift = Schriftarten.amiri, buchSchrift = Schriftarten.inter,
        deckel = DeckelStil.BASAR, seite = SeitenStil.MUSTER,
        oeffnenText = "ZUM ÖFFNEN TIPPEN", schriftenHinweis = "Amiri & Inter",
    )

    val KRAEUTER = Design(
        id = "kraeuter", name = "Kräutergarten",
        beschreibung = "Aquarell in Salbei und Lavendel, elegante Kursive",
        dunkel = false,
        lederHell = Color(0xFFFDFCF8), leder = Color(0xFFFBFAF5), lederDunkel = Color(0xFFF2F1E8),
        pergamentHell = Color(0xFFFFFFFF), pergament = Color(0xFFFBFAF5), pergamentRand = Color(0xFFE3E8DC),
        tinte = Color(0xFF2F3A2C), tinteHell = Color(0xFF7F8B78),
        gold = Color(0xFF3D5735), goldHell = Color(0xFF6F8F5D), goldMatt = Color(0xFF7F8B78), goldDunkel = Color(0xFF4C6B42),
        siegelrot = Color(0xFF6F8F5D), kerzenschein = Color(0xFFE6BE78),
        titelSchrift = Schriftarten.playfairKursiv, kapitelSchrift = Schriftarten.playfair, buchSchrift = Schriftarten.inter,
        deckel = DeckelStil.AQUARELL, seite = SeitenStil.AQUARELL,
        oeffnenText = "Blättern ›", schriftenHinweis = "Playfair Display & Inter",
    )

    val BAUHAUS = Design(
        id = "bauhaus", name = "Bauhaus",
        beschreibung = "Kreis, Quadrat, Dreieck in Rot, Gelb und Blau",
        dunkel = false,
        lederHell = Color(0xFFF5F3ED), leder = Color(0xFFF2EFE8), lederDunkel = Color(0xFFE8E4DB),
        pergamentHell = Color(0xFFFFFFFF), pergament = Color(0xFFF2EFE8), pergamentRand = Color(0xFF111111),
        tinte = Color(0xFF111111), tinteHell = Color(0xFF555555),
        gold = Color(0xFF111111), goldHell = Color(0xFF1F4FA3), goldMatt = Color(0xFF555555), goldDunkel = Color(0xFF111111),
        siegelrot = Color(0xFFD7382B), kerzenschein = Color(0xFFF2B705),
        titelSchrift = Schriftarten.archivoBlack, kapitelSchrift = Schriftarten.spaceGrotesk, buchSchrift = Schriftarten.spaceGrotesk,
        deckel = DeckelStil.BAUHAUS, seite = SeitenStil.FLACH,
        oeffnenText = "FAMILIENKOCHBUCH  →", schriftenHinweis = "Archivo Black & Space Grotesk",
    )

    val ZEITUNG = Design(
        id = "zeitung", name = "Küchenzeitung",
        beschreibung = "Wie eine alte Zeitungsseite mit Spalten und Linien",
        dunkel = false,
        lederHell = Color(0xFFF2EEE4), leder = Color(0xFFEFEADF), lederDunkel = Color(0xFFE2DCCD),
        pergamentHell = Color(0xFFF4F0E6), pergament = Color(0xFFEFEADF), pergamentRand = Color(0xFFBBB5A6),
        tinte = Color(0xFF1B1A17), tinteHell = Color(0xFF5E5A51),
        gold = Color(0xFF1B1A17), goldHell = Color(0xFF3A3833), goldMatt = Color(0xFF5E5A51), goldDunkel = Color(0xFF1B1A17),
        siegelrot = Color(0xFF8B1E1E), kerzenschein = Color(0xFFD9D2C3),
        titelSchrift = Schriftarten.abril, kapitelSchrift = Schriftarten.caslon, buchSchrift = Schriftarten.caslon,
        deckel = DeckelStil.ZEITUNG, seite = SeitenStil.ZEITUNG,
        oeffnenText = "— AUFSCHLAGEN —", schriftenHinweis = "Abril Fatface & Libre Caslon",
    )

    val KUPFER = Design(
        id = "kupfer", name = "Kupferküche",
        beschreibung = "Schiefer und warmes Kupfer, edel und modern",
        dunkel = true,
        lederHell = Color(0xFF2B3035), leder = Color(0xFF23272B), lederDunkel = Color(0xFF1B1E21),
        pergamentHell = Color(0xFF2A2F34), pergament = Color(0xFF23272B), pergamentRand = Color(0xFF3A4046),
        tinte = Color(0xFFECE6DD), tinteHell = Color(0xFF9AA0A4),
        gold = Color(0xFFC47A4A), goldHell = Color(0xFFE7A77B), goldMatt = Color(0xFF9AA0A4), goldDunkel = Color(0xFF8A4F2C),
        siegelrot = Color(0xFFC47A4A), kerzenschein = Color(0xFFC47A4A),
        titelSchrift = Schriftarten.bodoni, kapitelSchrift = Schriftarten.bodoni, buchSchrift = Schriftarten.jost,
        deckel = DeckelStil.KUPFER, seite = SeitenStil.NACHT,
        randlinie = true, glanz = true,
        oeffnenText = "ÖFFNEN", schriftenHinweis = "Bodoni Moda & Jost",
    )

    val KLAR = Design(
        id = "klar", name = "Klar & Groß",
        beschreibung = "Atkinson Hyperlegible: unverwechselbare Buchstaben",
        dunkel = false,
        lederHell = Color(0xFFFFFDF8), leder = Color(0xFFFAF7F0), lederDunkel = Color(0xFFE3DCCF),
        pergamentHell = Color(0xFFFFFDF8), pergament = Color(0xFFFAF7F0), pergamentRand = Color(0xFFE3DCCF),
        tinte = Color(0xFF1F1A14), tinteHell = Color(0xFF5B5247),
        gold = Color(0xFF1F1A14), goldHell = Color(0xFF9B2C1F), goldMatt = Color(0xFF5B5247), goldDunkel = Color(0xFF9B2C1F),
        siegelrot = Color(0xFF9B2C1F), kerzenschein = Color(0xFF9B2C1F),
        titelSchrift = Schriftarten.atkinsonFett, kapitelSchrift = Schriftarten.atkinsonFett, buchSchrift = Schriftarten.atkinson,
        deckel = DeckelStil.PAPIER, seite = SeitenStil.FLACH,
        schriftFaktor = 1.1f,
        oeffnenText = "Öffnen", schriftenHinweis = "Atkinson Hyperlegible Next",
    )

    val BUCHSCHRIFT = Design(
        id = "buchschrift", name = "Ruhige Buchschrift",
        beschreibung = "Source Serif: nach Buch, aber klar",
        dunkel = false,
        lederHell = Color(0xFFFFFFFF), leder = Color(0xFFFFFDF8), lederDunkel = Color(0xFFEBE5DA),
        pergamentHell = Color(0xFFFFFFFF), pergament = Color(0xFFFFFDF8), pergamentRand = Color(0xFFEBE5DA),
        tinte = Color(0xFF22201C), tinteHell = Color(0xFF5E5850),
        gold = Color(0xFF22201C), goldHell = Color(0xFF8A2323), goldMatt = Color(0xFF5E5850), goldDunkel = Color(0xFF8A2323),
        siegelrot = Color(0xFF8A2323), kerzenschein = Color(0xFF8A2323),
        titelSchrift = Schriftarten.sourceSerifFett, kapitelSchrift = Schriftarten.sourceSerifFett, buchSchrift = Schriftarten.sourceSerif,
        deckel = DeckelStil.PAPIER, seite = SeitenStil.FLACH,
        schriftFaktor = 1.1f,
        oeffnenText = "Öffnen", schriftenHinweis = "Source Serif 4",
    )

    val BILDSCHIRMBUCH = Design(
        id = "bildschirmbuch", name = "Bildschirm-Buch",
        beschreibung = "Literata auf glattem Pergament",
        dunkel = false,
        lederHell = Color(0xFFFBF6E8), leder = Color(0xFFF7F0DE), lederDunkel = Color(0xFFE2D6BB),
        pergamentHell = Color(0xFFFBF6E8), pergament = Color(0xFFF7F0DE), pergamentRand = Color(0xFFE2D6BB),
        tinte = Color(0xFF2B2116), tinteHell = Color(0xFF65563F),
        gold = Color(0xFF2B2116), goldHell = Color(0xFF8A2323), goldMatt = Color(0xFF65563F), goldDunkel = Color(0xFF8A2323),
        siegelrot = Color(0xFF8A2323), kerzenschein = Color(0xFF8A2323),
        titelSchrift = Schriftarten.literataFett, kapitelSchrift = Schriftarten.literataFett, buchSchrift = Schriftarten.literata,
        deckel = DeckelStil.PAPIER, seite = SeitenStil.FLACH,
        schriftFaktor = 1.1f,
        oeffnenText = "Öffnen", schriftenHinweis = "Literata",
    )

    val FREUNDLICH = Design(
        id = "freundlich", name = "Leicht & freundlich",
        beschreibung = "Lexend mit viel Luft zwischen den Zeilen",
        dunkel = false,
        lederHell = Color(0xFFFFFFFF), leder = Color(0xFFF8F8F5), lederDunkel = Color(0xFFE2E6E3),
        pergamentHell = Color(0xFFFFFFFF), pergament = Color(0xFFF8F8F5), pergamentRand = Color(0xFFE2E6E3),
        tinte = Color(0xFF1E2A2A), tinteHell = Color(0xFF5A6666),
        gold = Color(0xFF1E2A2A), goldHell = Color(0xFF2F7D6D), goldMatt = Color(0xFF5A6666), goldDunkel = Color(0xFF2F7D6D),
        siegelrot = Color(0xFF2F7D6D), kerzenschein = Color(0xFF2F7D6D),
        titelSchrift = Schriftarten.lexendFett, kapitelSchrift = Schriftarten.lexendFett, buchSchrift = Schriftarten.lexend,
        deckel = DeckelStil.PAPIER, seite = SeitenStil.FLACH,
        schriftFaktor = 1.1f,
        oeffnenText = "Öffnen", schriftenHinweis = "Lexend",
    )

    val KONTRAST = Design(
        id = "kontrast", name = "Maximaler Kontrast",
        beschreibung = "Schwarz auf Weiß, klare Groteskschrift",
        dunkel = false,
        lederHell = Color(0xFFFFFFFF), leder = Color(0xFFFFFFFF), lederDunkel = Color(0xFFD9D9D9),
        pergamentHell = Color(0xFFFFFFFF), pergament = Color(0xFFFFFFFF), pergamentRand = Color(0xFFD9D9D9),
        tinte = Color(0xFF000000), tinteHell = Color(0xFF3D3D3D),
        gold = Color(0xFF000000), goldHell = Color(0xFF000000), goldMatt = Color(0xFF3D3D3D), goldDunkel = Color(0xFF000000),
        siegelrot = Color(0xFF000000), kerzenschein = Color(0xFF000000),
        titelSchrift = Schriftarten.interFett, kapitelSchrift = Schriftarten.interFett, buchSchrift = Schriftarten.interLesbar,
        deckel = DeckelStil.PAPIER, seite = SeitenStil.FLACH,
        schriftFaktor = 1.1f,
        oeffnenText = "Öffnen", schriftenHinweis = "Inter",
    )

    val DUNKELLESBAR = Design(
        id = "dunkellesbar", name = "Dunkel & lesbar",
        beschreibung = "Dunkler Modus für abends, cremeweiße Schrift",
        dunkel = true,
        lederHell = Color(0xFF262724), leder = Color(0xFF1E1F1C), lederDunkel = Color(0xFF161714),
        pergamentHell = Color(0xFF22231F), pergament = Color(0xFF1E1F1C), pergamentRand = Color(0xFF3A3B37),
        tinte = Color(0xFFF2EDE3), tinteHell = Color(0xFFB8B2A6),
        gold = Color(0xFFF2EDE3), goldHell = Color(0xFFE0A84F), goldMatt = Color(0xFFB8B2A6), goldDunkel = Color(0xFFE0A84F),
        siegelrot = Color(0xFFE0A84F), kerzenschein = Color(0xFFE0A84F),
        titelSchrift = Schriftarten.atkinsonFett, kapitelSchrift = Schriftarten.atkinsonFett, buchSchrift = Schriftarten.atkinson,
        deckel = DeckelStil.NACHT, seite = SeitenStil.FLACH,
        schriftFaktor = 1.1f,
        oeffnenText = "Öffnen", schriftenHinweis = "Atkinson Hyperlegible Next",
    )

    val ELEGANTKLAR = Design(
        id = "elegantklar", name = "Elegant & klar",
        beschreibung = "Lora für Überschriften, Source Sans für Text",
        dunkel = false,
        lederHell = Color(0xFFFFFDF9), leder = Color(0xFFFBF8F3), lederDunkel = Color(0xFFE8E1D6),
        pergamentHell = Color(0xFFFFFDF9), pergament = Color(0xFFFBF8F3), pergamentRand = Color(0xFFE8E1D6),
        tinte = Color(0xFF24201B), tinteHell = Color(0xFF635A4F),
        gold = Color(0xFF24201B), goldHell = Color(0xFF7A4B2A), goldMatt = Color(0xFF635A4F), goldDunkel = Color(0xFF7A4B2A),
        siegelrot = Color(0xFF7A4B2A), kerzenschein = Color(0xFF7A4B2A),
        titelSchrift = Schriftarten.loraFett, kapitelSchrift = Schriftarten.loraFett, buchSchrift = Schriftarten.sourceSans,
        deckel = DeckelStil.PAPIER, seite = SeitenStil.FLACH,
        schriftFaktor = 1.1f,
        oeffnenText = "Öffnen", schriftenHinweis = "Lora & Source Sans 3",
    )

    val SERIFEN = Design(
        id = "serifen", name = "Kräftige Serifen",
        beschreibung = "Merriweather, solide und klassisch",
        dunkel = false,
        lederHell = Color(0xFFFFFEFA), leder = Color(0xFFFDFAF4), lederDunkel = Color(0xFFE9E2D6),
        pergamentHell = Color(0xFFFFFEFA), pergament = Color(0xFFFDFAF4), pergamentRand = Color(0xFFE9E2D6),
        tinte = Color(0xFF211C16), tinteHell = Color(0xFF5C544A),
        gold = Color(0xFF211C16), goldHell = Color(0xFF8A2323), goldMatt = Color(0xFF5C544A), goldDunkel = Color(0xFF8A2323),
        siegelrot = Color(0xFF8A2323), kerzenschein = Color(0xFF8A2323),
        titelSchrift = Schriftarten.merriweatherFett, kapitelSchrift = Schriftarten.merriweatherFett, buchSchrift = Schriftarten.merriweather,
        deckel = DeckelStil.PAPIER, seite = SeitenStil.FLACH,
        schriftFaktor = 1.05f,
        oeffnenText = "Öffnen", schriftenHinweis = "Merriweather",
    )

    val GROSSDRUCK = Design(
        id = "grossdruck", name = "Großdruck",
        beschreibung = "Alles deutlich größer, große Knöpfe",
        dunkel = false,
        lederHell = Color(0xFFFFFDF7), leder = Color(0xFFFFFAF0), lederDunkel = Color(0xFFE6DCC8),
        pergamentHell = Color(0xFFFFFDF7), pergament = Color(0xFFFFFAF0), pergamentRand = Color(0xFFE6DCC8),
        tinte = Color(0xFF14110C), tinteHell = Color(0xFF4A4237),
        gold = Color(0xFF14110C), goldHell = Color(0xFF9B2C1F), goldMatt = Color(0xFF4A4237), goldDunkel = Color(0xFF9B2C1F),
        siegelrot = Color(0xFF9B2C1F), kerzenschein = Color(0xFF9B2C1F),
        titelSchrift = Schriftarten.atkinsonFett, kapitelSchrift = Schriftarten.atkinsonFett, buchSchrift = Schriftarten.atkinson,
        deckel = DeckelStil.PAPIER, seite = SeitenStil.FLACH,
        schriftFaktor = 1.35f,
        oeffnenText = "Öffnen", schriftenHinweis = "Atkinson Hyperlegible Next",
    )

    val LEDERLESBAR = Design(
        id = "lederlesbar", name = "Lederbuch, aber lesbar",
        beschreibung = "Leder und Gold bleiben, Schrift und Pergament werden ruhig und klar",
        dunkel = true,
        lederHell = Color(0xFF6E3A21), leder = Color(0xFF4A2414), lederDunkel = Color(0xFF3A1D10),
        pergamentHell = Color(0xFFF9F1DC), pergament = Color(0xFFF6ECD2), pergamentRand = Color(0xFFDCC9A0),
        tinte = Color(0xFF20150C), tinteHell = Color(0xFF5A4530),
        gold = Color(0xFFD4AF37), goldHell = Color(0xFFF7E7A1), goldMatt = Color(0xFFD9BE7A), goldDunkel = Color(0xFF7E5E1C),
        siegelrot = Color(0xFF8A2323), kerzenschein = Color(0xFFFFB35C),
        schatten = Color.Black,
        titelSchrift = Schriftarten.baskervilleFett, kapitelSchrift = Schriftarten.baskervilleFett, buchSchrift = Schriftarten.baskerville,
        deckel = DeckelStil.LEDER, seite = SeitenStil.FLACH,
        ornamente = true, kerze = true, falz = true, randlinie = true,
        schriftFaktor = 1.1f,
        oeffnenText = "Zum Öffnen berühren", schriftenHinweis = "Libre Baskerville",
    )

    /** Besonders gut lesbare Designs (große, klare Schrift, ruhiger Hintergrund). */
    /** Baut ein Design für eine moderne Oberfläche aus wenigen Grundfarben. */
    private fun modern(
        id: String, name: String, beschreibung: String, dunkel: Boolean,
        grund: Color, karte: Color, linie: Color, text: Color, textMatt: Color,
        akzent: Color, aufAkzent: Color, zweitfarbe: Color,
        titel: FontFamily, fett: FontFamily, normal: FontFamily,
        hinweis: String, faktor: Float, oberflaeche: Oberflaeche,
    ) = Design(
        id = id, name = name, beschreibung = beschreibung, dunkel = dunkel,
        lederHell = karte, leder = grund, lederDunkel = grund,
        pergamentHell = karte, pergament = grund, pergamentRand = linie,
        tinte = text, tinteHell = textMatt,
        gold = text, goldHell = akzent, goldMatt = textMatt, goldDunkel = akzent,
        siegelrot = akzent, kerzenschein = akzent,
        titelSchrift = titel, kapitelSchrift = fett, buchSchrift = normal,
        deckel = DeckelStil.PAPIER, seite = SeitenStil.FLACH,
        schriftFaktor = faktor,
        oeffnenText = "Öffnen", schriftenHinweis = hinweis,
        oberflaeche = oberflaeche, aufAkzent = aufAkzent, zweitfarbe = zweitfarbe,
    )

    val KUECHENHELFER = modern(
        id = "kuechenhelfer", name = "1 · Küchenhelfer", beschreibung = "Leiste unten, große Fotokarten, Rechner im Rezept", dunkel = false,
        grund = Color(0xFFFBF8F3), karte = Color(0xFFFFFFFF), linie = Color(0xFFECE6DC),
        text = Color(0xFF26221C), textMatt = Color(0xFF6F6A62),
        akzent = Color(0xFFDB8A1E), aufAkzent = Color(0xFFFFFFFF), zweitfarbe = Color(0xFF26221C),
        titel = Schriftarten.figtreeFett, fett = Schriftarten.figtreeFett, normal = Schriftarten.figtree,
        hinweis = "Figtree", faktor = 1.05f, oberflaeche = Oberflaeche.KUECHENHELFER,
    )
    val KOCHMODUS = modern(
        id = "kochmodus", name = "2 · Kochmodus zuerst", beschreibung = "Riesige Schritte am Herd, Zutaten zum Abhaken", dunkel = true,
        grund = Color(0xFF1E1E1C), karte = Color(0xFF2A2A27), linie = Color(0xFF3A3A36),
        text = Color(0xFFF3F0E6), textMatt = Color(0xFFB3B0A6),
        akzent = Color(0xFFC8E26A), aufAkzent = Color(0xFF1E1E1C), zweitfarbe = Color(0xFFC8E26A),
        titel = Schriftarten.atkinsonFett, fett = Schriftarten.atkinsonFett, normal = Schriftarten.atkinson,
        hinweis = "Atkinson Hyperlegible Next", faktor = 1.1f, oberflaeche = Oberflaeche.KOCHMODUS,
    )
    val MAGAZIN = modern(
        id = "magazin", name = "3 · Familienmagazin", beschreibung = "Rezept des Tages, Reiter oben, ruhige Serifen", dunkel = false,
        grund = Color(0xFFFAF8F3), karte = Color(0xFFFFFFFF), linie = Color(0xFFE3E0D8),
        text = Color(0xFF1F2A24), textMatt = Color(0xFF6E766F),
        akzent = Color(0xFFC4442E), aufAkzent = Color(0xFFFFFFFF), zweitfarbe = Color(0xFF1F3D2E),
        titel = Schriftarten.sourceSerifFett, fett = Schriftarten.interMittelFett, normal = Schriftarten.interMittel,
        hinweis = "Source Serif 4 & Inter", faktor = 1.05f, oberflaeche = Oberflaeche.MAGAZIN,
    )
    val KACHELN = modern(
        id = "kacheln", name = "4 · Kachel-Übersicht", beschreibung = "Startseite aus bunten Kacheln, alles mit einem Tipp", dunkel = false,
        grund = Color(0xFFFFFFFF), karte = Color(0xFFF3F1EC), linie = Color(0xFFECEAE4),
        text = Color(0xFF1B1B1B), textMatt = Color(0xFF66645E),
        akzent = Color(0xFF1B1B1B), aufAkzent = Color(0xFFFFFFFF), zweitfarbe = Color(0xFFDDEFD6),
        titel = Schriftarten.jakartaFett, fett = Schriftarten.jakartaFett, normal = Schriftarten.jakarta,
        hinweis = "Plus Jakarta Sans", faktor = 1.05f, oberflaeche = Oberflaeche.KACHELN,
    )
    val SUCHE = modern(
        id = "suche", name = "5 · Suche zuerst", beschreibung = "Großes Suchfeld, Rezepte nach Zutaten finden", dunkel = false,
        grund = Color(0xFFFFFFFF), karte = Color(0xFFF4F6FA), linie = Color(0xFFE6E8EE),
        text = Color(0xFF0B0B0B), textMatt = Color(0xFF666A72),
        akzent = Color(0xFF2457D6), aufAkzent = Color(0xFFFFFFFF), zweitfarbe = Color(0xFF2457D6),
        titel = Schriftarten.interMittelFett, fett = Schriftarten.interMittelFett, normal = Schriftarten.interMittel,
        hinweis = "Inter", faktor = 1.05f, oberflaeche = Oberflaeche.SUCHE,
    )
    val FAMILIE = modern(
        id = "familie", name = "6 · Familienrezepte", beschreibung = "Rezepte nach Menschen, mit Geschichten und Familienbaum", dunkel = false,
        grund = Color(0xFFF6F1E5), karte = Color(0xFFFFFFFF), linie = Color(0xFFE4DCC8),
        text = Color(0xFF2B2B24), textMatt = Color(0xFF676B61),
        akzent = Color(0xFFC2603A), aufAkzent = Color(0xFFFFFFFF), zweitfarbe = Color(0xFF5F7F55),
        titel = Schriftarten.nunitoFett, fett = Schriftarten.nunitoFett, normal = Schriftarten.nunitoLesbar,
        hinweis = "Nunito", faktor = 1.08f, oberflaeche = Oberflaeche.FAMILIE,
    )
    val REGALE = modern(
        id = "regale", name = "7 · Rezept-Regale", beschreibung = "Fotoregale nach Kategorien, dunkler Grund", dunkel = true,
        grund = Color(0xFF0F1424), karte = Color(0xFF1B2238), linie = Color(0xFF2A3350),
        text = Color(0xFFFFFFFF), textMatt = Color(0xFFB9BFCF),
        akzent = Color(0xFFFF7A59), aufAkzent = Color(0xFF10131F), zweitfarbe = Color(0xFFFF7A59),
        titel = Schriftarten.outfitFett, fett = Schriftarten.outfitFett, normal = Schriftarten.outfit,
        hinweis = "Outfit", faktor = 1.05f, oberflaeche = Oberflaeche.REGALE,
    )
    val LISTE = modern(
        id = "liste", name = "8 · Klare Liste", beschreibung = "Kompakte A–Z-Liste, Schieberegler, Menü an der Seite", dunkel = false,
        grund = Color(0xFFF1F2F4), karte = Color(0xFFFFFFFF), linie = Color(0xFFE4E6EA),
        text = Color(0xFF1D2228), textMatt = Color(0xFF646B75),
        akzent = Color(0xFFE8620F), aufAkzent = Color(0xFFFFFFFF), zweitfarbe = Color(0xFFE8620F),
        titel = Schriftarten.plexFett, fett = Schriftarten.plexFett, normal = Schriftarten.plex,
        hinweis = "IBM Plex Sans", faktor = 1.05f, oberflaeche = Oberflaeche.LISTE,
    )
    val EINHAND = modern(
        id = "einhand", name = "9 · Einhand-Bedienung", beschreibung = "Alle Knöpfe unten im Daumenbereich, sehr große Schrift", dunkel = false,
        grund = Color(0xFFFFFFFF), karte = Color(0xFFE5F0EF), linie = Color(0xFFE1E8E7),
        text = Color(0xFF13201F), textMatt = Color(0xFF56635F),
        akzent = Color(0xFF0F716D), aufAkzent = Color(0xFFFFFFFF), zweitfarbe = Color(0xFFF4C84A),
        titel = Schriftarten.lexendFett, fett = Schriftarten.lexendFett, normal = Schriftarten.lexend,
        hinweis = "Lexend", faktor = 1.15f, oberflaeche = Oberflaeche.EINHAND,
    )
    val SCHWARZGOLD = modern(
        id = "schwarzgold", name = "10 · Schwarz & Gold", beschreibung = "Tiefschwarz, ein goldener Akzent, nur Schrift und Fotos", dunkel = true,
        grund = Color(0xFF0A0A0A), karte = Color(0xFF161616), linie = Color(0xFF262626),
        text = Color(0xFFF5F2EA), textMatt = Color(0xFFA39E92),
        akzent = Color(0xFFD9A84A), aufAkzent = Color(0xFF0A0A0A), zweitfarbe = Color(0xFFD9A84A),
        titel = Schriftarten.dmSansFett, fett = Schriftarten.dmSansFett, normal = Schriftarten.dmSans,
        hinweis = "DM Sans", faktor = 1.05f, oberflaeche = Oberflaeche.SCHWARZGOLD,
    )

    val ZAUBERBUCH = Design(
        id = "zauberbuch", name = "Zauberbuch",
        beschreibung = "Samteinband mit aufschlagendem Zauberbuch, Zauberstab am Kessel, Pergament mit Brandrändern",
        dunkel = true,
        lederHell = Color(0xFF4B2A6E), leder = Color(0xFF2C1747), lederDunkel = Color(0xFF170B28),
        pergamentHell = Color(0xFFF7EED8), pergament = Color(0xFFEEDDB9), pergamentRand = Color(0xFFC9A46A),
        tinte = Color(0xFF2B1D14), tinteHell = Color(0xFF6B5137),
        gold = Color(0xFFD8B25A), goldHell = Color(0xFFF3DC93), goldMatt = Color(0xFFC2A066), goldDunkel = Color(0xFF8A6420),
        siegelrot = Color(0xFF6B2F8A), kerzenschein = Color(0xFFFFB060),
        schatten = Color(0xFF0B0414),
        titelSchrift = Schriftarten.cinzelDecorative, kapitelSchrift = Schriftarten.marcellus, buchSchrift = Schriftarten.literata,
        deckel = DeckelStil.ZAUBER, seite = SeitenStil.ZAUBER,
        ornamente = true, kerze = true, falz = true,
        schriftFaktor = 1.05f,
        oeffnenText = "BUCH ÖFFNEN", schriftenHinweis = "Cinzel Decorative, Marcellus & Literata",
        kessel = true,
    )

    /** Die zehn modernen Oberflächen (eigener Aufbau statt Buch). */
    val oberflaechen: List<Design> = listOf(
        KUECHENHELFER, KOCHMODUS, MAGAZIN, KACHELN, SUCHE, FAMILIE, REGALE, LISTE, EINHAND, SCHWARZGOLD,
    )

    /** Standard für neue Installationen. */
    val STANDARD: Design get() = KUECHENHELFER

    val lesbar: List<Design> = listOf(
        KLAR, BUCHSCHRIFT, BILDSCHIRMBUCH, FREUNDLICH, KONTRAST, DUNKELLESBAR, ELEGANTKLAR, SERIFEN, GROSSDRUCK, LEDERLESBAR,
    )

    val klassisch: List<Design> = listOf(
        LEDERBUCH, ANATOLISCH, KOCHBUCH, KARTEN, NACHTGOLD,
        WASHI, LANDHAUS, KREIDE, RETRO, NORDISCH, BASAR, KRAEUTER, BAUHAUS, ZEITUNG, KUPFER,
    )

    val alle: List<Design> = oberflaechen + listOf(ZAUBERBUCH) + lesbar + klassisch

    fun nachId(id: String?): Design = alle.firstOrNull { it.id == id } ?: STANDARD
}

/** Das gerade aktive Design. Eine Änderung zeichnet die ganze App neu. */
object DesignWahl {
    var aktuell: Design by mutableStateOf(Designs.STANDARD)

    /** Schriftgröße, die der Nutzer gewählt hat (gilt für alle Designs). */
    var schriftGroesse: Float by mutableStateOf(1f)

    /** Gerade in den Einstellungen gewechselt: nach dem Neuzeichnen wieder dort landen. */
    var ausEinstellungen: Boolean = false
}

/** Wählbare Schriftgrößen in den Einstellungen. */
val SCHRIFTGROESSEN: List<Pair<String, Float>> = listOf("Normal" to 1f, "Groß" to 1.2f, "Sehr groß" to 1.4f)

/** Kurzform für das aktive Design. */
val design: Design get() = DesignWahl.aktuell
