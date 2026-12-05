package de.kuechenschaetze.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.kuechenschaetze.app.daten.AbgleichAktion
import de.kuechenschaetze.app.daten.Buchdienste
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Gruen = Color(0xFF2E7D32)
private val Rot = Color(0xFFC62828)

/** Kapitel V: Abgleich über die FRITZ!Box – nur auf Knopfdruck, nie automatisch. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AbgleichKapitel(onZurueck: () -> Unit) {
    val context = LocalContext.current
    val dienste = remember(context) { Buchdienste(context) }
    val e = dienste.einstellungen
    val scope = rememberCoroutineScope()

    var adresse by remember { mutableStateOf(e.fritzAdresse) }
    var benutzer by remember { mutableStateOf(e.fritzBenutzer) }
    var passwort by remember { mutableStateOf(e.fritzPasswort) }
    var ordner by remember { mutableStateOf(e.fritzOrdner) }

    var arbeitet by remember { mutableStateOf<String?>(null) }
    var fehler by remember { mutableStateOf<String?>(null) }
    var vorbereitung by remember { mutableStateOf<Buchdienste.AbgleichVorbereitung?>(null) }
    val konfliktWahl = remember { mutableStateMapOf<String, AbgleichAktion>() }
    var letzter by remember { mutableStateOf(e.letzterAbgleich) }

    fun speichernEinstellungen() {
        e.fritzAdresse = adresse.trim().ifBlank { "fritz.box" }
        e.fritzBenutzer = benutzer.trim()
        e.fritzPasswort = passwort
        e.fritzOrdner = ordner.trim().ifBlank { "Kuechenschaetze" }
    }

    fun pruefen() {
        speichernEinstellungen()
        fehler = null
        arbeitet = "Verbinde mit der FRITZ!Box …"
        scope.launch {
            runCatching { dienste.abgleichPruefen() }
                .onSuccess {
                    vorbereitung = it
                    konfliktWahl.clear()
                }
                .onFailure {
                    vorbereitung = null
                    fehler = it.message ?: "Unbekannter Fehler."
                }
            arbeitet = null
        }
    }

    fun abgleichen() {
        val v = vorbereitung ?: return
        fehler = null
        arbeitet = "Gleiche ab …"
        scope.launch {
            runCatching { dienste.abgleichAusfuehren(v, konfliktWahl.toMap()) }
                .onSuccess {
                    letzter = e.letzterAbgleich
                    meldung(context, "Abgleich abgeschlossen.")
                    arbeitet = null
                    pruefen()
                }
                .onFailure {
                    fehler = it.message ?: "Unbekannter Fehler."
                    arbeitet = null
                }
        }
    }

    Buchseite {
        ZurueckKnopf("‹  INHALT", onZurueck)
        KapitelKopf("Kapitel V", "Abgleich")

        // ---- Ampel
        val v = vorbereitung
        val (farbe, text) = when {
            fehler != null -> Rot to "Keine Verbindung"
            v == null -> TinteHell.copy(alpha = 0.4f) to "Noch nicht geprüft"
            v.plan.isEmpty() -> Gruen to "Alles gleich – Handy und FRITZ!Box stimmen überein"
            else -> Rot to "${v.plan.size} ${if (v.plan.size == 1) "Unterschied" else "Unterschiede"}"
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                Modifier
                    .size(34.dp)
                    .background(farbe, CircleShape)
                    .border(2.dp, GoldDunkel, CircleShape),
            )
            Text(text, modifier = Modifier.weight(1f), style = fliesstext)
        }
        if (letzter > 0) {
            Spacer(Modifier.height(6.dp))
            Text(
                "Zuletzt abgeglichen: " + SimpleDateFormat("dd.MM.yyyy, HH:mm", Locale.GERMANY).format(Date(letzter)) + " Uhr",
                modifier = Modifier.fillMaxWidth(),
                style = TextStyle(color = TinteHell, fontFamily = BuchSchrift, fontStyle = FontStyle.Italic, fontSize = 15.sp),
            )
        }
        fehler?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, modifier = Modifier.fillMaxWidth(), style = fliesstext.copy(color = Siegelrot))
        }
        arbeitet?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, modifier = Modifier.fillMaxWidth(), style = fliesstext.copy(fontStyle = FontStyle.Italic))
        }

        // ---- Unterschiede
        if (v != null && v.plan.isNotEmpty()) {
            Spacer(Modifier.height(18.dp))
            Abschnitt("Was passiert beim Abgleich")
            v.plan.forEach { s ->
                Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    Text(s.titel, style = fliesstext)
                    if (s.aktion == AbgleichAktion.KONFLIKT) {
                        Text(
                            "Auf beiden Seiten geändert – welche Fassung gilt?",
                            style = TextStyle(color = Siegelrot, fontFamily = BuchSchrift, fontStyle = FontStyle.Italic, fontSize = 15.sp),
                        )
                        Spacer(Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AuswahlChip("Vom Handy", konfliktWahl[s.uid] == AbgleichAktion.HOCHLADEN) {
                                konfliktWahl[s.uid] = AbgleichAktion.HOCHLADEN
                            }
                            AuswahlChip("Von der FRITZ!Box", konfliktWahl[s.uid] == AbgleichAktion.HERUNTERLADEN) {
                                konfliktWahl[s.uid] = AbgleichAktion.HERUNTERLADEN
                            }
                        }
                    } else {
                        Text(
                            s.aktion.text,
                            style = TextStyle(color = TinteHell, fontFamily = BuchSchrift, fontStyle = FontStyle.Italic, fontSize = 15.sp),
                        )
                    }
                }
                HorizontalDivider(color = Tinte.copy(alpha = 0.12f))
            }
        }

        // ---- Knöpfe
        Spacer(Modifier.height(20.dp))
        val offeneKonflikte = v?.plan?.count { it.aktion == AbgleichAktion.KONFLIKT && it.uid !in konfliktWahl } ?: 0
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PergamentKnopf("PRÜFEN", { if (arbeitet == null) pruefen() })
            if (v != null && v.plan.isNotEmpty()) {
                PergamentKnopf(
                    if (offeneKonflikte > 0) "ERST WÄHLEN" else "JETZT ABGLEICHEN",
                    { if (arbeitet == null && offeneKonflikte == 0) abgleichen() },
                    betont = offeneKonflikte == 0,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Der Abgleich läuft nur, wenn du ihn hier startest – nie von allein.",
            modifier = Modifier.fillMaxWidth(),
            style = TextStyle(color = TinteHell, fontFamily = BuchSchrift, fontStyle = FontStyle.Italic, fontSize = 14.sp),
        )

        // ---- Zugang
        Spacer(Modifier.height(30.dp))
        Abschnitt("Zugang zur FRITZ!Box")
        val klein = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false)
        FeldTitel("Adresse")
        LinienFeld(adresse, { adresse = it }, "fritz.box", Modifier.fillMaxWidth(), tastatur = klein.copy(keyboardType = KeyboardType.Uri))
        Spacer(Modifier.height(14.dp))
        FeldTitel("FRITZ!Box-Benutzer")
        LinienFeld(benutzer, { benutzer = it }, "z. B. kueche", Modifier.fillMaxWidth(), tastatur = klein)
        Spacer(Modifier.height(14.dp))
        FeldTitel("Passwort")
        LinienFeld(
            passwort, { passwort = it }, "Passwort", Modifier.fillMaxWidth(),
            tastatur = klein.copy(keyboardType = KeyboardType.Password), verdeckt = true,
        )
        Spacer(Modifier.height(14.dp))
        FeldTitel("Ordner auf dem Speicher")
        LinienFeld(ordner, { ordner = it }, "Kuechenschaetze", Modifier.fillMaxWidth(), tastatur = klein)
        Spacer(Modifier.height(18.dp))
        Abschnitt("Einmalig in der FRITZ!Box einrichten")
        listOf(
            "Unter „Heimnetz › USB / Speicher“ einen USB-Stick oder den internen Speicher aktivieren und „Zugriff über FTP“ einschalten.",
            "Unter „System › FRITZ!Box-Benutzer“ einen Benutzer mit dem Recht „Zugang zu NAS-Inhalten“ anlegen.",
            "Auf allen Handys dieselben Zugangsdaten und denselben Ordner eintragen.",
            "Der Abgleich funktioniert im Heimnetz (WLAN der FRITZ!Box).",
        ).forEachIndexed { i, s ->
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                Text("${i + 1}.", modifier = Modifier.padding(end = 10.dp), style = TextStyle(color = Siegelrot, fontFamily = KapitelSchrift, fontSize = 16.sp))
                Text(s, modifier = Modifier.weight(1f), style = fliesstext.copy(fontSize = 17.sp))
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "Die Zugangsdaten bleiben nur auf diesem Gerät.",
            modifier = Modifier.fillMaxWidth(),
            style = TextStyle(color = TinteHell, fontFamily = BuchSchrift, fontStyle = FontStyle.Italic, fontSize = 14.sp),
        )
    }
}
