package de.kuechenschaetze.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Wert zwischen 0 und 1: wie weit [t] im Abschnitt [von]..[bis] ist. */
private fun abschnitt(t: Float, von: Float, bis: Float) = ((t - von) / (bis - von)).coerceIn(0f, 1f)

/**
 * Intro: Eine Kerze erhellt die Dunkelheit, der Çınarbaum wächst aus dem Boden,
 * Goldfunken steigen auf, der Titel erscheint. Antippen überspringt.
 */
@Composable
fun Intro(onFertig: () -> Unit) {
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        // Im Zauberbuch läuft die Kessel-Szene einmal ganz durch.
        t.animateTo(1f, tween(if (design.kessel) 6200 else 4200, easing = LinearEasing))
        onFertig()
    }
    val z = t.value
    val licht = abschnitt(z, 0f, 0.3f)
    val wachsen = abschnitt(z, 0.12f, 0.6f)
    val titel = abschnitt(z, 0.5f, 0.75f)
    val ausblenden = 1f - abschnitt(z, 0.88f, 1f)

    Box(
        Modifier
            .fillMaxSize()
            .background(if (design.kerze) Color.Black else LederDunkel)
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onFertig)
            .graphicsLayer { alpha = ausblenden },
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = licht }
                .lederTextur()
                .drawBehind {
                    if (design.kerze) drawRect(Color.Black.copy(alpha = 0.45f))
                    drawRect(
                        Brush.radialGradient(
                            listOf(Kerzenschein.copy(alpha = 0.35f * licht), Color.Transparent),
                            center = Offset(size.width / 2f, size.height * 0.62f),
                            radius = size.width * (0.4f + 0.6f * licht),
                        ),
                    )
                },
        )
        Funken(Modifier.fillMaxSize().graphicsLayer { alpha = abschnitt(z, 0.3f, 0.6f) })
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (design.kessel) ZauberkesselSzene(
                Modifier
                    .size(250.dp)
                    .graphicsLayer { alpha = wachsen },
            ) else CinarBaum(
                Modifier
                    .size(240.dp)
                    .graphicsLayer {
                        val s = 0.85f + 0.15f * wachsen
                        scaleX = s
                        scaleY = s
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                    }
                    .drawWithContent {
                        // wächst von unten nach oben
                        clipRect(top = size.height * (1f - wachsen)) { this@drawWithContent.drawContent() }
                    },
            )
            Spacer(Modifier.height(36.dp))
            Column(
                Modifier.graphicsLayer {
                    alpha = titel
                    translationY = (1f - titel) * 24.dp.toPx()
                },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val praegung = Shadow(praegeschatten(0.8f), Offset(2f, 3f), 6f)
                Text(
                    "Rezeptgold",
                    style = TextStyle(brush = goldPinsel(), fontFamily = TitelSchrift, fontWeight = FontWeight.Bold, fontSize = 40.sp, shadow = praegung),
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "Was in Familien gekocht wurde, soll nicht verloren gehen.",
                    style = TextStyle(color = GoldMatt, fontFamily = BuchSchrift, fontStyle = FontStyle.Italic, fontSize = 16.sp, textAlign = TextAlign.Center),
                )
            }
        }
    }
}

/**
 * Outro: Die Kerze wird kleiner, der Baum verblasst, ein Abschiedsgruß – dann schließt die App.
 */
@Composable
fun Outro(onFertig: () -> Unit) {
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        t.animateTo(1f, tween(3200, easing = LinearEasing))
        onFertig()
    }
    val z = t.value
    val gruss = abschnitt(z, 0.05f, 0.35f)
    val erloeschen = abschnitt(z, 0.55f, 1f)

    Box(
        Modifier
            .fillMaxSize()
            .background(if (design.kerze) Color.Black else LederDunkel)
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onFertig),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = 1f - erloeschen }
                .lederTextur()
                .drawBehind {
                    if (design.kerze) drawRect(Color.Black.copy(alpha = 0.5f))
                    drawRect(
                        Brush.radialGradient(
                            listOf(Kerzenschein.copy(alpha = 0.32f * (1f - erloeschen)), Color.Transparent),
                            center = Offset(size.width / 2f, size.height * 0.62f),
                            radius = size.width * (1f - 0.7f * erloeschen).coerceAtLeast(0.05f),
                        ),
                    )
                },
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer { alpha = gruss * (1f - erloeschen) },
        ) {
            CinarBaum(Modifier.size(170.dp))
            Spacer(Modifier.height(30.dp))
            Text(
                "Afiyet olsun",
                style = TextStyle(brush = goldPinsel(), fontFamily = TitelSchrift, fontSize = 32.sp, shadow = Shadow(praegeschatten(1f), Offset(2f, 3f), 6f)),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Guten Appetit – bis zum nächsten Mal.",
                style = TextStyle(color = GoldMatt, fontFamily = BuchSchrift, fontStyle = FontStyle.Italic, fontSize = 17.sp),
            )
        }
    }
}
