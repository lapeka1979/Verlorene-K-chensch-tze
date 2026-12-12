package de.kuechenschaetze.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.content.IntentCompat
import de.kuechenschaetze.app.daten.Einstellungen
import de.kuechenschaetze.app.ui.DesignWahl
import de.kuechenschaetze.app.ui.Designs
import de.kuechenschaetze.app.ui.Eingang
import de.kuechenschaetze.app.ui.KuechenschaetzeApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) geteiltLesen(intent)
        enableEdgeToEdge()
        val einstellungen = Einstellungen(this)
        if (!einstellungen.oberflaecheEingefuehrt) {
            // Neue Oberfläche wird einmalig Standard; die bisherigen Designs bleiben wählbar
            einstellungen.design = Designs.STANDARD.id
            einstellungen.oberflaecheEingefuehrt = true
        }
        DesignWahl.aktuell = Designs.nachId(einstellungen.design)
        DesignWahl.schriftGroesse = einstellungen.schriftgroesse
        setContent {
            KuechenschaetzeApp()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        geteiltLesen(intent)
    }

    /** Text oder Fotos, die eine andere App mit „Teilen“ geschickt hat, als neues Rezept erfassen. */
    private fun geteiltLesen(intent: Intent?) {
        val i = intent ?: return
        val bilder: List<Uri> = when (i.action) {
            Intent.ACTION_SEND -> listOfNotNull(IntentCompat.getParcelableExtra(i, Intent.EXTRA_STREAM, Uri::class.java))
            Intent.ACTION_SEND_MULTIPLE ->
                IntentCompat.getParcelableArrayListExtra(i, Intent.EXTRA_STREAM, Uri::class.java).orEmpty().take(6)
            else -> return
        }.filter { i.type?.startsWith("image/") == true }
        val text = i.getStringExtra(Intent.EXTRA_TEXT)?.takeIf { it.isNotBlank() && bilder.isEmpty() }
        if (text != null || bilder.isNotEmpty()) Eingang.geteilt = Eingang.Geteilt(text, bilder)
    }
}
