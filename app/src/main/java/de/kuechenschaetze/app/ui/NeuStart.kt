package de.kuechenschaetze.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.kuechenschaetze.app.daten.Einstellungen
import de.kuechenschaetze.app.daten.Rezept
import de.kuechenschaetze.app.daten.RezeptMitZutaten
import de.kuechenschaetze.app.daten.haeufigeZutaten
import de.kuechenschaetze.app.daten.initiale
import de.kuechenschaetze.app.daten.rezepteSuchen
import de.kuechenschaetze.app.daten.schritteAus
import kotlinx.coroutines.launch
import java.util.Calendar

// ---------------------------------------------------------------- Hilfen

private fun List<RezeptMitZutaten>.rezepte(): List<Rezept> = map { it.rezept }

private fun alphabetisch(liste: List<Rezept>) = liste.sortedBy { it.titel.lowercase() }

private fun filtern(liste: List<Rezept>, suche: String): List<Rezept> {
    val b = suche.trim()
    if (b.isEmpty()) return liste
    return liste.filter { r -> listOf(r.titel, r.kategorie, r.herkunft).any { it.contains(b, ignoreCase = true) } }
}

private fun kategorien(liste: List<Rezept>): List<String> =
    liste.map { it.kategorie.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }.sortedBy { it.lowercase() }

/** Zuletzt geöffnete Rezepte, die es noch gibt. */
@Composable
private fun zuletzt(liste: List<Rezept>): List<Rezept> {
    val context = LocalContext.current
    val ids = remember(liste) { Einstellungen(context).zuletzt }
    val nachId = liste.associateBy { it.id }
    return ids.mapNotNull { nachId[it] }
}

private fun gruss(): String = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
    in 4..10 -> "Guten Morgen"
    in 11..17 -> "Guten Tag"
    else -> "Guten Abend"
}

/** Kopf einer Startseite: Titel links, Symbole rechts. */
@Composable
private fun StartKopf(
    titel: String,
    navi: Navi,
    baum: Boolean = false,
    groesse: Int = 28,
    suche: Boolean = false,
    plus: Boolean = false,
    mehr: Boolean = false,
    serif: Boolean = false,
) {
    Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        if (baum) {
            SymbolBild(Symbol.BAUM, N.akzent, groesse = 28.dp)
            Spacer(Modifier.width(10.dp))
        }
        Text(titel, style = nt(groesse.sp, fett = true, titel = serif), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (suche) RundKnopf(Symbol.SUCHE, { navi.gehe(Ziele.SUCHE) }, hintergrund = Color.Transparent)
        if (plus) RundKnopf(Symbol.PLUS, { navi.gehe(Ziele.NEU) }, hintergrund = Color.Transparent)
        if (mehr) RundKnopf(Symbol.MEHR, { navi.gehe(Ziele.MEHR) }, hintergrund = Color.Transparent)
    }
}

/** Schwebender Knopf unten rechts. */
@Composable
private fun BoxScope.Schwebeknopf(text: String?, onClick: () -> Unit, hintergrund: Color = N.akzent, farbe: Color = N.aufAkzent) {
    Row(
        Modifier
            .align(Alignment.BottomEnd)
            .navigationBarsPadding()
            .padding(20.dp)
            .height(58.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(hintergrund)
            .clickable(onClick = onClick)
            .padding(horizontal = if (text == null) 17.dp else 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SymbolBild(Symbol.PLUS, farbe, groesse = 24.dp)
        if (text != null) {
            Spacer(Modifier.width(8.dp))
            Text(text, style = nt(17.sp, fett = true, farbe = farbe))
        }
    }
}

/** Rand für Systemleisten, unten etwas Luft. */
private val oben: Modifier
    @Composable get() = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)

// ---------------------------------------------------------------- 1 Küchenhelfer

@Composable
internal fun KuechenhelferStart(alle: List<RezeptMitZutaten>?, navi: Navi) {
    var suche by rememberSaveable { mutableStateOf("") }
    var kategorie by rememberSaveable { mutableStateOf("") }
    val rezepte = alle?.rezepte().orEmpty()
    val treffer = alphabetisch(filtern(rezepte, suche)).filter { kategorie.isEmpty() || it.kategorie.equals(kategorie, true) }
    Box(Modifier.fillMaxSize().then(oben)) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 96.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(span = { GridItemSpan(2) }) {
                Column {
                    StartKopf("Rezeptgold", navi, baum = true)
                    NeuSuchfeld(suche, { suche = it }, "Rezept oder Zutat suchen")
                    val kats = kategorien(rezepte)
                    if (kats.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NeuChip("Alle", kategorie.isEmpty(), { kategorie = "" })
                            kats.forEach { k -> NeuChip(k, kategorie.equals(k, true), { kategorie = k }) }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                }
            }
            if (alle != null && rezepte.isEmpty()) item(span = { GridItemSpan(2) }) { LeerHinweis(navi) }
            if (rezepte.isNotEmpty() && treffer.isEmpty()) item(span = { GridItemSpan(2) }) {
                Text("Nichts gefunden.", style = nt(17.sp, farbe = N.matt))
            }
            items(treffer, key = { it.id }) { r ->
                Column(Modifier.clip(RoundedCornerShape(16.dp)).clickable { navi.oeffne(r.id) }) {
                    Vorschau(r, Modifier.fillMaxWidth().height(128.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(r.titel, style = nt(16.sp, fett = true, zeile = 20.sp), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(kurzinfo(r), style = nt(14.sp, farbe = N.matt), maxLines = 1)
                }
            }
        }
        if (rezepte.isNotEmpty()) Schwebeknopf(null, { navi.gehe(Ziele.NEU) })
    }
}

// ---------------------------------------------------------------- 2 Kochmodus zuerst

@Composable
internal fun KochmodusStart(alle: List<RezeptMitZutaten>?, navi: Navi) {
    var suche by rememberSaveable { mutableStateOf("") }
    val liste = alle.orEmpty().sortedBy { it.rezept.titel.lowercase() }
        .filter { filtern(listOf(it.rezept), suche).isNotEmpty() }
    LazyColumn(Modifier.fillMaxSize().then(oben), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp)) {
        item {
            StartKopf("Was kochst du?", navi, groesse = 30, plus = true, mehr = true)
            NeuSuchfeld(suche, { suche = it }, "Suchen …", rahmen = null, groesse = 19.sp, hoehe = 58.dp)
            Spacer(Modifier.height(10.dp))
        }
        if (alle != null && alle.isEmpty()) item { LeerHinweis(navi) }
        items(liste, key = { it.rezept.id }) { rz ->
            val r = rz.rezept
            val hatSchritte = schritteAus(r.zubereitung).isNotEmpty()
            Row(
                Modifier.fillMaxWidth().clickable { navi.oeffne(r.id) }.padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Vorschau(r, Modifier.size(66.dp), RoundedCornerShape(16.dp))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(r.titel, style = nt(20.sp, fett = true, zeile = 25.sp), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(kurzinfo(r), style = nt(16.sp, farbe = N.matt))
                }
                Spacer(Modifier.width(10.dp))
                RundKnopf(
                    Symbol.FLAMME,
                    { if (hatSchritte) navi.kochen(r.id) else navi.oeffne(r.id) },
                    hintergrund = N.akzent, farbe = N.aufAkzent, groesse = 52.dp,
                )
            }
            NeuLinie()
        }
    }
}

// ---------------------------------------------------------------- 3 Familienmagazin

@Composable
internal fun MagazinStart(alle: List<RezeptMitZutaten>?, navi: Navi) {
    val rezepte = alle?.rezepte().orEmpty()
    val kats = kategorien(rezepte)
    var reiter by rememberSaveable { mutableStateOf("") }
    Seite {
        StartKopf("Rezeptgold", navi, groesse = 32, suche = true, mehr = true, serif = true)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(22.dp)) {
            (listOf("") + kats).forEach { k ->
                val aktiv = reiter == k
                Column(Modifier.clickable { reiter = k }) {
                    Text(if (k.isEmpty()) "Heute" else k, style = nt(17.sp, fett = aktiv, farbe = if (aktiv) N.text else N.matt))
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.width(if (aktiv) 44.dp else 0.dp).height(3.dp).background(N.akzent))
                }
            }
        }
        NeuLinie()
        Spacer(Modifier.height(16.dp))
        if (alle != null && rezepte.isEmpty()) {
            LeerHinweis(navi)
            return@Seite
        }
        if (reiter.isEmpty()) {
            if (rezepte.isNotEmpty()) {
                val tag = (System.currentTimeMillis() / 86_400_000L).toInt()
                val sortiert = rezepte.sortedBy { it.id }
                val heute = sortiert[tag % sortiert.size]
                Column(Modifier.clickable { navi.oeffne(heute.id) }) {
                    Vorschau(heute, Modifier.fillMaxWidth().height(210.dp), RoundedCornerShape(6.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("REZEPT DES TAGES", style = nt(13.sp, fett = true, farbe = N.akzent, abstand = 1.5.sp))
                    Text(heute.titel, style = nt(27.sp, titel = true, zeile = 32.sp))
                    val anriss = heute.notiz.trim().ifBlank { heute.herkunft.trim() }.take(140)
                    if (anriss.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(anriss, style = nt(16.sp, farbe = N.matt, zeile = 23.sp), maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                }
                NeuAbschnitt("Zuletzt hinzugefügt")
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    rezepte.sortedByDescending { it.erstellt }.take(8).forEach { r ->
                        Column(Modifier.width(118.dp).clickable { navi.oeffne(r.id) }) {
                            Vorschau(r, Modifier.fillMaxWidth().height(92.dp), RoundedCornerShape(6.dp), buchstabe = false)
                            Spacer(Modifier.height(5.dp))
                            Text(r.titel, style = nt(14.sp, fett = true, zeile = 18.sp), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                NeuAbschnitt("Alle Rezepte")
                alphabetisch(rezepte).forEach { r -> MagazinZeile(r, navi) }
            }
        } else {
            rezepte.filter { it.kategorie.trim().equals(reiter, true) }.sortedBy { it.titel.lowercase() }.forEach { r ->
                Column(Modifier.fillMaxWidth().clickable { navi.oeffne(r.id) }.padding(bottom = 22.dp)) {
                    Vorschau(r, Modifier.fillMaxWidth().height(170.dp), RoundedCornerShape(6.dp))
                    Spacer(Modifier.height(10.dp))
                    Text(r.titel, style = nt(23.sp, titel = true, zeile = 28.sp))
                    Text(kurzinfo(r), style = nt(15.sp, farbe = N.matt))
                }
            }
        }
    }
}

@Composable
private fun MagazinZeile(r: Rezept, navi: Navi) {
    Row(Modifier.fillMaxWidth().clickable { navi.oeffne(r.id) }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(r.titel, style = nt(19.sp, titel = true, zeile = 24.sp))
            Text(kurzinfo(r, mitKategorie = true), style = nt(14.sp, farbe = N.matt))
        }
        Vorschau(r, Modifier.size(width = 74.dp, height = 56.dp), RoundedCornerShape(4.dp), buchstabe = false)
    }
    NeuLinie()
}

// ---------------------------------------------------------------- 4 Kachel-Übersicht

private val pastell = listOf(
    Color(0xFFFDE7B0), Color(0xFFD6E6F7), Color(0xFFDDEFD6), Color(0xFFF6D4CF), Color(0xFFE9E3F7), Color(0xFFF0EEE9),
)
private val kachelText = Color(0xFF1B1B1B)

@Composable
private fun Kachel(
    farbe: Color,
    titel: String,
    text: String,
    symbol: Symbol,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    unten: Boolean = false,
) {
    Column(
        modifier.clip(RoundedCornerShape(24.dp)).background(farbe).clickable(onClick = onClick).padding(16.dp),
        verticalArrangement = if (unten) Arrangement.SpaceBetween else Arrangement.Top,
    ) {
        SymbolBild(symbol, kachelText, groesse = 24.dp)
        if (!unten) Spacer(Modifier.height(10.dp))
        Column {
            Text(titel, style = nt(19.sp, fett = true, farbe = kachelText, zeile = 23.sp))
            Text(text, style = nt(14.sp, farbe = kachelText.copy(alpha = 0.7f), zeile = 18.sp), maxLines = 2)
        }
    }
}

@Composable
internal fun KachelStart(alle: List<RezeptMitZutaten>?, navi: Navi) {
    val rezepte = alle?.rezepte().orEmpty()
    val letztes = zuletzt(rezepte).firstOrNull() ?: rezepte.maxByOrNull { it.geaendert }
    val kats = kategorien(rezepte)
    Seite {
        Spacer(Modifier.height(16.dp))
        Text(gruss(), style = nt(16.sp, farbe = N.matt))
        Text("Rezeptgold", style = nt(30.sp, fett = true))
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth().height(260.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Kachel(
                pastell[0], "Alle Rezepte", if (rezepte.size == 1) "1 Schatz" else "${rezepte.size} Schätze", Symbol.LISTE,
                Modifier.weight(1f).fillMaxHeight(), { navi.gehe(Ziele.kategorie("")) }, unten = true,
            )
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Kachel(pastell[1], "Foto erfassen", "Rezept abknipsen", Symbol.KAMERA, Modifier.fillMaxWidth().weight(1f), { navi.gehe(Ziele.ERFASSEN) })
                Kachel(pastell[2], "Rechner", "Mengen anpassen", Symbol.RECHNER, Modifier.fillMaxWidth().weight(1f), { navi.gehe(Ziele.RECHNER) })
            }
        }
        Spacer(Modifier.height(12.dp))
        if (letztes != null) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(pastell[3]).clickable { navi.oeffne(letztes.id) }.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Vorschau(letztes, Modifier.size(56.dp), RoundedCornerShape(14.dp), buchstabe = false)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Zuletzt", style = nt(19.sp, fett = true, farbe = kachelText))
                    Text(letztes.titel, style = nt(15.sp, farbe = kachelText.copy(alpha = 0.7f)), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        Row(Modifier.fillMaxWidth().height(130.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Kachel(
                pastell[4], "Kategorien", kats.take(3).joinToString(", ").ifEmpty { "Noch keine" }, Symbol.MEHR,
                Modifier.weight(1f).fillMaxHeight(), { navi.gehe(Ziele.KATEGORIEN) }, unten = true,
            )
            Kachel(pastell[5], "Mehr", "Neu, Teilen, Abgleich", Symbol.MENUE, Modifier.weight(1f).fillMaxHeight(), { navi.gehe(Ziele.MEHR) }, unten = true)
        }
        if (alle != null && rezepte.isEmpty()) LeerHinweis(navi)
    }
}

/** Kachel-Übersicht: alle Kategorien. */
@Composable
internal fun KategorienSeite(alle: List<RezeptMitZutaten>?, navi: Navi) {
    val rezepte = alle?.rezepte().orEmpty()
    val kats = kategorien(rezepte)
    Seite {
        NeuKopf("Kategorien", navi.zurueck)
        Spacer(Modifier.height(8.dp))
        (listOf("") + kats).chunked(2).forEachIndexed { zeile, paar ->
            Row(Modifier.fillMaxWidth().height(110.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                paar.forEachIndexed { i, k ->
                    val anzahl = if (k.isEmpty()) rezepte.size else rezepte.count { it.kategorie.trim().equals(k, true) }
                    Kachel(
                        pastell[(zeile * 2 + i) % pastell.size], k.ifEmpty { "Alle" }, "$anzahl Rezepte", Symbol.LISTE,
                        Modifier.weight(1f).fillMaxHeight(), { navi.gehe(Ziele.kategorie(k)) }, unten = true,
                    )
                }
                if (paar.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

/** Rezepte einer Kategorie als bunte Karten (leer = alle). */
@Composable
internal fun KategorieSeite(kategorie: String, alle: List<RezeptMitZutaten>?, navi: Navi) {
    val liste = alphabetisch(alle?.rezepte().orEmpty().filter { kategorie.isEmpty() || it.kategorie.trim().equals(kategorie, true) })
    Box(Modifier.fillMaxSize().then(oben)) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 96.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(span = { GridItemSpan(2) }) { NeuKopf(kategorie.ifEmpty { "Alle Rezepte" }, navi.zurueck) }
            items(liste.size) { i ->
                val r = liste[i]
                Column(
                    Modifier.clip(RoundedCornerShape(22.dp)).background(pastell[i % 5]).clickable { navi.oeffne(r.id) }.padding(10.dp),
                ) {
                    Vorschau(r, Modifier.fillMaxWidth().height(112.dp), RoundedCornerShape(16.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(r.titel, style = nt(15.sp, fett = true, farbe = kachelText, zeile = 19.sp), maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 4.dp))
                    Text(kurzinfo(r), style = nt(13.sp, farbe = kachelText.copy(alpha = 0.7f)), modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp), maxLines = 1)
                }
            }
        }
        Schwebeknopf(null, { navi.gehe(Ziele.NEU) }, hintergrund = N.text, farbe = N.grund)
    }
}

// ---------------------------------------------------------------- 5 Suche zuerst (auch als Suchseite der anderen Oberflächen)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SuchSeite(alle: List<RezeptMitZutaten>?, navi: Navi, mitKopf: Boolean) {
    var text by rememberSaveable { mutableStateOf("") }
    val gewaehlt = remember { mutableStateListOf<String>() }
    val liste = alle.orEmpty()
    val leer = text.isBlank() && gewaehlt.isEmpty()
    val suchStart = design.oberflaeche == Oberflaeche.SUCHE && !mitKopf
    Seite {
        if (mitKopf) {
            NeuKopf("Suchen", navi.zurueck)
        } else {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
                RundKnopf(Symbol.PLUS, { navi.gehe(Ziele.NEU) }, hintergrund = Color.Transparent)
                RundKnopf(Symbol.MEHR, { navi.gehe(Ziele.MEHR) }, hintergrund = Color.Transparent)
            }
        }
        if (suchStart && leer) {
            Spacer(Modifier.height(36.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                SymbolBild(Symbol.BAUM, N.text, groesse = 32.dp)
                Spacer(Modifier.width(10.dp))
                Text("Rezeptgold", style = nt(30.sp, fett = true))
            }
            Spacer(Modifier.height(28.dp))
        } else {
            Spacer(Modifier.height(8.dp))
        }
        NeuSuchfeld(
            text, { text = it }, "Rezept oder Zutat …",
            hintergrund = N.grund, rahmen = if (gewaehlt.isEmpty() && text.isEmpty()) N.text else N.akzent,
            groesse = 19.sp, hoehe = 60.dp,
        )
        if (gewaehlt.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                gewaehlt.forEach { z ->
                    Row(
                        Modifier.clip(RoundedCornerShape(10.dp)).background(N.akzent.copy(alpha = 0.12f)).clickable { gewaehlt.remove(z) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(z, style = nt(16.sp, fett = true, farbe = N.akzent))
                        Spacer(Modifier.width(6.dp))
                        SymbolBild(Symbol.KREUZ, N.akzent, groesse = 14.dp)
                    }
                }
            }
        }
        val vorschlaege = remember(liste) { haeufigeZutaten(liste) }.filter { it !in gewaehlt }
        if (vorschlaege.isNotEmpty()) {
            Text("Ich habe da …", style = nt(15.sp, fett = true, farbe = N.matt), modifier = Modifier.padding(top = 22.dp, bottom = 10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                vorschlaege.forEach { z ->
                    Box(
                        Modifier.clip(RoundedCornerShape(12.dp)).border(1.dp, N.linie, RoundedCornerShape(12.dp)).clickable { gewaehlt.add(z) }
                            .padding(horizontal = 13.dp, vertical = 9.dp),
                    ) { Text("+ $z", style = nt(16.sp)) }
                }
            }
        }
        if (alle != null && liste.isEmpty()) {
            LeerHinweis(navi)
            return@Seite
        }
        if (leer) {
            val letzte = zuletzt(liste.rezepte()).take(5).ifEmpty { liste.rezepte().sortedByDescending { it.geaendert }.take(5) }
            if (letzte.isNotEmpty()) {
                Text("Zuletzt", style = nt(15.sp, fett = true, farbe = N.matt), modifier = Modifier.padding(top = 24.dp, bottom = 4.dp))
                letzte.forEach { r ->
                    Text(r.titel, style = nt(18.sp), modifier = Modifier.fillMaxWidth().clickable { navi.oeffne(r.id) }.padding(vertical = 12.dp))
                    NeuLinie()
                }
            }
        } else {
            val treffer = rezepteSuchen(liste, text, gewaehlt.toList())
            Text(
                when (treffer.size) { 0 -> "Kein Rezept passt"; 1 -> "1 Rezept passt"; else -> "${treffer.size} Rezepte passen" },
                style = nt(15.sp, fett = true), modifier = Modifier.padding(top = 20.dp, bottom = 6.dp),
            )
            treffer.forEach { t ->
                val r = t.rezept.rezept
                Row(Modifier.fillMaxWidth().clickable { navi.oeffne(r.id) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Vorschau(r, Modifier.size(64.dp), RoundedCornerShape(12.dp), buchstabe = false)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(r.titel, style = nt(18.sp, fett = true, zeile = 22.sp))
                        when {
                            gewaehlt.isEmpty() -> Text(kurzinfo(r, mitKategorie = true), style = nt(15.sp, farbe = N.matt))
                            t.passend >= gewaehlt.size -> Text("Passt zu allem, was du da hast ✓", style = nt(15.sp, farbe = N.akzent))
                            else -> Text("${t.passend} von ${gewaehlt.size} deiner Zutaten", style = nt(15.sp, farbe = N.matt))
                        }
                    }
                }
                NeuLinie()
            }
        }
    }
}

// ---------------------------------------------------------------- 6 Familienrezepte

private fun personen(liste: List<Rezept>): List<Pair<String, List<Rezept>>> =
    liste.filter { it.herkunft.isNotBlank() }
        .groupBy { it.herkunft.trim() }
        .entries.sortedByDescending { it.value.size }
        .map { it.key to alphabetisch(it.value) }

@Composable
internal fun FamilienStart(alle: List<RezeptMitZutaten>?, navi: Navi) {
    val rezepte = alle?.rezepte().orEmpty()
    val leute = personen(rezepte)
    Seite {
        StartKopf("Unsere Küche", navi, baum = true, suche = true, plus = true)
        if (leute.isNotEmpty()) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                leute.forEachIndexed { i, (name, _) ->
                    Column(Modifier.width(72.dp).clickable { navi.gehe(Ziele.person(name)) }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Rundbild(initiale(name), personenFarben[i % personenFarben.size], 62.dp, rand = true)
                        Spacer(Modifier.height(5.dp))
                        Text(name, style = nt(13.sp, fett = true, ausrichtung = TextAlign.Center), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        if (alle != null && rezepte.isEmpty()) LeerHinweis(navi)
        leute.forEach { (name, liste) ->
            NeuAbschnitt("Von $name")
            liste.forEach { r -> FamilienKarte(r, navi) }
        }
        val ohne = alphabetisch(rezepte.filter { it.herkunft.isBlank() })
        if (ohne.isNotEmpty()) {
            NeuAbschnitt(if (leute.isEmpty()) "Unsere Rezepte" else "Weitere Rezepte")
            ohne.forEach { r -> FamilienKarte(r, navi) }
            if (leute.isEmpty()) {
                Text(
                    "Tipp: Trage beim Rezept unter „Herkunft“ ein, von wem es stammt. Dann erscheint hier die ganze Familie.",
                    style = nt(15.sp, farbe = N.matt, zeile = 21.sp), modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun FamilienKarte(r: Rezept, navi: Navi) {
    Row(
        Modifier.fillMaxWidth().padding(bottom = 10.dp).clip(RoundedCornerShape(18.dp)).background(N.karte)
            .clickable { navi.oeffne(r.id) }.padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Vorschau(r, Modifier.size(76.dp), RoundedCornerShape(14.dp), buchstabe = false)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(r.titel, style = nt(18.sp, fett = true, zeile = 22.sp))
            val geschichte = r.notiz.lines().firstOrNull { it.isNotBlank() }?.trim()
            if (geschichte != null) {
                Text("„$geschichte“", style = nt(15.sp, farbe = N.matt, zeile = 20.sp), maxLines = 2, overflow = TextOverflow.Ellipsis)
            } else {
                Text(kurzinfo(r, mitKategorie = true), style = nt(15.sp, farbe = N.matt))
            }
        }
    }
}

/** Familienbaum: wer welche Rezepte weitergegeben hat. */
@Composable
internal fun Familienbaum(alle: List<RezeptMitZutaten>?, navi: Navi, mitZurueck: Boolean) {
    val leute = personen(alle?.rezepte().orEmpty())
    if (mitZurueck) NeuKopf("Familienbaum", navi.zurueck) else Text("Familienbaum", style = nt(30.sp, fett = true), modifier = Modifier.padding(top = 14.dp))
    Text("Wer hat welches Rezept weitergegeben?", style = nt(16.sp, farbe = N.matt), modifier = Modifier.padding(bottom = 18.dp))
    if (leute.isEmpty()) {
        Text(
            "Noch niemand eingetragen. Schreibe beim Rezept unter „Herkunft“, von wem es stammt, zum Beispiel „Oma Ayşe“.",
            style = nt(17.sp, zeile = 24.sp),
        )
        return
    }
    val linie = N.zweit.copy(alpha = 0.5f)
    Column(Modifier.fillMaxWidth().drawBehind { drawLine(linie, Offset(size.width / 2, 0f), Offset(size.width / 2, size.height), 3.dp.toPx()) }) {
        leute.forEachIndexed { i, (name, liste) ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = if (i % 2 == 0) Arrangement.Start else Arrangement.End) {
                Row(
                    Modifier.fillMaxWidth(0.48f).padding(vertical = 8.dp).clip(RoundedCornerShape(18.dp)).background(N.karte)
                        .clickable { navi.gehe(Ziele.person(name)) }.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Rundbild(initiale(name), personenFarben[i % personenFarben.size], 42.dp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(name, style = nt(16.sp, fett = true), maxLines = 2)
                        Text(if (liste.size == 1) "1 Rezept" else "${liste.size} Rezepte", style = nt(13.sp, farbe = N.matt))
                    }
                }
            }
        }
    }
}

@Composable
internal fun PersonSeite(name: String, alle: List<RezeptMitZutaten>?, navi: Navi) {
    val leute = personen(alle?.rezepte().orEmpty())
    val index = leute.indexOfFirst { it.first == name }.coerceAtLeast(0)
    val liste = leute.firstOrNull { it.first == name }?.second.orEmpty()
    Seite {
        NeuKopf("", navi.zurueck)
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Rundbild(initiale(name), personenFarben[index % personenFarben.size], 88.dp, rand = true)
            Spacer(Modifier.height(10.dp))
            Text(name, style = nt(26.sp, fett = true))
            Text(if (liste.size == 1) "1 Rezept" else "${liste.size} Rezepte", style = nt(16.sp, farbe = N.matt))
        }
        Spacer(Modifier.height(18.dp))
        liste.forEach { r -> FamilienKarte(r, navi) }
    }
}

// ---------------------------------------------------------------- 7 Rezept-Regale

@Composable
internal fun RegalStart(alle: List<RezeptMitZutaten>?, navi: Navi) {
    val rezepte = alle?.rezepte().orEmpty()
    val held = zuletzt(rezepte).firstOrNull() ?: rezepte.maxByOrNull { it.erstellt }
    val regale = rezepte.groupBy { it.kategorie.trim().ifBlank { "Weitere" } }.toSortedMap(String.CASE_INSENSITIVE_ORDER)
    Column(Modifier.fillMaxSize().then(oben).verticalScroll(rememberScrollState())) {
        Column(Modifier.padding(horizontal = 20.dp)) {
            StartKopf("Rezeptgold", navi, plus = true)
            if (held != null) {
                Box(Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(20.dp)).clickable { navi.oeffne(held.id) }) {
                    Vorschau(held, Modifier.fillMaxSize(), RoundedCornerShape(20.dp), buchstabe = false)
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f)))))
                    Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                        Text(held.titel, style = nt(24.sp, fett = true, farbe = Color.White), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Weiterlesen · ${kurzinfo(held)}", style = nt(14.sp, farbe = Color.White.copy(alpha = 0.8f)))
                    }
                }
            }
            if (alle != null && rezepte.isEmpty()) LeerHinweis(navi)
        }
        regale.forEach { (name, liste) ->
            Text(name, style = nt(21.sp, fett = true), modifier = Modifier.padding(start = 20.dp, top = 22.dp, bottom = 10.dp))
            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(alphabetisch(liste), key = { it.id }) { r ->
                    Column(Modifier.width(136.dp).clickable { navi.oeffne(r.id) }) {
                        Vorschau(r, Modifier.fillMaxWidth().height(160.dp), RoundedCornerShape(16.dp))
                        Spacer(Modifier.height(7.dp))
                        Text(r.titel, style = nt(15.sp, zeile = 19.sp), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

// ---------------------------------------------------------------- 8 Klare Liste

@Composable
internal fun ListenStart(alle: List<RezeptMitZutaten>?, navi: Navi) {
    val schublade = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var sortierung by rememberSaveable { mutableStateOf("az") }
    var suche by rememberSaveable { mutableStateOf("") }
    var sucheOffen by rememberSaveable { mutableStateOf(false) }
    val rezepte = alle?.rezepte().orEmpty()
    ModalNavigationDrawer(
        drawerState = schublade,
        drawerContent = {
            ModalDrawerSheet(drawerContainerColor = N.karte, drawerShape = RoundedCornerShape(topEnd = 20.dp, bottomEnd = 20.dp)) {
                Column(Modifier.then(oben).padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                        SymbolBild(Symbol.BAUM, N.akzent, groesse = 28.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("Rezeptgold", style = nt(22.sp, fett = true))
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(N.akzent.copy(alpha = 0.1f))
                            .clickable { scope.launch { schublade.close() } }.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SymbolBild(Symbol.LISTE, N.akzent, groesse = 22.dp)
                        Spacer(Modifier.width(14.dp))
                        Text("Rezepte", style = nt(17.sp, fett = true, farbe = N.akzent), modifier = Modifier.weight(1f))
                        Text("${rezepte.size}", style = nt(17.sp, fett = true, farbe = N.akzent))
                    }
                    menuePunkte.forEach { p ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                                scope.launch { schublade.close() }
                                navi.gehe(p.ziel)
                            }.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SymbolBild(p.symbol, N.text, groesse = 22.dp)
                            Spacer(Modifier.width(14.dp))
                            Text(p.titel, style = nt(17.sp))
                        }
                    }
                }
            }
        },
    ) {
        Box(Modifier.fillMaxSize().background(N.grund).then(oben)) {
            val gefiltert = filtern(rezepte, suche)
            val gruppen: List<Pair<String, List<Rezept>>> = when (sortierung) {
                "neu" -> listOf("" to gefiltert.sortedByDescending { it.erstellt })
                "kat" -> gefiltert.groupBy { it.kategorie.trim().ifBlank { "Sonstiges" } }.toSortedMap(String.CASE_INSENSITIVE_ORDER)
                    .map { it.key to alphabetisch(it.value) }
                else -> alphabetisch(gefiltert).groupBy { it.titel.trim().take(1).uppercase().ifBlank { "#" } }.toList()
            }
            LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 100.dp)) {
                item {
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        RundKnopf(Symbol.MENUE, { scope.launch { schublade.open() } }, hintergrund = Color.Transparent)
                        Spacer(Modifier.width(6.dp))
                        Text("Rezepte ", style = nt(26.sp, fett = true))
                        Text("${rezepte.size}", style = nt(26.sp, farbe = N.matt), modifier = Modifier.weight(1f))
                        RundKnopf(Symbol.SUCHE, { sucheOffen = !sucheOffen; if (!sucheOffen) suche = "" }, hintergrund = Color.Transparent)
                    }
                    if (sucheOffen) {
                        NeuSuchfeld(suche, { suche = it }, "In allen Rezepten suchen", form = RoundedCornerShape(10.dp))
                        Spacer(Modifier.height(10.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("az" to "A–Z", "neu" to "Neueste", "kat" to "Kategorie").forEach { (k, t) ->
                            NeuChip(t, sortierung == k, { sortierung = k }, RoundedCornerShape(8.dp))
                        }
                    }
                }
                if (alle != null && rezepte.isEmpty()) item { LeerHinweis(navi) }
                gruppen.forEach { (kopf, liste) ->
                    if (kopf.isNotEmpty()) item {
                        Text(kopf, style = nt(15.sp, fett = true, farbe = N.akzent), modifier = Modifier.padding(top = 18.dp, bottom = 6.dp))
                    } else item { Spacer(Modifier.height(14.dp)) }
                    items(liste, key = { "${kopf}_${it.id}" }) { r ->
                        Row(
                            Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(10.dp)).background(N.karte)
                                .clickable { navi.oeffne(r.id) }.padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(r.titel, style = nt(17.sp, fett = true))
                                val info = listOfNotNull(r.kategorie.trim().ifBlank { null }, r.garzeit.trim().ifBlank { null }, r.herkunft.trim().ifBlank { null })
                                if (info.isNotEmpty()) Text(info.joinToString(" · "), style = nt(14.sp, farbe = N.matt))
                            }
                            SymbolBild(Symbol.WEITER, N.matt, groesse = 16.dp)
                        }
                    }
                }
            }
            Schwebeknopf("Rezept", { navi.gehe(Ziele.NEU) })
        }
    }
}

// ---------------------------------------------------------------- 9 Einhand-Bedienung

@Composable
internal fun EinhandStart(alle: List<RezeptMitZutaten>?, navi: Navi) {
    val rezepte = alle?.rezepte().orEmpty()
    val liste = (zuletzt(rezepte) + alphabetisch(rezepte)).distinctBy { it.id }
    Column(Modifier.fillMaxSize().then(oben).padding(horizontal = 16.dp)) {
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp)) {
            item {
                Spacer(Modifier.height(30.dp))
                Text("Was gibt es\nheute?", style = nt(32.sp, fett = true, zeile = 38.sp))
                Spacer(Modifier.height(18.dp))
            }
            if (alle != null && rezepte.isEmpty()) item { LeerHinweis(navi) }
            items(liste, key = { it.id }) { r ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { navi.oeffne(r.id) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Vorschau(r, Modifier.size(72.dp), RoundedCornerShape(18.dp))
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(r.titel, style = nt(20.sp, fett = true, zeile = 25.sp), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(kurzinfo(r), style = nt(16.sp, farbe = N.matt))
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(
                Triple(Symbol.KAMERA, "Foto", Ziele.ERFASSEN),
                Triple(Symbol.RECHNER, "Rechner", Ziele.RECHNER),
                Triple(Symbol.MEHR, "Mehr", Ziele.MEHR),
            ).forEach { (s, t, z) ->
                GrossKnopf(t, { navi.gehe(z) }, Modifier.weight(1f), symbol = s, hintergrund = N.karte, farbe = N.akzent, hoehe = 60.dp, form = RoundedCornerShape(20.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        GrossKnopf(
            "Rezept suchen …", { navi.gehe(Ziele.SUCHE) }, Modifier.fillMaxWidth(), symbol = Symbol.SUCHE,
            hoehe = 64.dp, form = RoundedCornerShape(22.dp),
        )
        Spacer(Modifier.height(12.dp))
    }
}

// ---------------------------------------------------------------- 10 Schwarz & Gold

@Composable
internal fun SchwarzGoldStart(alle: List<RezeptMitZutaten>?, navi: Navi) {
    val rezepte = alle?.rezepte().orEmpty()
    val held = zuletzt(rezepte).firstOrNull()
    LazyColumn(Modifier.fillMaxSize().then(oben), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Rezept", style = nt(28.sp, fett = true))
                Text("gold", style = nt(28.sp, fett = true, farbe = N.akzent), modifier = Modifier.weight(1f))
                RundKnopf(Symbol.SUCHE, { navi.gehe(Ziele.SUCHE) }, hintergrund = Color.Transparent)
                RundKnopf(Symbol.PLUS, { navi.gehe(Ziele.NEU) }, hintergrund = Color.Transparent)
            }
            if (held != null) {
                Text("ZULETZT GEÖFFNET", style = nt(13.sp, fett = true, farbe = N.matt, abstand = 1.5.sp), modifier = Modifier.padding(bottom = 10.dp))
                Box(Modifier.fillMaxWidth().aspectRatio(1.8f).clip(RoundedCornerShape(20.dp)).clickable { navi.oeffne(held.id) }) {
                    Vorschau(held, Modifier.fillMaxSize(), RoundedCornerShape(20.dp), buchstabe = false)
                    Text(
                        held.titel,
                        style = nt(16.sp, fett = true, farbe = Color.White),
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.align(Alignment.BottomStart).padding(14.dp).clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.6f)).padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
                Spacer(Modifier.height(22.dp))
            }
            Text("ALLE REZEPTE", style = nt(13.sp, fett = true, farbe = N.matt, abstand = 1.5.sp), modifier = Modifier.padding(bottom = 4.dp))
        }
        if (alle != null && rezepte.isEmpty()) item { LeerHinweis(navi) }
        items(alphabetisch(rezepte), key = { it.id }) { r ->
            Row(Modifier.fillMaxWidth().clickable { navi.oeffne(r.id) }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Vorschau(r, Modifier.size(54.dp), CircleShape, buchstabe = false)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(r.titel, style = nt(18.sp, fett = true))
                    Text(kurzinfo(r, mitKategorie = true), style = nt(14.sp, farbe = N.matt))
                }
            }
            NeuLinie()
        }
    }
}
