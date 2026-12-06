package de.kuechenschaetze.app.daten

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RechnerTest {
    private fun z(pos: Int, menge: Double?, einheit: String, name: String) =
        Zutat(position = pos, menge = menge, einheit = einheit, name = name)

    private val teig = listOf(
        z(0, 250.0, "g", "Mehl"),
        z(1, 3.0, "", "Eier"),
        z(2, 0.5, "l", "Milch"),
        z(3, null, "", "Salz"),
        z(4, 2.0, "EL", "Zucker"),
    )

    @Test
    fun erkenntEier() {
        assertTrue(istEi(z(0, 2.0, "", "Eier")))
        assertTrue(istEi(z(0, 1.0, "Stück", "Ei (Größe M)")))
        assertTrue(istEi(z(0, 2.0, "", "Eigelb")))
        assertTrue(istEi(z(0, 2.0, "", "große Eier")))
        assertTrue(istEi(z(0, 2.0, "", "Yumurta")))
        assertFalse(istEi(z(0, 2.0, "", "Eisbergsalat")))
        assertFalse(istEi(z(0, 2.0, "", "Weizenmehl")))
        assertFalse(istEi(z(0, 100.0, "g", "Eiweiß")))
    }

    @Test
    fun rechnetNachPersonenUm() {
        val f = faktorPersonen(4, 6)
        assertEquals(1.5, f, 1e-9)
        val e = umrechnen(teig, f, EierModus.GENAU, Sortierung.REZEPT)
        assertEquals(375.0, e[0].menge!!, 1e-9)
        assertEquals(4.5, e[1].menge!!, 1e-9)
        assertEquals(750.0, e[2].menge!!, 1e-9) // 0,75 l wird als 750 ml angezeigt
        assertEquals("ml", e[2].einheit)
        assertEquals(null, e[3].menge)
        assertEquals(3.0, e[4].menge!!, 1e-9)
    }

    @Test
    fun rundetEier() {
        val f = faktorPersonen(4, 6) // 3 Eier → 4,5
        assertEquals(5.0, umrechnen(teig, f, EierModus.KAUFMAENNISCH, Sortierung.REZEPT)[1].menge!!, 1e-9)
        assertEquals(5.0, umrechnen(teig, f, EierModus.AUFRUNDEN, Sortierung.REZEPT)[1].menge!!, 1e-9)
        assertEquals(4.0, umrechnen(teig, f, EierModus.ABRUNDEN, Sortierung.REZEPT)[1].menge!!, 1e-9)
        val wenig = umrechnen(teig, 0.1, EierModus.ABRUNDEN, Sortierung.REZEPT)[1]
        assertEquals("nie weniger als ein Ei", 1.0, wenig.menge!!, 1e-9)
        assertTrue(wenig.gerundet)
    }

    @Test
    fun passtEinheitenAn() {
        val e = umrechnen(teig, 4.0, EierModus.GENAU, Sortierung.REZEPT)
        assertEquals(1.0, e[0].menge!!, 1e-9)
        assertEquals("kg", e[0].einheit)
        assertEquals(2.0, e[2].menge!!, 1e-9)
        assertEquals("l", e[2].einheit)
        val klein = umrechnen(teig, 0.5, EierModus.GENAU, Sortierung.REZEPT)
        assertEquals(250.0, klein[2].menge!!, 1e-9)
        assertEquals("ml", klein[2].einheit)
    }

    @Test
    fun glaettetKrummeGramm() {
        val e = umrechnen(listOf(z(0, 500.0, "g", "Mehl")), faktorPersonen(3, 2), EierModus.GENAU, Sortierung.REZEPT)
        assertEquals(333.0, e[0].menge!!, 1e-9)
    }

    @Test
    fun rechnetNachZutatUm() {
        val f = faktorZutat(250.0, 400.0)
        val e = umrechnen(teig, f, EierModus.GENAU, Sortierung.REZEPT)
        assertEquals(400.0, e[0].menge!!, 1e-9)
        assertEquals(4.8, e[1].menge!!, 1e-9)
    }

    @Test
    fun sortiert() {
        val alpha = umrechnen(teig, 1.0, EierModus.GENAU, Sortierung.ALPHABETISCH).map { it.zutat.name }
        assertEquals(listOf("Eier", "Mehl", "Milch", "Salz", "Zucker"), alpha)
        val menge = umrechnen(teig, 1.0, EierModus.GENAU, Sortierung.MENGE).map { it.zutat.name }
        assertEquals("Milch", menge[0]) // 0,5 l = 500
        assertEquals("Mehl", menge[1])
        assertEquals("Salz", menge.last())
    }

    @Test
    fun unsinnigeFaktorenSindNeutral() {
        assertEquals(1.0, faktorPersonen(0, 4), 1e-9)
        assertEquals(1.0, faktorZutat(0.0, 4.0), 1e-9)
    }

    @Test
    fun ueberschriftenBleibenAnIhremPlatz() {
        val torte = listOf(
            Zutat(position = 0, name = "Für den Boden", istUeberschrift = true),
            z(1, 200.0, "g", "Mehl"),
            z(2, 1.0, "", "Ei"),
            z(3, 100.0, "g", "Butter"),
            Zutat(position = 4, name = "Für die Creme", istUeberschrift = true),
            z(5, 500.0, "ml", "Milch"),
            z(6, 125.0, "g", "Zucker"),
        )
        val e = umrechnen(torte, 2.0, EierModus.KAUFMAENNISCH, Sortierung.ALPHABETISCH)
        assertEquals(
            listOf("Für den Boden", "Butter", "Ei", "Mehl", "Für die Creme", "Milch", "Zucker"),
            e.map { it.zutat.name },
        )
        assertEquals(null, e[0].menge)
        assertFalse(istEi(Zutat(name = "Eier", istUeberschrift = true)))
        val m = umrechnen(torte, 1.0, EierModus.GENAU, Sortierung.MENGE).map { it.zutat.name }
        assertEquals(listOf("Für den Boden", "Mehl", "Butter", "Ei", "Für die Creme", "Milch", "Zucker"), m)
    }
}
