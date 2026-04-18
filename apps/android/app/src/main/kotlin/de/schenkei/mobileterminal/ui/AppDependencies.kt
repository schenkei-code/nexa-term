package de.schenkei.mobileterminal.ui

import androidx.compose.runtime.staticCompositionLocalOf
import de.schenkei.mobileterminal.data.HostRepository
import de.schenkei.mobileterminal.data.ThemeRepository
import de.schenkei.mobileterminal.session.SessionManager
import de.schenkei.mobileterminal.ui.terminal.HardwareKeyboardHandler

/**
 * Manual-DI-Container fuer Compose-Tree. Wird ueber
 * [LocalAppDependencies] im Root injiziert und in ViewModels via
 * Factory abgerufen — kein Hilt bis wir mehrere Module haben.
 */
data class AppDependencies(
    val sessionManager: SessionManager,
    val hostRepository: HostRepository,
    val themeRepository: ThemeRepository,
    val keyboardHandler: HardwareKeyboardHandler,
)

val LocalAppDependencies = staticCompositionLocalOf<AppDependencies> {
    error("AppDependencies not provided — wrap Composables in CompositionLocalProvider")
}
