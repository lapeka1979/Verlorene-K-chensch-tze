package de.kuechenschaetze.app.daten

import kotlin.math.max
import kotlin.math.min

/**
 * Lernende Korrekturen für die Texterkennung: Verbessert man im Editor ein falsch gelesenes Wort
 * („Mehi“ → „Mehl“), merkt sich die App das und verbessert es beim nächsten Foto selbst.
 * Reines Kotlin, damit es auf dem PC testbar ist; gespeichert wird in [KorrekturSpeicher].
 */

private val wortMuster = Regex("\\p{L}+")

/**
 * Vergleicht den erkannten Text mit dem verbesserten und liefert einzelne Wortkorrekturen.
 * Nur kleine Tippfehler-Änderungen zählen (ähnliche Wörter), keine echten Umformulierungen.
 */
fun korrekturenFinden(vorher: String, nachher: String): List<Pair<String, String>> {
    val a = wortMuster.findAll(vorher).map { it.value }.toList()
    val b = wortMuster.findAll(nachher).map { it.value }.toList()
    if (a.isEmpty() || b.isEmpty() || a.size.toLong() * b.size > 400_000) return emptyList()

    // Längste gemeinsame Teilfolge der Wörter
    val lcs = Array(a.size + 1) { IntArray(b.size + 1) }
    for (i in a.indices.reversed()) for (j in b.indices.reversed()) {
        lcs[i][j] = if (a[i] == b[j]) lcs[i + 1][j + 1] + 1 else max(lcs[i + 1][j], lcs[i][j + 1])
    }
    val ergebnis = mutableListOf<Pair<String, String>>()
    var i = 0
    var j = 0
    val weg = mutableListOf<String>()
    val neu = mutableListOf<String>()
    fun abschnittPruefen() {
        // Gleich viele Wörter ersetzt: paarweise vergleichen („Mehi Eler“ → „Mehl Eier“)
        if (weg.size == neu.size) {
            weg.zip(neu).filter { (f, r) -> passtAlsKorrektur(f, r) }.forEach { ergebnis += it }
        }
        weg.clear()
        neu.clear()
    }
    while (i < a.size || j < b.size) {
        when {
            i < a.size && j < b.size && a[i] == b[j] -> {
                abschnittPruefen()
                i++
                j++
            }
            j < b.size && (i == a.size || lcs[i][j + 1] >= lcs[i + 1][j]) -> neu += b[j++]
            else -> weg += a[i++]
        }
    }
    abschnittPruefen()
    return ergebnis.distinct()
}

private fun passtAlsKorrektur(falsch: String, richtig: String): Boolean {
    if (falsch.length < 3 || richtig.length < 3) return false
    if (falsch.equals(richtig, ignoreCase = true)) return false
    val abstand = editierAbstand(falsch.lowercase(), richtig.lowercase())
    return abstand <= max(1, min(falsch.length, richtig.length) / 3)
}

internal fun editierAbstand(a: String, b: String): Int {
    var vorher = IntArray(b.length + 1) { it }
    for (i in 1..a.length) {
        val jetzt = IntArray(b.length + 1)
        jetzt[0] = i
        for (j in 1..b.length) {
            val kosten = if (a[i - 1] == b[j - 1]) 0 else 1
            jetzt[j] = minOf(vorher[j] + 1, jetzt[j - 1] + 1, vorher[j - 1] + kosten)
        }
        vorher = jetzt
    }
    return vorher[b.length]
}

/** Wendet gelernte Korrekturen auf einen erkannten Text an (nur ganze Wörter, genaue Schreibweise). */
fun korrekturenAnwenden(text: String, gelernt: Map<String, String>): String {
    if (gelernt.isEmpty()) return text
    return wortMuster.replace(text) { gelernt[it.value] ?: it.value }
}
