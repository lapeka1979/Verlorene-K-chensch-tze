package de.kuechenschaetze.app.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** Der Einband des Buches: Leder, Goldrahmen, Çınarbaum, Kerzenlicht und Funken. */
@Composable
fun Buchdeckel(onOeffnen: () -> Unit) {
    val animation = rememberInfiniteTransition(label = "Deckel")
    val flackern by animation.animateFloat(
        initialValue = 0.75f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1700), RepeatMode.Reverse),
        label = "Kerze",
    )
    val hinweisAlpha by animation.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(2200), RepeatMode.Reverse),
        label = "Hinweis",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(LederHell, Leder, LederDunkel),
                )
            )
            .drawBehind {
                // warmes Kerzenlicht von unten
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(Kerzenschein.copy(alpha = 0.28f * flackern), Color.Transparent),
                        center = Offset(size.width / 2f, size.height * 0.95f),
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
                .padding(18.dp),
        ) {
            Goldrahmen(Modifier.fillMaxSize())

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 36.dp, vertical = 48.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = "✦  ✦  ✦",
                    color = GoldMatt,
                    fontSize = 14.sp,
                    letterSpacing = 6.sp,
                )
                Spacer(Modifier.height(20.dp))
                Text(
                    text = "Verlorene\nKüchenschätze",
                    color = Gold,
                    fontFamily = FontFamily.Serif,
                    fontSize = 38.sp,
                    lineHeight = 46.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Rezepte, bewahrt für die nächsten Generationen",
                    color = GoldMatt,
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(36.dp))
                CinarBaum(Modifier.size(200.dp))
                Spacer(Modifier.height(44.dp))
                Text(
                    text = "Zum Öffnen berühren",
                    color = Gold,
                    fontFamily = FontFamily.Serif,
                    fontSize = 14.sp,
                    letterSpacing = 2.sp,
                    modifier = Modifier.alpha(hinweisAlpha),
                )
            }
        }
    }
}

/** Doppelter Goldrahmen mit kleinen Rauten in den Ecken. */
@Composable
private fun Goldrahmen(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val aussen = 2.dp.toPx()
        val abstand = 9.dp.toPx()
        drawRect(Gold.copy(alpha = 0.85f), style = Stroke(aussen))
        drawRect(
            color = GoldMatt.copy(alpha = 0.6f),
            topLeft = Offset(abstand, abstand),
            size = Size(size.width - 2 * abstand, size.height - 2 * abstand),
            style = Stroke(1.dp.toPx()),
        )
        val ecken = listOf(
            Offset(abstand, abstand),
            Offset(size.width - abstand, abstand),
            Offset(abstand, size.height - abstand),
            Offset(size.width - abstand, size.height - abstand),
        )
        ecken.forEach { raute(it, 9.dp.toPx()) }
        // Rauten in der Mitte oben und unten
        raute(Offset(size.width / 2f, abstand), 6.dp.toPx())
        raute(Offset(size.width / 2f, size.height - abstand), 6.dp.toPx())
    }
}

private fun DrawScope.raute(mitte: Offset, r: Float) {
    val pfad = Path().apply {
        moveTo(mitte.x, mitte.y - r)
        lineTo(mitte.x + r, mitte.y)
        lineTo(mitte.x, mitte.y + r)
        lineTo(mitte.x - r, mitte.y)
        close()
    }
    drawPath(pfad, Leder)
    drawPath(pfad, Gold, style = Stroke(1.5.dp.toPx()))
    drawCircle(Gold, r * 0.25f, mitte)
}

/** Stilisierter türkischer Çınarbaum (Platane) – das Wahrzeichen der App. */
@Composable
fun CinarBaum(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val linie = 1.5.dp.toPx()

        // Äste
        val astbreite = 3.dp.toPx()
        val ansatz = Offset(w * 0.5f, h * 0.62f)
        listOf(
            Offset(w * 0.26f, h * 0.42f),
            Offset(w * 0.74f, h * 0.42f),
            Offset(w * 0.38f, h * 0.28f),
            Offset(w * 0.62f, h * 0.28f),
            Offset(w * 0.5f, h * 0.22f),
        ).forEach { ende ->
            drawLine(GoldMatt, ansatz, ende, astbreite, StrokeCap.Round)
        }

        // Krone aus überlappenden Laubwolken
        val krone = listOf(
            Triple(0.50f, 0.30f, 0.20f),
            Triple(0.31f, 0.38f, 0.16f),
            Triple(0.69f, 0.38f, 0.16f),
            Triple(0.39f, 0.21f, 0.14f),
            Triple(0.61f, 0.21f, 0.14f),
            Triple(0.17f, 0.48f, 0.10f),
            Triple(0.83f, 0.48f, 0.10f),
            Triple(0.50f, 0.45f, 0.14f),
        )
        krone.forEach { (x, y, r) ->
            val mitte = Offset(x * w, y * h)
            drawCircle(Gold.copy(alpha = 0.14f), r * w, mitte)
            drawCircle(Gold.copy(alpha = 0.75f), r * w, mitte, style = Stroke(linie))
        }

        // Stamm
        val stamm = Path().apply {
            moveTo(w * 0.44f, h * 0.97f)
            cubicTo(w * 0.47f, h * 0.85f, w * 0.45f, h * 0.70f, w * 0.47f, h * 0.58f)
            lineTo(w * 0.53f, h * 0.58f)
            cubicTo(w * 0.55f, h * 0.70f, w * 0.53f, h * 0.85f, w * 0.56f, h * 0.97f)
            close()
        }
        drawPath(stamm, Gold.copy(alpha = 0.9f))

        // Boden
        drawLine(
            color = Gold.copy(alpha = 0.6f),
            start = Offset(w * 0.18f, h * 0.97f),
            end = Offset(w * 0.82f, h * 0.97f),
            strokeWidth = linie,
            cap = StrokeCap.Round,
        )
    }
}

private data class Funke(
    val x: Float,
    val start: Float,
    val tempo: Int,
    val radius: Float,
    val phase: Float,
)

/** Langsam aufsteigende Goldfunken. */
@Composable
private fun Funken(modifier: Modifier = Modifier) {
    val funken = remember {
        val zufall = Random(1979)
        List(36) {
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
            val alpha = (0.1f + 0.5f * sin(y * PI.toFloat())).coerceIn(0f, 1f)
            drawCircle(
                color = Gold.copy(alpha = alpha),
                radius = f.radius.dp.toPx(),
                center = Offset(x * size.width, y * size.height),
            )
        }
    }
}
