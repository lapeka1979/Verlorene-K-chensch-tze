package de.kuechenschaetze.app.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

@Composable
fun KuechenschaetzeApp() {
    var buchOffen by rememberSaveable { mutableStateOf(false) }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Gold,
            background = LederDunkel,
            surface = Leder,
        )
    ) {
        Crossfade(
            targetState = buchOffen,
            animationSpec = tween(durationMillis = 900),
            label = "Buch",
        ) { offen ->
            if (offen) {
                ErsteSeite(onSchliessen = { buchOffen = false })
            } else {
                Buchdeckel(onOeffnen = { buchOffen = true })
            }
        }
    }
}
