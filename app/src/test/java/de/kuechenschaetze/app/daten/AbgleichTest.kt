package de.kuechenschaetze.app.daten

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AbgleichTest {
    private fun s(uid: String, zeit: Long, inhalt: String = "a") = Stand(uid, "Rezept $uid", zeit, inhalt)

    private fun aktion(plan: List<AbgleichSchritt>, uid: String) = plan.single { it.uid == uid }.aktion

    @Test
    fun gleichIstGruen() {
        val plan = abgleichPlanen(listOf(s("1", 10)), listOf(s("1", 10)), mapOf("1" to 10L))
        assertTrue(plan.isEmpty())
    }

    @Test
    fun ersterAbgleichLaedtBeidesHoch() {
        val plan = abgleichPlanen(listOf(s("1", 10)), listOf(s("2", 20)), emptyMap())
        assertEquals(AbgleichAktion.HOCHLADEN, aktion(plan, "1"))
        assertEquals(AbgleichAktion.HERUNTERLADEN, aktion(plan, "2"))
    }

    @Test
    fun aenderungenWandernZurAnderenSeite() {
        val bekannt = mapOf("1" to 10L, "2" to 10L)
        val plan = abgleichPlanen(
            listOf(s("1", 50, "neu"), s("2", 10)),
            listOf(s("1", 10), s("2", 60, "neu")),
            bekannt,
        )
        assertEquals(AbgleichAktion.HOCHLADEN, aktion(plan, "1"))
        assertEquals(AbgleichAktion.HERUNTERLADEN, aktion(plan, "2"))
    }

    @Test
    fun beidseitigGeaendertIstKonflikt() {
        val plan = abgleichPlanen(listOf(s("1", 50, "hier")), listOf(s("1", 60, "dort")), mapOf("1" to 10L))
        assertEquals(AbgleichAktion.KONFLIKT, aktion(plan, "1"))
    }

    @Test
    fun loeschungenWerdenUebertragen() {
        val bekannt = mapOf("1" to 10L, "2" to 10L)
        // 1 wurde auf der Box gelöscht, 2 auf dem Handy
        val plan = abgleichPlanen(listOf(s("1", 10)), listOf(s("2", 10)), bekannt)
        assertEquals(AbgleichAktion.LOKAL_LOESCHEN, aktion(plan, "1"))
        assertEquals(AbgleichAktion.FERN_LOESCHEN, aktion(plan, "2"))
    }

    @Test
    fun geaendertGewinntGegenLoeschen() {
        val bekannt = mapOf("1" to 10L)
        val plan = abgleichPlanen(listOf(s("1", 99, "geändert")), emptyList(), bekannt)
        assertEquals(AbgleichAktion.HOCHLADEN, aktion(plan, "1"))
    }
}
