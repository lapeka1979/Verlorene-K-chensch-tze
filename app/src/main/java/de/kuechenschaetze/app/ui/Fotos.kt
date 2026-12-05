package de.kuechenschaetze.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import de.kuechenschaetze.app.daten.BildSpeicher
import de.kuechenschaetze.app.daten.bildLaden
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Zeigt ein Foto aus dem App-Speicher (wird im Hintergrund geladen). */
@Composable
fun Foto(
    datei: File,
    modifier: Modifier = Modifier,
    maxKante: Int = 900,
    skalierung: ContentScale = ContentScale.Crop,
) {
    val bild by produceState<ImageBitmap?>(null, datei.path, datei.lastModified(), maxKante) {
        value = withContext(Dispatchers.IO) { bildLaden(datei, maxKante)?.asImageBitmap() }
    }
    Box(modifier.background(PergamentRand.copy(alpha = 0.35f))) {
        bild?.let { Image(it, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = skalierung) }
    }
}

/** Fotos in der Rezeptansicht: zum Durchwischen, Antippen vergrößert. */
@Composable
fun FotoLeiste(fotos: List<File>) {
    var gross by remember { mutableStateOf<File?>(null) }
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
    ) {
        fotos.forEach { f ->
            Foto(
                f,
                Modifier
                    .size(width = if (fotos.size == 1) 280.dp else 220.dp, height = 180.dp)
                    .border(1.5.dp, GoldDunkel)
                    .clickable { gross = f },
            )
        }
    }
    gross?.let { f ->
        Dialog(onDismissRequest = { gross = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Box(
                Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.92f)).clickable { gross = null },
                contentAlignment = Alignment.Center,
            ) {
                Foto(f, Modifier.fillMaxSize().padding(12.dp), maxKante = 2000, skalierung = ContentScale.Fit)
            }
        }
    }
}

/** Fotos im Editor: hinzufügen (Galerie/Kamera), entfernen, Titelbild wählen. */
@Composable
fun FotosBearbeiten(fotos: SnapshotStateList<File>) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bilder = remember(context) { BildSpeicher(context) }
    var kameraDatei by remember { mutableStateOf<File?>(null) }

    val galerie = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(8)) { uris ->
        scope.launch {
            uris.forEach { uri ->
                val datei = withContext(Dispatchers.IO) { bilder.ausGalerie(uri) }
                if (datei != null) fotos += datei else meldung(context, "Ein Foto ließ sich nicht öffnen.")
            }
        }
    }
    val kamera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val datei = kameraDatei
        kameraDatei = null
        if (ok && datei != null) {
            scope.launch {
                if (withContext(Dispatchers.IO) { bilder.kamerafotoVerkleinern(datei) }) fotos += datei
            }
        }
    }

    if (fotos.isEmpty()) {
        Text(
            "Noch kein Foto. Fotos bleiben nur auf diesem Gerät.",
            modifier = Modifier.fillMaxWidth(),
            style = TextStyle(color = TinteHell, fontFamily = BuchSchrift, fontStyle = FontStyle.Italic, fontSize = 15.sp),
        )
    } else {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            fotos.forEachIndexed { i, f ->
                Box(Modifier.size(104.dp)) {
                    Foto(f, Modifier.fillMaxSize().border(if (i == 0) 2.dp else 1.dp, if (i == 0) Siegelrot else GoldDunkel))
                    Text(
                        "✕",
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .clip(CircleShape)
                            .background(Tinte.copy(alpha = 0.7f))
                            .clickable { fotos.remove(f) }
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        style = TextStyle(color = PergamentHell, fontSize = 14.sp),
                    )
                    Text(
                        if (i == 0) "Titelbild" else "als Titelbild",
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(Tinte.copy(alpha = 0.6f))
                            .clickable(enabled = i != 0) {
                                fotos.remove(f)
                                fotos.add(0, f)
                            }
                            .padding(vertical = 3.dp),
                        style = TextStyle(
                            color = PergamentHell,
                            fontFamily = BuchSchrift,
                            fontSize = 12.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        ),
                    )
                }
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PergamentKnopf("+  GALERIE", {
            galerie.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        })
        PergamentKnopf("+  KAMERA", {
            val datei = bilder.neueEntwurfDatei()
            kameraDatei = datei
            try {
                kamera.launch(dateiUri(context, datei))
            } catch (e: Exception) {
                kameraDatei = null
                meldung(context, "Keine Kamera-App gefunden.")
            }
        })
    }
}
