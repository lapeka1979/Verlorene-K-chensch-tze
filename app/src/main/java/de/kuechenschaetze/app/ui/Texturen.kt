package de.kuechenschaetze.app.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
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
fun Modifier.lederTextur(d: Design = design): Modifier = when (d.deckel) {
    DeckelStil.LEDER -> lederEcht(d)
    DeckelStil.KACHELN -> kachelEinband(d)
    DeckelStil.PAPIER, DeckelStil.WASHI, DeckelStil.ZEITUNG -> flacherGrund(d.lederHell, d.leder).let {
        if (d.deckel == DeckelStil.ZEITUNG) it.zeitungsraster(d) else it
    }
    DeckelStil.KRAFT -> kraftpapier(d)
    DeckelStil.NACHT, DeckelStil.KUPFER -> flacherGrund(d.lederHell, d.lederDunkel)
    DeckelStil.LEINEN -> leinen(d.lederHell, d.leder).holzband(d)
    DeckelStil.TAFEL -> tafel(d.lederHell, d.leder)
    DeckelStil.RETRO -> retroStreifen(d)
    DeckelStil.KREISE -> pastellKreise(d)
    DeckelStil.BASAR -> flacherGrund(d.lederHell, d.leder).sternmuster(d.gold.copy(alpha = 0.12f))
    DeckelStil.AQUARELL -> aquarell(d, stark = true)
    DeckelStil.BAUHAUS -> bauhausFormen(d)
    DeckelStil.ZAUBER -> zauberEinband(d)
}

/** Hintergrund einer Buchseite, je nach Design. */
fun Modifier.pergamentTextur(d: Design = design): Modifier = when (d.seite) {
    SeitenStil.PERGAMENT -> pergamentEcht(d)
    SeitenStil.FLACH, SeitenStil.NACHT -> flacherGrund(d.pergamentHell, d.pergament)
    SeitenStil.KARTE -> karteikarte(d)
    SeitenStil.LEINEN -> leinen(d.pergamentHell, d.pergament)
    SeitenStil.TAFEL -> tafel(d.pergamentHell, d.pergament)
    SeitenStil.MUSTER -> flacherGrund(d.pergamentHell, d.pergament).sternmuster(d.gold.copy(alpha = 0.06f))
    SeitenStil.AQUARELL -> aquarell(d, stark = false)
    SeitenStil.ZEITUNG -> flacherGrund(d.pergamentHell, d.pergament).zeitungsraster(d)
    SeitenStil.ZAUBER -> pergamentEcht(d).brandrand()
}

/** Samteinband in Mitternachtsviolett mit goldenen Sternbildern. */
private fun Modifier.zauberEinband(d: Design): Modifier = drawWithCache {
    val w = size.width
    val h = size.height
    val zufall = Random(1001)
    val samt = Brush.radialGradient(
        0f to d.lederHell, 0.55f to d.leder, 1f to d.lederDunkel,
        center = Offset(w / 2f, h * 0.4f), radius = size.maxDimension * 0.75f,
    )
    val staub = List(160) { Offset(zufall.nextFloat() * w, zufall.nextFloat() * h) to (0.6f + zufall.nextFloat() * 1.4f) }
    // Sternbilder: Punkte am Rand (Mitte bleibt frei für Titel und Kessel)
    val bilder = listOf(
        listOf(0.09f to 0.12f, 0.21f to 0.08f, 0.32f to 0.11f, 0.44f to 0.07f, 0.56f to 0.10f),
        listOf(0.70f to 0.19f, 0.82f to 0.15f, 0.90f to 0.23f),
        listOf(0.08f to 0.30f, 0.06f to 0.38f, 0.12f to 0.44f),
        listOf(0.92f to 0.40f, 0.88f to 0.48f, 0.94f to 0.55f),
        listOf(0.16f to 0.84f, 0.29f to 0.88f, 0.44f to 0.85f, 0.61f to 0.89f, 0.76f to 0.86f, 0.88f to 0.82f),
    ).map { bild -> bild.map { (x, y) -> Offset(x * w, y * h) } }
    onDrawBehind {
        drawRect(samt)
        staub.forEach { (o, r) -> drawCircle(d.goldHell.copy(alpha = 0.35f), r, o) }
        bilder.forEach { punkte ->
            punkte.zipWithNext { a, b -> drawLine(d.gold.copy(alpha = 0.4f), a, b, 0.8.dp.toPx()) }
            punkte.forEachIndexed { i, o -> drawCircle(d.goldHell, if (i % 2 == 0) 2.6.dp.toPx() else 1.8.dp.toPx(), o) }
        }
    }
}

/** Leicht angesengte, dunklere Seitenränder. */
private fun Modifier.brandrand(): Modifier = drawWithCache {
    val mitte = Offset(size.width / 2f, size.height / 2f)
    val brand = Brush.radialGradient(
        0f to Color.Transparent,
        0.72f to Color.Transparent,
        0.9f to Color(0xFF6B3A12).copy(alpha = 0.35f),
        1f to Color(0xFF3A1E08).copy(alpha = 0.6f),
        center = mitte,
        radius = size.maxDimension * 0.62f,
    )
    onDrawBehind { drawRect(brand) }
}

/** Genarbtes Leder mit Poren, feinen Falten und dunklen Rändern. */
private fun Modifier.lederEcht(d: Design): Modifier = drawWithCache {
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
        colors = listOf(d.lederHell, d.leder, d.lederDunkel),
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
private fun Modifier.pergamentEcht(d: Design): Modifier = drawWithCache {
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
    val grund = Brush.radialGradient(listOf(d.pergamentHell, d.pergament), mitte, size.maxDimension * 0.7f)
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
private fun Modifier.kachelEinband(d: Design): Modifier = drawWithCache {
    val kachel = 48.dp.toPx()
    val blau = d.gold
    val creme = d.lederHell
    val terrakotta = d.siegelrot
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
    val grund = Brush.radialGradient(listOf(d.lederHell, d.leder), Offset(size.width / 2f, size.height * 0.45f), size.maxDimension * 0.7f)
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
private fun Modifier.kraftpapier(d: Design): Modifier = drawWithCache {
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
    val grund = Brush.radialGradient(listOf(d.lederHell, d.leder, d.lederDunkel), Offset(w * 0.3f, h * 0.2f), size.maxDimension)
    onDrawBehind {
        drawRect(grund)
        drawPoints(maserung, PointMode.Lines, Color.White.copy(alpha = 0.07f), 1.2f)
    }
}

/** Linierte Karteikarte mit rotem Rand. */
private fun Modifier.karteikarte(d: Design): Modifier = drawWithCache {
    val abstand = 28.dp.toPx()
    val rand = 26.dp.toPx()
    onDrawBehind {
        drawRect(d.pergamentHell)
        var y = abstand * 2f
        while (y < size.height) {
            drawLine(d.pergamentRand, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
            y += abstand
        }
        drawLine(Color(0xFFE3A5A5), Offset(rand, 0f), Offset(rand, size.height), 1.5.dp.toPx())
    }
}

/** Leinenstoff: feines Kreuzgewebe. */
private fun Modifier.leinen(innen: Color, aussen: Color): Modifier = drawWithCache {
    val grund = Brush.radialGradient(listOf(innen, aussen), Offset(size.width / 2f, size.height * 0.4f), size.maxDimension * 0.75f)
    val faden = Color(0xFF786446).copy(alpha = 0.05f)
    val schritt = 3.dp.toPx()
    onDrawBehind {
        drawRect(grund)
        var y = 0f
        while (y < size.height) {
            drawLine(faden, Offset(0f, y), Offset(size.width, y), 1f)
            y += schritt
        }
        var x = 0f
        while (x < size.width) {
            drawLine(faden, Offset(x, 0f), Offset(x, size.height), 1f)
            x += schritt
        }
    }
}

/** Holzbrett oben auf dem Einband (Landhaus). */
private fun Modifier.holzband(d: Design): Modifier = drawWithCache {
    val hoehe = size.height * 0.18f
    val holz = Brush.verticalGradient(listOf(Color(0xFF8A6A48), Color(0xFF6F533A)), 0f, hoehe)
    val bretter = 60.dp.toPx()
    onDrawBehind {
        drawRect(holz, size = Size(size.width, hoehe))
        var x = bretter
        while (x < size.width) {
            drawLine(Color.Black.copy(alpha = 0.12f), Offset(x, 0f), Offset(x, hoehe), 2.dp.toPx())
            x += bretter
        }
        drawLine(d.goldHell, Offset(0f, hoehe), Offset(size.width, hoehe), 3.dp.toPx())
    }
}

/** Schiefertafel mit verwischten Kreidespuren. */
private fun Modifier.tafel(innen: Color, aussen: Color): Modifier = drawWithCache {
    val zufall = Random(5)
    val w = size.width
    val h = size.height
    val grund = Brush.radialGradient(listOf(innen, aussen), Offset(w * 0.3f, h * 0.2f), size.maxDimension * 0.9f)
    val wische = List(6) {
        val c = Offset(zufall.nextFloat() * w, zufall.nextFloat() * h)
        val r = 80f + zufall.nextFloat() * 220f
        Triple(c, r, Brush.radialGradient(listOf(Color.White.copy(alpha = 0.035f), Color.Transparent), c, r))
    }
    onDrawBehind {
        drawRect(grund)
        wische.forEach { (c, r, b) -> drawCircle(b, r, c) }
    }
}

/** Siebziger-Streifen im unteren Drittel des Einbands. */
private fun Modifier.retroStreifen(d: Design): Modifier = drawWithCache {
    val farben = listOf(Color(0xFFE9B13B), d.goldHell, d.gold, d.goldDunkel)
    val streifen = 30.dp.toPx()
    val start = size.height - streifen * farben.size - size.height * 0.04f
    onDrawBehind {
        drawRect(d.leder)
        farben.forEachIndexed { i, farbe ->
            drawRect(farbe, Offset(0f, start + i * streifen), Size(size.width, streifen + 1f))
        }
        drawRect(d.goldDunkel, Offset(0f, start + farben.size * streifen), Size(size.width, size.height))
    }
}

/** Große Pastellkreise (Nordisch). */
private fun Modifier.pastellKreise(d: Design): Modifier = drawWithCache {
    val w = size.width
    val h = size.height
    onDrawBehind {
        drawRect(d.leder)
        drawCircle(Color(0xFFE8EEF5), w * 0.45f, Offset(w * 0.95f, h * 0.06f))
        drawCircle(Color(0xFFF4E4E1), w * 0.42f, Offset(w * 0.08f, h * 0.96f))
    }
}

/** Feines Sternmuster wie auf orientalischen Fliesen. */
private fun Modifier.sternmuster(farbe: Color): Modifier = drawWithCache {
    val k = 60.dp.toPx()
    val stern = Path().apply {
        moveTo(k * 0.5f, 0f); lineTo(k * 0.62f, k * 0.38f); lineTo(k, k * 0.5f); lineTo(k * 0.62f, k * 0.62f)
        lineTo(k * 0.5f, k); lineTo(k * 0.38f, k * 0.62f); lineTo(0f, k * 0.5f); lineTo(k * 0.38f, k * 0.38f); close()
    }
    val strich = Stroke(1.dp.toPx())
    onDrawBehind {
        var y = 0f
        while (y < size.height) {
            var x = 0f
            while (x < size.width) {
                translate(x, y) { drawPath(stern, farbe, style = strich) }
                x += k
            }
            y += k
        }
    }
}

/** Weiche Aquarellflecken in Salbei, Lavendel und Honig. */
private fun Modifier.aquarell(d: Design, stark: Boolean): Modifier = drawWithCache {
    val w = size.width
    val h = size.height
    val faktor = if (stark) 1f else 0.6f
    val flecken = if (stark) {
        listOf(
            Triple(Offset(w * 0.3f, h * 0.3f), w * 0.6f, Color(0xFF8DAA78).copy(alpha = 0.32f * faktor)),
            Triple(Offset(w * 0.78f, h * 0.42f), w * 0.55f, Color(0xFFAA96C8).copy(alpha = 0.26f * faktor)),
            Triple(Offset(w * 0.5f, h * 0.88f), w * 0.5f, Color(0xFFE6BE78).copy(alpha = 0.24f * faktor)),
        )
    } else {
        listOf(
            Triple(Offset(w * 0.95f, h * 0.04f), w * 0.5f, Color(0xFF8DAA78).copy(alpha = 0.3f * faktor)),
            Triple(Offset(w * 0.04f, h * 0.97f), w * 0.45f, Color(0xFFAA96C8).copy(alpha = 0.28f * faktor)),
        )
    }
    val pinsel = flecken.map { (c, r, f) -> Triple(c, r, Brush.radialGradient(listOf(f, Color.Transparent), c, r)) }
    onDrawBehind {
        drawRect(if (stark) d.leder else d.pergament)
        pinsel.forEach { (c, r, b) -> drawCircle(b, r, c) }
    }
}

/** Bauhaus: roter Viertelkreis, gelbes Quadrat, blaues Dreieck. */
private fun Modifier.bauhausFormen(d: Design): Modifier = drawWithCache {
    val w = size.width
    val h = size.height
    val dreieck = Path().apply {
        moveTo(w * 0.05f, h * 0.97f)
        lineTo(w * 0.24f, h * 0.80f)
        lineTo(w * 0.43f, h * 0.97f)
        close()
    }
    onDrawBehind {
        drawRect(d.leder)
        drawCircle(d.siegelrot, w * 0.42f, Offset(0f, 0f))
        drawRect(d.kerzenschein, Offset(w * 0.72f, h * 0.06f), Size(w * 0.2f, w * 0.2f))
        drawPath(dreieck, d.goldHell)
        drawCircle(d.tinte, w * 0.06f, Offset(w * 0.84f, h * 0.9f))
    }
}

/** Zeitungspapier: feines Punktraster. */
private fun Modifier.zeitungsraster(d: Design): Modifier = drawWithCache {
    val schritt = 4.dp.toPx()
    val punkte = ArrayList<Offset>()
    var y = 0f
    while (y < size.height) {
        var x = if ((y / schritt).toInt() % 2 == 0) 0f else schritt / 2f
        while (x < size.width) {
            punkte += Offset(x, y)
            x += schritt
        }
        y += schritt
    }
    onDrawBehind {
        drawPoints(punkte, PointMode.Points, d.tinte.copy(alpha = 0.045f), 1.2f, StrokeCap.Round)
    }
}
