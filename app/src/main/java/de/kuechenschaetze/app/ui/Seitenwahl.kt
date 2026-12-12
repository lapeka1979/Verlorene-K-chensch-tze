package de.kuechenschaetze.app.ui

import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import de.kuechenschaetze.app.daten.bildLaden
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Wo das Bild in einer Fläche liegt (eingepasst, mittig). */
private class Einpassung(bild: ImageBitmap, flaeche: Size) {
    val faktor = min(flaeche.width / bild.width, flaeche.height / bild.height)
    val breite = bild.width * faktor
    val hoehe = bild.height * faktor
    val links = (flaeche.width - breite) / 2f
    val oben = (flaeche.height - hoehe) / 2f
    fun aufBild(p: Offset) = Offset(((p.x - links) / breite).coerceIn(0f, 1f), ((p.y - oben) / hoehe).coerceIn(0f, 1f))
    fun aufFlaeche(x: Float, y: Float) = Offset(links + x * breite, oben + y * hoehe)
}

/** Ganzseitige Bildfläche mit Kopfzeile und Knöpfen darunter. */
@Composable
private fun BildDialog(
    titel: String,
    hinweis: String,
    onSchliessen: () -> Unit,
    knoepfe: @Composable () -> Unit,
    flaeche: @Composable (Modifier) -> Unit,
) {
    Dialog(onDismissRequest = onSchliessen, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier
                .fillMaxSize()
                .background(LederDunkel)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(titel, style = TextStyle(color = PergamentHell, fontFamily = KapitelSchrift, fontSize = 18.sp))
            Text(
                hinweis,
                modifier = Modifier.padding(vertical = 6.dp),
                style = TextStyle(color = PergamentHell.copy(alpha = 0.8f), fontFamily = BuchSchrift, fontSize = 15.sp, textAlign = TextAlign.Center),
            )
            flaeche(Modifier.weight(1f).fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().background(PergamentHell).padding(10.dp), contentAlignment = Alignment.Center) {
                knoepfe()
            }
        }
    }
}

/** Seitenränder anpassen: vier Eckpunkte mit dem Finger verschieben. */
@Composable
fun EckenWahl(
    bild: ImageBitmap,
    start: FloatArray,
    onFertig: (FloatArray) -> Unit,
    onAbbrechen: () -> Unit,
) {
    var ecken by remember { mutableStateOf(start.copyOf()) }
    var gezogen by remember { mutableStateOf(-1) }
    BildDialog(
        titel = "Seite zuschneiden",
        hinweis = "Ziehe die vier Punkte auf die Ecken der Rezeptseite. Die Seite wird dann gerade gezogen.",
        onSchliessen = onAbbrechen,
        knoepfe = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PergamentKnopf("GANZES BILD", { onFertig(floatArrayOf(0f, 0f, 1f, 0f, 1f, 1f, 0f, 1f)) })
                PergamentKnopf("ÜBERNEHMEN", { onFertig(ecken) }, betont = true)
            }
        },
    ) { modifier ->
        val akzent = Siegelrot
        Canvas(
            modifier.pointerInput(bild) {
                detectDragGestures(
                    onDragStart = { p ->
                        val e = Einpassung(bild, Size(size.width.toFloat(), size.height.toFloat()))
                        gezogen = (0 until 4).minByOrNull { i ->
                            (e.aufFlaeche(ecken[2 * i], ecken[2 * i + 1]) - p).getDistance()
                        } ?: -1
                    },
                    onDragEnd = { gezogen = -1 },
                    onDrag = { _, aenderung ->
                        val i = gezogen
                        if (i >= 0) {
                            val e = Einpassung(bild, Size(size.width.toFloat(), size.height.toFloat()))
                            val alt = e.aufFlaeche(ecken[2 * i], ecken[2 * i + 1])
                            val neu = e.aufBild(alt + aenderung)
                            ecken = ecken.copyOf().also { it[2 * i] = neu.x; it[2 * i + 1] = neu.y }
                        }
                    },
                )
            },
        ) {
            val e = Einpassung(bild, size)
            drawImage(
                bild,
                dstOffset = IntOffset(e.links.roundToInt(), e.oben.roundToInt()),
                dstSize = IntSize(e.breite.roundToInt(), e.hoehe.roundToInt()),
            )
            val punkte = (0 until 4).map { e.aufFlaeche(ecken[2 * it], ecken[2 * it + 1]) }
            val pfad = Path().apply {
                moveTo(punkte[0].x, punkte[0].y)
                punkte.drop(1).forEach { lineTo(it.x, it.y) }
                close()
            }
            drawPath(pfad, akzent.copy(alpha = 0.18f))
            drawPath(pfad, akzent, style = Stroke(3.dp.toPx()))
            punkte.forEachIndexed { i, p ->
                drawCircle(Color.White, radius = 16.dp.toPx(), center = p)
                drawCircle(akzent, radius = if (i == gezogen) 13.dp.toPx() else 10.dp.toPx(), center = p)
            }
        }
    }
}

/** Bereich markieren: mit dem Finger ein Rechteck um ein Rezept ziehen. */
@Composable
fun BereichWahl(
    bild: ImageBitmap,
    onFertig: (RectF) -> Unit,
    onAbbrechen: () -> Unit,
) {
    var anfang by remember { mutableStateOf<Offset?>(null) }
    var ende by remember { mutableStateOf<Offset?>(null) }
    BildDialog(
        titel = "Bereich markieren",
        hinweis = "Ziehe mit dem Finger ein Rechteck um das Rezept, das gelesen werden soll.",
        onSchliessen = onAbbrechen,
        knoepfe = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PergamentKnopf("ABBRECHEN", onAbbrechen)
                PergamentKnopf("DIESEN BEREICH LESEN", {
                    val a = anfang
                    val b = ende
                    if (a != null && b != null && kotlin.math.abs(a.x - b.x) > 0.03f && kotlin.math.abs(a.y - b.y) > 0.02f) {
                        onFertig(RectF(min(a.x, b.x), min(a.y, b.y), max(a.x, b.x), max(a.y, b.y)))
                    }
                }, betont = true)
            }
        },
    ) { modifier ->
        val akzent = Siegelrot
        Canvas(
            modifier.pointerInput(bild) {
                detectDragGestures(
                    onDragStart = { p ->
                        val e = Einpassung(bild, Size(size.width.toFloat(), size.height.toFloat()))
                        anfang = e.aufBild(p)
                        ende = anfang
                    },
                    onDrag = { change, _ ->
                        val e = Einpassung(bild, Size(size.width.toFloat(), size.height.toFloat()))
                        ende = e.aufBild(change.position)
                    },
                )
            },
        ) {
            val e = Einpassung(bild, size)
            drawImage(
                bild,
                dstOffset = IntOffset(e.links.roundToInt(), e.oben.roundToInt()),
                dstSize = IntSize(e.breite.roundToInt(), e.hoehe.roundToInt()),
            )
            val a = anfang
            val b = ende
            if (a != null && b != null) {
                val p1 = e.aufFlaeche(min(a.x, b.x), min(a.y, b.y))
                val p2 = e.aufFlaeche(max(a.x, b.x), max(a.y, b.y))
                val groesse = Size(p2.x - p1.x, p2.y - p1.y)
                drawRect(akzent.copy(alpha = 0.15f), p1, groesse)
                drawRect(akzent, p1, groesse, style = Stroke(3.dp.toPx()))
            }
        }
    }
}

/**
 * Zeigt aus der fotografierten Seite den Ausschnitt um eine Zeile, vergrößert und markiert.
 * So sieht man beim Verbessern, was wirklich auf dem Papier steht.
 */
@Composable
fun VorlageAusschnitt(datei: File, rahmen: RectF?, modifier: Modifier = Modifier) {
    val bild by produceState<ImageBitmap?>(null, datei.path) {
        value = withContext(Dispatchers.IO) { bildLaden(datei, 1800)?.asImageBitmap() }
    }
    val akzent = Siegelrot
    Box(modifier.border(1.dp, GoldDunkel).background(Color.White)) {
        val b = bild ?: return@Box
        Canvas(Modifier.fillMaxSize()) {
            // Sichtbarer Bereich: die Zeile mit etwas Rand (oder die ganze Seite)
            val r = rahmen
            val sicht = if (r == null) {
                RectF(0f, 0f, 1f, 1f)
            } else {
                val randX = max(0.04f, r.width() * 0.08f)
                val randY = max(0.03f, r.height() * 1.2f)
                RectF(
                    (r.left - randX).coerceAtLeast(0f), (r.top - randY).coerceAtLeast(0f),
                    (r.right + randX).coerceAtMost(1f), (r.bottom + randY).coerceAtMost(1f),
                )
            }
            val pxW = sicht.width() * b.width
            val pxH = sicht.height() * b.height
            val faktor = min(size.width / pxW, size.height / pxH)
            val dx = (size.width - pxW * faktor) / 2f - sicht.left * b.width * faktor
            val dy = (size.height - pxH * faktor) / 2f - sicht.top * b.height * faktor
            clipRect {
                drawImage(
                    b,
                    dstOffset = IntOffset(dx.roundToInt(), dy.roundToInt()),
                    dstSize = IntSize((b.width * faktor).roundToInt(), (b.height * faktor).roundToInt()),
                )
                if (r != null) {
                    val p = Offset(dx + r.left * b.width * faktor, dy + r.top * b.height * faktor)
                    val g = Size(r.width() * b.width * faktor, r.height() * b.height * faktor)
                    drawRect(akzent.copy(alpha = 0.12f), p, g)
                    drawRect(akzent, p, g, style = Stroke(2.dp.toPx()))
                }
            }
        }
    }
}

/** Markiert unsicher erkannte Wörter farbig (unterstrichen in der Akzentfarbe), ohne den Text zu ändern. */
class Markierung(private val woerter: Set<String>, private val farbe: Color) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        if (woerter.isEmpty()) return TransformedText(text, OffsetMapping.Identity)
        val ergebnis = buildAnnotatedString {
            append(text)
            Regex("[\\p{L}\\p{N}]+").findAll(text.text).forEach { m ->
                if (m.value in woerter) {
                    addStyle(
                        SpanStyle(color = farbe, background = farbe.copy(alpha = 0.12f), textDecoration = TextDecoration.Underline),
                        m.range.first, m.range.last + 1,
                    )
                }
            }
        }
        return TransformedText(ergebnis, OffsetMapping.Identity)
    }

    override fun equals(other: Any?) = other is Markierung && other.woerter == woerter && other.farbe == farbe
    override fun hashCode() = woerter.hashCode() * 31 + farbe.hashCode()
}
