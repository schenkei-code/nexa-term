package de.schenkei.mobileterminal.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.schenkei.mobileterminal.BuildConfig
import de.schenkei.mobileterminal.ui.LocalAppDependencies
import de.schenkei.mobileterminal.ui.terminal.TmuxPrefix

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen() {
    val deps = LocalAppDependencies.current
    val keyboard = deps.keyboardHandler

    // Hardware-Keyboard-Handler haelt Mutable-State — fuer MVP direkt an
    // `remember`-Spiegel gehaengt, spaeter via ViewModel persistieren.
    var capsLockAsEsc by remember { mutableStateOf(keyboard.capsLockAsEsc) }
    var treatMetaAsCtrl by remember { mutableStateOf(keyboard.treatMetaAsCtrl) }
    var tmuxPrefix by remember { mutableStateOf(keyboard.tmuxPrefix) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Einstellungen") }) },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            SettingsSection("Hardware-Tastatur") {
                SettingsToggle(
                    title = "CapsLock als Esc",
                    subtitle = "Vim-Ueberlebensmodus. Aktiviert nur wenn du willst.",
                    checked = capsLockAsEsc,
                    onCheckedChange = {
                        capsLockAsEsc = it
                        keyboard.capsLockAsEsc = it
                    },
                )
                HorizontalDivider()
                SettingsToggle(
                    title = "Meta-Taste als Strg behandeln",
                    subtitle = "Chromebook / externe Tastaturen. Cmd + C = Strg + C.",
                    checked = treatMetaAsCtrl,
                    onCheckedChange = {
                        treatMetaAsCtrl = it
                        keyboard.treatMetaAsCtrl = it
                    },
                )
                HorizontalDivider()
                Text(
                    text = "tmux-Prefix",
                    style = MaterialTheme.typography.bodyLarge,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TmuxPrefix.entries.forEach { prefix ->
                        FilterChip(
                            selected = tmuxPrefix == prefix,
                            onClick = {
                                tmuxPrefix = prefix
                                keyboard.tmuxPrefix = prefix
                            },
                            label = { Text(prefix.label) },
                        )
                    }
                }
            }

            SettingsSection("Claude") {
                Text(
                    text = "Stream-JSON-Overlay ist automatisch aktiv wenn Claude im Terminal laeuft. Tool-Cards und Todo-Listen erscheinen als Overlay ueber der Shell.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SettingsSection("Ueber") {
                LabeledValue("Version", BuildConfig.VERSION_NAME)
                LabeledValue("Build", BuildConfig.VERSION_CODE.toString())
                LabeledValue("Package", BuildConfig.APPLICATION_ID)
            }
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        content()
    }
}

@Composable
private fun SettingsToggle(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            subtitle?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.padding(start = 8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun LabeledValue(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.weight(1f))
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
