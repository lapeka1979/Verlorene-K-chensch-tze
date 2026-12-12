package de.kuechenschaetze.app.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import de.kuechenschaetze.app.daten.BildSpeicher
import de.kuechenschaetze.app.daten.Buchdienste
import de.kuechenschaetze.app.daten.Edition
import de.kuechenschaetze.app.daten.PAKET_ENDUNG
import de.kuechenschaetze.app.daten.PdfErsteller
import de.kuechenschaetze.app.daten.Rezept
import de.kuechenschaetze.app.daten.RezeptMitZutaten
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

fun meldung(context: Context, text: String) {
    Toast.makeText(context, text, Toast.LENGTH_LONG).show()
}

/** Macht aus einem Rezeptnamen einen brauchbaren Dateinamen. */
fun dateiname(titel: String): String =
    titel.trim().replace(Regex("""[^\p{L}\p{N} ._-]"""), "_").take(60).ifBlank { "Rezept" }

fun teilenOrdner(context: Context): File = File(context.cacheDir, "teilen").apply { mkdirs() }

fun dateiUri(context: Context, datei: File) =
    FileProvider.getUriForFile(context, "${context.packageName}.dateien", datei)

/** Öffnet das Android-Teilen-Menü (Messenger, E-Mail, Bluetooth …) für eine Datei. */
fun dateiTeilen(context: Context, datei: File, mime: String, titel: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mime
        putExtra(Intent.EXTRA_STREAM, dateiUri(context, datei))
        putExtra(Intent.EXTRA_SUBJECT, titel)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
        context.startActivity(Intent.createChooser(intent, titel))
    } catch (e: ActivityNotFoundException) {
        meldung(context, "Keine App zum Teilen gefunden.")
    }
}

suspend fun rezeptTeilen(context: Context, dienste: Buchdienste, rezept: Rezept) {
    val datei = File(teilenOrdner(context), "${dateiname(rezept.titel)}.$PAKET_ENDUNG")
    val ok = runCatching { dienste.exportieren(datei.outputStream(), rezept.uid) }.isSuccess
    if (ok) dateiTeilen(context, datei, "application/octet-stream", "Rezept: ${rezept.titel}")
    else meldung(context, "Das Rezept konnte nicht vorbereitet werden.")
}

/** Speichert PDFs über den Android-Dialog „Speichern unter“. */
class PdfSpeicherer internal constructor(
    private val starten: (String) -> Unit,
    private val merken: (PdfAuftrag) -> Unit,
) {
    fun speichern(
        edition: Edition,
        dateiname: String,
        mitTitelseite: Boolean,
        laden: suspend () -> List<RezeptMitZutaten>,
    ) {
        merken(PdfAuftrag(edition, mitTitelseite, laden))
        starten(dateiname)
    }
}

class PdfAuftrag(
    val edition: Edition,
    val mitTitelseite: Boolean,
    val laden: suspend () -> List<RezeptMitZutaten>,
)

@Composable
fun rememberPdfSpeichern(): PdfSpeicherer {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var auftrag by remember { mutableStateOf<PdfAuftrag?>(null) }
    val starter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val a = auftrag
        auftrag = null
        if (uri != null && a != null) pdfErzeugen(context, scope, a, uri)
    }
    return remember(starter) { PdfSpeicherer({ starter.launch(it) }, { auftrag = it }) }
}

private fun pdfErzeugen(context: Context, scope: CoroutineScope, a: PdfAuftrag, uri: android.net.Uri) {
    meldung(context, "PDF wird erstellt …")
    scope.launch {
        val ergebnis = runCatching {
            withContext(Dispatchers.IO) {
                val rezepte = a.laden()
                val bilder = BildSpeicher(context)
                context.contentResolver.openOutputStream(uri)!!.use { out ->
                    PdfErsteller(context, a.edition).schreiben(rezepte, bilder::bilder, out, a.mitTitelseite, bilder::originale)
                }
            }
        }
        meldung(context, if (ergebnis.isSuccess) "PDF gespeichert." else "Das PDF konnte nicht erstellt werden.")
    }
}

/** Kleiner runder Auswahlknopf. */
@Composable
fun AuswahlChip(text: String, gewaehlt: Boolean, onClick: () -> Unit) {
    val form = RoundedCornerShape(50)
    Text(
        text,
        modifier = Modifier
            .clip(form)
            .background(if (gewaehlt) Siegelrot else Color.Transparent)
            .border(1.dp, if (gewaehlt) Siegelrot else TinteHell.copy(alpha = 0.45f), form)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        style = TextStyle(
            color = if (gewaehlt) PergamentHell else Tinte,
            fontFamily = BuchSchrift,
            fontSize = 16.sp,
        ),
    )
}
