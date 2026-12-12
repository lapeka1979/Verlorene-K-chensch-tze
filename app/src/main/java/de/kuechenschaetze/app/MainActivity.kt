package de.kuechenschaetze.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import de.kuechenschaetze.app.daten.Einstellungen
import de.kuechenschaetze.app.ui.DesignWahl
import de.kuechenschaetze.app.ui.Designs
import de.kuechenschaetze.app.ui.KuechenschaetzeApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        DesignWahl.aktuell = Designs.nachId(Einstellungen(this).design)
        setContent {
            KuechenschaetzeApp()
        }
    }
}
