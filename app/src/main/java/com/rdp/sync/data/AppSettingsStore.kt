package com.rdp.sync.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class AppThemeMode {
    LIGHT, DARK, SYSTEM
}

data class AppSettings(
    val allowDisplayAutoLock: Boolean = false,
    val useUdpTransport: Boolean = true,
    val useScancodeInput: Boolean = false,
    val useTeamsOptimizations: Boolean = false,
    val useEnhancedTouchpadHandling: Boolean = true,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM
)

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "app_settings")

class AppSettingsStore(private val context: Context) {
    private object Keys {
        val ALLOW_DISPLAY_AUTO_LOCK = booleanPreferencesKey("allow_display_auto_lock")
        val USE_UDP_TRANSPORT = booleanPreferencesKey("use_udp_transport")
        val USE_SCANCODE_INPUT = booleanPreferencesKey("use_scancode_input")
        val USE_TEAMS_OPTIMIZATIONS = booleanPreferencesKey("use_teams_optimizations")
        val USE_ENHANCED_TOUCHPAD_HANDLING = booleanPreferencesKey("use_enhanced_touchpad_handling")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            allowDisplayAutoLock = prefs[Keys.ALLOW_DISPLAY_AUTO_LOCK] ?: false,
            useUdpTransport = prefs[Keys.USE_UDP_TRANSPORT] ?: true,
            useScancodeInput = prefs[Keys.USE_SCANCODE_INPUT] ?: false,
            useTeamsOptimizations = prefs[Keys.USE_TEAMS_OPTIMIZATIONS] ?: false,
            useEnhancedTouchpadHandling = prefs[Keys.USE_ENHANCED_TOUCHPAD_HANDLING] ?: true,
            themeMode = prefs[Keys.THEME_MODE]?.let { name ->
                AppThemeMode.entries.find { it.name == name }
            } ?: AppThemeMode.SYSTEM
        )
    }

    suspend fun updateAllowDisplayAutoLock(value: Boolean) {
        context.dataStore.edit { it[Keys.ALLOW_DISPLAY_AUTO_LOCK] = value }
    }

    suspend fun updateUseUdpTransport(value: Boolean) {
        context.dataStore.edit { it[Keys.USE_UDP_TRANSPORT] = value }
    }

    suspend fun updateUseScancodeInput(value: Boolean) {
        context.dataStore.edit { it[Keys.USE_SCANCODE_INPUT] = value }
    }

    suspend fun updateUseTeamsOptimizations(value: Boolean) {
        context.dataStore.edit { it[Keys.USE_TEAMS_OPTIMIZATIONS] = value }
    }

    suspend fun updateUseEnhancedTouchpadHandling(value: Boolean) {
        context.dataStore.edit { it[Keys.USE_ENHANCED_TOUCHPAD_HANDLING] = value }
    }

    suspend fun updateThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }
}
