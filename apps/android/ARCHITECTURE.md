# Android Architecture

## Layer-Diagramm

```
+---------------------------------------------------------------+
|                  Jetpack Compose UI Layer                      |
|                                                                |
|  TerminalScreen  SessionTabsBar  ThemeEditorScreen  HostsScreen|
|       |               |                  |             |       |
+-------v---------------v------------------v-------------v-------+
|                     ViewModels (State Holders)                  |
|    TerminalSessionVM   TabsVM   ThemeVM   HostRepositoryVM      |
+-------------------------------------------------------------+---+
|                                                              |
|          SessionManager (Coroutines, Flow<SessionState>)     |
|              |                      |                         |
|              v                      v                         |
|      TerminalSession          TerminalSession (N)             |
|   (PTY + TermuxView)       (pro Tab eine Instanz)             |
|              |                                                |
|              v                                                |
|       SshjClient (sshj-ChannelShell, Coroutines)              |
|              |                                                |
+--------------+------------------------------------------------+
               v
         Netzwerk (SSH/Mosh zu Remote VPS)
```

## Terminal-Canvas

**Entscheidung:** Fork von `com.termux.view.TerminalView` + `terminal-emulator`
(Apache-2 kompatibel; Termux selbst ist GPL-3, aber `terminal-emulator`
und `terminal-view` Module sind MIT seit Termux 0.118).

**Wrapping in Compose:** `AndroidView { TermuxTerminalView(...) }` in
`TerminalCanvas.kt`. Wir geben das Ding nicht direkt frei — alle Events
(Key-Input, Scroll, Touch) laufen durch eigene Dispatcher, damit wir:
1. stream-json-Overlay als Compose ueberlagern koennen
2. Hardware-Keyboard-Chords abfangen (Ctrl-Prefix fuer tmux)
3. Theme-Changes sofort live-apply
4. Copy/Paste-Bridge zu `ClipboardManager` (Android-nativ, nicht Termux-Custom)

**Warum nicht xterm.js im WebView?** Latenz bei grossen Scrollback-Buffern
messbar schlechter, und WebView heizt die CPU. Termux-View ist eine native
Canvas-Implementation, Grapheme-korrekt, optimiert fuer Scroll auf
Mittelklasse-Geraete.

## SSH-Layer: sshj

**Library:** `com.hierynomus:sshj` (Apache-2).

Warum nicht JSch? JSch ist tot (last release 2018), kein ED25519, keine
Curve25519-Key-Exchange. sshj hat:
- ED25519 via BouncyCastle
- Modern KEX (curve25519-sha256, diffie-hellman-group-exchange-sha256)
- HMAC-SHA2 ohne Patch
- Known-Hosts-Parsing (inkl. hashed entries)
- PKCS11-Agent-Forwarding-API

**Threading:** sshj selbst ist blockierend. Wir wrappen in
`withContext(Dispatchers.IO)` + Coroutine-Flows. `ChannelShell.getInputStream()`
wird in einem `Flow<ByteArray>` konsumiert und an die Terminal-Engine gereicht.

**Key-Storage:** `androidx.security:security-crypto`
(`EncryptedSharedPreferences`) fuer Passphrases und Private-Keys, gebacken
durch Keystore/StrongBox.

## Session-Manager

- Jede Session ist ein `TerminalSession` (eigene Coroutine-Scope).
- `SessionManager` haelt `List<TerminalSession>` + aktive Tab-ID.
- Tabs sind Compose-State (`mutableStateListOf`), UI bindet via
  `collectAsState`.
- Lebenszyklus: bleibt am Leben ueber `ViewModelScope`, nicht Activity-Scope
  — wir halten Sessions ueber Config-Changes (Rotation, Dark-Mode-Toggle).
- Background: Foreground-Service bei aktiver SSH-Connection, sonst killt
  Android nach 30s (Battery Saver / Doze).

## Material You Dynamic Colors

- `dynamicDarkColorScheme(context)` / `dynamicLightColorScheme(context)`
  auf Android 12+ (API 31).
- Fallback: unsere eigene Brand-Palette (`FallbackDarkColorScheme`).
- User kann im Theme-Editor zwischen "System Dynamic", "Custom Light",
  "Custom Dark", "Tokyo Night", "Solarized" waehlen.
- Theme wird als `ThemeConfig` in DataStore persistiert; Terminal-Canvas
  bekommt ANSI-16 + XTerm-256 Palette separat injiziert (nicht aus
  ColorScheme abgeleitet — Terminal-Farben sind eigene Kategorie).

## Hardware-Keyboard

Siehe `KEYBINDINGS.md`. Kernpunkte:
- `onKeyEvent` auf Root-Composable (kein Modifier-Chain-Bug).
- Chord-Resolver haelt State fuer tmux-Prefix (Strg+B). Nach Prefix wird
  naechster Key als tmux-Command interpretiert, nicht an Shell weitergeleitet.
- Cmd/Meta-Taste (auf Chromebooks + externen Tastaturen) wird zu Ctrl
  gemapped wenn `treatMetaAsCtrl` aktiv.
- Esc-Mapping: Capslock->Esc ueber Input-Method-Override (nur wenn User es
  explizit aktiviert, keine Root-noetig aber Settings-Tile).

## Stream-JSON-Overlay

- `StreamJsonParser` kriegt `Flow<String>` (Zeilen vom SSH-Shell-Stdout).
- Erkennt stream-json wenn Zeile mit `{"type":` anfaengt und valides JSON.
- Parst zu `ClaudeEvent`, emittiert als `Flow<ClaudeEvent>`.
- Overlay-Compose rendert: TodoWidget (TodoWrite), DiffCard (Edit/Write),
  ToolCallCard (Bash/Grep/Glob), ThinkingBubble (thinking).
- Bei unknown `type`: faellt auf Text-Rendering zurueck, normale ANSI-Anzeige.

## Abhaengigkeits-Grenzen

- `ui/*` kennt nur ViewModels und Compose-State.
- `session/*` kennt nur `ssh/*` + Flows.
- `ssh/*` kapselt sshj, exponiert nur `Flow<ByteArray>` + `suspend fun write`.
- `claude/*` ist pure parsing, keine UI/IO.
- `data/*` ist DataStore + Encrypted-Prefs.

Keine zirkulaeren Deps. `claude/` kann `session/` NICHT referenzieren
(Overlay haengt sich im UI-Layer an).

## Tests (geplant)

- `StreamJsonParserTest` — Golden-Files mit echten stream-json-Logs
- `TerminalSessionTest` — fake SSH-Stream, pruef PTY-Byte-Forwarding
- `HardwareKeyboardResolverTest` — Chord-State-Machine
- `ThemeConfigTest` — DataStore Serde

## Offene Entscheidungen

- Mosh: eigener NDK-Port oder `mosh-android` forken? (erst Phase 2)
- Foreground-Service-Notification: "Claude Code Session active" Stil oder
  minimal? Abhaengig von User-Feedback.
- Biometric unlock fuer Key-Zugriff (BiometricPrompt) — MVP ja/nein?
