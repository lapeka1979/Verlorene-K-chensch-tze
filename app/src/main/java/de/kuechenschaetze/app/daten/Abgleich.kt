package de.kuechenschaetze.app.daten

/** Kurzbeschreibung eines Rezepts für den Abgleich. */
data class Stand(val uid: String, val titel: String, val geaendert: Long, val abdruck: String)

enum class AbgleichAktion(val text: String) {
    HOCHLADEN("Vom Handy zur FRITZ!Box"),
    HERUNTERLADEN("Von der FRITZ!Box aufs Handy"),
    LOKAL_LOESCHEN("Auf dem Handy löschen (woanders gelöscht)"),
    FERN_LOESCHEN("Auf der FRITZ!Box löschen (hier gelöscht)"),
    KONFLIKT("Auf beiden Seiten geändert"),
}

data class AbgleichSchritt(val uid: String, val titel: String, val aktion: AbgleichAktion)

/**
 * Plant einen Abgleich zwischen Handy ([lokal]) und FRITZ!Box ([fern]).
 * [bekannt] ist der Stand nach dem letzten Abgleich (uid → Änderungszeit).
 * Ein leerer Plan bedeutet: beide Seiten sind gleich (grün).
 */
fun abgleichPlanen(lokal: List<Stand>, fern: List<Stand>, bekannt: Map<String, Long>): List<AbgleichSchritt> {
    val l = lokal.associateBy { it.uid }
    val f = fern.associateBy { it.uid }
    val schritte = mutableListOf<AbgleichSchritt>()
    (l.keys + f.keys).sorted().forEach { uid ->
        val hier = l[uid]
        val dort = f[uid]
        val alt = bekannt[uid]
        val titel = (hier ?: dort)!!.titel
        when {
            hier != null && dort != null -> {
                if (hier.abdruck == dort.abdruck) return@forEach
                val hierGeaendert = alt == null || hier.geaendert != alt
                val dortGeaendert = alt == null || dort.geaendert != alt
                val aktion = when {
                    hierGeaendert && !dortGeaendert -> AbgleichAktion.HOCHLADEN
                    dortGeaendert && !hierGeaendert -> AbgleichAktion.HERUNTERLADEN
                    else -> AbgleichAktion.KONFLIKT
                }
                schritte += AbgleichSchritt(uid, titel, aktion)
            }
            hier != null -> schritte += AbgleichSchritt(
                uid, titel,
                if (alt != null && hier.geaendert == alt) AbgleichAktion.LOKAL_LOESCHEN else AbgleichAktion.HOCHLADEN,
            )
            dort != null -> schritte += AbgleichSchritt(
                uid, titel,
                if (alt != null && dort.geaendert == alt) AbgleichAktion.FERN_LOESCHEN else AbgleichAktion.HERUNTERLADEN,
            )
        }
    }
    return schritte
}
