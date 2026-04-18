<!-- Hero banner -->
<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/banner-dark.svg">
    <img alt="NexaTerm" src="docs/assets/banner.svg" width="100%">
  </picture>
</p>

<p align="center">
  <b>A native SSH + Mosh client for iOS, iPadOS and Android.</b><br>
  First-class rendering for <code>claude --output-format stream-json</code>, tmux-aware, Tailscale-friendly.
</p>

<p align="center">
  <a href="https://github.com/schenkei-code/nexa-term/stargazers"><img src="https://img.shields.io/github/stars/schenkei-code/nexa-term?style=for-the-badge&logo=github&color=7C3AED&labelColor=0B0B12" alt="Stars"></a>
  <a href="https://github.com/schenkei-code/nexa-term/network/members"><img src="https://img.shields.io/github/forks/schenkei-code/nexa-term?style=for-the-badge&logo=github&color=22D3EE&labelColor=0B0B12" alt="Forks"></a>
  <a href="LICENSE"><img src="https://img.shields.io/github/license/schenkei-code/nexa-term?style=for-the-badge&color=A78BFA&labelColor=0B0B12" alt="License"></a>
  <a href=".github/workflows/ios.yml"><img src="https://img.shields.io/github/actions/workflow/status/schenkei-code/nexa-term/ios.yml?style=for-the-badge&label=iOS%20build&logo=apple&color=F472B6&labelColor=0B0B12" alt="iOS build"></a>
  <a href=".github/workflows/android.yml"><img src="https://img.shields.io/github/actions/workflow/status/schenkei-code/nexa-term/android.yml?style=for-the-badge&label=Android%20build&logo=android&color=34D399&labelColor=0B0B12" alt="Android build"></a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/iOS-26%2B-0B0B12?style=flat-square&logo=apple&logoColor=white">
  <img src="https://img.shields.io/badge/iPadOS-26%2B-0B0B12?style=flat-square&logo=apple&logoColor=white">
  <img src="https://img.shields.io/badge/Android-16%2B-0B0B12?style=flat-square&logo=android&logoColor=34D399">
  <img src="https://img.shields.io/badge/SwiftUI-FA7343?style=flat-square&logo=swift&logoColor=white">
  <img src="https://img.shields.io/badge/Jetpack%20Compose-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white">
  <img src="https://img.shields.io/badge/FastAPI-009485?style=flat-square&logo=fastapi&logoColor=white">
  <img src="https://img.shields.io/badge/Tailscale-242424?style=flat-square&logo=tailscale&logoColor=white">
</p>

---

## Table of Contents

- [Why NexaTerm?](#why-nexaterminal-go)
- [Features](#features)
- [Demo](#demo)
- [Architecture](#architecture)
- [Quick Start](#quick-start)
- [iOS Setup](#ios-setup)
- [Android Setup](#android-setup)
- [Backend / Self-Hosting](#backend--self-hosting)
- [Comparison](#comparison)
- [Tech Stack](#tech-stack)
- [Roadmap](#roadmap)
- [FAQ](#faq)
- [Contributing](#contributing)
- [License](#license)

---

## Why NexaTerm?

> [!NOTE]
> Blink Shell is excellent. Termius has cloud sync. Prompt is polished. But none of them are **AI-CLI-first**.

NexaTerm is built for the era where your real dev environment is a VPS running `tmux + claude + gemini + aider` — and your phone is the pane of glass. It is:

- **Native SwiftUI + Jetpack Compose** — not a WebView wrapper, not Electron, not a React-Native shim. Liquid Glass on iOS 26, Material 3 Expressive on Android 16.
- **Stream-JSON aware** — it parses the structured output from modern agent CLIs and renders tool calls, todos, diffs, thinking traces and usage as native cards over the terminal surface.
- **Mosh-resilient** — your session survives subway tunnels, airplane mode and IP changes. tmux on the VPS, Mosh on the wire, smooth on the screen.
- **Tailscale-friendly** — point it at a tailnet host, authenticate with your tailnet identity, never expose SSH to the public internet.
- **Self-hostable backend** — an optional FastAPI bridge gives you per-user isolated Docker containers with `tmux`, `claude`, `gemini`, `codex` pre-installed. BYO API keys, zero vendor lock-in.

---

## Features

<table>
<tr><td width="50%" valign="top">

### Terminal core
- SwiftTerm (iOS) / Termux-view fork (Android)
- 24-bit color, UTF-8, wide chars, ligatures
- Hardware keyboard first — Caps Lock as Esc, tmux chord handling, arrow-key-in-Vim sanity
- Per-host profile: font, theme, scroll-back, paste-bracket
- Split panes, multi-tab, tmux passthrough

</td><td width="50%" valign="top">

### Agent rendering
- Line-delimited JSON parser for `claude --output-format stream-json`
- Native cards for `tool_use`, `tool_result`, `thinking`, `assistant`, `system`, `result`
- Auto-detects when an agent CLI is running — no flag to remember
- Slash-command autocomplete for known CLIs
- Usage/cost ticker, model badge, session id

</td></tr>
<tr><td valign="top">

### Connectivity
- SSH via libssh2 / Citadel (pure-Swift) / Android JSch fallback
- Mosh (iOS: vendored fork, Android: termux-mosh)
- ED25519 keys stored in Secure Enclave / Android Keystore
- Known-hosts pinning, agent forwarding, jump-host chains
- Tailnet-first: browse your tailnet, not the public DNS

</td><td valign="top">

### Self-hosting
- FastAPI backend spins a Docker container per user
- `tmux`, `claude`, `gemini`, `codex`, `aider` pre-baked
- WebSocket stream (xterm.js compatible) — works with any client
- Fly.io / Hostinger deploy manifests included
- BYO API keys, keys never touch the backend

</td></tr>
</table>

---

## Demo

> [!TIP]
> Short looping demos (GIF / MP4) live in `docs/assets/`. Swap these placeholders once you record the first sessions.

<p align="center">
  <img src="docs/assets/demo-ios.gif" alt="iOS demo" width="32%">
  <img src="docs/assets/demo-ipad.gif" alt="iPad demo" width="32%">
  <img src="docs/assets/demo-android.gif" alt="Android demo" width="32%">
</p>

<details>
<summary><b>What you are looking at</b></summary>

1. SSH into a tailnet VPS, attach to a persistent `tmux` session.
2. Kick off `claude --output-format stream-json` inside tmux.
3. Watch the terminal pane scroll raw text while an overlay of native cards renders every tool call, todo update and diff.
4. Detach, lock the phone, come back 20 minutes later — Mosh reconnects, tmux state is right where you left it.

</details>

---

## Architecture

```
 ┌──────────────────────────────┐          ┌──────────────────────────────┐
 │  iOS / iPadOS / Android app  │  SSH /   │  Your VPS (or your Mac)      │
 │                              │  Mosh    │                              │
 │  SwiftUI / Compose shell     │◄────────►│  sshd                        │
 │  SwiftTerm / termux-view     │          │   └─ tmux                    │
 │  StreamJSON overlay          │          │        └─ claude, gemini,    │
 │  Tailscale, Secure Enclave   │          │           codex, aider, zsh  │
 └───────────────┬──────────────┘          └──────────────────────────────┘
                 │
                 │  (optional) WebSocket
                 ▼
 ┌──────────────────────────────┐
 │  Self-hosted bridge          │
 │  FastAPI + Docker per user   │
 │  xterm.js-compatible stream  │
 └──────────────────────────────┘
```

See [`docs/concept-2026-04-18.md`](docs/concept-2026-04-18.md) for the full design doc, [`docs/backend-architecture.md`](docs/backend-architecture.md) for the bridge, and [`docs/decisions.md`](docs/decisions.md) for ADRs.

---

## Quick Start

```bash
git clone https://github.com/schenkei-code/nexa-term.git
cd nexa-term

# Shared TypeScript types (parser schemas, host-config shape)
npm install
npm run shared:build
```

Pick the target you care about and jump to its setup section below.

---

## iOS Setup

Requirements:

- macOS 15+ with Xcode 16.3+
- [Tuist](https://tuist.io) 4.x (the project uses Tuist manifests)
- An Apple Developer account if you want to run on-device

```bash
cd apps/ios
tuist install          # resolve SwiftTerm + Citadel via SwiftPM
tuist generate         # writes MobileTerminal.xcodeproj
open MobileTerminal.xcworkspace
```

Hit ⌘R. Simulator defaults to iPhone 17 Pro on iOS 26.

<details>
<summary><b>Manual Xcode path (no Tuist)</b></summary>

Create a fresh "App" project in Xcode, drop the contents of `apps/ios/MobileTerminal/` in, and add these SwiftPM dependencies:

- `https://github.com/migueldeicaza/SwiftTerm`
- `https://github.com/orlandos-nl/Citadel`

</details>

Run tests: `tuist test` or ⌘U in Xcode.

---

## Android Setup

Requirements:

- JDK 21
- Android Studio Narwhal+ with Android SDK 36 (Android 16)
- An Android device or emulator on API 34+

```bash
cd apps/android
./gradlew :app:assembleDebug
./gradlew :app:installDebug   # deploys to the first connected device
```

See [`apps/android/ARCHITECTURE.md`](apps/android/ARCHITECTURE.md) for module boundaries and [`apps/android/KEYBINDINGS.md`](apps/android/KEYBINDINGS.md) for the keymap.

---

## Backend / Self-Hosting

The backend is optional. You only need it if you want the per-user Docker container model (for example, to hand accounts out to teammates or run a hosted service).

```bash
cd backend
cp .env.example .env
docker compose up --build
```

Default port: `8080`. WebSocket endpoint is xterm.js-compatible so any browser terminal can also attach.

Deploy recipes:

- **Fly.io** — see [`backend/fly.toml`](backend/fly.toml)
- **Hostinger VPS** — see [`docs/deployment-hostinger.md`](docs/deployment-hostinger.md)
- **Your own Docker host** — `docker-compose.yml` is the source of truth

API keys (Anthropic, OpenAI, etc.) are **never** stored by the backend. Users paste them into their own container volume after first login.

---

## Comparison

| Feature                                | NexaTerm | Blink Shell | Termius | Prompt 3 | Shell Fish |
|----------------------------------------|:---------------:|:-----------:|:-------:|:--------:|:----------:|
| Native SwiftUI / Compose (no WebView)  | Yes             | Partial     | No      | Yes      | Yes        |
| Open source                            | **MIT**         | GPL-3       | No      | No       | No         |
| Mosh                                   | Yes             | Yes         | No      | No       | No         |
| stream-json agent rendering            | **Yes**         | No          | No      | No       | No         |
| Agent-CLI switcher (claude/gemini/...) | **Yes**         | No          | No      | No       | No         |
| Tailnet-native host picker             | Yes             | Manual      | Manual  | Manual   | Manual     |
| Self-hosted backend                    | Yes             | No          | Cloud   | No       | No         |
| Liquid Glass (iOS 26)                  | Yes             | No          | No      | Partial  | No         |
| Material 3 Expressive (Android 16)     | Yes             | —           | Yes     | —        | —          |

---

## Tech Stack

<p>
  <img src="https://img.shields.io/badge/Swift-FA7343?style=flat-square&logo=swift&logoColor=white">
  <img src="https://img.shields.io/badge/SwiftUI-0A84FF?style=flat-square&logo=swift&logoColor=white">
  <img src="https://img.shields.io/badge/Kotlin-7F52FF?style=flat-square&logo=kotlin&logoColor=white">
  <img src="https://img.shields.io/badge/Jetpack%20Compose-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white">
  <img src="https://img.shields.io/badge/Python-3776AB?style=flat-square&logo=python&logoColor=white">
  <img src="https://img.shields.io/badge/FastAPI-009485?style=flat-square&logo=fastapi&logoColor=white">
  <img src="https://img.shields.io/badge/TypeScript-3178C6?style=flat-square&logo=typescript&logoColor=white">
  <img src="https://img.shields.io/badge/Docker-2496ED?style=flat-square&logo=docker&logoColor=white">
  <img src="https://img.shields.io/badge/Tailscale-242424?style=flat-square&logo=tailscale&logoColor=white">
  <img src="https://img.shields.io/badge/Mosh-E94E77?style=flat-square">
  <img src="https://img.shields.io/badge/tmux-1BB91F?style=flat-square&logo=tmux&logoColor=white">
</p>

- **iOS / iPadOS** — SwiftUI, SwiftTerm, Citadel (pure-Swift SSH), Secure Enclave
- **Android** — Jetpack Compose, Material 3, termux-view fork, Android Keystore
- **Backend** — FastAPI + Docker-in-Docker, per-user volumes, WebSocket bridge
- **Shared** — TypeScript types for the stream-json schema, host-config shape, SSH-config shape

---

## Roadmap

- **v0.1 — MVP (Weeks 1–8)** · iOS SwiftUI + SwiftTerm + SSH + slash-command autocomplete
- **v1.0 — Multi-platform (Months 3–4)** · Mosh, multi-tab, Android GA, stream-json overlay on both platforms
- **v2.0 — Swarm (Month 6+)** · Agent dashboard across all your hosts, one-tap CLI switcher, Web PWA, watchOS companion

Track progress in [`CHANGELOG.md`](CHANGELOG.md) and the GitHub Projects board.

---

## FAQ

<details>
<summary><b>Why not just use an existing SSH client?</b></summary>

Existing mobile SSH clients treat agent CLI output as a wall of text. NexaTerm parses the structured stream and renders it as UI — so a 400-line diff from an agent becomes a collapsible diff card, a long tool-use trace becomes a tappable card stack, and token/cost data shows up in the status bar. It is still a full SSH client underneath.

</details>

<details>
<summary><b>Do I have to be on iOS 26 / Android 16?</b></summary>

Older versions are on the roadmap. The MVP targets the newest OS because Liquid Glass (iOS 26) and Material 3 Expressive (Android 16) are the design systems this project ships with. A compat layer for iOS 17+ is planned for v1.1.

</details>

<details>
<summary><b>Is my private key safe?</b></summary>

Keys never leave the device. iOS stores them in Secure Enclave, Android in the hardware-backed Keystore. The optional self-hosted backend never sees your keys or your API tokens.

</details>

<details>
<summary><b>Do you phone home?</b></summary>

No analytics, no telemetry, no crash reporting to a third party. Period. If you run the self-hosted bridge, you control the logs.

</details>

<details>
<summary><b>Can I use it without any AI CLI?</b></summary>

Yes. It is a great SSH + Mosh client even if you never install `claude` or `gemini`. The stream-json overlay only activates when one of those CLIs is detected.

</details>

<details>
<summary><b>Commercial use?</b></summary>

MIT licensed. Fork it, rebrand it, ship it. If you use it commercially a credit in your about screen is appreciated but not required.

</details>

---

## Contributing

PRs welcome. Please read [`CONTRIBUTING.md`](CONTRIBUTING.md) and [`CODE_OF_CONDUCT.md`](CODE_OF_CONDUCT.md) first.

- Bug? File a [bug report](.github/ISSUE_TEMPLATE/bug_report.md).
- Idea? Open a [feature request](.github/ISSUE_TEMPLATE/feature_request.md).
- Security issue? See [`SECURITY.md`](SECURITY.md).

---

## License

[MIT](LICENSE) © Dominik Schenkel.

---

<p align="center">
  <sub>Built for the dev who lives in tmux and commutes on the U-Bahn.</sub>
</p>
