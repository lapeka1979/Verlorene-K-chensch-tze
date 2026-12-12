package de.kuechenschaetze.app.daten

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ErfassenTest {
    private fun z(menge: String, einheit: String, name: String) = ErkannteZutat(menge, einheit, name)

    @Test
    fun zerlegtUeblicheZutaten() {
        assertEquals(z("250", "g", "Mehl"), zutatZerlegen("250 g Mehl"))
        assertEquals(z("250", "g", "Mehl"), zutatZerlegen("250g Mehl"))
        assertEquals(z("1/2", "TL", "Salz"), zutatZerlegen("1/2 TL Salz"))
        assertEquals(z("1 1/2", "EL", "Öl"), zutatZerlegen("1 1/2 EL Öl"))
        assertEquals(z("½", "l", "Milch"), zutatZerlegen("½ l Milch"))
        assertEquals(z("1,5", "kg", "Kartoffeln"), zutatZerlegen("1.5 kg Kartoffeln"))
        assertEquals(z("2", "", "Eier"), zutatZerlegen("2 Eier"))
        assertEquals(z("1", "Pck.", "Vanillezucker"), zutatZerlegen("1 Pck. Vanillezucker"))
        assertEquals(z("1", "Pck.", "Backpulver"), zutatZerlegen("1 Päckchen Backpulver"))
        assertEquals(z("3", "Zehe", "Knoblauch"), zutatZerlegen("3 Zehen Knoblauch"))
        assertEquals(z("1", "Prise", "Salz"), zutatZerlegen("1 Prise Salz"))
        assertEquals(z("200", "ml", "Sahne"), zutatZerlegen("• 200 ml Sahne"))
        assertEquals(z("200", "g", "Butter, weich"), zutatZerlegen("- ca. 200 g Butter, weich"))
    }

    @Test
    fun zerlegtSonderfaelle() {
        assertEquals(z("2", "", "Zwiebeln (2–3)"), zutatZerlegen("2-3 Zwiebeln"))
        assertEquals(z("", "", "Salz und Pfeffer"), zutatZerlegen("Salz und Pfeffer"))
        assertEquals(z("250", "g", "Mehl"), zutatZerlegen("Mehl: 250 g"))
        assertEquals(z("100", "g", "Zucker"), zutatZerlegen("Zucker – 100g"))
        assertEquals(z("", "", "7up"), zutatZerlegen("7up"))
        assertEquals(z("400", "ml", "un (2 su bardağı)"), zutatZerlegen("2 su bardağı un"))
    }

    @Test
    fun rezeptMitUeberschriften() {
        val e = rezeptAusText(
            """
            Omas Linsensuppe
            Zutaten für 4 Personen
            250 g rote Linsen
            1 Zwiebel
            2 EL Tomatenmark
            Salz
            Zubereitung
            1. Zwiebel fein hacken und in Öl
            anbraten.
            2. Linsen und Tomatenmark dazu-
            geben, mit Wasser aufgießen.
            Tipp: Mit Zitrone servieren.
            """.trimIndent(),
        )
        assertEquals("Omas Linsensuppe", e.titel)
        assertEquals(4, e.portionen)
        assertEquals(
            listOf(
                z("250", "g", "rote Linsen"),
                z("1", "", "Zwiebel"),
                z("2", "EL", "Tomatenmark"),
                z("", "", "Salz"),
            ),
            e.zutaten,
        )
        assertEquals(
            "Zwiebel fein hacken und in Öl anbraten.\nLinsen und Tomatenmark dazugeben, mit Wasser aufgießen.",
            e.zubereitung,
        )
        assertEquals("Mit Zitrone servieren.", e.notiz)
    }

    @Test
    fun zwischenueberschriftenInZutaten() {
        val e = rezeptAusText(
            """
            Zutaten:
            Für den Teig:
            300 g Mehl
            Für die Füllung:
            500 g Quark
            """.trimIndent(),
        )
        assertEquals(
            listOf(
                ErkannteZutat(name = "Für den Teig", ueberschrift = true),
                z("300", "g", "Mehl"),
                ErkannteZutat(name = "Für die Füllung", ueberschrift = true),
                z("500", "g", "Quark"),
            ),
            e.zutaten,
        )
    }

    @Test
    fun videobeschreibungOhneTitel() {
        val e = rezeptAusText(
            """
            Heute zeige ich euch meinen liebsten Apfelkuchen, viel Spaß beim Nachbacken!

            Zutaten:
            - 3 Äpfel
            - 200g Zucker
            - 1 TL Zimt

            Zubereitung:
            Äpfel schälen und in Spalten schneiden. Alles in eine Form geben.
            Bei 180 °C 40 Minuten backen.

            Folgt mir auf Instagram!
            """.trimIndent(),
        )
        assertEquals(listOf(z("3", "", "Äpfel"), z("200", "g", "Zucker"), z("1", "TL", "Zimt")), e.zutaten)
        assertTrue(e.zubereitung.startsWith("Äpfel schälen"))
        assertTrue(e.zubereitung.contains("Bei 180 °C 40 Minuten backen."))
    }

    @Test
    fun textGanzOhneUeberschriften() {
        val e = rezeptAusText(
            """
            Pfannkuchen
            für 2 Personen
            200 g Mehl
            3 Eier
            400 ml Milch
            Prise Salz
            Alles zu einem glatten Teig verrühren und kurz quellen lassen.
            In heißer Butter goldbraun ausbacken.
            """.trimIndent(),
        )
        assertEquals("Pfannkuchen", e.titel)
        assertEquals(2, e.portionen)
        assertEquals(
            listOf(z("200", "g", "Mehl"), z("3", "", "Eier"), z("400", "ml", "Milch"), z("", "", "Prise Salz")),
            e.zutaten,
        )
        assertEquals(
            "Alles zu einem glatten Teig verrühren und kurz quellen lassen.\nIn heißer Butter goldbraun ausbacken.",
            e.zubereitung,
        )
    }

    @Test
    fun erkannteMengenSindLesbar() {
        listOf("250 g Mehl", "1/2 TL Salz", "1.5 kg Kartoffeln", "1½ EL Öl", "2-3 Zwiebeln").forEach {
            val menge = zutatZerlegen(it).menge
            assertTrue("$it → $menge", mengeLesen(menge) != null)
        }
    }

    @Test
    fun einheitenWerdenVereinheitlicht() {
        assertEquals("EL", einheitVereinheitlichen("Esslöffel"))
        assertEquals("EL", einheitVereinheitlichen(" el. "))
        assertEquals("TL", einheitVereinheitlichen("Teel."))
        assertEquals("g", einheitVereinheitlichen("Gramm"))
        assertEquals("l", einheitVereinheitlichen("Liter"))
        assertEquals("Msp.", einheitVereinheitlichen("Messerspitze"))
        assertEquals("Tasse", einheitVereinheitlichen("Tassen"))
        assertEquals("Pfd.", einheitVereinheitlichen("Pfund"))
        assertEquals("Schälchen", einheitVereinheitlichen("Schälchen"))
        assertEquals("", einheitVereinheitlichen("  "))
    }

    @Test
    fun pfundWirdZuGramm() {
        assertEquals(z("500", "g", "Hackfleisch"), zutatZerlegen("1 Pfd. Hackfleisch"))
        assertEquals(z("250", "g", "Butter"), zutatZerlegen("½ Pfund Butter"))
    }

    @Test
    fun tuerkischeMasseUndMengenworte() {
        assertEquals(z("100", "ml", "süt (½ su bardağı)"), zutatZerlegen("yarım su bardağı süt"))
        assertEquals(z("1", "EL", "şeker (1 yemek kaşığı)"), zutatZerlegen("1 yemek kaşığı şeker"))
        assertEquals(z("2", "TL", "tuz (1 tatlı kaşığı)"), zutatZerlegen("1 tatlı kaşığı tuz"))
        assertEquals(z("3", "Zehe", "sarımsak"), zutatZerlegen("3 diş sarımsak"))
        assertEquals(z("1", "Prise", "Salz"), zutatZerlegen("eine Prise Salz"))
        assertEquals(z("½", "Tasse", "Milch"), zutatZerlegen("halbe Tasse Milch"))
        assertEquals(z("", "", "Ein schnelles Gericht"), zutatZerlegen("Ein schnelles Gericht"))
    }

    @Test
    fun findetBackangaben() {
        assertEquals("180 °C Umluft" to "45 Min.", garangabenFinden("Im vorgeheizten Ofen bei 180°C Umluft ca. 45 Minuten backen."))
        assertEquals("200 °C Ober-/Unterhitze" to "40–45 Min.", garangabenFinden("Ofen auf 200 Grad Ober-/Unterhitze vorheizen.\nDann 40-45 min backen."))
        assertEquals("" to "1 Std.", garangabenFinden("Alles 1 Std. köcheln lassen."))
        assertEquals("" to "", garangabenFinden("Für 4 Personen, 250 g Mehl"))
        val e = rezeptAusText("Kuchen\nZutaten\n200 g Mehl\nZubereitung\nTeig rühren.\nBei 175 °C 50 Min. backen.")
        assertEquals("175 °C", e.temperatur)
        assertEquals("50 Min.", e.garzeit)
    }
}

class KorrekturenTest {
    @Test
    fun lerntTippfehler() {
        val vorher = "250 g Mehi\n2 Eler\nTeig rühren und backen."
        val nachher = "250 g Mehl\n2 Eier\nTeig gut rühren und backen."
        assertEquals(listOf("Mehi" to "Mehl", "Eler" to "Eier"), korrekturenFinden(vorher, nachher))
    }

    @Test
    fun ignoriertUmformulierungen() {
        assertEquals(emptyList<Pair<String, String>>(), korrekturenFinden("Zucker", "Honig"))
        assertEquals(emptyList<Pair<String, String>>(), korrekturenFinden("salz", "Salz"))
    }

    @Test
    fun wendetGelernteAn() {
        assertEquals("250 g Mehl, Mehlspeise", korrekturenAnwenden("250 g Mehi, Mehlspeise", mapOf("Mehi" to "Mehl")))
    }
}
