package de.schenkei.mobileterminal.ui.hosts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import de.schenkei.mobileterminal.data.HostConfig
import de.schenkei.mobileterminal.ui.LocalAppDependencies
import de.schenkei.mobileterminal.ui.common.StatusBadge
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HostsScreen() {
    val deps = LocalAppDependencies.current
    val hosts by deps.hostRepository.hosts.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    var editing by remember { mutableStateOf<HostConfig?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Hosts") })
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { editing = newHost() }) {
                Icon(Icons.Default.Add, contentDescription = "Neuen Host anlegen")
            }
        },
    ) { padding ->
        if (hosts.isEmpty()) {
            EmptyHostsPlaceholder(modifier = Modifier.padding(padding).fillMaxSize())
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = padding.calculateTopPadding() + 8.dp,
                    bottom = padding.calculateBottomPadding() + 96.dp,
                    start = 12.dp,
                    end = 12.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(hosts, key = { it.id }) { host ->
                    HostRow(
                        host = host,
                        onEdit = { editing = host },
                        onDelete = {
                            scope.launch { deps.hostRepository.delete(host.id) }
                        },
                    )
                }
            }
        }
    }

    editing?.let { host ->
        HostEditDialog(
            initial = host,
            onDismiss = { editing = null },
            onSave = { updated ->
                scope.launch { deps.hostRepository.upsert(updated) }
                editing = null
            },
        )
    }
}

@Composable
private fun HostRow(
    host: HostConfig,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onEdit),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Default.Dns, contentDescription = null)
            Column(
                modifier = Modifier
                    .padding(start = 12.dp)
                    .fillMaxWidth(0.8f),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = host.label.ifBlank { host.host },
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (host.tailscaleNodeId != null) {
                        StatusBadge("TAIL", Color(0xFF5AB0FF))
                    }
                    if (host.startup?.claudeProject != null) {
                        StatusBadge("CC", Color(0xFFBB9AF7))
                    }
                }
                Text(
                    text = "${host.user}@${host.host}:${host.port}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Host loeschen")
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
        }
    }
}

@Composable
private fun EmptyHostsPlaceholder(modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Default.Dns,
                contentDescription = null,
                modifier = Modifier.padding(bottom = 12.dp),
            )
            Text(
                text = "Keine Hosts vorhanden",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = "Tippe das Plus unten rechts, um einen SSH-Host anzulegen.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, start = 24.dp, end = 24.dp),
            )
            HorizontalDivider(modifier = Modifier.padding(top = 24.dp))
        }
    }
}

private fun newHost(): HostConfig {
    val now = Instant.now().toString()
    return HostConfig(
        id = UUID.randomUUID().toString(),
        label = "",
        host = "",
        port = 22,
        user = "",
        auth = de.schenkei.mobileterminal.data.AuthMethod.Password,
        createdAt = now,
        updatedAt = now,
    )
}
