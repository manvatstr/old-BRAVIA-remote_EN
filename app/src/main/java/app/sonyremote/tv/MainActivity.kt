package app.sonyremote.tv

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import app.sonyremote.tv.ui.DarkRemotePalette
import app.sonyremote.tv.ui.LightRemotePalette
import app.sonyremote.tv.ui.LocalRemotePalette
import app.sonyremote.tv.ui.RemoteApp

/** Single activity: all the UI is Compose, starting at [RemoteApp]. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Light status bar icons over the red top bar (same in light and dark)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        setContent {
            val dark = isSystemInDarkTheme()
            val palette = if (dark) DarkRemotePalette else LightRemotePalette
            MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
                CompositionLocalProvider(LocalRemotePalette provides palette) {
                    RemoteApp()
                }
            }
        }
    }
}
