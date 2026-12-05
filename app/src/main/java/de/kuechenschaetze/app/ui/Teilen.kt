package de.kuechenschaetze.app.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.kuechenschaetze.app.daten.Buchdienste
import de.kuechenschaetze.app.daten.ImportEintrag
import de.kuechenschaetze.app.daten.ImportStatus
import de.kuechenschaetze.app.daten.ImportWahl
import de.kuechenschaetze.app.daten.PAKET_ENDUNG
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Kapitel IV: Rezepte als .kuchenschatz-Datei sichern, teilen und einlesen. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeilenKapitel(onZurueck: () -> Unit) {
    val context = LocalContext.current
    val dienste = remember(context) { Buchdienste(context) }
    val scope = rememberCoroutineScope()
    var arbeitet by remember { mutableStateOf(false) }
    var eintraege by remember { mutableStateOf<List<ImportEintrag>?>(null) }
    val wahl = remember { mutableStateMapOf<String, ImportWahl>() }
    var nachfragen by remember { mutableStateOf(false) }

    val heute = SimpleDateFormat("yyyy-MM-dd", Locale.GERMANY).format(Date())

    val sichern = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        arbeitet = true
        scope.launch {
            val ergebnis = runCatching { dienste.exportieren(context.contentResolver.openOutputStream(uri)!!) }
            arbeitet = false
            meldung(
                context,
                ergebnis.fold({ "$it ${if (it == 1) "Rezept" else "Rezepte"} gesichert." }, { "Die Sicherung ist fehlgeschlagen." }),
            )
        }
    }
    val einlesen = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        arbeitet = true
        scope.launch {
            val ergebnis = runCatching { dienste.importVorbereiten(context.contentResolver.openInputStream(uri)!!) }
            arbeitet = false
            ergebnis.onSuccess { liste ->
                wahl.clear()
                liste.forEach { wahl[it.paket.rezept.uid] = it.vorschlag }
                eintraege = liste
                if (liste.isEmpty()) meldung(context, "In der Datei steht kein Rezept.")
            }.onFailure { meldung(context, it.message ?: "Die Datei ließ sich nicht lesen.") }
        }
    }

    fun importStarten() {
        val liste = eintraege ?: return
        arbeitet = true
        scope.launch {
            val ergebnis = runCatching {
                dienste.importAnwenden(liste.map { it to (wahl[it.paket.rezept.uid] ?: ImportWahl.BEHALTEN) })
            }
            arbeitet = false
            ergebnis.onSuccess {
                meldung(context, "$it ${if (it == 1) "Rezept" else "Rezepte"} ins Buch übernommen.")
                eintraege = null
            }.onFailure { meldung(context, "Der Import ist fehlgeschlagen.") }
        }
    }

    val liste = eintraege
    BackHandler(enabled = liste != null) { eintraege = null }

    Buchseite {
        if (liste == null) {
            ZurueckKnopf("‹  INHALT", onZurueck)
            KapitelKopf("Kapitel IV", "Teilen & Sichern")

            Abschnitt("Sichern")
            Text(
                "Speichert alle Rezepte mit Fotos in eine .$PAKET_ENDUNG-Datei, z. B. auf eine Speicherkarte oder den PC.",
                modifier = Modifier.fillMaxWidth(),
                style = fliesstext,
            )
            Spacer(Modifier.height(12.dp))
            PergamentKnopf("ALLE REZEPTE SICHERN", { sichern.launch("Kuechenschaetze-$heute.$PAKET_ENDUNG") }, betont = true)
            Spacer(Modifier.height(28.dp))

            Abschnitt("Weitergeben")
            Text(
                "Schickt das ganze Buch per Messenger, E-Mail oder Bluetooth. Einzelne Rezepte teilst du in der Rezeptansicht.",
                modifier = Modifier.fillMaxWidth(),
                style = fliesstext,
            )
            Spacer(Modifier.height(12.dp))
            PergamentKnopf("GANZES BUCH TEILEN", {
                arbeitet = true
                scope.launch {
                    val datei = File(teilenOrdner(context), "Kuechenschaetze-$heute.$PAKET_ENDUNG")
                    val ok = runCatching { dienste.exportieren(datei.outputStream()) }.isSuccess
                    arbeitet = false
                    if (ok) dateiTeilen(context, datei, "application/octet-stream", "Verlorene Küchenschätze")
                    else meldung(context, "Das Buch konnte nicht vorbereitet werden.")
                }
            })
            Spacer(Modifier.height(28.dp))

            Abschnitt("Einlesen")
            Text(
                "Liest eine .$PAKET_ENDUNG-Datei ein. Vorher siehst du, welche Rezepte neu sind und wo es " +
                    "Unterschiede gibt – und entscheidest selbst.",
                modifier = Modifier.fillMaxWidth(),
                style = fliesstext,
            )
            Spacer(Modifier.height(12.dp))
            PergamentKnopf("DATEI EINLESEN", { einlesen.launch(arrayOf("*/*")) })

            if (arbeitet) {
                Spacer(Modifier.height(20.dp))
                Text("Einen Moment …", style = fliesstext.copy(fontStyle = FontStyle.Italic))
            }
        } else {
            ZurueckKnopf("‹  ABBRECHEN", { eintraege = null })
            KapitelKopf("Einlesen", "Was soll passieren?")
            liste.forEach { e ->
                val uid = e.paket.rezept.uid
                Text(e.paket.rezept.titel, modifier = Modifier.fillMaxWidth(), style = fliesstext.copy(fontSize = 20.sp))
                val hinweis = buildString {
                    append(e.status.text)
                    if (e.status == ImportStatus.GEAENDERT && e.lokal != null) {
                        append(if (e.paket.rezept.geaendert > e.lokal.geaendert) " – die Datei ist neuer" else " – deins ist neuer")
                    }
                    if (e.lokal?.istOriginal == true && e.status != ImportStatus.NEU) append(" · dein Rezept ist ein Original")
                }
                Text(
                    hinweis,
                    modifier = Modifier.fillMaxWidth(),
                    style = TextStyle(color = TinteHell, fontFamily = BuchSchrift, fontStyle = FontStyle.Italic, fontSize = 15.sp),
                )
                Spacer(Modifier.height(8.dp))
                if (e.status != ImportStatus.GLEICH) {
                    val moeglich = when (e.status) {
                        ImportStatus.NEU -> listOf(ImportWahl.UEBERNEHMEN to "Übernehmen", ImportWahl.BEHALTEN to "Weglassen")
                        else -> listOf(
                            ImportWahl.BEHALTEN to "Meins behalten",
                            ImportWahl.UEBERNEHMEN to "Durch Datei ersetzen",
                            ImportWahl.BEIDE to "Beide behalten",
                        )
                    }
                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        moeglich.forEach { (w, text) -> AuswahlChip(text, wahl[uid] == w) { wahl[uid] = w } }
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 12.dp), color = Tinte.copy(alpha = 0.12f))
            }
            val ersetzteOriginale = liste.count {
                it.lokal?.istOriginal == true && it.status != ImportStatus.NEU && wahl[it.paket.rezept.uid] == ImportWahl.UEBERNEHMEN
            }
            Spacer(Modifier.height(8.dp))
            PergamentKnopf(if (arbeitet) "WIRD EINGELESEN …" else "IMPORT STARTEN", {
                if (arbeitet) return@PergamentKnopf
                if (ersetzteOriginale > 0) nachfragen = true else importStarten()
            }, Modifier.fillMaxWidth(), betont = true)

            if (nachfragen) {
                PergamentDialog(
                    titel = "Originale ersetzen?",
                    text = "$ersetzteOriginale ${if (ersetzteOriginale == 1) "Originalrezept wird" else "Originalrezepte werden"} " +
                        "durch die Fassung aus der Datei ersetzt. Das lässt sich nicht rückgängig machen.",
                    knoepfe = listOf(
                        DialogKnopf("JA, ERSETZEN") { nachfragen = false; importStarten() },
                        DialogKnopf("NEIN", betont = true) { nachfragen = false },
                    ),
                    onSchliessen = { nachfragen = false },
                )
            }
        }
    }
}
