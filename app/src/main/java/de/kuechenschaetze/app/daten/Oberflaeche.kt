package de.kuechenschaetze.app.daten

/*
 * Kleine Hilfen für die modernen Oberflächen, ohne Android-Abhängigkeiten (dadurch testbar).
 */

private val minutenMuster = Regex("""(?iu)(\d+(?:[,.]\d+)?)\s*(?:-\s*\d+\s*)?(min\b|min\.|minute|minuten|dakika|dk\b)""")
private val stundenMuster = Regex("""(?iu)(\d+(?:[,.]\d+)?)\s*(std\b|std\.|stunde|stunden|saat)""")

/** Findet eine Zeitangabe in einem Zubereitungsschritt („15 Min. backen“ → 15). */
fun minutenImText(text: String): Int? {
    stundenMuster.find(text)?.let { m ->
        val h = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return@let
        return (h * 60).toInt().takeIf { it > 0 }
    }
    val m = minutenMuster.find(text) ?: return null
    val zahl = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
    return zahl.toInt().takeIf { it in 1..600 }
}

/** Zubereitungstext in einzelne Schritte zerlegen (eine Zeile = ein Schritt, Nummern am Anfang entfernen). */
fun schritteAus(zubereitung: String): List<String> =
    zubereitung.lines()
        .map { it.trim().replace(Regex("""^\d+\s*[.)]\s*"""), "").trim() }
        .filter { it.isNotEmpty() }

/** Initialen für Personenbilder: „Oma Ayşe“ → „A“, „Tante Emine“ → „E“, „Nanouq“ → „N“. */
fun initiale(name: String): String {
    val anreden = setOf("oma", "opa", "tante", "onkel", "mama", "papa", "anne", "baba", "teyze", "amca", "nine", "dede", "von")
    val woerter = name.trim().split(Regex("""\s+""")).filter { it.isNotEmpty() }
    val wort = woerter.firstOrNull { it.lowercase() !in anreden } ?: woerter.firstOrNull() ?: return "?"
    return wort.take(1).uppercase()
}

/** Wie gut passt ein Rezept zu den Zutaten, die man da hat? */
data class Treffer(val rezept: RezeptMitZutaten, val passend: Int, val gesamt: Int)

private fun normal(text: String) = text.lowercase().trim()

/**
 * Sucht Rezepte nach Name und Zutaten. [zutaten] = Zutaten, die man da hat.
 * Rezepte mit den meisten passenden Zutaten stehen oben.
 */
fun rezepteSuchen(alle: List<RezeptMitZutaten>, text: String, zutaten: List<String>): List<Treffer> {
    val begriff = normal(text)
    val vorhanden = zutaten.map { normal(it) }.filter { it.isNotEmpty() }
    return alle.mapNotNull { rz ->
        val echte = rz.zutaten.filter { !it.istUeberschrift }
        val passend = echte.count { z -> vorhanden.any { v -> normal(z.name).contains(v) } }
        val textPasst = begriff.isEmpty() ||
            listOf(rz.rezept.titel, rz.rezept.kategorie, rz.rezept.herkunft).any { normal(it).contains(begriff) } ||
            echte.any { normal(it.name).contains(begriff) }
        when {
            !textPasst -> null
            vorhanden.isNotEmpty() && passend == 0 -> null
            else -> Treffer(rz, passend, echte.size)
        }
    }.sortedWith(
        compareByDescending<Treffer> { it.passend }
            .thenBy { it.gesamt - it.passend }
            .thenBy { it.rezept.rezept.titel.lowercase() },
    )
}

/** Häufigste Zutaten über alle Rezepte (für „Ich habe da …“). */
fun haeufigeZutaten(alle: List<RezeptMitZutaten>, anzahl: Int = 8): List<String> =
    alle.flatMap { rz -> rz.zutaten.filter { !it.istUeberschrift }.map { it.name.trim() } }
        .filter { it.isNotEmpty() && it.length <= 18 }
        .map { it.split(",").first().trim() }
        .groupingBy { it.lowercase() }
        .eachCount()
        .entries
        .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
        .take(anzahl)
        .map { e -> e.key.replaceFirstChar { it.uppercase() } }
