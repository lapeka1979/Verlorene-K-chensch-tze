package de.kuechenschaetze.app.daten

import android.content.Context
import android.graphics.Bitmap
import android.graphics.RectF
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONObject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Eine gelesene Zeile mit ihrer Lage im Bild (Werte 0..1, bezogen auf das gelesene Bild). */
data class LeseZeile(val text: String, val rahmen: RectF)

data class LeseErgebnis(
    val text: String,
    val zeilen: List<LeseZeile>,
    /** Wörter, bei denen sich die Erkennung unsicher war (werden farbig markiert). */
    val unsicher: Set<String>,
)

/**
 * Texterkennung auf dem Gerät (ML Kit, Modell steckt in der App, lateinische Schrift
 * einschließlich ä, ö, ü, ß und türkisch ç, ş, ğ, ı, İ).
 * Kein Netz, kein Konto, keine Google-Play-Dienste nötig.
 */
object Texterkennung {
    /** Darunter gilt ein Wort als unsicher erkannt. */
    private const val SICHERHEIT = 0.6f

    suspend fun lesen(bild: Bitmap): LeseErgebnis {
        val erkenner = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            val ergebnis = suspendCancellableCoroutine { fortsetzung ->
                erkenner.process(InputImage.fromBitmap(bild, 0))
                    .addOnSuccessListener { fortsetzung.resume(it) }
                    .addOnFailureListener { fortsetzung.resumeWithException(it) }
            }
            val w = bild.width.toFloat()
            val h = bild.height.toFloat()
            val zeilen = mutableListOf<LeseZeile>()
            val unsicher = mutableSetOf<String>()
            ergebnis.textBlocks.forEach { block ->
                block.lines.forEach { zeile ->
                    zeile.boundingBox?.let { r ->
                        zeilen += LeseZeile(zeile.text, RectF(r.left / w, r.top / h, r.right / w, r.bottom / h))
                    }
                    zeile.elements.forEach { wort ->
                        if (wort.confidence < SICHERHEIT && wort.text.any { it.isLetterOrDigit() }) {
                            unsicher += wort.text.trim { !it.isLetterOrDigit() }
                        }
                    }
                }
            }
            // Absätze (Blöcke) durch Leerzeilen trennen: hilft beim Erkennen der Abschnitte.
            val text = ergebnis.textBlocks.joinToString("\n\n") { it.text }
            return LeseErgebnis(text, zeilen, unsicher)
        } finally {
            erkenner.close()
        }
    }
}

/** Merkt sich gelernte Korrekturen („Mehi“ → „Mehl“) auf dem Gerät. */
class KorrekturSpeicher(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("korrekturen", Context.MODE_PRIVATE)

    fun alle(): Map<String, String> = runCatching {
        val o = JSONObject(prefs.getString(SCHLUESSEL, "{}") ?: "{}")
        o.keys().asSequence().associateWith { o.getString(it) }
    }.getOrDefault(emptyMap())

    fun lernen(paare: List<Pair<String, String>>) {
        if (paare.isEmpty()) return
        val neu = alle().toMutableMap()
        paare.forEach { (falsch, richtig) ->
            neu[falsch] = richtig
            // Wird ein gelerntes Wort wieder zurückverbessert, die alte Regel vergessen
            if (neu[richtig] == falsch) neu.remove(richtig)
        }
        val o = JSONObject()
        neu.entries.toList().takeLast(MAX).forEach { (k, v) -> o.put(k, v) }
        prefs.edit().putString(SCHLUESSEL, o.toString()).apply()
    }

    fun vergessen() {
        prefs.edit().remove(SCHLUESSEL).apply()
    }

    private companion object {
        const val SCHLUESSEL = "woerter"
        const val MAX = 500
    }
}
