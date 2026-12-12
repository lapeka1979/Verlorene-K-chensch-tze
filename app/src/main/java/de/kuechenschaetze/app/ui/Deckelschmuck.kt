package de.kuechenschaetze.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp

/** Schmuck auf dem Einband, passend zum gewählten Design. */
@Composable
fun DeckelSchmuck(modifier: Modifier = Modifier) {
    when (design.deckel) {
        DeckelStil.LEDER -> Goldrahmen(modifier)
        DeckelStil.KACHELN -> Unit // Kachelbänder liegen schon im Hintergrund
        DeckelStil.PAPIER -> Canvas(modifier) {
            val a = 8.dp.toPx()
            drawRect(Tinte.copy(alpha = 0.12f), Offset(a, a), Size(size.width - 2 * a, size.height - 2 * a), style = Stroke(1.dp.toPx()))
        }
        DeckelStil.KRAFT -> Canvas(modifier) { kartenStapel() }
        DeckelStil.NACHT -> Canvas(modifier) {
            val a = 10.dp.toPx()
            val b = 16.dp.toPx()
            drawRect(Gold.copy(alpha = 0.7f), Offset(a, a), Size(size.width - 2 * a, size.height - 2 * a), style = Stroke(1.dp.toPx()))
            drawRect(Gold.copy(alpha = 0.25f), Offset(b, b), Size(size.width - 2 * b, size.height - 2 * b), style = Stroke(0.7.dp.toPx()))
        }
    }
}

/** Drei übereinanderliegende Karteikarten, die oberste liniert. */
private fun DrawScope.kartenStapel() {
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
    eine(-4f, Pergament)
    eine(3f, Pergament)
    // oberste Karte
    drawRect(schatten, Offset(links + 2.dp.toPx(), oben + 4.dp.toPx()), karte)
    drawRect(PergamentHell, Offset(links, oben), karte)
    val abstand = 28.dp.toPx()
    clipRect(links, oben, links + karte.width, oben + karte.height) {
        var y = oben + abstand * 2f
        while (y < oben + karte.height) {
            drawLine(PergamentRand, Offset(links, y), Offset(links + karte.width, y), 1.dp.toPx())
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
