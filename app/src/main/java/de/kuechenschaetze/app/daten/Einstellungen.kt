package de.kuechenschaetze.app.daten

import android.content.Context
import org.json.JSONObject

/** Kleine Einstellungen, nur auf dem Gerät gespeichert. */
class Einstellungen(context: Context) {
    private val allgemein = context.applicationContext.getSharedPreferences("einstellungen", Context.MODE_PRIVATE)

    // Zugangsdaten liegen getrennt und sind von Sicherungen ausgenommen (siehe res/xml).
    private val zugang = context.applicationContext.getSharedPreferences("zugang", Context.MODE_PRIVATE)

    var eierModus: EierModus
        get() = enumOder(allgemein.getString("eier", null), EierModus.KAUFMAENNISCH)
        set(wert) = allgemein.edit().putString("eier", wert.name).apply()

    var sortierung: Sortierung
        get() = enumOder(allgemein.getString("sortierung", null), Sortierung.REZEPT)
        set(wert) = allgemein.edit().putString("sortierung", wert.name).apply()

    /** Gewähltes Aussehen des Buches (Kennung aus ui/Design.kt). */
    var design: String?
        get() = allgemein.getString("design", null)
        set(wert) = allgemein.edit().putString("design", wert).apply()

    /** Schriftgröße als Faktor (1 = normal). */
    var schriftgroesse: Float
        get() = allgemein.getFloat("schriftgroesse", 1f)
        set(wert) = allgemein.edit().putFloat("schriftgroesse", wert).apply()

    /** Zuletzt geöffnete Rezepte (IDs, neuestes zuerst). */
    var zuletzt: List<Long>
        get() = allgemein.getString("zuletzt", null).orEmpty().split(",").mapNotNull { it.trim().toLongOrNull() }
        set(wert) = allgemein.edit().putString("zuletzt", wert.take(20).joinToString(",")).apply()

    fun gesehen(id: Long) {
        zuletzt = listOf(id) + zuletzt.filter { it != id }
    }

    /** Einmalig: die neue Oberfläche als Standard setzen (ältere Wahl bleibt in den Einstellungen wählbar). */
    var oberflaecheEingefuehrt: Boolean
        get() = allgemein.getBoolean("oberflaeche_eingefuehrt", false)
        set(wert) = allgemein.edit().putBoolean("oberflaeche_eingefuehrt", wert).apply()

    var fritzAdresse: String
        get() = zugang.getString("adresse", null) ?: "fritz.box"
        set(wert) = zugang.edit().putString("adresse", wert).apply()

    var fritzBenutzer: String
        get() = zugang.getString("benutzer", null) ?: ""
        set(wert) = zugang.edit().putString("benutzer", wert).apply()

    var fritzPasswort: String
        get() = zugang.getString("passwort", null) ?: ""
        set(wert) = zugang.edit().putString("passwort", wert).apply()

    var fritzOrdner: String
        get() = zugang.getString("ordner", null) ?: "Rezeptgold"
        set(wert) = zugang.edit().putString("ordner", wert).apply()

    /** Stand beim letzten Abgleich: uid → Änderungszeitpunkt. */
    var abgleichStand: Map<String, Long>
        get() {
            val text = allgemein.getString("abgleich_stand", null) ?: return emptyMap()
            return runCatching {
                val o = JSONObject(text)
                o.keys().asSequence().associateWith { o.getLong(it) }
            }.getOrDefault(emptyMap())
        }
        set(wert) = allgemein.edit().putString("abgleich_stand", JSONObject(wert).toString()).apply()

    var letzterAbgleich: Long
        get() = allgemein.getLong("letzter_abgleich", 0L)
        set(wert) = allgemein.edit().putLong("letzter_abgleich", wert).apply()

    private inline fun <reified T : Enum<T>> enumOder(name: String?, standard: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: standard
}
