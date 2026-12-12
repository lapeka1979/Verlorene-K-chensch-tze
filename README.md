# Rezeptgold

(früher „Verlorene Küchenschätze“; der Paketname `de.kuechenschaetze.app` bleibt gleich, damit Updates über die alte Version installiert werden können.)

Android-App für Familienrezepte im Stil eines alten Lederbuchs.
Kostenlos, ohne Werbung, ohne Konto, komplett offline.

## APK aufs Handy holen (ohne selbst zu bauen)

Bei jeder Änderung baut GitHub automatisch eine fertige APK.

1. Im Repo oben auf **Actions** tippen und den obersten grünen Lauf „APK bauen“ öffnen.
2. Unten bei **Artifacts** auf `Rezeptgold-APK-…` tippen. Es lädt eine ZIP-Datei.
3. ZIP öffnen, die `.apk` darin antippen und installieren
   (beim ersten Mal „Installation aus dieser Quelle erlauben“ bestätigen).

Sobald Änderungen in `main` sind, gibt es die APK zusätzlich unter **Releases**
direkt als `.apk` (ohne ZIP).

Alle APKs sind mit demselben Schlüssel signiert (`app/debug.keystore`),
daher lassen sich neue Versionen einfach über die alte installieren.
Nur eine selbst am PC gebaute Version muss vorher einmal deinstalliert werden.

## Technik

- Schriften Cinzel, Cinzel Decorative und EB Garamond liegen in der App (SIL Open Font License, siehe `docs/lizenzen/`)

- Kotlin, Jetpack Compose, Package `de.kuechenschaetze.app`
- minSdk 30, Ziel Android 15 (SDK 35)
- Room-Datenbank für Rezepte und Zutaten (nur auf dem Gerät), Fotos im privaten App-Speicher
- Texterkennung: `com.google.mlkit:text-recognition` (gebündeltes Modell, keine Play-Dienste nötig);
  der Statistik-Dienst von ML Kit ist im Manifest entfernt

## Was die App kann

- **Intro und Outro:** Kerzenlicht, wachsender Çınarbaum, Abschiedsgruß beim Beenden
- **Buch:** Ledereinband, aufklappender Deckel, Inhaltsverzeichnis als Hauptmenü
- **I Rezepte:** anlegen, ansehen, bearbeiten, löschen; Kategorien, Suche, Fotos;
  Originalschutz (Ändern/Löschen nur mit doppelter Bestätigung oder als Kopie);
  Zwischenüberschriften und verschiebbare Zutaten; beim Speichern wird automatisch die
  Pracht-PDF unter `Downloads/Rezeptgold` abgelegt (ältere Fassung wird ersetzt)
- **Rezept aus Foto oder Text:** Rezeptseite fotografieren (Kamera, Galerie, mehrere Seiten oder
  aus anderen Apps geteilt) oder Text einfügen (z. B. Videobeschreibung). Die Seite wird erkannt,
  gerade gezogen, zugeschnitten und aufgehellt, dann auf dem Gerät gelesen (ML Kit mit eingebautem
  Modell, ohne Netz). Zutaten werden in Menge/Einheit/Zutat zerlegt (Einheiten vereinheitlicht,
  Pfund → g, türkische Maße wie su bardağı → ml), Back-/Garangaben erkannt. Unsichere Wörter sind
  rot markiert, beim Verbessern zeigt ein Ausschnitt die Stelle im Foto. Bereiche per Finger
  markieren (mehrere Rezepte auf einer Seite), Stapel-Import vieler Fotos, Originalseite wird beim
  Rezept und in der Prachtedition aufbewahrt. Korrekturen lernt die App für das nächste Mal.
- **II Zutatenrechner:** nach Personen oder nach vorhandener Zutat; Eier-Rundung wählbar;
  Sortierung; g/kg und ml/l werden passend umgestellt
- **III Bilder & Druck:** Fotos aus Galerie oder Kamera (nur auf dem Gerät);
  PDF als Pracht- oder Küchenedition, einzeln oder als ganzes Buch
- **IV Teilen & Sichern:** `.kuchenschatz`-Dateien (ZIP mit Rezepten und Fotos) sichern,
  teilen und einlesen; vor dem Einlesen Konfliktprüfung mit eigener Entscheidung
- **V Abgleich:** auf Knopfdruck mit der FRITZ!Box (FTP auf den FRITZ!Box-Speicher im Heimnetz),
  Rot/Grün-Ampel, Konflikte wählbar, nie automatisch

## Datenschutz

Keine Werbung, kein Konto, keine Cloud. Die einzige Berechtigung ist „Netzwerk“,
und die wird nur beim Abgleich mit der eigenen FRITZ!Box benutzt.
Die FRITZ!Box-Zugangsdaten werden nicht in Android-Sicherungen übernommen.

## Tests

`./gradlew testDebugUnitTest` – läuft auch automatisch bei jedem Build auf GitHub
(Mengen, Zutatenrechner, Dateiformat, Import-Prüfung, Abgleich).
