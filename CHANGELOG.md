# Changelog

Alle nennenswerten Änderungen an NexaTerm werden in dieser Datei festgehalten.

Das Format basiert auf [Keep a Changelog](https://keepachangelog.com/de/1.1.0/),
und dieses Projekt folgt [Semantic Versioning](https://semver.org/lang/de/).

## [Unreleased]

### Planned (MVP — Woche 1-8)
- iOS SwiftUI + SwiftTerm Terminal
- SSH Client
- Claude Slash-Command Autocomplete
- Anthropic Remote-Control QR-Pairing (Feb 2026) Unterstützung

### Planned (v1 — Monat 3-4)
- Mosh Integration
- Multi-Tab Support
- Android (Jetpack Compose + Termux-View-Fork)
- Stream-JSON-Widgets für Todos/Diffs/Tool-Calls

### Planned (v2 — Monat 6+)
- Agent-Dashboard über alle VPS/Workstations (Tailscale-aware)
- KI-CLI-Switcher (Claude / Gemini / Codex / Aider)
- Web-PWA
- WatchOS Companion

## [0.1.0] - 2026-04-18

### Added
- Initiales Konzept-Scaffolding (Pre-Implementation)
- Repo-Struktur: `apps/mobile/`, `apps/backend/`, `packages/shared/`, `docs/`
- Master-Konzept unter `docs/concept-2026-04-18.md`
- README mit Plattform-Support-Plan: iOS 26+ (Liquid Glass, SwiftUI), iPadOS 26+ (Stage Manager), Android 16+ (Material 3 Expressive)
- Architektur-Entscheidung: SSH/Mosh-First Thin Client (Apple Guideline 2.5.2 compliant)
- Roadmap definiert (MVP / v1 / v2)
- Credits & Inspiration: Blink Shell, SwiftTerm, Termux, Anthropic Claude Code
- Lizenz-Plan: Dual (Kern MIT, Premium proprietär)
