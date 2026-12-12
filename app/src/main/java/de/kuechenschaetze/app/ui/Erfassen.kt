package de.kuechenschaetze.app.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.kuechenschaetze.app.daten.BildSpeicher
import de.kuechenschaetze.app.daten.RezeptEntwurf
import de.kuechenschaetze.app.daten.Texterkennung
import de.kuechenschaetze.app.daten.rezeptAusText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Rezept erfassen: Foto einer Rezeptseite (Kamera oder Galerie) oder eingefügter Text
 * → Text auf dem Gerät erkennen → auswerten → im Editor prüfen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RezeptErfassen(
    onZurueck: () -> Unit,
    onAuswerten: (RezeptEntwurf, List<File>) -> Unit,
) {
    val context = LocalContext.current
    val zwischenablage = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val bilder = remember(context) { BildSpeicher(context) }
    var text by rememberSaveable { mutableStateOf("") }
    val fotos = remember { mutableStateListOf<File>() }
    var beifuegen by rememberSaveable { mutableStateOf(true) }
    var liest by remember { mutableStateOf(false) }
    var kameraDatei by remember { mutableStateOf<File?>(null) }

    fun textAnhaengen(neu: String) {
        val sauber = neu.trim()
        if (sauber.isEmpty()) {
            meldung(context, "Auf dem Foto wurde kein Text gefunden.")
            return
        }
        text = if (text.isBlank()) sauber else text.trimEnd() + "\n\n" + sauber
    }

    /** Liest ein Foto; danach wird es verkleinert als mögliches Rezeptfoto behalten. */
    fun fotoLesen(uri: Uri, behalten: suspend () -> File?) {
        liest = true
        scope.launch {
            val erkannt = runCatching { withContext(Dispatchers.Default) { Texterkennung.lesen(context, uri) } }
            erkannt.onSuccess { textAnhaengen(it) }
                .onFailure { meldung(context, "Das Foto ließ sich nicht lesen.") }
            withContext(Dispatchers.IO) { behalten() }?.let { fotos += it }
            liest = false
        }
    }

    val galerie = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(4)) { uris ->
        uris.forEach { uri -> fotoLesen(uri) { bilder.ausGalerie(uri) } }
    }
    val kamera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val datei = kameraDatei
        kameraDatei = null
        if (ok && datei != null && datei.length() > 0) {
            fotoLesen(Uri.fromFile(datei)) { if (bilder.kamerafotoVerkleinern(datei)) datei else null }
        }
    }

    fun verlassen() {
        bilder.entwurfAufraeumen()
        onZurueck()
    }
    BackHandler(onBack = { verlassen() })

    Buchseite {
        ZurueckKnopf("‹  ALLE REZEPTE", { verlassen() })
        Spacer(Modifier.height(8.dp))
        Text("Rezept abschreiben lassen", style = seitenTitel.copy(fontSize = 26.sp))
        Spacer(Modifier.height(6.dp))
        OrnamentTrenner(Modifier.padding(horizontal = 12.dp))
        Spacer(Modifier.height(14.dp))
        Text(
            "Fotografiere eine Rezeptseite oder füge Text ein, etwa aus einer Videobeschreibung. " +
                "Gelesen wird nur auf diesem Gerät. Gedruckte Schrift klappt gut, Handschrift nur teilweise. " +
                "Danach kannst du alles prüfen und verbessern.",
            modifier = Modifier.fillMaxWidth(),
            style = TextStyle(
                color = TinteHell,
                fontFamily = BuchSchrift,
                fontStyle = FontStyle.Italic,
                fontSize = 16.sp,
                textAlign = TextAlign.Center,
            ),
        )
        Spacer(Modifier.height(18.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PergamentKnopf("FOTO AUFNEHMEN", {
                if (liest) return@PergamentKnopf
                val datei = bilder.neueEntwurfDatei()
                kameraDatei = datei
                try {
                    kamera.launch(dateiUri(context, datei))
                } catch (e: Exception) {
                    kameraDatei = null
                    meldung(context, "Keine Kamera-App gefunden.")
                }
            }, betont = true)
            PergamentKnopf("AUS DER GALERIE", {
                if (!liest) galerie.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            })
            PergamentKnopf("TEXT EINFÜGEN", {
                val eingefuegt = zwischenablage.getText()?.text.orEmpty()
                if (eingefuegt.isBlank()) {
                    meldung(context, "In der Zwischenablage ist kein Text.")
                } else {
                    text = if (text.isBlank()) eingefuegt.trim() else text.trimEnd() + "\n\n" + eingefuegt.trim()
                }
            })
        }

        if (liest) {
            Spacer(Modifier.height(16.dp))
            Text("Die Seite wird gelesen …", style = fliesstext.copy(fontStyle = FontStyle.Italic))
        }

        if (fotos.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                fotos.forEach { f -> Foto(f, Modifier.size(84.dp).border(1.dp, GoldDunkel)) }
            }
            Row(
                Modifier.fillMaxWidth().clickable { beifuegen = !beifuegen },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = beifuegen,
                    onCheckedChange = { beifuegen = it },
                    colors = CheckboxDefaults.colors(
                        checkedColor = Siegelrot,
                        uncheckedColor = TinteHell,
                        checkmarkColor = PergamentHell,
                    ),
                )
                Text(
                    if (fotos.size == 1) "Foto dem Rezept beifügen" else "Fotos dem Rezept beifügen",
                    style = fliesstext,
                )
            }
        }

        Spacer(Modifier.height(22.dp))
        Abschnitt("Gelesener Text")
        Text(
            "Hier kannst du schon Fehler verbessern. Mehrere Fotos werden hintereinander angefügt.",
            modifier = Modifier.fillMaxWidth(),
            style = TextStyle(color = TinteHell, fontFamily = BuchSchrift, fontStyle = FontStyle.Italic, fontSize = 15.sp),
        )
        LinienFeld(
            text, { text = it }, "Noch nichts gelesen …", Modifier.fillMaxWidth(),
            stil = fliesstext.copy(fontSize = 17.sp),
            einzeilig = false, minZeilen = 8,
            tastatur = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        Spacer(Modifier.height(24.dp))
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            PergamentKnopf(
                "AUSWERTEN UND PRÜFEN",
                {
                    if (liest) return@PergamentKnopf
                    if (text.isBlank()) {
                        meldung(context, "Es gibt noch keinen Text zum Auswerten.")
                    } else {
                        onAuswerten(rezeptAusText(text), if (beifuegen) fotos.toList() else emptyList())
                    }
                },
                Modifier.fillMaxWidth(),
                betont = true,
            )
            if (text.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                PergamentKnopf("TEXT LEEREN", { text = "" })
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}
