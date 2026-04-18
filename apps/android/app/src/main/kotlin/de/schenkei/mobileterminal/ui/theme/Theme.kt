package de.schenkei.mobileterminal.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import de.schenkei.mobileterminal.data.ThemeMode
import de.schenkei.mobileterminal.data.ThemeRepository

val LocalTerminalPalette = staticCompositionLocalOf { TerminalPalette.Default }

/**
 * Root-Theme. Liefert:
 *  - Compose-`MaterialTheme` mit ColorScheme (dynamisch oder Fallback, je Settings)
 *  - [LocalTerminalPalette] fuer Terminal-Canvas (separat von ColorScheme)
 */
@Composable
fun MobileTerminalTheme(
    themeRepository: ThemeRepository,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val config by themeRepository.themeConfig.collectAsState(initial = ThemeRepository.DEFAULT)
    val systemDark = isSystemInDarkTheme()

    val useDark = when (config.mode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val colorScheme = when {
        config.useDynamicColors && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        useDark -> FallbackDarkColorScheme
        else -> FallbackLightColorScheme
    }

    val palette = when (config.terminalPaletteId) {
        "solarized" -> TerminalPalette.Solarized
        "tokyo-night" -> TerminalPalette.TokyoNight
        else -> TerminalPalette.Default
    }

    CompositionLocalProvider(LocalTerminalPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            content = content,
        )
    }
}
