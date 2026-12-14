package de.kuechenschaetze.app.daten

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.ForegroundColorSpan
import androidx.core.content.res.ResourcesCompat
import de.kuechenschaetze.app.R
import java.io.File
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min

enum class Edition(val titel: String, val beschreibung: String) {
    PRACHT("Prachtedition", "Pergament, Goldrahmen, Fotos – zum Verschenken und Aufbewahren"),
    KUECHE("Küchenedition", "Schwarz auf Weiß, große Schrift, Kästchen zum Abhaken – für die Küche"),
}

/** Erzeugt PDF-Dateien aus Rezepten (A4). */
class PdfErsteller(private val context: Context, private val edition: Edition) {
    private val breite = 595
    private val hoehe = 842
    private val rand = if (edition == Edition.PRACHT) 66f else 48f
    private val oben = if (edition == Edition.PRACHT) 74f else 52f
    private val unten = if (edition == Edition.PRACHT) 78f else 56f
    private val textBreite = (breite - 2 * rand).toInt()

    private fun schrift(id: Int, standard: Typeface) =
        runCatching { ResourcesCompat.getFont(context, id) }.getOrNull() ?: standard

    private val titelSchrift = if (edition == Edition.PRACHT) schrift(R.font.cinzel_decorative_bold, Typeface.SERIF) else Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    private val kapitelSchrift = if (edition == Edition.PRACHT) schrift(R.font.cinzel, Typeface.SERIF) else Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    private val buchSchrift = if (edition == Edition.PRACHT) schrift(R.font.eb_garamond, Typeface.SERIF) else Typeface.SANS_SERIF
    private val kursivSchrift = if (edition == Edition.PRACHT) schrift(R.font.eb_garamond_italic, Typeface.SERIF) else Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)

    private val tinte = if (edition == Edition.PRACHT) Color.rgb(59, 36, 20) else Color.BLACK
    private val tinteHell = if (edition == Edition.PRACHT) Color.rgb(107, 74, 46) else Color.rgb(70, 70, 70)
    private val rot = if (edition == Edition.PRACHT) Color.rgb(138, 35, 35) else Color.BLACK
    private val gold = Color.rgb(184, 145, 58)

    private fun stift(schrift: Typeface, groesse: Float, farbe: Int) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = schrift
        textSize = groesse
        color = farbe
    }

    private val titelStift = stift(titelSchrift, if (edition == Edition.PRACHT) 26f else 24f, tinte)
    private val abschnittStift = stift(kapitelSchrift, if (edition == Edition.PRACHT) 12.5f else 13f, if (edition == Edition.PRACHT) tinteHell else tinte).apply { letterSpacing = 0.12f }
    private val textStift = stift(buchSchrift, if (edition == Edition.PRACHT) 13f else 15f, tinte)
    private val kursivStift = stift(kursivSchrift, if (edition == Edition.PRACHT) 13f else 14f, tinteHell)
    private val kleinStift = stift(kursivSchrift, 10f, tinteHell)

    private var originale: (String) -> List<File> = { emptyList() }

    /** Schreibt die PDF. [mitTitelseite] für das ganze Buch; [originale] liefert abfotografierte Originalseiten. */
    fun schreiben(
        rezepte: List<RezeptMitZutaten>,
        fotos: (String) -> List<File>,
        out: OutputStream,
        mitTitelseite: Boolean,
        originale: (String) -> List<File> = { emptyList() },
    ) {
        this.originale = originale
        val dok = PdfDocument()
        try {
            // 1. Durchlauf ohne Zeichnen: Seitenzahlen für das Inhaltsverzeichnis ermitteln
            val inhaltSeiten = if (mitTitelseite) inhaltsverzeichnis(null, rezepte, emptyList()) else 0
            val probe = Schreiber(null)
            probe.seite = (if (mitTitelseite) 1 else 0) + inhaltSeiten
            val startSeiten = rezepte.map { r ->
                probe.neueSeite()
                val start = probe.seite
                rezept(probe, r, fotos(r.rezept.uid), messen = true)
                start
            }

            // 2. Durchlauf: wirklich zeichnen
            val s = Schreiber(dok)
            if (mitTitelseite) {
                titelseite(s, rezepte.size)
                inhaltsverzeichnis(s, rezepte, startSeiten)
            }
            rezepte.forEach { r ->
                s.neueSeite()
                rezept(s, r, fotos(r.rezept.uid), messen = false)
            }
            s.beenden()
            dok.writeTo(out)
        } finally {
            dok.close()
        }
    }

    // ------------------------------------------------------------ Seitenaufbau

    private inner class Schreiber(val dok: PdfDocument?) {
        var seite = 0
        var y = oben
        var leinwand: Canvas? = null
        private var aktuelle: PdfDocument.Page? = null

        fun neueSeite() {
            beenden()
            seite++
            y = oben
            if (dok != null) {
                val p = dok.startPage(PdfDocument.PageInfo.Builder(breite, hoehe, seite).create())
                aktuelle = p
                leinwand = p.canvas
                hintergrund(p.canvas)
            }
        }

        fun beenden() {
            val p = aktuelle ?: return
            fusszeile(p.canvas, seite)
            dok?.finishPage(p)
            aktuelle = null
            leinwand = null
        }

        fun platz(h: Float) = y + h <= hoehe - unten

        fun block(layout: StaticLayout, abstand: Float = 0f, x: Float = rand) {
            if (!platz(layout.height.toFloat()) && y > oben + 1) neueSeite()
            leinwand?.let {
                it.save()
                it.translate(x, y)
                layout.draw(it)
                it.restore()
            }
            y += layout.height + abstand
        }

        fun abstand(h: Float) {
            y += h
        }
    }

    private fun layout(
        text: CharSequence,
        stift: TextPaint,
        breite: Int = textBreite,
        ausrichtung: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
        zeilenFaktor: Float = 1.15f,
    ): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, stift, breite)
            .setAlignment(ausrichtung)
            .setLineSpacing(0f, zeilenFaktor)
            .setIncludePad(false)
            .build()

    private fun hintergrund(c: Canvas) {
        if (edition == Edition.KUECHE) {
            c.drawColor(Color.WHITE)
            return
        }
        c.drawColor(Color.rgb(243, 230, 196))
        val rand = Paint().apply {
            shader = RadialGradient(
                breite / 2f, hoehe / 2f, hoehe * 0.68f,
                intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.argb(110, 122, 78, 36)),
                floatArrayOf(0f, 0.62f, 1f), Shader.TileMode.CLAMP,
            )
        }
        c.drawRect(0f, 0f, breite.toFloat(), hoehe.toFloat(), rand)
        val linie = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = gold
            strokeWidth = 1.6f
        }
        c.drawRect(28f, 28f, breite - 28f, hoehe - 28f, linie)
        linie.strokeWidth = 0.6f
        c.drawRect(34f, 34f, breite - 34f, hoehe - 34f, linie)
        val raute = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = gold }
        listOf(31f to 31f, breite - 31f to 31f, 31f to hoehe - 31f, breite - 31f to hoehe - 31f).forEach { (x, y) ->
            val p = Path().apply {
                moveTo(x, y - 7f); lineTo(x + 7f, y); lineTo(x, y + 7f); lineTo(x - 7f, y); close()
            }
            c.drawPath(p, raute)
        }
    }

    private fun fusszeile(c: Canvas, nr: Int) {
        val p = TextPaint(kleinStift).apply { textAlign = Paint.Align.CENTER }
        val text = if (edition == Edition.PRACHT) "— $nr —" else "Rezeptgold · Seite $nr"
        c.drawText(text, breite / 2f, hoehe - (if (edition == Edition.PRACHT) 46f else 30f), p)
    }

    private fun trenner(s: Schreiber) {
        if (!s.platz(16f)) s.neueSeite()
        s.leinwand?.let { c ->
            val y = s.y + 8f
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (edition == Edition.PRACHT) gold else Color.GRAY
                strokeWidth = 0.8f
            }
            val mitte = breite / 2f
            c.drawLine(rand + 40f, y, mitte - 14f, y, p)
            c.drawLine(mitte + 14f, y, breite - rand - 40f, y, p)
            val raute = Path().apply {
                moveTo(mitte, y - 4f); lineTo(mitte + 4f, y); lineTo(mitte, y + 4f); lineTo(mitte - 4f, y); close()
            }
            c.drawPath(raute, p)
        }
        s.abstand(16f)
    }

    // ------------------------------------------------------------ Titelseite und Inhalt

    private fun titelseite(s: Schreiber, anzahl: Int) {
        s.neueSeite()
        val c = s.leinwand ?: return
        if (edition == Edition.PRACHT) baum(c, breite / 2f, 470f, 210f)
        val mitte = Layout.Alignment.ALIGN_CENTER
        s.y = 150f
        s.block(layout("Rezeptgold", stift(titelSchrift, 44f, tinte), ausrichtung = mitte), 10f)
        s.block(layout("Rezepte, bewahrt für die nächsten Generationen", kursivStift, ausrichtung = mitte))
        s.y = 640f
        val datum = SimpleDateFormat("MMMM yyyy", Locale.GERMANY).format(Date())
        s.block(layout("${edition.titel} · $anzahl ${if (anzahl == 1) "Rezept" else "Rezepte"}", abschnittStift, ausrichtung = mitte), 6f)
        s.block(layout(datum, kursivStift, ausrichtung = mitte))
    }

    /** Zeichnet (oder misst, wenn s == null) das Inhaltsverzeichnis. Gibt die Seitenzahl zurück. */
    private fun inhaltsverzeichnis(s: Schreiber?, rezepte: List<RezeptMitZutaten>, seiten: List<Int>): Int {
        val w = s ?: Schreiber(null)
        val start = w.seite
        w.neueSeite()
        w.block(layout("Inhalt", titelStift, ausrichtung = Layout.Alignment.ALIGN_CENTER), 4f)
        trenner(w)
        w.abstand(8f)
        var kategorie: String? = null
        rezepte.forEachIndexed { i, r ->
            val k = r.rezept.kategorie.trim().ifBlank { "Sonstiges" }
            if (k != kategorie) {
                kategorie = k
                w.abstand(8f)
                w.block(layout(k.uppercase(Locale.GERMANY), stift(kapitelSchrift, 11f, rot).apply { letterSpacing = 0.12f }), 4f)
            }
            val nr = seiten.getOrNull(i)?.toString() ?: "00"
            val zeile = layout(r.rezept.titel, textStift, breite = textBreite - 40)
            if (!w.platz(zeile.height.toFloat())) w.neueSeite()
            w.leinwand?.drawText(nr, breite - rand, w.y + textStift.textSize, TextPaint(textStift).apply { textAlign = Paint.Align.RIGHT })
            w.block(zeile, 3f)
        }
        w.beenden()
        return w.seite - start
    }

    // ------------------------------------------------------------ Ein Rezept

    private fun rezept(s: Schreiber, d: RezeptMitZutaten, fotos: List<File>, messen: Boolean) {
        val r = d.rezept
        val mitte = Layout.Alignment.ALIGN_CENTER
        if (r.kategorie.isNotBlank()) {
            s.block(layout(r.kategorie.uppercase(Locale.GERMANY), stift(kapitelSchrift, 10.5f, rot).apply { letterSpacing = 0.14f }, ausrichtung = mitte), 4f)
        }
        s.block(layout(r.titel, titelStift, ausrichtung = mitte), 4f)
        if (r.herkunft.isNotBlank()) s.block(layout(r.herkunft, kursivStift, ausrichtung = mitte), 2f)
        if (r.istOriginal && edition == Edition.PRACHT) {
            s.block(layout("✦  ORIGINALREZEPT  ✦", stift(kapitelSchrift, 9f, rot).apply { letterSpacing = 0.15f }, ausrichtung = mitte))
        }
        s.abstand(4f)
        trenner(s)
        s.abstand(6f)

        // Die Zutaten gehören auf die erste Seite des Rezepts. Das Titelfoto der Prachtedition
        // wird darum nur so groß, dass die Zutaten noch darunter passen; sonst kommt es auf Seite 2.
        var fotoSpaeter = false
        if (edition == Edition.PRACHT && fotos.isNotEmpty()) {
            val fotoH = min(250f, hoehe - unten - s.y - zutatenHoehe(d) - 30f)
            if (fotoH >= 110f) foto(s, fotos.first(), messen, maxH = fotoH) else fotoSpaeter = true
        }

        zutaten(s, d)

        garangabe(r)?.let {
            s.abstand(10f)
            s.block(layout(it, kursivStift))
        }

        val schritte = r.zubereitung.lines().map { it.trim() }.filter { it.isNotEmpty() }
        // Die Zubereitung beginnt immer erst auf der nächsten Seite, auch wenn auf Seite 1 noch Platz ist.
        if (schritte.isNotEmpty() || fotoSpaeter) s.neueSeite()
        if (fotoSpaeter) foto(s, fotos.first(), messen)
        if (schritte.isNotEmpty()) {
            if (!fotoSpaeter) s.abstand(4f) else s.abstand(14f)
            s.block(layout("ZUBEREITUNG", abschnittStift), 8f)
            val nrStift = stift(kapitelSchrift, textStift.textSize, rot)
            schritte.forEachIndexed { i, schritt ->
                val l = layout(schritt, textStift, breite = textBreite - 30)
                if (!s.platz(l.height.toFloat())) s.neueSeite()
                s.leinwand?.drawText("${i + 1}.", rand, s.y + textStift.textSize, nrStift)
                s.block(l, 6f, x = rand + 30f)
            }
        }

        if (r.notiz.isNotBlank()) {
            s.abstand(14f)
            s.block(layout("NOTIZ", abschnittStift), 6f)
            s.block(layout(r.notiz, kursivStift))
        }

        // Prachtedition: die abfotografierte Originalseite (z. B. Omas Karte) auf eigener Seite
        if (edition == Edition.PRACHT) {
            originale(r.uid).forEach { datei ->
                s.neueSeite()
                s.block(layout("✦  DIE ORIGINALSEITE  ✦", stift(kapitelSchrift, 11f, rot).apply { letterSpacing = 0.15f }, ausrichtung = mitte), 4f)
                s.block(layout(r.titel, kursivStift, ausrichtung = mitte), 6f)
                trenner(s)
                s.abstand(8f)
                foto(s, datei, messen, maxH = hoehe - unten - s.y - 20f)
            }
        }
    }

    // ------------------------------------------------------------ Zutaten (immer auf einer Seite)

    private class ZutatPosten(val layout: StaticLayout, val vor: Float, val nach: Float, val istKopf: Boolean = false) {
        val hoehe: Float get() = vor + layout.height + nach
    }

    private val einzug = 12f
    private val spaltenLuecke = 18f

    private fun spaltenBreite(spalten: Int): Int =
        if (spalten == 1) textBreite - einzug.toInt() else ((textBreite - einzug - spaltenLuecke) / 2).toInt()

    /** Zutaten als einzelne Zeilen, in der Größe [skala] (1 = normal) gesetzt. */
    private fun zutatenPosten(d: RezeptMitZutaten, skala: Float, breite: Int): List<ZutatPosten> {
        val text = TextPaint(textStift).apply { textSize = textStift.textSize * skala }
        val ueberschrift = stift(kursivSchrift, text.textSize + 1f, if (edition == Edition.PRACHT) rot else tinte)
        val zeilen = if (skala < 0.95f) 1.04f else 1.15f
        return d.zutaten.sortedBy { it.position }.mapIndexed { i, z ->
            if (z.istUeberschrift) {
                ZutatPosten(layout(z.name, ueberschrift, breite, zeilenFaktor = zeilen), if (i > 0) 8f * skala else 0f, 4f * skala, istKopf = true)
            } else {
                val menge = listOfNotNull(z.menge?.let { mengeSchreiben(it) }, z.einheit.ifBlank { null }).joinToString(" ")
                val t = SpannableStringBuilder()
                if (edition == Edition.KUECHE) t.append("☐  ")
                if (menge.isNotEmpty()) {
                    val anfang = t.length
                    t.append(menge)
                    t.setSpan(ForegroundColorSpan(rot), anfang, t.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    t.append("   ")
                }
                t.append(z.name)
                ZutatPosten(layout(t, text, breite, zeilenFaktor = zeilen), 0f, 3f * skala)
            }
        }
    }

    /** Wo die zweite Spalte beginnt: möglichst gleich hohe Spalten, keine Zwischenüberschrift allein am Spaltenende. */
    private fun teilung(posten: List<ZutatPosten>): Int {
        if (posten.size < 2) return posten.size
        val gesamt = posten.sumOf { it.hoehe.toDouble() }.toFloat()
        var besteK = posten.size
        var besteH = Float.MAX_VALUE
        var links = 0f
        for (k in 1 until posten.size) {
            links += posten[k - 1].hoehe
            val h = maxOf(links, gesamt - links)
            if (h < besteH) { besteH = h; besteK = k }
        }
        // Zwischenüberschrift nicht als letzte Zeile der ersten Spalte
        if (besteK > 1 && posten[besteK - 1].istKopf) besteK--
        return besteK
    }

    private fun blockHoehe(posten: List<ZutatPosten>, spalten: Int): Float {
        if (spalten == 1) return posten.sumOf { it.hoehe.toDouble() }.toFloat()
        val k = teilung(posten)
        return maxOf(posten.take(k).sumOf { it.hoehe.toDouble() }, posten.drop(k).sumOf { it.hoehe.toDouble() }).toFloat()
    }

    /**
     * Die Zutatenliste läuft nie über zwei Seiten: Passt sie nicht mehr auf die aktuelle Seite,
     * wird sie etwas enger oder zweispaltig gesetzt oder beginnt auf einer neuen Seite;
     * notfalls wird die Schrift so weit verkleinert, bis sie auf eine Seite passt.
     */
    /** Höhe der Zutatenliste in der engsten Form, die [zutaten] noch ohne neue Seite verwendet. */
    private fun zutatenHoehe(d: RezeptMitZutaten): Float {
        val kopfH = layout("ZUTATEN", abschnittStift).height + 8f
        return listOf(0.85f to 1, 0.9f to 2).minOf { (skala, spalten) ->
            kopfH + blockHoehe(zutatenPosten(d, skala, spaltenBreite(spalten)), spalten)
        }
    }

    private fun zutaten(s: Schreiber, d: RezeptMitZutaten) {
        val r = d.rezept
        val kopf = layout("ZUTATEN · FÜR ${r.portionen} ${if (r.portionen == 1) "PERSON" else "PERSONEN"}", abschnittStift)
        val kopfH = kopf.height + 8f
        class Satz(val skala: Float, val spalten: Int) {
            val posten = zutatenPosten(d, skala, spaltenBreite(spalten))
            val hoehe = kopfH + blockHoehe(posten, spalten)
        }
        val hierVersuche = listOf(1f to 1, 0.92f to 1, 0.85f to 1, 1f to 2, 0.9f to 2)
        val seitenVersuche = listOf(1f to 1, 0.92f to 1, 1f to 2, 0.9f to 2, 0.8f to 2, 0.7f to 2, 0.62f to 2, 0.55f to 2)
        val rest = hoehe - unten - s.y
        val ganzeSeite = (hoehe - unten - oben).toFloat()
        var satz = hierVersuche.asSequence().map { Satz(it.first, it.second) }.firstOrNull { it.hoehe <= rest }
        if (satz == null) {
            if (s.y > oben + 1) s.neueSeite()
            val versuche = seitenVersuche.map { Satz(it.first, it.second) }
            satz = versuche.firstOrNull { it.hoehe <= ganzeSeite } ?: versuche.last()
        }
        s.block(kopf, 8f)
        val y0 = s.y
        val x0 = rand + einzug
        fun spalte(liste: List<ZutatPosten>, x: Float): Float {
            var y = y0
            liste.forEach { p ->
                y += p.vor
                s.leinwand?.let { c ->
                    c.save()
                    c.translate(x, y)
                    p.layout.draw(c)
                    c.restore()
                }
                y += p.layout.height + p.nach
            }
            return y
        }
        s.y = if (satz.spalten == 1) {
            spalte(satz.posten, x0)
        } else {
            val k = teilung(satz.posten)
            maxOf(spalte(satz.posten.take(k), x0), spalte(satz.posten.drop(k), x0 + spaltenBreite(2) + spaltenLuecke))
        }
    }

    private fun foto(s: Schreiber, datei: File, messen: Boolean, maxH: Float = 250f) {
        // Seitenverhältnis lesen, ohne das ganze Bild zu laden
        val masse = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        android.graphics.BitmapFactory.decodeFile(datei.path, masse)
        if (masse.outWidth <= 0) return
        val faktor = min(textBreite / masse.outWidth.toFloat(), maxH / masse.outHeight)
        val w = masse.outWidth * faktor
        val h = masse.outHeight * faktor
        if (!s.platz(h + 16f)) s.neueSeite()
        if (!messen) {
            val c = s.leinwand
            val bild: Bitmap? = bildLaden(datei, 1400)
            if (c != null && bild != null) {
                val x = (breite - w) / 2f
                val ziel = RectF(x, s.y, x + w, s.y + h)
                c.drawBitmap(bild, null, ziel, Paint(Paint.FILTER_BITMAP_FLAG))
                c.drawRect(ziel, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = gold; strokeWidth = 1.2f })
                bild.recycle()
            }
        }
        s.abstand(h + 16f)
    }

    /** Vereinfachter Çınarbaum in Gold für die Titelseite. */
    private fun baum(c: Canvas, cx: Float, cy: Float, groesse: Float) {
        val g = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(cx - groesse / 2, 0f, cx + groesse / 2, 0f,
                intArrayOf(Color.rgb(126, 94, 28), gold, Color.rgb(230, 205, 130), gold, Color.rgb(126, 94, 28)),
                null, Shader.TileMode.CLAMP)
        }
        val w = groesse
        val h = groesse
        val x0 = cx - w / 2
        val y0 = cy - h / 2
        listOf(
            Triple(0.50f, 0.30f, 0.21f), Triple(0.30f, 0.37f, 0.17f), Triple(0.70f, 0.37f, 0.17f),
            Triple(0.39f, 0.19f, 0.15f), Triple(0.61f, 0.19f, 0.15f), Triple(0.15f, 0.47f, 0.11f),
            Triple(0.85f, 0.47f, 0.11f), Triple(0.50f, 0.46f, 0.13f),
        ).forEach { (x, y, r) ->
            c.drawCircle(x0 + x * w, y0 + y * h, r * w, Paint(g).apply { alpha = 70 })
            c.drawCircle(x0 + x * w, y0 + y * h, r * w, Paint(g).apply { style = Paint.Style.STROKE; strokeWidth = 1.4f })
        }
        val stamm = Path().apply {
            moveTo(x0 + w * 0.36f, y0 + h * 0.97f)
            cubicTo(x0 + w * 0.43f, y0 + h * 0.93f, x0 + w * 0.46f, y0 + h * 0.86f, x0 + w * 0.455f, y0 + h * 0.76f)
            cubicTo(x0 + w * 0.45f, y0 + h * 0.68f, x0 + w * 0.465f, y0 + h * 0.62f, x0 + w * 0.47f, y0 + h * 0.55f)
            lineTo(x0 + w * 0.53f, y0 + h * 0.55f)
            cubicTo(x0 + w * 0.535f, y0 + h * 0.62f, x0 + w * 0.55f, y0 + h * 0.68f, x0 + w * 0.545f, y0 + h * 0.76f)
            cubicTo(x0 + w * 0.54f, y0 + h * 0.86f, x0 + w * 0.57f, y0 + h * 0.93f, x0 + w * 0.64f, y0 + h * 0.97f)
            close()
        }
        c.drawPath(stamm, g)
    }
}

/** „Backen/Garen: 180 °C Umluft · 45 Min.“ oder null, wenn nichts eingetragen ist. */
fun garangabe(r: Rezept): String? {
    val teile = listOf(r.temperatur.trim(), r.garzeit.trim()).filter { it.isNotEmpty() }
    return if (teile.isEmpty()) null else "Backen/Garen: " + teile.joinToString(" · ")
}
