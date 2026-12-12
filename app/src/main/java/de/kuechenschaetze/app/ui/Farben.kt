package de.kuechenschaetze.app.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Die Farben kommen aus dem gewählten Design (siehe Design.kt).
val Gold: Color get() = design.gold
val GoldHell: Color get() = design.goldHell
val GoldMatt: Color get() = design.goldMatt
val GoldDunkel: Color get() = design.goldDunkel
val LederHell: Color get() = design.lederHell
val Leder: Color get() = design.leder
val LederDunkel: Color get() = design.lederDunkel
val PergamentHell: Color get() = design.pergamentHell
val Pergament: Color get() = design.pergament
val PergamentRand: Color get() = design.pergamentRand
val Tinte: Color get() = design.tinte
val TinteHell: Color get() = design.tinteHell
val Siegelrot: Color get() = design.siegelrot
val Kerzenschein: Color get() = design.kerzenschein

/** Prägeschatten mit gewünschter Stärke (in hellen Designs unsichtbar). */
fun praegeschatten(alpha: Float): Color = design.schatten.copy(alpha = design.schatten.alpha * alpha)

/** Metallisch glänzender Verlauf in der Schmuckfarbe des Designs. */
fun goldPinsel(start: Offset = Offset.Zero, ende: Offset = Offset.Infinite, d: Design = design): Brush =
    if (d.glanz) {
        Brush.linearGradient(
            colors = listOf(d.goldDunkel, d.gold, d.goldHell, d.gold, d.goldDunkel),
            start = start,
            end = ende,
        )
    } else {
        Brush.linearGradient(listOf(d.gold, d.gold), start, ende)
    }
