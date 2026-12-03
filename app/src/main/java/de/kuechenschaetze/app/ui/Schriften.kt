package de.kuechenschaetze.app.ui

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import de.kuechenschaetze.app.R

// Alle Schriften liegen in der App (keine Downloads, offline). Lizenz: SIL Open Font License.

/** Verzierte Titelschrift (Cinzel Decorative). */
val TitelSchrift = FontFamily(
    Font(R.font.cinzel_decorative, FontWeight.Normal),
    Font(R.font.cinzel_decorative_bold, FontWeight.Bold),
)

/** Römische Kapitälchen für Kapitel und Knöpfe (Cinzel). */
val KapitelSchrift = FontFamily(Font(R.font.cinzel, FontWeight.Normal))

/** Klassische Buchschrift für Fließtext (EB Garamond). */
val BuchSchrift = FontFamily(
    Font(R.font.eb_garamond, FontWeight.Normal, FontStyle.Normal),
    Font(R.font.eb_garamond_italic, FontWeight.Normal, FontStyle.Italic),
)
