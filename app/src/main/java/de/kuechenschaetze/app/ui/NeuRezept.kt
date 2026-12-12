package de.kuechenschaetze.app.ui

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.kuechenschaetze.app.daten.BildSpeicher
import de.kuechenschaetze.app.daten.Buchdienste
import de.kuechenschaetze.app.daten.Edition
import de.kuechenschaetze.app.daten.Einstellungen
import de.kuechenschaetze.app.daten.KuechenDatenbank
import de.kuechenschaetze.app.daten.Sortierung
import de.kuechenschaetze.app.daten.Umgerechnet
import de.kuechenschaetze.app.daten.Zutat
import de.kuechenschaetze.app.daten.faktorPersonen
import de.kuechenschaetze.app.daten.garangabe
import de.kuechenschaetze.app.daten.initiale
import de.kuechenschaetze.app.daten.mengeSchreiben
import de.kuechenschaetze.app.daten.minutenImText
import de.kuechenschaetze.app.daten.schritteAus
import de.kuechenschaetze.app.daten.umrechnen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun mengeText(u: Umgerechnet): String =
    listOfNotNull(u.menge?.let { mengeSchreiben(it) }, u.einheit.trim().ifBlank { null }).joinToString(" ")

// ---------------------------------------------------------------- Rezeptseite

/** Rezeptseite der modernen Oberflächen: Portionen, Zutaten zum Abhaken, Zubereitung, Kochmodus. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NeuRezeptSeite(o: Oberflaeche, id: Long, navi: Navi) {
    val context = LocalContext.current
    val dao = remember(context) { KuechenDatenbank.get(context).rezepte() }
    val bilder = remember(context) { BildSpeicher(context) }
    val dienste = remember(context) { Buchdienste(context) }
    val einstellungen = remember(context) { Einstellungen(context) }
    val daten by remember(id) { dao.beobachteRezept(id) }.collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    val pdfSpeichern = rememberPdfSpeichern()
    var dialog by remember { mutableStateOf<String?>(null) }
    var anzahl by rememberSaveable(id) { mutableIntStateOf(0) }
    val abgehakt = remember(id) { mutableStateListOf<Long>() }
    LaunchedEffect(id) { einstellungen.gesehen(id) }

    val d = daten ?: run {
        Box(Modifier.fillMaxSize().background(N.grund))
        return
    }
    val r = d.rezept
    val grund = r.portionen.coerceAtLeast(1)
    val personen = if (anzahl > 0) anzahl else grund
    val zeilen = remember(d, personen) {
        umrechnen(d.zutaten, faktorPersonen(grund, personen), einstellungen.eierModus, Sortierung.REZEPT)
    }
    val schritte = schritteAus(r.zubereitung)
    val fotos = remember(r.uid, r.geaendert) { bilder.bilder(r.uid) }
    val originale = remember(r.uid, r.geaendert) { bilder.originale(r.uid) }
    val mitHeld = o == Oberflaeche.KUECHENHELFER || o == Oberflaeche.REGALE || o == Oberflaeche.EINHAND
    val abhaken = o == Oberflaeche.KOCHMODUS || o == Oberflaeche.LISTE
    val einhand = o == Oberflaeche.EINHAND
    val magazin = o == Oberflaeche.MAGAZIN

    Box(Modifier.fillMaxSize().background(N.grund)) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .then(if (mitHeld) Modifier else Modifier.windowInsetsPadding(WindowInsets.safeDrawing))
                .padding(bottom = if (einhand) 110.dp else 32.dp),
        ) {
            // --- Kopf
            if (mitHeld) {
                Box(Modifier.fillMaxWidth().height(if (o == Oberflaeche.REGALE) 320.dp else 270.dp)) {
                    Vorschau(r, Modifier.fillMaxSize(), RoundedCornerShape(0.dp))
                    if (o == Oberflaeche.REGALE) {
                        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, N.grund), startY = 300f)))
                        Column(Modifier.align(Alignment.BottomStart).padding(20.dp)) {
                            Text(r.titel, style = nt(32.sp, fett = true, zeile = 36.sp))
                            Text(kurzinfo(r, mitKategorie = true), style = nt(15.sp, farbe = N.matt))
                        }
                    }
                    if (!einhand) {
                        RundKnopf(
                            Symbol.ZURUECK, navi.zurueck, hintergrund = Color.White.copy(alpha = 0.92f), farbe = Color(0xFF222222),
                            modifier = Modifier.statusBarsPadding().padding(14.dp),
                        )
                    }
                }
            } else {
                Row(
                    Modifier.padding(horizontal = 12.dp, vertical = 4.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = navi.zurueck)
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SymbolBild(Symbol.ZURUECK, N.akzent, groesse = 18.dp)
                    Text(r.kategorie.trim().ifBlank { "Rezepte" }, style = nt(16.sp, fett = true, farbe = N.akzent))
                }
            }

            Column(Modifier.padding(horizontal = 20.dp)) {
                if (o != Oberflaeche.REGALE) {
                    Spacer(Modifier.height(if (mitHeld) 18.dp else 4.dp))
                    Text(r.titel, style = nt(if (magazin) 32.sp else 30.sp, fett = true, titel = magazin, zeile = if (magazin) 37.sp else 35.sp))
                    val info = kurzinfo(r, mitKategorie = mitHeld)
                    val von = r.herkunft.trim()
                    if (o == Oberflaeche.FAMILIE && von.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Rundbild(initiale(von), personenFarben[0], 30.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(listOf(von, info).filter { it.isNotEmpty() }.joinToString(" · "), style = nt(16.sp, farbe = N.matt))
                        }
                    } else {
                        val zeile = listOf(info, if (von.isNotEmpty()) "von $von" else "").filter { it.isNotEmpty() }.joinToString(" · ")
                        if (zeile.isNotEmpty()) Text(zeile, style = nt(16.sp, farbe = N.matt), modifier = Modifier.padding(top = 4.dp))
                    }
                }
                if (r.istOriginal) {
                    Text("Originalrezept · geschützt", style = nt(13.sp, fett = true, farbe = N.akzent), modifier = Modifier.padding(top = 6.dp))
                }
                if (o == Oberflaeche.FAMILIE && r.notiz.isNotBlank()) {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "„${r.notiz.trim()}“",
                        style = nt(17.sp, farbe = N.text, zeile = 25.sp),
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(N.linie.copy(alpha = 0.6f)).padding(16.dp),
                    )
                }
                if (magazin) {
                    Spacer(Modifier.height(14.dp))
                    NeuLinie()
                    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                        listOf(
                            r.garzeit.trim().ifBlank { "–" } to "Zeit",
                            "$grund" to "Portionen",
                            r.temperatur.trim().ifBlank { "–" } to "Temperatur",
                        ).forEach { (wert, name) ->
                            Column(Modifier.weight(1f)) {
                                Text(wert, style = nt(17.sp, titel = true), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(name, style = nt(13.sp, farbe = N.matt))
                            }
                        }
                    }
                    NeuLinie()
                }

                // --- Fotos (ohne großes Titelbild oder wenn es mehrere gibt)
                if (fotos.isNotEmpty() && (!mitHeld || fotos.size > 1)) {
                    Spacer(Modifier.height(16.dp))
                    FotoLeiste(fotos)
                }

                // --- Portionen
                Spacer(Modifier.height(18.dp))
                when (o) {
                    Oberflaeche.LISTE -> {
                        val hoechstens = maxOf(24, grund * 4)
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(N.karte).padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Menge", style = nt(17.sp, fett = true), modifier = Modifier.weight(1f))
                                Text("$personen Portionen", style = nt(17.sp, fett = true, farbe = N.akzent))
                            }
                            Slider(
                                value = personen.toFloat(),
                                onValueChange = { anzahl = it.toInt().coerceIn(1, hoechstens) },
                                valueRange = 1f..hoechstens.toFloat(),
                                steps = (hoechstens - 2).coerceAtLeast(0),
                                colors = SliderDefaults.colors(
                                    thumbColor = N.akzent, activeTrackColor = N.akzent, inactiveTrackColor = N.linie,
                                    activeTickColor = Color.Transparent, inactiveTickColor = Color.Transparent,
                                ),
                            )
                            Row {
                                Text("1", style = nt(13.sp, farbe = N.matt), modifier = Modifier.weight(1f))
                                Text("Original: $grund", style = nt(13.sp, farbe = N.matt), modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                                Text("$hoechstens", style = nt(13.sp, farbe = N.matt, ausrichtung = TextAlign.End), modifier = Modifier.weight(1f))
                            }
                        }
                    }
                    else -> {
                        val gold = o == Oberflaeche.SCHWARZGOLD
                        val form = RoundedCornerShape(if (gold) 16.dp else 18.dp)
                        Row(
                            Modifier.fillMaxWidth().clip(form)
                                .then(if (gold) Modifier.border(1.dp, N.linie, form) else Modifier.background(N.karte))
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(if (gold) "Für" else "Portionen", style = nt(17.sp, fett = !gold), modifier = Modifier.weight(1f))
                            RundKnopf(
                                Symbol.MINUS, { anzahl = (personen - 1).coerceAtLeast(1) },
                                hintergrund = if (gold) Color.Transparent else N.linie, farbe = if (gold) N.akzent else N.text, groesse = 42.dp,
                            )
                            Text(
                                if (gold) "$personen Pers." else "$personen",
                                style = nt(20.sp, fett = true, ausrichtung = TextAlign.Center),
                                modifier = Modifier.width(if (gold) 96.dp else 52.dp),
                            )
                            RundKnopf(
                                Symbol.PLUS, { anzahl = personen + 1 },
                                hintergrund = if (gold) Color.Transparent else N.akzent, farbe = if (gold) N.akzent else N.aufAkzent, groesse = 42.dp,
                            )
                        }
                    }
                }
                if (personen != grund) {
                    Text(
                        "Umgerechnet von $grund auf $personen · Original antippen zum Zurücksetzen",
                        style = nt(13.sp, farbe = N.matt),
                        modifier = Modifier.padding(top = 6.dp).clickable { anzahl = 0 },
                    )
                }

                // --- Zutaten
                NeuAbschnitt("Zutaten")
                if (zeilen.isEmpty()) Text("Keine Zutaten eingetragen.", style = nt(16.sp, farbe = N.matt))
                if (abhaken && zeilen.isNotEmpty()) {
                    Text("Antippen zum Abhaken", style = nt(14.sp, farbe = N.matt), modifier = Modifier.padding(bottom = 6.dp))
                }
                zeilen.forEach { u -> ZutatZeileNeu(u, abgehakt, kaestchen = abhaken, goldMenge = o == Oberflaeche.SCHWARZGOLD) }
                val gerundet = zeilen.filter { it.gerundet }
                if (gerundet.isNotEmpty()) {
                    Text(
                        gerundet.joinToString(" · ") { "${it.zutat.name}: genau ${it.genau?.let { g -> mengeSchreiben(g) }}" } + " (gerundet)",
                        style = nt(13.sp, farbe = N.matt), modifier = Modifier.padding(top = 6.dp),
                    )
                }
                garangabe(r)?.let {
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SymbolBild(Symbol.UHR, N.akzent, groesse = 20.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(it, style = nt(16.sp, fett = true))
                    }
                }

                if (schritte.isNotEmpty() && !einhand) {
                    Spacer(Modifier.height(20.dp))
                    GrossKnopf("Kochen starten", { navi.kochen(r.id) }, Modifier.fillMaxWidth(), symbol = Symbol.FLAMME)
                }

                // --- Zubereitung
                if (schritte.isNotEmpty()) {
                    NeuAbschnitt("Zubereitung")
                    schritte.forEachIndexed { i, s ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
                            Text("${i + 1}", style = nt(19.sp, fett = true, farbe = N.akzent, titel = magazin), modifier = Modifier.width(32.dp))
                            Text(s, style = nt(17.sp, zeile = 25.sp), modifier = Modifier.weight(1f))
                        }
                    }
                }
                if (r.notiz.isNotBlank() && o != Oberflaeche.FAMILIE) {
                    NeuAbschnitt("Notiz")
                    Text(r.notiz.trim(), style = nt(17.sp, zeile = 25.sp))
                }
                if (originale.isNotEmpty()) {
                    NeuAbschnitt(if (originale.size == 1) "Die Originalseite" else "Die Originalseiten")
                    FotoLeiste(originale)
                }

                // --- Weitere Aktionen
                NeuAbschnitt("Mit dem Rezept")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    NebenKnopf(Symbol.RECHNER, "Umrechnen", { navi.gehe("rechner:${r.id}") })
                    NebenKnopf(Symbol.STIFT, "Bearbeiten", { if (r.istOriginal) dialog = "bearbeiten" else navi.gehe("kapitel:REZEPTE:bearbeiten:${r.id}") })
                    NebenKnopf(Symbol.DOKUMENT, "Als PDF", { dialog = "pdf" })
                    NebenKnopf(Symbol.TEILEN, "Teilen", { scope.launch { rezeptTeilen(context, dienste, r) } })
                    NebenKnopf(Symbol.MUELL, "Löschen", { dialog = "loeschen" })
                }
            }
        }

        // Einhand: Knöpfe unten im Daumenbereich
        if (einhand) {
            Row(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(N.grund).navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GrossKnopf("", navi.zurueck, Modifier.width(72.dp), symbol = Symbol.ZURUECK, hintergrund = N.karte, farbe = N.akzent, hoehe = 64.dp, form = RoundedCornerShape(22.dp))
                if (schritte.isNotEmpty()) {
                    GrossKnopf("Kochen starten", { navi.kochen(r.id) }, Modifier.weight(1f), hintergrund = N.zweit, farbe = Color(0xFF1B1B1B), hoehe = 64.dp, form = RoundedCornerShape(22.dp))
                } else {
                    GrossKnopf("Umrechnen", { navi.gehe("rechner:${r.id}") }, Modifier.weight(1f), hintergrund = N.zweit, farbe = Color(0xFF1B1B1B), hoehe = 64.dp, form = RoundedCornerShape(22.dp))
                }
            }
        }
    }

    when (dialog) {
        "pdf" -> PergamentDialog(
            titel = "Als PDF speichern",
            text = "Welche Ausgabe möchtest du?",
            knoepfe = Edition.entries.map { e ->
                DialogKnopf(e.titel, betont = e == Edition.PRACHT) {
                    dialog = null
                    pdfSpeichern.speichern(e, "${dateiname(r.titel)} – ${e.titel}.pdf", false) { listOf(d) }
                }
            } + DialogKnopf("Abbrechen") { dialog = null },
            onSchliessen = { dialog = null },
        )

        "bearbeiten" -> PergamentDialog(
            titel = "Originalrezept",
            text = "Dieses Rezept ist als Original geschützt. Du kannst eine Kopie anlegen und diese verändern, oder das Original selbst ändern.",
            knoepfe = listOf(
                DialogKnopf("Kopie anlegen", betont = true) { dialog = null; navi.gehe("kapitel:REZEPTE:kopie:${r.id}") },
                DialogKnopf("Original ändern") { dialog = "bearbeiten2" },
                DialogKnopf("Abbrechen") { dialog = null },
            ),
            onSchliessen = { dialog = null },
        )

        "bearbeiten2" -> PergamentDialog(
            titel = "Wirklich das Original ändern?",
            text = "Die bisherige Fassung wird überschrieben und lässt sich nicht wiederherstellen.",
            knoepfe = listOf(
                DialogKnopf("Ja, Original ändern") { dialog = null; navi.gehe("kapitel:REZEPTE:bearbeiten:${r.id}") },
                DialogKnopf("Nein", betont = true) { dialog = null },
            ),
            onSchliessen = { dialog = null },
        )

        "loeschen" -> PergamentDialog(
            titel = "Rezept löschen?",
            text = "„${r.titel}“ wird entfernt.",
            knoepfe = listOf(
                DialogKnopf("Löschen") { if (r.istOriginal) dialog = "loeschen2" else { dialog = null; loeschen(navi, scope, dao, bilder, r.id, r.uid) } },
                DialogKnopf("Abbrechen", betont = true) { dialog = null },
            ),
            onSchliessen = { dialog = null },
        )

        "loeschen2" -> PergamentDialog(
            titel = "Original wirklich löschen?",
            text = "Dies ist ein geschütztes Originalrezept. Gelöscht ist gelöscht.",
            knoepfe = listOf(
                DialogKnopf("Ja, endgültig löschen") { dialog = null; loeschen(navi, scope, dao, bilder, r.id, r.uid) },
                DialogKnopf("Nein", betont = true) { dialog = null },
            ),
            onSchliessen = { dialog = null },
        )
    }
}

private fun loeschen(
    navi: Navi,
    scope: kotlinx.coroutines.CoroutineScope,
    dao: de.kuechenschaetze.app.daten.RezeptDao,
    bilder: BildSpeicher,
    id: Long,
    uid: String,
) {
    navi.zurueck()
    scope.launch {
        dao.loeschen(id)
        withContext(Dispatchers.IO) { bilder.loeschen(uid) }
    }
}

@Composable
private fun ZutatZeileNeu(u: Umgerechnet, abgehakt: MutableList<Long>, kaestchen: Boolean, goldMenge: Boolean) {
    val z: Zutat = u.zutat
    if (z.istUeberschrift) {
        Text(z.name, style = nt(16.sp, fett = true, farbe = N.matt), modifier = Modifier.padding(top = 14.dp, bottom = 4.dp))
        return
    }
    val schluessel = if (z.id != 0L) z.id else z.position.toLong() - 100_000L
    val fertig = schluessel in abgehakt
    val deko = if (fertig) TextDecoration.LineThrough else TextDecoration.None
    val farbe = if (fertig) N.matt else N.text
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { if (fertig) abgehakt.remove(schluessel) else abgehakt.add(schluessel) }
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (kaestchen) {
            Box(
                Modifier.size(26.dp).clip(RoundedCornerShape(7.dp))
                    .background(if (fertig) N.akzent else Color.Transparent)
                    .border(2.dp, if (fertig) N.akzent else N.matt, RoundedCornerShape(7.dp)),
                contentAlignment = Alignment.Center,
            ) { if (fertig) SymbolBild(Symbol.HAKEN, N.aufAkzent, groesse = 18.dp) }
            Spacer(Modifier.width(14.dp))
        }
        Text(
            mengeText(u),
            style = nt(17.sp, fett = true, farbe = if (goldMenge && !fertig) N.akzent else farbe).copy(textDecoration = deko),
            modifier = Modifier.width(96.dp).padding(end = 10.dp),
        )
        Text(z.name, style = nt(17.sp, farbe = farbe).copy(textDecoration = deko), modifier = Modifier.weight(1f))
    }
    NeuLinie()
}

// ---------------------------------------------------------------- Kochmodus

/** Kochmodus: ein Schritt füllt den ganzen Bildschirm, Wischen oder große Knöpfe zum Weiterblättern. */
@Composable
internal fun KochModus(id: Long, navi: Navi) {
    val context = LocalContext.current
    val dao = remember(context) { KuechenDatenbank.get(context).rezepte() }
    val daten by remember(id) { dao.beobachteRezept(id) }.collectAsState(initial = null)
    var nr by rememberSaveable(id) { mutableIntStateOf(0) }
    var zutatenZeigen by remember { mutableStateOf(false) }
    var timerEnde by rememberSaveable { mutableLongStateOf(0L) }
    var jetzt by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val scope = rememberCoroutineScope()

    // Bildschirm bleibt an, solange gekocht wird
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    LaunchedEffect(timerEnde) {
        if (timerEnde > 0L) {
            while (true) {
                jetzt = System.currentTimeMillis()
                if (jetzt >= timerEnde) {
                    scope.launch { piepen() }
                    timerEnde = 0L
                    break
                }
                delay(500)
            }
        }
    }

    val d = daten
    val schritte = d?.let { schritteAus(it.rezept.zubereitung) }.orEmpty()
    Column(
        Modifier
            .fillMaxSize()
            .background(N.grund)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RundKnopf(Symbol.KREUZ, navi.zurueck, groesse = 46.dp)
            Spacer(Modifier.width(12.dp))
            Text(d?.rezept?.titel.orEmpty(), style = nt(16.sp, fett = true, farbe = N.matt), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Box(
                Modifier.clip(RoundedCornerShape(12.dp)).background(N.karte).clickable { zutatenZeigen = !zutatenZeigen }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) { Text(if (zutatenZeigen) "Schritte" else "Zutaten", style = nt(15.sp, fett = true)) }
        }
        Spacer(Modifier.height(16.dp))
        if (d == null) return@Column
        if (zutatenZeigen) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Text("Zutaten", style = nt(28.sp, fett = true))
                Text("für ${d.rezept.portionen} Portionen", style = nt(16.sp, farbe = N.matt))
                Spacer(Modifier.height(10.dp))
                val liste = umrechnen(d.zutaten, 1.0, Einstellungen(context).eierModus, Sortierung.REZEPT)
                val haken = remember(id) { mutableStateListOf<Long>() }
                liste.forEach { u -> ZutatZeileNeu(u, haken, kaestchen = true, goldMenge = false) }
            }
            return@Column
        }
        if (schritte.isEmpty()) {
            Text("Für dieses Rezept ist noch keine Zubereitung eingetragen.", style = nt(24.sp, fett = true, zeile = 32.sp))
            return@Column
        }
        val aktuell = nr.coerceIn(0, schritte.lastIndex)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            schritte.indices.forEach { i ->
                Box(Modifier.weight(1f).height(5.dp).clip(RoundedCornerShape(3.dp)).background(if (i <= aktuell) N.akzent else N.linie))
            }
        }
        Spacer(Modifier.height(22.dp))
        Text("Schritt ${aktuell + 1} von ${schritte.size}", style = nt(18.sp, fett = true, farbe = N.akzent))
        Spacer(Modifier.height(14.dp))
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(schritte.size) {
                    var summe = 0f
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (summe < -120f && nr < schritte.lastIndex) nr++
                            if (summe > 120f && nr > 0) nr--
                            summe = 0f
                        },
                        onDragCancel = { summe = 0f },
                    ) { _, weg -> summe += weg }
                },
        ) {
            AnimatedContent(
                targetState = aktuell,
                transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(180)) },
                label = "Schritt",
            ) { i ->
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    Text(schritte[i], style = nt(31.sp, fett = true, zeile = 42.sp))
                    val minuten = minutenImText(schritte[i])
                    Spacer(Modifier.height(22.dp))
                    if (timerEnde > 0L) {
                        val rest = ((timerEnde - jetzt) / 1000).coerceAtLeast(0)
                        TimerKnopf("%d:%02d  ·  Stopp".format(rest / 60, rest % 60), aktiv = true) { timerEnde = 0L }
                    } else if (minuten != null) {
                        TimerKnopf("$minuten Min. Timer", aktiv = false) {
                            timerEnde = System.currentTimeMillis() + minuten * 60_000L
                            jetzt = System.currentTimeMillis()
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GrossKnopf(
                "Zurück", { if (nr > 0) nr-- else navi.zurueck() }, Modifier.weight(0.42f), symbol = Symbol.ZURUECK,
                hintergrund = N.karte, farbe = N.text, hoehe = 76.dp, form = RoundedCornerShape(22.dp),
            )
            val letzter = aktuell == schritte.lastIndex
            GrossKnopf(
                if (letzter) "Fertig" else "Weiter", { if (letzter) navi.zurueck() else nr++ }, Modifier.weight(0.58f),
                symbol = if (letzter) Symbol.HAKEN else Symbol.WEITER, hoehe = 76.dp, form = RoundedCornerShape(22.dp),
            )
        }
    }
}

@Composable
private fun TimerKnopf(text: String, aktiv: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(16.dp)).background(if (aktiv) N.akzent else N.karte).clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SymbolBild(Symbol.UHR, if (aktiv) N.aufAkzent else N.text, groesse = 22.dp)
        Spacer(Modifier.width(10.dp))
        Text(text, style = nt(19.sp, fett = true, farbe = if (aktiv) N.aufAkzent else N.text))
    }
}

/** Kurzer Signalton, wenn der Timer abgelaufen ist (ohne zusätzliche Berechtigung). */
private suspend fun piepen() {
    runCatching {
        val ton = ToneGenerator(AudioManager.STREAM_ALARM, 100)
        repeat(3) {
            ton.startTone(ToneGenerator.TONE_PROP_BEEP2, 600)
            delay(900)
        }
        ton.release()
    }
}
