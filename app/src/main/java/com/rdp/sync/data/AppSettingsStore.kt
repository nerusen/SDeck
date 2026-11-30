package com.rdp.sync.data

import android.content.Context
import android.content.SharedPreferences
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map

enum class AppThemeMode {
    LIGHT, DARK, SYSTEM
}

enum class SessionOrientation {
    LANDSCAPE, PORTRAIT, AUTO
}

data class ResolutionPreset(
    val id: String,
    val name: String,
    val width: Int,
    val height: Int,
    val scalingPercent: Int
)

data class CredentialProfile(
    val id: String,
    val name: String,
    val username: String,
    val password: String,
    val domain: String
)

data class GatewayProfile(
    val id: String,
    val name: String,
    val hostname: String,
    val port: Int,
    val username: String,
    val password: String
)

data class AppSettings(
    val allowDisplayAutoLock: Boolean = false,
    val useUdpTransport: Boolean = true,
    val useScancodeInput: Boolean = false,
    val useTeamsOptimizations: Boolean = false,
    val useEnhancedTouchpadHandling: Boolean = true,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val sessionOrientation: SessionOrientation = SessionOrientation.LANDSCAPE,
    val useHardwareAcceleration: Boolean = true,
    val defaultResolutionMode: String = "MATCH_DEVICE",
    val defaultInputMode: String = "DIRECT_TOUCH",
    val customResolutionPresets: List<ResolutionPreset> = emptyList(),
    val credentialProfiles: List<CredentialProfile> = emptyList(),
    val gatewayProfiles: List<GatewayProfile> = emptyList(),
    val twoFingerTapAction: String = "RIGHT_CLICK",
    val keyboardViewportMode: String = "RESIZE",
    val twoFingerScrollSensitivity: Float = 2.0f,
    val rightClickTriggerMode: String = "ON_HOLD",
    val rightClickHoldDelayMs: Int = 450,
    val lockViewportZoom: Boolean = true,
    val customTransferFolderUri: String = "",
    val customTransferFolderPath: String = ""
)

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "app_settings")

class AppSettingsStore(private val context: Context) {
    private val pinnedPreferences = context.getSharedPreferences(PINNED_PREFERENCES, Context.MODE_PRIVATE)
    private val _pinnedDeviceId = MutableStateFlow(pinnedPreferences.getLong(PINNED_DEVICE_ID, NO_PINNED_DEVICE))
    val pinnedDeviceId: StateFlow<Long> = _pinnedDeviceId

    private val pinnedListener = SharedPreferences.OnSharedPreferenceChangeListener { preferences, key ->
        if (key == PINNED_DEVICE_ID) {
            _pinnedDeviceId.value = preferences.getLong(PINNED_DEVICE_ID, NO_PINNED_DEVICE)
        }
    }

    init {
        pinnedPreferences.registerOnSharedPreferenceChangeListener(pinnedListener)
    }

    private object Keys {
        val ALLOW_DISPLAY_AUTO_LOCK = booleanPreferencesKey("allow_display_auto_lock")
        val USE_UDP_TRANSPORT = booleanPreferencesKey("use_udp_transport")
        val USE_SCANCODE_INPUT = booleanPreferencesKey("use_scancode_input")
        val USE_TEAMS_OPTIMIZATIONS = booleanPreferencesKey("use_teams_optimizations")
        val USE_ENHANCED_TOUCHPAD_HANDLING = booleanPreferencesKey("use_enhanced_touchpad_handling")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SESSION_ORIENTATION = stringPreferencesKey("session_orientation")
        val USE_HARDWARE_ACCELERATION = booleanPreferencesKey("use_hardware_acceleration")
        val DEFAULT_RESOLUTION_MODE = stringPreferencesKey("default_resolution_mode")
        val DEFAULT_INPUT_MODE = stringPreferencesKey("default_input_mode")
        val CUSTOM_RESOLUTION_PRESETS = stringPreferencesKey("custom_resolution_presets")
        val CREDENTIAL_PROFILES = stringPreferencesKey("credential_profiles")
        val GATEWAY_PROFILES = stringPreferencesKey("gateway_profiles")
        val TWO_FINGER_TAP_ACTION = stringPreferencesKey("two_finger_tap_action")
        val KEYBOARD_VIEWPORT_MODE = stringPreferencesKey("keyboard_viewport_mode")
        val TWO_FINGER_SCROLL_SENSITIVITY = floatPreferencesKey("two_finger_scroll_sensitivity")
        val RIGHT_CLICK_TRIGGER_MODE = stringPreferencesKey("right_click_trigger_mode")
        val RIGHT_CLICK_HOLD_DELAY_MS = intPreferencesKey("right_click_hold_delay_ms")
        val LOCK_VIEWPORT_ZOOM = booleanPreferencesKey("lock_viewport_zoom")
        val CUSTOM_TRANSFER_FOLDER_URI = stringPreferencesKey("custom_transfer_folder_uri")
        val CUSTOM_TRANSFER_FOLDER_PATH = stringPreferencesKey("custom_transfer_folder_path")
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
            } ?: AppThemeMode.SYSTEM,
            sessionOrientation = prefs[Keys.SESSION_ORIENTATION]?.let { name ->
                SessionOrientation.entries.find { it.name == name }
            } ?: SessionOrientation.LANDSCAPE,
            useHardwareAcceleration = prefs[Keys.USE_HARDWARE_ACCELERATION] ?: true,
            defaultResolutionMode = prefs[Keys.DEFAULT_RESOLUTION_MODE] ?: "MATCH_DEVICE",
            defaultInputMode = prefs[Keys.DEFAULT_INPUT_MODE]?.takeIf {
                it == "DIRECT_TOUCH" || it == "TRACKPAD"
            } ?: "DIRECT_TOUCH",
            customResolutionPresets = prefs[Keys.CUSTOM_RESOLUTION_PRESETS]?.let { jsonStr ->
                try { decodePresetList(jsonStr) } catch (_: Exception) { emptyList() }
            } ?: emptyList(),
            credentialProfiles = prefs[Keys.CREDENTIAL_PROFILES]?.let { jsonStr ->
                try { decodeCredentialList(jsonStr) } catch (_: Exception) { emptyList() }
            } ?: emptyList(),
            gatewayProfiles = prefs[Keys.GATEWAY_PROFILES]?.let { jsonStr ->
                try { decodeGatewayList(jsonStr) } catch (_: Exception) { emptyList() }
            } ?: emptyList(),
            twoFingerTapAction = prefs[Keys.TWO_FINGER_TAP_ACTION]?.takeIf {
                it == "RIGHT_CLICK" || it == "KEYBOARD"
            } ?: "RIGHT_CLICK",
            keyboardViewportMode = prefs[Keys.KEYBOARD_VIEWPORT_MODE]?.takeIf {
                it == "FIXED_SCROLLABLE"
            } ?: "RESIZE",
            twoFingerScrollSensitivity = (prefs[Keys.TWO_FINGER_SCROLL_SENSITIVITY] ?: 2.0f).coerceIn(0.5f, 4.0f),
            rightClickTriggerMode = prefs[Keys.RIGHT_CLICK_TRIGGER_MODE]?.takeIf {
                it == "ON_RELEASE"
            } ?: "ON_HOLD",
            rightClickHoldDelayMs = (prefs[Keys.RIGHT_CLICK_HOLD_DELAY_MS] ?: 450).coerceIn(250, 1000),
            lockViewportZoom = prefs[Keys.LOCK_VIEWPORT_ZOOM] ?: true,
            customTransferFolderUri = prefs[Keys.CUSTOM_TRANSFER_FOLDER_URI] ?: "",
            customTransferFolderPath = prefs[Keys.CUSTOM_TRANSFER_FOLDER_PATH] ?: ""
        )
    }
    
    private fun encodePresetList(presets: List<ResolutionPreset>): String {
        return presets.joinToString("|") { "${it.id}§${it.name}§${it.width}§${it.height}§${it.scalingPercent}" }
    }
    
    private fun decodePresetList(encoded: String): List<ResolutionPreset> {
        if (encoded.isBlank()) return emptyList()
        return encoded.split("|").mapNotNull { entry ->
            val parts = entry.split("§")
            if (parts.size == 5) {
                try {
                    ResolutionPreset(parts[0], parts[1], parts[2].toInt(), parts[3].toInt(), parts[4].toInt())
                } catch (_: Exception) { null }
            } else null
        }
    }
    
    private fun encodeCredentialList(credentials: List<CredentialProfile>): String {
        return credentials.joinToString("|") { "${it.id}§${it.name}§${it.username}§${it.password}§${it.domain}" }
    }
    
    private fun decodeCredentialList(encoded: String): List<CredentialProfile> {
        if (encoded.isBlank()) return emptyList()
        return encoded.split("|").mapNotNull { entry ->
            val parts = entry.split("§")
            if (parts.size == 5) {
                try {
                    CredentialProfile(parts[0], parts[1], parts[2], parts[3], parts[4])
                } catch (_: Exception) { null }
            } else null
        }
    }
    
    private fun encodeGatewayList(gateways: List<GatewayProfile>): String {
        return gateways.joinToString("|") { "${it.id}§${it.name}§${it.hostname}§${it.port}§${it.username}§${it.password}" }
    }
    
    private fun decodeGatewayList(encoded: String): List<GatewayProfile> {
        if (encoded.isBlank()) return emptyList()
        return encoded.split("|").mapNotNull { entry ->
            val parts = entry.split("§")
            if (parts.size == 6) {
                try {
                    GatewayProfile(parts[0], parts[1], parts[2], parts[3].toInt(), parts[4], parts[5])
                } catch (_: Exception) { null }
            } else null
        }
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
    
    suspend fun updateSessionOrientation(orientation: SessionOrientation) {
        context.dataStore.edit { it[Keys.SESSION_ORIENTATION] = orientation.name }
    }
    
    suspend fun updateUseHardwareAcceleration(value: Boolean) {
        context.dataStore.edit { it[Keys.USE_HARDWARE_ACCELERATION] = value }
    }
    
    suspend fun updateDefaultResolutionMode(mode: String) {
        context.dataStore.edit { it[Keys.DEFAULT_RESOLUTION_MODE] = mode }
    }

    suspend fun setDefaultInputMode(mode: String) {
        val normalized = if (mode == "TRACKPAD") "TRACKPAD" else "DIRECT_TOUCH"
        context.dataStore.edit { it[Keys.DEFAULT_INPUT_MODE] = normalized }
    }
    
    suspend fun updateCustomResolutionPresets(presets: List<ResolutionPreset>) {
        context.dataStore.edit { it[Keys.CUSTOM_RESOLUTION_PRESETS] = encodePresetList(presets) }
    }
    
    suspend fun updateCredentialProfiles(credentials: List<CredentialProfile>) {
        context.dataStore.edit { it[Keys.CREDENTIAL_PROFILES] = encodeCredentialList(credentials) }
    }
    
    suspend fun updateGatewayProfiles(gateways: List<GatewayProfile>) {
        context.dataStore.edit { it[Keys.GATEWAY_PROFILES] = encodeGatewayList(gateways) }
    }

    suspend fun updateTwoFingerTapAction(action: String) {
        val normalized = if (action == "KEYBOARD") "KEYBOARD" else "RIGHT_CLICK"
        context.dataStore.edit { it[Keys.TWO_FINGER_TAP_ACTION] = normalized }
    }

    suspend fun updateKeyboardViewportMode(mode: String) {
        context.dataStore.edit { it[Keys.KEYBOARD_VIEWPORT_MODE] = if (mode == "FIXED_SCROLLABLE") mode else "RESIZE" }
    }

    suspend fun updateTwoFingerScrollSensitivity(value: Float) {
        context.dataStore.edit { it[Keys.TWO_FINGER_SCROLL_SENSITIVITY] = value.coerceIn(0.5f, 4.0f) }
    }

    suspend fun updateRightClickTriggerMode(mode: String) {
        context.dataStore.edit { it[Keys.RIGHT_CLICK_TRIGGER_MODE] = if (mode == "ON_RELEASE") mode else "ON_HOLD" }
    }

    suspend fun updateRightClickHoldDelayMs(value: Int) {
        context.dataStore.edit { it[Keys.RIGHT_CLICK_HOLD_DELAY_MS] = value.coerceIn(250, 1000) }
    }

    suspend fun updateLockViewportZoom(value: Boolean) {
        context.dataStore.edit { it[Keys.LOCK_VIEWPORT_ZOOM] = value }
    }

    suspend fun updateCustomTransferFolder(uri: String, path: String) {
        context.dataStore.edit {
            it[Keys.CUSTOM_TRANSFER_FOLDER_URI] = uri
            it[Keys.CUSTOM_TRANSFER_FOLDER_PATH] = path
        }
    }

    fun setPinnedDevice(deviceId: Long) {
        require(deviceId > 0) { "A pinned device ID must be positive." }
        pinnedPreferences.edit().putLong(PINNED_DEVICE_ID, deviceId).apply()
        requestTileRefresh()
    }

    fun clearPinnedDevice() {
        pinnedPreferences.edit().putLong(PINNED_DEVICE_ID, NO_PINNED_DEVICE).apply()
        requestTileRefresh()
    }

    private fun requestTileRefresh() {
        com.rdp.sync.service.SDeckQuickSettingsTileService.requestRefresh(context)
    }

    companion object {
        const val NO_PINNED_DEVICE = -1L
        private const val PINNED_PREFERENCES = "pinned_connection"
        private const val PINNED_DEVICE_ID = "pinned_device_id"
    }
}
