package de.kuechenschaetze.app.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Hintergrund des Einbands, je nach Design. */
fun Modifier.lederTextur(): Modifier = when (design.deckel) {
    DeckelStil.LEDER -> lederEcht()
    DeckelStil.KACHELN -> kachelEinband()
    DeckelStil.PAPIER -> flacherGrund(LederHell, Leder)
    DeckelStil.KRAFT -> kraftpapier()
    DeckelStil.NACHT -> flacherGrund(LederHell, LederDunkel)
}

/** Hintergrund einer Buchseite, je nach Design. */
fun Modifier.pergamentTextur(): Modifier = when (design.seite) {
    SeitenStil.PERGAMENT -> pergamentEcht()
    SeitenStil.FLACH, SeitenStil.NACHT -> flacherGrund(PergamentHell, Pergament)
    SeitenStil.KARTE -> karteikarte()
}

/** Genarbtes Leder mit Poren, feinen Falten und dunklen Rändern. */
private fun Modifier.lederEcht(): Modifier = drawWithCache {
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
private fun Modifier.pergamentEcht(): Modifier = drawWithCache {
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

/** Ruhiger Grund mit sanftem Verlauf von der Mitte nach außen. */
private fun Modifier.flacherGrund(innen: Color, aussen: Color): Modifier = drawWithCache {
    val grund = Brush.radialGradient(
        listOf(innen, aussen),
        Offset(size.width / 2f, size.height * 0.4f),
        size.maxDimension * 0.75f,
    )
    onDrawBehind { drawRect(grund) }
}

/** Creme-Einband mit İznik-Kachelband oben und unten. */
private fun Modifier.kachelEinband(): Modifier = drawWithCache {
    val kachel = 48.dp.toPx()
    val blau = Gold
    val creme = LederHell
    val terrakotta = Siegelrot
    val tuerkis = Color(0xFF40A0A0)
    val stern = Path().apply {
        val k = kachel
        moveTo(k * 0.5f, k * 0.08f)
        cubicTo(k * 0.62f, k * 0.3f, k * 0.7f, k * 0.38f, k * 0.92f, k * 0.5f)
        cubicTo(k * 0.7f, k * 0.62f, k * 0.62f, k * 0.7f, k * 0.5f, k * 0.92f)
        cubicTo(k * 0.38f, k * 0.7f, k * 0.3f, k * 0.62f, k * 0.08f, k * 0.5f)
        cubicTo(k * 0.3f, k * 0.38f, k * 0.38f, k * 0.3f, k * 0.5f, k * 0.08f)
        close()
    }
    val ecke = Path().apply {
        val e = kachel * 0.14f
        moveTo(0f, 0f); lineTo(e, 0f); lineTo(0f, e); close()
        moveTo(kachel, 0f); lineTo(kachel - e, 0f); lineTo(kachel, e); close()
        moveTo(0f, kachel); lineTo(e, kachel); lineTo(0f, kachel - e); close()
        moveTo(kachel, kachel); lineTo(kachel - e, kachel); lineTo(kachel, kachel - e); close()
    }
    val obenHoehe = kachel * 2.5f
    val untenHoehe = kachel * 0.75f
    val grund = Brush.radialGradient(listOf(LederHell, Leder), Offset(size.width / 2f, size.height * 0.45f), size.maxDimension * 0.7f)
    fun DrawScope.band(top: Float, hoehe: Float) {
        clipRect(top = top, bottom = top + hoehe) {
            drawRect(blau, Offset(0f, top), Size(size.width, hoehe))
            var y = top - (kachel - hoehe % kachel) % kachel
            while (y < top + hoehe) {
                var x = (size.width % kachel) / 2f - kachel
                while (x < size.width) {
                    translate(x, y) {
                        drawPath(stern, creme)
                        drawPath(ecke, tuerkis)
                        drawCircle(terrakotta, kachel * 0.12f, Offset(kachel / 2f, kachel / 2f))
                        drawCircle(creme, kachel * 0.05f, Offset(kachel / 2f, kachel / 2f))
                    }
                    x += kachel
                }
                y += kachel
            }
        }
    }
    onDrawBehind {
        drawRect(grund)
        band(0f, obenHoehe)
        band(size.height - untenHoehe, untenHoehe)
    }
}

/** Packpapier (Kraftpapier) mit feiner Maserung. */
private fun Modifier.kraftpapier(): Modifier = drawWithCache {
    val zufall = Random(11)
    val w = size.width
    val h = size.height
    val maserung = ArrayList<Offset>(1200)
    repeat(600) {
        val x = zufall.nextFloat() * w
        val y = zufall.nextFloat() * h
        val laenge = 10f + zufall.nextFloat() * 40f
        maserung += Offset(x, y)
        maserung += Offset(x + laenge * 0.82f, y - laenge * 0.57f)
    }
    val grund = Brush.radialGradient(listOf(LederHell, Leder, LederDunkel), Offset(w * 0.3f, h * 0.2f), size.maxDimension)
    onDrawBehind {
        drawRect(grund)
        drawPoints(maserung, PointMode.Lines, Color.White.copy(alpha = 0.07f), 1.2f)
    }
}

/** Linierte Karteikarte mit rotem Rand. */
private fun Modifier.karteikarte(): Modifier = drawWithCache {
    val abstand = 28.dp.toPx()
    val rand = 26.dp.toPx()
    onDrawBehind {
        drawRect(PergamentHell)
        var y = abstand * 2f
        while (y < size.height) {
            drawLine(PergamentRand, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
            y += abstand
        }
        drawLine(Color(0xFFE3A5A5), Offset(rand, 0f), Offset(rand, size.height), 1.5.dp.toPx())
    }
}
