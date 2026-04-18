package de.schenkei.mobileterminal.ui.terminal

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import de.schenkei.mobileterminal.session.SessionStatus

/**
 * Eingabe-Leiste mit:
 *  - Accessory-Row (Esc, Tab, Strg+C/D/L/Z, Pfeile) analog zu iOS
 *  - Multiline-Textfield fuer Prompts
 *  - Send-Button + Abbrechen (Ctrl+C) waehrend laufender Command
 */
@Composable
fun InputBar(
    onSend: (String) -> Unit,
    onCancel: () -> Unit,
    onKey: (ByteArray) -> Unit,
    status: SessionStatus?,
    modifier: Modifier = Modifier,
) {
    var text by remember { mutableStateOf("") }
    var ctrlLatched by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        AccessoryRow(
            ctrlLatched = ctrlLatched,
            onCtrlToggle = { ctrlLatched = !ctrlLatched },
            onKey = { bytes ->
                if (ctrlLatched) {
                    onKey(asControlByte(bytes))
                    ctrlLatched = false
                } else {
                    onKey(bytes)
                }
            },
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Kommando oder Prompt…") },
                maxLines = 4,
                shape = RoundedCornerShape(10.dp),
            )
            Spacer(Modifier.width(8.dp))
            val busy = status == SessionStatus.Connecting
            if (busy) {
                FilledTonalButton(onClick = onCancel) {
                    Icon(Icons.Default.Stop, contentDescription = "Abbrechen")
                }
            } else {
                FilledTonalButton(
                    onClick = {
                        if (text.isNotBlank()) {
                            onSend(text)
                            text = ""
                        }
                    },
                    enabled = text.isNotBlank(),
                ) {
                    Icon(Icons.Default.Send, contentDescription = "Senden")
                }
            }
        }
    }
}

@Composable
private fun AccessoryRow(
    ctrlLatched: Boolean,
    onCtrlToggle: () -> Unit,
    onKey: (ByteArray) -> Unit,
) {
    val scroll = rememberScrollState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(scroll),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KeyChip("esc") { onKey(byteArrayOf(0x1B)) }
        KeyChip("tab") { onKey(byteArrayOf(0x09)) }
        ToggleChip("ctrl", active = ctrlLatched, onToggle = onCtrlToggle)
        KeyChip("|") { onKey("|".toByteArray()) }
        KeyChip("/") { onKey("/".toByteArray()) }
        KeyChip("~") { onKey("~".toByteArray()) }
        KeyChip("-") { onKey("-".toByteArray()) }
        Divider()
        KeyChip("↑") { onKey(byteArrayOf(0x1B, 0x5B, 0x41)) }
        KeyChip("↓") { onKey(byteArrayOf(0x1B, 0x5B, 0x42)) }
        KeyChip("←") { onKey(byteArrayOf(0x1B, 0x5B, 0x44)) }
        KeyChip("→") { onKey(byteArrayOf(0x1B, 0x5B, 0x43)) }
        Divider()
        KeyChip("⌃C") { onKey(byteArrayOf(0x03)) }
        KeyChip("⌃D") { onKey(byteArrayOf(0x04)) }
        KeyChip("⌃L") { onKey(byteArrayOf(0x0C)) }
        KeyChip("⌃Z") { onKey(byteArrayOf(0x1A)) }
    }
}

@Composable
private fun KeyChip(label: String, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

@Composable
private fun ToggleChip(label: String, active: Boolean, onToggle: () -> Unit) {
    val bg = if (active) MaterialTheme.colorScheme.primary else Color.Transparent
    val fg = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        TextButton(
            onClick = onToggle,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
        ) {
            Text(
                text = label,
                fontFamily = FontFamily.Monospace,
                color = fg,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Composable
private fun Divider() {
    Box(
        modifier = Modifier
            .padding(horizontal = 4.dp)
            .width(1.dp)
            .height(22.dp)
            .background(MaterialTheme.colorScheme.outlineVariant),
    )
}

/** ASCII -> Control-Byte (nur 1. Zeichen beruecksichtigt). */
private fun asControlByte(bytes: ByteArray): ByteArray {
    if (bytes.isEmpty()) return bytes
    val c = bytes[0].toInt() and 0xFF
    val lower = if (c >= 0x61) c - 0x60 else c - 0x40
    return byteArrayOf((lower and 0xFF).toByte())
}
