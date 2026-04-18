package de.schenkei.mobileterminal.ui.terminal

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.schenkei.mobileterminal.session.SessionStatus
import de.schenkei.mobileterminal.session.TerminalSession

@Composable
fun SessionTabsBar(
    sessions: List<TerminalSession>,
    activeId: String?,
    onSelect: (String) -> Unit,
    onClose: (String) -> Unit,
    onAddTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (sessions.isEmpty()) return
    val scroll = rememberScrollState()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scroll)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        sessions.forEach { session ->
            SessionTabChip(
                session = session,
                active = session.id == activeId,
                onSelect = { onSelect(session.id) },
                onClose = { onClose(session.id) },
            )
        }
        IconButton(onClick = onAddTab) {
            Icon(Icons.Default.Add, contentDescription = "Neuer Tab")
        }
    }
}

@Composable
private fun SessionTabChip(
    session: TerminalSession,
    active: Boolean,
    onSelect: () -> Unit,
    onClose: () -> Unit,
) {
    val status by session.status.collectAsState()
    val bg = if (active)
        MaterialTheme.colorScheme.primaryContainer
    else
        MaterialTheme.colorScheme.surfaceVariant
    val fg = if (active)
        MaterialTheme.colorScheme.onPrimaryContainer
    else
        MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .clickable(onClick = onSelect)
            .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(statusColor(status)),
        )
        Text(
            text = session.host.label.ifBlank { session.host.host },
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(100.dp),
        )
        IconButton(
            onClick = onClose,
            modifier = Modifier.size(24.dp),
        ) {
            Icon(
                Icons.Default.Close,
                contentDescription = "Tab schliessen",
                tint = fg,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

private fun statusColor(status: SessionStatus): Color = when (status) {
    SessionStatus.Connected -> Color(0xFF7BE495)
    SessionStatus.Connecting -> Color(0xFFFFB84D)
    SessionStatus.Idle -> Color(0xFF9AA3AD)
    SessionStatus.Closed -> Color(0xFF7A7F85)
    is SessionStatus.Error -> Color(0xFFFF6B6B)
}
