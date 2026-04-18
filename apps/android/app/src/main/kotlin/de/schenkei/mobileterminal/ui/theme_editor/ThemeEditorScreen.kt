package de.schenkei.mobileterminal.ui.theme_editor

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import de.schenkei.mobileterminal.data.ThemeMode
import de.schenkei.mobileterminal.data.ThemeRepository
import de.schenkei.mobileterminal.ui.LocalAppDependencies
import de.schenkei.mobileterminal.ui.theme.TerminalPalette
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeEditorScreen() {
    val deps = LocalAppDependencies.current
    val config by deps.themeRepository.themeConfig.collectAsState(initial = ThemeRepository.DEFAULT)
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = { TopAppBar(title = { Text("Theme") }) },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SectionTitle("Darstellung")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = config.mode == mode,
                        onClick = {
                            scope.launch { deps.themeRepository.updateMode(mode) }
                        },
                        label = { Text(mode.label) },
                    )
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.fillMaxWidth(0.8f)) {
                        Text("Material-You Dynamic Colors", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = "Nutzt die System-Akzentfarbe ab Android 12",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Switch(
                        checked = config.useDynamicColors,
                        onCheckedChange = { enabled ->
                            scope.launch { deps.themeRepository.updateDynamicColors(enabled) }
                        },
                    )
                }
            }

            SectionTitle("Terminal-Palette")
            TerminalPaletteSelector(
                selectedId = config.terminalPaletteId,
                onSelect = { id ->
                    scope.launch { deps.themeRepository.updatePalette(id) }
                },
            )

            SectionTitle("Vorschau")
            PalettePreview(
                palette = when (config.terminalPaletteId) {
                    "solarized" -> TerminalPalette.Solarized
                    "tokyo-night" -> TerminalPalette.TokyoNight
                    else -> TerminalPalette.Default
                },
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
    )
}

private val ThemeMode.label: String
    get() = when (this) {
        ThemeMode.SYSTEM -> "System"
        ThemeMode.LIGHT -> "Hell"
        ThemeMode.DARK -> "Dunkel"
    }

@Composable
private fun TerminalPaletteSelector(
    selectedId: String,
    onSelect: (String) -> Unit,
) {
    val options = listOf(
        "tokyo-night" to "Tokyo Night",
        "solarized" to "Solarized",
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (id, label) ->
            FilterChip(
                selected = selectedId == id,
                onClick = { onSelect(id) },
                label = { Text(label) },
            )
        }
    }
}

@Composable
private fun PalettePreview(palette: TerminalPalette) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .background(palette.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "$ claude --output-format stream-json",
                color = palette.foreground,
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = "> Welcome to Claude Code (v2.1.88)",
                color = palette.ansi.getOrElse(4) { palette.foreground },
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = "| running Bash(ls -la)",
                color = palette.ansi.getOrElse(5) { palette.foreground },
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                palette.ansi.take(16).forEach { c ->
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(c),
                    )
                }
            }
        }
    }
}
