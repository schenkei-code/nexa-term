package de.schenkei.mobileterminal

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import de.schenkei.mobileterminal.ui.LocalAppDependencies
import de.schenkei.mobileterminal.ui.AppDependencies
import de.schenkei.mobileterminal.ui.RootNavGraph
import de.schenkei.mobileterminal.ui.terminal.HardwareKeyboardHandler
import de.schenkei.mobileterminal.ui.theme.MobileTerminalTheme

class MainActivity : ComponentActivity() {

    private val keyboardHandler = HardwareKeyboardHandler()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as MobileTerminalApp
        val deps = AppDependencies(
            sessionManager = app.sessionManager,
            hostRepository = app.hostRepository,
            themeRepository = app.themeRepository,
            keyboardHandler = keyboardHandler,
        )

        setContent {
            CompositionLocalProvider(LocalAppDependencies provides deps) {
                MobileTerminalTheme(themeRepository = app.themeRepository) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        RootNavGraph()
                    }
                }
            }
        }
    }

    /**
     * Abfangen von Capslock->Esc (wenn aktiv) und Hardware-Chords, die wir
     * vor Compose konsumieren wollen (z.B. tmux-Prefix-Armed-Follower).
     * Ohne Override delegiert Compose's `Modifier.onKeyEvent` — der Pfad
     * funktioniert auch, aber hier sind wir vor dem Fokus-Dispatcher.
     */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (keyboardHandler.interceptBeforeFocus(event)) return true
        return super.dispatchKeyEvent(event)
    }
}
