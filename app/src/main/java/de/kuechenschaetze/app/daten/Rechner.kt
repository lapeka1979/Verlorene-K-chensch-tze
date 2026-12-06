package de.kuechenschaetze.app.daten

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToLong

/** Wie Eier beim Umrechnen gerundet werden. */
enum class EierModus(val text: String) {
    KAUFMAENNISCH("Normal runden"),
    AUFRUNDEN("Aufrunden"),
    ABRUNDEN("Abrunden"),
    GENAU("Nicht runden"),
}

/** Reihenfolge der Zutaten im Rechner. */
enum class Sortierung(val text: String) {
    REZEPT("Wie im Rezept"),
    ALPHABETISCH("Alphabetisch"),
    MENGE("Größte Menge zuerst"),
}

data class Umgerechnet(
    val zutat: Zutat,
    val menge: Double?,
    val einheit: String,
    /** true, wenn die Menge wegen der Eier-Rundung vom genauen Wert abweicht. */
    val gerundet: Boolean = false,
    val genau: Double? = null,
)

private val eiWoerter = Regex("""(?iu)(^|[^\p{L}])(ei|eier|eigelb|eigelbe|eiweiß|eiweiss|eiklar|yumurta)([^\p{L}]|$)""")
private val stueckEinheiten = setOf("", "stück", "stk", "stk.", "st", "st.", "adet")

/** Ist die Zutat ein Ei (oder Eigelb/Eiweiß) und wird in Stück gezählt? */
fun istEi(zutat: Zutat): Boolean =
    !zutat.istUeberschrift && eiWoerter.containsMatchIn(zutat.name.trim()) && zutat.einheit.trim().lowercase() in stueckEinheiten

/** Faktor, um ein Rezept von [vorher] auf [nachher] Personen umzurechnen. */
fun faktorPersonen(vorher: Int, nachher: Int): Double =
    if (vorher <= 0 || nachher <= 0) 1.0 else nachher.toDouble() / vorher

/** Faktor, wenn von einer Zutat nur [vorhanden] statt [imRezept] da ist. */
fun faktorZutat(imRezept: Double, vorhanden: Double): Double =
    if (imRezept <= 0.0 || vorhanden <= 0.0) 1.0 else vorhanden / imRezept

fun umrechnen(
    zutaten: List<Zutat>,
    faktor: Double,
    eier: EierModus,
    sortierung: Sortierung,
): List<Umgerechnet> {
    val liste = zutaten.sortedBy { it.position }.map { z ->
        val roh = if (z.istUeberschrift) null else z.menge?.let { it * faktor }
        when {
            roh == null -> Umgerechnet(z, null, z.einheit)
            istEi(z) && eier != EierModus.GENAU -> {
                val r = when (eier) {
                    EierModus.AUFRUNDEN -> ceil(roh - 1e-9)
                    EierModus.ABRUNDEN -> floor(roh + 1e-9)
                    else -> floor(roh + 0.5)
                }.coerceAtLeast(1.0)
                Umgerechnet(z, r, z.einheit, gerundet = abs(r - roh) > 1e-6, genau = roh)
            }
            else -> {
                val (m, e) = einheitAnpassen(roh, z.einheit)
                Umgerechnet(z, glaetten(m, e), e)
            }
        }
    }
    if (sortierung == Sortierung.REZEPT) return liste
    // Sortiert wird innerhalb jedes Abschnitts; Zwischenüberschriften bleiben an ihrem Platz.
    val ergebnis = ArrayList<Umgerechnet>(liste.size)
    var abschnitt = ArrayList<Umgerechnet>()
    fun abschnittFertig() {
        ergebnis += when (sortierung) {
            Sortierung.ALPHABETISCH -> abschnitt.sortedBy { it.zutat.name.lowercase() }
            else -> abschnitt.sortedWith(
                compareBy<Umgerechnet> { it.menge == null }.thenByDescending { grundmenge(it.menge, it.einheit) },
            )
        }
        abschnitt = ArrayList()
    }
    liste.forEach { u ->
        if (u.zutat.istUeberschrift) {
            abschnittFertig()
            ergebnis += u
        } else {
            abschnitt += u
        }
    }
    abschnittFertig()
    return ergebnis
}

/** 1500 g → 1,5 kg, 0,25 l → 250 ml usw. Andere Einheiten bleiben unverändert. */
fun einheitAnpassen(menge: Double, einheit: String): Pair<Double, String> =
    when (einheit.trim().lowercase()) {
        "g" -> if (menge >= 1000) menge / 1000 to "kg" else menge to einheit
        "kg" -> if (menge < 1) menge * 1000 to "g" else menge to einheit
        "ml" -> if (menge >= 1000) menge / 1000 to "l" else menge to einheit
        "l" -> if (menge < 1) menge * 1000 to "ml" else menge to einheit
        else -> menge to einheit
    }

/** Krumme Gramm- und Milliliterwerte auf ganze Zahlen runden (333,33 g → 333 g). */
private fun glaetten(menge: Double, einheit: String): Double =
    if (einheit.trim().lowercase() in setOf("g", "ml") && menge >= 10) menge.roundToLong().toDouble() else menge

private fun grundmenge(menge: Double?, einheit: String): Double {
    val m = menge ?: return 0.0
    return when (einheit.trim().lowercase()) {
        "kg", "l" -> m * 1000
        else -> m
    }
}
