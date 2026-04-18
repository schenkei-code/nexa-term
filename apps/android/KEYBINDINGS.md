# Hardware Keyboard — Android

Externes Bluetooth-/USB-Keyboard ist primaerer Eingabeweg auf Tablets und
Foldables. Software-Keyboard ist Fallback.

## Basis-Shortcuts

| Shortcut | Aktion |
|---|---|
| Ctrl+C | SIGINT (an Shell weitergeleitet) |
| Ctrl+D | EOF |
| Ctrl+Z | SIGTSTP |
| Ctrl+L | Clear |
| Esc | ESC-Byte |
| Tab | Tab / Autocomplete |
| Shift+Enter | literal newline (ohne submit) |
| Pfeiltasten | Shell-History / Cursor |

## App-Ebene

| Shortcut | Aktion |
|---|---|
| Ctrl+Alt+T | Neuer Tab (neue Session) |
| Ctrl+Alt+W | Tab schliessen |
| Ctrl+Alt+Tab | Naechster Tab |
| Ctrl+Alt+Shift+Tab | Vorheriger Tab |
| Ctrl+Alt+1..9 | Tab N springen |
| Ctrl+K | Command-Palette (Fuzzy-Search Hosts/Commands) |
| Ctrl+, | Settings |
| Ctrl+Shift+T | Theme-Editor oeffnen |
| Ctrl+Shift+F | Search-in-Buffer |
| Ctrl+Shift+C | Copy-Selection |
| Ctrl+Shift+V | Paste |
| Ctrl+Shift+K | Scrollback clearen |

## tmux-Prefix (konfigurierbar)

Default-Prefix: `Ctrl+B` (tmux-Default). Alternative via Setting:
`Ctrl+A` (screen-kompatibel).

Nach Prefix wird naechster Key NICHT an Shell geschickt, sondern als
tmux-Command weitergeleitet. Beispiele:

| Prefix + Key | tmux-Aktion |
|---|---|
| Ctrl+B, c | neues Fenster |
| Ctrl+B, n | naechstes Fenster |
| Ctrl+B, p | vorheriges Fenster |
| Ctrl+B, d | detach |
| Ctrl+B, " | Pane horizontal split |
| Ctrl+B, % | Pane vertikal split |
| Ctrl+B, Pfeil | Pane-Focus wechseln |

**Implementierung:** `HardwareKeyboardHandler` haelt
`var prefixArmed: Boolean`. Bei Prefix-Match: `prefixArmed = true` +
konsumiere Event. Naechster KeyEvent: wenn prefixArmed, baue Byte-Sequenz
fuer tmux (0x02 + key-byte) und schicke an Shell; `prefixArmed = false`.
Timeout 2s (kein Prefix-Follower innerhalb → abbrechen).

## Claude-Code-spezifisch

| Shortcut | Aktion |
|---|---|
| Ctrl+Shift+P | Slash-Command-Palette (zeigt `/clear`, `/model`, `/compact`, ...) |
| Ctrl+Shift+M | Toggle stream-json-Overlay an/aus |
| Ctrl+Shift+A | Toggle "Approve-All"-Mode (fuer Auto-Mode) |
| Ctrl+/ | Todo-Widget fokussieren |

## Chord-Support

Android `KeyEvent` liefert MetaState mit allen Modifiern. Unser Resolver:

```kotlin
data class Chord(
  val ctrl: Boolean = false,
  val shift: Boolean = false,
  val alt: Boolean = false,
  val meta: Boolean = false,
  val key: Int,
)
```

Matching ueber `Map<Chord, Action>`. Action ist Sealed-Class:
`SendBytes`, `AppAction(ActionId)`, `TmuxPrefixBegin`, `Ignore`.

## Software-Keyboard Accessory-Row

Wenn Bildschirm-Tastatur sichtbar: Compose-`Row` oberhalb mit:
- Ctrl, Shift, Alt, Meta (toggle, nicht sticky)
- Esc, Tab
- `|`, `/`, `~`, `<`, `>`
- Pfeiltasten kompakt

Gebaut als `TerminalAccessoryRow.kt` (kommt in v1, MVP nur Platzhalter).

## Capslock → Esc

Android hat keinen `/etc/X11/xkb`-Style. Umsetzung:
- In Settings: Toggle "Capslock als Esc behandeln"
- Aktiviert → `MainActivity` fangt `KEYCODE_CAPS_LOCK` in
  `dispatchKeyEvent` ab, wandelt zu `KEYCODE_ESCAPE`, konsumiert Original.
- Funktioniert nur wenn App fokussiert — bei anderen Apps bleibt Capslock.
- Keine Root-Rechte noetig.

## Input-Method vs. Physical Key

Wir nutzen BEIDE Pfade:
- `InputConnection` fuer IME-Input (Software-Keyboard, Autocomplete)
- `onKeyEvent` auf Compose-Root fuer Hardware-Keys

Termux-Terminal-View hat eigenen `InputConnection`-Handler; wir
delegieren an ihn fuer Text-Input, ueberschreiben nur Hardware-Chords
auf Compose-Ebene.
