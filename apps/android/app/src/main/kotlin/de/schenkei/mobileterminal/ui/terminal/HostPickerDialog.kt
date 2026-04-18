package de.schenkei.mobileterminal.ui.terminal

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import de.schenkei.mobileterminal.data.HostConfig
import de.schenkei.mobileterminal.ui.LocalAppDependencies

/**
 * Kleines Auswahl-Dialog fuer "+ Neuer Tab": zeigt alle gespeicherten
 * [HostConfig]s. iOS-Pendant: `NewSessionSheet`.
 */
@Composable
fun HostPickerDialog(
    onDismiss: () -> Unit,
    onPicked: (HostConfig) -> Unit,
) {
    val deps = LocalAppDependencies.current
    val hosts by deps.hostRepository.hosts.collectAsState(initial = emptyList())

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Schliessen") } },
        title = { Text("Host verbinden") },
        text = {
            if (hosts.isEmpty()) {
                Text(
                    text = "Keine Hosts gespeichert. Lege zuerst im Hosts-Tab einen SSH-Host an.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 400.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(hosts, key = { it.id }) { host ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPicked(host) }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.fillMaxWidth(0.85f)) {
                                Text(
                                    host.label.ifBlank { host.host },
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    "${host.user}@${host.host}:${host.port}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
    )
}
