package de.kuechenschaetze.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Die Kapitel des Buches. [schritt] = Phase im Bauplan, in der das Kapitel entsteht. */
enum class Kapitel(
    val roemisch: String,
    val titel: String,
    val kurz: String,
    val schritt: Int,
    val geplant: List<String>,
) {
    REZEPTE(
        "I", "Rezepte", "Familienrezepte bewahren", 3,
        listOf(
            "Rezepte anlegen, ansehen und bearbeiten",
            "Originalrezepte schützen, Änderungen nur mit doppelter Bestätigung",
            "Kategorien und Suche",
        ),
    ),
    RECHNER(
        "II", "Zutatenrechner", "Mengen für jede Runde", 4,
        listOf(
            "Umrechnen nach Personenzahl oder nach einer Zutat",
            "Eier sinnvoll runden (einstellbar)",
            "Zutaten nach Wunsch sortieren",
        ),
    ),
    BILDER(
        "III", "Bilder & Druck", "Fotos und PDF-Ausgaben", 5,
        listOf(
            "Fotos zu jedem Rezept, nur auf dem Gerät gespeichert",
            "PDF als Prachtedition und als Küchenedition",
        ),
    ),
    TEILEN(
        "IV", "Teilen & Sichern", "Als Datei weitergeben", 6,
        listOf(
            "Export und Import als .kuchenschatz-Datei",
            "Prüfung auf doppelte oder geänderte Rezepte vor dem Import",
        ),
    ),
    ABGLEICH(
        "V", "Abgleich", "Über die FRITZ!Box", 7,
        listOf(
            "Nur auf Knopfdruck, nie automatisch",
            "Rot/Grün-Anzeige, ob alle Geräte gleich sind",
        ),
    ),
    /** Nicht im Inhaltsverzeichnis, sondern dezent über das Zahnrad oben erreichbar. */
    EINSTELLUNGEN(
        "", "Einstellungen", "Aussehen und Schriftgröße", 0, emptyList(),
    ),
    UEBER(
        "VI", "Über dieses Buch", "Versprechen und Version", 0, emptyList(),
    ),
}

/** Eine Pergamentseite mit Falz links und dunklem Ledereinband drumherum. */
@Composable
fun Buchseite(
    modifier: Modifier = Modifier,
    inhalt: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(LederDunkel)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .then(
                if (design.oberflaeche != null) Modifier
                else Modifier.padding(start = 6.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .pergamentTextur()
                .drawWithContent {
                    drawContent()
                    // Falz (Bindung) links
                    if (design.falz) drawRect(
                        Brush.horizontalGradient(
                            listOf(Color.Black.copy(alpha = 0.35f), Color.Transparent),
                            0f, 28.dp.toPx(),
                        )
                    )
                    // feine Randlinie
                    if (design.randlinie) {
                    val abstand = 10.dp.toPx()
                    drawRect(
                        color = TinteHell.copy(alpha = 0.35f),
                        topLeft = androidx.compose.ui.geometry.Offset(abstand + 8.dp.toPx(), abstand),
                        size = androidx.compose.ui.geometry.Size(
                            size.width - 2 * abstand - 8.dp.toPx(),
                            size.height - 2 * abstand,
                        ),
                        style = Stroke(0.8.dp.toPx()),
                    )
                    }
                }
                .verticalScroll(rememberScrollState())
                .then(
                    if (design.oberflaeche != null) Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp)
                    else Modifier.padding(start = 36.dp, end = 26.dp, top = 30.dp, bottom = 30.dp),
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = inhalt,
        )
    }
}

internal val seitenTitel: TextStyle get() = TextStyle(
    color = Tinte,
    fontFamily = TitelSchrift,
    fontSize = 32.sp,
    textAlign = TextAlign.Center,
)

internal val fliesstext: TextStyle get() = TextStyle(
    color = Tinte,
    fontFamily = BuchSchrift,
    fontSize = 19.sp,
    lineHeight = 27.sp,
)

/** Hauptmenü: das Inhaltsverzeichnis des Buches. */
@Composable
fun Inhaltsverzeichnis(
    onKapitel: (Kapitel) -> Unit,
    onSchliessen: () -> Unit,
) {
    Buchseite {
        Box(Modifier.fillMaxWidth()) {
            Text("Inhalt", style = seitenTitel, modifier = Modifier.align(Alignment.Center).padding(top = 8.dp))
            // Einstellungen: dezent als Zahnrad oben rechts
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable { onKapitel(Kapitel.EINSTELLUNGEN) },
                contentAlignment = Alignment.Center,
            ) { SymbolBild(Symbol.ZAHNRAD, TinteHell.copy(alpha = 0.8f), groesse = 22.dp) }
        }
        Spacer(Modifier.height(6.dp))
        OrnamentTrenner(Modifier.padding(horizontal = 12.dp))
        Spacer(Modifier.height(18.dp))

        Kapitel.entries.filter { it != Kapitel.EINSTELLUNGEN }.forEach { kapitel ->
            KapitelZeile(kapitel, onClick = { onKapitel(kapitel) })
            HorizontalDivider(color = Tinte.copy(alpha = 0.12f))
        }

        Spacer(Modifier.height(28.dp))
        if (design.kessel) {
            ZauberkesselSzene(
                modifier = Modifier.size(150.dp),
                farben = listOf(Tinte, GoldDunkel, Gold),
                schattenFarbe = Color.Transparent,
            )
        } else {
            CinarBaum(
                modifier = Modifier.size(96.dp),
                farben = listOf(Tinte, TinteHell, GoldDunkel),
                schattenFarbe = Color.Transparent,
            )
        }
        Spacer(Modifier.height(16.dp))
        TextButton(onClick = onSchliessen) {
            Text(
                "BUCH SCHLIESSEN",
                style = TextStyle(color = Tinte, fontFamily = KapitelSchrift, fontSize = 13.sp, letterSpacing = 2.sp),
            )
        }
    }
}

@Composable
private fun KapitelZeile(kapitel: Kapitel, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = kapitel.roemisch,
            modifier = Modifier.width(44.dp),
            style = TextStyle(color = Siegelrot, fontFamily = KapitelSchrift, fontSize = 18.sp),
        )
        Column(Modifier.weight(1f)) {
            Text(
                kapitel.titel,
                style = TextStyle(color = Tinte, fontFamily = KapitelSchrift, fontSize = 19.sp),
            )
            Text(
                kapitel.kurz,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(
                    color = TinteHell,
                    fontFamily = BuchSchrift,
                    fontStyle = FontStyle.Italic,
                    fontSize = 15.sp,
                ),
            )
        }
        Text("›", style = TextStyle(color = TinteHell, fontFamily = BuchSchrift, fontSize = 28.sp))
    }
}

/** Seite eines Kapitels. Noch nicht gebaute Kapitel zeigen ehrlich, was geplant ist. */
@Composable
fun KapitelSeite(kapitel: Kapitel, onZurueck: () -> Unit) {
    Buchseite {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
            TextButton(onClick = onZurueck) {
                Text(
                    "‹  INHALT",
                    style = TextStyle(color = Tinte, fontFamily = KapitelSchrift, fontSize = 13.sp, letterSpacing = 2.sp),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "Kapitel ${kapitel.roemisch}",
            style = TextStyle(color = Siegelrot, fontFamily = KapitelSchrift, fontSize = 15.sp, letterSpacing = 2.sp),
        )
        Spacer(Modifier.height(4.dp))
        Text(kapitel.titel, style = seitenTitel)
        Spacer(Modifier.height(6.dp))
        OrnamentTrenner(Modifier.padding(horizontal = 12.dp))
        Spacer(Modifier.height(24.dp))

        if (kapitel == Kapitel.UEBER) {
            UeberDiesesBuch()
        } else {
            Text(
                "Dieses Kapitel wird gerade geschrieben.",
                style = fliesstext.copy(fontStyle = FontStyle.Italic, textAlign = TextAlign.Center),
            )
            Spacer(Modifier.height(24.dp))
            Text(
                "HIER WIRD STEHEN",
                style = TextStyle(color = TinteHell, fontFamily = KapitelSchrift, fontSize = 13.sp, letterSpacing = 2.sp),
            )
            Spacer(Modifier.height(10.dp))
            kapitel.geplant.forEach { punkt ->
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                    Text("✦", modifier = Modifier.padding(top = 4.dp, end = 12.dp), style = TextStyle(color = GoldDunkel, fontSize = 13.sp))
                    Text(punkt, style = fliesstext)
                }
            }
            Spacer(Modifier.height(28.dp))
            Text(
                "Geplant für Bauschritt ${kapitel.schritt} von 8",
                style = TextStyle(color = TinteHell, fontFamily = BuchSchrift, fontStyle = FontStyle.Italic, fontSize = 16.sp),
            )
        }
    }
}

@Composable
private fun UeberDiesesBuch() {
    val context = LocalContext.current
    val version = remember(context) {
        runCatching {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "?"
    }
    listOf(
        "Kostenlos, für immer.",
        "Keine Werbung, keine Abos, kein Konto.",
        "Alles bleibt auf diesem Gerät. Das Buch braucht kein Internet.",
        "Nur der Abgleich spricht – auf Knopfdruck – mit deiner FRITZ!Box im Heimnetz. Nie automatisch.",
        "Sichern und Weitergeben mit .kuchenschatz-Dateien, die dir gehören.",
    ).forEach { satz ->
        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
            Text("✦", modifier = Modifier.padding(top = 4.dp, end = 12.dp), style = TextStyle(color = GoldDunkel, fontSize = 13.sp))
            Text(satz, style = fliesstext)
        }
    }
    Spacer(Modifier.height(28.dp))
    CinarBaum(
        modifier = Modifier.size(80.dp),
        farben = listOf(Tinte, TinteHell, GoldDunkel),
        schattenFarbe = Color.Transparent,
    )
    Spacer(Modifier.height(12.dp))
    Text(
        "Version $version",
        style = TextStyle(color = TinteHell, fontFamily = BuchSchrift, fontStyle = FontStyle.Italic, fontSize = 15.sp),
    )
    Text(
        "Schriften: ${design.schriftenHinweis} (SIL Open Font License)",
        style = TextStyle(color = TinteHell.copy(alpha = 0.7f), fontFamily = BuchSchrift, fontSize = 13.sp, textAlign = TextAlign.Center),
    )
}
