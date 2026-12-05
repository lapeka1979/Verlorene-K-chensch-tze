package de.kuechenschaetze.app.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** Der Einband: genarbtes Leder, Goldprägung, Çınarbaum, Kerzenlicht und Funken. */
@Composable
fun Buchdeckel(onOeffnen: () -> Unit, modifier: Modifier = Modifier) {
    val animation = rememberInfiniteTransition(label = "Deckel")
    val flackern by animation.animateFloat(
        initialValue = 0.7f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1700), RepeatMode.Reverse),
        label = "Kerze",
    )
    val hinweisAlpha by animation.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(2200), RepeatMode.Reverse),
        label = "Hinweis",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .lederTextur()
            .drawBehind {
                // Buchrücken / Falz links
                drawRect(
                    Brush.horizontalGradient(
                        listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent),
                        0f, 26.dp.toPx(),
                    )
                )
                drawLine(
                    Color.Black.copy(alpha = 0.45f),
                    Offset(30.dp.toPx(), 0f), Offset(30.dp.toPx(), size.height), 2.dp.toPx(),
                )
                drawLine(
                    Color(0xFFC89466).copy(alpha = 0.15f),
                    Offset(32.dp.toPx(), 0f), Offset(32.dp.toPx(), size.height), 1.dp.toPx(),
                )
                // warmes Kerzenlicht von unten
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(Kerzenschein.copy(alpha = 0.26f * flackern), Color.Transparent),
                        center = Offset(size.width / 2f, size.height * 0.98f),
                        radius = size.width * 1.1f,
                    )
                )
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onOeffnen,
            ),
    ) {
        Funken(Modifier.fillMaxSize())

        Box(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(start = 34.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
        ) {
            Goldrahmen(Modifier.fillMaxSize())

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 40.dp, vertical = 64.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                OrnamentTrenner(Modifier.padding(horizontal = 24.dp), farbe = Gold.copy(alpha = 0.8f))
                Spacer(Modifier.height(18.dp))
                Titel()
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Rezepte, bewahrt für die nächsten Generationen",
                    style = TextStyle(
                        color = GoldMatt,
                        fontFamily = BuchSchrift,
                        fontStyle = FontStyle.Italic,
                        fontSize = 17.sp,
                        textAlign = TextAlign.Center,
                        shadow = Shadow(Color.Black.copy(alpha = 0.6f), Offset(1f, 2f), 3f),
                    ),
                )
                Spacer(Modifier.height(30.dp))
                CinarBaum(Modifier.size(210.dp))
                Spacer(Modifier.height(18.dp))
                OrnamentTrenner(Modifier.padding(horizontal = 24.dp), farbe = Gold.copy(alpha = 0.8f))
                Spacer(Modifier.height(30.dp))
                Text(
                    text = "ZUM ÖFFNEN BERÜHREN",
                    style = TextStyle(
                        color = GoldHell,
                        fontFamily = KapitelSchrift,
                        fontSize = 12.sp,
                        letterSpacing = 3.sp,
                    ),
                    modifier = Modifier.alpha(hinweisAlpha),
                )
            }
        }
    }
}

/** Geprägter Goldtitel; die Größe passt sich der Bildschirmbreite an. */
@Composable
private fun Titel() {
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val gross = (maxWidth.value / 8.6f).coerceIn(22f, 40f).sp
        val klein = (maxWidth.value / 11f).coerceIn(18f, 30f).sp
        val pinsel = goldPinsel()
        val praegung = Shadow(Color.Black.copy(alpha = 0.75f), Offset(2f, 3f), 5f)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Verlorene",
                maxLines = 1,
                style = TextStyle(
                    brush = pinsel,
                    fontFamily = TitelSchrift,
                    fontWeight = FontWeight.Normal,
                    fontSize = klein,
                    letterSpacing = 2.sp,
                    shadow = praegung,
                ),
            )
            Text(
                text = "Küchenschätze",
                maxLines = 1,
                style = TextStyle(
                    brush = pinsel,
                    fontFamily = TitelSchrift,
                    fontWeight = FontWeight.Bold,
                    fontSize = gross,
                    shadow = praegung,
                ),
            )
        }
    }
}

private class Funke(
    val x: Float,
    val start: Float,
    val tempo: Int,
    val radius: Float,
    val phase: Float,
)

/** Langsam aufsteigende Goldfunken mit leichtem Schein. */
@Composable
internal fun Funken(modifier: Modifier = Modifier) {
    val funken = remember {
        val zufall = Random(1979)
        List(40) {
            Funke(
                x = zufall.nextFloat(),
                start = zufall.nextFloat(),
                tempo = 1 + zufall.nextInt(3),
                radius = 0.6f + zufall.nextFloat() * 1.8f,
                phase = zufall.nextFloat(),
            )
        }
    }
    val zeit by rememberInfiniteTransition(label = "Funken").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(30_000, easing = LinearEasing)),
        label = "Zeit",
    )
    Canvas(modifier) {
        funken.forEach { f ->
            // ganzzahliges Tempo -> nahtlose Wiederholung
            val y = ((f.start - zeit * f.tempo) % 1f + 1f) % 1f
            val x = f.x + 0.015f * sin((zeit * f.tempo * 4f + f.phase) * 2f * PI.toFloat())
            val alpha = (0.1f + 0.55f * sin(y * PI.toFloat())).coerceIn(0f, 1f)
            val mitte = Offset(x * size.width, y * size.height)
            val r = f.radius.dp.toPx()
            drawCircle(Kerzenschein.copy(alpha = alpha * 0.25f), r * 3f, mitte)
            drawCircle(GoldHell.copy(alpha = alpha), r, mitte)
        }
    }
}
