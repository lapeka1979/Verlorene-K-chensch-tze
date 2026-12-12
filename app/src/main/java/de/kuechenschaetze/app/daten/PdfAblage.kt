package de.kuechenschaetze.app.daten

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore

/**
 * Legt beim Speichern eines Rezepts automatisch dessen Pracht-PDF unter
 * „Downloads/Rezeptgold“ ab. Eine ältere PDF desselben Rezepts wird dabei ersetzt.
 * Braucht keine zusätzliche Berechtigung (MediaStore, ab Android 10).
 */
class PdfAblage(context: Context) {
    private val app = context.applicationContext
    private val merker = app.getSharedPreferences("pdf_ablage", Context.MODE_PRIVATE)

    /** Gibt true zurück, wenn die PDF geschrieben wurde. */
    fun speichern(rezept: RezeptMitZutaten): Boolean {
        val resolver = app.contentResolver
        val uid = rezept.rezept.uid

        // alte Fassung entfernen (nur Dateien, die diese App selbst angelegt hat)
        merker.getString(uid, null)?.let { alt ->
            runCatching { resolver.delete(Uri.parse(alt), null, null) }
        }
        merker.edit().remove(uid).apply()

        val werte = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, dateiname(rezept.rezept.titel) + ".pdf")
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/" + ORDNER)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, werte) ?: return false
        return try {
            resolver.openOutputStream(uri)!!.use { out ->
                BildSpeicher(app).let { b -> PdfErsteller(app, Edition.PRACHT).schreiben(listOf(rezept), b::bilder, out, false, b::originale) }
            }
            resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
            merker.edit().putString(uid, uri.toString()).apply()
            true
        } catch (e: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            false
        }
    }

    private fun dateiname(titel: String): String =
        titel.trim().replace(Regex("""[^\p{L}\p{N} ._-]"""), "_").take(60).ifBlank { "Rezept" }

    companion object {
        const val ORDNER = "Rezeptgold"
    }
}
