package com.rdp.sync.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.Alignment
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import com.rdp.sync.R
import com.rdp.sync.RdpSyncApplication
import com.rdp.sync.data.*
import com.rdp.sync.display.DeviceDisplayResolution
import com.rdp.sync.storage.PhoneStorageAccess
import com.rdp.sync.ui.components.*
import com.rdp.sync.ui.designsystem.components.*
import com.rdp.sync.ui.designsystem.theme.SDeckTheme
import com.rdp.sync.ui.designsystem.tokens.SDeckShape
import com.rdp.sync.ui.designsystem.tokens.SDeckSpace
import com.rdp.sync.ui.designsystem.tokens.SDeckType
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings as AndroidSettings
import android.Manifest

private val BuiltInResolutionOptions = listOf(
    "Match this device" to null,
    "1920×1080" to (1920 to 1080),
    "1640×768" to (1640 to 768),
    "1280×720" to (1280 to 720),
    "1024×768" to (1024 to 768)
)

@Composable
fun DeviceEditScreen(
    device: Device?,
    onSave: (Device) -> Unit,
    onCancel: () -> Unit,
    errorMessage: String? = null,
    isSaving: Boolean = false
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val app = context.applicationContext as RdpSyncApplication
    val appSettings by app.settingsStore.settings.collectAsState(initial = AppSettings())

    var name by rememberSaveable(device?.id) { mutableStateOf(device?.name.orEmpty()) }
    var host by rememberSaveable(device?.id) { mutableStateOf(device?.host.orEmpty()) }
    var portText by rememberSaveable(device?.id) { mutableStateOf((device?.port ?: 3389).toString()) }
    var username by rememberSaveable(device?.id) { mutableStateOf(device?.username.orEmpty()) }
    var password by remember(device?.id) { mutableStateOf(device?.password.orEmpty()) }
    var domain by rememberSaveable(device?.id) { mutableStateOf(device?.domain.orEmpty()) }
    var rdpServerName by rememberSaveable(device?.id) { mutableStateOf(device?.rdpServerName.orEmpty()) }
    var showPassword by remember { mutableStateOf(false) }
    var attemptedSave by remember { mutableStateOf(false) }

    var selectedCredentialId by rememberSaveable(device?.id) { mutableStateOf(device?.credentialId.orEmpty()) }
    var saveToCredentials by rememberSaveable { mutableStateOf(false) }

    var orientationOverride by rememberSaveable(device?.id) { mutableStateOf(device?.orientationOverride ?: "GLOBAL") }
    var customWidth by rememberSaveable(device?.id) { mutableStateOf((device?.width ?: 1920).toString()) }
    var customHeight by rememberSaveable(device?.id) { mutableStateOf((device?.height ?: 1080).toString()) }
    var desktopScaleFactor by rememberSaveable(device?.id) { mutableStateOf((device?.desktopScaleFactor ?: 100).toString()) }
    var showCustomResDialog by remember { mutableStateOf(false) }

    val currentRes = "${device?.width ?: 1920}×${device?.height ?: 1080}"
    val builtInMatch = BuiltInResolutionOptions.find { it.first != "Match this device" && it.first == currentRes }
    val customPresetMatch = appSettings.customResolutionPresets.find { "${it.width}×${it.height}" == currentRes }
    val defaultResolution = when (appSettings.defaultResolutionMode) {
        "PRESET_1280x720" -> "1280×720"
        "PRESET_1920x1080" -> "1920×1080"
        else -> appSettings.customResolutionPresets.find { it.id == appSettings.defaultResolutionMode }?.name
            ?: "Match this device"
    }
    val initialResolution = when {
        device == null -> defaultResolution
        device.resolutionMode == "MATCH_DEVICE" -> "Match this device"
        builtInMatch != null -> builtInMatch.first
        customPresetMatch != null -> customPresetMatch.name
        else -> "Custom"
    }
    var selectedResolution by rememberSaveable(device?.id, defaultResolution.takeIf { device == null }) {
        mutableStateOf(initialResolution)
    }

    var gatewayId by rememberSaveable(device?.id) { mutableStateOf(device?.gatewayId.orEmpty()) }
    var bypassGatewayForLocal by rememberSaveable(device?.id) { mutableStateOf(device?.bypassGatewayForLocal ?: true) }
    var showAddGatewayDialog by remember { mutableStateOf(false) }

    var soundMode by rememberSaveable(device?.id) { mutableStateOf(device?.soundMode ?: "LOCAL") }
    var redirectMicrophone by rememberSaveable(device?.id) { mutableStateOf(device?.redirectMicrophone ?: false) }
    var redirectCamera by rememberSaveable(device?.id) { mutableStateOf(device?.redirectCamera ?: false) }
    var redirectStorage by rememberSaveable(device?.id) { mutableStateOf(device?.redirectStorage ?: false) }
    var clipboardSync by rememberSaveable(device?.id) { mutableStateOf(device?.clipboardSync ?: true) }
    var inputMode by rememberSaveable(device?.id, appSettings.defaultInputMode) {
        mutableStateOf(device?.inputMode ?: appSettings.defaultInputMode)
    }
    var redirectLocation by rememberSaveable(device?.id) { mutableStateOf(device?.redirectLocation ?: false) }

    var adminMode by rememberSaveable(device?.id) { mutableStateOf(device?.adminMode ?: false) }
    var swapMouseButtons by rememberSaveable(device?.id) { mutableStateOf(device?.swapMouseButtons ?: false) }
    var launchMode by rememberSaveable(device?.id) { mutableStateOf(device?.launchMode ?: "DESKTOP") }
    var remoteAppProgram by rememberSaveable(device?.id) { mutableStateOf(device?.remoteAppProgram.orEmpty()) }
    var remoteAppArgs by rememberSaveable(device?.id) { mutableStateOf(device?.remoteAppArgs.orEmpty()) }
    var remoteAppWorkDir by rememberSaveable(device?.id) { mutableStateOf(device?.remoteAppWorkDir.orEmpty()) }

    // Task 6: Permission launchers for runtime permissions
    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) redirectMicrophone = false
    }
    
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) redirectCamera = false
    }
    
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.values.any { !it }) redirectLocation = false
    }
    
    val storagePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            if (results.values.any { !it }) redirectStorage = false
        }
    }

    LaunchedEffect(selectedCredentialId) {
        if (selectedCredentialId.isNotEmpty() && selectedCredentialId != "CUSTOM") {
            val cred = appSettings.credentialProfiles.find { it.id == selectedCredentialId }
            if (cred != null) {
                username = cred.username
                password = cred.password
                domain = cred.domain
            }
        }
    }

    val port = portText.toIntOrNull()
    val validPort = port != null && port in 1..65535
    val validRequired = name.isNotBlank() && host.isNotBlank()
    val canSave = !isSaving && (device?.credentialUnavailable != true || password.isNotEmpty())

    fun save() {
        attemptedSave = true
        if (!canSave || !validPort || !validRequired) return

        val (w, h, scale) = when {
            selectedResolution == "Match this device" -> {
                val landscape = when (orientationOverride) {
                    "LANDSCAPE" -> true
                    "PORTRAIT" -> false
                    "AUTO" -> context.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
                    else -> when (appSettings.sessionOrientation.name) {
                        "LANDSCAPE" -> true
                        "PORTRAIT" -> false
                        else -> context.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
                    }
                }
                val size = DeviceDisplayResolution.displaySize(context, landscape)
                Triple(size.width, size.height, 100)
            }
            selectedResolution == "Custom" -> {
                val cw = customWidth.toIntOrNull() ?: 1920
                val ch = customHeight.toIntOrNull() ?: 1080
                val cs = desktopScaleFactor.toIntOrNull()?.coerceIn(100, 500) ?: 100
                Triple(cw, ch, cs)
            }
            else -> {
                val builtIn = BuiltInResolutionOptions.find { it.first == selectedResolution }
                if (builtIn != null && builtIn.second != null) {
                    Triple(builtIn.second!!.first, builtIn.second!!.second, 100)
                } else {
                    val preset = appSettings.customResolutionPresets.find { it.name == selectedResolution }
                    if (preset != null) {
                        Triple(preset.width, preset.height, preset.scalingPercent)
                    } else {
                        Triple(1920, 1080, 100)
                    }
                }
            }
        }

        if (saveToCredentials && username.isNotBlank()) {
            val credId = UUID.randomUUID().toString()
            val newCred = CredentialProfile(
                id = credId,
                name = "$username@${domain.ifEmpty { "default" }}",
                username = username,
                password = password,
                domain = domain
            )
            val existing = appSettings.credentialProfiles.toMutableList()
            existing.removeAll { it.username == username && it.domain == domain }
            existing.add(newCred)
            CoroutineScope(Dispatchers.IO).launch {
                app.settingsStore.updateCredentialProfiles(existing)
            }
        }

        CoroutineScope(Dispatchers.IO).launch {
            app.settingsStore.setDefaultInputMode(inputMode)
        }

        onSave(
            Device(
                id = device?.id ?: 0,
                name = name,
                host = host,
                port = requireNotNull(port),
                username = username,
                password = password,
                domain = domain,
                rdpServerName = rdpServerName,
                width = w,
                height = h,
                clipboardSync = clipboardSync,
                remoteAudio = soundMode == "REMOTE",
                adminMode = adminMode,
                orientationOverride = orientationOverride,
                soundMode = soundMode,
                redirectMicrophone = redirectMicrophone,
                redirectCamera = redirectCamera,
                redirectLocation = redirectLocation,
                redirectStorage = redirectStorage,
                swapMouseButtons = swapMouseButtons,
                desktopScaleFactor = scale,
                resolutionMode = if (selectedResolution == "Match this device") "MATCH_DEVICE" else "PROFILE",
                inputMode = inputMode,
                gatewayId = gatewayId,
                bypassGatewayForLocal = bypassGatewayForLocal,
                credentialId = if (selectedCredentialId == "CUSTOM") "" else selectedCredentialId,
                launchMode = launchMode,
                remoteAppProgram = remoteAppProgram.trim(),
                remoteAppArgs = remoteAppArgs.trim(),
                remoteAppWorkDir = remoteAppWorkDir.trim()
            )
        )
    }

    BackHandler(enabled = isSaving) {}

    Box(Modifier.fillMaxSize().background(SDeckTheme.colors.canvas)) {
        val safe = WindowInsets.safeDrawing.asPaddingValues()
        val dir = LocalLayoutDirection.current

        Column(Modifier.fillMaxSize()) {
            GlassEditHeader(
                title = stringResource(if (device == null) R.string.add_device else R.string.edit_device),
                onBack = onCancel,
                canGoBack = !isSaving
            )

            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = safe.calculateStartPadding(dir) + SDeckSpace.s16,
                        top = safe.calculateTopPadding() + SDeckSpace.s12,
                        end = safe.calculateEndPadding(dir) + SDeckSpace.s16,
                        bottom = safe.calculateBottomPadding() + SDeckSpace.s16,
                    ),
                verticalArrangement = Arrangement.spacedBy(SDeckSpace.s16)
            ) {
                if (!errorMessage.isNullOrBlank()) {
                    ProductNotice(UiMessages.text(context, errorMessage), error = true)
                }
                if (device?.credentialUnavailable == true) {
                    ProductNotice(
                        stringResource(
                            if (device.passwordFormat == 2) R.string.credential_missing_help
                            else R.string.credential_locked_help
                        ),
                        error = true
                    )
                }

                Box(Modifier.clip(SDeckShape.card).background(SDeckTheme.colors.surface).border(SDeckShape.hairline, SDeckTheme.colors.border, SDeckShape.card)) {
                    Column(
                        Modifier.padding(SDeckSpace.s16),
                        verticalArrangement = Arrangement.spacedBy(SDeckSpace.s16)
                    ) {
                        SectionHeader(stringResource(R.string.connection_info))
                        SDeckTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = stringResource(R.string.connection_name),
                            singleLine = true,
                            enabled = !isSaving,
                            errorText = if (attemptedSave && name.isBlank()) stringResource(R.string.validation_required) else null
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(SDeckSpace.s8)
                        ) {
                            SDeckTextField(
                                value = host,
                                onValueChange = { host = it },
                                label = stringResource(R.string.host),
                                mono = true,
                                singleLine = true,
                                enabled = !isSaving,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                                errorText = if (attemptedSave && host.isBlank()) stringResource(R.string.validation_required) else null,
                                modifier = Modifier.weight(0.7f)
                            )
                            SDeckTextField(
                                value = portText,
                                onValueChange = { portText = it },
                                label = stringResource(R.string.port),
                                mono = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                enabled = !isSaving,
                                errorText = if (attemptedSave && !validPort) stringResource(R.string.validation_port) else null,
                                modifier = Modifier.weight(0.3f)
                            )
                        }
                    }
                }

                Box(Modifier.clip(SDeckShape.card).background(SDeckTheme.colors.surface).border(SDeckShape.hairline, SDeckTheme.colors.border, SDeckShape.card)) {
                    Column(
                        Modifier.padding(SDeckSpace.s16),
                        verticalArrangement = Arrangement.spacedBy(SDeckSpace.s16)
                    ) {
                        SectionHeader(stringResource(R.string.credentials_section))

                        val credOptions = listOf("CUSTOM" to stringResource(R.string.credential_custom)) +
                                appSettings.credentialProfiles.map { it.id to it.name }
                        SDeckDropdown(
                            label = stringResource(R.string.credential_saved_label),
                            options = credOptions,
                            selectedValue = if (selectedCredentialId.isEmpty()) "CUSTOM" else selectedCredentialId,
                            onSelect = { selectedCredentialId = it },
                            enabled = !isSaving
                        )

                        SDeckTextField(
                            value = username,
                            onValueChange = { username = it; selectedCredentialId = "CUSTOM" },
                            label = stringResource(R.string.username),
                            mono = true,
                            singleLine = true,
                            enabled = !isSaving
                        )
                        SDeckTextField(
                            value = password,
                            onValueChange = { password = it; selectedCredentialId = "CUSTOM" },
                            label = stringResource(R.string.password),
                            singleLine = true,
                            enabled = !isSaving,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            trailing = {
                                SDeckIconButton(
                                    icon = rememberVectorPainter(if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility),
                                    contentDescription = stringResource(
                                        if (showPassword) R.string.hide_password else R.string.show_password
                                    ),
                                    onClick = { showPassword = !showPassword }
                                )
                            }
                        )
                        SDeckTextField(
                            value = domain,
                            onValueChange = { domain = it; selectedCredentialId = "CUSTOM" },
                            label = stringResource(R.string.domain),
                            mono = true,
                            singleLine = true,
                            enabled = !isSaving
                        )

                        SDeckToggleRow(
                            label = stringResource(R.string.credential_save_toggle),
                            checked = saveToCredentials,
                            onCheckedChange = { saveToCredentials = it },
                            enabled = !isSaving
                        )
                    }
                }

                Box(Modifier.clip(SDeckShape.card).background(SDeckTheme.colors.surface).border(SDeckShape.hairline, SDeckTheme.colors.border, SDeckShape.card)) {
                    Column(
                        Modifier.padding(SDeckSpace.s16),
                        verticalArrangement = Arrangement.spacedBy(SDeckSpace.s16)
                    ) {
                        SectionHeader(stringResource(R.string.display_section))

                        val orientOptions = listOf(
                            "GLOBAL" to stringResource(R.string.orientation_global),
                            "LANDSCAPE" to stringResource(R.string.orientation_landscape),
                            "PORTRAIT" to stringResource(R.string.orientation_portrait),
                            "AUTO" to stringResource(R.string.orientation_auto)
                        )
                        SDeckDropdown(
                            label = stringResource(R.string.orientation_label),
                            options = orientOptions,
                            selectedValue = orientationOverride,
                            onSelect = { orientationOverride = it },
                            enabled = !isSaving
                        )

                        val allResolutionOptions = BuiltInResolutionOptions.map { it.first } +
                                appSettings.customResolutionPresets.map { it.name } +
                                listOf("Custom")
                        SDeckDropdown(
                            label = stringResource(R.string.resolution),
                            options = allResolutionOptions.map { it to it },
                            selectedValue = selectedResolution,
                            onSelect = { selectedResolution = it },
                            enabled = !isSaving
                        )

                        Text(
                            stringResource(R.string.input_mode),
                            style = SDeckType.secondary.copy(color = SDeckTheme.colors.textSecondary)
                        )
                        SegmentedControl(
                            options = listOf("DIRECT_TOUCH", "TRACKPAD"),
                            selectedOption = inputMode,
                            onOptionSelected = { if (!isSaving) inputMode = it },
                            optionLabel = {
                                context.getString(
                                    if (it == "TRACKPAD") R.string.trackpad_cursor
                                    else R.string.direct_touch_option
                                )
                            }
                        )

                        if (selectedResolution == "Custom") {
                            Row(horizontalArrangement = Arrangement.spacedBy(SDeckSpace.s8)) {
                                SDeckTextField(
                                    value = customWidth,
                                    onValueChange = { customWidth = it },
                                    label = stringResource(R.string.resolution_width),
                                    mono = true,
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    enabled = !isSaving,
                                    modifier = Modifier.weight(1f)
                                )
                                SDeckTextField(
                                    value = customHeight,
                                    onValueChange = { customHeight = it },
                                    label = stringResource(R.string.resolution_height),
                                    mono = true,
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    enabled = !isSaving,
                                    modifier = Modifier.weight(1f)
                                )
                                SDeckTextField(
                                    value = desktopScaleFactor,
                                    onValueChange = { desktopScaleFactor = it },
                                    label = stringResource(R.string.resolution_scaling),
                                    mono = true,
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    enabled = !isSaving,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                Box(Modifier.clip(SDeckShape.card).background(SDeckTheme.colors.surface).border(SDeckShape.hairline, SDeckTheme.colors.border, SDeckShape.card)) {
                    Column(
                        Modifier.padding(SDeckSpace.s16),
                        verticalArrangement = Arrangement.spacedBy(SDeckSpace.s16)
                    ) {
                        SectionHeader(stringResource(R.string.gateway_section))

                        val gatewayOptions = listOf("" to stringResource(R.string.gateway_none)) +
                                appSettings.gatewayProfiles.map { it.id to it.name }
                        SDeckDropdown(
                            label = stringResource(R.string.gateway_label),
                            options = gatewayOptions,
                            selectedValue = gatewayId,
                            onSelect = { gatewayId = it },
                            enabled = !isSaving
                        )

                        if (gatewayId.isNotEmpty()) {
                            SDeckToggleRow(
                                label = stringResource(R.string.gateway_bypass_local),
                                checked = bypassGatewayForLocal,
                                onCheckedChange = { bypassGatewayForLocal = it },
                                enabled = !isSaving
                            )
                        }
                    }
                }

                Box(Modifier.clip(SDeckShape.card).background(SDeckTheme.colors.surface).border(SDeckShape.hairline, SDeckTheme.colors.border, SDeckShape.card)) {
                    Column(
                        Modifier.padding(SDeckSpace.s16),
                        verticalArrangement = Arrangement.spacedBy(SDeckSpace.s16)
                    ) {
                        SectionHeader(stringResource(R.string.redirection_section))

                        val soundOptions = listOf(
                            "LOCAL" to stringResource(R.string.sound_local),
                            "REMOTE" to stringResource(R.string.sound_remote),
                            "NONE" to stringResource(R.string.sound_none)
                        )
                        SDeckDropdown(
                            label = stringResource(R.string.sound_label),
                            options = soundOptions,
                            selectedValue = soundMode,
                            onSelect = { soundMode = it },
                            enabled = !isSaving
                        )

                        SDeckToggleRow(
                            label = stringResource(R.string.redirect_microphone),
                            checked = redirectMicrophone,
                            onCheckedChange = { 
                                if (it && context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != 
                                    android.content.pm.PackageManager.PERMISSION_GRANTED) {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                                redirectMicrophone = it 
                            },
                            enabled = !isSaving
                        )
                        SDeckToggleRow(
                            label = stringResource(R.string.redirect_camera),
                            checked = redirectCamera,
                            onCheckedChange = { 
                                if (it && context.checkSelfPermission(Manifest.permission.CAMERA) != 
                                    android.content.pm.PackageManager.PERMISSION_GRANTED) {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                                redirectCamera = it 
                            },
                            enabled = !isSaving
                        )
                        SDeckToggleRow(
                            label = stringResource(R.string.redirect_storage),
                            checked = redirectStorage,
                            onCheckedChange = { 
                                if (it) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                        if (!Environment.isExternalStorageManager()) {
                                            val intent = Intent(AndroidSettings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                                                data = Uri.parse("package:${context.packageName}")
                                            }
                                            context.startActivity(intent)
                                        }
                                    } else {
                                        if (context.checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) != 
                                            android.content.pm.PackageManager.PERMISSION_GRANTED) {
                                            storagePermissionLauncher.launch(arrayOf(
                                                Manifest.permission.READ_EXTERNAL_STORAGE,
                                                Manifest.permission.WRITE_EXTERNAL_STORAGE
                                            ))
                                        }
                                    }
                                }
                                redirectStorage = it 
                            },
                            enabled = !isSaving
                        )
                        SDeckToggleRow(
                            label = stringResource(R.string.redirect_clipboard),
                            checked = clipboardSync,
                            onCheckedChange = { clipboardSync = it },
                            enabled = !isSaving
                        )
                        SDeckToggleRow(
                            label = stringResource(R.string.redirect_location),
                            checked = redirectLocation,
                            onCheckedChange = { 
                                if (it && context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != 
                                    android.content.pm.PackageManager.PERMISSION_GRANTED) {
                                    locationPermissionLauncher.launch(arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    ))
                                }
                                redirectLocation = it 
                            },
                            enabled = !isSaving
                        )
                    }
                }

                Box(Modifier.clip(SDeckShape.card).background(SDeckTheme.colors.surface).border(SDeckShape.hairline, SDeckTheme.colors.border, SDeckShape.card)) {
                    Column(
                        Modifier.padding(SDeckSpace.s16),
                        verticalArrangement = Arrangement.spacedBy(SDeckSpace.s16)
                    ) {
                        SectionHeader(stringResource(R.string.application_launch_mode))
                        SDeckDropdown(
                            label = stringResource(R.string.application_launch_mode),
                            options = listOf(
                                "DESKTOP" to stringResource(R.string.launch_full_desktop),
                                "ALTERNATE_SHELL" to stringResource(R.string.launch_alternate_shell),
                                "REMOTE_APP" to stringResource(R.string.launch_remote_app)
                            ),
                            selectedValue = launchMode,
                            onSelect = { launchMode = it },
                            enabled = !isSaving
                        )
                        if (launchMode == "ALTERNATE_SHELL") {
                            Box(
                                Modifier.clip(SDeckShape.control)
                                    .background(SDeckTheme.colors.surfaceElevated)
                                    .border(SDeckShape.hairline, SDeckTheme.colors.border, SDeckShape.control)
                                    .padding(SDeckSpace.s12)
                            ) {
                                Text(
                                    stringResource(R.string.alternate_shell_logon_guidance),
                                    style = SDeckType.meta.copy(color = SDeckTheme.colors.textSecondary)
                                )
                            }
                        } else if (launchMode == "REMOTE_APP") {
                            val serverEnableCommand = stringResource(R.string.remote_app_enable_command)
                            Column(verticalArrangement = Arrangement.spacedBy(SDeckSpace.s8)) {
                                Box(
                                    Modifier.clip(SDeckShape.control)
                                        .background(SDeckTheme.colors.surfaceElevated)
                                        .border(SDeckShape.hairline, SDeckTheme.colors.border, SDeckShape.control)
                                        .padding(SDeckSpace.s12)
                                ) {
                                    Text(
                                        stringResource(R.string.remote_app_server_guidance),
                                        style = SDeckType.meta.copy(color = SDeckTheme.colors.textSecondary)
                                    )
                                }
                                Row(
                                    Modifier.fillMaxWidth()
                                        .clip(SDeckShape.control)
                                        .background(SDeckTheme.colors.surface)
                                        .border(SDeckShape.hairline, SDeckTheme.colors.border, SDeckShape.control)
                                        .clickable(role = Role.Button) {
                                            clipboardManager.setText(AnnotatedString(serverEnableCommand))
                                        }
                                        .padding(horizontal = SDeckSpace.s12, vertical = SDeckSpace.s8),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.ContentCopy,
                                        contentDescription = null,
                                        tint = SDeckTheme.colors.textPrimary
                                    )
                                    Spacer(Modifier.width(SDeckSpace.s8))
                                    Text(
                                        stringResource(R.string.copy_remote_app_enable_command),
                                        style = SDeckType.meta.copy(color = SDeckTheme.colors.textPrimary)
                                    )
                                }
                            }
                        }
                        if (launchMode != "DESKTOP") {
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(SDeckSpace.s8)) {
                                val presets = listOf(
                                    "code" to R.string.app_preset_vscode,
                                    "chrome" to R.string.app_preset_chrome,
                                    "msedge" to R.string.app_preset_edge,
                                    "explorer.exe" to R.string.app_preset_explorer,
                                    "powershell.exe" to R.string.app_preset_powershell
                                )
                                presets.forEach { (program, label) ->
                                    SDeckButton(text = stringResource(label), onClick = { remoteAppProgram = program }, variant = SDeckButtonVariant.Default)
                                }
                                SDeckButton(text = stringResource(R.string.app_preset_custom), onClick = { remoteAppProgram = "" }, variant = SDeckButtonVariant.Default)
                            }
                            SDeckTextField(value = remoteAppProgram, onValueChange = { remoteAppProgram = it }, label = stringResource(R.string.remote_app_program), mono = true, singleLine = true, enabled = !isSaving)
                            SDeckTextField(value = remoteAppArgs, onValueChange = { remoteAppArgs = it }, label = stringResource(R.string.remote_app_args), mono = true, singleLine = true, enabled = !isSaving)
                            if (launchMode == "ALTERNATE_SHELL" || launchMode == "REMOTE_APP") {
                                SDeckTextField(value = remoteAppWorkDir, onValueChange = { remoteAppWorkDir = it }, label = stringResource(R.string.remote_app_workdir), mono = true, singleLine = true, enabled = !isSaving)
                            }
                        }
                    }
                }

                Box(Modifier.clip(SDeckShape.card).background(SDeckTheme.colors.surface).border(SDeckShape.hairline, SDeckTheme.colors.border, SDeckShape.card)) {
                    Column(
                        Modifier.padding(SDeckSpace.s16),
                        verticalArrangement = Arrangement.spacedBy(SDeckSpace.s16)
                    ) {
                        SectionHeader(stringResource(R.string.server_options_section))
                        SDeckTextField(
                            value = rdpServerName,
                            onValueChange = { rdpServerName = it },
                            label = stringResource(R.string.server_name),
                            placeholder = stringResource(R.string.server_name_hint),
                            mono = true,
                            singleLine = true,
                            enabled = !isSaving
                        )
                        SDeckToggleRow(
                            label = stringResource(R.string.session_option_admin),
                            checked = adminMode,
                            onCheckedChange = { adminMode = it },
                            enabled = !isSaving
                        )
                        SDeckToggleRow(
                            label = stringResource(R.string.swap_mouse_buttons),
                            checked = swapMouseButtons,
                            onCheckedChange = { swapMouseButtons = it },
                            enabled = !isSaving
                        )
                    }
                }

                SDeckButton(
                    text = stringResource(if (isSaving) R.string.saving else R.string.save_connection),
                    onClick = ::save,
                    enabled = canSave,
                    variant = SDeckButtonVariant.Default,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(SDeckSpace.s16))
            }
        }
    }
}

@Composable
private fun GlassEditHeader(title: String, onBack: () -> Unit, canGoBack: Boolean) {
    val c = SDeckTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .background(c.surface)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .padding(horizontal = SDeckSpace.s8, vertical = SDeckSpace.s8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SDeckSpace.s8)
    ) {
        SDeckIconButton(
            icon = rememberVectorPainter(Icons.AutoMirrored.Filled.ArrowBack),
            contentDescription = stringResource(R.string.back),
            onClick = onBack,
            enabled = canGoBack
        )
        Text(
            title,
            style = SDeckType.heading.copy(color = c.textPrimary),
            modifier = Modifier.weight(1f)
        )
    }
}
