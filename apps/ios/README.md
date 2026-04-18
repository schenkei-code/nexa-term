# NexaTerminal Go (iOS / iPadOS)

Native SwiftUI client for NexaTerminal Go. Target: iOS 26+ (Liquid Glass).

> The Xcode target name remains `MobileTerminal` as an internal code identifier.
> User-facing strings use "NexaTerminal Go".

## Project layout

```
apps/ios/
  Project.swift                 # Tuist manifest (generates MobileTerminal.xcodeproj)
  Tuist/
    Config.swift                # Tuist config
    Package.swift               # SwiftPM mirror for Tuist's dependency-resolver
  MobileTerminal/
    App/
      MobileTerminalApp.swift   # @main entry
      RootView.swift            # Liquid-Glass tab container
      AppEnvironment.swift      # DI container
    Features/
      Sessions/                 # Active terminal tabs
        SessionsTabView.swift
        SessionView.swift
        SessionViewModel.swift
      Hosts/                    # SSH host book
        HostsTabView.swift
        HostEditView.swift
        HostStore.swift
      Agents/                   # Claude / CLI agent dashboard (stub)
        AgentsTabView.swift
      Settings/
        SettingsTabView.swift
    Terminal/
      SwiftTermView.swift       # SwiftTerm UIViewRepresentable
      TerminalTheme.swift
    SSH/
      SSHSession.swift          # Citadel-backed SSH client
      SSHConfig.swift           # Host + credential model
      KeyStore.swift            # Secure-Enclave key handling
    Keyboard/
      KeyboardAccessoryView.swift
      HardwareKeyboardModifier.swift
      KeyChordResolver.swift    # tmux Ctrl+A prefix chord handling
    Claude/
      StreamJSONParser.swift    # claude --output-format stream-json
      StreamJSONEvent.swift
    Design/
      LiquidGlassTabBar.swift
      GlassStyles.swift
      Haptics.swift
    Resources/
      Info.plist
      Assets.xcassets/
  MobileTerminalTests/
    StreamJSONParserTests.swift
    KeyChordResolverTests.swift
```

## Build (when we actually start)

```bash
# install tuist once
curl -Ls https://install.tuist.io | bash

# from apps/ios/
tuist install       # resolves SwiftTerm + Citadel via SwiftPM
tuist generate      # writes MobileTerminal.xcodeproj
open MobileTerminal.xcworkspace
```

Manual fallback (if we drop Tuist): the source files are plain `.swift`, drop them into a new Xcode "App" template and add the SwiftPM deps below.

## Dependencies (SwiftPM)

- `migueldeicaza/SwiftTerm` — terminal engine
- `orlandos-nl/Citadel` — pure-Swift SSH client built on swift-nio-ssh
- `apple/swift-nio` — transitive

## Status

Skeleton committed. No real Xcode invocation, no builds, no network calls. Everything here is source-only; the project is intended to be opened on a Mac.

See `../../docs/concept-2026-04-18.md` section 3 for tech-stack rationale and section 8 for the week-by-week plan this scaffold supports.
