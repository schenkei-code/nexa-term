package de.schenkei.mobileterminal.ui.hosts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import de.schenkei.mobileterminal.data.AuthMethod
import de.schenkei.mobileterminal.data.HostConfig
import de.schenkei.mobileterminal.data.StartupConfig
import java.time.Instant
import java.util.UUID

/**
 * Formular-Dialog zum Anlegen/Bearbeiten eines [HostConfig]. Entspricht
 * dem iOS-Pendant `HostEditView` — gleiche Sections (Identity, Auth,
 * Session, Tailnet).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HostEditDialog(
    initial: HostConfig,
    onDismiss: () -> Unit,
    onSave: (HostConfig) -> Unit,
) {
    var label by remember { mutableStateOf(initial.label) }
    var host by remember { mutableStateOf(initial.host) }
    var port by remember { mutableStateOf(initial.port.toString()) }
    var user by remember { mutableStateOf(initial.user) }

    val initialAuthKind = when (initial.auth) {
        is AuthMethod.Password -> AuthKind.Password
        is AuthMethod.PublicKey -> AuthKind.PublicKey
        is AuthMethod.Agent -> AuthKind.Agent
    }
    var authKind by remember { mutableStateOf(initialAuthKind) }
    var keyId by remember {
        mutableStateOf(
            (initial.auth as? AuthMethod.PublicKey)?.keyId ?: UUID.randomUUID().toString(),
        )
    }

    var startupCommand by remember { mutableStateOf(initial.startup?.command ?: "") }
    var claudeProject by remember { mutableStateOf(initial.startup?.claudeProject ?: "") }
    var claudeCodeAware by remember { mutableStateOf(initial.startup?.claudeProject != null) }
    var tailnet by remember { mutableStateOf(initial.tailscaleNodeId ?: "") }

    val valid = host.isNotBlank() && user.isNotBlank() && port.toIntOrNull() in 1..65535

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                enabled = valid,
                onClick = {
                    val auth = when (authKind) {
                        AuthKind.Password -> AuthMethod.Password
                        AuthKind.PublicKey -> AuthMethod.PublicKey(keyId = keyId)
                        AuthKind.Agent -> AuthMethod.Agent()
                    }
                    val startup = if (startupCommand.isNotBlank() || (claudeCodeAware && claudeProject.isNotBlank())) {
                        StartupConfig(
                            command = startupCommand.ifBlank { null },
                            claudeProject = if (claudeCodeAware) claudeProject.ifBlank { null } else null,
                        )
                    } else {
                        null
                    }
                    onSave(
                        initial.copy(
                            label = label,
                            host = host.trim(),
                            port = port.toIntOrNull() ?: 22,
                            user = user.trim(),
                            auth = auth,
                            startup = startup,
                            tailscaleNodeId = tailnet.ifBlank { null },
                            updatedAt = Instant.now().toString(),
                        ),
                    )
                },
            ) { Text("Speichern") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Abbrechen") }
        },
        title = {
            Text(if (initial.label.isBlank() && initial.host.isBlank()) "Neuer Host" else initial.label.ifBlank { initial.host })
        },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SectionHeader("Identitaet")
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it },
                    label = { Text("Hostname") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = port,
                    onValueChange = { new -> port = new.filter { it.isDigit() }.take(5) },
                    label = { Text("Port") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = user,
                    onValueChange = { user = it },
                    label = { Text("Benutzer") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                SectionHeader("Authentifizierung")
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AuthKind.entries.forEach { kind ->
                        FilterChip(
                            selected = authKind == kind,
                            onClick = { authKind = kind },
                            label = { Text(kind.label) },
                        )
                    }
                }
                if (authKind == AuthKind.PublicKey) {
                    OutlinedTextField(
                        value = keyId,
                        onValueChange = { keyId = it },
                        label = { Text("Key-ID (im verschluesselten KeyStore)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                SectionHeader("Session")
                OutlinedTextField(
                    value = startupCommand,
                    onValueChange = { startupCommand = it },
                    label = { Text("Start-Kommando (optional)") },
                    placeholder = { Text("z.B. tmux attach -t claude") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = claudeCodeAware,
                        onCheckedChange = { claudeCodeAware = it },
                    )
                    Text(
                        "Claude-Code aware",
                        modifier = Modifier.padding(start = 8.dp),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                if (claudeCodeAware) {
                    OutlinedTextField(
                        value = claudeProject,
                        onValueChange = { claudeProject = it },
                        label = { Text("Claude-Projekt-Pfad") },
                        placeholder = { Text("/root/projects/foo") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                SectionHeader("Tailnet")
                OutlinedTextField(
                    value = tailnet,
                    onValueChange = { tailnet = it },
                    label = { Text("Tailscale-Node (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
    )
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
    )
}

private enum class AuthKind(val label: String) {
    Password("Passwort"),
    PublicKey("Public-Key"),
    Agent("SSH-Agent"),
}
