package de.schenkei.mobileterminal.session

import de.schenkei.mobileterminal.claude.ClaudeEvent
import de.schenkei.mobileterminal.claude.StreamJsonParser
import de.schenkei.mobileterminal.data.HostConfig
import de.schenkei.mobileterminal.ssh.SshSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Eine einzelne Terminal-Session (= ein Tab). Bindet SSH-Stream an:
 *  - byte-Flow fuer Terminal-Canvas (Termux-View-Fork)
 *  - line-Flow fuer stream-json-Parser (Claude-Overlay)
 */
class TerminalSession(
    val id: String = UUID.randomUUID().toString(),
    val host: HostConfig,
    private val ssh: SshSession,
    parentScope: CoroutineScope,
) {
    private val scope = CoroutineScope(SupervisorJob(parentScope.coroutineContext[Job]) + Dispatchers.Default)

    private val _status = MutableStateFlow<SessionStatus>(SessionStatus.Idle)
    val status: StateFlow<SessionStatus> = _status.asStateFlow()

    private val _rawBytes = MutableSharedFlow<ByteArray>(extraBufferCapacity = 256)
    val rawBytes: SharedFlow<ByteArray> = _rawBytes.asSharedFlow()

    private val _claudeEvents = MutableSharedFlow<ClaudeEvent>(extraBufferCapacity = 64)
    val claudeEvents: SharedFlow<ClaudeEvent> = _claudeEvents.asSharedFlow()

    private val streamJsonParser = StreamJsonParser()

    var cols: Int = 80
        private set
    var rows: Int = 24
        private set

    fun start(cols: Int, rows: Int) {
        this.cols = cols
        this.rows = rows
        scope.launch {
            _status.value = SessionStatus.Connecting
            runCatching { ssh.connect(host, cols, rows) }
                .onFailure {
                    _status.value = SessionStatus.Error(it.message ?: "Connect-Fehler")
                    return@launch
                }
            _status.value = SessionStatus.Connected
            ssh.output().collect { bytes ->
                _rawBytes.emit(bytes)
                streamJsonParser.feed(bytes).forEach { evt -> _claudeEvents.emit(evt) }
            }
            _status.value = SessionStatus.Closed
        }
    }

    suspend fun write(bytes: ByteArray) = ssh.write(bytes)

    suspend fun resize(cols: Int, rows: Int) {
        this.cols = cols
        this.rows = rows
        ssh.resize(cols, rows)
    }

    fun close() {
        ssh.close()
        scope.cancel()
        _status.value = SessionStatus.Closed
    }
}

sealed class SessionStatus {
    data object Idle : SessionStatus()
    data object Connecting : SessionStatus()
    data object Connected : SessionStatus()
    data object Closed : SessionStatus()
    data class Error(val message: String) : SessionStatus()
}
