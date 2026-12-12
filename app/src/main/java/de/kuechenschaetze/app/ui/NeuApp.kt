package de.kuechenschaetze.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.kuechenschaetze.app.daten.KuechenDatenbank
import de.kuechenschaetze.app.daten.RezeptMitZutaten

/** Wohin man in einer modernen Oberfläche gehen kann. */
internal object Ziele {
    const val START = "start"
    const val NEU = "kapitel:REZEPTE:neu"
    const val ERFASSEN = "kapitel:REZEPTE:erfassen"
    const val RECHNER = "kapitel:RECHNER"
    const val EINSTELLUNGEN = "kapitel:EINSTELLUNGEN"
    const val MEHR = "mehr"
    const val SUCHE = "suche"
    const val FAMILIE = "familie"
    const val KATEGORIEN = "kategorien"
    fun rezept(id: Long) = "rezept:$id"
    fun kochen(id: Long) = "kochen:$id"
    fun kategorie(name: String) = "kategorie:$name"
    fun person(name: String) = "person:$name"
}

/** Navigation für die Bildschirme einer modernen Oberfläche. */
internal class Navi(
    val gehe: (String) -> Unit,
    val zurueck: () -> Unit,
    val ersetze: (String) -> Unit,
) {
    fun oeffne(id: Long) = gehe(Ziele.rezept(id))
    fun kochen(id: Long) = gehe(Ziele.kochen(id))
}

private const val TRENNER = "\u001F"

/**
 * Rahmen der modernen Oberflächen: eigene Startseite je Konzept, eigene Rezeptseite und Kochmodus.
 * Die übrigen Kapitel (Erfassen, Bearbeiten, Rechner, Druck, Teilen, Abgleich, Einstellungen)
 * werden wiederverwendet und erscheinen in den Farben und Schriften der Oberfläche.
 */
@Composable
fun ModerneApp(o: Oberflaeche) {
    val context = LocalContext.current
    val dao = remember(context) { KuechenDatenbank.get(context).rezepte() }
    val liste by remember(dao) { dao.alleRezepte() }.collectAsState(initial = null)
    val alle by produceState<List<RezeptMitZutaten>?>(null, liste) {
        value = if (liste == null) null else dao.alleMitZutaten()
    }

    var stapelText by rememberSaveable {
        val start = if (DesignWahl.ausEinstellungen) Ziele.START + TRENNER + Ziele.EINSTELLUNGEN else Ziele.START
        DesignWahl.ausEinstellungen = false
        mutableStateOf(start)
    }
    val stapel = stapelText.split(TRENNER)
    var tab by rememberSaveable { mutableStateOf(Reiter.START) }

    val navi = remember {
        Navi(
            gehe = { ziel -> if (stapelText.substringAfterLast(TRENNER) != ziel) stapelText = stapelText + TRENNER + ziel },
            zurueck = {
                val s = stapelText.split(TRENNER)
                if (s.size > 1) stapelText = s.dropLast(1).joinToString(TRENNER)
            },
            ersetze = { ziel -> stapelText = (stapelText.split(TRENNER).dropLast(1) + ziel).joinToString(TRENNER) },
        )
    }

    // Aus einer anderen App geteilt → gleich zum Erfassen
    LaunchedEffect(Eingang.geteilt) {
        if (Eingang.geteilt != null && !stapel.last().startsWith("kapitel:REZEPTE")) navi.gehe(Ziele.ERFASSEN)
    }
    BackHandler(enabled = stapel.size > 1) { navi.zurueck() }
    BackHandler(enabled = stapel.size == 1 && tab != Reiter.START) { tab = Reiter.START }

    Box(Modifier.fillMaxSize().background(N.grund)) {
        AnimatedContent(
            targetState = stapelText,
            transitionSpec = {
                val vor = targetState.length > initialState.length
                (slideInHorizontally(tween(320)) { if (vor) it / 3 else -it / 3 } + fadeIn(tween(320))) togetherWith
                    (slideOutHorizontally(tween(320)) { if (vor) -it / 4 else it / 4 } + fadeOut(tween(220)))
            },
            label = "Oberflaeche",
        ) { text ->
            val ziel = text.substringAfterLast(TRENNER)
            Box(Modifier.fillMaxSize().background(N.grund)) {
                ZielZeigen(o, ziel, alle, navi, tab, { tab = it })
            }
        }
    }
}

/** Reiter der Startseiten mit Leiste unten. */
internal object Reiter {
    const val START = "start"
    const val RECHNER = "rechner"
    const val MEHR = "mehr"
    const val FAMILIE = "familie"
}

@Composable
private fun ZielZeigen(
    o: Oberflaeche,
    ziel: String,
    alle: List<RezeptMitZutaten>?,
    navi: Navi,
    tab: String,
    onTab: (String) -> Unit,
) {
    val art = ziel.substringBefore(":")
    val rest = ziel.substringAfter(":", "")
    when (art) {
        "start" -> StartRahmen(o, alle, navi, tab, onTab)
        "rezept" -> rest.toLongOrNull()?.let { NeuRezeptSeite(o, it, navi) }
        "kochen" -> rest.toLongOrNull()?.let { KochModus(it, navi) }
        "rechner" -> rest.toLongOrNull()?.let { RechnerSeite(id = it, zurueckText = "‹  Zurück", onZurueck = navi.zurueck) }
        "kategorie" -> KategorieSeite(rest, alle, navi)
        "kategorien" -> KategorienSeite(alle, navi)
        "suche" -> SuchSeite(alle, navi, mitKopf = true)
        "familie" -> Seite { Familienbaum(alle, navi, mitZurueck = true) }
        "person" -> PersonSeite(rest, alle, navi)
        "mehr" -> Seite {
            NeuKopf("Mehr", navi.zurueck)
            MehrInhalt(navi)
        }
        "kapitel" -> {
            val name = rest.substringBefore(":")
            val start = rest.substringAfter(":", "")
            when (name) {
                "REZEPTE" -> RezepteKapitel(
                    onZurueck = navi.zurueck,
                    startOrt = start.ifEmpty { "liste" },
                    onAnsicht = { id -> navi.ersetze(Ziele.rezept(id)) },
                )
                "RECHNER" -> RechnerKapitel(onZurueck = navi.zurueck)
                "BILDER" -> DruckKapitel(onZurueck = navi.zurueck)
                "TEILEN" -> TeilenKapitel(onZurueck = navi.zurueck)
                "ABGLEICH" -> AbgleichKapitel(onZurueck = navi.zurueck)
                "EINSTELLUNGEN" -> EinstellungenKapitel(onZurueck = navi.zurueck)
                else -> KapitelSeite(Kapitel.UEBER, onZurueck = navi.zurueck)
            }
        }
        else -> StartRahmen(o, alle, navi, tab, onTab)
    }
}

/** Scrollbare Seite mit Rand für die Systemleisten. */
@Composable
internal fun Seite(inhalt: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(N.grund)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
    ) { inhalt() }
}

/** Startseite je Konzept, bei manchen mit Leiste unten. */
@Composable
private fun StartRahmen(o: Oberflaeche, alle: List<RezeptMitZutaten>?, navi: Navi, tab: String, onTab: (String) -> Unit) {
    val leiste: List<LeistenEintrag>? = when (o) {
        Oberflaeche.KUECHENHELFER, Oberflaeche.SCHWARZGOLD -> listOf(
            LeistenEintrag(Symbol.HAUS, "Rezepte", tab == Reiter.START) { onTab(Reiter.START) },
            LeistenEintrag(Symbol.RECHNER, "Rechner", tab == Reiter.RECHNER) { onTab(Reiter.RECHNER) },
            LeistenEintrag(Symbol.KAMERA, "Erfassen", false) { navi.gehe(Ziele.ERFASSEN) },
            LeistenEintrag(Symbol.MEHR, "Mehr", tab == Reiter.MEHR) { onTab(Reiter.MEHR) },
        )
        Oberflaeche.FAMILIE -> listOf(
            LeistenEintrag(Symbol.HAUS, "Küche", tab == Reiter.START) { onTab(Reiter.START) },
            LeistenEintrag(Symbol.BAUM, "Familie", tab == Reiter.FAMILIE) { onTab(Reiter.FAMILIE) },
            LeistenEintrag(Symbol.KAMERA, "Erfassen", false) { navi.gehe(Ziele.ERFASSEN) },
            LeistenEintrag(Symbol.MEHR, "Mehr", tab == Reiter.MEHR) { onTab(Reiter.MEHR) },
        )
        Oberflaeche.REGALE -> listOf(
            LeistenEintrag(Symbol.HAUS, "Start", tab == Reiter.START) { onTab(Reiter.START) },
            LeistenEintrag(Symbol.SUCHE, "Suche", false) { navi.gehe(Ziele.SUCHE) },
            LeistenEintrag(Symbol.KAMERA, "Erfassen", false) { navi.gehe(Ziele.ERFASSEN) },
            LeistenEintrag(Symbol.MEHR, "Mehr", tab == Reiter.MEHR) { onTab(Reiter.MEHR) },
        )
        else -> null
    }
    if (leiste == null) {
        StartInhalt(o, alle, navi)
        return
    }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).consumeWindowInsets(WindowInsets.navigationBars)) {
            when (tab) {
                Reiter.RECHNER -> RechnerKapitel(onZurueck = { onTab(Reiter.START) })
                Reiter.MEHR -> Seite {
                    Text("Mehr", style = nt(30.sp, fett = true), modifier = Modifier.padding(top = 12.dp, bottom = 8.dp))
                    MehrInhalt(navi)
                }
                Reiter.FAMILIE -> Seite { Familienbaum(alle, navi, mitZurueck = false) }
                else -> StartInhalt(o, alle, navi)
            }
        }
        Leiste(leiste, hintergrund = if (o == Oberflaeche.REGALE || o == Oberflaeche.SCHWARZGOLD) N.grund else N.karte)
    }
}

@Composable
private fun StartInhalt(o: Oberflaeche, alle: List<RezeptMitZutaten>?, navi: Navi) {
    when (o) {
        Oberflaeche.KUECHENHELFER -> KuechenhelferStart(alle, navi)
        Oberflaeche.KOCHMODUS -> KochmodusStart(alle, navi)
        Oberflaeche.MAGAZIN -> MagazinStart(alle, navi)
        Oberflaeche.KACHELN -> KachelStart(alle, navi)
        Oberflaeche.SUCHE -> SuchSeite(alle, navi, mitKopf = false)
        Oberflaeche.FAMILIE -> FamilienStart(alle, navi)
        Oberflaeche.REGALE -> RegalStart(alle, navi)
        Oberflaeche.LISTE -> ListenStart(alle, navi)
        Oberflaeche.EINHAND -> EinhandStart(alle, navi)
        Oberflaeche.SCHWARZGOLD -> SchwarzGoldStart(alle, navi)
    }
}

/** Ein Menüpunkt in „Mehr“. */
internal class MenuePunkt(val symbol: Symbol, val titel: String, val text: String, val ziel: String)

internal val menuePunkte = listOf(
    MenuePunkt(Symbol.PLUS, "Neues Rezept", "Selbst eintippen", Ziele.NEU),
    MenuePunkt(Symbol.KAMERA, "Rezept erfassen", "Foto oder Text", Ziele.ERFASSEN),
    MenuePunkt(Symbol.RECHNER, "Zutatenrechner", "Mengen für jede Runde", Ziele.RECHNER),
    MenuePunkt(Symbol.DOKUMENT, "Drucken & PDF", "Pracht- und Küchenedition", "kapitel:BILDER"),
    MenuePunkt(Symbol.TEILEN, "Teilen & Sichern", "Als Datei weitergeben", "kapitel:TEILEN"),
    MenuePunkt(Symbol.PFEILE, "Abgleich", "Über die FRITZ!Box", "kapitel:ABGLEICH"),
    MenuePunkt(Symbol.ZAHNRAD, "Einstellungen", "Aussehen und Schrift", Ziele.EINSTELLUNGEN),
    MenuePunkt(Symbol.BAUM, "Über Rezeptgold", "Kostenlos und offline", "kapitel:UEBER"),
)

/** Liste aller Funktionen (Mehr-Menü). */
@Composable
internal fun MehrInhalt(navi: Navi) {
    val magazin = design.oberflaeche == Oberflaeche.MAGAZIN
    menuePunkte.forEach { p ->
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { navi.gehe(p.ziel) }
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!magazin) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(N.karte), contentAlignment = Alignment.Center) {
                    SymbolBild(p.symbol, N.akzent, groesse = 22.dp)
                }
                Spacer(Modifier.width(14.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(p.titel, style = nt(if (magazin) 21.sp else 18.sp, fett = true, titel = magazin))
                Spacer(Modifier.height(2.dp))
                Text(p.text, style = nt(15.sp, farbe = N.matt), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            SymbolBild(Symbol.WEITER, N.matt, groesse = 18.dp)
        }
        NeuLinie()
    }
}
