package de.schenkei.mobileterminal.ui.terminal

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.schenkei.mobileterminal.claude.ClaudeEvent

/**
 * Overlay ueber Terminal-Canvas fuer Claude-Stream-JSON.
 * Rendert die letzten ~3 "interessanten" Events als Cards:
 *  - ToolUse (Bash/Edit/Read/Write) — kollabierbar
 *  - AssistantThinking — violett, dezent
 *  - Result — Duration/Cost
 *  - TodoWrite — wird ueber Tool-Use aufgeloest
 */
@Composable
fun StreamJsonOverlay(
    vm: TerminalSessionViewModel,
    modifier: Modifier = Modifier,
) {
    val events by vm.events.collectAsState()
    val recent = remember(events) { events.takeLast(3) }
    if (recent.isEmpty()) return

    Column(
        modifier = modifier.widthIn(max = 420.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        recent.forEach { evt ->
            EventCard(evt)
        }
    }
}

@Composable
private fun EventCard(event: ClaudeEvent) {
    when (event) {
        is ClaudeEvent.ToolUse -> ToolUseCard(event)
        is ClaudeEvent.ToolResult -> ToolResultCard(event)
        is ClaudeEvent.AssistantThinking -> ThinkingCard(event)
        is ClaudeEvent.AssistantText -> AssistantTextCard(event)
        is ClaudeEvent.Result -> ResultCard(event)
        is ClaudeEvent.SystemInit -> SystemInitCard(event)
        is ClaudeEvent.Unknown -> Unit // bewusst ignorieren
    }
}

@Composable
private fun ToolUseCard(event: ClaudeEvent.ToolUse) {
    var expanded by remember(event.toolUseId) { mutableStateOf(false) }
    val icon = iconFor(event.name)
    val tint = tintFor(event.name)

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        ),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = tint)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = event.name,
                    style = MaterialTheme.typography.labelLarge,
                    color = tint,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = if (expanded) "–" else "+",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = event.inputJson,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (expanded) Int.MAX_VALUE else 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun ToolResultCard(event: ClaudeEvent.ToolResult) {
    val tint = if (event.isError) Color(0xFFFF6B6B) else Color(0xFF7BE495)
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        ),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                if (event.isError) Icons.Default.Error else Icons.Default.Check,
                contentDescription = null,
                tint = tint,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = event.content.take(120),
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ThinkingCard(event: ClaudeEvent.AssistantThinking) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = Color(0xFFBB9AF7).copy(alpha = 0.12f),
        ),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(Icons.Default.Psychology, contentDescription = null, tint = Color(0xFFBB9AF7))
            Spacer(Modifier.width(8.dp))
            Text(
                text = event.thinking,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AssistantTextCard(event: ClaudeEvent.AssistantText) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        ),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, tint = Color(0xFF7BE495))
            Spacer(Modifier.width(8.dp))
            Text(
                text = event.text,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ResultCard(event: ClaudeEvent.Result) {
    val duration = event.durationMs?.let { "${it / 1000}s" } ?: "—"
    val cost = event.totalCostUsd?.let { "%.4f USD".format(it) } ?: "—"
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(10.dp)) {
            Text(
                text = "Fertig · $duration · $cost",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SystemInitCard(event: ClaudeEvent.SystemInit) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = "Claude Code · ${event.model ?: "unknown"}",
                style = MaterialTheme.typography.labelLarge,
                color = Color(0xFFBB9AF7),
            )
            Text(
                text = "tools: ${event.tools.joinToString()}",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun iconFor(name: String) = when (name) {
    "Bash" -> Icons.Default.Terminal
    "TodoWrite" -> Icons.Default.Checklist
    else -> Icons.Default.Build
}

private fun tintFor(name: String): Color = when (name) {
    "Bash", "Grep", "Glob" -> Color(0xFF7AA2F7)
    "Edit", "Write" -> Color(0xFFE0AF68)
    "Read" -> Color(0xFF9ECE6A)
    "TodoWrite" -> Color(0xFFBB9AF7)
    "WebFetch", "WebSearch" -> Color(0xFF7DCFFF)
    else -> Color(0xFFC0CAF5)
}
