package de.kuechenschaetze.app.ui

import androidx.compose.ui.text.font.FontFamily

// Alle Schriften liegen in der App (keine Downloads, offline). Lizenz: SIL Open Font License.
// Welche Schrift genutzt wird, legt das gewählte Design fest (siehe Design.kt).

/** Titelschrift (im Lederbuch: Cinzel Decorative). */
val TitelSchrift: FontFamily get() = design.titelSchrift

/** Schrift für Kapitel und Knöpfe (im Lederbuch: Cinzel). */
val KapitelSchrift: FontFamily get() = design.kapitelSchrift

/** Schrift für Fließtext (im Lederbuch: EB Garamond). */
val BuchSchrift: FontFamily get() = design.buchSchrift
