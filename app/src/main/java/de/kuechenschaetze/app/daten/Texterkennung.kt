package de.kuechenschaetze.app.daten

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.max

/**
 * Texterkennung auf dem Gerät (ML Kit, Modell steckt in der App).
 * Kein Netz, kein Konto, keine Google-Play-Dienste nötig.
 */
object Texterkennung {
    /** Groß genug für kleine Schrift auf einer ganzen Buchseite, klein genug für den Speicher. */
    private const val MAX_KANTE = 3000

    /** Liest den Text eines Fotos. Wirft eine Ausnahme, wenn das Bild nicht lesbar ist. */
    suspend fun lesen(context: Context, uri: Uri): String {
        val bild = bildLaden(context, uri) ?: error("Bild nicht lesbar")
        val erkenner = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            return suspendCancellableCoroutine { fortsetzung ->
                erkenner.process(InputImage.fromBitmap(bild, 0))
                    .addOnSuccessListener { ergebnis ->
                        // Absätze (Blöcke) durch Leerzeilen trennen: hilft beim Erkennen der Abschnitte.
                        val text = ergebnis.textBlocks.joinToString("\n\n") { it.text }
                        fortsetzung.resume(text)
                    }
                    .addOnFailureListener { fortsetzung.resumeWithException(it) }
            }
        } finally {
            erkenner.close()
            bild.recycle()
        }
    }

    private fun bildLaden(context: Context, uri: Uri): Bitmap? {
        val aufloeser = context.contentResolver
        val masse = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        aufloeser.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, masse) } ?: return null
        if (masse.outWidth <= 0 || masse.outHeight <= 0) return null
        var stichprobe = 1
        while (max(masse.outWidth, masse.outHeight) / stichprobe > MAX_KANTE) stichprobe *= 2
        val bild = aufloeser.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = stichprobe })
        } ?: return null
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
        if (drehung == 0f) return bild
        val gedreht = Bitmap.createBitmap(bild, 0, 0, bild.width, bild.height, Matrix().apply { postRotate(drehung) }, true)
        if (gedreht != bild) bild.recycle()
        return gedreht
    }
}
