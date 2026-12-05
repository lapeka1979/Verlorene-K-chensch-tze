package de.kuechenschaetze.app.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.kuechenschaetze.app.daten.BildSpeicher
import de.kuechenschaetze.app.daten.Edition
import de.kuechenschaetze.app.daten.KuechenDatenbank
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Kapitel III: Fotos und PDF-Ausgaben. */
@Composable
fun DruckKapitel(onZurueck: () -> Unit) {
    val context = LocalContext.current
    val dao = remember(context) { KuechenDatenbank.get(context).rezepte() }
    val rezepte by remember(dao) { dao.alleRezepte() }.collectAsState(initial = emptyList())
    val fotoAnzahl by produceState(0) {
        value = withContext(Dispatchers.IO) { BildSpeicher(context).alleBilderAnzahl() }
    }
    val pdf = rememberPdfSpeichern()

    Buchseite {
        ZurueckKnopf("‹  INHALT", onZurueck)
        KapitelKopf("Kapitel III", "Bilder & Druck")

        Abschnitt("Fotos")
        Text(
            "Fotos fügst du beim Bearbeiten eines Rezepts hinzu – aus der Galerie oder direkt mit der Kamera. " +
                "Sie bleiben nur auf diesem Gerät.",
            modifier = Modifier.fillMaxWidth(),
            style = fliesstext,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "Im Buch: $fotoAnzahl ${if (fotoAnzahl == 1) "Foto" else "Fotos"}",
            modifier = Modifier.fillMaxWidth(),
            style = TextStyle(color = TinteHell, fontFamily = BuchSchrift, fontStyle = FontStyle.Italic, fontSize = 16.sp),
        )
        Spacer(Modifier.height(28.dp))

        Abschnitt("Das ganze Buch als PDF")
        if (rezepte.isEmpty()) {
            Text("Sobald Rezepte im Buch stehen, kannst du hier ein PDF erstellen.", style = fliesstext.copy(fontStyle = FontStyle.Italic))
        } else {
            Edition.entries.forEach { e ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .border(1.dp, TinteHell.copy(alpha = 0.35f))
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(e.titel, style = TextStyle(color = Tinte, fontFamily = KapitelSchrift, fontSize = 19.sp))
                    Spacer(Modifier.height(4.dp))
                    Text(
                        e.beschreibung,
                        style = TextStyle(color = TinteHell, fontFamily = BuchSchrift, fontStyle = FontStyle.Italic, fontSize = 16.sp, textAlign = TextAlign.Center),
                    )
                    Spacer(Modifier.height(12.dp))
                    PergamentKnopf("PDF ERSTELLEN", {
                        pdf.speichern(e, "Verlorene Küchenschätze – ${e.titel}.pdf", true) { dao.alleMitZutaten() }
                    }, betont = e == Edition.PRACHT)
                }
            }
            Text(
                "${rezepte.size} ${if (rezepte.size == 1) "Rezept" else "Rezepte"}, mit Titelseite und Inhaltsverzeichnis.",
                style = TextStyle(color = TinteHell, fontFamily = BuchSchrift, fontStyle = FontStyle.Italic, fontSize = 15.sp),
            )
        }
        Spacer(Modifier.height(24.dp))
        Abschnitt("Ein einzelnes Rezept")
        Text(
            "Öffne das Rezept im Kapitel „Rezepte“ und tippe auf „Als PDF“.",
            modifier = Modifier.fillMaxWidth(),
            style = fliesstext,
        )
    }
}
