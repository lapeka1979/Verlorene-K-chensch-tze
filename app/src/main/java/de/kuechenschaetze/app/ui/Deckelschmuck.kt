package de.kuechenschaetze.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp

/** Schmuck auf dem Einband, passend zum Design [d]. */
@Composable
fun DeckelSchmuck(modifier: Modifier = Modifier, d: Design = design) {
    when (d.deckel) {
        DeckelStil.LEDER -> Goldrahmen(modifier, d)
        DeckelStil.KACHELN, DeckelStil.RETRO, DeckelStil.KREISE, DeckelStil.AQUARELL, DeckelStil.BAUHAUS -> Unit
        DeckelStil.PAPIER -> Canvas(modifier) { rahmen(d.tinte.copy(alpha = 0.12f), 8.dp.toPx(), 1.dp.toPx()) }
        DeckelStil.KRAFT -> Canvas(modifier) { kartenStapel(d) }
        DeckelStil.NACHT -> Canvas(modifier) {
            rahmen(d.gold.copy(alpha = 0.7f), 10.dp.toPx(), 1.dp.toPx())
            rahmen(d.gold.copy(alpha = 0.25f), 16.dp.toPx(), 0.7.dp.toPx())
        }
        DeckelStil.WASHI -> Canvas(modifier) { stempel(d) }
        DeckelStil.ZAUBER -> Canvas(modifier) {
            rahmen(d.gold.copy(alpha = 0.7f), 10.dp.toPx(), 1.2.dp.toPx())
            rahmen(d.gold.copy(alpha = 0.35f), 16.dp.toPx(), 0.7.dp.toPx())
            mondphasen(d.gold, Offset(size.width / 2f, size.height - 34.dp.toPx()), 7.dp.toPx())
        }
        DeckelStil.LEINEN -> Canvas(modifier) {
            val a = 14.dp.toPx()
            drawRoundRect(
                d.pergamentRand,
                Offset(a, a),
                Size(size.width - 2 * a, size.height - 2 * a),
                CornerRadius(14.dp.toPx()),
                style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 5.dp.toPx()))),
            )
        }
        DeckelStil.TAFEL -> Canvas(modifier) {
            val b = 12.dp.toPx()
            drawRect(Color(0xFF8A6440), style = Stroke(b * 2f))
            drawRect(Color.Black.copy(alpha = 0.25f), Offset(b, b), Size(size.width - 2 * b, size.height - 2 * b), style = Stroke(2.dp.toPx()))
            // Kreidestrich
            rotate(-2f) {
                drawLine(d.goldHell, Offset(size.width * 0.3f, size.height * 0.9f), Offset(size.width * 0.7f, size.height * 0.9f), 3.dp.toPx())
            }
        }
        DeckelStil.BASAR -> Canvas(modifier) { bogen(d) }
        DeckelStil.ZEITUNG -> Canvas(modifier) {
            val a = 16.dp.toPx()
            val oben = 34.dp.toPx()
            drawLine(d.tinte, Offset(a, oben), Offset(size.width - a, oben), 2.dp.toPx())
            drawLine(d.tinte, Offset(a, oben + 4.dp.toPx()), Offset(size.width - a, oben + 4.dp.toPx()), 0.8.dp.toPx())
            val unten = size.height - oben
            drawLine(d.tinte, Offset(a, unten), Offset(size.width - a, unten), 0.8.dp.toPx())
            drawLine(d.tinte, Offset(a, unten + 4.dp.toPx()), Offset(size.width - a, unten + 4.dp.toPx()), 2.dp.toPx())
        }
        DeckelStil.KUPFER -> Canvas(modifier) {
            rahmen(d.gold.copy(alpha = 0.55f), 12.dp.toPx(), 1.dp.toPx())
            drawLine(
                androidx.compose.ui.graphics.Brush.verticalGradient(listOf(d.gold, Color.Transparent), 0f, size.height * 0.16f),
                Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height * 0.16f), 2.dp.toPx(),
            )
        }
    }
}

/** Sieben Mondphasen nebeneinander, der Vollmond in der Mitte. */
internal fun DrawScope.mondphasen(farbe: Color, mitte: Offset, r: Float) {
    val abstand = r * 3.4f
    for (i in 0..6) {
        val c = Offset(mitte.x + (i - 3) * abstand, mitte.y)
        drawCircle(farbe.copy(alpha = 0.8f), r, c, style = Stroke(r * 0.16f))
        if (i == 0 || i == 6) continue
        val voll = 1f - kotlin.math.abs(i - 3) / 3f
        val p = Path().apply {
            addOval(Rect(c.x - r, c.y - r, c.x + r, c.y + r))
        }
        val schatten = Path().apply {
            val versatz = (if (i < 3) -1 else 1) * r * 2f * (1f - voll * 0.85f)
            addOval(Rect(c.x - r + versatz, c.y - r, c.x + r + versatz, c.y + r))
        }
        val sichel = Path().apply { op(p, schatten, androidx.compose.ui.graphics.PathOperation.Difference) }
        drawPath(if (i == 3) p else sichel, farbe.copy(alpha = 0.85f))
    }
}

private fun DrawScope.rahmen(farbe: Color, abstand: Float, breite: Float) {
    drawRect(farbe, Offset(abstand, abstand), Size(size.width - 2 * abstand, size.height - 2 * abstand), style = Stroke(breite))
}

/** Roter Siegelstempel unten rechts und eine feine senkrechte Tuschelinie. */
private fun DrawScope.stempel(d: Design) {
    val s = 46.dp.toPx()
    val x = size.width - s - 28.dp.toPx()
    val y = size.height - s - 34.dp.toPx()
    rotate(-5f, Offset(x + s / 2f, y + s / 2f)) {
        drawRoundRect(d.siegelrot, Offset(x, y), Size(s, s), CornerRadius(4.dp.toPx()))
        drawRoundRect(d.leder.copy(alpha = 0.8f), Offset(x + 6.dp.toPx(), y + 6.dp.toPx()), Size(s - 12.dp.toPx(), s - 12.dp.toPx()), CornerRadius(2.dp.toPx()), style = Stroke(1.5.dp.toPx()))
    }
    drawLine(d.tinte.copy(alpha = 0.5f), Offset(size.width - 26.dp.toPx(), size.height * 0.1f), Offset(size.width - 26.dp.toPx(), size.height * 0.34f), 1.dp.toPx())
}

/** Orientalischer Bogenrahmen. */
private fun DrawScope.bogen(d: Design) {
    val a = 18.dp.toPx()
    val breite = size.width - 2 * a
    val r = breite / 2f
    val pfad = Path().apply {
        moveTo(a, size.height - a)
        lineTo(a, a + r)
        arcTo(Rect(a, a, a + breite, a + 2 * r), 180f, 180f, false)
        lineTo(a + breite, size.height - a)
        close()
    }
    drawPath(pfad, Color.Black.copy(alpha = 0.15f))
    drawPath(pfad, d.gold, style = Stroke(1.5.dp.toPx()))
    val innen = 6.dp.toPx()
    val pfad2 = Path().apply {
        moveTo(a + innen, size.height - a - innen)
        lineTo(a + innen, a + r)
        arcTo(Rect(a + innen, a + innen, a + breite - innen, a + 2 * r - innen), 180f, 180f, false)
        lineTo(a + breite - innen, size.height - a - innen)
        close()
    }
    drawPath(pfad2, d.gold.copy(alpha = 0.35f), style = Stroke(0.8.dp.toPx()))
}

/** Drei übereinanderliegende Karteikarten, die oberste liniert. */
private fun DrawScope.kartenStapel(d: Design) {
    val links = 10.dp.toPx()
    val oben = size.height * 0.12f
    val karte = Size(size.width - 2 * links, size.height * 0.76f)
    val schatten = Color(0xFF3C2814).copy(alpha = 0.25f)
    fun eine(winkel: Float, farbe: Color) {
        rotate(winkel, Offset(size.width / 2f, oben + karte.height / 2f)) {
            drawRect(schatten, Offset(links + 2.dp.toPx(), oben + 4.dp.toPx()), karte)
            drawRect(farbe, Offset(links, oben), karte)
        }
    }
    eine(-4f, d.pergament)
    eine(3f, d.pergament)
    // oberste Karte
    drawRect(schatten, Offset(links + 2.dp.toPx(), oben + 4.dp.toPx()), karte)
    drawRect(d.pergamentHell, Offset(links, oben), karte)
    val abstand = 28.dp.toPx()
    clipRect(links, oben, links + karte.width, oben + karte.height) {
        var y = oben + abstand * 2f
        while (y < oben + karte.height) {
            drawLine(d.pergamentRand, Offset(links, y), Offset(links + karte.width, y), 1.dp.toPx())
            y += abstand
        }
        val rand = links + 26.dp.toPx()
        drawLine(Color(0xFFE3A5A5), Offset(rand, oben), Offset(rand, oben + karte.height), 1.5.dp.toPx())
    }
    // Klebestreifen
    rotate(-4f, Offset(size.width / 2f, oben)) {
        drawRect(
            Color(0xFFF0E6BE).copy(alpha = 0.8f),
            Offset(size.width / 2f - 40.dp.toPx(), oben - 10.dp.toPx()),
            Size(80.dp.toPx(), 22.dp.toPx()),
        )
    }
}
