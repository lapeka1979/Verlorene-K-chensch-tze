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
        KapitelKopf("Rezeptgold", "Einstellungen")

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
            "Antippen, und die App sieht sofort so aus. Deine Rezepte bleiben dabei unverändert. Die Buch-Designs zeigen Einband und Inhaltsseite.",
            style = fliesstext.copy(fontSize = 16.sp, lineHeight = 22.sp, color = TinteHell),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(16.dp))

        Text(
            "Neue Oberflächen",
            style = TextStyle(color = Siegelrot, fontFamily = KapitelSchrift, fontSize = 17.sp),
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            "Eigener Aufbau mit eigener Startseite, Rezeptseite und Kochmodus.",
            style = fliesstext.copy(fontSize = 15.sp, lineHeight = 20.sp, color = TinteHell),
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        )
        Designs.oberflaechen.forEach { d ->
            OberflaechenKarte(
                d = d,
                gewaehlt = d.id == design.id,
                onClick = {
                    Einstellungen(context).design = d.id
                    DesignWahl.ausEinstellungen = true
                    DesignWahl.aktuell = d
                },
            )
            Spacer(Modifier.height(12.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(
            "Als Buch: Zauberbuch",
            style = TextStyle(color = Siegelrot, fontFamily = KapitelSchrift, fontSize = 17.sp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        )
        DesignKarte(
            d = Designs.ZAUBERBUCH,
            gewaehlt = Designs.ZAUBERBUCH.id == design.id,
            onClick = {
                Einstellungen(context).design = Designs.ZAUBERBUCH.id
                DesignWahl.ausEinstellungen = true
                DesignWahl.aktuell = Designs.ZAUBERBUCH
            },
        )
        Spacer(Modifier.height(24.dp))
        Text(
            "Als Buch: besonders gut lesbar",
            style = TextStyle(color = Siegelrot, fontFamily = KapitelSchrift, fontSize = 17.sp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        )
        Designs.lesbar.forEach { d ->
            DesignKarte(
                d = d,
                gewaehlt = d.id == design.id,
                onClick = {
                    Einstellungen(context).design = d.id
                    DesignWahl.ausEinstellungen = true
                    DesignWahl.aktuell = d
                },
            )
            Spacer(Modifier.height(14.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "Als Buch: weitere Designs",
            style = TextStyle(color = Siegelrot, fontFamily = KapitelSchrift, fontSize = 17.sp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        )
        Designs.klassisch.forEach { d ->
            DesignKarte(
                d = d,
                gewaehlt = d.id == design.id,
                onClick = {
                    Einstellungen(context).design = d.id
                    DesignWahl.ausEinstellungen = true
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

/** Vorschau einer modernen Oberfläche: kleine Startseite in deren Farben und Schrift. */
@Composable
private fun OberflaechenKarte(d: Design, gewaehlt: Boolean, onClick: () -> Unit) {
    val form = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(form)
            .background(Tinte.copy(alpha = 0.05f))
            .border(if (gewaehlt) 2.5.dp else 1.dp, if (gewaehlt) Siegelrot else Tinte.copy(alpha = 0.2f), form)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Miniatur(breite = 84.dp) { MiniOberflaeche(d) }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(d.name, style = TextStyle(color = Tinte, fontFamily = KapitelSchrift, fontSize = 18.sp))
            Text(d.beschreibung, style = TextStyle(color = TinteHell, fontFamily = BuchSchrift, fontSize = 14.sp, lineHeight = 18.sp))
            Text(d.schriftenHinweis, style = TextStyle(color = TinteHell, fontFamily = d.buchSchrift, fontSize = 13.sp), modifier = Modifier.padding(top = 4.dp))
        }
        if (gewaehlt) {
            Box(Modifier.size(26.dp).clip(CircleShape).background(Siegelrot), contentAlignment = Alignment.Center) {
                Text("✓", style = TextStyle(color = design.aufAkzent, fontSize = 15.sp, textAlign = TextAlign.Center))
            }
        }
    }
}

@Composable
private fun MiniOberflaeche(d: Design) {
    val o = d.oberflaeche
    val farben = listOf(Color(0xFFE2A64A), Color(0xFFE47A4F), Color(0xFFA76A8C), Color(0xFF93A86B))
    val dunkelGrund = d.dunkel
    Column(Modifier.fillMaxSize().background(d.pergament).padding(horizontal = 26.dp, vertical = 34.dp)) {
        Text(
            if (o == Oberflaeche.KOCHMODUS) "Was kochst du?" else "Rezeptgold",
            maxLines = 1,
            style = TextStyle(color = d.tinte, fontFamily = d.titelSchrift, fontWeight = FontWeight.Bold, fontSize = 38.sp),
        )
        Spacer(Modifier.height(18.dp))
        Box(
            Modifier.fillMaxWidth().height(if (o == Oberflaeche.SUCHE) 70.dp else 56.dp).clip(RoundedCornerShape(18.dp))
                .background(d.pergamentHell).border(2.dp, if (o == Oberflaeche.SUCHE) d.tinte else d.pergamentRand, RoundedCornerShape(18.dp)),
        )
        Spacer(Modifier.height(22.dp))
        when (o) {
            Oberflaeche.KUECHENHELFER, Oberflaeche.KACHELN, Oberflaeche.REGALE -> {
                repeat(2) { zeile ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        repeat(2) { sp ->
                            val f = if (o == Oberflaeche.KACHELN) listOf(Color(0xFFFDE7B0), Color(0xFFD6E6F7), Color(0xFFDDEFD6), Color(0xFFF6D4CF))[zeile * 2 + sp]
                            else farben[zeile * 2 + sp]
                            Box(Modifier.weight(1f).height(170.dp).clip(RoundedCornerShape(24.dp)).background(f))
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
            else -> repeat(5) { i ->
                Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (o != Oberflaeche.LISTE) {
                        Box(
                            Modifier.size(64.dp).clip(if (o == Oberflaeche.SCHWARZGOLD || o == Oberflaeche.FAMILIE) CircleShape else RoundedCornerShape(16.dp))
                                .background(farben[i % farben.size]),
                        )
                        Spacer(Modifier.width(16.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Box(Modifier.fillMaxWidth(0.8f).height(16.dp).clip(RoundedCornerShape(8.dp)).background(d.tinte.copy(alpha = 0.8f)))
                        Spacer(Modifier.height(8.dp))
                        Box(Modifier.fillMaxWidth(0.5f).height(12.dp).clip(RoundedCornerShape(6.dp)).background(d.tinteHell.copy(alpha = 0.6f)))
                    }
                    if (o == Oberflaeche.KOCHMODUS) Box(Modifier.size(48.dp).clip(CircleShape).background(d.siegelrot))
                }
            }
        }
        Spacer(Modifier.weight(1f))
        if (o == Oberflaeche.EINHAND || o == Oberflaeche.KUECHENHELFER || o == Oberflaeche.SCHWARZGOLD || o == Oberflaeche.REGALE || o == Oberflaeche.FAMILIE) {
            Box(
                Modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(20.dp))
                    .background(if (o == Oberflaeche.EINHAND) d.siegelrot else if (dunkelGrund) d.pergamentHell else d.pergamentRand),
            )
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
            if (d.kessel) {
                ZauberbuchEmblem(Modifier.size(190.dp), farben = listOf(d.goldDunkel, d.gold, d.goldHell), schattenFarbe = Color.Transparent, animiert = false)
            } else {
                CinarBaum(Modifier.size(190.dp), farben = listOf(d.goldDunkel, d.gold, d.goldHell), schattenFarbe = Color.Transparent, kessel = false)
            }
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
                "VI" to "Über dieses Buch",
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
