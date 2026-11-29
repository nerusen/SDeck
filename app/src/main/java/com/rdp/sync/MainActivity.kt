package com.rdp.sync

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import android.content.Intent
import com.rdp.sync.data.AppThemeMode
import com.rdp.sync.ui.navigation.AppNavigation
import com.rdp.sync.ui.designsystem.theme.SDeckTheme
import kotlinx.coroutines.flow.MutableSharedFlow

class MainActivity : ComponentActivity() {
    private val navigationIntents = MutableSharedFlow<Intent>(extraBufferCapacity = 1)

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) com.rdp.sync.network.RdpConnector.readAndSendAndroidClipboard(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val store = (application as RdpSyncApplication).settingsStore
        setContent {
            val settings by store.settings.collectAsState(initial = com.rdp.sync.data.AppSettings())
            val systemDark = isSystemInDarkTheme()
            val useDark = when (settings.themeMode) {
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
                AppThemeMode.SYSTEM -> systemDark
            }
            SDeckTheme(useDarkTheme = useDark) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation(initialIntent = intent, navigationIntents = navigationIntents)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        navigationIntents.tryEmit(intent)
    }

    companion object {
        const val EXTRA_AUTO_CONNECT_DEVICE_ID = "com.rdp.sync.extra.AUTO_CONNECT_DEVICE_ID"
        const val EXTRA_OPEN_HOME = "com.rdp.sync.extra.OPEN_HOME"
        const val EXTRA_OPEN_SETTINGS = "com.rdp.sync.extra.OPEN_SETTINGS"
        const val EXTRA_OPEN_QUICK_CONTROLS = "com.rdp.sync.extra.OPEN_QUICK_CONTROLS"
    }
}
