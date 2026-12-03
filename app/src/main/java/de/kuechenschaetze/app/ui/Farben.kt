package de.kuechenschaetze.app.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val Gold = Color(0xFFD4AF37)
val GoldHell = Color(0xFFF7E7A1)
val GoldMatt = Color(0xFFB8913A)
val GoldDunkel = Color(0xFF7E5E1C)
val LederHell = Color(0xFF6E3A21)
val Leder = Color(0xFF4A2414)
val LederDunkel = Color(0xFF1E0D06)
val PergamentHell = Color(0xFFF7EDD3)
val Pergament = Color(0xFFE9D6A8)
val PergamentRand = Color(0xFFC9A66B)
val Tinte = Color(0xFF3B2414)
val TinteHell = Color(0xFF6B4A2E)
val Siegelrot = Color(0xFF8A2323)
val Kerzenschein = Color(0xFFFFB35C)

/** Metallisch glänzender Goldverlauf. */
fun goldPinsel(start: Offset = Offset.Zero, ende: Offset = Offset.Infinite): Brush =
    Brush.linearGradient(
        colors = listOf(GoldDunkel, Gold, GoldHell, Gold, GoldDunkel),
        start = start,
        end = ende,
    )
