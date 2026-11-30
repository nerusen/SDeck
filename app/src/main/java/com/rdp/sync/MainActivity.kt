package com.rdp.sync

import android.os.Bundle
import android.os.Build
import android.app.PictureInPictureParams
import android.util.Rational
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
import android.view.inputmethod.InputMethodManager
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.rdp.sync.data.AppThemeMode
import com.rdp.sync.ui.navigation.AppNavigation
import com.rdp.sync.ui.designsystem.theme.SDeckTheme
import com.rdp.sync.ui.rdp.PipPermissionHelper
import kotlinx.coroutines.flow.MutableSharedFlow

class MainActivity : ComponentActivity() {
    private val navigationIntents = MutableSharedFlow<Intent>(extraBufferCapacity = 1)
    var isRdpSessionConnected = false
        private set
    var desktopWidth = 1280
        private set
    var desktopHeight = 720
        private set
    var isDisconnectDialogOpen = false
        private set
    var isSoftKeyboardVisible = false
        private set

    fun setSoftKeyboardVisible(visible: Boolean) {
        isSoftKeyboardVisible = visible
        if (!visible) hideSoftKeyboard()
    }

    fun hideSoftKeyboard() {
        val view = currentFocus ?: window.decorView
        (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager)
            .hideSoftInputFromWindow(view.windowToken, 0)
        if (!isSoftKeyboardVisible) view.clearFocus()
    }

    fun updateRdpSessionPipState(connected: Boolean, width: Int, height: Int, disconnectDialogOpen: Boolean) {
        isRdpSessionConnected = connected
        desktopWidth = width
        desktopHeight = height
        isDisconnectDialogOpen = disconnectDialogOpen
        updatePictureInPictureParams()
    }

    fun buildPictureInPictureParams(): PictureInPictureParams {
        val width = desktopWidth.coerceIn(100, 7680)
        val height = desktopHeight.coerceIn(100, 7680)
        val ratio = when {
            width.toDouble() / height > 2.39 -> Rational(239, 100)
            height.toDouble() / width > 2.39 -> Rational(100, 239)
            else -> Rational(width, height)
        }
        val builder = PictureInPictureParams.Builder().setAspectRatio(ratio)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setAutoEnterEnabled(isRdpSessionConnected && !isDisconnectDialogOpen &&
                PipPermissionHelper.isPictureInPictureAllowed(this))
        }
        return builder.build()
    }

    private fun updatePictureInPictureParams() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            (!isRdpSessionConnected || isDisconnectDialogOpen ||
                !PipPermissionHelper.isPictureInPictureAllowed(this))) {
            setPictureInPictureParams(PictureInPictureParams.Builder().setAutoEnterEnabled(false).build())
            return
        }
        if (isRdpSessionConnected && !isDisconnectDialogOpen &&
            PipPermissionHelper.isPictureInPictureAllowed(this)) {
            setPictureInPictureParams(buildPictureInPictureParams())
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (isRdpSessionConnected && !isDisconnectDialogOpen && !isInPictureInPictureMode &&
            PipPermissionHelper.isPictureInPictureAllowed(this)) {
            runCatching { enterPictureInPictureMode(buildPictureInPictureParams()) }
                .onFailure { Log.w(TAG, "Unable to enter picture-in-picture mode", it) }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            com.rdp.sync.network.RdpConnector.readAndSendAndroidClipboard(applicationContext)
            if (!isSoftKeyboardVisible) hideSoftKeyboard()
        }
    }

    override fun onResume() {
        super.onResume()
        updatePictureInPictureParams()
        if (!isSoftKeyboardVisible) hideSoftKeyboard()
    }

    override fun onPause() {
        if (isSoftKeyboardVisible) setSoftKeyboardVisible(false)
        hideSoftKeyboard()
        super.onPause()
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
