package de.kuechenschaetze.app.daten

/**
 * Wertet erkannten oder eingefügten Rezepttext aus (Foto einer Rezeptseite,
 * Videobeschreibung, Webseite …). Reines Kotlin ohne Android, damit es auf dem PC testbar ist.
 *
 * Das Ergebnis ist nur ein Vorschlag: Es landet im Rezept-Editor und wird dort geprüft.
 */

/** Eine erkannte Zutatenzeile. Die Menge bleibt Text, damit der Editor sie anzeigen und prüfen kann. */
data class ErkannteZutat(
    val menge: String = "",
    val einheit: String = "",
    val name: String,
    val ueberschrift: Boolean = false,
)

data class RezeptEntwurf(
    val titel: String = "",
    val portionen: Int? = null,
    val zutaten: List<ErkannteZutat> = emptyList(),
    val zubereitung: String = "",
    val notiz: String = "",
)

private enum class Teil { ANFANG, ZUTATEN, ZUBEREITUNG, NOTIZ }

private val zutatenKopf = Regex(
    "^(zutaten|zutatenliste|einkaufsliste|ingredients?|malzemeler)\\b.*",
    RegexOption.IGNORE_CASE,
)
private val zubereitungKopf = Regex(
    "^(zubereitung|so geht'?s|so wird'?s gemacht|anleitung|arbeitsschritte|schritte|vorgehen|" +
        "instructions?|directions?|method|preparation|yapılışı|hazırlanışı)\\b.*",
    RegexOption.IGNORE_CASE,
)
private val notizKopf = Regex("^(tipps?|notiz|hinweis|anmerkung|info|note)\\b.*", RegexOption.IGNORE_CASE)

private val portionenMuster = Regex(
    "(?:für\\s+)?(\\d{1,2})(?:\\s*[-–]\\s*\\d{1,2})?\\s*(personen|person|portionen|portion|pers\\.?|servings|kişilik)",
    RegexOption.IGNORE_CASE,
)

/** Aufzählungszeichen und Kästchen am Zeilenanfang (auch, was die Texterkennung daraus macht). */
private val aufzaehlung = Regex("^([•·▪▫◦●○■□▢☐☑✓✔\\-–—*+>]|o\\s)\\s*")
private val schrittNummer = Regex("^(?:schritt\\s*)?(\\d{1,2})\\s*[.):]\\s*", RegexOption.IGNORE_CASE)

/** Zahl am Anfang: 2 · 1,5 · 1/2 · 1 1/2 · ½ · 1½ · 2-3 (Spanne). */
private const val ZAHL = "(?:\\d+\\s+\\d+/\\d+|\\d+/\\d+|\\d*[½¼¾⅓⅔⅛]|\\d+(?:[.,]\\d+)?)"
private val mengeVorne = Regex("^(?:ca\\.?\\s*|etwa\\s+|circa\\s+)?($ZAHL)(?:\\s*[-–]\\s*($ZAHL))?\\s*")
private val mengeHinten = Regex("[\\s:,(–-]+(?:ca\\.?\\s*)?($ZAHL)\\s*([\\p{L}.]{1,12})?\\)?$")

/** Bekannte Einheiten (klein geschrieben, ohne Punkt) → so werden sie eingetragen. */
private val einheiten: Map<String, String> = buildMap {
    fun alle(schreibweise: String, vararg formen: String) = formen.forEach { put(it, schreibweise) }
    alle("g", "g", "gr", "gramm", "gram")
    alle("kg", "kg", "kilo", "kilogramm")
    alle("mg", "mg")
    alle("ml", "ml", "milliliter")
    alle("cl", "cl")
    alle("dl", "dl")
    alle("l", "l", "liter", "ltr", "lt")
    alle("EL", "el", "essl", "esslöffel", "eßl", "eßlöffel", "tbsp", "tbs", "tablespoon", "tablespoons")
    alle("TL", "tl", "teel", "teelöffel", "tsp", "teaspoon", "teaspoons")
    alle("Msp.", "msp", "messerspitze", "messerspitzen")
    alle("Prise", "prise", "prisen")
    alle("Pck.", "pck", "pk", "pkt", "päckchen", "packung", "packungen", "päck", "pack")
    alle("Becher", "becher")
    alle("Dose", "dose", "dosen")
    alle("Tasse", "tasse", "tassen", "cup", "cups")
    alle("Glas", "glas", "gläser")
    alle("Bund", "bund", "bd")
    alle("Stück", "stück", "stk", "st")
    alle("Scheibe", "scheibe", "scheiben")
    alle("Zehe", "zehe", "zehen")
    alle("Würfel", "würfel")
    alle("Handvoll", "handvoll")
    alle("Spritzer", "spritzer")
    alle("Schuss", "schuss")
    alle("Tropfen", "tropfen")
    alle("Blatt", "blatt", "blätter")
    alle("Zweig", "zweig", "zweige")
    alle("Stange", "stange", "stangen")
    alle("Knolle", "knolle", "knollen")
    alle("Kopf", "kopf")
    alle("Tafel", "tafel", "tafeln")
    alle("Flasche", "flasche", "flaschen")
    alle("Liter", "liter")
    alle("oz", "oz")
    alle("lb", "lb", "lbs")
}

/** Einheiten aus zwei Wörtern (z. B. türkische Küchenmaße). */
private val einheitenMehrteilig = listOf(
    "su bardağı", "çay bardağı", "yemek kaşığı", "tatlı kaşığı", "çay kaşığı", "kahve fincanı",
    "gestrichener el", "gestrichener tl", "gehäufter el", "gehäufter tl",
)

/** Zerlegt eine Zutatenzeile wie „250 g Mehl“, „1/2 TL Salz“, „Mehl: 250g“ oder „Salz und Pfeffer“. */
fun zutatZerlegen(zeile: String): ErkannteZutat {
    val text = zeile.replace(aufzaehlung, "").trim().replace(Regex("\\s+"), " ")
    if (text.isEmpty()) return ErkannteZutat(name = "")

    // Menge vorne: „250 g Mehl“, „250g Mehl“, „2-3 Zwiebeln“
    mengeVorne.find(text)?.let { treffer ->
        val von = treffer.groupValues[1]
        val bis = treffer.groupValues[2]
        var rest = text.substring(treffer.range.last + 1).trim()
        val (einheit, ohneEinheit) = einheitAbtrennen(rest)
        rest = ohneEinheit
        // Ohne Einheit gilt nur eine allein stehende Zahl als Menge („2 Eier“, nicht „7up“).
        if (einheit.isEmpty() && treffer.value.last() != ' ' && rest.isNotEmpty() && rest.first().isLetter()) {
            return@let
        }
        var name = rest.trimStart(' ', '.', ',', ':', '-', '–').trim()
        if (bis.isNotEmpty()) name = "$name (${von.trim()}–${bis.trim()})".trim()
        return ErkannteZutat(mengeTidy(von), einheit, name)
    }

    // Menge hinten: „Mehl: 250 g“, „Zucker – 100g“, „Eier 3“
    mengeHinten.find(text)?.let { treffer ->
        val name = text.substring(0, treffer.range.first).trim().trimEnd(':', ',', '-', '–').trim()
        val einheitText = treffer.groupValues[2]
        val einheit = if (einheitText.isEmpty()) "" else einheiten[einheitSchluessel(einheitText)] ?: return@let
        if (name.isEmpty() || name.split(' ').size > 4) return@let
        return ErkannteZutat(mengeTidy(treffer.groupValues[1]), einheit, name)
    }

    return ErkannteZutat(name = text)
}

private fun einheitSchluessel(wort: String) = wort.lowercase().trimEnd('.')

/** Trennt eine bekannte Einheit vom Anfang ab. Gibt (Einheit, Rest) zurück. */
private fun einheitAbtrennen(text: String): Pair<String, String> {
    val klein = text.lowercase()
    einheitenMehrteilig.firstOrNull { klein.startsWith("$it ") || klein == it }?.let { e ->
        val original = text.substring(0, e.length)
        return original to text.substring(e.length).trim()
    }
    val wort = text.takeWhile { !it.isWhitespace() }
    // „g.“ / „EL.“ / „Pck.Vanillezucker“
    val kern = wort.substringBefore('.').ifEmpty { wort }
    val einheit = einheiten[einheitSchluessel(kern)] ?: return "" to text
    val rest = text.substring(kern.length).trimStart('.').trim()
    return einheit to rest
}

private fun mengeTidy(menge: String) = menge.trim().replace('.', ',').replace(Regex("\\s+"), " ")

/** Sieht die Zeile wie eine Zutat aus (beginnt mit Menge oder ist kurz und ohne Satzende)? */
private fun siehtNachZutatAus(zeile: String): Boolean {
    val z = zutatZerlegen(zeile)
    if (z.menge.isNotEmpty()) return true
    return zeile.length <= 40 && !zeile.trimEnd().endsWith('.') && zeile.split(' ').size <= 5
}

private fun istUeberschrift(zeile: String): Boolean {
    val z = zeile.trim()
    if (!z.endsWith(':') || z.length > 40) return false
    return mengeVorne.find(z) == null
}

/** Wertet einen ganzen Rezepttext aus. */
fun rezeptAusText(text: String): RezeptEntwurf {
    val zeilen = text
        .replace('\r', '\n')
        .lines()
        .map { it.replace('\t', ' ').trim() }

    var teil = Teil.ANFANG
    var titel = ""
    var portionen: Int? = null
    val anfang = mutableListOf<String>()
    val zutaten = mutableListOf<ErkannteZutat>()
    val schritte = mutableListOf<StringBuilder>()
    val notiz = mutableListOf<String>()
    var neuerAbsatz = true

    fun portionenSuchen(zeile: String) {
        if (portionen == null) {
            portionenMuster.find(zeile)?.let { portionen = it.groupValues[1].toIntOrNull()?.takeIf { p -> p in 1..99 } }
        }
    }

    fun schrittHinzu(zeile: String) {
        val nummer = schrittNummer.find(zeile)
        val ohneNummer = zeile.replace(schrittNummer, "").replace(aufzaehlung, "").trim()
        if (ohneNummer.isEmpty()) {
            neuerAbsatz = true
            return
        }
        val letzter = schritte.lastOrNull()
        val anhaengen = letzter != null && nummer == null && !neuerAbsatz &&
            !letzter.trimEnd().let { it.endsWith('.') || it.endsWith('!') || it.endsWith('?') || it.endsWith(':') }
        if (anhaengen) {
            // Die Texterkennung bricht Sätze um; trennt sie ein Wort mit „-“, wird es wieder zusammengefügt.
            if (letzter!!.endsWith('-') && ohneNummer.first().isLowerCase()) {
                letzter.setLength(letzter.length - 1)
                letzter.append(ohneNummer)
            } else {
                letzter.append(' ').append(ohneNummer)
            }
        } else {
            schritte += StringBuilder(ohneNummer)
        }
        neuerAbsatz = false
    }

    for (zeile in zeilen) {
        if (zeile.isEmpty()) {
            neuerAbsatz = true
            continue
        }
        val ohneZeichen = zeile.replace(aufzaehlung, "").trim()
        when {
            zutatenKopf.matches(ohneZeichen) && ohneZeichen.length <= 50 -> {
                teil = Teil.ZUTATEN
                portionenSuchen(ohneZeichen)
                neuerAbsatz = true
                continue
            }
            zubereitungKopf.matches(ohneZeichen) && ohneZeichen.length <= 50 -> {
                teil = Teil.ZUBEREITUNG
                neuerAbsatz = true
                continue
            }
            notizKopf.matches(ohneZeichen) && ohneZeichen.length <= 30 -> {
                teil = Teil.NOTIZ
                val rest = ohneZeichen.substringAfter(':', "").trim()
                if (rest.isNotEmpty()) notiz += rest
                continue
            }
        }
        when (teil) {
            Teil.ANFANG -> anfang += zeile
            Teil.ZUTATEN -> {
                // Ein langer Satz nach der Zutatenliste ohne Überschrift „Zubereitung“: dann beginnt die Anleitung.
                if (zutaten.isNotEmpty() && ohneZeichen.length > 60 && zutatZerlegen(ohneZeichen).menge.isEmpty()) {
                    teil = Teil.ZUBEREITUNG
                    neuerAbsatz = true
                    schrittHinzu(zeile)
                } else if (istUeberschrift(ohneZeichen)) {
                    zutaten += ErkannteZutat(name = ohneZeichen.trimEnd(':').trim(), ueberschrift = true)
                } else {
                    val z = zutatZerlegen(ohneZeichen)
                    if (z.name.isNotEmpty() || z.menge.isNotEmpty()) zutaten += z
                }
            }
            Teil.ZUBEREITUNG -> schrittHinzu(zeile)
            Teil.NOTIZ -> notiz += zeile
        }
        portionenSuchen(zeile)
    }

    // Text ohne erkennbare Überschriften (oder Teile davor): selbst einordnen.
    if (anfang.isNotEmpty()) {
        val ersteIstTitel = anfang.first().let {
            it.length <= 60 && zutatZerlegen(it).menge.isEmpty() && portionenMuster.find(it)?.range?.first != 0
        }
        if (ersteIstTitel) titel = anfang.first().trimEnd(':', '.').trim()
        val rest = if (ersteIstTitel) anfang.drop(1) else anfang
        val ohneKoepfe = zutaten.isEmpty() && schritte.isEmpty()
        val zutatenVorher = mutableListOf<ErkannteZutat>()
        val schritteVorher = mutableListOf<String>()
        for (zeile in rest) {
            val ohneZeichen = zeile.replace(aufzaehlung, "").trim()
            val nurPortionen = portionenMuster.find(ohneZeichen)?.range?.first == 0 && ohneZeichen.length < 25
            if (nurPortionen) continue
            val alsZutat = zutatZerlegen(ohneZeichen)
            when {
                // Hat die Anleitung einmal begonnen, gehört alles Weitere dazu.
                schritteVorher.isNotEmpty() -> schritteVorher += zeile
                alsZutat.menge.isNotEmpty() && ohneZeichen.length <= 60 -> zutatenVorher += alsZutat
                !ohneKoepfe -> notiz += zeile // z. B. Einleitung einer Videobeschreibung
                istUeberschrift(ohneZeichen) -> zutatenVorher += ErkannteZutat(
                    name = ohneZeichen.trimEnd(':').trim(),
                    ueberschrift = true,
                )
                siehtNachZutatAus(ohneZeichen) && zutatenVorher.isNotEmpty() -> zutatenVorher += alsZutat
                siehtNachZutatAus(ohneZeichen) -> notiz += zeile
                else -> schritteVorher += zeile
            }
        }
        zutaten.addAll(0, zutatenVorher)
        if (schritteVorher.isNotEmpty()) {
            val alt = schritte.toList()
            schritte.clear()
            neuerAbsatz = true
            schritteVorher.forEach { schrittHinzu(it) }
            schritte += alt
        }
    }

    return RezeptEntwurf(
        titel = titel,
        portionen = portionen,
        zutaten = zutaten,
        zubereitung = schritte.joinToString("\n") { it.toString().trim() },
        notiz = notiz.joinToString("\n"),
    )
}
