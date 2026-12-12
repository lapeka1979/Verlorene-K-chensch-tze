package de.kuechenschaetze.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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

        Abschnitt("Design")
        Text(
            "Wähle, wie dein Buch aussehen soll. Deine Rezepte bleiben dabei unverändert.",
            style = fliesstext.copy(fontSize = 16.sp, lineHeight = 22.sp, color = TinteHell),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(14.dp))

        Designs.alle.forEach { d ->
            DesignKarte(
                d = d,
                gewaehlt = d.id == design.id,
                onClick = {
                    Einstellungen(context).design = d.id
                    DesignWahl.aktuell = d
                },
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}

/** Vorschau eines Designs mit seinen eigenen Farben und Schriften. */
@Composable
private fun DesignKarte(d: Design, gewaehlt: Boolean, onClick: () -> Unit) {
    val form = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(112.dp)
            .clip(form)
            .border(if (gewaehlt) 2.5.dp else 1.dp, if (gewaehlt) Siegelrot else Tinte.copy(alpha = 0.25f), form)
            .clickable(onClick = onClick),
    ) {
        // Einband
        Box(
            Modifier
                .width(96.dp)
                .fillMaxHeight()
                .background(d.leder),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CinarBaum(
                    Modifier.size(46.dp),
                    farben = listOf(d.goldDunkel, d.gold, d.goldHell),
                    schattenFarbe = Color.Transparent,
                )
                Text(
                    "Rezeptgold",
                    maxLines = 1,
                    style = TextStyle(color = d.gold, fontFamily = d.titelSchrift, fontWeight = FontWeight.Bold, fontSize = 13.sp),
                )
            }
        }
        // Seite
        Column(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(d.pergamentHell)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    d.name,
                    modifier = Modifier.weight(1f),
                    style = TextStyle(color = d.tinte, fontFamily = d.kapitelSchrift, fontSize = 18.sp),
                )
                if (gewaehlt) {
                    Box(
                        Modifier.size(22.dp).clip(CircleShape).background(d.siegelrot),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("✓", style = TextStyle(color = d.pergamentHell, fontSize = 13.sp, textAlign = TextAlign.Center))
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                d.beschreibung,
                style = TextStyle(color = d.tinteHell, fontFamily = d.buchSchrift, fontStyle = FontStyle.Italic, fontSize = 14.sp, lineHeight = 18.sp),
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf(d.leder, d.pergament, d.tinte, d.gold, d.siegelrot).forEach { farbe ->
                    Box(
                        Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(farbe)
                            .border(0.5.dp, d.tinte.copy(alpha = 0.3f), CircleShape),
                    )
                }
            }
        }
    }
}
