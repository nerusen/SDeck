package com.rdp.sync.ui.navigation

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.rdp.sync.network.SharedDriveMode
import com.rdp.sync.MainActivity
import com.rdp.sync.RdpSyncApplication
import com.rdp.sync.security.CertificateEndpoint
import com.rdp.sync.storage.PhoneStorageAccess
import com.rdp.sync.ui.screens.AboutScreen
import com.rdp.sync.ui.screens.CredentialsSettingsScreen
import com.rdp.sync.ui.screens.DeviceDetailScreen
import com.rdp.sync.ui.screens.DeviceEditScreen
import com.rdp.sync.ui.screens.DeviceListScreen
import com.rdp.sync.ui.screens.DisplaySettingsScreen
import com.rdp.sync.ui.screens.GatewaySettingsScreen
import com.rdp.sync.ui.screens.GeneralSettingsScreen
import com.rdp.sync.ui.screens.GestureGuideScreen
import com.rdp.sync.ui.screens.KeyboardDockSettingsScreen
import com.rdp.sync.ui.screens.RdpConnectionScreen
import com.rdp.sync.ui.screens.SettingsScreen
import com.rdp.sync.ui.screens.TroubleshootingScreen
import com.rdp.sync.ui.screens.QuickControlScreen
import com.rdp.sync.viewmodel.DeviceViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

@Composable
fun AppNavigation(initialIntent: Intent? = null, navigationIntents: Flow<Intent> = emptyFlow()) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val viewModel: DeviceViewModel = viewModel()
    val uiState by viewModel.uiState.collectAsState()
    val settingsStore = remember(context) { (context.applicationContext as RdpSyncApplication).settingsStore }
    val pinnedDeviceId by settingsStore.pinnedDeviceId.collectAsState()
    // Deliberately not rememberSaveable/SavedStateHandle: process restoration cannot restore a drive grant.
    var sharedDriveGrant by remember { mutableStateOf<Pair<CertificateEndpoint, SharedDriveMode>?>(null) }

    fun navigateFromHome(route: String) {
        navController.navigate(route) {
            popUpTo("device_list") { inclusive = false }
            launchSingleTop = true
        }
    }

    fun handleNavigationIntent(intent: Intent) {
        when {
            intent.getBooleanExtra(MainActivity.EXTRA_OPEN_CREDENTIALS, false) -> navigateFromHome("settings_credentials")
            intent.getBooleanExtra(MainActivity.EXTRA_OPEN_ADD_CONNECTION, false) -> navigateFromHome("device_edit")
            intent.hasExtra(MainActivity.EXTRA_AUTO_CONNECT_DEVICE_ID) -> {
                val deviceId = intent.getLongExtra(MainActivity.EXTRA_AUTO_CONNECT_DEVICE_ID, -1L)
                if (deviceId > 0) navigateFromHome("rdp_connection/$deviceId")
                else navigateFromHome("quick_controls")
            }
            intent.getBooleanExtra(MainActivity.EXTRA_OPEN_QUICK_CONTROLS, false) ->
                navigateFromHome("quick_controls")
            intent.getBooleanExtra(MainActivity.EXTRA_OPEN_SETTINGS, false) ->
                navigateFromHome("settings")
            intent.getBooleanExtra(MainActivity.EXTRA_OPEN_HOME, false) ->
                navigateFromHome("device_list")
        }
    }

    LaunchedEffect(initialIntent) { initialIntent?.let(::handleNavigationIntent) }
    LaunchedEffect(navigationIntents) {
        navigationIntents.collect(::handleNavigationIntent)
    }

    NavHost(
        navController = navController,
        startDestination = "device_list"
    ) {
        composable("device_list") {
            DeviceListScreen(
                uiState = uiState,
                onAddDevice = { navController.navigate("device_edit") },
                onDeviceClick = { deviceId -> navController.navigate("device_detail/$deviceId") },
                onConnectDevice = { deviceId -> 
                    val device = uiState.devices.find { it.id == deviceId }
                    if (device != null) {
                        val endpoint = CertificateEndpoint.of(device.id, device.host, device.port, device.rdpServerName)
                        sharedDriveGrant = if (endpoint != null && PhoneStorageAccess.shouldMountOnConnect(context)) {
                            endpoint to SharedDriveMode.READ_WRITE
                        } else {
                            null
                        }
                        navController.navigate("rdp_connection/${device.id}")
                    }
                },
                onSync = { direction -> viewModel.syncWebdav(direction) },
                onSaveWebDavSettings = { url, username, password -> viewModel.saveWebDavSettings(url, username, password) },
                onTestWebDavSettings = { url, username, password -> viewModel.testWebDavSettings(url, username, password) },
                onMessageShown = { viewModel.clearTransientMessages() },
                onMoveDevice = { deviceId, delta -> viewModel.moveDevice(deviceId, delta) },
                onPinDeviceTop = { deviceId -> viewModel.pinDeviceToTop(deviceId) },
                onNavigateToSettings = { navController.navigate("settings") }
            )
        }

        composable("device_edit") {
            DeviceEditScreen(
                device = null,
                errorMessage = uiState.error,
                isSaving = uiState.isSaving,
                onSave = { device ->
                    viewModel.addDevice(
                        name = device.name,
                        host = device.host,
                        port = device.port,
                        username = device.username,
                        password = device.password,
                        domain = device.domain,
                        rdpServerName = device.rdpServerName,
                        width = device.width,
                        height = device.height,
                        desktopScaleFactor = device.desktopScaleFactor,
                        resolutionMode = device.resolutionMode,
                        launchMode = device.launchMode,
                        remoteAppProgram = device.remoteAppProgram,
                        remoteAppArgs = device.remoteAppArgs,
                        remoteAppWorkDir = device.remoteAppWorkDir,
                        onSaved = { navController.popBackStack() }
                    )
                },
                onCancel = { navController.popBackStack() }
            )
        }

        composable(
            route = "device_edit/{deviceId}",
            arguments = listOf(navArgument("deviceId") { defaultValue = 0L })
        ) { backStackEntry ->
            val deviceId = backStackEntry.arguments?.getLong("deviceId") ?: 0L
            val device = uiState.devices.find { it.id == deviceId }
            if (device != null) {
                DeviceEditScreen(
                    device = device,
                    errorMessage = uiState.error,
                    isSaving = uiState.isSaving,
                    onSave = { updatedDevice ->
                        viewModel.updateDevice(updatedDevice, onSaved = { navController.popBackStack() })
                    },
                    onCancel = { navController.popBackStack() }
                )
            }
        }

        composable(
            route = "device_detail/{deviceId}",
            arguments = listOf(navArgument("deviceId") { defaultValue = 0L })
        ) { backStackEntry ->
            val deviceId = backStackEntry.arguments?.getLong("deviceId") ?: 0L
            val device = uiState.devices.find { it.id == deviceId }
            if (device != null) {
                DeviceDetailScreen(
                    device = device,
                    isPinned = device.id == pinnedDeviceId,
                    onBack = { navController.popBackStack() },
                    onTogglePin = {
                        if (pinnedDeviceId == device.id) settingsStore.clearPinnedDevice()
                        else settingsStore.setPinnedDevice(device.id)
                    },
                    onEdit = { navController.navigate("device_edit/${device.id}") },
                    onConnect = {
                        val endpoint = CertificateEndpoint.of(device.id, device.host, device.port, device.rdpServerName)
                        sharedDriveGrant = if (endpoint != null && PhoneStorageAccess.shouldMountOnConnect(context)) {
                            endpoint to SharedDriveMode.READ_WRITE
                        } else {
                            null
                        }
                        navController.navigate("rdp_connection/${device.id}")
                    },
                    onDelete = {
                        if (pinnedDeviceId == device.id) settingsStore.clearPinnedDevice()
                        viewModel.deleteDevice(device)
                        navController.popBackStack()
                    },
                    onDuplicate = {
                        viewModel.duplicateDevice(device) {
                            navController.popBackStack()
                        }
                    }
                )
            }
        }

        composable(
            route = "rdp_connection/{deviceId}",
            arguments = listOf(navArgument("deviceId") { defaultValue = 0L })
        ) { backStackEntry ->
            val deviceId = backStackEntry.arguments?.getLong("deviceId") ?: 0L
            val device = uiState.devices.find { it.id == deviceId }
            if (device != null) {
                val endpoint = CertificateEndpoint.of(device.id, device.host, device.port, device.rdpServerName)
                val initialMode = sharedDriveGrant?.takeIf { it.first == endpoint }?.second
                    ?: if (endpoint != null && PhoneStorageAccess.shouldMountOnConnect(context)) {
                        SharedDriveMode.READ_WRITE
                    } else {
                        SharedDriveMode.OFF
                    }
                RdpConnectionScreen(
                    device = device,
                    initialSharedDriveMode = initialMode,
                    onBack = { sharedDriveGrant = null; navController.popBackStack() }
                )
            }
        }
        
        composable("settings") {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onNavigateToGeneral = { navController.navigate("settings_general") },
                onNavigateToGestureGuide = { navController.navigate("settings_gesture_guide") },
                onNavigateToKeyboardDock = { navController.navigate("settings_keyboard_dock") },
                onNavigateToDisplay = { navController.navigate("settings_display") },
                onNavigateToGateway = { navController.navigate("settings_gateway") },
                onNavigateToCredentials = { navController.navigate("settings_credentials") },
                onNavigateToTroubleshooting = { navController.navigate("settings_troubleshooting") },
                onNavigateToAbout = { navController.navigate("settings_about") }
            )
        }

        composable("quick_controls") {
            QuickControlScreen(
                onBack = { navController.popBackStack() },
                onQuickRun = { deviceId -> navigateFromHome("rdp_connection/$deviceId") },
                onHome = { navigateFromHome("device_list") },
                onSettings = { navigateFromHome("settings") }
            )
        }
        
        composable("settings_general") {
            GeneralSettingsScreen(onBack = { navController.popBackStack() })
        }

        composable("settings_gesture_guide") {
            GestureGuideScreen(
                onBack = { navController.popBackStack() },
                onOpenControls = { navController.navigate("settings_general") }
            )
        }
        
        composable("settings_display") {
            DisplaySettingsScreen(onBack = { navController.popBackStack() })
        }

        composable("settings_keyboard_dock") {
            KeyboardDockSettingsScreen(onBack = { navController.popBackStack() })
        }
        
        composable("settings_gateway") {
            GatewaySettingsScreen(onBack = { navController.popBackStack() })
        }
        
        composable("settings_credentials") {
            CredentialsSettingsScreen(onBack = { navController.popBackStack() })
        }
        
        composable("settings_troubleshooting") {
            TroubleshootingScreen(onBack = { navController.popBackStack() })
        }
        
        composable("settings_about") {
            AboutScreen(onBack = { navController.popBackStack() })
        }
    }
}
