# Architecture Decisions

Lebendige ADR-Liste. Neueste oben.

## ADR-001 (2026-04-18): Native statt React Native / Flutter

**Status:** Accepted
**Context:** Wir koennten mit React Native + xterm.js im WebView alles cross-platform bauen.
**Decision:** Wir gehen nativ: SwiftUI + SwiftTerm auf iOS, Jetpack Compose + Termux-View-Fork auf Android.
**Consequences:**
- + Premium-Feeling (Liquid Glass, Material 3 Expressive)
- + Bessere Terminal-Rendering-Performance
- - Doppelter UI-Code-Aufwand
- - Android-Release kommt spaeter

## ADR-002 (2026-04-18): SSH/Mosh-First, kein Local-Interpreter

**Status:** Accepted
**Context:** Apple hat 2026 verschaerft gegen Apps mit on-device Code-Execution durchgegriffen (Replit, Vibecode, Anything entfernt).
**Decision:** Wir bauen einen SSH/Mosh-First-Client. Claude Code laeuft IMMER auf Remote (VPS oder Desktop). Kein Node/Python/WASM im Bundle.
**Consequences:**
- + Kein App-Store-Risiko
- + Simpler Build
- - User muss VPS/Tailscale-Setup haben
- - Keine Offline-Faehigkeit

## ADR-003 (2026-04-18): Stream-JSON Parser als Layer 2

**Status:** Accepted
**Context:** Wir wollen Claude-spezifische Native-Widgets (Todos, Diffs). Das koennten wir im Terminal-Pane als ANSI-Escape-Magie machen oder als Out-of-Band-Overlay.
**Decision:** User startet `claude --output-format stream-json`, wir sniffen die JSON-Lines und rendern NEBEN dem Terminal-Pane ein Overlay. Terminal bleibt pure Text.
**Consequences:**
- + Clean Separation
- + Graceful degradation bei unbekannten Events
- - User muss Flag kennen (wir launchen claude mit Auto-Flag wenn Host-Config es sagt)

## ADR-004 (2026-04-18): Shared Types in TypeScript, nicht in Swift/Kotlin

**Status:** Accepted
**Context:** Wir brauchen konsistente Schemas (HostConfig, stream-json).
**Decision:** Source of Truth ist `packages/shared` (TypeScript). Swift/Kotlin werden generiert via `ts-to-swift` und `kotlinx-serialization-json`.
**Consequences:**
- + Eine Quelle
- - Build-Step noetig vor nativen Builds (aber nicht bei jedem Commit)

## ADR-005 (geplant): Lizenz und Business-Model

**Status:** Open
**Kandidaten:**
- (a) Dual: Kern MIT, Pro-Features closed
- (b) Einmal-Kauf 14.99 USD wie Prompt 3
- (c) Freemium wie Termius (15/mo)

Entscheidung spaeter, sobald MVP kurz vor TestFlight ist.
