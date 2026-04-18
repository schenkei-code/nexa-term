package de.schenkei.mobileterminal.ui.terminal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.schenkei.mobileterminal.claude.ClaudeEvent
import de.schenkei.mobileterminal.data.HostConfig
import de.schenkei.mobileterminal.session.SessionManager
import de.schenkei.mobileterminal.session.TerminalSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel fuer [TerminalScreen]. Kapselt:
 *  - Stream-JSON-Event-Buffer (letzten N fuer Overlay)
 *  - Plain-Text-Buffer (fallback wenn kein Termux-View eingebunden)
 *  - User-Input-Methoden
 *
 * Wir binden uns direkt an die [SessionManager]-StateFlows; TabsBar
 * rendert die Liste unveraendert drauf.
 */
class TerminalSessionViewModel(
    private val sessionManager: SessionManager,
) : ViewModel() {

    private val _events = MutableStateFlow<List<ClaudeEvent>>(emptyList())
    val events: StateFlow<List<ClaudeEvent>> = _events.asStateFlow()

    /** Plain-Text-Scrollback. Wird vom Termux-Fork spaeter abgeloest. */
    private val _scrollback = MutableStateFlow("")
    val scrollback: StateFlow<String> = _scrollback.asStateFlow()

    val sessions: StateFlow<List<TerminalSession>> = sessionManager.sessions
    val activeSessionId: StateFlow<String?> = sessionManager.activeId

    private var boundSessionId: String? = null

    fun openSession(host: HostConfig, cols: Int = 80, rows: Int = 24) {
        sessionManager.openSession(host, cols, rows)
    }

    fun focus(id: String) = sessionManager.focus(id)

    fun close(id: String) = sessionManager.closeSession(id)

    fun bindActiveSession() {
        val active = sessionManager.activeSession() ?: run {
            boundSessionId = null
            _scrollback.value = ""
            _events.value = emptyList()
            return
        }
        if (boundSessionId == active.id) return
        boundSessionId = active.id
        _scrollback.value = ""
        _events.value = emptyList()

        viewModelScope.launch {
            active.rawBytes.collect { chunk ->
                val text = chunk.toString(Charsets.UTF_8)
                _scrollback.value = appendWithLimit(_scrollback.value, text, MAX_SCROLLBACK)
            }
        }
        viewModelScope.launch {
            active.claudeEvents.collect { evt ->
                val next = _events.value + evt
                _events.value = if (next.size > MAX_EVENTS) next.takeLast(MAX_EVENTS) else next
            }
        }
    }

    fun write(bytes: ByteArray) {
        val active = sessionManager.activeSession() ?: return
        viewModelScope.launch { active.write(bytes) }
    }

    fun sendLine(line: String) {
        write((line + "\n").toByteArray(Charsets.UTF_8))
    }

    fun cancel() {
        // Ctrl-C an die laufende Shell
        write(byteArrayOf(0x03))
    }

    private fun appendWithLimit(current: String, add: String, max: Int): String {
        val combined = current + add
        return if (combined.length <= max) combined else combined.takeLast(max)
    }

    companion object {
        private const val MAX_SCROLLBACK = 64_000
        private const val MAX_EVENTS = 200
    }
}
