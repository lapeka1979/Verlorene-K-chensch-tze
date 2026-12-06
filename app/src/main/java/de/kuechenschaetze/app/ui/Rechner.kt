package de.kuechenschaetze.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.kuechenschaetze.app.daten.EierModus
import de.kuechenschaetze.app.daten.Einstellungen
import de.kuechenschaetze.app.daten.KuechenDatenbank
import de.kuechenschaetze.app.daten.Sortierung
import de.kuechenschaetze.app.daten.faktorPersonen
import de.kuechenschaetze.app.daten.faktorZutat
import de.kuechenschaetze.app.daten.mengeLesen
import de.kuechenschaetze.app.daten.mengeSchreiben
import de.kuechenschaetze.app.daten.umrechnen
import java.util.Locale

/** Kapitel II: erst ein Rezept wählen, dann umrechnen. */
@Composable
fun RechnerKapitel(onZurueck: () -> Unit) {
    val context = LocalContext.current
    val dao = remember(context) { KuechenDatenbank.get(context).rezepte() }
    var gewaehlt by rememberSaveable { mutableStateOf<Long?>(null) }
    val id = gewaehlt
    if (id != null) {
        RechnerSeite(id = id, zurueckText = "‹  REZEPT WÄHLEN", onZurueck = { gewaehlt = null })
        return
    }
    val rezepte by remember(dao) { dao.alleRezepte() }.collectAsState(initial = null)
    Buchseite {
        ZurueckKnopf("‹  INHALT", onZurueck)
        KapitelKopf("Kapitel II", "Zutatenrechner")
        Text(
            "Wähle ein Rezept. Dann rechnest du es auf eine andere Personenzahl um – " +
                "oder auf die Menge einer Zutat, die du gerade da hast.",
            style = fliesstext.copy(fontStyle = FontStyle.Italic, textAlign = TextAlign.Center),
        )
        Spacer(Modifier.height(20.dp))
        val liste = rezepte
        if (liste != null && liste.isEmpty()) {
            Text("Im Buch steht noch kein Rezept.", style = fliesstext.copy(fontStyle = FontStyle.Italic))
        }
        liste?.forEach { r ->
            Row(
                Modifier.fillMaxWidth().clickable { gewaehlt = r.id }.padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(r.titel, style = fliesstext.copy(fontSize = 20.sp))
                    Text(
                        "für ${r.portionen} ${if (r.portionen == 1) "Person" else "Personen"}",
                        style = TextStyle(color = TinteHell, fontFamily = BuchSchrift, fontStyle = FontStyle.Italic, fontSize = 15.sp),
                    )
                }
                Text("›", style = TextStyle(color = TinteHell, fontFamily = BuchSchrift, fontSize = 28.sp))
            }
            HorizontalDivider(color = Tinte.copy(alpha = 0.12f))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RechnerSeite(id: Long, zurueckText: String, onZurueck: () -> Unit) {
    val context = LocalContext.current
    val dao = remember(context) { KuechenDatenbank.get(context).rezepte() }
    val einstellungen = remember(context) { Einstellungen(context) }
    val daten by remember(id) { dao.beobachteRezept(id) }.collectAsState(initial = null)

    var nachZutat by rememberSaveable { mutableStateOf(false) }
    var personen by rememberSaveable { mutableStateOf(0) }
    var zutatPosition by rememberSaveable { mutableStateOf<Int?>(null) }
    var vorhanden by rememberSaveable { mutableStateOf("") }
    var eier by remember { mutableStateOf(einstellungen.eierModus) }
    var sortierung by remember { mutableStateOf(einstellungen.sortierung) }

    BackHandler(onBack = onZurueck)

    val d = daten
    LaunchedEffect(d?.rezept?.id) {
        if (d != null && personen == 0) personen = d.rezept.portionen
    }

    Buchseite {
        ZurueckKnopf(zurueckText, onZurueck)
        if (d == null) return@Buchseite
        val r = d.rezept
        val zutaten = d.zutaten.sortedBy { it.position }
        KapitelKopf("Zutatenrechner", r.titel)

        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
            AuswahlChip("Nach Personen", !nachZutat) { nachZutat = false }
            AuswahlChip("Nach einer Zutat", nachZutat) { nachZutat = true }
        }
        Spacer(Modifier.height(20.dp))

        val faktor: Double
        if (!nachZutat) {
            val p = personen.coerceAtLeast(1)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                PergamentKnopf("−", { if (personen > 1) personen-- })
                Text(
                    "$p",
                    modifier = Modifier.width(64.dp),
                    style = TextStyle(color = Siegelrot, fontFamily = TitelSchrift, fontSize = 40.sp, textAlign = TextAlign.Center),
                )
                PergamentKnopf("+", { if (personen < 99) personen++ })
            }
            Text(
                "${if (p == 1) "Person" else "Personen"} · im Rezept: ${r.portionen}",
                style = TextStyle(color = TinteHell, fontFamily = BuchSchrift, fontStyle = FontStyle.Italic, fontSize = 16.sp),
            )
            faktor = faktorPersonen(r.portionen, p)
        } else {
            val mitMenge = zutaten.filter { it.menge != null && it.menge > 0 }
            if (mitMenge.isEmpty()) {
                Text("In diesem Rezept haben die Zutaten keine Mengen.", style = fliesstext.copy(fontStyle = FontStyle.Italic))
                faktor = 1.0
            } else {
                FeldTitel("Von welcher Zutat hast du wie viel?")
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    mitMenge.forEach { z ->
                        AuswahlChip(z.name, zutatPosition == z.position) {
                            zutatPosition = z.position
                            vorhanden = ""
                        }
                    }
                }
                val gewaehlt = mitMenge.firstOrNull { it.position == zutatPosition }
                if (gewaehlt != null) {
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Ich habe", style = fliesstext)
                        LinienFeld(
                            vorhanden, { vorhanden = it }, mengeSchreiben(gewaehlt.menge!!), Modifier.width(90.dp),
                            tastatur = KeyboardOptions(keyboardType = KeyboardType.Text),
                            fehler = vorhanden.isNotBlank() && mengeLesen(vorhanden) == null,
                        )
                        Text("${gewaehlt.einheit} ${gewaehlt.name}".trim(), style = fliesstext)
                    }
                    Text(
                        "Im Rezept: ${mengeSchreiben(gewaehlt.menge!!)} ${gewaehlt.einheit}".trim(),
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        style = TextStyle(color = TinteHell, fontFamily = BuchSchrift, fontStyle = FontStyle.Italic, fontSize = 15.sp),
                    )
                }
                val menge = mengeLesen(vorhanden)
                faktor = if (gewaehlt != null && menge != null) faktorZutat(gewaehlt.menge!!, menge) else 1.0
            }
        }

        Spacer(Modifier.height(16.dp))
        OrnamentTrenner(Modifier.padding(horizontal = 12.dp))
        Spacer(Modifier.height(10.dp))
        val faktorText = String.format(Locale.GERMANY, "%.2f", faktor).trimEnd('0').trimEnd(',')
        val personenNeu = r.portionen * faktor
        Text(
            "× $faktorText  ·  reicht für etwa ${mengeSchreiben(personenNeu)} ${if (personenNeu in 0.0..1.0) "Person" else "Personen"}",
            style = TextStyle(color = TinteHell, fontFamily = KapitelSchrift, fontSize = 13.sp, textAlign = TextAlign.Center),
        )
        Spacer(Modifier.height(14.dp))

        val ergebnis = umrechnen(zutaten, faktor, eier, sortierung)
        ergebnis.forEachIndexed { i, u ->
            if (u.zutat.istUeberschrift) {
                ZwischenUeberschrift(u.zutat.name, oben = i > 0)
                return@forEachIndexed
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Text(
                    listOfNotNull(u.menge?.let { mengeSchreiben(it) }, u.einheit.ifBlank { null }).joinToString(" "),
                    modifier = Modifier.width(110.dp).padding(end = 14.dp),
                    style = fliesstext.copy(color = Siegelrot, textAlign = TextAlign.End, fontSize = 20.sp),
                )
                Column(Modifier.weight(1f)) {
                    Text(u.zutat.name, style = fliesstext.copy(fontSize = 20.sp))
                    if (u.gerundet && u.genau != null) {
                        Text(
                            "gerundet, genau wären ${String.format(Locale.GERMANY, "%.1f", u.genau)}",
                            style = TextStyle(color = TinteHell, fontFamily = BuchSchrift, fontStyle = FontStyle.Italic, fontSize = 14.sp),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(26.dp))
        Abschnitt("Eier")
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            EierModus.entries.forEach { m ->
                AuswahlChip(m.text, eier == m) {
                    eier = m
                    einstellungen.eierModus = m
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Abschnitt("Reihenfolge")
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Sortierung.entries.forEach { s ->
                AuswahlChip(s.text, sortierung == s) {
                    sortierung = s
                    einstellungen.sortierung = s
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "Das Rezept selbst bleibt unverändert.",
            style = TextStyle(color = TinteHell, fontFamily = BuchSchrift, fontStyle = FontStyle.Italic, fontSize = 14.sp),
        )
    }
}

/** Überschrift einer Kapitelseite. */
@Composable
fun KapitelKopf(oberzeile: String, titel: String) {
    Spacer(Modifier.height(8.dp))
    Text(
        oberzeile,
        style = TextStyle(color = Siegelrot, fontFamily = KapitelSchrift, fontSize = 15.sp, letterSpacing = 2.sp, textAlign = TextAlign.Center),
    )
    Text(titel, style = seitenTitel.copy(fontSize = if (titel.length > 18) 26.sp else 32.sp, lineHeight = 36.sp))
    Spacer(Modifier.height(6.dp))
    OrnamentTrenner(Modifier.padding(horizontal = 12.dp))
    Spacer(Modifier.height(18.dp))
}
