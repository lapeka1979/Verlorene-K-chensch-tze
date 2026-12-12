package de.kuechenschaetze.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/** Goldprägung auf dem Einband: Ziernaht, doppelter Rahmen und verschnörkelte Ecken. */
@Composable
fun Goldrahmen(modifier: Modifier = Modifier, d: Design = design) {
    Canvas(modifier) {
        val gold = goldPinsel(Offset.Zero, Offset(size.width, size.height), d)
        val schatten = Color.Black.copy(alpha = 0.55f)
        val naht = 7.dp.toPx()
        val aussen = 16.dp.toPx()
        val innen = 22.dp.toPx()

        // Ziernaht (Steppstich) am Rand
        drawRect(
            color = Color(0xFFE8C99A).copy(alpha = 0.35f),
            topLeft = Offset(naht, naht),
            size = Size(size.width - 2 * naht, size.height - 2 * naht),
            style = Stroke(
                width = 1.2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 4.dp.toPx())),
            ),
        )

        fun rahmen(abstand: Float, breite: Float) {
            val tl = Offset(abstand, abstand)
            val gr = Size(size.width - 2 * abstand, size.height - 2 * abstand)
            translate(1.5f, 2f) { drawRect(schatten, tl, gr, style = Stroke(breite)) }
            drawRect(gold, tl, gr, style = Stroke(breite))
        }
        rahmen(aussen, 2.5.dp.toPx())
        rahmen(innen, 1.dp.toPx())

        val s = 64.dp.toPx()
        val e = aussen
        eckeGespiegelt(Offset(e, e), 1f, 1f, s, gold, schatten)
        eckeGespiegelt(Offset(size.width - e, e), -1f, 1f, s, gold, schatten)
        eckeGespiegelt(Offset(e, size.height - e), 1f, -1f, s, gold, schatten)
        eckeGespiegelt(Offset(size.width - e, size.height - e), -1f, -1f, s, gold, schatten)

        // Mittelornamente oben und unten
        raute(Offset(size.width / 2f, innen), 7.dp.toPx(), gold, d.leder)
        raute(Offset(size.width / 2f, size.height - innen), 7.dp.toPx(), gold, d.leder)
    }
}

private fun DrawScope.eckeGespiegelt(
    ecke: Offset,
    sx: Float,
    sy: Float,
    s: Float,
    gold: Brush,
    schatten: Color,
) {
    withTransform({
        translate(ecke.x, ecke.y)
        scale(sx, sy, pivot = Offset.Zero)
    }) {
        val pfad = eckPfad(s)
        val strich = Stroke(2.dp.toPx(), cap = StrokeCap.Round)
        translate(1.5f, 2f) { drawPath(pfad, schatten, style = strich) }
        drawPath(pfad, gold, style = strich)
        drawCircle(gold, 2.5.dp.toPx(), Offset(s * 0.42f, s * 0.42f))
        drawCircle(gold, 1.8.dp.toPx(), Offset(s * 0.62f, s * 0.2f))
        drawCircle(gold, 1.8.dp.toPx(), Offset(s * 0.2f, s * 0.62f))
    }
}

/** Ein Eckschnörkel (für die linke obere Ecke, wird für die anderen gespiegelt). */
private fun eckPfad(s: Float) = Path().apply {
    // Ranke nach rechts
    moveTo(0f, 0f)
    cubicTo(s * 0.3f, s * 0.05f, s * 0.55f, 0f, s * 0.72f, s * 0.14f)
    cubicTo(s * 0.84f, s * 0.25f, s * 0.68f, s * 0.4f, s * 0.56f, s * 0.29f)
    cubicTo(s * 0.48f, s * 0.21f, s * 0.58f, s * 0.13f, s * 0.63f, s * 0.2f)
    // Ranke nach unten
    moveTo(0f, 0f)
    cubicTo(s * 0.05f, s * 0.3f, 0f, s * 0.55f, s * 0.14f, s * 0.72f)
    cubicTo(s * 0.25f, s * 0.84f, s * 0.4f, s * 0.68f, s * 0.29f, s * 0.56f)
    cubicTo(s * 0.21f, s * 0.48f, s * 0.13f, s * 0.58f, s * 0.2f, s * 0.63f)
    // Blatt in der Diagonale
    moveTo(0f, 0f)
    quadraticTo(s * 0.38f, s * 0.1f, s * 0.42f, s * 0.42f)
    quadraticTo(s * 0.1f, s * 0.38f, 0f, 0f)
}

private fun DrawScope.raute(mitte: Offset, r: Float, pinsel: Brush, grund: Color) {
    val pfad = Path().apply {
        moveTo(mitte.x, mitte.y - r)
        lineTo(mitte.x + r, mitte.y)
        lineTo(mitte.x, mitte.y + r)
        lineTo(mitte.x - r, mitte.y)
        close()
    }
    drawPath(pfad, grund)
    drawPath(pfad, pinsel, style = Stroke(1.5.dp.toPx()))
    drawCircle(pinsel, r * 0.3f, mitte)
}

/** Verzierte Trennlinie für Buchseiten. */
@Composable
fun OrnamentTrenner(modifier: Modifier = Modifier, farbe: Color = Tinte) {
    if (!design.ornamente) {
        SchlichterTrenner(modifier, farbe)
        return
    }
    Canvas(modifier.fillMaxWidth().height(22.dp)) {
        val cy = size.height / 2f
        val cx = size.width / 2f
        val luecke = 34.dp.toPx()
        val linie = 1.dp.toPx()
        drawLine(
            Brush.horizontalGradient(listOf(Color.Transparent, farbe), 0f, cx - luecke),
            Offset(0f, cy), Offset(cx - luecke, cy), linie,
        )
        drawLine(
            Brush.horizontalGradient(listOf(farbe, Color.Transparent), cx + luecke, size.width),
            Offset(cx + luecke, cy), Offset(size.width, cy), linie,
        )
        // Schnörkel links und rechts der Mitte
        for (seite in listOf(-1f, 1f)) {
            val p = Path().apply {
                moveTo(cx + seite * luecke, cy)
                cubicTo(
                    cx + seite * (luecke - 8.dp.toPx()), cy - 9.dp.toPx(),
                    cx + seite * 12.dp.toPx(), cy - 9.dp.toPx(),
                    cx + seite * 10.dp.toPx(), cy,
                )
                cubicTo(
                    cx + seite * 9.dp.toPx(), cy + 5.dp.toPx(),
                    cx + seite * 16.dp.toPx(), cy + 5.dp.toPx(),
                    cx + seite * 16.dp.toPx(), cy + 1.dp.toPx(),
                )
            }
            drawPath(p, farbe, style = Stroke(linie * 1.3f, cap = StrokeCap.Round))
        }
        val r = 4.dp.toPx()
        val raute = Path().apply {
            moveTo(cx, cy - r); lineTo(cx + r, cy); lineTo(cx, cy + r); lineTo(cx - r, cy); close()
        }
        drawPath(raute, farbe)
    }
}

/** Schlichte Trennlinie für Designs ohne Schnörkel. */
@Composable
private fun SchlichterTrenner(modifier: Modifier, farbe: Color) {
    Canvas(modifier.fillMaxWidth().height(22.dp)) {
        val cy = size.height / 2f
        val cx = size.width / 2f
        val halb = size.width * 0.28f
        drawLine(farbe.copy(alpha = farbe.alpha * 0.45f), Offset(cx - halb, cy), Offset(cx + halb, cy), 1.dp.toPx())
        drawCircle(Siegelrot, 3.dp.toPx(), Offset(cx, cy))
    }
}

/** Ein Platanenblatt (fünf Lappen), Radius 1, Spitze nach oben. */
private val platanenBlatt: Path = Path().apply {
    val schritte = 72
    for (i in 0..schritte) {
        val t = i / schritte.toFloat() * 2f * Math.PI.toFloat()
        val r = 0.45f + 0.55f * abs(cos(2.5f * t)).pow(2)
        val x = r * sin(t)
        val y = -r * cos(t)
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private class Blatt(val pos: Offset, val winkel: Float, val groesse: Float, val farbe: Color)

/**
 * Türkischer Çınarbaum (Platane), das Wahrzeichen der App.
 * [farben] = dunkel, mittel, hell.
 */
@Composable
fun CinarBaum(
    modifier: Modifier = Modifier,
    farben: List<Color> = listOf(GoldDunkel, Gold, GoldHell),
    schattenFarbe: Color = praegeschatten(0.45f),
    kessel: Boolean = design.kessel,
) {
    if (kessel) {
        Zauberkessel(modifier, farben, schattenFarbe)
        return
    }
    Spacer(
        modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val zufall = Random(1979)
            val krone = listOf(
                Triple(0.50f, 0.30f, 0.21f),
                Triple(0.30f, 0.37f, 0.17f),
                Triple(0.70f, 0.37f, 0.17f),
                Triple(0.39f, 0.19f, 0.15f),
                Triple(0.61f, 0.19f, 0.15f),
                Triple(0.15f, 0.47f, 0.11f),
                Triple(0.85f, 0.47f, 0.11f),
                Triple(0.50f, 0.46f, 0.13f),
            )
            val blaetter = ArrayList<Blatt>()
            var versuche = 0
            while (blaetter.size < 120 && versuche < 5000) {
                versuche++
                val x = zufall.nextFloat()
                val y = zufall.nextFloat() * 0.62f
                val drin = krone.any { (kx, ky, kr) ->
                    val dx = x - kx
                    val dy = y - ky
                    dx * dx + dy * dy < kr * kr
                }
                if (drin) {
                    val farbe = farben[zufall.nextInt(farben.size)]
                    blaetter += Blatt(
                        pos = Offset(x * w, y * h),
                        winkel = (zufall.nextFloat() - 0.5f) * 80f,
                        groesse = w * (0.028f + zufall.nextFloat() * 0.022f),
                        farbe = farbe.copy(alpha = 0.75f + zufall.nextFloat() * 0.25f),
                    )
                }
            }
            // dunkle Blätter zuerst, helle obenauf
            blaetter.sortBy { it.farbe.red + it.farbe.green }

            val stammPinsel = Brush.horizontalGradient(
                listOf(farben[0], farben[1], farben[2], farben[1], farben[0]),
                w * 0.40f, w * 0.60f,
            )
            val stamm = Path().apply {
                moveTo(w * 0.36f, h * 0.97f)
                cubicTo(w * 0.43f, h * 0.93f, w * 0.46f, h * 0.86f, w * 0.455f, h * 0.76f)
                cubicTo(w * 0.45f, h * 0.68f, w * 0.465f, h * 0.62f, w * 0.47f, h * 0.55f)
                lineTo(w * 0.53f, h * 0.55f)
                cubicTo(w * 0.535f, h * 0.62f, w * 0.55f, h * 0.68f, w * 0.545f, h * 0.76f)
                cubicTo(w * 0.54f, h * 0.86f, w * 0.57f, h * 0.93f, w * 0.64f, h * 0.97f)
                close()
            }
            val ansatz = Offset(w * 0.5f, h * 0.6f)
            val aeste = listOf(
                Offset(w * 0.24f, h * 0.40f) to Offset(w * 0.36f, h * 0.55f),
                Offset(w * 0.76f, h * 0.40f) to Offset(w * 0.64f, h * 0.55f),
                Offset(w * 0.38f, h * 0.22f) to Offset(w * 0.40f, h * 0.42f),
                Offset(w * 0.62f, h * 0.22f) to Offset(w * 0.60f, h * 0.42f),
                Offset(w * 0.50f, h * 0.24f) to Offset(w * 0.49f, h * 0.42f),
            ).map { (ende, kontroll) ->
                Path().apply {
                    moveTo(ansatz.x, ansatz.y)
                    quadraticTo(kontroll.x, kontroll.y, ende.x, ende.y)
                }
            }
            val astStrich = Stroke(w * 0.018f, cap = StrokeCap.Round)

            onDrawBehind {
                aeste.forEach { drawPath(it, farben[0], style = astStrich) }
                translate(w * 0.006f, w * 0.008f) {
                    drawPath(stamm, schattenFarbe)
                    blaetter.forEach { b -> blattZeichnen(b, schattenFarbe) }
                }
                drawPath(stamm, stammPinsel)
                blaetter.forEach { b -> blattZeichnen(b, b.farbe) }
                drawLine(
                    Brush.horizontalGradient(listOf(Color.Transparent, farben[1], Color.Transparent)),
                    Offset(w * 0.12f, h * 0.975f), Offset(w * 0.88f, h * 0.975f), w * 0.008f,
                )
            }
        }
    )
}

/** Wahrzeichen des Zauberbuchs: ein Kessel über kleinen Flammen, dessen Dampf zu Sternen wird. */
@Composable
fun Zauberkessel(
    modifier: Modifier = Modifier,
    farben: List<Color> = listOf(GoldDunkel, Gold, GoldHell),
    schattenFarbe: Color = praegeschatten(0.45f),
) {
    Spacer(
        modifier.drawWithCache {
            val w = size.width
            val h = size.height
            fun o(x: Float, y: Float) = Offset(x * w, y * h)
            val (dunkel, mittel, hell) = Triple(farben[0], farben[1], farben[2])
            val bauch = Path().apply {
                moveTo(w * 0.20f, h * 0.56f)
                cubicTo(w * 0.17f, h * 0.76f, w * 0.31f, h * 0.89f, w * 0.50f, h * 0.89f)
                cubicTo(w * 0.69f, h * 0.89f, w * 0.83f, h * 0.76f, w * 0.80f, h * 0.56f)
                close()
            }
            val metall = Brush.horizontalGradient(listOf(dunkel, mittel, hell, mittel, dunkel), w * 0.18f, w * 0.82f)
            val dampf = listOf(
                listOf(o(0.50f, 0.52f), o(0.42f, 0.45f), o(0.58f, 0.39f), o(0.49f, 0.33f), o(0.41f, 0.27f), o(0.55f, 0.22f), o(0.48f, 0.16f)),
                listOf(o(0.40f, 0.53f), o(0.32f, 0.47f), o(0.44f, 0.41f), o(0.37f, 0.35f), o(0.31f, 0.30f), o(0.38f, 0.24f)),
                listOf(o(0.60f, 0.53f), o(0.68f, 0.47f), o(0.56f, 0.41f), o(0.63f, 0.35f), o(0.69f, 0.30f), o(0.62f, 0.24f)),
            ).map { punkte ->
                Path().apply {
                    moveTo(punkte[0].x, punkte[0].y)
                    var i = 1
                    while (i + 1 < punkte.size) {
                        quadraticTo(punkte[i].x, punkte[i].y, punkte[i + 1].x, punkte[i + 1].y)
                        i += 2
                    }
                }
            }
            val sterne = listOf(
                Triple(0.36f, 0.17f, 0.030f), Triple(0.50f, 0.08f, 0.040f), Triple(0.64f, 0.18f, 0.026f),
                Triple(0.43f, 0.04f, 0.018f), Triple(0.59f, 0.03f, 0.016f), Triple(0.29f, 0.08f, 0.016f),
            ).map { (x, y, r) -> stern(Offset(x * w, y * h), r * w) }
            val flammen = Path().apply {
                moveTo(w * 0.42f, h * 0.99f)
                cubicTo(w * 0.40f, h * 0.94f, w * 0.46f, h * 0.92f, w * 0.44f, h * 0.88f)
                cubicTo(w * 0.49f, h * 0.92f, w * 0.50f, h * 0.95f, w * 0.48f, h * 0.99f)
                close()
                moveTo(w * 0.52f, h * 0.99f)
                cubicTo(w * 0.50f, h * 0.93f, w * 0.57f, h * 0.91f, w * 0.55f, h * 0.86f)
                cubicTo(w * 0.61f, h * 0.91f, w * 0.60f, h * 0.95f, w * 0.58f, h * 0.99f)
                close()
            }
            val dampfStrich = Stroke(w * 0.013f, cap = StrokeCap.Round)
            val beinStrich = Stroke(w * 0.03f, cap = StrokeCap.Round)
            val randStrich = Stroke(w * 0.012f)
            onDrawBehind {
                dampf.forEachIndexed { i, p -> drawPath(p, hell.copy(alpha = if (i == 0) 0.8f else 0.55f), style = dampfStrich) }
                sterne.forEach { drawPath(it, hell) }
                drawPath(flammen, hell.copy(alpha = 0.9f))
                drawLine(dunkel, o(0.29f, 0.84f), o(0.24f, 0.97f), beinStrich.width, StrokeCap.Round)
                drawLine(dunkel, o(0.71f, 0.84f), o(0.76f, 0.97f), beinStrich.width, StrokeCap.Round)
                translate(w * 0.008f, w * 0.01f) { drawPath(bauch, schattenFarbe) }
                drawPath(bauch, metall)
                drawPath(bauch, dunkel, style = randStrich)
                // Henkel
                drawArc(dunkel, 150f, 120f, false, o(0.10f, 0.50f), androidx.compose.ui.geometry.Size(w * 0.14f, h * 0.10f), style = beinStrich)
                drawArc(dunkel, 270f, 120f, false, o(0.76f, 0.50f), androidx.compose.ui.geometry.Size(w * 0.14f, h * 0.10f), style = beinStrich)
                // Rand oben
                drawOval(dunkel, o(0.16f, 0.515f), androidx.compose.ui.geometry.Size(w * 0.68f, h * 0.10f))
                drawOval(mittel, o(0.16f, 0.515f), androidx.compose.ui.geometry.Size(w * 0.68f, h * 0.10f), style = randStrich)
                drawOval(hell.copy(alpha = 0.45f), o(0.22f, 0.535f), androidx.compose.ui.geometry.Size(w * 0.56f, h * 0.06f))
            }
        }
    )
}

private fun stern(c: Offset, r: Float): Path = Path().apply {
    val k = r * 0.28f
    moveTo(c.x, c.y - r)
    lineTo(c.x + k, c.y - k); lineTo(c.x + r, c.y); lineTo(c.x + k, c.y + k)
    lineTo(c.x, c.y + r); lineTo(c.x - k, c.y + k); lineTo(c.x - r, c.y); lineTo(c.x - k, c.y - k)
    close()
}

private fun DrawScope.blattZeichnen(b: Blatt, farbe: Color) {
    withTransform({
        translate(b.pos.x, b.pos.y)
        rotate(b.winkel, pivot = Offset.Zero)
        scale(b.groesse, b.groesse, pivot = Offset.Zero)
    }) {
        drawPath(platanenBlatt, farbe)
    }
}
