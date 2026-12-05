package de.kuechenschaetze.app.daten

import java.io.BufferedReader
import java.io.Closeable
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.InetSocketAddress
import java.net.Socket

class FtpFehler(meldung: String) : IOException(meldung)

/**
 * Sehr kleiner FTP-Client (passiver Modus) für die FRITZ!Box-NAS im Heimnetz.
 * Bewusst ohne zusätzliche Bibliothek.
 */
class FtpVerbindung(
    adresse: String,
    benutzer: String,
    passwort: String,
    port: Int = 21,
) : Closeable {
    private val steuerung = Socket()
    private val leser: BufferedReader
    private val schreiber: OutputStreamWriter

    init {
        try {
            steuerung.connect(InetSocketAddress(adresse, port), 8000)
        } catch (e: Exception) {
            throw FtpFehler("Die FRITZ!Box „$adresse“ ist nicht erreichbar. Bist du im Heimnetz (WLAN)?")
        }
        steuerung.soTimeout = 20000
        leser = BufferedReader(InputStreamReader(steuerung.getInputStream(), Charsets.UTF_8))
        schreiber = OutputStreamWriter(steuerung.getOutputStream(), Charsets.UTF_8)
        erwarte(antwort(), 220)
        var a = befehl("USER ${benutzer.ifBlank { "ftpuser" }}")
        if (a.first == 331) a = befehl("PASS $passwort")
        if (a.first != 230) throw FtpFehler("Benutzername oder Passwort für die FRITZ!Box stimmen nicht.")
        befehl("OPTS UTF8 ON")
        erwarte(befehl("TYPE I"), 200)
    }

    /** Wechselt in den Ordner und legt fehlende Ordner an. */
    fun ordnerOeffnen(pfad: String) {
        pfad.split("/").map { it.trim() }.filter { it.isNotEmpty() }.forEach { teil ->
            if (befehl("CWD $teil").first !in 200..299) {
                befehl("MKD $teil")
                if (befehl("CWD $teil").first !in 200..299) {
                    throw FtpFehler("Der Ordner „$pfad“ lässt sich auf der FRITZ!Box nicht anlegen.")
                }
            }
        }
    }

    /** Lädt eine Datei herunter; null, wenn es sie nicht gibt. */
    fun herunterladen(name: String): ByteArray? {
        val daten = passiv()
        daten.use {
            val a = befehl("RETR $name")
            if (a.first == 550) return null
            if (a.first !in 100..199) throw FtpFehler("Herunterladen fehlgeschlagen (${a.second}).")
            val bytes = it.getInputStream().readBytes()
            it.close()
            erwarte(antwort(), 226, 250)
            return bytes
        }
    }

    fun hochladen(name: String, inhalt: ByteArray) {
        val temp = "$name.neu"
        val daten = passiv()
        daten.use {
            val a = befehl("STOR $temp")
            if (a.first !in 100..199) throw FtpFehler("Hochladen fehlgeschlagen (${a.second}).")
            it.getOutputStream().write(inhalt)
            it.getOutputStream().flush()
            it.close()
            erwarte(antwort(), 226, 250)
        }
        // erst danach umbenennen: so bleibt die alte Datei heil, falls die Verbindung abbricht
        befehl("DELE $name")
        erwarte(befehl("RNFR $temp"), 350)
        erwarte(befehl("RNTO $name"), 250)
    }

    override fun close() {
        runCatching { befehl("QUIT") }
        runCatching { steuerung.close() }
    }

    private fun passiv(): Socket {
        val a = befehl("PASV")
        erwarte(a, 227)
        val zahlen = Regex("""(\d+),(\d+),(\d+),(\d+),(\d+),(\d+)""").find(a.second)?.groupValues
            ?: throw FtpFehler("Unerwartete Antwort der FRITZ!Box.")
        val port = zahlen[5].toInt() * 256 + zahlen[6].toInt()
        // Adresse der Steuerverbindung verwenden (sicherer als die gemeldete IP)
        return Socket().apply {
            connect(InetSocketAddress(steuerung.inetAddress, port), 8000)
            soTimeout = 30000
        }
    }

    private fun befehl(text: String): Pair<Int, String> {
        schreiber.write(text + "\r\n")
        schreiber.flush()
        return antwort()
    }

    private fun antwort(): Pair<Int, String> {
        val erste = leser.readLine() ?: throw FtpFehler("Die FRITZ!Box hat die Verbindung beendet.")
        if (erste.length < 3) throw FtpFehler("Unerwartete Antwort der FRITZ!Box.")
        val code = erste.substring(0, 3).toIntOrNull() ?: throw FtpFehler("Unerwartete Antwort der FRITZ!Box.")
        var zeile = erste
        if (erste.length > 3 && erste[3] == '-') {
            while (!(zeile.startsWith("$code ") )) {
                zeile = leser.readLine() ?: break
            }
        }
        return code to erste
    }

    private fun erwarte(a: Pair<Int, String>, vararg codes: Int) {
        if (a.first !in codes) throw FtpFehler("FRITZ!Box meldet: ${a.second}")
    }
}
