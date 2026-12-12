package de.kuechenschaetze.app.daten

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import kotlin.math.max

/**
 * Fotos der Rezepte. Sie liegen nur im privaten Speicher der App:
 * files/bilder/<uid>/01.jpg, 02.jpg … und die abfotografierten Originalseiten
 * (z. B. Omas handgeschriebene Karte) als original-01.jpg, original-02.jpg …
 */
class BildSpeicher(context: Context) {
    private val app = context.applicationContext
    private val wurzel = File(app.filesDir, "bilder")
    val entwurfOrdner = File(app.cacheDir, "bilder-entwurf")

    fun ordner(uid: String) = File(wurzel, uid)

    fun bilder(uid: String): List<File> =
        ordner(uid).listFiles()?.filter { it.isFile && !it.name.startsWith(ORIGINAL) }?.sortedBy { it.name } ?: emptyList()

    /** Abfotografierte Originalseiten des Rezepts. */
    fun originale(uid: String): List<File> =
        ordner(uid).listFiles()?.filter { it.isFile && it.name.startsWith(ORIGINAL) }?.sortedBy { it.name } ?: emptyList()

    fun alleBilderAnzahl(): Int = wurzel.listFiles()?.sumOf { it.listFiles()?.size ?: 0 } ?: 0

    /** Neue leere Datei für ein Kamerafoto (im Entwurfsordner). */
    fun neueEntwurfDatei(): File {
        entwurfOrdner.mkdirs()
        return File(entwurfOrdner, "foto_${System.currentTimeMillis()}.jpg")
    }

    /** Kopiert ein Foto aus der Galerie verkleinert in den Entwurfsordner. */
    fun ausGalerie(uri: Uri): File? {
        val ziel = neueEntwurfDatei()
        val ok = verkleinern({ app.contentResolver.openInputStream(uri) }, ziel)
        return if (ok) ziel else null
    }

    /** Verkleinert ein frisch aufgenommenes Kamerafoto an Ort und Stelle. */
    fun kamerafotoVerkleinern(datei: File): Boolean {
        if (!datei.exists() || datei.length() == 0L) return false
        val temp = File(datei.parentFile, datei.name + ".tmp")
        val ok = verkleinern({ datei.inputStream() }, temp)
        if (ok) {
            datei.delete()
            temp.renameTo(datei)
        }
        return ok
    }

    /**
     * Übernimmt Fotos und Originalseiten eines Rezepts (Reihenfolge = Liste).
     * Kopiert auch Bilder anderer Rezepte. [originale] = null lässt vorhandene Originalseiten unverändert.
     */
    fun uebernehmen(uid: String, liste: List<File>, originale: List<File>? = null) {
        val ziel = ordner(uid)
        val neu = File(wurzel, "$uid.neu")
        neu.deleteRecursively()
        neu.mkdirs()
        liste.forEachIndexed { i, f ->
            if (f.exists()) f.copyTo(File(neu, "%02d.jpg".format(i + 1)), overwrite = true)
        }
        (originale ?: originale(uid)).forEachIndexed { i, f ->
            if (f.exists()) f.copyTo(File(neu, "$ORIGINAL%02d.jpg".format(i + 1)), overwrite = true)
        }
        ziel.deleteRecursively()
        if (neu.listFiles().isNullOrEmpty()) neu.deleteRecursively() else neu.renameTo(ziel)
    }

    fun inhalte(uid: String): Map<String, ByteArray> = bilder(uid).associate { it.name to it.readBytes() }

    fun schreiben(uid: String, bilder: Map<String, ByteArray>) {
        val ziel = ordner(uid)
        ziel.deleteRecursively()
        if (bilder.isEmpty()) return
        ziel.mkdirs()
        bilder.forEach { (name, daten) -> File(ziel, name).writeBytes(daten) }
    }

    fun loeschen(uid: String) {
        ordner(uid).deleteRecursively()
    }

    fun entwurfAufraeumen() {
        entwurfOrdner.deleteRecursively()
    }

    private fun verkleinern(oeffnen: () -> InputStream?, ziel: File): Boolean = runCatching {
        val masse = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        // Achtung: Beim reinen Ausmessen liefert decodeStream immer null – das ist kein Fehler.
        // Nur ein Stream, der sich gar nicht öffnen lässt, ist ein Fehler.
        val stream = oeffnen() ?: return false
        stream.use { BitmapFactory.decodeStream(it, null, masse) }
        if (masse.outWidth <= 0 || masse.outHeight <= 0) return false
        var stichprobe = 1
        while (max(masse.outWidth, masse.outHeight) / (stichprobe * 2) >= MAX_KANTE) stichprobe *= 2
        val bild = oeffnen()?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = stichprobe })
        } ?: return false
        val drehung = runCatching { oeffnen()?.use { drehungAusExif(it) } }.getOrNull() ?: 0
        var fertig = bild
        val faktor = MAX_KANTE.toFloat() / max(bild.width, bild.height)
        if (faktor < 1f || drehung != 0) {
            val m = Matrix()
            if (faktor < 1f) m.postScale(faktor, faktor)
            if (drehung != 0) m.postRotate(drehung.toFloat())
            fertig = Bitmap.createBitmap(bild, 0, 0, bild.width, bild.height, m, true)
        }
        ziel.parentFile?.mkdirs()
        FileOutputStream(ziel).use { fertig.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        true
    }.getOrDefault(false)

    private fun drehungAusExif(input: InputStream): Int =
        when (ExifInterface(input).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }

    companion object {
        const val MAX_KANTE = 1600
        const val ORIGINAL = "original-"
    }
}

/** Lädt ein Foto verkleinert (für Vorschau und PDF). */
fun bildLaden(datei: File, maxKante: Int): Bitmap? = runCatching {
    val masse = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(datei.path, masse)
    var stichprobe = 1
    while (max(masse.outWidth, masse.outHeight) / (stichprobe * 2) >= maxKante) stichprobe *= 2
    BitmapFactory.decodeFile(datei.path, BitmapFactory.Options().apply { inSampleSize = stichprobe })
}.getOrNull()
