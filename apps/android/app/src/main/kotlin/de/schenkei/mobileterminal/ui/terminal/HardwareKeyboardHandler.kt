package de.schenkei.mobileterminal.ui.terminal

import android.view.KeyEvent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Zentraler Dispatcher fuer Hardware-Keyboard-Events.
 *
 * - [interceptBeforeFocus] wird aus `Activity.dispatchKeyEvent` aufgerufen,
 *   bevor Compose den Fokus entscheidet. Hier fangen wir App-Shortcuts
 *   (Cmd+K, Ctrl+Alt+T, tmux-Prefix-Follower).
 * - [onTerminalKeyEvent] wird vom Terminal-Canvas aufgerufen fuer alle
 *   anderen Keys — liefert Byte-Sequenz fuer die Shell oder `null` wenn
 *   kein Mapping.
 *
 * State:
 *  - [tmuxPrefixArmed] wird true, nachdem User den Prefix gedrueckt hat.
 *    Naechster Key wird als tmux-Command interpretiert.
 *  - [capsLockAsEsc] aus Settings — wenn aktiv, wird CapsLock zu Esc.
 */
class HardwareKeyboardHandler {

    private val _appActions = MutableSharedFlow<AppKeyAction>(extraBufferCapacity = 16)
    val appActions: SharedFlow<AppKeyAction> = _appActions.asSharedFlow()

    private val _prefixArmed = MutableStateFlow(false)
    val tmuxPrefixArmed: StateFlow<Boolean> = _prefixArmed.asStateFlow()

    var capsLockAsEsc: Boolean = false
    var tmuxPrefix: TmuxPrefix = TmuxPrefix.CtrlB
    var treatMetaAsCtrl: Boolean = false

    private var prefixArmedAtMs: Long = 0L
    private val prefixTimeoutMs = 2_000L

    /**
     * True => Event ist konsumiert, weitergeben an NICHTS.
     * False => weiter an Compose / Terminal.
     */
    fun interceptBeforeFocus(event: KeyEvent): Boolean {
        if (event.action != KeyEvent.ACTION_DOWN) return false

        // CapsLock -> Esc, falls aktiviert
        if (capsLockAsEsc && event.keyCode == KeyEvent.KEYCODE_CAPS_LOCK) {
            _appActions.tryEmit(AppKeyAction.InjectBytes(byteArrayOf(0x1B)))
            return true
        }

        // App-Shortcuts (mit Strg+Alt als Prefix, weil Ctrl allein oft
        // an Shell geht)
        if (event.isCtrlPressed && event.isAltPressed) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_T -> { _appActions.tryEmit(AppKeyAction.NewTab); return true }
                KeyEvent.KEYCODE_W -> { _appActions.tryEmit(AppKeyAction.CloseTab); return true }
                KeyEvent.KEYCODE_TAB -> {
                    _appActions.tryEmit(
                        if (event.isShiftPressed) AppKeyAction.PreviousTab else AppKeyAction.NextTab,
                    )
                    return true
                }
                in KeyEvent.KEYCODE_1..KeyEvent.KEYCODE_9 -> {
                    val idx = event.keyCode - KeyEvent.KEYCODE_1
                    _appActions.tryEmit(AppKeyAction.JumpToTab(idx))
                    return true
                }
            }
        }

        if (event.isCtrlPressed && !event.isAltPressed) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_K -> { _appActions.tryEmit(AppKeyAction.CommandPalette); return true }
                KeyEvent.KEYCODE_COMMA -> { _appActions.tryEmit(AppKeyAction.OpenSettings); return true }
            }
        }

        if (event.isCtrlPressed && event.isShiftPressed) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_T -> { _appActions.tryEmit(AppKeyAction.ThemeEditor); return true }
                KeyEvent.KEYCODE_F -> { _appActions.tryEmit(AppKeyAction.SearchBuffer); return true }
                KeyEvent.KEYCODE_P -> { _appActions.tryEmit(AppKeyAction.SlashPalette); return true }
                KeyEvent.KEYCODE_M -> { _appActions.tryEmit(AppKeyAction.ToggleStreamOverlay); return true }
            }
        }

        return false
    }

    /**
     * Wird vom Terminal-Canvas aufgerufen. Gibt Byte-Sequenz zum Senden
     * an Shell zurueck, oder null bei "nicht mein Bier".
     */
    fun onTerminalKeyEvent(event: KeyEvent): ByteArray? {
        if (event.action != KeyEvent.ACTION_DOWN) return null

        // tmux-Prefix-Mode: Armed? Dann folgenden Key zu tmux-Byte-Sequenz
        if (_prefixArmed.value) {
            if (System.currentTimeMillis() - prefixArmedAtMs > prefixTimeoutMs) {
                _prefixArmed.value = false
            } else {
                _prefixArmed.value = false
                return tmuxFollower(event) ?: return null
            }
        }

        // Prefix ausgeloest?
        if (tmuxPrefix.matches(event)) {
            _prefixArmed.value = true
            prefixArmedAtMs = System.currentTimeMillis()
            return ByteArray(0)  // konsumiert, keine Bytes an Shell
        }

        val ctrl = event.isCtrlPressed || (treatMetaAsCtrl && event.isMetaPressed)

        // Ctrl+Letter -> Control-Byte
        if (ctrl && !event.isAltPressed) {
            val code = event.keyCode
            if (code in KeyEvent.KEYCODE_A..KeyEvent.KEYCODE_Z) {
                val ctlByte = (code - KeyEvent.KEYCODE_A + 1).toByte()
                return byteArrayOf(ctlByte)
            }
        }

        // Sondertasten
        return when (event.keyCode) {
            KeyEvent.KEYCODE_ESCAPE -> byteArrayOf(0x1B)
            KeyEvent.KEYCODE_TAB -> byteArrayOf(0x09)
            KeyEvent.KEYCODE_ENTER -> byteArrayOf(0x0D)
            KeyEvent.KEYCODE_DEL -> byteArrayOf(0x7F)
            KeyEvent.KEYCODE_FORWARD_DEL -> "\u001B[3~".toByteArray()
            KeyEvent.KEYCODE_DPAD_UP -> "\u001B[A".toByteArray()
            KeyEvent.KEYCODE_DPAD_DOWN -> "\u001B[B".toByteArray()
            KeyEvent.KEYCODE_DPAD_RIGHT -> "\u001B[C".toByteArray()
            KeyEvent.KEYCODE_DPAD_LEFT -> "\u001B[D".toByteArray()
            KeyEvent.KEYCODE_MOVE_HOME -> "\u001B[H".toByteArray()
            KeyEvent.KEYCODE_MOVE_END -> "\u001B[F".toByteArray()
            KeyEvent.KEYCODE_PAGE_UP -> "\u001B[5~".toByteArray()
            KeyEvent.KEYCODE_PAGE_DOWN -> "\u001B[6~".toByteArray()
            else -> null
        }
    }

    private fun tmuxFollower(event: KeyEvent): ByteArray? {
        // 0x02 = Ctrl+B (Prefix-Byte), danach der gedrueckte Key.
        // Shell-seitig versteht tmux das direkt — wir schicken beide Bytes.
        val prefixByte: Byte = when (tmuxPrefix) {
            TmuxPrefix.CtrlB -> 0x02
            TmuxPrefix.CtrlA -> 0x01
        }
        val follower: Byte? = when (event.keyCode) {
            KeyEvent.KEYCODE_C -> 'c'.code.toByte()
            KeyEvent.KEYCODE_N -> 'n'.code.toByte()
            KeyEvent.KEYCODE_P -> 'p'.code.toByte()
            KeyEvent.KEYCODE_D -> 'd'.code.toByte()
            KeyEvent.KEYCODE_APOSTROPHE -> '"'.code.toByte()
            KeyEvent.KEYCODE_5 -> '%'.code.toByte()
            KeyEvent.KEYCODE_DPAD_UP -> 0x1B  // escape -> Pfeil
            KeyEvent.KEYCODE_DPAD_DOWN -> 0x1B
            KeyEvent.KEYCODE_DPAD_RIGHT -> 0x1B
            KeyEvent.KEYCODE_DPAD_LEFT -> 0x1B
            else -> null
        } ?: return null
        return byteArrayOf(prefixByte, follower)
    }
}

enum class TmuxPrefix(val label: String) {
    CtrlB("Ctrl+B"),
    CtrlA("Ctrl+A"),
    ;

    fun matches(event: KeyEvent): Boolean = when (this) {
        CtrlB -> event.isCtrlPressed && event.keyCode == KeyEvent.KEYCODE_B
        CtrlA -> event.isCtrlPressed && event.keyCode == KeyEvent.KEYCODE_A
    }
}

sealed class AppKeyAction {
    data object NewTab : AppKeyAction()
    data object CloseTab : AppKeyAction()
    data object NextTab : AppKeyAction()
    data object PreviousTab : AppKeyAction()
    data class JumpToTab(val index: Int) : AppKeyAction()
    data object CommandPalette : AppKeyAction()
    data object OpenSettings : AppKeyAction()
    data object ThemeEditor : AppKeyAction()
    data object SearchBuffer : AppKeyAction()
    data object SlashPalette : AppKeyAction()
    data object ToggleStreamOverlay : AppKeyAction()
    data class InjectBytes(val bytes: ByteArray) : AppKeyAction() {
        override fun equals(other: Any?): Boolean = other is InjectBytes && bytes.contentEquals(other.bytes)
        override fun hashCode(): Int = bytes.contentHashCode()
    }
}
