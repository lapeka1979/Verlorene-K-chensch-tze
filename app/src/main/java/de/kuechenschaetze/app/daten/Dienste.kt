package de.kuechenschaetze.app.daten

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID

/** Export, Import und Abgleich – verbindet Datenbank, Fotos und Dateiformat. */
class Buchdienste(context: Context) {
    private val app = context.applicationContext
    val dao = KuechenDatenbank.get(app).rezepte()
    val bilder = BildSpeicher(app)
    val einstellungen = Einstellungen(app)

    // ------------------------------------------------------------ Export

    suspend fun pakete(nurUid: String? = null): List<PaketRezept> = withContext(Dispatchers.IO) {
        dao.alleMitZutaten()
            .filter { nurUid == null || it.rezept.uid == nurUid }
            .map { PaketRezept(it.rezept, it.zutaten, bilder.inhalte(it.rezept.uid)) }
    }

    suspend fun exportieren(out: OutputStream, nurUid: String? = null): Int {
        val p = pakete(nurUid)
        withContext(Dispatchers.IO) { out.use { Paket.schreiben(it, p) } }
        return p.size
    }

    // ------------------------------------------------------------ Import

    suspend fun importVorbereiten(input: InputStream): List<ImportEintrag> = withContext(Dispatchers.IO) {
        val neu = input.use { Paket.lesen(it) }
        importPlanen(dao.alleMitZutaten(), neu)
    }

    /** Führt den Import aus. Gibt die Anzahl der eingetragenen Rezepte zurück. */
    suspend fun importAnwenden(auswahl: List<Pair<ImportEintrag, ImportWahl>>): Int = withContext(Dispatchers.IO) {
        var anzahl = 0
        auswahl.forEach { (e, wahl) ->
            val p = e.paket
            when (wahl) {
                ImportWahl.BEHALTEN -> Unit
                ImportWahl.UEBERNEHMEN -> {
                    val lokal = e.lokal
                    val rezept = if (lokal != null) {
                        if (lokal.uid != p.rezept.uid) bilder.loeschen(lokal.uid)
                        p.rezept.copy(id = lokal.id)
                    } else {
                        p.rezept.copy(id = 0)
                    }
                    dao.speichern(rezept, p.zutaten)
                    bilder.schreiben(rezept.uid, p.bilder)
                    anzahl++
                }
                ImportWahl.BEIDE -> {
                    val uidFrei = e.status != ImportStatus.GEAENDERT && e.status != ImportStatus.GLEICH
                    val rezept = p.rezept.copy(
                        id = 0,
                        uid = if (uidFrei) p.rezept.uid else UUID.randomUUID().toString(),
                        titel = p.rezept.titel + " (importiert)",
                    )
                    dao.speichern(rezept, p.zutaten)
                    bilder.schreiben(rezept.uid, p.bilder)
                    anzahl++
                }
            }
        }
        anzahl
    }

    // ------------------------------------------------------------ Abgleich mit der FRITZ!Box

    class AbgleichVorbereitung(
        val plan: List<AbgleichSchritt>,
        internal val lokal: Map<String, RezeptMitZutaten>,
        internal val fern: Map<String, PaketRezept>,
    )

    private fun verbinden(): FtpVerbindung {
        val e = einstellungen
        val v = FtpVerbindung(e.fritzAdresse.trim(), e.fritzBenutzer.trim(), e.fritzPasswort)
        try {
            v.ordnerOeffnen(e.fritzOrdner.trim())
        } catch (t: Throwable) {
            v.close()
            throw t
        }
        return v
    }

    /** Vergleicht Handy und FRITZ!Box, ohne etwas zu verändern. */
    suspend fun abgleichPruefen(): AbgleichVorbereitung = withContext(Dispatchers.IO) {
        val fernDaten = verbinden().use { it.herunterladen(BUCH_DATEI) }
        val fern = fernDaten?.let { Paket.lesen(it.inputStream()) } ?: emptyList()
        val lokal = dao.alleMitZutaten()
        val plan = abgleichPlanen(
            lokal.map { Stand(it.rezept.uid, it.rezept.titel, it.rezept.geaendert, fingerabdruck(it.rezept, it.zutaten)) },
            fern.map { Stand(it.rezept.uid, it.rezept.titel, it.rezept.geaendert, fingerabdruck(it.rezept, it.zutaten)) },
            einstellungen.abgleichStand,
        )
        AbgleichVorbereitung(plan, lokal.associateBy { it.rezept.uid }, fern.associateBy { it.rezept.uid })
    }

    /**
     * Führt den Abgleich aus. [konflikte] sagt für jede Konflikt-uid, welche Seite gewinnt
     * (HOCHLADEN = Handy, HERUNTERLADEN = FRITZ!Box).
     */
    suspend fun abgleichAusfuehren(
        v: AbgleichVorbereitung,
        konflikte: Map<String, AbgleichAktion>,
    ) = withContext(Dispatchers.IO) {
        val ergebnis = v.fern.toMutableMap()
        v.plan.forEach { s ->
            val aktion = if (s.aktion == AbgleichAktion.KONFLIKT) konflikte[s.uid] ?: return@forEach else s.aktion
            when (aktion) {
                AbgleichAktion.HOCHLADEN -> v.lokal[s.uid]?.let {
                    ergebnis[s.uid] = PaketRezept(it.rezept, it.zutaten, bilder.inhalte(s.uid))
                }
                AbgleichAktion.HERUNTERLADEN -> v.fern[s.uid]?.let { p ->
                    val vorhanden = dao.nachUid(s.uid)
                    dao.speichern(p.rezept.copy(id = vorhanden?.rezept?.id ?: 0), p.zutaten)
                    bilder.schreiben(s.uid, p.bilder)
                }
                AbgleichAktion.LOKAL_LOESCHEN -> {
                    dao.nachUid(s.uid)?.let { dao.loeschen(it.rezept.id) }
                    bilder.loeschen(s.uid)
                }
                AbgleichAktion.FERN_LOESCHEN -> ergebnis.remove(s.uid)
                AbgleichAktion.KONFLIKT -> Unit
            }
        }
        // Bilder der unveränderten Rezepte auf der Box fehlen in v.fern nicht – sie wurden mitgelesen.
        val puffer = ByteArrayOutputStream()
        Paket.schreiben(puffer, ergebnis.values.sortedBy { it.rezept.titel.lowercase() })
        verbinden().use { it.hochladen(BUCH_DATEI, puffer.toByteArray()) }

        // Neuen gemeinsamen Stand merken (nur Rezepte, die jetzt auf beiden Seiten gleich sind)
        val lokalJetzt = dao.alleMitZutaten().associateBy { it.rezept.uid }
        einstellungen.abgleichStand = ergebnis.values
            .filter { p ->
                val l = lokalJetzt[p.rezept.uid]
                l != null && fingerabdruck(l.rezept, l.zutaten) == fingerabdruck(p.rezept, p.zutaten)
            }
            .associate { it.rezept.uid to it.rezept.geaendert }
            .let { stand ->
                // lokal gilt dieselbe Änderungszeit wie auf der Box
                stand.mapValues { (uid, zeit) -> lokalJetzt[uid]?.rezept?.geaendert ?: zeit }
            }
        einstellungen.letzterAbgleich = System.currentTimeMillis()
    }

    companion object {
        const val BUCH_DATEI = "buch.$PAKET_ENDUNG"
    }
}
