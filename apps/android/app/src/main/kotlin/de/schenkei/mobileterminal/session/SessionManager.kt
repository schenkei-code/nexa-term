package de.schenkei.mobileterminal.session

import android.content.Context
import de.schenkei.mobileterminal.data.EncryptedKeyStore
import de.schenkei.mobileterminal.data.HostConfig
import de.schenkei.mobileterminal.ssh.SshjClient
import de.schenkei.mobileterminal.ssh.SshjSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * App-Level-Singleton. Haelt alle offenen [TerminalSession] und die
 * aktive Tab-ID. Wird in [MobileTerminalApp] erzeugt und lebt solang
 * der Prozess — ueberlebt Activity-Recreations.
 */
class SessionManager(
    context: Context,
) {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val keyStore = EncryptedKeyStore(context)

    private val _sessions = MutableStateFlow<List<TerminalSession>>(emptyList())
    val sessions: StateFlow<List<TerminalSession>> = _sessions.asStateFlow()

    private val _activeId = MutableStateFlow<String?>(null)
    val activeId: StateFlow<String?> = _activeId.asStateFlow()

    fun openSession(host: HostConfig, cols: Int, rows: Int): TerminalSession {
        val sshSession = SshjSession(SshjClient(keyStore))
        val session = TerminalSession(host = host, ssh = sshSession, parentScope = appScope)
        session.start(cols, rows)
        _sessions.value = _sessions.value + session
        _activeId.value = session.id
        return session
    }

    fun focus(id: String) {
        if (_sessions.value.any { it.id == id }) {
            _activeId.value = id
        }
    }

    fun closeSession(id: String) {
        _sessions.value.firstOrNull { it.id == id }?.close()
        val remaining = _sessions.value.filterNot { it.id == id }
        _sessions.value = remaining
        if (_activeId.value == id) {
            _activeId.value = remaining.firstOrNull()?.id
        }
    }

    fun activeSession(): TerminalSession? =
        _activeId.value?.let { id -> _sessions.value.firstOrNull { it.id == id } }
}
