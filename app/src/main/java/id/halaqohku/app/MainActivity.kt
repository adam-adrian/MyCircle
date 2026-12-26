package id.halaqohku.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.halaqohku.app.data.ThemeMode
import id.halaqohku.app.ui.AppViewModelFactory
import id.halaqohku.app.ui.MainScaffold
import id.halaqohku.app.ui.theme.HalaqohKuTheme
import id.halaqohku.app.ui.viewmodel.HalaqohViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as HalaqohApp
        val viewModelFactory = AppViewModelFactory(app.repository, app.preferences)

        setContent {
            val halaqohVm: HalaqohViewModel = viewModel(factory = viewModelFactory)
            val appSettings by app.preferences.settings.collectAsStateWithLifecycle()
            val darkTheme = when (appSettings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            DisposableEffect(darkTheme) {
                val statusStyle = if (darkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                val navStyle = if (darkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    // Protective dark scrim for API 26 where dark nav icons are unsupported
                    SystemBarStyle.light(Color.TRANSPARENT, Color.argb(0x80, 0x1B, 0x1B, 0x1B))
                }
                enableEdgeToEdge(
                    statusBarStyle = statusStyle,
                    navigationBarStyle = navStyle
                )
                onDispose {}
            }

            HalaqohKuTheme(darkTheme = darkTheme) {
                MainScaffold(factory = viewModelFactory, halaqohVm = halaqohVm)
            }
        }
    }
}
