package de.kuechenschaetze.app.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.key
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.SideEffect
import androidx.core.view.WindowCompat
import kotlinx.coroutines.launch

@Composable
fun KuechenschaetzeApp() {
    val activity = LocalContext.current as? Activity
    var phase by rememberSaveable { mutableStateOf("intro") }
    var buchOffen by rememberSaveable { mutableStateOf(false) }
    var kapitel by rememberSaveable { mutableStateOf<Kapitel?>(null) }
    val aufklappen = remember { Animatable(if (buchOffen) 1f else 0f) }
    val scope = rememberCoroutineScope()

    fun oeffnen() {
        if (aufklappen.isRunning) return
        buchOffen = true
        scope.launch { aufklappen.animateTo(1f, tween(1500, easing = FastOutSlowInEasing)) }
    }

    fun schliessen() {
        if (aufklappen.isRunning) return
        kapitel = null
        scope.launch {
            aufklappen.animateTo(0f, tween(1300, easing = FastOutSlowInEasing))
            buchOffen = false
        }
    }

    // Aus einer anderen App geteilt: Intro überspringen, Buch bei Kapitel I öffnen (dort geht es zum Erfassen)
    androidx.compose.runtime.LaunchedEffect(Eingang.geteilt) {
        if (Eingang.geteilt != null) {
            phase = "buch"
            buchOffen = true
            aufklappen.snapTo(1f)
            kapitel = Kapitel.REZEPTE
        }
    }

    val aktuellesDesign = DesignWahl.aktuell
    MaterialTheme(
        colorScheme = if (aktuellesDesign.dunkel) {
            darkColorScheme(primary = Gold, background = LederDunkel, surface = Leder)
        } else {
            lightColorScheme(primary = Siegelrot, background = LederDunkel, surface = Leder)
        },
    ) {
      // Schriftgröße: Grundfaktor des Designs mal Wahl in den Einstellungen
      val dichte = LocalDensity.current
      val schrift = dichte.fontScale * aktuellesDesign.schriftFaktor * DesignWahl.schriftGroesse
      CompositionLocalProvider(LocalDensity provides Density(dichte.density, schrift)) {
      // Beim Designwechsel alles frisch zeichnen (Texturen werden zwischengespeichert)
      key(aktuellesDesign.id) {
        // Statusleiste: dunkle Symbole auf hellen Designs
        val view = LocalView.current
        SideEffect {
            activity?.window?.let { w ->
                WindowCompat.getInsetsController(w, view).apply {
                    isAppearanceLightStatusBars = !aktuellesDesign.dunkel
                    isAppearanceLightNavigationBars = !aktuellesDesign.dunkel
                }
            }
        }
        val oberflaeche = aktuellesDesign.oberflaeche
        if (oberflaeche != null) {
            ModerneApp(oberflaeche)
        } else {
        // Gerade in den Einstellungen gewechselt: Buch gleich wieder bei den Einstellungen öffnen
        androidx.compose.runtime.LaunchedEffect(Unit) {
            if (DesignWahl.ausEinstellungen) {
                DesignWahl.ausEinstellungen = false
                phase = "buch"
                buchOffen = true
                aufklappen.snapTo(1f)
                kapitel = Kapitel.EINSTELLUNGEN
            }
        }
        BackHandler(enabled = buchOffen) {
            if (kapitel != null) kapitel = null else schliessen()
        }
        // Zurück auf dem geschlossenen Buch: Outro, dann App beenden
        BackHandler(enabled = !buchOffen && phase == "buch") { phase = "outro" }

        when (phase) {
        "intro" -> Intro(onFertig = { phase = "buch" })
        "outro" -> Outro(onFertig = {
            phase = "buch"
            activity?.finish()
        })
        else -> Box(Modifier.fillMaxSize().background(if (design.dunkel) Color.Black else LederDunkel)) {
            // Innenseiten (liegen unter dem Deckel)
            if (aufklappen.value > 0f) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val p = aufklappen.value
                            val s = 0.92f + 0.08f * p
                            scaleX = s
                            scaleY = s
                            alpha = 0.3f + 0.7f * p
                        },
                ) {
                    AnimatedContent(
                        targetState = kapitel,
                        transitionSpec = {
                            val vor = targetState != null
                            (slideInHorizontally(tween(450)) { if (vor) it else -it / 3 } + fadeIn(tween(450))) togetherWith
                                (slideOutHorizontally(tween(450)) { if (vor) -it / 3 else it } + fadeOut(tween(350)))
                        },
                        label = "Seiten",
                    ) { aktuell ->
                        if (aktuell == null) {
                            Inhaltsverzeichnis(
                                onKapitel = { kapitel = it },
                                onSchliessen = { schliessen() },
                            )
                        } else {
                            val zurueck = { kapitel = null }
                            when (aktuell) {
                                Kapitel.REZEPTE -> RezepteKapitel(onZurueck = zurueck)
                                Kapitel.RECHNER -> RechnerKapitel(onZurueck = zurueck)
                                Kapitel.BILDER -> DruckKapitel(onZurueck = zurueck)
                                Kapitel.TEILEN -> TeilenKapitel(onZurueck = zurueck)
                                Kapitel.ABGLEICH -> AbgleichKapitel(onZurueck = zurueck)
                                Kapitel.EINSTELLUNGEN -> EinstellungenKapitel(onZurueck = zurueck)
                                Kapitel.UEBER -> KapitelSeite(aktuell, onZurueck = zurueck)
                            }
                        }
                    }
                }
            }

            // Deckel klappt an der linken Kante auf
            if (aufklappen.value < 1f) {
                Buchdeckel(
                    onOeffnen = { oeffnen() },
                    modifier = Modifier.graphicsLayer {
                        val winkel = -180f * aufklappen.value
                        transformOrigin = TransformOrigin(0f, 0.5f)
                        rotationY = winkel
                        cameraDistance = 14f * density
                        alpha = if (winkel < -88f) 0f else 1f
                    },
                )
            }
        }
        }
        }
      }
      }
    }
}
