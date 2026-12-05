# Verlorene Küchenschätze

Android-App für Familienrezepte im Stil eines alten Lederbuchs.
Kostenlos, ohne Werbung, ohne Konto, komplett offline.

## APK aufs Handy holen (ohne selbst zu bauen)

Bei jeder Änderung baut GitHub automatisch eine fertige APK.

1. Im Repo oben auf **Actions** tippen und den obersten grünen Lauf „APK bauen“ öffnen.
2. Unten bei **Artifacts** auf `Kuechenschaetze-APK-…` tippen. Es lädt eine ZIP-Datei.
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
- Room-Datenbank für Rezepte und Zutaten (nur auf dem Gerät)

## Stand

- [x] Phase 1: Projekt + automatischer APK-Bau
- [ ] Phase 2: Magisches Buch (Ledereinband, Goldprägung, aufklappender Deckel und Inhaltsverzeichnis sind da; Intro/Outro folgen)
- [x] Phase 3: Rezepte anlegen, ansehen, bearbeiten, löschen, mit Originalschutz
- [ ] Phase 4–8: Rechner, Bilder/PDF, Import/Export, Sync, Tests
