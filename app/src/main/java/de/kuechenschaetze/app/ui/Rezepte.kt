package de.kuechenschaetze.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import de.kuechenschaetze.app.daten.BildSpeicher
import de.kuechenschaetze.app.daten.Buchdienste
import de.kuechenschaetze.app.daten.Edition
import de.kuechenschaetze.app.daten.KuechenDatenbank
import de.kuechenschaetze.app.daten.PdfAblage
import de.kuechenschaetze.app.daten.Rezept
import de.kuechenschaetze.app.daten.RezeptDao
import de.kuechenschaetze.app.daten.KorrekturSpeicher
import de.kuechenschaetze.app.daten.einheitVereinheitlichen
import de.kuechenschaetze.app.daten.garangabe
import de.kuechenschaetze.app.daten.korrekturenFinden
import de.kuechenschaetze.app.daten.Zutat
import de.kuechenschaetze.app.daten.mengeLesen
import de.kuechenschaetze.app.daten.mengeSchreiben
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

private const val LISTE = "liste"

private val standardKategorien = listOf(
    "Suppen", "Hauptgerichte", "Beilagen", "Salate", "Gebäck", "Süßspeisen", "Getränke",
)

/** Kapitel I: Liste, Ansicht und Bearbeiten der Rezepte. */
@Composable
fun RezepteKapitel(
    onZurueck: () -> Unit,
    /** Wo das Kapitel beginnt (z. B. „neu“, „erfassen“, „bearbeiten:5“); moderne Oberflächen springen direkt hinein. */
    startOrt: String = LISTE,
    /** Gesetzt von modernen Oberflächen: zeigt ein Rezept in deren eigener Rezeptseite. */
    onAnsicht: ((Long) -> Unit)? = null,
) {
    val context = LocalContext.current
    val dao = remember(context) { KuechenDatenbank.get(context).rezepte() }
    val bilder = remember(context) { BildSpeicher(context) }
    val scope = rememberCoroutineScope()
    var ort by rememberSaveable { mutableStateOf(startOrt) }
    fun geheZu(ziel: String) {
        val zielId = ziel.substringAfter(":", "").toLongOrNull()
        when {
            onAnsicht != null && ziel.startsWith("ansicht:") && zielId != null -> onAnsicht(zielId)
            startOrt != LISTE && ziel == LISTE -> onZurueck()
            else -> ort = ziel
        }
    }
    // Erfassen per Foto/Text: Zustand bleibt, solange das Kapitel offen ist
    val erfassen = remember(context) { ErfassenZustand(ErfassenZustand.ordner(context)) }
    var erkannt by remember { mutableStateOf<ErkanntesRezept?>(null) }
    DisposableEffect(Unit) { onDispose { erfassen.leeren() } }
    // Aus einer anderen App geteilt → gleich zum Erfassen
    LaunchedEffect(Eingang.geteilt) { if (Eingang.geteilt != null) geheZu("erfassen") }

    Crossfade(targetState = ort, animationSpec = tween(350), label = "Rezepte") { ziel ->
        val art = ziel.substringBefore(":")
        val id = ziel.substringAfter(":", "").toLongOrNull()
        when {
            art == "ansicht" && id != null -> RezeptAnsicht(
                dao = dao,
                id = id,
                onZurueck = { geheZu(LISTE) },
                onBearbeiten = { geheZu("bearbeiten:$id") },
                onKopie = { geheZu("kopie:$id") },
                onRechner = { geheZu("rechner:$id") },
                onLoeschen = { uid ->
                    geheZu(LISTE)
                    scope.launch {
                        dao.loeschen(id)
                        withContext(Dispatchers.IO) { bilder.loeschen(uid) }
                    }
                },
            )

            art == "rechner" && id != null -> RechnerSeite(
                id = id,
                zurueckText = "‹  ZUM REZEPT",
                onZurueck = { geheZu("ansicht:$id") },
            )

            art == "erfassen" -> RezeptErfassen(
                zustand = erfassen,
                onZurueck = { geheZu(LISTE) },
                onAuswerten = {
                    erkannt = it
                    geheZu("erkannt")
                },
            )

            art == "neu" || art == "erkannt" || (art in listOf("bearbeiten", "kopie") && id != null) -> RezeptEditor(
                dao = dao,
                modus = art,
                quelleId = id,
                entwurf = if (art == "erkannt") erkannt else null,
                onFertig = { neueId ->
                    when {
                        art != "erkannt" -> geheZu("ansicht:$neueId")
                        erfassen.stapelLaeuft -> {
                            // Stapel: gleich das nächste Foto
                            erfassen.stapel.removeFirstOrNull()
                            erfassen.stapelGespeichert++
                            erfassen.nachDemSpeichern()
                            geheZu("erfassen")
                        }
                        else -> {
                            erfassen.nachDemSpeichern()
                            geheZu("ansicht:$neueId")
                        }
                    }
                },
                onAbbrechen = {
                    if (art == "erkannt") {
                        erfassen.stapelLaeuft = false // Stapel pausiert, „Weiter“ macht mit diesem Foto weiter
                        geheZu("erfassen")
                    } else {
                        geheZu(if (id != null) "ansicht:$id" else LISTE)
                    }
                },
                onUeberspringen = {
                    erfassen.stapel.removeFirstOrNull()
                    erfassen.nachDemSpeichern()
                    geheZu("erfassen")
                },
            )

            else -> RezeptListe(
                dao = dao,
                onZurueck = onZurueck,
                onOeffnen = { geheZu("ansicht:$it") },
                onNeu = { geheZu("neu") },
                onErfassen = { geheZu("erfassen") },
            )
        }
    }
}

// ---------------------------------------------------------------- Liste

@Composable
private fun RezeptListe(
    dao: RezeptDao,
    onZurueck: () -> Unit,
    onOeffnen: (Long) -> Unit,
    onNeu: () -> Unit,
    onErfassen: () -> Unit,
) {
    val rezepte by remember(dao) { dao.alleRezepte() }.collectAsState(initial = null)
    var suche by rememberSaveable { mutableStateOf("") }

    Buchseite {
        ZurueckKnopf("‹  INHALT", onZurueck)
        Spacer(Modifier.height(8.dp))
        Text(
            "Kapitel I",
            style = TextStyle(color = Siegelrot, fontFamily = KapitelSchrift, fontSize = 15.sp, letterSpacing = 2.sp),
        )
        Text("Rezepte", style = seitenTitel)
        Spacer(Modifier.height(6.dp))
        OrnamentTrenner(Modifier.padding(horizontal = 12.dp))
        Spacer(Modifier.height(18.dp))
        PergamentKnopf("+  NEUES REZEPT", onNeu, betont = true)
        Spacer(Modifier.height(10.dp))
        PergamentKnopf("AUS FOTO ODER TEXT", onErfassen)
        Spacer(Modifier.height(20.dp))

        val alle = rezepte
        when {
            alle == null -> Unit
            alle.isEmpty() -> Text(
                "Noch steht hier kein Rezept.\nLege dein erstes Familienrezept an.",
                style = fliesstext.copy(fontStyle = FontStyle.Italic, textAlign = TextAlign.Center),
            )

            else -> {
                if (alle.size > 4) {
                    LinienFeld(suche, { suche = it }, "Suchen …", Modifier.fillMaxWidth())
                    Spacer(Modifier.height(10.dp))
                }
                val begriff = suche.trim()
                val treffer = alle.filter { r ->
                    begriff.isEmpty() ||
                        listOf(r.titel, r.kategorie, r.herkunft).any { it.contains(begriff, ignoreCase = true) }
                }
                if (treffer.isEmpty()) {
                    Text("Nichts gefunden.", style = fliesstext.copy(fontStyle = FontStyle.Italic))
                }
                treffer
                    .groupBy { it.kategorie.trim().ifBlank { "Sonstiges" } }
                    .toSortedMap(String.CASE_INSENSITIVE_ORDER)
                    .forEach { (kategorie, liste) ->
                        Text(
                            kategorie.uppercase(),
                            modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 2.dp),
                            style = TextStyle(
                                color = Siegelrot,
                                fontFamily = KapitelSchrift,
                                fontSize = 14.sp,
                                letterSpacing = 2.sp,
                            ),
                        )
                        liste.forEach { r ->
                            RezeptZeile(r, onClick = { onOeffnen(r.id) })
                            HorizontalDivider(color = Tinte.copy(alpha = 0.12f))
                        }
                    }
            }
        }
    }
}

@Composable
private fun RezeptZeile(rezept: Rezept, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(rezept.titel, style = fliesstext.copy(fontSize = 20.sp))
            val zusatz = listOfNotNull(
                rezept.herkunft.ifBlank { null },
                if (rezept.istOriginal) "Original" else null,
            ).joinToString(" · ")
            if (zusatz.isNotEmpty()) {
                Text(
                    zusatz,
                    style = TextStyle(
                        color = TinteHell,
                        fontFamily = BuchSchrift,
                        fontStyle = FontStyle.Italic,
                        fontSize = 15.sp,
                    ),
                )
            }
        }
        Text("›", style = TextStyle(color = TinteHell, fontFamily = BuchSchrift, fontSize = 28.sp))
    }
}

// ---------------------------------------------------------------- Ansicht

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RezeptAnsicht(
    dao: RezeptDao,
    id: Long,
    onZurueck: () -> Unit,
    onBearbeiten: () -> Unit,
    onKopie: () -> Unit,
    onRechner: () -> Unit,
    onLoeschen: (String) -> Unit,
) {
    val context = LocalContext.current
    val daten by remember(id) { dao.beobachteRezept(id) }.collectAsState(initial = null)
    val bilder = remember(context) { BildSpeicher(context) }
    val dienste = remember(context) { Buchdienste(context) }
    val scope = rememberCoroutineScope()
    val pdfSpeichern = rememberPdfSpeichern()
    var dialog by remember { mutableStateOf<String?>(null) }
    BackHandler(onBack = onZurueck)

    Buchseite {
        ZurueckKnopf("‹  ALLE REZEPTE", onZurueck)
        val d = daten ?: return@Buchseite
        val r = d.rezept

        Spacer(Modifier.height(8.dp))
        if (r.kategorie.isNotBlank()) {
            Text(
                r.kategorie.uppercase(),
                style = TextStyle(color = Siegelrot, fontFamily = KapitelSchrift, fontSize = 14.sp, letterSpacing = 2.sp),
            )
        }
        Text(r.titel, style = seitenTitel.copy(fontSize = 28.sp, lineHeight = 36.sp))
        if (r.herkunft.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                r.herkunft,
                style = TextStyle(
                    color = TinteHell,
                    fontFamily = BuchSchrift,
                    fontStyle = FontStyle.Italic,
                    fontSize = 17.sp,
                    textAlign = TextAlign.Center,
                ),
            )
        }
        if (r.istOriginal) {
            Spacer(Modifier.height(8.dp))
            Text(
                "✦  ORIGINALREZEPT  ✦",
                style = TextStyle(color = Siegelrot, fontFamily = KapitelSchrift, fontSize = 12.sp, letterSpacing = 2.sp),
            )
        }
        Spacer(Modifier.height(6.dp))
        OrnamentTrenner(Modifier.padding(horizontal = 12.dp))
        Spacer(Modifier.height(18.dp))

        val fotos = remember(r.uid, r.geaendert) { bilder.bilder(r.uid) }
        if (fotos.isNotEmpty()) {
            FotoLeiste(fotos)
            Spacer(Modifier.height(22.dp))
        }

        Abschnitt("Zutaten · für ${r.portionen} ${if (r.portionen == 1) "Person" else "Personen"}")
        if (d.zutaten.isEmpty()) {
            Text("Keine Zutaten eingetragen.", style = fliesstext.copy(fontStyle = FontStyle.Italic))
        }
        d.zutaten.sortedBy { it.position }.forEachIndexed { i, z ->
            if (z.istUeberschrift) {
                ZwischenUeberschrift(z.name, oben = i > 0)
                return@forEachIndexed
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                Text(
                    listOfNotNull(z.menge?.let { mengeSchreiben(it) }, z.einheit.ifBlank { null }).joinToString(" "),
                    modifier = Modifier.width(96.dp).padding(end = 14.dp),
                    style = fliesstext.copy(color = Siegelrot, textAlign = TextAlign.End),
                )
                Text(z.name, modifier = Modifier.weight(1f), style = fliesstext)
            }
        }

        garangabe(r)?.let {
            Spacer(Modifier.height(18.dp))
            Text(it, modifier = Modifier.fillMaxWidth(), style = fliesstext.copy(color = Siegelrot, fontStyle = FontStyle.Italic))
        }

        val schritte = r.zubereitung.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (schritte.isNotEmpty()) {
            Spacer(Modifier.height(24.dp))
            Abschnitt("Zubereitung")
            schritte.forEachIndexed { i, schritt ->
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                    Text(
                        "${i + 1}.",
                        modifier = Modifier.width(34.dp),
                        style = TextStyle(color = Siegelrot, fontFamily = KapitelSchrift, fontSize = 17.sp),
                    )
                    Text(schritt, modifier = Modifier.weight(1f), style = fliesstext)
                }
            }
        }

        if (r.notiz.isNotBlank()) {
            Spacer(Modifier.height(24.dp))
            Abschnitt("Notiz")
            Text(r.notiz, modifier = Modifier.fillMaxWidth(), style = fliesstext.copy(fontStyle = FontStyle.Italic))
        }

        val originale = remember(r.uid, r.geaendert) { bilder.originale(r.uid) }
        if (originale.isNotEmpty()) {
            Spacer(Modifier.height(24.dp))
            Abschnitt(if (originale.size == 1) "Die Originalseite" else "Die Originalseiten")
            FotoLeiste(originale)
        }

        Spacer(Modifier.height(32.dp))
        OrnamentTrenner(Modifier.padding(horizontal = 12.dp))
        Spacer(Modifier.height(16.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PergamentKnopf("UMRECHNEN", onRechner, betont = true)
            PergamentKnopf("BEARBEITEN", { if (r.istOriginal) dialog = "bearbeiten" else onBearbeiten() })
            PergamentKnopf("ALS PDF", { dialog = "pdf" })
            PergamentKnopf("TEILEN", {
                scope.launch { rezeptTeilen(context, dienste, r) }
            })
            PergamentKnopf("LÖSCHEN", { dialog = "loeschen" })
        }

        when (dialog) {
            "pdf" -> PergamentDialog(
                titel = "Als PDF speichern",
                text = "Welche Ausgabe möchtest du?",
                knoepfe = Edition.entries.map { e ->
                    DialogKnopf(e.titel.uppercase(), betont = e == Edition.PRACHT) {
                        dialog = null
                        pdfSpeichern.speichern(e, "${dateiname(r.titel)} – ${e.titel}.pdf", false) { listOf(d) }
                    }
                } + DialogKnopf("ABBRECHEN") { dialog = null },
                onSchliessen = { dialog = null },
            )

            "bearbeiten" -> PergamentDialog(
                titel = "Originalrezept",
                text = "Dieses Rezept ist als Original geschützt. Du kannst eine Kopie anlegen und diese " +
                    "verändern, oder das Original selbst ändern.",
                knoepfe = listOf(
                    DialogKnopf("KOPIE ANLEGEN", betont = true) { dialog = null; onKopie() },
                    DialogKnopf("ORIGINAL ÄNDERN") { dialog = "bearbeiten2" },
                    DialogKnopf("ABBRECHEN") { dialog = null },
                ),
                onSchliessen = { dialog = null },
            )

            "bearbeiten2" -> PergamentDialog(
                titel = "Wirklich das Original ändern?",
                text = "Die bisherige Fassung wird überschrieben und lässt sich nicht wiederherstellen.",
                knoepfe = listOf(
                    DialogKnopf("JA, ORIGINAL ÄNDERN") { dialog = null; onBearbeiten() },
                    DialogKnopf("NEIN", betont = true) { dialog = null },
                ),
                onSchliessen = { dialog = null },
            )

            "loeschen" -> PergamentDialog(
                titel = "Rezept löschen?",
                text = "„${r.titel}“ wird aus dem Buch entfernt.",
                knoepfe = listOf(
                    DialogKnopf("LÖSCHEN") {
                        if (r.istOriginal) dialog = "loeschen2" else { dialog = null; onLoeschen(r.uid) }
                    },
                    DialogKnopf("ABBRECHEN", betont = true) { dialog = null },
                ),
                onSchliessen = { dialog = null },
            )

            "loeschen2" -> PergamentDialog(
                titel = "Original wirklich löschen?",
                text = "Dies ist ein geschütztes Originalrezept. Gelöscht ist gelöscht.",
                knoepfe = listOf(
                    DialogKnopf("JA, ENDGÜLTIG LÖSCHEN") { dialog = null; onLoeschen(r.uid) },
                    DialogKnopf("NEIN", betont = true) { dialog = null },
                ),
                onSchliessen = { dialog = null },
            )
        }
    }
}

// ---------------------------------------------------------------- Bearbeiten

private class ZutatZeile(
    menge: String = "",
    einheit: String = "",
    name: String = "",
    val ueberschrift: Boolean = false,
) {
    var menge by mutableStateOf(menge)
    var einheit by mutableStateOf(einheit)
    var name by mutableStateOf(name)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RezeptEditor(
    dao: RezeptDao,
    modus: String,
    quelleId: Long?,
    entwurf: ErkanntesRezept? = null,
    onFertig: (Long) -> Unit,
    onAbbrechen: () -> Unit,
    onUeberspringen: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val bilder = remember(context) { BildSpeicher(context) }
    val alleRezepte by remember(dao) { dao.alleRezepte() }.collectAsState(initial = emptyList())
    var uid by remember { mutableStateOf(UUID.randomUUID().toString()) }
    val fotos = remember { mutableStateListOf<File>() }
    val originale = remember { mutableStateListOf<File>() }
    var temperatur by remember { mutableStateOf("") }
    var garzeit by remember { mutableStateOf("") }
    // Zutatenzeile mit Cursor: darunter erscheint die Stelle auf dem Foto
    var fokusZeile by remember { mutableStateOf<ZutatZeile?>(null) }
    val unsicher = entwurf?.unsicher ?: emptySet()

    var geladen by remember { mutableStateOf(false) }
    var vorlage by remember { mutableStateOf<Rezept?>(null) }
    var titel by remember { mutableStateOf("") }
    var kategorie by remember { mutableStateOf("") }
    var herkunft by remember { mutableStateOf("") }
    var portionen by remember { mutableStateOf("4") }
    var zubereitung by remember { mutableStateOf("") }
    var notiz by remember { mutableStateOf("") }
    var original by remember { mutableStateOf(true) }
    val zeilen = remember { mutableStateListOf<ZutatZeile>() }
    var anfang by remember { mutableStateOf("") }
    var fehler by remember { mutableStateOf<String?>(null) }
    var verwerfenFragen by remember { mutableStateOf(false) }
    var speichert by remember { mutableStateOf(false) }
    var sortieren by remember { mutableStateOf(false) }

    fun schnappschuss(): String =
        listOf(titel, kategorie, herkunft, portionen, zubereitung, notiz, original.toString())
            .joinToString("\u0001") + temperatur + "\u0001" + garzeit +
            zeilen.joinToString("\u0002") { "${it.ueberschrift}|${it.menge}|${it.einheit}|${it.name}" } +
            fotos.joinToString("\u0003") { it.path } + originale.joinToString("\u0003") { it.path }

    LaunchedEffect(Unit) {
        val quelle = quelleId?.let { dao.ladeRezept(it) }
        if (quelle != null) {
            val r = quelle.rezept
            val kopie = modus == "kopie"
            vorlage = if (kopie) null else r
            if (!kopie) uid = r.uid
            fotos += withContext(Dispatchers.IO) { bilder.bilder(r.uid) }
            originale += withContext(Dispatchers.IO) { bilder.originale(r.uid) }
            temperatur = r.temperatur
            garzeit = r.garzeit
            titel = if (kopie) "${r.titel} (Variante)" else r.titel
            kategorie = r.kategorie
            herkunft = r.herkunft
            portionen = r.portionen.toString()
            zubereitung = r.zubereitung
            notiz = r.notiz
            original = if (kopie) false else r.istOriginal
            quelle.zutaten.sortedBy { it.position }.forEach { z ->
                zeilen += ZutatZeile(z.menge?.let { mengeSchreiben(it) } ?: "", z.einheit, z.name, z.istUeberschrift)
            }
        }
        if (quelle == null && entwurf != null) {
            val e = entwurf.entwurf
            titel = e.titel
            e.portionen?.let { portionen = it.toString() }
            zubereitung = e.zubereitung
            notiz = e.notiz
            temperatur = e.temperatur
            garzeit = e.garzeit
            e.zutaten.forEach { z -> zeilen += ZutatZeile(z.menge, z.einheit, z.name, z.ueberschrift) }
            originale += entwurf.originale.filter { it.exists() }
        }
        if (zeilen.isEmpty()) repeat(3) { zeilen += ZutatZeile() }
        // Kopie und erkanntes Rezept sind noch nicht gespeichert: beim Abbrechen nachfragen
        anfang = if (modus == "kopie" || entwurf != null) "" else schnappschuss()
        geladen = true
    }

    fun verwerfen() {
        bilder.entwurfAufraeumen()
        onAbbrechen()
    }

    fun abbrechen() {
        if (geladen && schnappschuss() != anfang) verwerfenFragen = true else verwerfen()
    }

    fun speichern() {
        if (speichert) return
        if (titel.isBlank()) {
            fehler = "Bitte gib dem Rezept einen Namen."
            return
        }
        val falscheMenge = zeilen.firstOrNull { !it.ueberschrift && it.menge.isNotBlank() && mengeLesen(it.menge) == null }
        if (falscheMenge != null) {
            fehler = "Die Menge „${falscheMenge.menge.trim()}“ verstehe ich nicht. " +
                "Möglich sind zum Beispiel 2, 1,5, 1/2 oder ½."
            return
        }
        if (zeilen.any { !it.ueberschrift && it.name.isBlank() && (it.menge.isNotBlank() || it.einheit.isNotBlank()) }) {
            fehler = "Bei einer Zutat fehlt der Name."
            return
        }
        fehler = null
        val jetzt = System.currentTimeMillis()
        val rezept = Rezept(
            id = vorlage?.id ?: 0,
            titel = titel.trim(),
            kategorie = kategorie.trim(),
            herkunft = herkunft.trim(),
            portionen = portionen.toIntOrNull()?.coerceIn(1, 99) ?: 4,
            zubereitung = zubereitung.trim(),
            notiz = notiz.trim(),
            temperatur = temperatur.trim(),
            garzeit = garzeit.trim(),
            istOriginal = original,
            erstellt = vorlage?.erstellt ?: jetzt,
            geaendert = jetzt,
            uid = uid,
        )
        val zutaten = zeilen
            .filter { it.name.isNotBlank() }
            .map {
                if (it.ueberschrift) {
                    Zutat(name = it.name.trim(), istUeberschrift = true)
                } else {
                    Zutat(menge = mengeLesen(it.menge), einheit = einheitVereinheitlichen(it.einheit), name = it.name.trim())
                }
            }
        speichert = true
        // Lernende Korrekturen: was im erkannten Text verbessert wurde, merkt sich die App
        if (entwurf != null) {
            val e = entwurf.entwurf
            val vorher = (listOf(e.titel) + e.zutaten.map { it.name } + listOf(e.zubereitung, e.notiz)).joinToString("\n")
            val nachher = (listOf(titel) + zeilen.map { it.name } + listOf(zubereitung, notiz)).joinToString("\n")
            KorrekturSpeicher(context).lernen(korrekturenFinden(vorher, nachher))
        }
        scope.launch {
            val neueId = dao.speichern(rezept, zutaten)
            val liste = fotos.toList()
            val originalListe = originale.toList()
            val pdfOk = withContext(Dispatchers.IO) {
                bilder.uebernehmen(rezept.uid, liste, originalListe)
                bilder.entwurfAufraeumen()
                // Pracht-PDF automatisch ablegen; eine ältere Fassung wird ersetzt
                runCatching { dao.ladeRezept(neueId)?.let { PdfAblage(context).speichern(it) } ?: false }
                    .getOrDefault(false)
            }
            meldung(
                context,
                if (pdfOk) "Gespeichert. Pracht-PDF liegt unter Downloads/${PdfAblage.ORDNER}."
                else "Gespeichert. Die PDF konnte nicht abgelegt werden.",
            )
            onFertig(neueId)
        }
    }

    BackHandler(onBack = { abbrechen() })

    Buchseite {
        ZurueckKnopf("‹  ABBRECHEN", { abbrechen() })
        Spacer(Modifier.height(8.dp))
        Text(
            when (modus) {
                "neu" -> "Neues Rezept"
                "kopie" -> "Neue Variante"
                "erkannt" -> entwurf?.stapelInfo ?: "Erkanntes Rezept prüfen"
                else -> "Rezept bearbeiten"
            },
            style = seitenTitel.copy(fontSize = 26.sp),
        )
        Spacer(Modifier.height(6.dp))
        OrnamentTrenner(Modifier.padding(horizontal = 12.dp))
        Spacer(Modifier.height(18.dp))
        if (entwurf != null) {
            Text(
                "Bitte alles durchsehen: Die Schrifterkennung verliest sich manchmal. Rot markierte Wörter waren " +
                    "unsicher, rot unterstrichene Mengen versteht der Rechner nicht. Tippst du in eine Zutat, " +
                    "erscheint darunter die Stelle im Foto. Erst mit „Ins Buch schreiben“ wird gespeichert.",
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Siegelrot.copy(alpha = 0.5f))
                    .padding(12.dp),
                style = TextStyle(color = Tinte, fontFamily = BuchSchrift, fontStyle = FontStyle.Italic, fontSize = 15.sp),
            )
            Spacer(Modifier.height(18.dp))
        }

        if (geladen) {
            FeldTitel("Name des Rezepts")
            LinienFeld(
                titel, { titel = it }, "z. B. Omas Linsensuppe", Modifier.fillMaxWidth(),
                fehler = fehler != null && titel.isBlank(), markiert = unsicher,
            )
            Spacer(Modifier.height(20.dp))

            FeldTitel("Kategorie")
            LinienFeld(kategorie, { kategorie = it }, "z. B. Suppen", Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            val vorschlaege = (alleRezepte.map { it.kategorie.trim() } + standardKategorien)
                .filter { it.isNotBlank() }
                .distinctBy { it.lowercase() }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                vorschlaege.forEach { k ->
                    val form = RoundedCornerShape(50)
                    val gewaehlt = k.equals(kategorie.trim(), ignoreCase = true)
                    Text(
                        k,
                        modifier = Modifier
                            .clip(form)
                            .background(if (gewaehlt) Siegelrot.copy(alpha = 0.15f) else Color.Transparent)
                            .border(1.dp, TinteHell.copy(alpha = 0.4f), form)
                            .clickable { kategorie = k }
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                        style = TextStyle(color = Tinte, fontFamily = BuchSchrift, fontSize = 15.sp),
                    )
                }
            }
            Spacer(Modifier.height(20.dp))

            FeldTitel("Herkunft")
            LinienFeld(herkunft, { herkunft = it }, "z. B. Oma Ayşe, Izmir 1975", Modifier.fillMaxWidth())
            Spacer(Modifier.height(20.dp))

            FeldTitel("Für wie viele Personen")
            LinienFeld(
                portionen, { portionen = it.filter(Char::isDigit).take(2) }, "4", Modifier.width(80.dp),
                tastatur = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            Spacer(Modifier.height(20.dp))

            FeldTitel("Backen / Garen")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LinienFeld(temperatur, { temperatur = it }, "z. B. 180 °C Umluft", Modifier.weight(1f))
                LinienFeld(garzeit, { garzeit = it }, "z. B. 45 Min.", Modifier.weight(0.7f))
            }
            Spacer(Modifier.height(28.dp))

            Abschnitt("Zutaten")
            if (sortieren) {
                ZutatenSortieren(zeilen)
            } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FeldTitel("Menge", Modifier.width(56.dp))
                FeldTitel("Einheit", Modifier.width(64.dp))
                FeldTitel("Zutat", Modifier.weight(1f))
            }
            zeilen.forEach { z ->
                key(z) {
                  if (z.ueberschrift) {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        LinienFeld(
                            z.name, { z.name = it }, "Zwischenüberschrift, z. B. Für den Boden", Modifier.weight(1f),
                            stil = fliesstext.copy(fontStyle = FontStyle.Italic, color = Siegelrot),
                        )
                        Text(
                            "✕",
                            modifier = Modifier
                                .clickable { zeilen.remove(z) }
                                .padding(horizontal = 4.dp, vertical = 10.dp),
                            style = TextStyle(color = TinteHell, fontSize = 16.sp),
                        )
                    }
                  } else {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        val klein = fliesstext.copy(fontSize = 17.sp)
                        val fokus = Modifier.onFocusChanged { if (it.isFocused) fokusZeile = z }
                        LinienFeld(
                            z.menge, { z.menge = it }, "250", Modifier.width(56.dp).then(fokus), stil = klein,
                            fehler = z.menge.isNotBlank() && mengeLesen(z.menge) == null, markiert = unsicher,
                        )
                        LinienFeld(z.einheit, { z.einheit = it }, "g", Modifier.width(64.dp).then(fokus), stil = klein, markiert = unsicher)
                        LinienFeld(z.name, { z.name = it }, "Zutat", Modifier.weight(1f).then(fokus), stil = klein, markiert = unsicher)
                        Text(
                            "✕",
                            modifier = Modifier
                                .clickable { zeilen.remove(z) }
                                .padding(horizontal = 4.dp, vertical = 10.dp),
                            style = TextStyle(color = TinteHell, fontSize = 16.sp),
                        )
                    }
                    // Die Stelle auf dem Foto zu dieser Zutat
                    if (fokusZeile === z && entwurf != null) {
                        val treffer = remember(z.name, z.menge) {
                            passendeZeile(listOf(z.menge, z.einheit, z.name).joinToString(" ").trim(), entwurf.seiten)
                                ?: passendeZeile(z.name, entwurf.seiten)
                        }
                        if (treffer != null) {
                            VorlageAusschnitt(
                                treffer.first.datei, treffer.second.rahmen,
                                Modifier.fillMaxWidth().padding(vertical = 6.dp).height(90.dp),
                            )
                        }
                    }
                  }
                }
            }
            }
            Spacer(Modifier.height(12.dp))
            if (sortieren) {
                PergamentKnopf("FERTIG", { sortieren = false }, betont = true)
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PergamentKnopf("+  ZUTAT", { zeilen += ZutatZeile() })
                    PergamentKnopf("+  ÜBERSCHRIFT", { zeilen += ZutatZeile(ueberschrift = true) })
                    if (zeilen.size > 1) PergamentKnopf("↕  REIHENFOLGE", { sortieren = true })
                }
            }
            Spacer(Modifier.height(28.dp))

            Abschnitt("Fotos")
            FotosBearbeiten(fotos)
            Spacer(Modifier.height(28.dp))

            if (originale.isNotEmpty()) {
                Abschnitt(if (originale.size == 1) "Originalseite" else "Originalseiten")
                Hinweistext("Die abfotografierte Vorlage, z. B. die handgeschriebene Karte. Kommt auch in die Prachtedition.")
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    originale.toList().forEach { f ->
                        Box(Modifier.size(width = 96.dp, height = 124.dp)) {
                            Foto(f, Modifier.fillMaxSize().border(1.dp, GoldDunkel))
                            Text(
                                "✕",
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .clip(CircleShape)
                                    .background(Tinte.copy(alpha = 0.7f))
                                    .clickable { originale.remove(f) }
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                style = TextStyle(color = PergamentHell, fontSize = 14.sp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(28.dp))
            }

            Abschnitt("Zubereitung")
            Text(
                "Jede neue Zeile wird ein eigener Schritt.",
                modifier = Modifier.fillMaxWidth(),
                style = TextStyle(color = TinteHell, fontFamily = BuchSchrift, fontStyle = FontStyle.Italic, fontSize = 15.sp),
            )
            LinienFeld(
                zubereitung, { zubereitung = it }, "Zwiebeln fein hacken …", Modifier.fillMaxWidth(),
                einzeilig = false, minZeilen = 5, markiert = unsicher,
            )
            Spacer(Modifier.height(28.dp))

            Abschnitt("Notiz")
            LinienFeld(
                notiz, { notiz = it }, "Tipps, Erinnerungen, Geschichten …", Modifier.fillMaxWidth(),
                einzeilig = false, minZeilen = 3, markiert = unsicher,
            )
            Spacer(Modifier.height(24.dp))

            Row(
                Modifier.fillMaxWidth().clickable { original = !original },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = original,
                    onCheckedChange = { original = it },
                    colors = CheckboxDefaults.colors(
                        checkedColor = Siegelrot,
                        uncheckedColor = TinteHell,
                        checkmarkColor = PergamentHell,
                    ),
                )
                Column(Modifier.weight(1f)) {
                    Text("Als Originalrezept schützen", style = fliesstext)
                    Text(
                        "Ändern und Löschen nur nach doppelter Bestätigung.",
                        style = TextStyle(color = TinteHell, fontFamily = BuchSchrift, fontStyle = FontStyle.Italic, fontSize = 15.sp),
                    )
                }
            }

            fehler?.let {
                Spacer(Modifier.height(16.dp))
                Text(it, style = fliesstext.copy(color = Siegelrot, textAlign = TextAlign.Center))
            }
            Spacer(Modifier.height(24.dp))
            PergamentKnopf(
                if (speichert) "WIRD EINGETRAGEN …" else "INS BUCH SCHREIBEN",
                { speichern() },
                Modifier.fillMaxWidth(),
                betont = true,
            )
            if (entwurf?.stapelInfo != null) {
                Spacer(Modifier.height(10.dp))
                PergamentKnopf("ÜBERSPRINGEN", {
                    if (!speichert) onUeberspringen()
                }, Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(12.dp))
        }

        if (verwerfenFragen) {
            PergamentDialog(
                titel = "Änderungen verwerfen?",
                text = "Was du eingetragen hast, wird nicht gespeichert.",
                knoepfe = listOf(
                    DialogKnopf("VERWERFEN") { verwerfenFragen = false; verwerfen() },
                    DialogKnopf("WEITERSCHREIBEN", betont = true) { verwerfenFragen = false },
                ),
                onSchliessen = { verwerfenFragen = false },
            )
        }
    }
}

// ---------------------------------------------------------------- Bausteine

@Composable
internal fun ZurueckKnopf(text: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth()) {
        TextButton(onClick = onClick) {
            Text(
                if (design.oberflaeche != null) "‹  Zurück" else text,
                style = TextStyle(color = Tinte, fontFamily = KapitelSchrift, fontSize = 13.sp, letterSpacing = 2.sp),
            )
        }
    }
}

@Composable
internal fun Abschnitt(text: String) {
    Text(
        text.uppercase(),
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        style = TextStyle(color = TinteHell, fontFamily = KapitelSchrift, fontSize = 14.sp, letterSpacing = 2.sp),
    )
}

@Composable
internal fun FeldTitel(text: String, modifier: Modifier = Modifier.fillMaxWidth()) {
    Text(
        text.uppercase(),
        modifier = modifier,
        style = TextStyle(color = TinteHell, fontFamily = KapitelSchrift, fontSize = 11.sp, letterSpacing = 1.5.sp),
    )
}

/** Eingabefeld wie eine Schreiblinie auf Papier. */
@Composable
internal fun LinienFeld(
    wert: String,
    onWert: (String) -> Unit,
    platzhalter: String,
    modifier: Modifier = Modifier,
    stil: TextStyle = fliesstext,
    einzeilig: Boolean = true,
    minZeilen: Int = 1,
    fehler: Boolean = false,
    tastatur: KeyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
    verdeckt: Boolean = false,
    /** Unsicher erkannte Wörter, die farbig markiert werden. */
    markiert: Set<String> = emptySet(),
) {
    BasicTextField(
        value = wert,
        onValueChange = onWert,
        modifier = modifier,
        textStyle = stil.copy(color = Tinte),
        singleLine = einzeilig,
        minLines = if (einzeilig) 1 else minZeilen,
        keyboardOptions = tastatur,
        cursorBrush = SolidColor(Tinte),
        visualTransformation = when {
            verdeckt -> PasswordVisualTransformation()
            markiert.isNotEmpty() -> Markierung(markiert, Siegelrot)
            else -> VisualTransformation.None
        },
        decorationBox = { feld ->
            Box(
                Modifier
                    .drawBehind {
                        drawLine(
                            color = if (fehler) Siegelrot else TinteHell.copy(alpha = 0.5f),
                            start = Offset(0f, size.height),
                            end = Offset(size.width, size.height),
                            strokeWidth = (if (fehler) 2 else 1).dp.toPx(),
                        )
                    }
                    .padding(vertical = 8.dp),
            ) {
                if (wert.isEmpty()) {
                    Text(
                        platzhalter,
                        maxLines = if (einzeilig) 1 else Int.MAX_VALUE,
                        style = stil.copy(color = TinteHell.copy(alpha = 0.45f), fontStyle = FontStyle.Italic),
                    )
                }
                feld()
            }
        },
    )
}

@Composable
internal fun PergamentKnopf(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    betont: Boolean = false,
) {
    val modern = design.oberflaeche != null
    val form = RoundedCornerShape(if (modern) 14.dp else 3.dp)
    Box(
        modifier = modifier
            .clip(form)
            .background(if (betont) Siegelrot else Color.Transparent)
            .border(1.dp, if (betont) Siegelrot else Tinte.copy(alpha = if (modern) 0.25f else 0.7f), form)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = if (modern) 14.dp else 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = TextStyle(
                color = if (betont) (if (modern) design.aufAkzent else PergamentHell) else Tinte,
                fontFamily = KapitelSchrift,
                fontSize = if (modern) 14.sp else 13.sp,
                letterSpacing = if (modern) 0.5.sp else 1.5.sp,
                textAlign = TextAlign.Center,
            ),
        )
    }
}

internal class DialogKnopf(val text: String, val betont: Boolean = false, val aktion: () -> Unit)

@Composable
internal fun PergamentDialog(
    titel: String,
    text: String,
    knoepfe: List<DialogKnopf>,
    onSchliessen: () -> Unit,
) {
    Dialog(onDismissRequest = onSchliessen) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (design.oberflaeche != null) {
                        Modifier.clip(RoundedCornerShape(24.dp)).background(PergamentHell)
                    } else {
                        Modifier.pergamentTextur().border(1.dp, GoldDunkel)
                    },
                )
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                titel,
                style = TextStyle(color = Tinte, fontFamily = KapitelSchrift, fontSize = 20.sp, textAlign = TextAlign.Center),
            )
            Spacer(Modifier.height(4.dp))
            OrnamentTrenner(Modifier.padding(horizontal = 8.dp))
            Spacer(Modifier.height(12.dp))
            Text(text, style = fliesstext.copy(textAlign = TextAlign.Center))
            Spacer(Modifier.height(20.dp))
            knoepfe.forEach { k ->
                PergamentKnopf(k.text, k.aktion, Modifier.fillMaxWidth(), betont = k.betont)
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

/** Zwischenüberschrift in der Zutatenliste, z. B. „Für den Boden“. */
@Composable
internal fun ZwischenUeberschrift(text: String, oben: Boolean) {
    Text(
        text,
        modifier = Modifier.fillMaxWidth().padding(top = if (oben) 14.dp else 2.dp, bottom = 4.dp),
        style = fliesstext.copy(color = Siegelrot, fontStyle = FontStyle.Italic, fontSize = 19.sp),
    )
}

/** Reihenfolge ändern: jede Zeile mit großen Pfeilen nach oben und unten. */
@Composable
private fun ZutatenSortieren(zeilen: SnapshotStateList<ZutatZeile>) {
    Text(
        "Mit den Pfeilen verschiebst du Zutaten und Überschriften.",
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        style = TextStyle(color = TinteHell, fontFamily = BuchSchrift, fontStyle = FontStyle.Italic, fontSize = 15.sp),
    )
    zeilen.forEachIndexed { i, z ->
        key(z) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val text = if (z.ueberschrift) {
                    z.name.ifBlank { "(Überschrift)" }
                } else {
                    listOf(z.menge.trim(), z.einheit.trim(), z.name.trim().ifBlank { "(leer)" })
                        .filter { it.isNotEmpty() }.joinToString(" ")
                }
                Text(
                    text,
                    modifier = Modifier.weight(1f),
                    style = if (z.ueberschrift) {
                        fliesstext.copy(color = Siegelrot, fontStyle = FontStyle.Italic)
                    } else {
                        fliesstext.copy(fontSize = 17.sp)
                    },
                )
                Pfeil("▲", aktiv = i > 0) { zeilen.add(i - 1, zeilen.removeAt(i)) }
                Pfeil("▼", aktiv = i < zeilen.lastIndex) { zeilen.add(i + 1, zeilen.removeAt(i)) }
            }
            HorizontalDivider(color = Tinte.copy(alpha = 0.10f))
        }
    }
}

@Composable
private fun Pfeil(zeichen: String, aktiv: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .clickable(enabled = aktiv, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(zeichen, style = TextStyle(color = if (aktiv) Tinte else Tinte.copy(alpha = 0.2f), fontSize = 18.sp))
    }
}
