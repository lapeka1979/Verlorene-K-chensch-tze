package de.kuechenschaetze.app.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.RectF
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.CircleShape
import androidx.core.content.ContextCompat
import de.kuechenschaetze.app.daten.BildSpeicher
import de.kuechenschaetze.app.daten.KorrekturSpeicher
import de.kuechenschaetze.app.daten.LeseZeile
import de.kuechenschaetze.app.daten.RezeptEntwurf
import de.kuechenschaetze.app.daten.Seitenbild
import de.kuechenschaetze.app.daten.Texterkennung
import de.kuechenschaetze.app.daten.editierAbstand
import de.kuechenschaetze.app.daten.korrekturenAnwenden
import de.kuechenschaetze.app.daten.rezeptAusText
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

// ---------------------------------------------------------------- Zustand

/** Eine fotografierte, gerade gezogene Seite und was darauf gelesen wurde. */
class ErfassteSeite(
    /** Die gerade gezogene Seite in Farbe (Vorlage und Originalseite). */
    val datei: File,
    val text: String,
    /** Zeilen mit Lage auf [datei] (0..1). */
    val zeilen: List<LeseZeile>,
    val unsicher: Set<String>,
    /** Nur dieser Bereich wurde gelesen (mehrere Rezepte auf einer Seite). */
    val bereich: RectF? = null,
)

/** Ein erkanntes Rezept, das im Editor geprüft wird. */
class ErkanntesRezept(
    val entwurf: RezeptEntwurf,
    val originale: List<File>,
    val seiten: List<ErfassteSeite>,
    val unsicher: Set<String>,
    /** z. B. „Stapel: Rezept 2 von 7“ oder null */
    val stapelInfo: String? = null,
)

/**
 * Was auf der Erfassen-Seite gerade liegt. Bleibt erhalten, solange Kapitel I offen ist:
 * So lassen sich von einer Seite nacheinander mehrere Rezepte lesen und Stapel abarbeiten.
 */
class ErfassenZustand(private val ordner: File) {
    var text by mutableStateOf(TextFieldValue(""))
    val seiten = mutableStateListOf<ErfassteSeite>()
    var originalBehalten by mutableStateOf(true)
    val stapel = mutableStateListOf<Uri>()
    var stapelGesamt by mutableIntStateOf(0)
    var stapelLaeuft by mutableStateOf(false)
    var stapelGespeichert by mutableIntStateOf(0)
    var hinweis by mutableStateOf<String?>(null)

    fun neueDatei(name: String = "seite"): File {
        ordner.mkdirs()
        return File(ordner, "${name}_${System.nanoTime()}.jpg")
    }

    fun unsicher(): Set<String> = seiten.flatMap { it.unsicher }.toSet()

    fun textAnhaengen(neu: String) {
        val sauber = neu.trim()
        if (sauber.isEmpty()) return
        val alt = text.text
        val zusammen = if (alt.isBlank()) sauber else alt.trimEnd() + "\n\n" + sauber
        text = TextFieldValue(zusammen, TextRange(zusammen.length))
    }

    /** Nach dem Speichern: Text leeren, Seiten bleiben (für weitere Bereiche derselben Seite). */
    fun nachDemSpeichern() {
        text = TextFieldValue("")
        hinweis = if (seiten.isNotEmpty() && stapel.isEmpty()) {
            "Gespeichert. Steht noch ein Rezept auf der Seite? Tippe beim Foto auf „Bereich“."
        } else {
            null
        }
    }

    fun leeren() {
        text = TextFieldValue("")
        seiten.clear()
        stapel.clear()
        stapelGesamt = 0
        stapelGespeichert = 0
        stapelLaeuft = false
        hinweis = null
        ordner.deleteRecursively()
    }

    companion object {
        fun ordner(context: Context) = File(context.cacheDir, "erfassen")
    }
}

/** Teilt eine andere App Text oder Bilder mit Rezeptgold, landen sie hier. */
object Eingang {
    class Geteilt(val text: String?, val bilder: List<Uri>)

    var geteilt by mutableStateOf<Geteilt?>(null)
}

// ---------------------------------------------------------------- Verarbeitung

/** Foto laden → Seite finden (ggf. nachfragen) → gerade ziehen → aufhellen → lesen. Null = abgebrochen. */
private suspend fun seiteLesen(
    context: Context,
    uri: Uri,
    zustand: ErfassenZustand,
    gelernt: Map<String, String>,
    eckenFragen: (suspend (Bitmap, FloatArray) -> FloatArray?)?,
): ErfassteSeite? {
    val bild = withContext(Dispatchers.IO) { Seitenbild.laden(context, uri) }
        ?: throw LeseFehler("Das Bild ließ sich nicht öffnen")
    return seiteAusBild(bild, zustand, gelernt, eckenFragen)
}

/** Fehler mit verständlichem Grund für die Meldung. */
class LeseFehler(grund: String) : Exception(grund)

/** Verständlicher Grund für eine Fehlermeldung. */
internal fun fehlerGrund(t: Throwable): String = when (t) {
    is LeseFehler -> t.message.orEmpty()
    is OutOfMemoryError -> "zu wenig Speicher"
    else -> "${t.javaClass.simpleName}: ${t.message.orEmpty().take(80)}"
}

/** Wie [seiteLesen], aber für ein schon geladenes Bild (z. B. von der eingebauten Kamera). */
private suspend fun seiteAusBild(
    bild: Bitmap,
    zustand: ErfassenZustand,
    gelernt: Map<String, String>,
    eckenFragen: (suspend (Bitmap, FloatArray) -> FloatArray?)?,
): ErfassteSeite? {
    val vorschlag = withContext(Dispatchers.Default) { Seitenbild.eckenFinden(bild) }
    val ecken = if (eckenFragen != null) eckenFragen(bild, vorschlag) ?: return null else vorschlag
    return withContext(Dispatchers.Default) {
        val gerade = Seitenbild.entzerren(bild, ecken)
        bild.recycle()
        val datei = zustand.neueDatei()
        Seitenbild.speichern(gerade, datei)
        val hell = Seitenbild.aufhellen(gerade)
        gerade.recycle()
        try {
            val ergebnis = try {
                Texterkennung.lesen(hell)
            } catch (e: Exception) {
                throw LeseFehler("Die Texterkennung ist fehlgeschlagen (${e.javaClass.simpleName}: ${e.message.orEmpty().take(60)})")
            }
            ErfassteSeite(datei, korrekturenAnwenden(ergebnis.text, gelernt), ergebnis.zeilen, ergebnis.unsicher)
        } finally {
            hell.recycle()
        }
    }
}

/** Liest nur einen Bereich einer Seite; die Zeilen werden auf die ganze Seite umgerechnet. */
private suspend fun bereichLesen(
    context: Context,
    seite: ErfassteSeite,
    bereich: RectF,
    gelernt: Map<String, String>,
): ErfassteSeite = withContext(Dispatchers.Default) {
    val bild = Seitenbild.laden(context, seite.datei) ?: error("Bild nicht lesbar")
    val stueck = Seitenbild.ausschnitt(bild, bereich)
    if (stueck != bild) bild.recycle()
    val hell = Seitenbild.aufhellen(stueck)
    stueck.recycle()
    try {
        val e = Texterkennung.lesen(hell)
        val zeilen = e.zeilen.map { z ->
            val r = z.rahmen
            LeseZeile(
                z.text,
                RectF(
                    bereich.left + r.left * bereich.width(), bereich.top + r.top * bereich.height(),
                    bereich.left + r.right * bereich.width(), bereich.top + r.bottom * bereich.height(),
                ),
            )
        }
        ErfassteSeite(seite.datei, korrekturenAnwenden(e.text, gelernt), zeilen, e.unsicher, bereich)
    } finally {
        hell.recycle()
    }
}

/** Baut aus dem Text und den Seiten das erkannte Rezept (Originalseiten ggf. zugeschnitten). */
private suspend fun auswerten(context: Context, zustand: ErfassenZustand, stapelInfo: String?): ErkanntesRezept {
    val seiten = zustand.seiten.toList()
    val originale = if (!zustand.originalBehalten) {
        emptyList()
    } else {
        withContext(Dispatchers.IO) {
            seiten.mapNotNull { s ->
                val b = s.bereich ?: return@mapNotNull s.datei
                val bild = Seitenbild.laden(context, s.datei) ?: return@mapNotNull null
                val stueck = Seitenbild.ausschnitt(bild, b)
                val ziel = zustand.neueDatei("original")
                val ok = Seitenbild.speichern(stueck, ziel)
                stueck.recycle()
                if (stueck != bild) bild.recycle()
                if (ok) ziel else null
            }
        }
    }
    val entwurf = withContext(Dispatchers.Default) { rezeptAusText(zustand.text.text) }
    return ErkanntesRezept(entwurf, originale, seiten, zustand.unsicher(), stapelInfo)
}

/** Sucht zu einer Textzeile die passende Zeile auf den Fotos. */
internal fun passendeZeile(text: String, seiten: List<ErfassteSeite>): Pair<ErfassteSeite, LeseZeile>? {
    fun norm(s: String) = s.lowercase().filter { it.isLetterOrDigit() }
    val gesucht = norm(text)
    if (gesucht.length < 2) return null
    var bester: Pair<ErfassteSeite, LeseZeile>? = null
    var besterWert = Double.MAX_VALUE
    seiten.forEach { s ->
        s.zeilen.forEach { z ->
            val n = norm(z.text)
            if (n.isEmpty()) return@forEach
            val wert = when {
                n == gesucht -> 0.0
                gesucht.length >= 4 && (n.contains(gesucht) || gesucht.contains(n) && n.length >= 4) -> 0.1
                else -> editierAbstand(n, gesucht).toDouble() / maxOf(n.length, gesucht.length)
            }
            if (wert < besterWert) {
                besterWert = wert
                bester = s to z
            }
        }
    }
    return bester.takeIf { besterWert <= 0.4 }
}

// ---------------------------------------------------------------- Seite

private class EckenAnfrage(val bild: ImageBitmap, val ecken: FloatArray, val antwort: CompletableDeferred<FloatArray?>)

/**
 * Rezept erfassen: Foto einer Rezeptseite (Kamera, Galerie, geteilt) oder eingefügter Text
 * → Seite gerade ziehen → Text auf dem Gerät erkennen → auswerten → im Editor prüfen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RezeptErfassen(
    zustand: ErfassenZustand,
    onZurueck: () -> Unit,
    onAuswerten: (ErkanntesRezept) -> Unit,
) {
    val context = LocalContext.current
    val zwischenablage = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val bilder = remember(context) { BildSpeicher(context) }
    val korrekturen = remember(context) { KorrekturSpeicher(context) }
    var gelerntAnzahl by remember { mutableIntStateOf(korrekturen.alle().size) }
    var liest by remember { mutableStateOf(false) }
    // Pfad statt File, damit er übersteht, wenn Android die App hinter der Kamera-App beendet
    var kameraPfad by rememberSaveable { mutableStateOf<String?>(null) }
    var eckenAnfrage by remember { mutableStateOf<EckenAnfrage?>(null) }
    var bereichFuer by remember { mutableStateOf<Pair<Int, ImageBitmap>?>(null) }

    suspend fun eckenFragen(bild: Bitmap, vorschlag: FloatArray): FloatArray? {
        val antwort = CompletableDeferred<FloatArray?>()
        eckenAnfrage = EckenAnfrage(bild.asImageBitmap(), vorschlag, antwort)
        return antwort.await().also { eckenAnfrage = null }
    }

    fun seiteUebernehmen(ergebnis: Result<ErfassteSeite?>) {
        ergebnis
            .onSuccess { seite ->
                if (seite != null) {
                    zustand.seiten += seite
                    if (seite.text.isBlank()) meldung(context, "Auf dem Foto wurde kein Text gefunden.")
                    zustand.textAnhaengen(seite.text)
                }
            }
            .onFailure { meldung(context, "Das Foto ließ sich nicht lesen: ${fehlerGrund(it)}") }
    }

    /** Liest Fotos nacheinander als Seiten eines Rezepts. */
    fun fotosLesen(uris: List<Uri>, nachher: () -> Unit = {}) {
        if (uris.isEmpty()) return
        liest = true
        zustand.hinweis = null
        scope.launch {
            val gelernt = korrekturen.alle()
            uris.forEach { uri ->
                seiteUebernehmen(runCatching { seiteLesen(context, uri, zustand, gelernt) { b, v -> eckenFragen(b, v) } })
            }
            nachher()
            liest = false
        }
    }

    /** Foto der eingebauten Kamera lesen. */
    fun kamerabildLesen(bild: Bitmap) {
        liest = true
        zustand.hinweis = null
        scope.launch {
            seiteUebernehmen(runCatching { seiteAusBild(bild, zustand, korrekturen.alle()) { b, v -> eckenFragen(b, v) } })
            liest = false
        }
    }

    var kameraOffen by remember { mutableStateOf(false) }
    // Kamera-App des Systems als Ausweg (wird weiter unten belegt; bewusst kein State)
    val systemKameraStarten = remember { arrayOf<() -> Unit>({}) }
    fun systemKamera() = systemKameraStarten[0]()
    val kameraErlaubnis = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { erlaubt ->
        if (erlaubt) kameraOffen = true else systemKamera()
    }

    val galerie = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(6)) { uris ->
        fotosLesen(uris)
    }
    val stapelWahl = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(50)) { uris ->
        if (uris.isNotEmpty()) {
            zustand.leeren()
            zustand.stapel += uris
            zustand.stapelGesamt = uris.size
            zustand.stapelLaeuft = true
        }
    }
    val kamera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val datei = kameraPfad?.let { File(it) }
        kameraPfad = null
        when {
            datei == null -> Unit
            ok && datei.length() > 0 -> fotosLesen(listOf(Uri.fromFile(datei))) { datei.delete() }
            ok -> meldung(context, "Die Kamera-App hat kein Foto geliefert.")
        }
    }
    systemKameraStarten[0] = {
        val datei = bilder.neueEntwurfDatei()
        kameraPfad = datei.path
        try {
            kamera.launch(dateiUri(context, datei))
        } catch (e: Exception) {
            kameraPfad = null
            meldung(context, "Keine Kamera-App gefunden.")
        }
    }

    // Stapel: jedes Foto ist ein eigenes Rezept, ohne Nachfragen nacheinander
    LaunchedEffect(zustand.stapelLaeuft, zustand.stapel.size) {
        if (!zustand.stapelLaeuft || liest) return@LaunchedEffect
        val uri = zustand.stapel.firstOrNull()
        if (uri == null) {
            zustand.stapelLaeuft = false
            meldung(context, "Stapel fertig: ${zustand.stapelGespeichert} von ${zustand.stapelGesamt} Rezepten eingetragen.")
            zustand.leeren()
            return@LaunchedEffect
        }
        liest = true
        zustand.text = TextFieldValue("")
        zustand.seiten.clear()
        val seite = runCatching { seiteLesen(context, uri, zustand, korrekturen.alle(), null) }.getOrNull()
        liest = false
        if (seite == null || seite.text.isBlank()) {
            meldung(context, "Ein Foto im Stapel ließ sich nicht lesen und wird übersprungen.")
            zustand.stapel.remove(uri)
            return@LaunchedEffect
        }
        zustand.seiten += seite
        zustand.textAnhaengen(seite.text)
        val nr = zustand.stapelGesamt - zustand.stapel.size + 1
        onAuswerten(auswerten(context, zustand, "Stapel: Rezept $nr von ${zustand.stapelGesamt}"))
    }

    // Aus einer anderen App geteilt
    LaunchedEffect(Eingang.geteilt) {
        val g = Eingang.geteilt ?: return@LaunchedEffect
        Eingang.geteilt = null
        g.text?.let { zustand.textAnhaengen(it) }
        fotosLesen(g.bilder)
    }

    BackHandler(onBack = onZurueck)

    Buchseite {
        ZurueckKnopf("‹  ALLE REZEPTE", onZurueck)
        Spacer(Modifier.height(8.dp))
        Text("Rezept abschreiben lassen", style = seitenTitel.copy(fontSize = 26.sp))
        Spacer(Modifier.height(6.dp))
        OrnamentTrenner(Modifier.padding(horizontal = 12.dp))
        Spacer(Modifier.height(14.dp))
        Hinweistext(
            "Fotografiere eine Rezeptseite oder füge Text ein, etwa aus einer Videobeschreibung. " +
                "Gelesen wird nur auf diesem Gerät. Gedruckte Schrift klappt gut, Handschrift nur teilweise. " +
                "Danach kannst du alles prüfen und verbessern.",
            zentriert = true,
        )
        Spacer(Modifier.height(18.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PergamentKnopf("FOTO AUFNEHMEN", {
                if (liest) return@PergamentKnopf
                val erlaubt = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                    PackageManager.PERMISSION_GRANTED
                if (erlaubt) kameraOffen = true else kameraErlaubnis.launch(Manifest.permission.CAMERA)
            }, betont = true)
            PergamentKnopf("AUS DER GALERIE", {
                if (!liest) galerie.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            })
            PergamentKnopf("TEXT EINFÜGEN", {
                val eingefuegt = zwischenablage.getText()?.text.orEmpty()
                if (eingefuegt.isBlank()) meldung(context, "In der Zwischenablage ist kein Text.") else zustand.textAnhaengen(eingefuegt)
            })
            PergamentKnopf("STAPEL: VIELE FOTOS", {
                if (!liest) stapelWahl.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            })
        }
        Spacer(Modifier.height(8.dp))
        Hinweistext("Stapel: Jedes Foto wird ein eigenes Rezept, nacheinander zum Prüfen.", zentriert = true)

        if (zustand.stapel.isNotEmpty() && !zustand.stapelLaeuft) {
            Spacer(Modifier.height(16.dp))
            Text(
                "Im Stapel warten noch ${zustand.stapel.size} Fotos.",
                style = fliesstext.copy(textAlign = TextAlign.Center),
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PergamentKnopf("WEITER", { zustand.stapelLaeuft = true }, betont = true)
                PergamentKnopf("STAPEL BEENDEN", { zustand.leeren() })
            }
        }

        if (liest) {
            Spacer(Modifier.height(16.dp))
            if (design.kessel) {
                ZauberkesselSzene(
                    modifier = Modifier.size(130.dp),
                    farben = listOf(Tinte, GoldDunkel, Gold),
                    schattenFarbe = Color.Transparent,
                )
                Spacer(Modifier.height(6.dp))
            }
            Text(
                if (zustand.stapelLaeuft) "Foto ${zustand.stapelGesamt - zustand.stapel.size + 1} von ${zustand.stapelGesamt} wird gelesen …"
                else "Die Seite wird gelesen …",
                style = fliesstext.copy(fontStyle = FontStyle.Italic),
            )
        }
        zustand.hinweis?.let {
            Spacer(Modifier.height(16.dp))
            Text(it, modifier = Modifier.fillMaxWidth(), style = fliesstext.copy(color = Siegelrot, textAlign = TextAlign.Center))
        }

        if (zustand.seiten.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            Abschnitt("Fotografierte Seiten")
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                zustand.seiten.forEachIndexed { i, s ->
                    Box(Modifier.size(width = 96.dp, height = 124.dp)) {
                        Foto(s.datei, Modifier.fillMaxSize().border(if (s.bereich != null) 2.dp else 1.dp, if (s.bereich != null) Siegelrot else GoldDunkel))
                        Text(
                            "✕",
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .clip(CircleShape)
                                .background(Tinte.copy(alpha = 0.7f))
                                .clickable {
                                    zustand.seiten.removeAt(i)
                                    val t = zustand.text.text
                                    if (s.text.isNotBlank() && t.contains(s.text)) {
                                        zustand.text = TextFieldValue(t.replaceFirst(s.text, "").trim())
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                            style = TextStyle(color = PergamentHell, fontSize = 14.sp),
                        )
                        Text(
                            "Bereich",
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(Tinte.copy(alpha = 0.6f))
                                .clickable(enabled = !liest) {
                                    scope.launch {
                                        val b = withContext(Dispatchers.IO) { Seitenbild.laden(context, s.datei, 2000) }
                                        if (b != null) bereichFuer = i to b.asImageBitmap()
                                    }
                                }
                                .padding(vertical = 4.dp),
                            style = TextStyle(color = PergamentHell, fontFamily = BuchSchrift, fontSize = 13.sp, textAlign = TextAlign.Center),
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Hinweistext("„Bereich“: nur einen Teil der Seite lesen, z. B. wenn mehrere Rezepte darauf stehen.")
            Row(
                Modifier.fillMaxWidth().clickable { zustand.originalBehalten = !zustand.originalBehalten },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = zustand.originalBehalten,
                    onCheckedChange = { zustand.originalBehalten = it },
                    colors = CheckboxDefaults.colors(checkedColor = Siegelrot, uncheckedColor = TinteHell, checkmarkColor = PergamentHell),
                )
                Column(Modifier.weight(1f)) {
                    Text("Originalseite beim Rezept aufbewahren", style = fliesstext)
                    Hinweistext("Erscheint auch in der Prachtedition-PDF.")
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        Abschnitt("Gelesener Text")
        val unsicher = zustand.unsicher()
        Hinweistext(
            if (unsicher.isEmpty()) "Hier kannst du schon Fehler verbessern. Mehrere Fotos werden hintereinander angefügt."
            else "Rot unterstrichen: Da war sich die Erkennung unsicher. Tippe in eine Zeile, oben erscheint die Stelle im Foto.",
        )
        Spacer(Modifier.height(8.dp))

        // Vorlage: die Stelle im Foto zur Zeile, in der der Cursor steht
        val zeileText = zustand.text.let { v ->
            val t = v.text
            val pos = v.selection.start.coerceIn(0, t.length)
            val anfang = t.lastIndexOf('\n', (pos - 1).coerceAtLeast(0)).let { if (it < 0 || pos == 0) 0 else it + 1 }
            val ende = t.indexOf('\n', pos).let { if (it < 0) t.length else it }
            if (anfang <= ende) t.substring(anfang, ende) else ""
        }
        val treffer = remember(zeileText, zustand.seiten.size) { passendeZeile(zeileText, zustand.seiten) }
        if (treffer != null) {
            VorlageAusschnitt(treffer.first.datei, treffer.second.rahmen, Modifier.fillMaxWidth().height(110.dp))
            Spacer(Modifier.height(8.dp))
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(300.dp)
                .border(1.dp, TinteHell.copy(alpha = 0.35f))
                .padding(8.dp),
        ) {
            if (zustand.text.text.isEmpty()) {
                Text("Noch nichts gelesen …", style = fliesstext.copy(color = TinteHell.copy(alpha = 0.45f), fontStyle = FontStyle.Italic, fontSize = 17.sp))
            }
            BasicTextField(
                value = zustand.text,
                onValueChange = { zustand.text = it },
                modifier = Modifier.fillMaxSize(),
                textStyle = fliesstext.copy(color = Tinte, fontSize = 17.sp),
                cursorBrush = SolidColor(Tinte),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                visualTransformation = Markierung(unsicher, Siegelrot),
            )
        }
        Spacer(Modifier.height(24.dp))
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            PergamentKnopf(
                "AUSWERTEN UND PRÜFEN",
                {
                    if (liest) return@PergamentKnopf
                    if (zustand.text.text.isBlank()) {
                        meldung(context, "Es gibt noch keinen Text zum Auswerten.")
                    } else {
                        scope.launch { onAuswerten(auswerten(context, zustand, null)) }
                    }
                },
                Modifier.fillMaxWidth(),
                betont = true,
            )
            if (zustand.text.text.isNotBlank() || zustand.seiten.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                PergamentKnopf("NEU BEGINNEN", { if (!liest) zustand.leeren() })
            }
        }

        if (gelerntAnzahl > 0) {
            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Hinweistext(
                    "Gelernte Korrekturen: $gelerntAnzahl (werden beim Lesen automatisch angewendet)",
                    Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                PergamentKnopf("VERGESSEN", {
                    korrekturen.vergessen()
                    gelerntAnzahl = 0
                })
            }
        }
        Spacer(Modifier.height(12.dp))
    }

    if (kameraOffen) {
        ScannerKamera(
            onFoto = {
                kameraOffen = false
                kamerabildLesen(it)
            },
            onFehler = {
                kameraOffen = false
                meldung(context, "$it Ich öffne stattdessen die Kamera-App.")
                systemKamera()
            },
            onAbbrechen = { kameraOffen = false },
        )
    }

    eckenAnfrage?.let { a ->
        EckenWahl(
            bild = a.bild,
            start = a.ecken,
            onFertig = { a.antwort.complete(it) },
            onAbbrechen = { a.antwort.complete(null) },
        )
    }
    bereichFuer?.let { (i, bild) ->
        BereichWahl(
            bild = bild,
            onFertig = { rect ->
                bereichFuer = null
                val seite = zustand.seiten.getOrNull(i) ?: return@BereichWahl
                liest = true
                scope.launch {
                    runCatching { bereichLesen(context, seite, rect, korrekturen.alle()) }
                        .onSuccess { neu ->
                            if (i < zustand.seiten.size) zustand.seiten[i] = neu
                            val t = zustand.text.text
                            val ersetzt = if (seite.text.isNotBlank() && t.contains(seite.text)) t.replaceFirst(seite.text, neu.text) else null
                            if (ersetzt != null) zustand.text = TextFieldValue(ersetzt) else zustand.textAnhaengen(neu.text)
                            zustand.hinweis = null
                        }
                        .onFailure { meldung(context, "Der Bereich ließ sich nicht lesen.") }
                    liest = false
                }
            },
            onAbbrechen = { bereichFuer = null },
        )
    }
}

@Composable
internal fun Hinweistext(text: String, modifier: Modifier = Modifier.fillMaxWidth(), zentriert: Boolean = false) {
    Text(
        text,
        modifier = modifier,
        style = TextStyle(
            color = TinteHell,
            fontFamily = BuchSchrift,
            fontStyle = FontStyle.Italic,
            fontSize = 15.sp,
            textAlign = if (zentriert) TextAlign.Center else TextAlign.Start,
        ),
    )
}
