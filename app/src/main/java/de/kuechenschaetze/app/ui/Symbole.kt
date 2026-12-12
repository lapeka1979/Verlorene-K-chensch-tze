package de.kuechenschaetze.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Einfache Strich-Symbole für die modernen Oberflächen (ohne zusätzliche Bibliothek). */
enum class Symbol { HAUS, SUCHE, KAMERA, RECHNER, MEHR, LISTE, ZURUECK, PLUS, MINUS, HAKEN, FLAMME, UHR, HERZ, MENUE, BAUM, KREUZ, WEITER, TEILEN, STIFT, MUELL, DOKUMENT, ZAHNRAD, PFEILE, PERSONEN }

@Composable
fun SymbolBild(symbol: Symbol, farbe: Color, modifier: Modifier = Modifier, groesse: Dp = 24.dp) {
    Canvas(modifier.size(groesse)) {
        val s = size.minDimension / 24f
        val strich = Stroke(width = 1.9f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun p(x: Float, y: Float) = Offset(x * s, y * s)
        fun linie(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(farbe, p(x1, y1), p(x2, y2), strokeWidth = strich.width, cap = StrokeCap.Round)
        fun pfad(vararg punkte: Pair<Float, Float>, zu: Boolean = false) {
            val pa = Path()
            punkte.forEachIndexed { i, (x, y) -> if (i == 0) pa.moveTo(x * s, y * s) else pa.lineTo(x * s, y * s) }
            if (zu) pa.close()
            drawPath(pa, farbe, style = strich)
        }
        fun kreis(x: Float, y: Float, r: Float, voll: Boolean = false) =
            if (voll) drawCircle(farbe, r * s, p(x, y)) else drawCircle(farbe, r * s, p(x, y), style = strich)
        fun rechteck(x: Float, y: Float, b: Float, h: Float, r: Float) =
            drawRoundRect(farbe, p(x, y), Size(b * s, h * s), CornerRadius(r * s), style = strich)

        when (symbol) {
            Symbol.HAUS -> pfad(4f to 11f, 12f to 4f, 20f to 11f, 20f to 20f, 4f to 20f, zu = true)
            Symbol.SUCHE -> { kreis(10.5f, 10.5f, 6.5f); linie(15.5f, 15.5f, 20f, 20f) }
            Symbol.KAMERA -> { rechteck(3f, 7f, 18f, 13f, 3f); kreis(12f, 13.5f, 3.6f); pfad(8f to 7f, 9.5f to 4.5f, 14.5f to 4.5f, 16f to 7f) }
            Symbol.RECHNER -> { rechteck(5f, 3f, 14f, 18f, 2.5f); linie(8f, 7.5f, 16f, 7.5f); kreis(8.8f, 12f, 0.9f, true); kreis(12f, 12f, 0.9f, true); kreis(15.2f, 12f, 0.9f, true); kreis(8.8f, 16f, 0.9f, true); kreis(12f, 16f, 0.9f, true); kreis(15.2f, 16f, 0.9f, true) }
            Symbol.MEHR -> { kreis(5f, 12f, 1.6f, true); kreis(12f, 12f, 1.6f, true); kreis(19f, 12f, 1.6f, true) }
            Symbol.LISTE -> { kreis(4.5f, 6f, 1.1f, true); kreis(4.5f, 12f, 1.1f, true); kreis(4.5f, 18f, 1.1f, true); linie(9f, 6f, 20f, 6f); linie(9f, 12f, 20f, 12f); linie(9f, 18f, 20f, 18f) }
            Symbol.ZURUECK -> pfad(15f to 5f, 8f to 12f, 15f to 19f)
            Symbol.WEITER -> pfad(9f to 5f, 16f to 12f, 9f to 19f)
            Symbol.PLUS -> { linie(12f, 5f, 12f, 19f); linie(5f, 12f, 19f, 12f) }
            Symbol.MINUS -> linie(5f, 12f, 19f, 12f)
            Symbol.HAKEN -> pfad(5f to 12.5f, 10f to 17.5f, 19f to 7f)
            Symbol.KREUZ -> { linie(6f, 6f, 18f, 18f); linie(18f, 6f, 6f, 18f) }
            Symbol.FLAMME -> pfad(12f to 3f, 16.5f to 9f, 18f to 14f, 15.5f to 19.5f, 12f to 21f, 8.5f to 19.5f, 6f to 14f, 8f to 10f, 10f to 12f, zu = true)
            Symbol.UHR -> { kreis(12f, 13f, 7.5f); linie(12f, 13f, 12f, 9f); linie(12f, 13f, 15f, 14.5f); linie(10f, 3f, 14f, 3f) }
            Symbol.HERZ -> pfad(12f to 20f, 4.5f to 12.5f, 4f to 8f, 7.5f to 4.8f, 12f to 7.5f, 16.5f to 4.8f, 20f to 8f, 19.5f to 12.5f, zu = true)
            Symbol.MENUE -> { linie(4f, 7f, 20f, 7f); linie(4f, 12f, 20f, 12f); linie(4f, 17f, 20f, 17f) }
            Symbol.BAUM -> { kreis(12f, 9f, 5.5f); kreis(7.5f, 12f, 3.5f); kreis(16.5f, 12f, 3.5f); linie(12f, 13f, 12f, 21f) }
            Symbol.TEILEN -> { kreis(6f, 12f, 2.5f); kreis(18f, 6f, 2.5f); kreis(18f, 18f, 2.5f); linie(8.2f, 10.8f, 15.8f, 7.2f); linie(8.2f, 13.2f, 15.8f, 16.8f) }
            Symbol.STIFT -> { pfad(4f to 20f, 5f to 15.5f, 16f to 4.5f, 19.5f to 8f, 8.5f to 19f, zu = true) }
            Symbol.MUELL -> { linie(4f, 6.5f, 20f, 6.5f); pfad(6f to 6.5f, 7f to 20f, 17f to 20f, 18f to 6.5f); pfad(9f to 6.5f, 10f to 3.5f, 14f to 3.5f, 15f to 6.5f) }
            Symbol.DOKUMENT -> { pfad(6f to 3f, 14f to 3f, 19f to 8f, 19f to 21f, 6f to 21f, zu = true); linie(9f, 13f, 16f, 13f); linie(9f, 17f, 16f, 17f) }
            Symbol.ZAHNRAD -> { kreis(12f, 12f, 3f); kreis(12f, 12f, 7.5f); for (i in 0 until 8) { val w = Math.toRadians(i * 45.0); linie(12f + 7.5f * Math.cos(w).toFloat(), 12f + 7.5f * Math.sin(w).toFloat(), 12f + 9.8f * Math.cos(w).toFloat(), 12f + 9.8f * Math.sin(w).toFloat()) } }
            Symbol.PFEILE -> { pfad(4f to 9f, 8f to 5f, 12f to 9f); linie(8f, 5f, 8f, 19f); pfad(12f to 15f, 16f to 19f, 20f to 15f); linie(16f, 19f, 16f, 5f) }
            Symbol.PERSONEN -> { kreis(9f, 8f, 3.2f); pfad(3f to 20f, 3.5f to 16f, 9f to 13.5f, 14.5f to 16f, 15f to 20f); kreis(17f, 9f, 2.5f); pfad(16f to 13.5f, 20f to 15f, 21f to 19f) }
        }
    }
}
