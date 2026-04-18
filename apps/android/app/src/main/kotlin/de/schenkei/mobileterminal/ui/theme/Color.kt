package de.schenkei.mobileterminal.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Fallback-Paletten fuer Android < 12 (kein Material You). Ab Android 12+
 * wird `dynamicDarkColorScheme(context)` / `dynamicLightColorScheme(context)`
 * in [MobileTerminalTheme] verwendet und diese Paletten nur als Fallback
 * gezogen.
 */

private val BrandPrimary = Color(0xFF7BE495)       // Terminal-Gruen
private val BrandSecondary = Color(0xFF5AB0FF)     // SSH-Blau
private val BrandTertiary = Color(0xFFFFB84D)      // Cursor-Amber

val FallbackDarkColorScheme = darkColorScheme(
    primary = BrandPrimary,
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF1F3F2A),
    onPrimaryContainer = Color(0xFFB8F2C7),

    secondary = BrandSecondary,
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF1A3652),
    onSecondaryContainer = Color(0xFFCFE3FF),

    tertiary = BrandTertiary,
    onTertiary = Color.Black,

    background = Color(0xFF0B0F10),
    onBackground = Color(0xFFE2E6EA),
    surface = Color(0xFF11161A),
    onSurface = Color(0xFFE2E6EA),
    surfaceVariant = Color(0xFF1A2024),
    onSurfaceVariant = Color(0xFFB4BCC3),

    error = Color(0xFFFF6B6B),
    onError = Color.Black,
)

val FallbackLightColorScheme = lightColorScheme(
    primary = Color(0xFF2E7D4F),
    onPrimary = Color.White,
    secondary = Color(0xFF1F5AAA),
    onSecondary = Color.White,
    tertiary = Color(0xFFA0632A),
    onTertiary = Color.White,

    background = Color(0xFFFAFBFC),
    onBackground = Color(0xFF111418),
    surface = Color.White,
    onSurface = Color(0xFF111418),
)

/**
 * ANSI-Farb-Palette fuer die Terminal-Engine. NICHT abgeleitet aus
 * ColorScheme, weil Terminal-Farben eine Parallel-Dimension sind —
 * User erwartet "Red" = ANSI-1, nicht brand-tertiary.
 */
data class TerminalPalette(
    val background: Color,
    val foreground: Color,
    val cursor: Color,
    val ansi: List<Color>,   // 16 Farben: 0-7 normal, 8-15 bright
) {
    companion object {
        val TokyoNight = TerminalPalette(
            background = Color(0xFF1A1B26),
            foreground = Color(0xFFC0CAF5),
            cursor = Color(0xFFF7768E),
            ansi = listOf(
                Color(0xFF15161E), Color(0xFFF7768E), Color(0xFF9ECE6A), Color(0xFFE0AF68),
                Color(0xFF7AA2F7), Color(0xFFBB9AF7), Color(0xFF7DCFFF), Color(0xFFA9B1D6),
                Color(0xFF414868), Color(0xFFF7768E), Color(0xFF9ECE6A), Color(0xFFE0AF68),
                Color(0xFF7AA2F7), Color(0xFFBB9AF7), Color(0xFF7DCFFF), Color(0xFFC0CAF5),
            ),
        )

        val Solarized = TerminalPalette(
            background = Color(0xFF002B36),
            foreground = Color(0xFF839496),
            cursor = Color(0xFF93A1A1),
            ansi = listOf(
                Color(0xFF073642), Color(0xFFDC322F), Color(0xFF859900), Color(0xFFB58900),
                Color(0xFF268BD2), Color(0xFFD33682), Color(0xFF2AA198), Color(0xFFEEE8D5),
                Color(0xFF002B36), Color(0xFFCB4B16), Color(0xFF586E75), Color(0xFF657B83),
                Color(0xFF839496), Color(0xFF6C71C4), Color(0xFF93A1A1), Color(0xFFFDF6E3),
            ),
        )

        val Default = TokyoNight
    }
}
