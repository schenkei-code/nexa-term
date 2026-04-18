# apps/mobile

Native Clients. Nicht React Native — siehe `docs/concept-2026-04-18.md` Abschnitt 3.

## Struktur (geplant)

```
apps/mobile/
  ios/            # Xcode-Projekt, SwiftUI + SwiftTerm
    MobileTerminal.xcodeproj
    MobileTerminal/
      App.swift
      SessionView.swift
      HostsView.swift
      Terminal/SwiftTermView.swift
      SSH/SSHClient.swift
      Claude/StreamJSONParser.swift
  android/        # Jetpack Compose + Termux-View-Fork
    app/
      src/main/java/com/schenkei/terminal/
        MainActivity.kt
        TerminalScreen.kt
```

## Todo (pre-code)

- [ ] Xcode Projekt manuell anlegen (SwiftUI + iOS 26 Deployment Target)
- [ ] SwiftTerm via SwiftPM addieren (https://github.com/migueldeicaza/SwiftTerm)
- [ ] swift-nio-ssh fuer SSH-Client
- [ ] Mosh-Fork vendoren (wenn Woche 5)
- [ ] Android Studio Projekt (Material 3 Expressive Theme, Compose 1.7+)

Diese Unterordner sind bewusst leer — Xcode und Android Studio generieren sie bei
Init. Wir machen das erst, wenn wir anfangen zu coden (laut Auftrag: kein Init
der schweren SDKs).
