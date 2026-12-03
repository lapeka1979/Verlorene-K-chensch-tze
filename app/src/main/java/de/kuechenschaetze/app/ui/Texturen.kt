package de.kuechenschaetze.app.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Genarbtes Leder mit Poren, feinen Falten und dunklen Rändern. */
fun Modifier.lederTextur(): Modifier = drawWithCache {
    val zufall = Random(42)
    val w = size.width
    val h = size.height
    val anzahl = (w * h / 160f).toInt().coerceIn(500, 14000)
    val poren = List(anzahl) { Offset(zufall.nextFloat() * w, zufall.nextFloat() * h) }
    val glanz = List(anzahl / 3) { Offset(zufall.nextFloat() * w, zufall.nextFloat() * h) }
    val falten = List(55) {
        val x = zufall.nextFloat() * w
        val y = zufall.nextFloat() * h
        Path().apply {
            moveTo(x, y)
            quadraticTo(
                x + (zufall.nextFloat() - 0.5f) * 60f, y + (zufall.nextFloat() - 0.5f) * 24f,
                x + (zufall.nextFloat() - 0.5f) * 140f, y + (zufall.nextFloat() - 0.5f) * 36f,
            )
        }
    }
    val mitte = Offset(w / 2f, h / 2f)
    val grund = Brush.radialGradient(
        colors = listOf(LederHell, Leder, LederDunkel),
        center = Offset(w * 0.45f, h * 0.38f),
        radius = size.maxDimension * 0.8f,
    )
    val vignette = Brush.radialGradient(
        0f to Color.Transparent,
        0.55f to Color.Transparent,
        1f to Color.Black.copy(alpha = 0.6f),
        center = mitte,
        radius = size.maxDimension * 0.72f,
    )
    onDrawBehind {
        drawRect(grund)
        drawPoints(poren, PointMode.Points, Color.Black.copy(alpha = 0.2f), 2.4f, StrokeCap.Round)
        drawPoints(glanz, PointMode.Points, Color(0xFFC89466).copy(alpha = 0.10f), 1.6f, StrokeCap.Round)
        falten.forEach { drawPath(it, Color.Black.copy(alpha = 0.13f), style = Stroke(1.3f)) }
        drawRect(vignette)
    }
}

/** Altes Pergament mit Fasern, Flecken und nachgedunkelten Rändern. */
fun Modifier.pergamentTextur(): Modifier = drawWithCache {
    val zufall = Random(7)
    val w = size.width
    val h = size.height
    val fasern = ArrayList<Offset>(700)
    repeat(350) {
        val x = zufall.nextFloat() * w
        val y = zufall.nextFloat() * h
        val laenge = 6f + zufall.nextFloat() * 26f
        val winkel = zufall.nextFloat() * 2f * PI.toFloat()
        fasern += Offset(x, y)
        fasern += Offset(x + cos(winkel) * laenge, y + sin(winkel) * laenge)
    }
    val flecken = List(7) {
        val c = Offset(zufall.nextFloat() * w, zufall.nextFloat() * h)
        val r = 40f + zufall.nextFloat() * 170f
        val a = 0.03f + zufall.nextFloat() * 0.06f
        Triple(c, r, Brush.radialGradient(listOf(Color(0xFF9C7342).copy(alpha = a), Color.Transparent), c, r))
    }
    val mitte = Offset(w / 2f, h / 2f)
    val grund = Brush.radialGradient(listOf(PergamentHell, Pergament), mitte, size.maxDimension * 0.7f)
    val rand = Brush.radialGradient(
        0f to Color.Transparent,
        0.6f to Color.Transparent,
        1f to Color(0xFF7A4E24).copy(alpha = 0.5f),
        center = mitte,
        radius = size.maxDimension * 0.66f,
    )
    onDrawBehind {
        drawRect(grund)
        flecken.forEach { (c, r, b) -> drawCircle(b, r, c) }
        drawPoints(fasern, PointMode.Lines, Color(0xFF8B6B3E).copy(alpha = 0.10f), 1f)
        drawRect(rand)
    }
}
