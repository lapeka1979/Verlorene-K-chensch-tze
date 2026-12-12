package de.kuechenschaetze.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.kuechenschaetze.app.daten.BildSpeicher
import de.kuechenschaetze.app.daten.Rezept
import kotlin.math.abs

/*
 * Gemeinsame Bausteine der zehn modernen Oberflächen.
 * Farben und Schriften kommen aus dem aktiven Design (siehe Designs.modern in Design.kt).
 */

/** Farben und Schriften der aktiven modernen Oberfläche. */
internal object N {
    val grund: Color get() = design.pergament
    val karte: Color get() = design.pergamentHell
    val linie: Color get() = design.pergamentRand
    val text: Color get() = design.tinte
    val matt: Color get() = design.tinteHell
    val akzent: Color get() = design.siegelrot
    val aufAkzent: Color get() = design.aufAkzent
    val zweit: Color get() = design.zweitfarbe
    val titel: FontFamily get() = design.titelSchrift
    val fett: FontFamily get() = design.kapitelSchrift
    val normal: FontFamily get() = design.buchSchrift
}

/** Textstil der modernen Oberflächen. */
internal fun nt(
    groesse: TextUnit,
    fett: Boolean = false,
    farbe: Color = N.text,
    titel: Boolean = false,
    zeile: TextUnit = TextUnit.Unspecified,
    ausrichtung: TextAlign = TextAlign.Start,
    abstand: TextUnit = TextUnit.Unspecified,
) = TextStyle(
    color = farbe,
    fontFamily = if (titel) N.titel else if (fett) N.fett else N.normal,
    fontWeight = if (fett || titel) FontWeight.Bold else FontWeight.Normal,
    fontSize = groesse,
    lineHeight = zeile,
    textAlign = ausrichtung,
    letterSpacing = abstand,
)

/** Kurze Angabe unter einem Rezepttitel: „45 Min. · 4 Pers.“ */
internal fun kurzinfo(r: Rezept, mitKategorie: Boolean = false): String = listOfNotNull(
    if (mitKategorie) r.kategorie.trim().ifBlank { null } else null,
    r.garzeit.trim().ifBlank { null },
    if (r.portionen > 0) "${r.portionen} Pers." else null,
).joinToString(" · ")

private val speisenFarben = listOf(
    Color(0xFFF0C56A) to Color(0xFFD48A2C),
    Color(0xFFEFD49A) to Color(0xFFC79A52),
    Color(0xFFE47A4F) to Color(0xFFB4472F),
    Color(0xFFA76A8C) to Color(0xFF5B2F4A),
    Color(0xFF93A86B) to Color(0xFF56693A),
    Color(0xFFC9A25A) to Color(0xFF7D6A2E),
    Color(0xFFE59C7A) to Color(0xFFA9533A),
    Color(0xFF8FB3C2) to Color(0xFF3F6C80),
)

/** Titelbild eines Rezepts. Ohne Foto: warmer Farbverlauf mit dem Anfangsbuchstaben. */
@Composable
internal fun Vorschau(r: Rezept, modifier: Modifier = Modifier, form: Shape = RoundedCornerShape(16.dp), buchstabe: Boolean = true) {
    val context = LocalContext.current
    val bilder = remember(context) { BildSpeicher(context) }
    val foto = remember(r.uid, r.geaendert) { bilder.bilder(r.uid).firstOrNull() }
    Box(modifier.clip(form)) {
        if (foto != null) {
            Foto(foto, Modifier.fillMaxSize(), maxKante = 700)
        } else {
            val (hell, dunkel) = speisenFarben[abs(r.titel.hashCode()) % speisenFarben.size]
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(hell, dunkel))),
                contentAlignment = Alignment.Center,
            ) {
                if (buchstabe) {
                    Text(
                        r.titel.trim().take(1).uppercase(),
                        style = TextStyle(color = Color.White.copy(alpha = 0.55f), fontFamily = N.fett, fontWeight = FontWeight.Bold, fontSize = 34.sp),
                    )
                }
            }
        }
    }
}

/** Personenbild mit Anfangsbuchstaben. */
@Composable
internal fun Rundbild(text: String, farbe: Color, groesse: Dp = 56.dp, rand: Boolean = false) {
    Box(
        Modifier
            .size(groesse)
            .then(if (rand) Modifier.border(2.dp, farbe, CircleShape).padding(3.dp) else Modifier)
            .clip(CircleShape)
            .background(farbe),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = nt((groesse.value * 0.38f).sp, fett = true, farbe = Color.White))
    }
}

internal val personenFarben = listOf(
    Color(0xFFC8673F), Color(0xFFDDA33B), Color(0xFF8E6BA8), Color(0xFF5F7F55), Color(0xFF3F7A8C), Color(0xFFB0545E),
)

/** Einzeiliges Suchfeld. */
@Composable
internal fun NeuSuchfeld(
    wert: String,
    onWert: (String) -> Unit,
    platzhalter: String,
    modifier: Modifier = Modifier,
    hintergrund: Color = N.karte,
    rahmen: Color? = N.linie,
    form: Shape = RoundedCornerShape(16.dp),
    groesse: TextUnit = 17.sp,
    hoehe: Dp = 54.dp,
) {
    Row(
        modifier
            .fillMaxWidth()
            .height(hoehe)
            .clip(form)
            .background(hintergrund)
            .then(if (rahmen != null) Modifier.border(1.5.dp, rahmen, form) else Modifier)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SymbolBild(Symbol.SUCHE, N.matt, groesse = 20.dp)
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (wert.isEmpty()) Text(platzhalter, style = nt(groesse, farbe = N.matt), maxLines = 1)
            BasicTextField(
                value = wert,
                onValueChange = onWert,
                singleLine = true,
                textStyle = nt(groesse),
                cursorBrush = SolidColor(N.akzent),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Search),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (wert.isNotEmpty()) {
            Box(Modifier.size(32.dp).clip(CircleShape).clickable { onWert("") }, contentAlignment = Alignment.Center) {
                SymbolBild(Symbol.KREUZ, N.matt, groesse = 18.dp)
            }
        }
    }
}

/** Kleiner Auswahlknopf (Kategorie, Sortierung, Zutat). */
@Composable
internal fun NeuChip(text: String, gewaehlt: Boolean, onClick: () -> Unit, form: Shape = RoundedCornerShape(50)) {
    Box(
        Modifier
            .clip(form)
            .background(if (gewaehlt) N.text else N.karte)
            .border(1.dp, if (gewaehlt) N.text else N.linie, form)
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 9.dp),
    ) {
        Text(text, style = nt(15.sp, fett = gewaehlt, farbe = if (gewaehlt) N.grund else N.text), maxLines = 1)
    }
}

/** Runder Symbolknopf. */
@Composable
internal fun RundKnopf(
    symbol: Symbol,
    onClick: () -> Unit,
    hintergrund: Color = N.karte,
    farbe: Color = N.text,
    groesse: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier.size(groesse).clip(CircleShape).background(hintergrund).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { SymbolBild(symbol, farbe, groesse = groesse * 0.5f) }
}

/** Großer Knopf (Hauptaktion). */
@Composable
internal fun GrossKnopf(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    symbol: Symbol? = null,
    hintergrund: Color = N.akzent,
    farbe: Color = N.aufAkzent,
    hoehe: Dp = 58.dp,
    form: Shape = RoundedCornerShape(18.dp),
) {
    Row(
        modifier.height(hoehe).clip(form).background(hintergrund).clickable(onClick = onClick).padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (symbol != null) {
            SymbolBild(symbol, farbe, groesse = 22.dp)
            Spacer(Modifier.width(10.dp))
        }
        Text(text, style = nt(18.sp, fett = true, farbe = farbe), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Umrandeter Knopf mit Symbol (Nebenaktionen). */
@Composable
internal fun NebenKnopf(symbol: Symbol, text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val form = RoundedCornerShape(14.dp)
    Row(
        modifier.clip(form).border(1.dp, N.linie, form).background(N.karte).clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SymbolBild(symbol, N.text, groesse = 19.dp)
        Spacer(Modifier.width(8.dp))
        Text(text, style = nt(15.sp, fett = true))
    }
}

/** Eintrag der Leiste unten. */
internal class LeistenEintrag(val symbol: Symbol, val text: String, val aktiv: Boolean, val onClick: () -> Unit)

/** Navigationsleiste unten. */
@Composable
internal fun Leiste(eintraege: List<LeistenEintrag>, hintergrund: Color = N.karte) {
    val linie = N.linie
    Row(
        Modifier
            .fillMaxWidth()
            .background(hintergrund)
            .drawBehind { drawLine(linie, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx()) }
            .navigationBarsPadding()
            .padding(vertical = 8.dp),
    ) {
        eintraege.forEach { e ->
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable(onClick = e.onClick).padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val farbe = if (e.aktiv) N.akzent else N.matt
                SymbolBild(e.symbol, farbe, groesse = 24.dp)
                Spacer(Modifier.height(3.dp))
                Text(e.text, style = nt(12.sp, fett = e.aktiv, farbe = farbe), maxLines = 1)
            }
        }
    }
}

/** Kopfzeile mit Zurück-Pfeil und Titel. */
@Composable
internal fun NeuKopf(titel: String, onZurueck: () -> Unit, rechts: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onZurueck), contentAlignment = Alignment.Center) {
            SymbolBild(Symbol.ZURUECK, N.text, groesse = 26.dp)
        }
        Spacer(Modifier.width(4.dp))
        Text(titel, style = nt(26.sp, fett = true, titel = design.oberflaeche == Oberflaeche.MAGAZIN), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        rechts()
    }
}

/** Hinweis, wenn noch keine Rezepte da sind. */
@Composable
internal fun LeerHinweis(navi: Navi) {
    Column(Modifier.fillMaxWidth().padding(vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        SymbolBild(Symbol.BAUM, N.akzent, groesse = 56.dp)
        Spacer(Modifier.height(14.dp))
        Text("Noch kein Rezept da", style = nt(22.sp, fett = true, ausrichtung = TextAlign.Center))
        Spacer(Modifier.height(6.dp))
        Text(
            "Lege dein erstes Familienrezept an oder fotografiere eine Rezeptseite ab.",
            style = nt(16.sp, farbe = N.matt, ausrichtung = TextAlign.Center, zeile = 22.sp),
        )
        Spacer(Modifier.height(20.dp))
        GrossKnopf("Neues Rezept", { navi.gehe(Ziele.NEU) }, Modifier.fillMaxWidth(), symbol = Symbol.PLUS)
        Spacer(Modifier.height(10.dp))
        GrossKnopf(
            "Aus Foto oder Text", { navi.gehe(Ziele.ERFASSEN) }, Modifier.fillMaxWidth(), symbol = Symbol.KAMERA,
            hintergrund = N.karte, farbe = N.text,
        )
    }
}

/** Abschnittsüberschrift. */
@Composable
internal fun NeuAbschnitt(text: String, modifier: Modifier = Modifier) {
    val magazin = design.oberflaeche == Oberflaeche.MAGAZIN
    Text(text, style = nt(if (magazin) 21.sp else 20.sp, fett = true, titel = magazin), modifier = modifier.padding(top = 22.dp, bottom = 10.dp))
}

/** Feine Trennlinie. */
@Composable
internal fun NeuLinie(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(N.linie))
}
