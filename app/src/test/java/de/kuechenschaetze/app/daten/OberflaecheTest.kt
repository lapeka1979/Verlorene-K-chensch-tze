package de.kuechenschaetze.app.daten

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OberflaecheTest {
    private fun rz(id: Long, titel: String, vararg zutaten: String) = RezeptMitZutaten(
        Rezept(id = id, titel = titel),
        zutaten.mapIndexed { i, n -> Zutat(rezeptId = id, position = i, name = n) },
    )

    @Test
    fun minutenWerdenErkannt() {
        assertEquals(15, minutenImText("Teig 15 Min. ruhen lassen"))
        assertEquals(45, minutenImText("Bei 180 °C 45 Minuten backen"))
        assertEquals(90, minutenImText("1,5 Std. schmoren"))
        assertEquals(20, minutenImText("20-25 min garen"))
        assertEquals(10, minutenImText("10 dakika pişirin"))
        assertNull(minutenImText("Mehl und Zucker mischen"))
        assertNull(minutenImText("Bei 180 °C backen"))
    }

    @Test
    fun schritteOhneNummern() {
        assertEquals(listOf("Mehl sieben", "Backen"), schritteAus("1. Mehl sieben\n\n2) Backen\n"))
    }

    @Test
    fun initialen() {
        assertEquals("A", initiale("Oma Ayşe"))
        assertEquals("E", initiale("Tante Emine"))
        assertEquals("N", initiale("Nanouq"))
        assertEquals("?", initiale("  "))
    }

    @Test
    fun sucheNachZutatenSortiertNachPassenden() {
        val alle = listOf(
            rz(1, "Kuchen", "Mehl", "Eier", "Schmand"),
            rz(2, "Linsensalat", "Linsen", "Eier"),
            rz(3, "Suppe", "Linsen", "Zwiebel"),
        )
        val t = rezepteSuchen(alle, "", listOf("Eier", "Schmand"))
        assertEquals(listOf(1L, 2L), t.map { it.rezept.rezept.id })
        assertEquals(2, t[0].passend)
        assertEquals(listOf(3L), rezepteSuchen(alle, "supp", emptyList()).map { it.rezept.rezept.id })
        assertEquals(listOf(2L, 3L), rezepteSuchen(alle, "linsen", emptyList()).map { it.rezept.rezept.id })
    }

    @Test
    fun haeufigsteZutatenZuerst() {
        val alle = listOf(rz(1, "A", "Eier", "Mehl"), rz(2, "B", "eier", "Zucker"))
        assertEquals("Eier", haeufigeZutaten(alle).first())
    }
}
