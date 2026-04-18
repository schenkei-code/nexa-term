# NexaTerminal Go — Android

Jetpack-Compose-Terminal fuer Android 16+ (API 34 Ziel, min SDK 29).
Material 3 Expressive mit dynamischen Farben (Material You), Termux-View-Fork
als Terminal-Canvas, SSH via `sshj`, Multi-Session-Tabs, Theme-Editor.

**Status:** Skelett / pre-implementation. Kein Binary, nur Kotlin-Gerueste
und Docs.

## Module-Layout

```
apps/android/
  settings.gradle.kts
  build.gradle.kts
  gradle.properties
  .gitignore
  README.md
  ARCHITECTURE.md
  KEYBINDINGS.md
  app/
    build.gradle.kts
    src/main/
      AndroidManifest.xml
      kotlin/de/schenkei/mobileterminal/
        MainActivity.kt
        MobileTerminalApp.kt
        ui/
          theme/        # Material You Dynamic Colors
          terminal/     # TerminalCanvas (Termux-View-Fork), Hardware-Keyboard
          tabs/         # Multi-Session-Tabs
          theme_editor/ # Live Theme-Editor
          hosts/        # Host-Liste, Verbindungsauswahl
        ssh/            # sshj-Wrapper
        session/        # SessionManager, TerminalSession (PTY)
        claude/         # stream-json Parser + Widget-Overlay
        data/           # HostConfig, Repository, ThemeConfig
      res/
```

## Build-Voraussetzungen (wenn wir anfangen zu bauen)

- Android Studio Koala+ (2024.1) / Ladybug (2024.2)
- JDK 17
- Android SDK 34 (Android 14), Build-Tools 34.0.0
- Gradle 8.5+
- Kotlin 2.0+ (fuer Compose Compiler Plugin)

## Abhaengigkeiten (geplant)

- `androidx.activity:activity-compose`
- `androidx.compose.bom` 2024.06+
- `androidx.compose.material3:material3`
- `androidx.compose.material3:material3-adaptive`
- `androidx.navigation:navigation-compose`
- `androidx.lifecycle:lifecycle-viewmodel-compose`
- `androidx.datastore:datastore-preferences` (Theme + Host-Config-Storage)
- `androidx.security:security-crypto` (verschluesselte Key-Ablage)
- `com.hierynomus:sshj` 0.38+ (SSH)
- `com.termux:terminal-view` (als Git-Submodule-Fork, GPL-3-kompatibel
  separat gebundled)

## Kein Push

Diese Einrichtung wird nicht committet/gepusht. Sobald Build-Pipeline
laeuft, kommt CI. Vorher: lokal arbeiten.

## Naechste Schritte

1. Android Studio oeffnen: `File > Open > apps/android/`
2. Gradle Sync (laedt Compose BOM + sshj)
3. Termux-Terminal-View-Fork als Git-Submodule addieren:
   `git submodule add https://github.com/termux/termux-app.git third_party/termux`
   (nur `terminal-view`-Modul wird verwendet)
4. `./gradlew :app:assembleDebug`

## Querverweise

- Konzept: `docs/concept-2026-04-18.md` Abschnitt 3 + 5
- Architektur-Entscheidung: `docs/decisions.md` ADR-001, ADR-002, ADR-003
- Shared Types: `packages/shared/src/host-config.ts`, `stream-json.ts`
