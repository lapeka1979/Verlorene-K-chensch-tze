package de.kuechenschaetze.app.daten

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MengenTest {
    private fun lesen(text: String) = mengeLesen(text)!!

    @Test
    fun liestZahlen() {
        assertEquals(2.0, lesen("2"), 1e-9)
        assertEquals(1.5, lesen("1,5"), 1e-9)
        assertEquals(1.5, lesen(" 1.5 "), 1e-9)
    }

    @Test
    fun liestBrueche() {
        assertEquals(0.5, lesen("1/2"), 1e-9)
        assertEquals(1.5, lesen("1 1/2"), 1e-9)
        assertEquals(0.5, lesen("½"), 1e-9)
        assertEquals(2.75, lesen("2¾"), 1e-9)
        assertEquals(1.0 / 3, lesen("⅓"), 1e-9)
    }

    @Test
    fun lehntUnverstaendlichesAb() {
        assertNull(mengeLesen(""))
        assertNull(mengeLesen("etwas"))
        assertNull(mengeLesen("1/0"))
        assertNull(mengeLesen("-2"))
        assertNull(mengeLesen("NaN"))
        assertNull(mengeLesen("1 2 3/4"))
    }

    @Test
    fun schreibtSchoen() {
        assertEquals("2", mengeSchreiben(2.0))
        assertEquals("1½", mengeSchreiben(1.5))
        assertEquals("¼", mengeSchreiben(0.25))
        assertEquals("⅔", mengeSchreiben(2.0 / 3))
        assertEquals("1,2", mengeSchreiben(1.2))
        assertEquals("0,05", mengeSchreiben(0.05))
    }

    @Test
    fun schreibenUndLesenPassenZusammen() {
        listOf(0.25, 0.5, 1.5, 2.0 / 3, 3.0, 1.2, 250.0).forEach { m ->
            assertEquals(m, lesen(mengeSchreiben(m)), 0.005)
        }
    }
}
