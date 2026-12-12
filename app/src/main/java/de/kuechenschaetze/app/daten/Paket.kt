package de.kuechenschaetze.app.daten

import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

const val PAKET_ENDUNG = "kuchenschatz"

/** Ein Rezept mit Zutaten und Fotos (Dateiname → Inhalt), so wie es in einer .kuchenschatz-Datei steht. */
class PaketRezept(
    val rezept: Rezept,
    val zutaten: List<Zutat>,
    val bilder: Map<String, ByteArray> = emptyMap(),
)

class PaketFehler(meldung: String) : IOException(meldung)

/**
 * Das Dateiformat .kuchenschatz: eine ZIP-Datei mit
 *  - rezepte.json  (alle Rezepte und Zutaten)
 *  - bilder/<uid>/<datei>  (Fotos)
 */
object Paket {
    private const val FORMAT = "verlorene-kuechenschaetze"
    private const val VERSION = 1
    private const val MAX_BILD = 25L * 1024 * 1024
    private const val MAX_JSON = 20L * 1024 * 1024
    private val sichererName = Regex("""[A-Za-z0-9._-]{1,80}""")

    fun schreiben(out: OutputStream, pakete: List<PaketRezept>) {
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry("rezepte.json"))
            zip.write(jsonSchreiben(pakete).toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            pakete.forEach { p ->
                p.bilder.toSortedMap().forEach { (name, daten) ->
                    zip.putNextEntry(ZipEntry("bilder/${p.rezept.uid}/$name"))
                    zip.write(daten)
                    zip.closeEntry()
                }
            }
        }
    }

    fun lesen(input: InputStream): List<PaketRezept> {
        var json: String? = null
        val bilder = mutableMapOf<String, MutableMap<String, ByteArray>>()
        try {
            ZipInputStream(input).use { zip ->
                while (true) {
                    val eintrag = zip.nextEntry ?: break
                    if (eintrag.isDirectory) continue
                    val name = eintrag.name
                    when {
                        name == "rezepte.json" ->
                            json = begrenztLesen(zip, MAX_JSON).toString(Charsets.UTF_8)
                        name.startsWith("bilder/") -> {
                            val teile = name.split("/")
                            if (teile.size == 3 && sichererName.matches(teile[1]) && sichererName.matches(teile[2])) {
                                bilder.getOrPut(teile[1]) { mutableMapOf() }[teile[2]] = begrenztLesen(zip, MAX_BILD)
                            }
                        }
                    }
                }
            }
        } catch (e: PaketFehler) {
            throw e
        } catch (e: Exception) {
            throw PaketFehler("Die Datei ist keine gültige .$PAKET_ENDUNG-Datei.")
        }
        val text = json ?: throw PaketFehler("In der Datei stehen keine Rezepte.")
        return jsonLesen(text).map { p ->
            PaketRezept(p.rezept, p.zutaten, bilder[p.rezept.uid] ?: emptyMap())
        }
    }

    fun jsonSchreiben(pakete: List<PaketRezept>): String {
        val liste = JSONArray()
        pakete.forEach { p ->
            val r = p.rezept
            val zutaten = JSONArray()
            p.zutaten.sortedBy { it.position }.forEach { z ->
                zutaten.put(
                    JSONObject()
                        .put("menge", z.menge ?: JSONObject.NULL)
                        .put("einheit", z.einheit)
                        .put("name", z.name)
                        .put("ueberschrift", z.istUeberschrift),
                )
            }
            liste.put(
                JSONObject()
                    .put("uid", r.uid)
                    .put("titel", r.titel)
                    .put("kategorie", r.kategorie)
                    .put("herkunft", r.herkunft)
                    .put("portionen", r.portionen)
                    .put("zubereitung", r.zubereitung)
                    .put("notiz", r.notiz)
                    .put("temperatur", r.temperatur)
                    .put("garzeit", r.garzeit)
                    .put("original", r.istOriginal)
                    .put("erstellt", r.erstellt)
                    .put("geaendert", r.geaendert)
                    .put("zutaten", zutaten)
                    .put("bilder", JSONArray(p.bilder.keys.sorted())),
            )
        }
        return JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("rezepte", liste)
            .toString(2)
    }

    fun jsonLesen(text: String): List<PaketRezept> {
        val wurzel = try {
            JSONObject(text)
        } catch (e: Exception) {
            throw PaketFehler("Die Rezeptdaten sind beschädigt.")
        }
        if (wurzel.optString("format") != FORMAT) throw PaketFehler("Das ist keine Rezeptgold-Datei.")
        if (wurzel.optInt("version", 0) > VERSION) {
            throw PaketFehler("Die Datei stammt aus einer neueren Version der App. Bitte die App aktualisieren.")
        }
        val liste = wurzel.optJSONArray("rezepte") ?: JSONArray()
        return (0 until liste.length()).map { i ->
            val o = liste.getJSONObject(i)
            val uid = o.optString("uid").takeIf { sichererName.matches(it) }
                ?: throw PaketFehler("Ein Rezept in der Datei hat keine gültige Kennung.")
            val zl = o.optJSONArray("zutaten") ?: JSONArray()
            val zutaten = (0 until zl.length()).map { j ->
                val z = zl.getJSONObject(j)
                // "ueberschrift" fehlt in älteren Dateien → normale Zutat
                val ueberschrift = z.optBoolean("ueberschrift", false)
                Zutat(
                    position = j,
                    menge = if (ueberschrift || z.isNull("menge")) null else z.optDouble("menge").takeIf { it.isFinite() && it >= 0 },
                    einheit = if (ueberschrift) "" else z.optString("einheit"),
                    name = z.optString("name"),
                    istUeberschrift = ueberschrift,
                )
            }.filter { it.name.isNotBlank() }.mapIndexed { j, z -> z.copy(position = j) }
            PaketRezept(
                Rezept(
                    uid = uid,
                    titel = o.optString("titel").ifBlank { "Ohne Namen" },
                    kategorie = o.optString("kategorie"),
                    herkunft = o.optString("herkunft"),
                    portionen = o.optInt("portionen", 4).coerceIn(1, 99),
                    zubereitung = o.optString("zubereitung"),
                    notiz = o.optString("notiz"),
                    // fehlen in älteren Dateien → leer
                    temperatur = o.optString("temperatur"),
                    garzeit = o.optString("garzeit"),
                    istOriginal = o.optBoolean("original", true),
                    erstellt = o.optLong("erstellt", 0L),
                    geaendert = o.optLong("geaendert", 0L),
                ),
                zutaten,
            )
        }
    }

    private fun begrenztLesen(input: InputStream, max: Long): ByteArray {
        val puffer = ByteArrayOutputStream()
        val stueck = ByteArray(16 * 1024)
        var gesamt = 0L
        while (true) {
            val n = input.read(stueck)
            if (n < 0) break
            gesamt += n
            if (gesamt > max) throw PaketFehler("Die Datei enthält einen zu großen Eintrag.")
            puffer.write(stueck, 0, n)
        }
        return puffer.toByteArray()
    }
}

/** Inhaltlicher Fingerabdruck eines Rezepts (ohne interne Nummern und Zeitstempel). */
fun fingerabdruck(rezept: Rezept, zutaten: List<Zutat>): String = buildString {
    append(rezept.titel.trim()).append('\u0001')
    append(rezept.kategorie.trim()).append('\u0001')
    append(rezept.herkunft.trim()).append('\u0001')
    append(rezept.portionen).append('\u0001')
    append(rezept.zubereitung.trim()).append('\u0001')
    append(rezept.notiz.trim()).append('\u0001')
    append(rezept.istOriginal).append('\u0001')
    // Nur anhängen, wenn vorhanden: ältere Rezepte behalten ihren Fingerabdruck
    if (rezept.temperatur.isNotBlank() || rezept.garzeit.isNotBlank()) {
        append(rezept.temperatur.trim()).append('|').append(rezept.garzeit.trim()).append('\u0001')
    }
    zutaten.sortedBy { it.position }.forEach { z ->
        if (z.istUeberschrift) append("#")
        append(z.menge).append('|').append(z.einheit.trim()).append('|').append(z.name.trim()).append('\u0002')
    }
}

// ------------------------------------------------------------------ Import

enum class ImportStatus(val text: String) {
    NEU("Neu"),
    GLEICH("Schon vorhanden, identisch"),
    GEAENDERT("Vorhanden, aber anders"),
    TITEL_VORHANDEN("Ein Rezept mit gleichem Namen gibt es schon"),
}

enum class ImportWahl(val text: String) {
    UEBERNEHMEN("Übernehmen"),
    BEHALTEN("Meins behalten"),
    BEIDE("Beide behalten"),
}

class ImportEintrag(
    val paket: PaketRezept,
    val status: ImportStatus,
    /** Das passende Rezept auf diesem Gerät (gleiche Kennung oder gleicher Name). */
    val lokal: Rezept?,
    val vorschlag: ImportWahl,
)

/** Vergleicht importierte Rezepte mit dem Buch und schlägt pro Rezept vor, was passieren soll. */
fun importPlanen(lokal: List<RezeptMitZutaten>, neu: List<PaketRezept>): List<ImportEintrag> {
    val nachUid = lokal.associateBy { it.rezept.uid }
    val nachTitel = lokal.groupBy { it.rezept.titel.trim().lowercase() }
    return neu.map { p ->
        val gleicheUid = nachUid[p.rezept.uid]
        when {
            gleicheUid != null -> {
                val gleich = fingerabdruck(gleicheUid.rezept, gleicheUid.zutaten) == fingerabdruck(p.rezept, p.zutaten)
                if (gleich) {
                    ImportEintrag(p, ImportStatus.GLEICH, gleicheUid.rezept, ImportWahl.BEHALTEN)
                } else {
                    val neuer = p.rezept.geaendert > gleicheUid.rezept.geaendert
                    ImportEintrag(
                        p, ImportStatus.GEAENDERT, gleicheUid.rezept,
                        if (neuer) ImportWahl.UEBERNEHMEN else ImportWahl.BEHALTEN,
                    )
                }
            }
            else -> {
                val namensvetter = nachTitel[p.rezept.titel.trim().lowercase()]?.firstOrNull()
                if (namensvetter != null) {
                    ImportEintrag(p, ImportStatus.TITEL_VORHANDEN, namensvetter.rezept, ImportWahl.BEIDE)
                } else {
                    ImportEintrag(p, ImportStatus.NEU, null, ImportWahl.UEBERNEHMEN)
                }
            }
        }
    }
}
