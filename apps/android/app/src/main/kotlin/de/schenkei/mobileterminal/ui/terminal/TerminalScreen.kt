package de.schenkei.mobileterminal.ui.terminal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import de.schenkei.mobileterminal.session.SessionManager
import de.schenkei.mobileterminal.session.SessionStatus
import de.schenkei.mobileterminal.session.TerminalSession
import de.schenkei.mobileterminal.ui.LocalAppDependencies
import de.schenkei.mobileterminal.ui.theme.LocalTerminalPalette

/**
 * Hauptansicht einer aktiven Terminal-Session:
 *  - Tab-Leiste (horizontal scrollable, "+" -> Host-Picker)
 *  - Terminal-Canvas-Area (Placeholder-Text bis Termux-View integriert ist)
 *  - Stream-JSON-Overlay (Claude-Tool-Cards, Todos, Thinking)
 *  - Input-Bar mit Send + Abbrechen
 *
 * iOS-Pendant: `SessionsTabView` + `SessionView` + `KeyboardAccessoryView`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TerminalScreen() {
    val deps = LocalAppDependencies.current
    val vm: TerminalSessionViewModel = viewModel(
        factory = TerminalSessionViewModelFactory(deps.sessionManager),
    )

    val sessions by vm.sessions.collectAsState()
    val activeId by vm.activeSessionId.collectAsState()
    val palette = LocalTerminalPalette.current
    var showHostPicker by remember { mutableStateOf(false) }

    LaunchedEffect(activeId) { vm.bindActiveSession() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(titleFor(sessions, activeId)) },
                actions = {
                    activeId?.let { id ->
                        IconButton(onClick = { vm.close(id) }) {
                            Icon(Icons.Default.Close, contentDescription = "Tab schliessen")
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(palette.background),
        ) {
            SessionTabsBar(
                sessions = sessions,
                activeId = activeId,
                onSelect = vm::focus,
                onClose = vm::close,
                onAddTab = { showHostPicker = true },
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                if (sessions.isEmpty()) {
                    EmptyTerminalPlaceholder(onConnect = { showHostPicker = true })
                } else {
                    TerminalCanvas(vm = vm)
                    StreamJsonOverlay(
                        vm = vm,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }

            if (sessions.isNotEmpty()) {
                val activeSession = sessions.firstOrNull { it.id == activeId }
                val activeStatus: SessionStatus = if (activeSession != null) {
                    activeSession.status.collectAsState().value
                } else {
                    SessionStatus.Idle
                }
                InputBar(
                    onSend = { vm.sendLine(it) },
                    onCancel = { vm.cancel() },
                    onKey = { bytes -> vm.write(bytes) },
                    status = activeStatus,
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .imePadding(),
                )
            }
        }
    }

    if (showHostPicker) {
        HostPickerDialog(
            onDismiss = { showHostPicker = false },
            onPicked = { host ->
                vm.openSession(host)
                showHostPicker = false
            },
        )
    }
}

private fun titleFor(sessions: List<TerminalSession>, activeId: String?): String {
    val session = sessions.firstOrNull { it.id == activeId }
    return session?.host?.label?.ifBlank { session.host.host } ?: "Sessions"
}

@Composable
private fun EmptyTerminalPlaceholder(onConnect: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Default.Terminal,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Keine aktive Session",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 12.dp),
            )
            Text(
                text = "Waehle einen Host, um eine SSH-Shell zu starten.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
            TextButton(onClick = onConnect, modifier = Modifier.padding(top = 16.dp)) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Host verbinden")
            }
        }
    }
}

/**
 * Vorlaeufiger Canvas: rendert Scrollback-Text in Monospace mit
 * naiver ANSI-Escape-Stripping-Logik. Sobald `:terminal-view`-Modul
 * eingebunden ist, ersetzen wir diesen durch `TermuxTerminalView`.
 */
@Composable
private fun TerminalCanvas(vm: TerminalSessionViewModel) {
    val scrollback by vm.scrollback.collectAsState()
    val palette = LocalTerminalPalette.current
    val scrollState = rememberScrollState()

    // Auto-scroll nach unten bei neuem Output
    LaunchedEffect(scrollback) {
        scrollState.scrollTo(scrollState.maxValue)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .padding(12.dp)
            .verticalScroll(scrollState),
    ) {
        Text(
            text = stripAnsi(scrollback).ifEmpty { "Verbinde..." },
            color = palette.foreground,
            fontFamily = FontFamily.Monospace,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
        )
    }
}

private val ansiRegex = Regex("\u001B\\[[0-9;?]*[a-zA-Z]")

private fun stripAnsi(raw: String): String = raw.replace(ansiRegex, "")

class TerminalSessionViewModelFactory(
    private val sessionManager: SessionManager,
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return TerminalSessionViewModel(sessionManager) as T
    }
}
