package de.kuechenschaetze.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.zIndex
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private const val TAU = (2 * PI).toFloat()

/** 0..1: wie weit [t] im Abschnitt [von]..[bis] liegt. */
private fun teil(t: Float, von: Float, bis: Float) = ((t - von) / (bis - von)).coerceIn(0f, 1f)

/** Weiches Ein- und Ausschwingen. */
private fun weich(x: Float) = x * x * (3f - 2f * x)

/** Kubisch beschleunigen und abbremsen – wie eine Hand, die eine Seite umlegt. */
private fun sanft(x: Float) = if (x < 0.5f) 4f * x * x * x else 1f - (-2f * x + 2f).let { it * it * it } / 2f

private fun mix(a: Float, b: Float, x: Float) = a + (b - a) * x

/** Vierzackiger Stern um [c] mit Radius [r]. */
internal fun stern(c: Offset, r: Float): Path = Path().apply {
    val k = r * 0.28f
    moveTo(c.x, c.y - r)
    lineTo(c.x + k, c.y - k); lineTo(c.x + r, c.y); lineTo(c.x + k, c.y + k)
    lineTo(c.x, c.y + r); lineTo(c.x - k, c.y + k); lineTo(c.x - r, c.y); lineTo(c.x - k, c.y - k)
    close()
}

/**
 * Laufende Zeit in Sekunden, Bild für Bild im Takt des Bildschirms.
 * [proBild] bekommt Zeit und Abstand zum letzten Bild (für die Funken-Physik).
 */
@Composable
private fun bildZeit(aktiv: Boolean, fest: Float, proBild: (Float, Float) -> Unit): State<Float> {
    val zeit = remember { mutableFloatStateOf(fest) }
    val schritt by rememberUpdatedState(proBild)
    if (aktiv) {
        LaunchedEffect(Unit) {
            var vorher = -1L
            var t = 0f
            while (true) {
                withFrameNanos { n ->
                    val dt = if (vorher < 0) 0f else ((n - vorher) / 1e9f).coerceAtMost(0.05f)
                    vorher = n
                    t += dt
                    schritt(t, dt)
                    zeit.floatValue = t
                }
            }
        }
    }
    return zeit
}

/* ---------- Funken mit einfacher Physik ---------- */

private class Teilchen {
    var aktiv = false
    var x = 0f
    var y = 0f
    var vx = 0f
    var vy = 0f
    var schwere = 0f
    var alter = 0f
    var dauer = 1f
    var groesse = 0f
    var phase = 0f
}

/** Funken in Anteilen der Fläche (0..1): Schwere, Luftwiderstand, Flirren, Verglühen. */
private class Funkenwerk(anzahl: Int, seed: Int) {
    val teile = Array(anzahl) { Teilchen() }
    val z = Random(seed)
    var bremse = 1.1f

    fun zufall(von: Float, bis: Float) = von + (bis - von) * z.nextFloat()

    fun spruehe(x: Float, y: Float, vx: Float, vy: Float, streu: Float, schwere: Float, dauer: Float, groesse: Float) {
        val t = teile.firstOrNull { !it.aktiv } ?: return
        t.aktiv = true
        t.x = x
        t.y = y
        t.vx = vx + zufall(-streu, streu)
        t.vy = vy + zufall(-streu, streu)
        t.schwere = schwere
        t.alter = 0f
        t.dauer = dauer * zufall(0.7f, 1.3f)
        t.groesse = groesse * zufall(0.5f, 1.4f)
        t.phase = z.nextFloat()
    }

    fun schritt(dt: Float) {
        val d = (1f - bremse * dt).coerceAtLeast(0f)
        for (t in teile) {
            if (!t.aktiv) continue
            t.alter += dt
            if (t.alter >= t.dauer) {
                t.aktiv = false
                continue
            }
            t.vy += t.schwere * dt
            t.vx += sin((t.alter * 2.3f + t.phase) * TAU) * 0.12f * dt
            t.vx *= d
            t.vy *= d
            t.x += t.vx * dt
            t.y += t.vy * dt
        }
    }

    fun zeichnen(s: DrawScope, farbe: Color, zeit: Float) {
        val w = s.size.width
        val h = s.size.height
        for (t in teile) {
            if (!t.aktiv) continue
            val u = t.alter / t.dauer
            val a = teil(u, 0f, 0.12f) * (1f - u) * (1f - u)
            val funkeln = 0.6f + 0.4f * sin((zeit * 6f + t.phase * 3f) * TAU)
            val p = Offset(t.x * w, t.y * h)
            val r = t.groesse * w * (0.75f + 0.25f * funkeln)
            s.drawCircle(farbe.copy(alpha = 0.22f * a), r * 2.4f, p)
            if (t.groesse > 0.011f) {
                s.drawPath(stern(p, r), farbe.copy(alpha = a * (0.7f + 0.3f * funkeln)))
            } else {
                s.drawCircle(farbe.copy(alpha = a), r * 0.55f, p)
            }
        }
    }
}

/* ---------- Das Zauberbuch ---------- */

private const val SEITEN = 4
private const val UMBLAETTERN_AB = 5.2f
private const val UMBLAETTERN_TAKT = 6.5f
private const val UMBLAETTERN_DAUER = 1.5f

/** Winkel des Deckels in Grad: 0 = zu, 180 = ganz aufgeschlagen. */
private fun deckelWinkel(t: Float) = 180f * sanft(teil(t, 0.7f, 2.5f))

/** Winkel der Seite [i]: nacheinander aufgefächert, leicht gestaffelt liegen sie links. */
private fun seitenWinkel(i: Int, t: Float): Float {
    val start = 1.75f + 0.2f * i
    val ziel = 178.5f - i * 1.6f
    return ziel * sanft(teil(t, start, start + 1.15f))
}

/** Winkel der Seite, die sich danach immer wieder von selbst umblättert (-1 = keine). */
private fun blaetterWinkel(t: Float): Float {
    if (t < UMBLAETTERN_AB) return -1f
    val u = ((t - UMBLAETTERN_AB) % UMBLAETTERN_TAKT) / UMBLAETTERN_DAUER
    return if (u >= 1f) -1f else 172f * sanft(u)
}

private fun buchOffen(t: Float) = teil(t, 1.6f, 3.0f)

/**
 * Wahrzeichen des Zauberbuchs: Ein Buch, leicht geneigt im Raum, schlägt den Deckel auf,
 * die Seiten fächern sich nacheinander auf, Licht steigt aus der Mitte, Funken schweben empor.
 * Danach blättert es sich ab und zu von selbst um. [farben] = dunkel, mittel, hell.
 */
@Composable
fun ZauberbuchEmblem(
    modifier: Modifier = Modifier,
    farben: List<Color> = listOf(GoldDunkel, Gold, GoldHell),
    schattenFarbe: Color = praegeschatten(0.45f),
    animiert: Boolean = true,
) {
    val (dunkel, mittel, hell) = Triple(farben[0], farben[1], farben[2])
    val werk = remember { Funkenwerk(120, 7).apply { bremse = 0.8f } }
    val takt = remember { floatArrayOf(0f, -1f) }
    val zeit = bildZeit(animiert, fest = 4.2f) { t, dt ->
        val offen = buchOffen(t)
        val blatt = blaetterWinkel(t)
        // Funkenstoß beim Aufschlagen und bei jedem Umblättern
        val stoss = teil(t, 2.0f, 2.3f) * (1f - teil(t, 2.9f, 3.6f)) + if (blatt in 60f..150f) 0.6f else 0f
        if (offen > 0f) {
            takt[0] += dt * (7f + 55f * stoss) * offen
            while (takt[0] >= 1f) {
                takt[0] -= 1f
                val dx = werk.zufall(-1f, 1f)
                werk.spruehe(
                    x = 0.5f + dx * 0.16f, y = 0.47f + werk.zufall(0f, 0.08f),
                    vx = dx * 0.05f, vy = -werk.zufall(0.12f, 0.32f) * (1f + stoss),
                    streu = 0.04f, schwere = -0.05f, dauer = 2.2f, groesse = 0.014f,
                )
            }
        }
        werk.schritt(dt)
    }

    BoxWithConstraints(modifier) {
        val s: Dp = min(maxWidth, maxHeight)
        val breit = s * 0.34f
        val hoch = s * 0.44f
        val rand = s * 0.022f
        val oben = s * 0.40f
        val mitte = s * 0.5f

        Box(
            Modifier
                .size(s)
                .graphicsLayer {
                    val t = zeit.value
                    val zu = 1f - deckelWinkel(t) / 180f
                    translationX = -(breit + rand).toPx() / 2f * zu
                    translationY = sin(t * 1.15f) * s.toPx() * 0.012f
                    rotationX = 16f
                    rotationZ = sin(t * 0.7f) * 1.2f
                    cameraDistance = 14f * density
                },
        ) {
            // Schatten, rechter Buchblock, wandernde Schatten und Licht aus der Mitte
            Canvas(Modifier.size(s).zIndex(0f)) {
                val t = zeit.value
                buchBlock(t, dunkel, mittel, hell, schattenFarbe, mitte.toPx(), oben.toPx(), breit.toPx(), hoch.toPx(), rand.toPx())
            }
            // Blätter: Deckel, vier Seiten, eine Seite zum Umblättern
            for (i in -1..SEITEN) {
                val winkel: (Float) -> Float = when (i) {
                    -1 -> ::deckelWinkel
                    SEITEN -> ::blaetterWinkel
                    else -> { t -> seitenWinkel(i, t) }
                }
                val ebene by remember(i) {
                    derivedStateOf {
                        val a = winkel(zeit.value)
                        val links = a >= 170f
                        when {
                            i == SEITEN -> 30f
                            a in 0.5f..170f -> 20f + i
                            links -> 2f + i
                            else -> 10f - i
                        }
                    }
                }
                val deckel = i == -1
                Box(
                    Modifier
                        .zIndex(ebene)
                        .offset(x = mitte, y = if (deckel) oben - rand else oben)
                        .size(if (deckel) breit + rand else breit, if (deckel) hoch + rand * 2 else hoch)
                        .graphicsLayer {
                            val a = winkel(zeit.value)
                            alpha = if (a < 0f) 0f else 1f
                            rotationY = -a.coerceAtLeast(0f)
                            transformOrigin = TransformOrigin(0f, 0.5f)
                            cameraDistance = 10f * density
                        }
                        .drawBehind {
                            val t = zeit.value
                            val a = winkel(t)
                            if (a >= 0f) blattZeichnen(a, t, deckel, dunkel, mittel, hell)
                        },
                )
            }
        }
        // Funken schweben frei im Raum, über allem
        Canvas(Modifier.size(s)) {
            val t = zeit.value
            if (animiert) {
                werk.zeichnen(this, hell, t)
            } else {
                listOf(Triple(0.42f, 0.30f, 0.020f), Triple(0.55f, 0.22f, 0.026f), Triple(0.62f, 0.34f, 0.016f), Triple(0.48f, 0.14f, 0.014f))
                    .forEach { (x, y, r) -> drawPath(stern(Offset(x * size.width, y * size.height), r * size.width), hell) }
            }
        }
    }
}

/** Rechter Buchblock mit Rückdeckel, Schriftzeilen, Schatten der Blätter und Licht. */
private fun DrawScope.buchBlock(
    t: Float, dunkel: Color, mittel: Color, hell: Color, schatten: Color,
    mitte: Float, oben: Float, breit: Float, hoch: Float, rand: Float,
) {
    val unten = oben + hoch
    val zu = 1f - deckelWinkel(t) / 180f
    val offen = buchOffen(t)
    // Schatten auf dem Tisch – wächst mit dem aufgeschlagenen Deckel
    val links = mitte - (breit + rand) * (1f - zu)
    drawOval(
        Brush.radialGradient(
            listOf(schatten.copy(alpha = schatten.alpha * 0.9f), Color.Transparent),
            center = Offset((links + mitte + breit + rand) / 2f, unten + rand * 2f),
            radius = (mitte + breit + rand - links) * 0.62f,
        ),
        Offset(links - rand * 2f, unten - rand * 0.5f),
        Size(mitte + breit + rand * 3f - links + rand * 2f, rand * 5f),
    )
    // Rückdeckel und Seitenblock (Seitenschnitt sichtbar als feine Linien)
    drawRect(dunkel, Offset(mitte, oben - rand), Size(breit + rand, hoch + rand * 2f))
    for (i in 1..4) {
        drawLine(mittel.copy(alpha = 0.7f), Offset(mitte + breit + rand * 0.2f * i, oben - rand * 0.1f * i), Offset(mitte + breit + rand * 0.2f * i, unten + rand * 0.1f * i), 1f)
    }
    drawRect(Brush.horizontalGradient(listOf(mittel, hell, hell), mitte, mitte + breit), Offset(mitte, oben), Size(breit, hoch))
    // Schriftzeilen und Initiale
    val a = 0.5f * offen
    if (a > 0f) {
        drawRect(dunkel.copy(alpha = a), Offset(mitte + breit * 0.14f, oben + hoch * 0.14f), Size(breit * 0.16f, breit * 0.16f))
        for (z in 0 until 8) {
            val y = oben + hoch * (0.17f + z * 0.095f)
            val x0 = mitte + breit * (if (z < 2) 0.36f else 0.14f)
            val laenge = if (z % 4 == 3) 0.4f else 0.72f - (if (z < 2) 0.22f else 0f)
            drawLine(dunkel.copy(alpha = a), Offset(x0, y), Offset(x0 + breit * laenge, y), breit * 0.018f, StrokeCap.Round)
        }
    }
    // Rinne in der Buchmitte
    drawRect(
        Brush.horizontalGradient(listOf(dunkel.copy(alpha = 0.45f), Color.Transparent), mitte, mitte + breit * 0.18f),
        Offset(mitte, oben), Size(breit * 0.18f, hoch),
    )
    // Schatten des Blattes, das sich gerade über die Seite hebt
    var heben = 0f
    for (i in -1..SEITEN) {
        val w = when (i) { -1 -> deckelWinkel(t); SEITEN -> blaetterWinkel(t); else -> seitenWinkel(i, t) }
        if (w in 1f..90f) heben = max(heben, sin(w / 180f * PI.toFloat()))
    }
    if (heben > 0f) {
        drawRect(
            Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.32f * heben), Color.Transparent), mitte, mitte + breit * (0.25f + 0.75f * heben)),
            Offset(mitte, oben), Size(breit, hoch),
        )
    }
    // Licht steigt aus der Mitte
    if (offen > 0f) {
        val puls = 0.8f + 0.2f * sin(t * TAU * 0.5f)
        val c = Offset(mitte, oben + hoch * 0.25f)
        val r = breit * (1.2f + 0.25f * puls)
        drawCircle(Brush.radialGradient(listOf(hell.copy(alpha = 0.55f * offen * puls), Color.Transparent), c, r), r, c)
    }
}

/** Ein Blatt (Deckel oder Seite) in seiner eigenen, um den Rücken gedrehten Ebene. */
private fun DrawScope.blattZeichnen(a: Float, t: Float, deckel: Boolean, dunkel: Color, mittel: Color, hell: Color) {
    val w = size.width
    val h = size.height
    val rad = a / 180f * PI.toFloat()
    // Licht von oben links: aufgerichtete Blätter werden dunkler, umgelegte wieder hell
    val dunkler = 0.38f * sin(rad)
    if (a <= 90f) {
        if (deckel) {
            drawRect(Brush.linearGradient(listOf(dunkel, mittel, hell, mittel, dunkel), Offset.Zero, Offset(w, h)))
            val e = w * 0.09f
            drawRect(dunkel.copy(alpha = 0.8f), Offset(e, e), Size(w - 2 * e, h - 2 * e), style = Stroke(w * 0.02f))
            drawRect(dunkel.copy(alpha = 0.5f), Offset(e * 1.6f, e * 1.6f), Size(w - 3.2f * e, h - 3.2f * e), style = Stroke(w * 0.008f))
            val c = Offset(w * 0.5f, h * 0.5f)
            val r = w * 0.2f
            val mond = Path().apply {
                addOval(Rect(c, r))
                op(this, Path().apply { addOval(Rect(Offset(c.x + r * 0.45f, c.y - r * 0.25f), r * 0.85f)) }, PathOperation.Difference)
            }
            drawPath(mond, dunkel)
            drawPath(stern(Offset(c.x + r * 0.8f, c.y - r * 0.6f), r * 0.42f), dunkel)
            drawPath(stern(Offset(c.x - r * 0.9f, c.y + r * 0.9f), r * 0.22f), dunkel.copy(alpha = 0.8f))
            // Glanz, der über die Prägung wandert
            val g = ((t * 0.28f) % 1f) * 2.4f - 0.7f
            drawRect(
                Brush.linearGradient(
                    listOf(Color.Transparent, hell.copy(alpha = 0.55f), Color.Transparent),
                    Offset(w * (g - 0.25f), 0f), Offset(w * (g + 0.25f), h * 0.6f),
                ),
            )
        } else {
            seiteZeichnen(dunkel, mittel, hell, rinneLinks = true)
        }
    } else {
        // Rückseite: gespiegelt, damit sie richtig herum erscheint
        withTransform({ scale(-1f, 1f, Offset(w / 2f, h / 2f)) }) {
            if (deckel) {
                drawRect(dunkel)
                val e = w * 0.06f
                drawRect(Brush.horizontalGradient(listOf(hell, hell, mittel), 0f, w), Offset(e, e), Size(w - 2 * e, h - 2 * e))
                val c = Offset(w * 0.5f, h * 0.5f)
                drawCircle(dunkel.copy(alpha = 0.35f), w * 0.22f, c, style = Stroke(w * 0.01f))
                drawCircle(dunkel.copy(alpha = 0.25f), w * 0.30f, c, style = Stroke(w * 0.006f))
                for (k in 0 until 8) {
                    val wk = k / 8f * TAU
                    drawPath(stern(Offset(c.x + cos(wk) * w * 0.26f, c.y + sin(wk) * w * 0.26f), w * 0.025f), dunkel.copy(alpha = 0.4f))
                }
                drawPath(stern(c, w * 0.1f), dunkel.copy(alpha = 0.45f))
            } else {
                seiteZeichnen(dunkel, mittel, hell, rinneLinks = false)
            }
        }
    }
    if (dunkler > 0.01f) drawRect(Color.Black.copy(alpha = dunkler))
}

private fun DrawScope.seiteZeichnen(dunkel: Color, mittel: Color, hell: Color, rinneLinks: Boolean) {
    val w = size.width
    val h = size.height
    val farben = if (rinneLinks) listOf(mittel, hell, hell) else listOf(hell, hell, mittel)
    drawRect(Brush.horizontalGradient(farben, 0f, w))
    for (z in 0 until 8) {
        val y = h * (0.17f + z * 0.095f)
        val laenge = if (z % 4 == 3) 0.4f else 0.72f
        val x0 = if (rinneLinks) w * 0.14f else w * (0.86f - laenge)
        drawLine(dunkel.copy(alpha = 0.35f), Offset(x0, y), Offset(x0 + w * laenge, y), w * 0.018f, StrokeCap.Round)
    }
    drawRect(dunkel.copy(alpha = 0.25f), style = Stroke(1f))
}

/* ---------- Kessel mit Zauberstab ---------- */

private const val SZENE_DAUER = 5.6f

/** Winkel des Zauberstabs in Grad zum Zeitpunkt [t] (0..1 einer Runde). */
private fun stabWinkel(t: Float) = when {
    t < 0.12f -> mix(225f, 238f, weich(teil(t, 0f, 0.12f)))
    t < 0.26f -> mix(238f, 167f, sanft(teil(t, 0.12f, 0.26f)))
    t < 0.42f -> 167f + 2.5f * sin(teil(t, 0.26f, 0.42f) * TAU * 2f)
    t < 0.62f -> mix(167f, 225f, weich(teil(t, 0.42f, 0.62f)))
    else -> 225f + 4f * sin(teil(t, 0.62f, 1f) * TAU)
}

private val STAB_HAND = Offset(0.92f, 0.32f)
private const val STAB_LAENGE = 0.38f
private val KESSEL_MUND = Offset(0.5f, 0.57f)

private fun stabSpitze(t: Float): Offset {
    val a = stabWinkel(t) / 180f * PI.toFloat()
    return Offset(STAB_HAND.x + cos(a) * STAB_LAENGE, STAB_HAND.y + sin(a) * STAB_LAENGE)
}

/**
 * Szene: Ein Zauberstab holt aus und schwingt über dem Kessel, ein Funkenstrom fällt hinein,
 * es blitzt, und ein dampfendes Gericht steigt auf. Läuft endlos und flüssig.
 */
@Composable
fun ZauberkesselSzene(
    modifier: Modifier = Modifier,
    farben: List<Color> = listOf(GoldDunkel, Gold, GoldHell),
    schattenFarbe: Color = praegeschatten(0.45f),
) {
    val werk = remember { Funkenwerk(140, 1979).apply { bremse = 0.6f } }
    val merk = remember { floatArrayOf(0f, 0f) } // Takt, letzte Rundenzeit
    val zeit = bildZeit(true, fest = 0f) { sek, dt ->
        val t = (sek % SZENE_DAUER) / SZENE_DAUER
        val spitze = stabSpitze(t)
        // Funkenstrom beim Schwung, sonst ein leises Glimmen an der Spitze
        val strom = teil(t, 0.2f, 0.26f) * (1f - teil(t, 0.42f, 0.48f))
        merk[0] += dt * (4f + 90f * strom)
        while (merk[0] >= 1f) {
            merk[0] -= 1f
            if (strom > 0.05f) {
                val dx = KESSEL_MUND.x - spitze.x
                val dy = KESSEL_MUND.y - spitze.y
                val l = sqrt(dx * dx + dy * dy).coerceAtLeast(0.001f)
                val v = werk.zufall(0.55f, 0.85f)
                werk.spruehe(spitze.x, spitze.y, dx / l * v, dy / l * v - 0.25f, 0.08f, 0.9f, 0.55f, 0.016f)
            } else {
                werk.spruehe(spitze.x, spitze.y, 0f, -0.04f, 0.03f, -0.03f, 0.9f, 0.008f)
            }
        }
        // Funkenkranz, wenn das Gericht erscheint
        if (merk[1] < 0.5f && t >= 0.5f) {
            repeat(28) {
                val wk = werk.zufall(0f, TAU)
                werk.spruehe(KESSEL_MUND.x, KESSEL_MUND.y - 0.02f, cos(wk) * 0.35f, sin(wk) * 0.2f - 0.3f, 0.05f, 0.15f, 1.1f, 0.014f)
            }
        }
        merk[1] = t
        werk.schritt(dt)
    }
    Spacer(
        modifier.drawBehind {
            val sek = zeit.value
            szeneZeichnen((sek % SZENE_DAUER) / SZENE_DAUER, farben, schattenFarbe)
            werk.zeichnen(this, farben[2], sek)
        },
    )
}

private fun DrawScope.szeneZeichnen(t: Float, farben: List<Color>, schatten: Color) {
    val w = size.width
    val h = size.height
    val (dunkel, mittel, hell) = Triple(farben[0], farben[1], farben[2])
    val mund = Offset(KESSEL_MUND.x * w, KESSEL_MUND.y * h)
    val a = stabWinkel(t) / 180f * PI.toFloat()
    val hand = Offset(STAB_HAND.x * w, STAB_HAND.y * h)
    val laenge = w * STAB_LAENGE
    val spitze = Offset(hand.x + cos(a) * laenge, hand.y + sin(a) * laenge)
    val zauber = teil(t, 0.18f, 0.28f) * (1f - teil(t, 0.48f, 0.6f))

    kesselZeichnen(t, dunkel, mittel, hell, schatten)

    // Aufblitzen im Kessel
    val blitz = teil(t, 0.46f, 0.52f) * (1f - teil(t, 0.52f, 0.72f))
    if (blitz > 0f) {
        drawCircle(
            Brush.radialGradient(listOf(hell.copy(alpha = 0.85f * blitz), Color.Transparent), mund, w * 0.42f),
            radius = w * 0.42f, center = mund,
        )
    }

    // Gericht steigt auf
    val steigen = sanft(teil(t, 0.5f, 0.76f))
    val vergehen = teil(t, 0.9f, 1f)
    if (t >= 0.5f) {
        val sichtbar = steigen * (1f - vergehen)
        val mitte = Offset(mund.x, mix(mund.y, h * 0.32f, steigen) + sin(t * TAU * 3f) * h * 0.006f * steigen)
        gerichtZeichnen(mitte, w * 0.3f * mix(0.3f, 1f, steigen), sichtbar, t, vergehen, dunkel, mittel, hell)
    }

    // Zauberstab mit Schatten, Griff, Goldring und leuchtender Spitze
    val griffEnde = Offset(hand.x + cos(a) * laenge * 0.32f, hand.y + sin(a) * laenge * 0.32f)
    translate(w * 0.006f, w * 0.008f) {
        drawLine(schatten, hand, spitze, w * 0.028f, StrokeCap.Round)
    }
    drawLine(Brush.linearGradient(listOf(dunkel, mittel.copy(alpha = 0.9f), dunkel), hand, spitze), hand, spitze, w * 0.022f, StrokeCap.Round)
    drawLine(Brush.linearGradient(listOf(dunkel, mittel, dunkel), hand, griffEnde), hand, griffEnde, w * 0.034f, StrokeCap.Round)
    val ring = Offset(hand.x + cos(a) * laenge * 0.34f, hand.y + sin(a) * laenge * 0.34f)
    drawCircle(hell, w * 0.02f, ring)
    val puls = 0.8f + 0.2f * sin(t * TAU * 4f)
    val glanz = w * (0.06f + 0.09f * zauber)
    drawCircle(Brush.radialGradient(listOf(hell.copy(alpha = 0.35f + 0.5f * zauber), Color.Transparent), spitze, glanz), glanz, spitze)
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
