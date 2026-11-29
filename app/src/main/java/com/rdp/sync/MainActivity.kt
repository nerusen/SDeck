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
import android.util.Log
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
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
        syncLauncherShortcuts()
        handleShortcutIntent(intent)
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
        handleShortcutIntent(intent)
        navigationIntents.tryEmit(intent)
    }

    private fun handleShortcutIntent(intent: Intent?) {
        intent ?: return
        if (!intent.hasExtra(EXTRA_SHORTCUT_ACTION)) return
        when (intent.getStringExtra(EXTRA_SHORTCUT_ACTION)) {
            "QUICK_CONNECT" -> {
                val pinnedId = (application as RdpSyncApplication).settingsStore.pinnedDeviceId.value
                if (pinnedId > 0) intent.putExtra(EXTRA_AUTO_CONNECT_DEVICE_ID, pinnedId)
                else intent.putExtra(EXTRA_OPEN_QUICK_CONTROLS, true)
            }
            "SETTINGS" -> intent.putExtra(EXTRA_OPEN_SETTINGS, true)
            "CREDENTIALS" -> intent.putExtra(EXTRA_OPEN_CREDENTIALS, true)
            "ADD_CONNECTION" -> intent.putExtra(EXTRA_OPEN_ADD_CONNECTION, true)
        }
        intent.removeExtra(EXTRA_SHORTCUT_ACTION)
    }

    private fun syncLauncherShortcuts() {
        runCatching {
            val quick = Intent(this, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                putExtra(EXTRA_SHORTCUT_ACTION, "QUICK_CONNECT")
            }
            val settings = Intent(this, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                putExtra(EXTRA_SHORTCUT_ACTION, "SETTINGS")
            }
            val credentials = Intent(this, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                putExtra(EXTRA_SHORTCUT_ACTION, "CREDENTIALS")
            }
            val add = Intent(this, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                putExtra(EXTRA_SHORTCUT_ACTION, "ADD_CONNECTION")
            }
            val shortcuts = listOf(
                ShortcutInfoCompat.Builder(this, "shortcut_quick_connect").setShortLabel(getString(R.string.shortcut_quick_connect)).setLongLabel(getString(R.string.shortcut_quick_connect_long)).setIcon(IconCompat.createWithResource(this, R.drawable.ic_device_desktop)).setIntent(quick).build(),
                ShortcutInfoCompat.Builder(this, "shortcut_settings").setShortLabel(getString(R.string.shortcut_settings)).setLongLabel(getString(R.string.shortcut_settings)).setIcon(IconCompat.createWithResource(this, R.drawable.ic_device_desktop)).setIntent(settings).build(),
                ShortcutInfoCompat.Builder(this, "shortcut_credentials").setShortLabel(getString(R.string.shortcut_credentials)).setLongLabel(getString(R.string.shortcut_credentials)).setIcon(IconCompat.createWithResource(this, R.drawable.ic_device_desktop)).setIntent(credentials).build(),
                ShortcutInfoCompat.Builder(this, "shortcut_add_connection").setShortLabel(getString(R.string.shortcut_add_connection)).setLongLabel(getString(R.string.shortcut_add_connection)).setIcon(IconCompat.createWithResource(this, R.drawable.ic_device_desktop)).setIntent(add).build()
            )
            ShortcutManagerCompat.setDynamicShortcuts(this, shortcuts)
        }.onFailure { Log.w(TAG, "Unable to update launcher shortcuts", it) }
    }

    companion object {
        private const val TAG = "MainActivity"
        const val EXTRA_AUTO_CONNECT_DEVICE_ID = "com.rdp.sync.extra.AUTO_CONNECT_DEVICE_ID"
        const val EXTRA_OPEN_HOME = "com.rdp.sync.extra.OPEN_HOME"
        const val EXTRA_OPEN_SETTINGS = "com.rdp.sync.extra.OPEN_SETTINGS"
        const val EXTRA_OPEN_QUICK_CONTROLS = "com.rdp.sync.extra.OPEN_QUICK_CONTROLS"
        const val EXTRA_OPEN_CREDENTIALS = "com.rdp.sync.extra.OPEN_CREDENTIALS"
        const val EXTRA_OPEN_ADD_CONNECTION = "com.rdp.sync.extra.OPEN_ADD_CONNECTION"
        const val EXTRA_SHORTCUT_ACTION = "EXTRA_SHORTCUT_ACTION"
    }
}
