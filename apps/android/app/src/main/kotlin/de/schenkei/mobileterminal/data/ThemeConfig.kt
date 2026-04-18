package de.schenkei.mobileterminal.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.themeDataStore: DataStore<Preferences>
        by preferencesDataStore(name = "theme_prefs")

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class ThemeConfig(
    val mode: ThemeMode = ThemeMode.SYSTEM,
    val useDynamicColors: Boolean = true,
    val terminalPaletteId: String = "tokyo-night",  // id-referenz auf TerminalPalette
)

class ThemeRepository(private val context: Context) {

    private val KEY_MODE = stringPreferencesKey("theme_mode")
    private val KEY_DYNAMIC = booleanPreferencesKey("use_dynamic_colors")
    private val KEY_PALETTE = stringPreferencesKey("terminal_palette")

    val themeConfig: Flow<ThemeConfig> = context.themeDataStore.data.map { prefs ->
        ThemeConfig(
            mode = runCatching { ThemeMode.valueOf(prefs[KEY_MODE] ?: "SYSTEM") }
                .getOrElse { ThemeMode.SYSTEM },
            useDynamicColors = prefs[KEY_DYNAMIC] ?: true,
            terminalPaletteId = prefs[KEY_PALETTE] ?: "tokyo-night",
        )
    }

    suspend fun updateMode(mode: ThemeMode) {
        context.themeDataStore.edit { it[KEY_MODE] = mode.name }
    }

    suspend fun updateDynamicColors(enabled: Boolean) {
        context.themeDataStore.edit { it[KEY_DYNAMIC] = enabled }
    }

    suspend fun updatePalette(id: String) {
        context.themeDataStore.edit { it[KEY_PALETTE] = id }
    }

    companion object {
        val DEFAULT = ThemeConfig()
    }
}
