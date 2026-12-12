package de.kuechenschaetze.app.ui

import android.graphics.Bitmap
import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import de.kuechenschaetze.app.daten.Seitenbild
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.max

/**
 * Eingebaute Kamera wie in einer Scanner-App: Live-Sucher, die erkannte Seite wird umrahmt,
 * und sobald sie ruhig im Bild liegt, löst die Kamera auf Wunsch selbst aus.
 * Alles läuft auf dem Gerät (CameraX), ohne Google-Dienste.
 */
@Composable
fun ScannerKamera(
    onFoto: (Bitmap) -> Unit,
    onFehler: (String) -> Unit,
    onAbbrechen: () -> Unit,
) {
    val context = LocalContext.current
    val lebenszyklus = LocalLifecycleOwner.current
    val vorschau = remember { PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        } }
    val analyseThread = remember { Executors.newSingleThreadExecutor() }
    val aufnahme = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
            // Etwa 8 Megapixel reichen für jede Rezeptseite und sparen viel Speicher
            .setResolutionSelector(
                ResolutionSelector.Builder()
                    .setResolutionStrategy(
                        ResolutionStrategy(Size(3264, 2448), ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER),
                    )
                    .build(),
            )
            .build()
    }
    // Erkannte Seite im Live-Bild (0..1, aufrecht) und wie lange sie schon ruhig liegt
    var rahmen by remember { mutableStateOf<FloatArray?>(null) }
    var ruhig by remember { mutableStateOf(0) }
    var automatisch by remember { mutableStateOf(true) }
    var loestAus by remember { mutableStateOf(false) }
    var bildSeiten by remember { mutableStateOf(3f / 4f) } // Breite/Höhe des aufrechten Analysebilds

    fun ausloesen() {
        if (loestAus) return
        loestAus = true
        aufnahme.takePicture(
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    val bild = runCatching {
                        val roh = image.toBitmap()
                        Seitenbild.aufrecht(roh, image.imageInfo.rotationDegrees)
                    }
                    image.close()
                    loestAus = false
                    bild.onSuccess { onFoto(it) }
                        .onFailure { onFehler("Das Foto konnte nicht übernommen werden (${it.javaClass.simpleName}).") }
                }

                override fun onError(exception: ImageCaptureException) {
                    loestAus = false
                    onFehler("Die Kamera hat kein Foto geliefert (${exception.message ?: exception.imageCaptureError}).")
                }
            },
        )
    }

    DisposableEffect(lebenszyklus) {
        val zukunft = ProcessCameraProvider.getInstance(context)
        var anbieter: ProcessCameraProvider? = null
        zukunft.addListener({
            val p = runCatching { zukunft.get() }.getOrElse {
                onFehler("Die Kamera ließ sich nicht starten.")
                return@addListener
            }
            anbieter = p
            val sucher = Preview.Builder().build().also { it.setSurfaceProvider(vorschau.surfaceProvider) }
            val analyse = ImageAnalysis.Builder()
                .setResolutionSelector(
                    ResolutionSelector.Builder()
                        .setResolutionStrategy(
                            ResolutionStrategy(Size(640, 480), ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER),
                        )
                        .build(),
                )
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
            analyse.setAnalyzer(analyseThread) { bild ->
                val erkannt = runCatching { seiteImLivebild(bild) }.getOrNull()
                val drehung = bild.imageInfo.rotationDegrees
                val seiten = if (drehung % 180 == 0) bild.width.toFloat() / bild.height else bild.height.toFloat() / bild.width
                bild.close()
                ContextCompat.getMainExecutor(context).execute {
                    bildSeiten = seiten
                    val alt = rahmen
                    ruhig = if (erkannt != null && alt != null && (0 until 8).all { abs(erkannt[it] - alt[it]) < 0.025f }) ruhig + 1 else 0
                    rahmen = erkannt
                    // Seite liegt ruhig (ca. 1,5 s) und füllt einen guten Teil des Bildes → selbst auslösen
                    if (automatisch && ruhig >= 12 && erkannt != null && flaeche(erkannt) > 0.25f) {
                        ruhig = 0
                        ausloesen()
                    }
                }
            }
            runCatching {
                p.unbindAll()
                p.bindToLifecycle(lebenszyklus, CameraSelector.DEFAULT_BACK_CAMERA, sucher, aufnahme, analyse)
            }.onFailure { onFehler("Die Kamera ließ sich nicht starten (${it.javaClass.simpleName}).") }
        }, ContextCompat.getMainExecutor(context))
        onDispose {
            anbieter?.unbindAll()
            analyseThread.shutdown()
        }
    }

    Dialog(onDismissRequest = onAbbrechen, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            AndroidView(factory = { vorschau }, modifier = Modifier.fillMaxSize())
            val akzent = Siegelrot
            Canvas(Modifier.fillMaxSize()) {
                val r = rahmen ?: return@Canvas
                // Analysebild wird wie die Vorschau mittig eingepasst und beschnitten (FILL_CENTER)
                val bildB: Float
                val bildH: Float
                if (size.width / size.height > bildSeiten) {
                    bildB = size.width
                    bildH = size.width / bildSeiten
                } else {
                    bildH = size.height
                    bildB = size.height * bildSeiten
                }
                val links = (size.width - bildB) / 2f
                val oben = (size.height - bildH) / 2f
                val p = (0 until 4).map { Offset(links + r[2 * it] * bildB, oben + r[2 * it + 1] * bildH) }
                val pfad = Path().apply {
                    moveTo(p[0].x, p[0].y)
                    p.drop(1).forEach { lineTo(it.x, it.y) }
                    close()
                }
                val farbe = if (ruhig >= 4) Color(0xFF4CAF50) else akzent
                drawPath(pfad, farbe.copy(alpha = 0.2f))
                drawPath(pfad, farbe, style = Stroke(4.dp.toPx()))
            }
            Column(
                Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    when {
                        loestAus -> "Foto wird aufgenommen …"
                        rahmen == null -> "Halte die Rezeptseite ganz ins Bild, am besten auf dunklem Untergrund."
                        automatisch -> "Seite erkannt – ruhig halten, gleich wird ausgelöst."
                        else -> "Seite erkannt – tippe auf den Auslöser."
                    },
                    modifier = Modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.55f)).padding(10.dp),
                    style = TextStyle(color = Color.White, fontFamily = BuchSchrift, fontSize = 16.sp, textAlign = TextAlign.Center),
                )
                Spacer(Modifier.weight(1f))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    KameraText("ABBRECHEN", onAbbrechen)
                    Box(
                        Modifier
                            .size(78.dp)
                            .clip(CircleShape)
                            .border(4.dp, Color.White, CircleShape)
                            .padding(7.dp)
                            .clip(CircleShape)
                            .background(if (loestAus) Color.Gray else Color.White)
                            .clickable(enabled = !loestAus) { ausloesen() },
                    )
                    KameraText(if (automatisch) "AUTO: AN" else "AUTO: AUS", { automatisch = !automatisch })
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun KameraText(text: String, onClick: () -> Unit) {
    Text(
        text,
        modifier = Modifier
            .width(110.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        style = TextStyle(color = Color.White, fontFamily = KapitelSchrift, fontSize = 13.sp, letterSpacing = 1.sp, textAlign = TextAlign.Center),
    )
}

/** Sucht im Live-Bild (Helligkeitsebene) die Seite; Ergebnis aufrecht gedreht, Werte 0..1. */
private fun seiteImLivebild(bild: ImageProxy): FloatArray? {
    val ebene = bild.planes[0]
    val puffer = ebene.buffer
    val zeile = ebene.rowStride
    val schritt = ebene.pixelStride
    val stich = max(1, max(bild.width, bild.height) / 240)
    val w = bild.width / stich
    val h = bild.height / stich
    if (w < 8 || h < 8) return null
    val grau = IntArray(w * h)
    for (y in 0 until h) {
        val basis = y * stich * zeile
        for (x in 0 until w) grau[y * w + x] = puffer.get(basis + x * stich * schritt).toInt() and 0xFF
    }
    val e = Seitenbild.eckenAusGrau(grau, w, h) ?: return null
    // Ecken in aufrechte Lage drehen (Sensor liegt meist quer)
    val gedreht = FloatArray(8)
    for (i in 0 until 4) {
        val x = e[2 * i]
        val y = e[2 * i + 1]
        val (nx, ny) = when (bild.imageInfo.rotationDegrees) {
            90 -> 1f - y to x
            180 -> 1f - x to 1f - y
            270 -> y to 1f - x
            else -> x to y
        }
        gedreht[2 * i] = nx
        gedreht[2 * i + 1] = ny
    }
    return gedreht
}

private fun flaeche(r: FloatArray): Float {
    var s = 0f
    for (i in 0 until 4) {
        val j = (i + 1) % 4
        s += r[2 * i] * r[2 * j + 1] - r[2 * j] * r[2 * i + 1]
    }
    return abs(s) / 2f
}
