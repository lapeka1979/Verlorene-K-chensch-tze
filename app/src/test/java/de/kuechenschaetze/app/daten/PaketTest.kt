package de.kuechenschaetze.app.daten

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class PaketTest {
    private val rezept = Rezept(
        uid = "abc-123", titel = "Omas Linsensuppe", kategorie = "Suppen", herkunft = "Oma Ayşe, Izmir",
        portionen = 4, zubereitung = "Zwiebeln hacken\nKochen", notiz = "Mit Zitrone", istOriginal = true,
        erstellt = 1000, geaendert = 2000,
    )
    private val zutaten = listOf(
        Zutat(position = 0, menge = 250.0, einheit = "g", name = "rote Linsen"),
        Zutat(position = 1, menge = null, einheit = "", name = "Salz"),
    )

    @Test
    fun hinUndZurueck() {
        val bild = byteArrayOf(1, 2, 3, 4)
        val out = ByteArrayOutputStream()
        Paket.schreiben(out, listOf(PaketRezept(rezept, zutaten, mapOf("01.jpg" to bild))))
        val gelesen = Paket.lesen(ByteArrayInputStream(out.toByteArray()))
        assertEquals(1, gelesen.size)
        val p = gelesen.first()
        assertEquals(rezept.copy(id = 0), p.rezept.copy(id = 0))
        assertEquals(2, p.zutaten.size)
        assertEquals(250.0, p.zutaten[0].menge!!, 1e-9)
        assertNull(p.zutaten[1].menge)
        assertEquals("rote Linsen", p.zutaten[0].name)
        assertArrayEquals(bild, p.bilder["01.jpg"])
        assertEquals(fingerabdruck(rezept, zutaten), fingerabdruck(p.rezept, p.zutaten))
    }

    @Test
    fun lehntFremdeDateienAb() {
        try {
            Paket.lesen(ByteArrayInputStream("kein zip".toByteArray()))
            fail("Fehler erwartet")
        } catch (e: PaketFehler) {
            // gut
        }
        try {
            Paket.jsonLesen("""{"format":"etwas anderes","rezepte":[]}""")
            fail("Fehler erwartet")
        } catch (e: PaketFehler) {
            // gut
        }
    }

    @Test
    fun ignoriertGefaehrlicheBildpfade() {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry("rezepte.json"))
            zip.write(Paket.jsonSchreiben(listOf(PaketRezept(rezept, zutaten))).toByteArray())
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("bilder/abc-123/../../boese.jpg"))
            zip.write(byteArrayOf(9))
            zip.closeEntry()
        }
        val p = Paket.lesen(ByteArrayInputStream(out.toByteArray())).first()
        assertEquals(0, p.bilder.size)
    }

    @Test
    fun importPlan() {
        val lokal = listOf(
            RezeptMitZutaten(rezept.copy(id = 1), zutaten),
            RezeptMitZutaten(Rezept(id = 2, uid = "x", titel = "Baklava", geaendert = 5000), emptyList()),
        )
        val neu = listOf(
            PaketRezept(rezept, zutaten), // identisch
            PaketRezept(rezept.copy(uid = "x", titel = "Baklava", notiz = "anders", geaendert = 9000), emptyList()), // neuer
            PaketRezept(Rezept(uid = "y", titel = "baklava "), emptyList()), // gleicher Name
            PaketRezept(Rezept(uid = "z", titel = "Ayran"), emptyList()), // neu
        )
        val plan = importPlanen(lokal, neu)
        assertEquals(ImportStatus.GLEICH, plan[0].status)
        assertEquals(ImportWahl.BEHALTEN, plan[0].vorschlag)
        assertEquals(ImportStatus.GEAENDERT, plan[1].status)
        assertEquals(ImportWahl.UEBERNEHMEN, plan[1].vorschlag)
        assertEquals(ImportStatus.TITEL_VORHANDEN, plan[2].status)
        assertEquals(ImportWahl.BEIDE, plan[2].vorschlag)
        assertEquals(ImportStatus.NEU, plan[3].status)
        assertEquals(ImportWahl.UEBERNEHMEN, plan[3].vorschlag)
    }

    @Test
    fun ueberschriftenWerdenGespeichert() {
        val mit = listOf(
            Zutat(position = 0, name = "Für den Boden", istUeberschrift = true),
            Zutat(position = 1, menge = 200.0, einheit = "g", name = "Mehl"),
        )
        val p = Paket.jsonLesen(Paket.jsonSchreiben(listOf(PaketRezept(rezept, mit)))).first()
        assertEquals(true, p.zutaten[0].istUeberschrift)
        assertNull(p.zutaten[0].menge)
        assertEquals(false, p.zutaten[1].istUeberschrift)
        assertEquals(fingerabdruck(rezept, mit), fingerabdruck(p.rezept, p.zutaten))
    }

    @Test
    fun alteDateienOhneUeberschriftBleibenLesbar() {
        val alt = """{"format":"verlorene-kuechenschaetze","version":1,"rezepte":[{"uid":"u1","titel":"Ayran",
            "zutaten":[{"menge":500,"einheit":"g","name":"Joghurt"}]}]}"""
        val z = Paket.jsonLesen(alt).first().zutaten.single()
        assertEquals(false, z.istUeberschrift)
        assertEquals(500.0, z.menge!!, 1e-9)
    }
}
