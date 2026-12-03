package de.kuechenschaetze.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Erste Pergamentseite nach dem Öffnen.
 * Platzhalter: Rezepte, Rechner usw. folgen in späteren Phasen.
 */
@Composable
fun ErsteSeite(onSchliessen: () -> Unit) {
    BackHandler(onBack = onSchliessen)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LederDunkel)
            .systemBarsPadding()
            .padding(12.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.radialGradient(listOf(PergamentHell, Pergament, PergamentRand)))
                .border(1.dp, GoldMatt)
                .padding(horizontal = 28.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "Inhalt",
                color = Tinte,
                fontFamily = FontFamily.Serif,
                fontSize = 32.sp,
            )
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(
                modifier = Modifier.fillMaxWidth(0.5f),
                color = Tinte.copy(alpha = 0.4f),
            )
            Spacer(Modifier.height(28.dp))
            Text(
                text = "Dieses Buch ist noch leer.\n\n" +
                    "Hier entstehen nach und nach deine Rezepte, " +
                    "der Zutatenrechner und die Bilder.",
                color = Tinte,
                fontFamily = FontFamily.Serif,
                fontStyle = FontStyle.Italic,
                fontSize = 18.sp,
                lineHeight = 26.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(40.dp))
            TextButton(onClick = onSchliessen) {
                Text(
                    text = "Buch schließen",
                    color = Tinte,
                    fontFamily = FontFamily.Serif,
                    fontSize = 16.sp,
                )
            }
        }
    }
}
