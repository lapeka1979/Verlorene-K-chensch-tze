package de.kuechenschaetze.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.kuechenschaetze.app.daten.Einstellungen

/** Kapitel „Einstellungen“: Aussehen des Buches wählen. */
@Composable
fun EinstellungenKapitel(onZurueck: () -> Unit) {
    val context = LocalContext.current
    Buchseite {
        ZurueckKnopf("‹  INHALT", onZurueck)
        KapitelKopf("Kapitel ${Kapitel.EINSTELLUNGEN.roemisch}", "Einstellungen")

        Abschnitt("Schriftgröße")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SCHRIFTGROESSEN.forEach { (name, faktor) ->
                AuswahlChip(name, DesignWahl.schriftGroesse == faktor) {
                    Einstellungen(context).schriftgroesse = faktor
                    DesignWahl.schriftGroesse = faktor
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "250 g Mehl · 3 Eier · 200 ml Milch",
            style = fliesstext,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(24.dp))

        Abschnitt("Design")
        Text(
            "Jede Karte zeigt Einband und Inhaltsseite des Designs. Antippen, und das ganze Buch sieht sofort so aus. Deine Rezepte bleiben dabei unverändert.",
            style = fliesstext.copy(fontSize = 16.sp, lineHeight = 22.sp, color = TinteHell),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(16.dp))

        Text(
            "Besonders gut lesbar",
            style = TextStyle(color = Siegelrot, fontFamily = KapitelSchrift, fontSize = 17.sp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        )
        Designs.lesbar.forEach { d ->
            DesignKarte(
                d = d,
                gewaehlt = d.id == design.id,
                onClick = {
                    Einstellungen(context).design = d.id
                    DesignWahl.aktuell = d
                },
            )
            Spacer(Modifier.height(14.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "Weitere Designs",
            style = TextStyle(color = Siegelrot, fontFamily = KapitelSchrift, fontSize = 17.sp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        )
        Designs.klassisch.forEach { d ->
            DesignKarte(
                d = d,
                gewaehlt = d.id == design.id,
                onClick = {
                    Einstellungen(context).design = d.id
                    DesignWahl.aktuell = d
                },
            )
            Spacer(Modifier.height(14.dp))
        }
    }
}

/** Vorschau eines Designs: Mini-Einband und Mini-Inhaltsseite in dessen Farben und Schriften. */
@Composable
private fun DesignKarte(d: Design, gewaehlt: Boolean, onClick: () -> Unit) {
    val form = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(form)
            .background(Tinte.copy(alpha = 0.05f))
            .border(if (gewaehlt) 2.5.dp else 1.dp, if (gewaehlt) Siegelrot else Tinte.copy(alpha = 0.2f), form)
            .clickable(onClick = onClick)
            .padding(12.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        ) {
            Miniatur(breite = 104.dp) { MiniEinband(d) }
            Miniatur(breite = 104.dp) { MiniInhalt(d) }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(d.name, style = TextStyle(color = Tinte, fontFamily = KapitelSchrift, fontSize = 18.sp))
                Text(
                    d.beschreibung,
                    style = TextStyle(color = TinteHell, fontFamily = BuchSchrift, fontStyle = FontStyle.Italic, fontSize = 14.sp, lineHeight = 18.sp),
                )
            }
            if (gewaehlt) {
                Box(
                    Modifier.size(26.dp).clip(CircleShape).background(Siegelrot),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("✓", style = TextStyle(color = PergamentHell, fontSize = 15.sp, textAlign = TextAlign.Center))
                }
            }
        }
    }
}

private val VORLAGE_BREITE = 360.dp
private val VORLAGE_HOEHE = 640.dp

/** Zeichnet [inhalt] in Handygröße und verkleinert es auf [breite]. */
@Composable
private fun Miniatur(breite: Dp, inhalt: @Composable () -> Unit) {
    val faktor = breite / VORLAGE_BREITE
    Box(
        Modifier
            .size(breite, VORLAGE_HOEHE * faktor)
            .shadow(3.dp, RoundedCornerShape(6.dp))
            .clip(RoundedCornerShape(6.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .requiredSize(VORLAGE_BREITE, VORLAGE_HOEHE)
                .graphicsLayer {
                    scaleX = faktor
                    scaleY = faktor
                },
        ) { inhalt() }
    }
}

@Composable
private fun MiniEinband(d: Design) {
    Box(Modifier.fillMaxSize().lederTextur(d)) {
        DeckelSchmuck(Modifier.fillMaxSize().padding(12.dp), d)
        Column(
            Modifier.fillMaxSize().padding(horizontal = 44.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                "Rezeptgold",
                maxLines = 1,
                style = TextStyle(brush = goldPinsel(d = d), fontFamily = d.titelSchrift, fontWeight = FontWeight.Bold, fontSize = 44.sp),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Rezepte, bewahrt für die nächsten Generationen",
                style = TextStyle(color = d.goldMatt, fontFamily = d.buchSchrift, fontStyle = FontStyle.Italic, fontSize = 18.sp, textAlign = TextAlign.Center),
            )
            Spacer(Modifier.height(24.dp))
            CinarBaum(Modifier.size(190.dp), farben = listOf(d.goldDunkel, d.gold, d.goldHell), schattenFarbe = Color.Transparent)
            Spacer(Modifier.height(30.dp))
            Text(d.oeffnenText, style = TextStyle(color = d.goldHell, fontFamily = d.kapitelSchrift, fontSize = 15.sp, letterSpacing = 2.sp))
        }
    }
}

@Composable
private fun MiniInhalt(d: Design) {
    Box(Modifier.fillMaxSize().background(d.lederDunkel).padding(10.dp)) {
        Column(
            Modifier.fillMaxSize().pergamentTextur(d).padding(horizontal = 30.dp, vertical = 34.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Inhalt", style = TextStyle(color = d.tinte, fontFamily = d.titelSchrift, fontSize = 40.sp))
            Spacer(Modifier.height(10.dp))
            Box(Modifier.width(140.dp).height(1.5.dp).background(d.tinte.copy(alpha = 0.4f)))
            Spacer(Modifier.height(22.dp))
            listOf(
                "I" to "Rezepte",
                "II" to "Zutatenrechner",
                "III" to "Bilder & Druck",
                "IV" to "Teilen & Sichern",
                "V" to "Abgleich",
                "VI" to "Einstellungen",
            ).forEach { (nummer, titel) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(nummer, modifier = Modifier.width(52.dp), style = TextStyle(color = d.siegelrot, fontFamily = d.kapitelSchrift, fontSize = 22.sp))
                    Column(Modifier.weight(1f)) {
                        Text(titel, maxLines = 1, style = TextStyle(color = d.tinte, fontFamily = d.kapitelSchrift, fontSize = 24.sp))
                        Box(Modifier.padding(top = 6.dp).width(150.dp).height(7.dp).clip(RoundedCornerShape(4.dp)).background(d.tinteHell.copy(alpha = 0.35f)))
                    }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(d.tinte.copy(alpha = 0.12f)))
            }
        }
    }
}
