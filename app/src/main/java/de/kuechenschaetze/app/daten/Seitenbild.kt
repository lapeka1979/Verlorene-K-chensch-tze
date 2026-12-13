package de.kuechenschaetze.app.daten

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.media.ExifInterface
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Bildbearbeitung für Rezeptfotos, ganz ohne Netz und ohne Zusatzbibliothek:
 * Seitenränder finden, schräg fotografierte Seiten gerade ziehen, zuschneiden und für die
 * Texterkennung aufhellen (Schatten und vergilbtes Papier ausgleichen).
 */
object Seitenbild {

    /** Lädt ein Foto verkleinert (längste Kante höchstens [maxKante]) und richtig gedreht. */
    fun laden(context: Context, uri: Uri, maxKante: Int = 2400): Bitmap? = runCatching {
        val aufloeser = context.contentResolver
        // Achtung: Beim reinen Ausmessen (inJustDecodeBounds) liefert decodeStream IMMER null –
        // das ist kein Fehler. Nur ein Stream, der sich gar nicht öffnen lässt, ist einer.
        val masse = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val stream = aufloeser.openInputStream(uri) ?: return null
        stream.use { BitmapFactory.decodeStream(it, null, masse) }
        if (masse.outWidth <= 0 || masse.outHeight <= 0) return null
        // Nur so groß dekodieren wie nötig (spart bei 50-Megapixel-Fotos sehr viel Speicher)
        var stichprobe = 1
        while (max(masse.outWidth, masse.outHeight) / (stichprobe * 2) >= maxKante) stichprobe *= 2
        var roh: Bitmap? = null
        while (roh == null && stichprobe <= 16) {
            roh = try {
                aufloeser.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = stichprobe })
                } ?: return null
            } catch (e: OutOfMemoryError) {
                stichprobe *= 2
                null
            }
        }
        val bild = roh ?: return null
        val drehung = runCatching {
            aufloeser.openInputStream(uri)?.use {
                when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            }
        }.getOrNull() ?: 0f
        val faktor = min(1f, maxKante.toFloat() / max(bild.width, bild.height))
        if (drehung == 0f && faktor >= 1f) return bild
        val m = Matrix().apply {
            postScale(faktor, faktor)
            postRotate(drehung)
        }
        Bitmap.createBitmap(bild, 0, 0, bild.width, bild.height, m, true).also { if (it != bild) bild.recycle() }
    }.getOrNull()

    fun laden(context: Context, datei: File, maxKante: Int = 2400): Bitmap? = laden(context, Uri.fromFile(datei), maxKante)

    /**
     * Sucht die vier Ecken der Papierseite (hell vor dunklerem Hintergrund).
     * Ergebnis: 8 Werte zwischen 0 und 1 in der Reihenfolge oben links, oben rechts, unten rechts, unten links.
     * Findet sich keine klare Seite, umfasst das Ergebnis das ganze Bild.
     */
    fun eckenFinden(bild: Bitmap): FloatArray {
        val faktor = 320f / max(bild.width, bild.height)
        val w = max(8, (bild.width * faktor).roundToInt())
        val h = max(8, (bild.height * faktor).roundToInt())
        val klein = Bitmap.createScaledBitmap(bild, w, h, true)
        val pixel = IntArray(w * h)
        klein.getPixels(pixel, 0, w, 0, 0, w, h)
        if (klein != bild) klein.recycle()
        return eckenAusGrau(IntArray(w * h) { helligkeit(pixel[it]) }, w, h) ?: GANZ.copyOf()
    }

    /** Das ganze Bild als „Seite“. */
    val GANZ = floatArrayOf(0f, 0f, 1f, 0f, 1f, 1f, 0f, 1f)

    /**
     * Wie [eckenFinden], aber auf Graustufen (0..255, Zeile für Zeile) – so kann auch das
     * Live-Bild der Kamera geprüft werden. Null, wenn keine klare Seite zu sehen ist.
     */
    fun eckenAusGrau(grau: IntArray, w: Int, h: Int): FloatArray? {

        // Schwelle nach Otsu: trennt helles Papier vom Hintergrund
        val histogramm = IntArray(256)
        grau.forEach { histogramm[it]++ }
        val schwelle = otsu(histogramm, grau.size)
        val hell = BooleanArray(w * h) { grau[it] > schwelle }

        // Größte zusammenhängende helle Fläche
        val marke = IntArray(w * h)
        var besteMarke = 0
        var besteGroesse = 0
        var naechste = 1
        val stapel = IntArray(w * h)
        for (start in 0 until w * h) {
            if (!hell[start] || marke[start] != 0) continue
            var oben = 0
            stapel[oben++] = start
            marke[start] = naechste
            var groesse = 0
            while (oben > 0) {
                val p = stapel[--oben]
                groesse++
                val x = p % w
                val y = p / w
                if (x > 0) besuchen(p - 1, hell, marke, naechste, stapel, oben).also { oben = it }
                if (x < w - 1) besuchen(p + 1, hell, marke, naechste, stapel, oben).also { oben = it }
                if (y > 0) besuchen(p - w, hell, marke, naechste, stapel, oben).also { oben = it }
                if (y < h - 1) besuchen(p + w, hell, marke, naechste, stapel, oben).also { oben = it }
            }
            if (groesse > besteGroesse) {
                besteGroesse = groesse
                besteMarke = naechste
            }
            naechste++
        }
        val anteil = besteGroesse.toFloat() / (w * h)
        if (anteil < 0.15f || anteil > 0.96f) return null

        // Ecken: kleinste/größte Summe bzw. Differenz der Koordinaten
        var tl = Int.MAX_VALUE; var tlP = 0
        var br = Int.MIN_VALUE; var brP = 0
        var tr = Int.MIN_VALUE; var trP = 0
        var bl = Int.MAX_VALUE; var blP = 0
        for (p in 0 until w * h) {
            if (marke[p] != besteMarke) continue
            val x = p % w
            val y = p / w
            if (x + y < tl) { tl = x + y; tlP = p }
            if (x + y > br) { br = x + y; brP = p }
            if (x - y > tr) { tr = x - y; trP = p }
            if (x - y < bl) { bl = x - y; blP = p }
        }
        fun nx(p: Int) = (p % w).toFloat() / (w - 1)
        fun ny(p: Int) = (p / w).toFloat() / (h - 1)
        return floatArrayOf(nx(tlP), ny(tlP), nx(trP), ny(trP), nx(brP), ny(brP), nx(blP), ny(blP))
    }

    private fun besuchen(q: Int, hell: BooleanArray, marke: IntArray, nr: Int, stapel: IntArray, oben: Int): Int {
        if (!hell[q] || marke[q] != 0) return oben
        marke[q] = nr
        stapel[oben] = q
        return oben + 1
    }

    private fun otsu(histogramm: IntArray, gesamt: Int): Int {
        var summe = 0.0
        for (i in 0..255) summe += i * histogramm[i].toDouble()
        var summeB = 0.0
        var gewichtB = 0
        var bester = 0.0
        var schwelle = 127
        for (i in 0..255) {
            gewichtB += histogramm[i]
            if (gewichtB == 0) continue
            val gewichtF = gesamt - gewichtB
            if (gewichtF == 0) break
            summeB += i * histogramm[i].toDouble()
            val mB = summeB / gewichtB
            val mF = (summe - summeB) / gewichtF
            val zwischen = gewichtB.toDouble() * gewichtF * (mB - mF) * (mB - mF)
            if (zwischen > bester) {
                bester = zwischen
                schwelle = i
            }
        }
        return schwelle
    }

    /** Zieht die Seite innerhalb der vier Ecken (0..1, siehe [eckenFinden]) zu einem geraden Rechteck. */
    fun entzerren(bild: Bitmap, ecken: FloatArray, maxKante: Int = 2400): Bitmap {
        val p = FloatArray(8) { if (it % 2 == 0) ecken[it] * bild.width else ecken[it] * bild.height }
        fun abstand(a: Int, b: Int) = hypot(p[2 * a] - p[2 * b], p[2 * a + 1] - p[2 * b + 1])
        var breite = max(abstand(0, 1), abstand(3, 2))
        var hoehe = max(abstand(0, 3), abstand(1, 2))
        if (breite < 20f || hoehe < 20f) return bild.copy(Bitmap.Config.ARGB_8888, false)
        val faktor = min(1f, maxKante / max(breite, hoehe))
        breite *= faktor
        hoehe *= faktor
        val ziel = floatArrayOf(0f, 0f, breite, 0f, breite, hoehe, 0f, hoehe)
        val m = Matrix()
        if (!m.setPolyToPoly(p, 0, ziel, 0, 4)) return bild.copy(Bitmap.Config.ARGB_8888, false)
        val ergebnis = Bitmap.createBitmap(breite.roundToInt(), hoehe.roundToInt(), Bitmap.Config.ARGB_8888)
        Canvas(ergebnis).apply {
            drawColor(Color.WHITE)
            drawBitmap(bild, m, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        }
        return ergebnis
    }

    /** Schneidet einen Bereich (0..1) aus. */
    fun ausschnitt(bild: Bitmap, bereich: RectF): Bitmap {
        val l = (bereich.left.coerceIn(0f, 1f) * bild.width).roundToInt()
        val t = (bereich.top.coerceIn(0f, 1f) * bild.height).roundToInt()
        val r = (bereich.right.coerceIn(0f, 1f) * bild.width).roundToInt()
        val b = (bereich.bottom.coerceIn(0f, 1f) * bild.height).roundToInt()
        if (r - l < 8 || b - t < 8) return bild.copy(Bitmap.Config.ARGB_8888, false)
        return Bitmap.createBitmap(bild, l, t, r - l, b - t)
    }

    /**
     * Graustufen mit ausgeglichenem Hintergrund: Schatten, Falten und vergilbtes Papier werden
     * weiß, die Schrift kräftig dunkel. Nur für die Texterkennung, nicht zum Aufbewahren.
     */
    fun aufhellen(bild: Bitmap, maxKante: Int = 2000): Bitmap {
        val faktor = min(1f, maxKante.toFloat() / max(bild.width, bild.height))
        val w = max(1, (bild.width * faktor).roundToInt())
        val h = max(1, (bild.height * faktor).roundToInt())
        val quelle = if (faktor < 1f) Bitmap.createScaledBitmap(bild, w, h, true) else bild
        val pixel = IntArray(w * h)
        quelle.getPixels(pixel, 0, w, 0, 0, w, h)
        if (quelle != bild) quelle.recycle()

        // Hintergrund schätzen: stark verkleinern (Schrift verschwindet) und wieder vergrößern
        val gw = max(1, w / 24)
        val gh = max(1, h / 24)
        val grau = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        for (i in pixel.indices) {
            val g = helligkeit(pixel[i])
            pixel[i] = Color.rgb(g, g, g)
        }
        grau.setPixels(pixel, 0, w, 0, 0, w, h)
        val grob = Bitmap.createScaledBitmap(grau, gw, gh, true)
        val hintergrund = Bitmap.createScaledBitmap(grob, w, h, true)
        grob.recycle()
        val hg = IntArray(w * h)
        hintergrund.getPixels(hg, 0, w, 0, 0, w, h)
        hintergrund.recycle()

        val werte = IntArray(w * h)
        val histogramm = IntArray(256)
        for (i in pixel.indices) {
            val g = pixel[i] and 0xFF
            val b = max(1, hg[i] and 0xFF)
            val v = min(255, g * 255 / b)
            werte[i] = v
            histogramm[v]++
        }
        // Kontrast strecken: dunkelste 1 % → schwarz, Papier → weiß
        var dunkel = 0
        var zaehler = 0
        while (dunkel < 254 && zaehler + histogramm[dunkel] < werte.size / 100) zaehler += histogramm[dunkel++]
        val hellGrenze = 235
        val spanne = max(1, hellGrenze - dunkel)
        for (i in werte.indices) {
            val v = ((werte[i] - dunkel) * 255 / spanne).coerceIn(0, 255)
            pixel[i] = Color.rgb(v, v, v)
        }
        grau.setPixels(pixel, 0, w, 0, 0, w, h)
        return grau
    }

    /** Verkleinert ein Bild (z. B. von der eingebauten Kamera) und dreht es aufrecht. */
    fun aufrecht(bild: Bitmap, drehung: Int, maxKante: Int = 2400): Bitmap {
        val faktor = min(1f, maxKante.toFloat() / max(bild.width, bild.height))
        if (drehung % 360 == 0 && faktor >= 1f) return bild
        val m = Matrix().apply {
            postScale(faktor, faktor)
            postRotate(drehung.toFloat())
        }
        return Bitmap.createBitmap(bild, 0, 0, bild.width, bild.height, m, true).also { if (it != bild) bild.recycle() }
    }

    /** Speichert als JPEG (verkleinert auf höchstens [maxKante]). */
    fun speichern(bild: Bitmap, datei: File, maxKante: Int = 2000): Boolean = runCatching {
        val faktor = min(1f, maxKante.toFloat() / max(bild.width, bild.height))
        val aus = if (faktor < 1f) {
            Bitmap.createScaledBitmap(bild, (bild.width * faktor).roundToInt(), (bild.height * faktor).roundToInt(), true)
        } else {
            bild
        }
        datei.parentFile?.mkdirs()
        FileOutputStream(datei).use { aus.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        if (aus != bild) aus.recycle()
        true
    }.getOrDefault(false)

    private fun helligkeit(farbe: Int): Int =
        (Color.red(farbe) * 299 + Color.green(farbe) * 587 + Color.blue(farbe) * 114) / 1000
}
