package de.kuechenschaetze.app.daten

import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor

private val zeichenBrueche = mapOf(
    '½' to 0.5, '¼' to 0.25, '¾' to 0.75,
    '⅓' to 1.0 / 3, '⅔' to 2.0 / 3, '⅛' to 0.125,
)

/**
 * Liest eine Mengenangabe wie "2", "1,5", "1/2", "1 1/2" oder "1½".
 * Leere Eingabe und Unverständliches ergeben null.
 */
fun mengeLesen(text: String): Double? {
    val t = text.trim().replace(',', '.')
    if (t.isEmpty()) return null
    t.toDoubleOrNull()?.let { return it.takeIf { z -> z.isFinite() && z >= 0 } }

    zeichenBrueche[t.last()]?.let { bruch ->
        val vorne = t.dropLast(1).trim()
        if (vorne.isEmpty()) return bruch
        val ganz = vorne.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 } ?: return null
        return ganz + bruch
    }

    val teile = t.split(" ").filter { it.isNotEmpty() }
    val bruchTeile = teile.last().split("/")
    if (bruchTeile.size != 2) return null
    val zaehler = bruchTeile[0].toDoubleOrNull() ?: return null
    val nenner = bruchTeile[1].toDoubleOrNull() ?: return null
    if (nenner <= 0.0 || zaehler < 0.0) return null
    val ganz = when (teile.size) {
        1 -> 0.0
        2 -> teile[0].toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 } ?: return null
        else -> return null
    }
    return ganz + zaehler / nenner
}

/** Schreibt eine Menge schön: 2 → "2", 1.5 → "1½", 0.25 → "¼", 1.2 → "1,2". */
fun mengeSchreiben(menge: Double): String {
    val ganz = floor(menge).toLong()
    val rest = menge - ganz
    if (rest < 0.005) return ganz.toString()
    if (rest > 0.995) return (ganz + 1).toString()
    val bruch = listOf(
        0.5 to "½", 0.25 to "¼", 0.75 to "¾",
        1.0 / 3 to "⅓", 2.0 / 3 to "⅔", 0.125 to "⅛",
    ).firstOrNull { abs(it.first - rest) < 0.005 }?.second
    if (bruch != null) return if (ganz == 0L) bruch else "$ganz$bruch"
    return String.format(Locale.GERMANY, "%.2f", menge).trimEnd('0').trimEnd(',')
}
