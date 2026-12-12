package de.kuechenschaetze.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val TAU = (2 * PI).toFloat()

/** 0..1: wie weit [t] im Abschnitt [von]..[bis] liegt. */
private fun teil(t: Float, von: Float, bis: Float) = ((t - von) / (bis - von)).coerceIn(0f, 1f)

/** Weiches Ein- und Ausschwingen. */
private fun weich(x: Float) = x * x * (3f - 2f * x)

private fun mix(a: Float, b: Float, x: Float) = a + (b - a) * x

/** Vierzackiger Stern um [c] mit Radius [r]. */
internal fun stern(c: Offset, r: Float): Path = Path().apply {
    val k = r * 0.28f
    moveTo(c.x, c.y - r)
    lineTo(c.x + k, c.y - k); lineTo(c.x + r, c.y); lineTo(c.x + k, c.y + k)
    lineTo(c.x, c.y + r); lineTo(c.x - k, c.y + k); lineTo(c.x - r, c.y); lineTo(c.x - k, c.y - k)
    close()
}

private class Glanz(val dx: Float, val tempo: Int, val phase: Float, val groesse: Float)

/** Endlos laufende Zeit 0..1 für [dauer] Millisekunden, oder ein fester Wert ohne Animation. */
@Composable
private fun zauberZeit(dauer: Int, animiert: Boolean, fest: Float): State<Float> =
    if (animiert) {
        rememberInfiniteTransition(label = "Zauber").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(dauer, easing = LinearEasing)),
            label = "Zeit",
        )
    } else {
        remember { androidx.compose.runtime.mutableFloatStateOf(fest) }
    }

/**
 * Wahrzeichen des Zauberbuchs: ein Buch, das sich langsam aufschlägt.
 * Aus den Seiten steigen funkelnde Sterne. [farben] = dunkel, mittel, hell.
 */
@Composable
fun ZauberbuchEmblem(
    modifier: Modifier = Modifier,
    farben: List<Color> = listOf(GoldDunkel, Gold, GoldHell),
    schattenFarbe: Color = praegeschatten(0.45f),
    animiert: Boolean = true,
) {
    val auf = remember { Animatable(if (animiert) 0f else 1f) }
    if (animiert) {
        LaunchedEffect(Unit) {
            delay(600)
            auf.animateTo(1f, tween(1900, easing = FastOutSlowInEasing))
        }
    }
    val zeit = zauberZeit(7000, animiert, 0.35f)
    val glanz = remember {
        val z = Random(7)
        List(16) { Glanz(z.nextFloat() * 2f - 1f, 1 + z.nextInt(2), z.nextFloat(), 0.6f + z.nextFloat() * 0.6f) }
    }
    Spacer(
        modifier.drawBehind {
            buchZeichnen(auf.value, zeit.value, glanz, farben, schattenFarbe)
        },
    )
}

private fun DrawScope.buchZeichnen(p: Float, t: Float, glanz: List<Glanz>, farben: List<Color>, schatten: Color) {
    val w = size.width
    val h = size.height
    val (dunkel, mittel, hell) = Triple(farben[0], farben[1], farben[2])
    val mitteX = w * 0.5f
    val oben = h * 0.44f
    val unten = h * 0.84f
    val breit = w * 0.35f
    val rand = w * 0.025f
    val bogen = h * 0.035f * teil(p, 0.3f, 1f)
    val offen = teil(p, 0.45f, 1f)
    val winkel = p * PI.toFloat()
    val c = cos(winkel)
    val hebung = h * 0.05f * sin(winkel)

    // geschlossen sitzt das Buch mittig, aufgeschlagen ebenfalls
    translate(-(breit + rand) * (1f + c) / 4f, 0f) {
        buchTeile(p, t, glanz, w, h, dunkel, mittel, hell, schatten, mitteX, oben, unten, breit, rand, bogen, offen, c, hebung)
    }
}

private fun DrawScope.buchTeile(
    p: Float, t: Float, glanz: List<Glanz>, w: Float, h: Float,
    dunkel: Color, mittel: Color, hell: Color, schatten: Color,
    mitteX: Float, oben: Float, unten: Float, breit: Float, rand: Float,
    bogen: Float, offen: Float, c: Float, hebung: Float,
) {
    // Schatten unter dem Buch
    drawOval(
        schatten.copy(alpha = schatten.alpha * 0.8f),
        Offset(mitteX - breit * (0.3f + 0.75f * p), unten + rand * 0.6f),
        Size(breit * (1.3f + 0.75f * p) , h * 0.05f),
    )

    // Rückdeckel und rechte Seite
    drawRect(dunkel, Offset(mitteX, oben - rand), Size(breit + rand, unten - oben + 2 * rand))
    val rechts = Path().apply {
        moveTo(mitteX, oben + bogen)
        quadraticTo(mitteX + breit * 0.45f, oben - bogen * 0.4f, mitteX + breit, oben)
        lineTo(mitteX + breit, unten)
        quadraticTo(mitteX + breit * 0.45f, unten - bogen * 0.6f, mitteX, unten + bogen * 0.3f)
        close()
    }
    drawPath(rechts, Brush.horizontalGradient(listOf(mittel, hell, hell), mitteX, mitteX + breit))
    // Seitenschnitt
    for (i in 1..3) {
        val x = mitteX + breit - i * w * 0.006f
        drawLine(dunkel.copy(alpha = 0.35f), Offset(x, oben + h * 0.01f), Offset(x, unten - h * 0.01f), w * 0.003f)
    }
    // Schriftzeilen
    if (offen > 0f) {
        val zeilen = 7
        for (i in 0 until zeilen) {
            val y = oben + (unten - oben) * (0.2f + i * 0.1f)
            val laenge = if (i % 3 == 2) 0.45f else 0.72f
            drawLine(
                dunkel.copy(alpha = 0.45f * offen),
                Offset(mitteX + breit * 0.14f, y),
                Offset(mitteX + breit * (0.14f + laenge), y),
                w * 0.006f,
                StrokeCap.Round,
            )
        }
    }

    // Schein aus den Seiten
    if (offen > 0f) {
        val puls = 0.75f + 0.25f * sin(t * TAU * 2f)
        drawCircle(
            Brush.radialGradient(
                listOf(hell.copy(alpha = 0.45f * offen * puls), Color.Transparent),
                center = Offset(mitteX, oben),
                radius = w * 0.48f,
            ),
            radius = w * 0.48f,
            center = Offset(mitteX, oben),
        )
    }

    // Vorderdeckel, um den Rücken gedreht
    val fern = mitteX + (breit + rand) * c
    val deckel = Path().apply {
        moveTo(mitteX, oben - rand)
        lineTo(fern, oben - rand - hebung)
        lineTo(fern, unten + rand + hebung)
        lineTo(mitteX, unten + rand)
        close()
    }
    if (c > 0.02f) {
        // Außenseite: Goldprägung mit Mondsichel und Stern
        drawPath(deckel, Brush.horizontalGradient(listOf(dunkel, mittel, hell, mittel, dunkel), mitteX, fern))
        drawPath(deckel, dunkel, style = Stroke(w * 0.008f))
        val innen = Path().apply {
            val e = (breit + rand) * c
            moveTo(mitteX + e * 0.12f, oben + rand * 0.6f - hebung * 0.12f)
            lineTo(mitteX + e * 0.88f, oben + rand * 0.6f - hebung * 0.88f)
            lineTo(mitteX + e * 0.88f, unten - rand * 0.6f + hebung * 0.88f)
            lineTo(mitteX + e * 0.12f, unten - rand * 0.6f + hebung * 0.12f)
            close()
        }
        drawPath(innen, dunkel.copy(alpha = 0.7f), style = Stroke(w * 0.005f))
        val mx = mitteX + (breit + rand) * c * 0.5f
        val my = (oben + unten) / 2f
        val r = w * 0.075f
        withTransform({ scale(c, 1f, Offset(mx, my)) }) {
            val mond = Path().apply {
                addOval(androidx.compose.ui.geometry.Rect(Offset(mx, my), r))
                op(this, Path().apply { addOval(androidx.compose.ui.geometry.Rect(Offset(mx + r * 0.45f, my - r * 0.25f), r * 0.85f)) }, androidx.compose.ui.graphics.PathOperation.Difference)
            }
            drawPath(mond, dunkel)
            drawPath(stern(Offset(mx + r * 0.75f, my - r * 0.55f), r * 0.45f), dunkel)
        }
    } else if (c < -0.02f) {
        // Innenseite: Deckelpappe mit Vorsatzblatt
        drawPath(deckel, dunkel)
        val e = (breit + rand) * c
        val blatt = Path().apply {
            moveTo(mitteX, oben + bogen)
            quadraticTo(mitteX + e * 0.45f, oben - bogen * 0.4f - hebung * 0.45f, mitteX + e * 0.93f, oben - hebung * 0.93f)
            lineTo(mitteX + e * 0.93f, unten + hebung * 0.93f)
            quadraticTo(mitteX + e * 0.45f, unten - bogen * 0.6f + hebung * 0.45f, mitteX, unten + bogen * 0.3f)
            close()
        }
        drawPath(blatt, Brush.horizontalGradient(listOf(hell, hell, mittel), mitteX + e, mitteX))
        val sx = mitteX + e * 0.5f
        val sy = (oben + unten) / 2f
        drawPath(stern(Offset(sx, sy), w * 0.06f * -c), dunkel.copy(alpha = 0.4f * offen))
        drawCircle(dunkel.copy(alpha = 0.3f * offen), w * 0.1f * -c, Offset(sx, sy), style = Stroke(w * 0.004f))
    }

    // Rücken und Lesebändchen
    drawLine(dunkel, Offset(mitteX, oben + bogen), Offset(mitteX, unten + bogen * 0.3f), w * 0.008f)
    if (offen > 0f) {
        val band = Path().apply {
            moveTo(mitteX + w * 0.02f, unten)
            lineTo(mitteX + w * 0.05f, unten + h * 0.09f * offen)
            lineTo(mitteX + w * 0.035f, unten + h * 0.075f * offen)
            lineTo(mitteX + w * 0.02f, unten + h * 0.095f * offen)
            close()
        }
        drawPath(band, mittel.copy(alpha = offen))
    }

    // Funkelnde Sterne aus den Seiten
    if (offen > 0f) {
        glanz.forEach { g ->
            val u = ((t * g.tempo + g.phase) % 1f)
            val x = mitteX + g.dx * w * 0.32f * u + sin((u * 2f + g.phase) * TAU) * w * 0.015f
            val y = oben - u * h * 0.42f
            val a = offen * sin(u * PI.toFloat())
            val funkeln = 0.65f + 0.35f * sin((t * 6f + g.phase) * TAU)
            val r = w * 0.022f * g.groesse * (1f - 0.35f * u) * funkeln
            drawCircle(hell.copy(alpha = a * 0.25f), r * 1.8f, Offset(x, y))
            drawPath(stern(Offset(x, y), r), hell.copy(alpha = a))
        }
    }
}

private class Funkenflug(val verzug: Float, val streuung: Float, val ziel: Float, val groesse: Float)

/**
 * Szene: Ein Zauberstab schwingt über dem Kessel, Funken fliegen hinein,
 * und aus dem Kessel steigt ein dampfendes Gericht auf. Läuft endlos.
 */
@Composable
fun ZauberkesselSzene(
    modifier: Modifier = Modifier,
    farben: List<Color> = listOf(GoldDunkel, Gold, GoldHell),
    schattenFarbe: Color = praegeschatten(0.45f),
) {
    val zeit = zauberZeit(5600, true, 0f)
    val funken = remember {
        val z = Random(1979)
        List(14) { Funkenflug(z.nextFloat() * 0.16f, z.nextFloat() * 2f - 1f, z.nextFloat() * 2f - 1f, 0.6f + z.nextFloat() * 0.6f) }
    }
    Spacer(modifier.drawBehind { szeneZeichnen(zeit.value, funken, farben, schattenFarbe) })
}

private fun DrawScope.szeneZeichnen(t: Float, funken: List<Funkenflug>, farben: List<Color>, schatten: Color) {
    val w = size.width
    val h = size.height
    val (dunkel, mittel, hell) = Triple(farben[0], farben[1], farben[2])
    fun o(x: Float, y: Float) = Offset(x * w, y * h)
    val mund = o(0.5f, 0.57f)

    // Zauberstab: ausholen, schwingen, zurück, sanft wiegen
    val winkelGrad = when {
        t < 0.12f -> mix(225f, 238f, weich(teil(t, 0f, 0.12f)))
        t < 0.26f -> mix(238f, 167f, weich(teil(t, 0.12f, 0.26f)))
        t < 0.42f -> 167f + 2f * sin(teil(t, 0.26f, 0.42f) * TAU * 2f)
        t < 0.62f -> mix(167f, 225f, weich(teil(t, 0.42f, 0.62f)))
        else -> 225f + 4f * sin(teil(t, 0.62f, 1f) * TAU)
    }
    val a = winkelGrad / 180f * PI.toFloat()
    val hand = o(0.92f, 0.32f)
    val laenge = w * 0.38f
    val spitze = Offset(hand.x + cos(a) * laenge, hand.y + sin(a) * laenge)
    val zauber = teil(t, 0.18f, 0.28f) * (1f - teil(t, 0.48f, 0.6f))

    // Kessel mit Flammen
    kesselZeichnen(t, dunkel, mittel, hell, schatten)

    // Aufblitzen im Kessel
    val blitz = teil(t, 0.46f, 0.53f) * (1f - teil(t, 0.53f, 0.7f))
    if (blitz > 0f) {
        drawCircle(
            Brush.radialGradient(listOf(hell.copy(alpha = 0.8f * blitz), Color.Transparent), mund, w * 0.4f),
            radius = w * 0.4f, center = mund,
        )
    }

    // Gericht steigt auf
    val steigen = weich(teil(t, 0.5f, 0.74f))
    val vergehen = teil(t, 0.9f, 1f)
    if (t >= 0.5f) {
        val sichtbar = steigen * (1f - vergehen)
        val mitte = Offset(mund.x, mix(mund.y, h * 0.32f, steigen))
        gerichtZeichnen(mitte, w * 0.3f * mix(0.3f, 1f, steigen), sichtbar, t, vergehen, dunkel, mittel, hell)
    }

    // Funkenflug vom Stab in den Kessel
    funken.forEach { f ->
        val u = teil(t, 0.24f + f.verzug, 0.38f + f.verzug)
        if (u <= 0f || u >= 1f) return@forEach
        val start = spitze
        val ziel = Offset(mund.x + f.ziel * w * 0.12f, mund.y)
        val kontroll = Offset(w * (0.62f + f.streuung * 0.06f), h * (0.42f + f.streuung * 0.05f))
        val v = 1f - u
        val pos = Offset(
            v * v * start.x + 2 * v * u * kontroll.x + u * u * ziel.x,
            v * v * start.y + 2 * v * u * kontroll.y + u * u * ziel.y,
        )
        val r = w * 0.018f * f.groesse * (1f - 0.4f * u)
        drawCircle(hell.copy(alpha = 0.3f * v), r * 2f, pos)
        drawPath(stern(pos, r), hell.copy(alpha = 0.6f + 0.4f * v))
    }

    // Zauberstab zeichnen
    val griffEnde = Offset(hand.x + cos(a) * laenge * 0.32f, hand.y + sin(a) * laenge * 0.32f)
    translate(w * 0.006f, w * 0.008f) {
        drawLine(schatten, hand, spitze, w * 0.028f, StrokeCap.Round)
    }
    drawLine(dunkel, hand, spitze, w * 0.022f, StrokeCap.Round)
    drawLine(
        Brush.linearGradient(listOf(dunkel, mittel, dunkel), hand, griffEnde),
        hand, griffEnde, w * 0.034f, StrokeCap.Round,
    )
    val ring = Offset(hand.x + cos(a) * laenge * 0.34f, hand.y + sin(a) * laenge * 0.34f)
    drawCircle(hell, w * 0.02f, ring)
    val puls = 0.8f + 0.2f * sin(t * TAU * 4f)
    drawCircle(
        Brush.radialGradient(listOf(hell.copy(alpha = 0.35f + 0.5f * zauber), Color.Transparent), spitze, w * (0.06f + 0.08f * zauber)),
        radius = w * (0.06f + 0.08f * zauber), center = spitze,
    )
    drawPath(stern(spitze, w * (0.03f + 0.025f * zauber) * puls), hell)
}

private fun DrawScope.kesselZeichnen(t: Float, dunkel: Color, mittel: Color, hell: Color, schatten: Color) {
    val w = size.width
    val h = size.height
    fun o(x: Float, y: Float) = Offset(x * w, y * h)
    val bauch = Path().apply {
        moveTo(w * 0.20f, h * 0.58f)
        cubicTo(w * 0.17f, h * 0.78f, w * 0.31f, h * 0.90f, w * 0.50f, h * 0.90f)
        cubicTo(w * 0.69f, h * 0.90f, w * 0.83f, h * 0.78f, w * 0.80f, h * 0.58f)
        close()
    }
    val flackern = 1f + 0.12f * sin(t * TAU * 7f)
    val flammen = Path().apply {
        val s = h * 0.1f * flackern
        moveTo(w * 0.42f, h * 0.99f)
        cubicTo(w * 0.40f, h * 0.99f - s * 0.5f, w * 0.46f, h * 0.99f - s * 0.7f, w * 0.44f, h * 0.99f - s)
        cubicTo(w * 0.49f, h * 0.99f - s * 0.7f, w * 0.50f, h * 0.99f - s * 0.4f, w * 0.48f, h * 0.99f)
        close()
        val s2 = h * 0.12f * (2f - flackern)
        moveTo(w * 0.52f, h * 0.99f)
        cubicTo(w * 0.50f, h * 0.99f - s2 * 0.5f, w * 0.57f, h * 0.99f - s2 * 0.7f, w * 0.55f, h * 0.99f - s2)
        cubicTo(w * 0.61f, h * 0.99f - s2 * 0.7f, w * 0.60f, h * 0.99f - s2 * 0.4f, w * 0.58f, h * 0.99f)
        close()
    }
    val bein = w * 0.03f
    drawPath(flammen, hell.copy(alpha = 0.9f))
    drawLine(dunkel, o(0.29f, 0.85f), o(0.24f, 0.98f), bein, StrokeCap.Round)
    drawLine(dunkel, o(0.71f, 0.85f), o(0.76f, 0.98f), bein, StrokeCap.Round)
    translate(w * 0.008f, w * 0.01f) { drawPath(bauch, schatten) }
    drawPath(bauch, Brush.horizontalGradient(listOf(dunkel, mittel, hell, mittel, dunkel), w * 0.18f, w * 0.82f))
    drawPath(bauch, dunkel, style = Stroke(w * 0.012f))
    drawArc(dunkel, 150f, 120f, false, o(0.10f, 0.52f), Size(w * 0.14f, h * 0.10f), style = Stroke(bein, cap = StrokeCap.Round))
    drawArc(dunkel, 270f, 120f, false, o(0.76f, 0.52f), Size(w * 0.14f, h * 0.10f), style = Stroke(bein, cap = StrokeCap.Round))
    drawOval(dunkel, o(0.16f, 0.535f), Size(w * 0.68f, h * 0.10f))
    drawOval(mittel, o(0.16f, 0.535f), Size(w * 0.68f, h * 0.10f), style = Stroke(w * 0.012f))
    drawOval(hell.copy(alpha = 0.45f), o(0.22f, 0.555f), Size(w * 0.56f, h * 0.06f))
    // kleine Blasen
    for (i in 0 until 4) {
        val u = (t * 2f + i * 0.25f) % 1f
        val x = w * (0.32f + i * 0.12f)
        drawCircle(hell.copy(alpha = 0.6f * (1f - u)), w * 0.012f * (0.6f + u), Offset(x, h * (0.585f - 0.06f * u)), style = Stroke(w * 0.004f))
    }
}

private fun DrawScope.gerichtZeichnen(
    m: Offset, e: Float, sichtbar: Float, t: Float, vergehen: Float,
    dunkel: Color, mittel: Color, hell: Color,
) {
    if (sichtbar <= 0f) return
    fun f(c: Color, alpha: Float = 1f) = c.copy(alpha = c.alpha * alpha * sichtbar)
    // Glanz dahinter
    drawCircle(
        Brush.radialGradient(listOf(f(hell, 0.35f), Color.Transparent), m, e * 1.1f),
        radius = e * 1.1f, center = m,
    )
    // Teller
    drawOval(f(mittel), Offset(m.x - e * 0.55f, m.y + e * 0.18f), Size(e * 1.1f, e * 0.2f))
    drawOval(f(dunkel), Offset(m.x - e * 0.55f, m.y + e * 0.18f), Size(e * 1.1f, e * 0.2f), style = Stroke(e * 0.03f))
    // Schale
    val schale = Path().apply {
        moveTo(m.x - e * 0.4f, m.y)
        cubicTo(m.x - e * 0.38f, m.y + e * 0.3f, m.x + e * 0.38f, m.y + e * 0.3f, m.x + e * 0.4f, m.y)
        close()
    }
    drawPath(schale, Brush.horizontalGradient(listOf(f(dunkel), f(mittel), f(hell), f(mittel), f(dunkel)), m.x - e * 0.4f, m.x + e * 0.4f))
    drawPath(schale, f(dunkel), style = Stroke(e * 0.025f))
    // Speise
    drawOval(f(hell), Offset(m.x - e * 0.38f, m.y - e * 0.07f), Size(e * 0.76f, e * 0.14f))
    drawOval(f(dunkel, 0.6f), Offset(m.x - e * 0.38f, m.y - e * 0.07f), Size(e * 0.76f, e * 0.14f), style = Stroke(e * 0.02f))
    listOf(-0.18f to -0.01f, 0.05f to 0.02f, 0.2f to -0.02f, -0.05f to -0.03f).forEach { (dx, dy) ->
        drawCircle(f(dunkel, 0.55f), e * 0.025f, Offset(m.x + dx * e, m.y + dy * e))
    }
    // Dampf
    for (i in -1..1) {
        val x0 = m.x + i * e * 0.16f
        val wiegen = sin((t * 3f + i * 0.3f) * TAU) * e * 0.04f
        val dampf = Path().apply {
            moveTo(x0, m.y - e * 0.1f)
            quadraticTo(x0 - e * 0.08f + wiegen, m.y - e * 0.22f, x0 + wiegen, m.y - e * 0.32f)
            quadraticTo(x0 + e * 0.08f + wiegen, m.y - e * 0.42f, x0 + wiegen * 0.5f, m.y - e * 0.52f)
        }
        drawPath(dampf, f(hell, if (i == 0) 0.85f else 0.6f), style = Stroke(e * 0.03f, cap = StrokeCap.Round))
    }
    // Funkeln rundherum, beim Vergehen auseinander
    for (i in 0 until 6) {
        val wnk = i / 6f * TAU + 0.4f
        val abstand = e * (0.7f + 0.5f * vergehen)
        val p = Offset(m.x + cos(wnk) * abstand, m.y - e * 0.1f + sin(wnk) * abstand * 0.7f)
        val funkeln = 0.5f + 0.5f * sin((t * 5f + i / 6f) * TAU)
        drawPath(stern(p, e * 0.07f * (0.5f + funkeln)), f(hell, 0.4f + 0.6f * funkeln))
    }
}
