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
enum class DeckelStil { LEDER, KACHELN, PAPIER, KRAFT, NACHT }

/** Wie eine Buchseite gezeichnet wird. */
enum class SeitenStil { PERGAMENT, FLACH, KARTE, NACHT }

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
    val schatten: Color,
    // Schriften
    val titelSchrift: FontFamily,
    val kapitelSchrift: FontFamily,
    val buchSchrift: FontFamily,
    // Ausstattung
    val deckel: DeckelStil,
    val seite: SeitenStil,
    /** Goldrahmen mit Eckschnörkeln und verschnörkelte Trennlinien. */
    val ornamente: Boolean,
    /** Aufsteigende Funken und flackerndes Kerzenlicht. */
    val kerze: Boolean,
    /** Schattiger Buchfalz links. */
    val falz: Boolean,
    /** Feine Randlinie auf der Seite. */
    val randlinie: Boolean,
    /** Kurzer Hinweis, der auf dem Einband zum Öffnen einlädt. */
    val oeffnenText: String,
    val schriftenHinweis: String,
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

    val alle: List<Design> = listOf(LEDERBUCH, ANATOLISCH, KOCHBUCH, KARTEN, NACHTGOLD)

    fun nachId(id: String?): Design = alle.firstOrNull { it.id == id } ?: LEDERBUCH
}

/** Das gerade aktive Design. Eine Änderung zeichnet die ganze App neu. */
object DesignWahl {
    var aktuell: Design by mutableStateOf(Designs.LEDERBUCH)
}

/** Kurzform für das aktive Design. */
val design: Design get() = DesignWahl.aktuell
