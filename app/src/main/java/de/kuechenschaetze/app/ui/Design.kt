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
    WASHI, LEINEN, TAFEL, RETRO, KREISE, BASAR, AQUARELL, BAUHAUS, ZEITUNG, KUPFER,
}

/** Wie eine Buchseite gezeichnet wird. */
enum class SeitenStil { PERGAMENT, FLACH, KARTE, NACHT, LEINEN, TAFEL, MUSTER, AQUARELL, ZEITUNG }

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

    val alle: List<Design> = listOf(
        LEDERBUCH, ANATOLISCH, KOCHBUCH, KARTEN, NACHTGOLD,
        WASHI, LANDHAUS, KREIDE, RETRO, NORDISCH, BASAR, KRAEUTER, BAUHAUS, ZEITUNG, KUPFER,
    )

    fun nachId(id: String?): Design = alle.firstOrNull { it.id == id } ?: LEDERBUCH
}

/** Das gerade aktive Design. Eine Änderung zeichnet die ganze App neu. */
object DesignWahl {
    var aktuell: Design by mutableStateOf(Designs.LEDERBUCH)
}

/** Kurzform für das aktive Design. */
val design: Design get() = DesignWahl.aktuell
