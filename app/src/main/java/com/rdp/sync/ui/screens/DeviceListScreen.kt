package com.rdp.sync.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.rdp.sync.R
import com.rdp.sync.data.Device
import com.rdp.sync.RdpSyncApplication
import com.rdp.sync.manager.SyncDirection
import com.rdp.sync.network.ServerProbeResult
import com.rdp.sync.network.ServerStatusProbe
import com.rdp.sync.ui.components.*
import com.rdp.sync.ui.designsystem.components.*
import com.rdp.sync.ui.designsystem.motion.MorphContainer
import com.rdp.sync.ui.designsystem.theme.SDeckTheme
import com.rdp.sync.ui.designsystem.tokens.SDeckShape
import com.rdp.sync.ui.designsystem.tokens.SDeckSpace
import com.rdp.sync.ui.designsystem.tokens.SDeckType
import com.rdp.sync.viewmodel.UiState

private fun Device.toCardUi() = DeviceCardUi(
    id = id,
    name = name,
    hostPort = "$host:$port",
    resolution = "$width×$height",
    os = DeviceOsKind.Unknown,
    nla = false,
    admin = false,
)



@Composable
fun DeviceListScreen(
    uiState: UiState,
    onAddDevice: () -> Unit,
    onDeviceClick: (Long) -> Unit,
    onConnectDevice: (Long) -> Unit = onDeviceClick,
    onSync: (SyncDirection) -> Unit,
    onSaveWebDavSettings: (String, String, String) -> Unit,
    onTestWebDavSettings: (String, String, String) -> Unit,
    onMessageShown: () -> Unit,
    onSharedSpace: () -> Unit = {},
    onMoveDevice: (Long, Int) -> Unit = { _, _ -> },
    onPinDeviceTop: (Long) -> Unit = {},
    onNavigateToSettings: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val settingsStore = (context.applicationContext as RdpSyncApplication).settingsStore
    val pinnedDeviceId by settingsStore.pinnedDeviceId.collectAsState()
    val syncDescription = stringResource(R.string.sync)
    val syncingDescription = stringResource(R.string.sync_in_progress)
    val refreshStatusDescription = stringResource(R.string.refresh_status)
    val probeResults = remember { mutableStateMapOf<Long, ServerProbeResult>() }
    var statusRefresh by remember { mutableIntStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }
    var showSyncMenu by remember { mutableStateOf(false) }
    var pendingSync by remember { mutableStateOf<SyncDirection?>(null) }
    var reorderMode by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val snackbar = remember { SnackbarHostState() }

    fun togglePinnedDevice(deviceId: Long) {
        if (pinnedDeviceId == deviceId) settingsStore.clearPinnedDevice()
        else settingsStore.setPinnedDevice(deviceId)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) statusRefresh++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(uiState.devices, statusRefresh) {
        uiState.devices.forEach { device ->
            probeResults[device.id] = ServerProbeResult.Checking
            if (statusRefresh > 0) ServerStatusProbe.invalidate(device.host, device.port)
        }
        ServerStatusProbe.probeAll(uiState.devices).forEach { (id, result) ->
            probeResults[id] = result
        }
    }

    LaunchedEffect(uiState.devices.size) {
        if (uiState.devices.size < 2) reorderMode = false
    }
    LaunchedEffect(uiState.error, uiState.message, showSettings) {
        val text = uiState.error ?: uiState.message
        if (!text.isNullOrBlank() && !showSettings) {
            snackbar.showSnackbar(UiMessages.text(context, text))
            onMessageShown()
        }
    }

    val pinnedDevice = remember(uiState.devices, pinnedDeviceId) {
        uiState.devices.firstOrNull { it.id == pinnedDeviceId }
    }
    val showPinned = pinnedDevice != null && !reorderMode && searchQuery.isEmpty()
    val filteredDevices = remember(uiState.devices, searchQuery) {
        if (searchQuery.isEmpty()) uiState.devices
        else uiState.devices.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
            it.host.contains(searchQuery, ignoreCase = true)
        }
    }
    val gridDevices = remember(filteredDevices, pinnedDevice, showPinned) {
        if (showPinned) filteredDevices.filter { it.id != pinnedDevice!!.id } else filteredDevices
    }

    Box {
        Box(Modifier.fillMaxSize().background(SDeckTheme.colors.canvas)) {
            val safe = WindowInsets.safeDrawing.asPaddingValues()
            val dir = LocalLayoutDirection.current

            Column(Modifier.fillMaxSize()) {
                GlassHeader(
                    webDavLoaded = uiState.webDavSettingsLoaded,
                    isSyncing = uiState.isSyncing,
                    syncDescription = syncDescription,
                    syncingDescription = syncingDescription,
                    onSyncClick = { showSyncMenu = true },
                    onRefreshStatus = { statusRefresh++ },
                    refreshStatusDescription = refreshStatusDescription,
                    onSettingsClick = onNavigateToSettings,
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    showReorder = uiState.devices.size >= 2,
                    reorderMode = reorderMode,
                    onToggleReorder = { reorderMode = !reorderMode },
                )

                if (uiState.isLoading) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (uiState.devices.isEmpty()) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(safe)
                            .padding(SDeckSpace.s24),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyState(onAddDevice)
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(
                            start = safe.calculateStartPadding(dir) + SDeckSpace.s16,
                            top = SDeckSpace.s16,
                            end = safe.calculateEndPadding(dir) + SDeckSpace.s16,
                            bottom = safe.calculateBottomPadding() + 72.dp + SDeckSpace.s32,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(SDeckSpace.s12),
                        verticalArrangement = Arrangement.spacedBy(SDeckSpace.s16),
                    ) {
                        if (showPinned) {
                            item(key = "pinned-header", span = { GridItemSpan(maxLineSpan) }) {
                                Text(
                                    stringResource(R.string.pinned),
                                    style = SDeckType.heading.copy(color = SDeckTheme.colors.textPrimary),
                                    modifier = Modifier.padding(top = SDeckSpace.s8)
                                )
                            }
                            item(key = "pinned-device", span = { GridItemSpan(maxLineSpan) }) {
                                pinnedDevice?.let { pinned ->
                                    HeroDeviceCard(
                                        device = pinned.toCardUi(),
                                        label = stringResource(R.string.device_hero_quick),
                                        onConnect = { onConnectDevice(pinned.id) },
                                        onOpenDetail = { onDeviceClick(pinned.id) },
                                        pinned = true,
                                        probeResult = probeResults[pinned.id] ?: ServerProbeResult.Checking,
                                        onTogglePin = { togglePinnedDevice(pinned.id) },
                                        openLabel = stringResource(R.string.device_open_details),
                                    )
                                }
                            }
                        }
                        if (showPinned && gridDevices.isNotEmpty()) {
                            item(key = "all-header", span = { GridItemSpan(maxLineSpan) }) {
                                Text(
                                    stringResource(R.string.device_list_all_devices),
                                    style = SDeckType.heading.copy(color = SDeckTheme.colors.textPrimary),
                                    modifier = Modifier.padding(top = SDeckSpace.s8)
                                )
                            }
                        }
                        items(
                            gridDevices,
                            key = { it.id },
                            span = { GridItemSpan(if (reorderMode) maxLineSpan else 1) },
                        ) { device ->
                            if (reorderMode) {
                                val index = uiState.devices.indexOf(device)
                                OldDeviceCard(
                                    device = device,
                                    compact = false,
                                    reorderMode = true,
                                    canMoveUp = index > 0,
                                    canMoveDown = index < uiState.devices.lastIndex,
                                    onMoveUp = { onMoveDevice(device.id, -1) },
                                    onMoveDown = { onMoveDevice(device.id, 1) },
                                    onPinTop = { onPinDeviceTop(device.id) },
                                    onClick = {}
                                )
                            } else {
                                DevicePreviewCard(
                                    device = device.toCardUi(),
                                    pinned = device.id == pinnedDeviceId,
                                    probeResult = probeResults[device.id] ?: ServerProbeResult.Checking,
                                    onConnect = { onConnectDevice(device.id) },
                                    onOpenDetail = { onDeviceClick(device.id) },
                                    onTogglePin = { togglePinnedDevice(device.id) },
                                    compact = true,
                                )
                            }
                        }
                    }
                }
            }

            if (uiState.devices.isNotEmpty() && !reorderMode) {
                AddDeviceFab(
                    onClick = onAddDevice,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.End))
                        .padding(SDeckSpace.s16)
                )
            }

            Box(Modifier.align(Alignment.TopEnd).padding(top = 16.dp, end = 16.dp)) {
                DropdownMenu(showSyncMenu, onDismissRequest = { showSyncMenu = false }) {
                    listOf(
                        Triple(SyncDirection.MERGE, R.string.sync_merge, Icons.Default.CloudSync),
                        Triple(SyncDirection.UPLOAD, R.string.sync_upload, Icons.Default.CloudUpload),
                        Triple(SyncDirection.DOWNLOAD, R.string.sync_download, Icons.Default.CloudDownload)
                    ).forEach { (mode, label, icon) ->
                        DropdownMenuItem(
                            text = { Text(stringResource(label)) },
                            leadingIcon = { Icon(icon, null) },
                            onClick = { showSyncMenu = false; pendingSync = mode }
                        )
                    }
                }
            }
        }

        SnackbarHost(
            snackbar,
            Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                .padding(SDeckSpace.s16)
        )
    }

    pendingSync?.let { direction ->
        SyncModeDialog(direction, { pendingSync = null }) { pendingSync = null; onSync(it) }
    }
    if (showSettings) {
        WebDavSettingsDialog(
            uiState.webDavUrl, uiState.webDavUsername, uiState.webDavPassword,
            uiState.webDavCredentialUnavailable, uiState.error ?: uiState.message,
            uiState.error != null,
            onDismiss = { showSettings = false },
            onSave = { url, user, password -> onSaveWebDavSettings(url, user, password); showSettings = false },
            onTest = onTestWebDavSettings,
            isTesting = uiState.isSyncing,
            completionId = uiState.webDavTestCompletion
        )
    }
}

@Composable
private fun GlassHeader(
    webDavLoaded: Boolean,
    isSyncing: Boolean,
    syncDescription: String,
    syncingDescription: String,
    onSyncClick: () -> Unit,
    onRefreshStatus: () -> Unit,
    refreshStatusDescription: String,
    onSettingsClick: () -> Unit,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    showReorder: Boolean,
    reorderMode: Boolean,
    onToggleReorder: () -> Unit,
) {
    val c = SDeckTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .background(c.surface)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .padding(horizontal = SDeckSpace.s16, vertical = SDeckSpace.s12),
        verticalArrangement = Arrangement.spacedBy(SDeckSpace.s12)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(R.string.app_name),
                style = SDeckType.title.copy(color = c.textPrimary)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(SDeckSpace.s8)) {
                if (showReorder) {
                    SDeckIconButton(
                        icon = rememberVectorPainter(if (reorderMode) Icons.Default.Check else Icons.Default.SwapVert),
                        contentDescription = stringResource(if (reorderMode) R.string.reorder_done else R.string.reorder_devices),
                        onClick = onToggleReorder
                    )
                }
                SDeckIconButton(
                    icon = rememberVectorPainter(Icons.Default.Refresh),
                    contentDescription = refreshStatusDescription,
                    onClick = onRefreshStatus
                )
                SDeckIconButton(
                    icon = rememberVectorPainter(Icons.Default.CloudSync),
                    contentDescription = syncDescription,
                    onClick = onSyncClick,
                    enabled = webDavLoaded && !isSyncing,
                    modifier = Modifier.semantics {
                        contentDescription = syncDescription
                        if (isSyncing) stateDescription = syncingDescription
                    }
                )
                SDeckIconButton(
                    icon = rememberVectorPainter(Icons.Default.Settings),
                    contentDescription = stringResource(R.string.settings),
                    onClick = onSettingsClick,
                    enabled = webDavLoaded
                )
            }
        }

        if (!reorderMode) {
            SDeckTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                label = "",
                placeholder = stringResource(R.string.device_list_search_hint),
                singleLine = true,
                leading = {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = null,
                        tint = c.textTertiary,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailing = if (searchQuery.isNotEmpty()) {
                    {
                        SDeckIconButton(
                            icon = rememberVectorPainter(Icons.Default.Close),
                            contentDescription = stringResource(R.string.close),
                            onClick = { onSearchChange("") }
                        )
                    }
                } else null
            )
        }
    }
}

@Composable
private fun EmptyState(onAddDevice: () -> Unit) {
    val c = SDeckTheme.colors
    Box(Modifier.clip(SDeckShape.card).background(SDeckTheme.colors.surface).border(SDeckShape.hairline, SDeckTheme.colors.border, SDeckShape.card)) {
        Column(
            Modifier.padding(SDeckSpace.s24),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(SDeckSpace.s16)
        ) {
            Icon(
                Icons.Default.Computer,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = c.accentPrimary
            )
            Text(
                stringResource(R.string.empty_title),
                style = SDeckType.title.copy(color = c.textPrimary)
            )
            Text(
                stringResource(R.string.empty_body),
                style = SDeckType.body.copy(color = c.textSecondary)
            )
            SDeckButton(
                text = stringResource(R.string.add_device),
                onClick = onAddDevice,
                variant = SDeckButtonVariant.Default,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun AddDeviceFab(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = SDeckTheme.colors
    
    Row(
        modifier
            .height(48.dp)
            .clip(SDeckShape.fab)
            .background(c.accentPrimary)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            Icons.Default.Add,
            contentDescription = null,
            tint = c.onAccentPrimary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            stringResource(R.string.add_device),
            style = SDeckType.labelLarge.copy(color = c.onAccentPrimary)
        )
    }
}

@Composable
@Deprecated("Retained for reorder mode only")
private fun OldDeviceCard(
    device: Device,
    compact: Boolean,
    reorderMode: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onPinTop: () -> Unit,
    onClick: () -> Unit
) {
    val c = SDeckTheme.colors
    Box(Modifier.clip(SDeckShape.card).background(SDeckTheme.colors.surface).border(SDeckShape.hairline, SDeckTheme.colors.border, SDeckShape.card)) {
        Column(Modifier.padding(SDeckSpace.s16), verticalArrangement = Arrangement.spacedBy(SDeckSpace.s12)) {
            Row(horizontalArrangement = Arrangement.spacedBy(SDeckSpace.s12), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(40.dp).clip(SDeckShape.control).background(c.surfaceElevated),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Computer, null, tint = c.accentPrimary)
                }
                Text(
                    device.name,
                    style = SDeckType.heading.copy(color = c.textPrimary),
                    modifier = Modifier.weight(1f)
                )
                if (reorderMode) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        SDeckIconButton(
                            icon = rememberVectorPainter(Icons.Default.VerticalAlignTop),
                            contentDescription = stringResource(R.string.reorder_pin_top, device.name),
                            onClick = onPinTop,
                            enabled = canMoveUp
                        )
                        SDeckIconButton(
                            icon = rememberVectorPainter(Icons.Default.KeyboardArrowUp),
                            contentDescription = stringResource(R.string.reorder_move_up, device.name),
                            onClick = onMoveUp,
                            enabled = canMoveUp
                        )
                        SDeckIconButton(
                            icon = rememberVectorPainter(Icons.Default.KeyboardArrowDown),
                            contentDescription = stringResource(R.string.reorder_move_down, device.name),
                            onClick = onMoveDown,
                            enabled = canMoveDown
                        )
                    }
                }
            }
            Text(
                "${device.host}:${device.port}",
                style = SDeckType.secondary.copy(color = c.textSecondary)
            )
        }
    }
}

@Composable
internal fun WebDavSettingsDialog(
    initialUrl: String,
    initialUsername: String,
    initialPassword: String,
    passwordUnavailable: Boolean,
    resultMessage: String? = null,
    resultError: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit,
    onTest: (String, String, String) -> Unit,
    isTesting: Boolean = false,
    completionId: Long = 0
) {
    val context = LocalContext.current
    val c = SDeckTheme.colors
    var url by remember { mutableStateOf(initialUrl) }
    var username by remember { mutableStateOf(initialUsername) }
    var password by remember { mutableStateOf(initialPassword) }
    var showPassword by remember { mutableStateOf(false) }
    var submitted by remember { mutableStateOf(false) }
    var submittedAtCompletion by remember { mutableLongStateOf(completionId) }
    val busy = isTesting || submitted
    LaunchedEffect(isTesting, completionId) {
        if (isTesting || completionId != submittedAtCompletion) submitted = false
    }
    SDeckDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.webdav_title),
        icon = { Icon(Icons.Default.CloudSync, null, tint = c.textPrimary) },
        confirmText = stringResource(R.string.save),
        confirmEnabled = !busy && url.isNotBlank() && username.isNotBlank() && (!passwordUnavailable || password.isNotEmpty()),
        onConfirm = {
            if (!isTesting && !submitted) {
                submittedAtCompletion = completionId
                submitted = true
                onSave(url, username, password)
            }
        },
        dismissText = stringResource(if (busy) R.string.close else R.string.cancel),
        onDismiss = onDismiss
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(SDeckSpace.s12)
        ) {
            Text(stringResource(R.string.webdav_subtitle), style = SDeckType.body.copy(color = c.textSecondary))
            SDeckTextField(
                value = url,
                onValueChange = { url = it },
                label = stringResource(R.string.webdav_url),
                placeholder = "https://example.com/dav/",
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            )
            SDeckTextField(
                value = username,
                onValueChange = { username = it },
                label = stringResource(R.string.username),
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            )
            SDeckTextField(
                value = password,
                onValueChange = { password = it },
                label = stringResource(R.string.password),
                enabled = !busy,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailing = {
                    SDeckIconButton(
                        icon = rememberVectorPainter(if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility),
                        contentDescription = stringResource(if (showPassword) R.string.hide_password else R.string.show_password),
                        onClick = { showPassword = !showPassword },
                        enabled = !busy
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
            if (passwordUnavailable) ProductNotice(stringResource(R.string.webdav_locked), error = true)
            if (!resultMessage.isNullOrBlank()) ProductNotice(UiMessages.text(context, resultMessage), error = resultError)
            SDeckButton(
                text = if (busy) {
                    stringResource(R.string.testing_connection)
                } else {
                    stringResource(R.string.test_connection)
                },
                onClick = {
                    if (!isTesting && !submitted) {
                        submittedAtCompletion = completionId
                        submitted = true
                        onTest(url, username, password)
                    }
                },
                enabled = !busy && url.isNotBlank() && username.isNotBlank(),
                variant = SDeckButtonVariant.OnAccent,
                modifier = Modifier.fillMaxWidth()
            )
            if (busy) Text(stringResource(R.string.testing_connection_close), style = SDeckType.meta.copy(color = c.textSecondary))
            Text(stringResource(R.string.webdav_security), style = SDeckType.meta.copy(color = c.textSecondary))
        }
    }
}

@Composable
internal fun SyncModeDialog(direction: SyncDirection, onDismiss: () -> Unit, onConfirm: (SyncDirection) -> Unit) {
    val c = SDeckTheme.colors
    var includePasswords by remember(direction) { mutableStateOf(false) }
    val download = direction == SyncDirection.DOWNLOAD
    SDeckDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.sync_file_title),
        icon = { Icon(Icons.Default.CloudSync, null, tint = c.textPrimary) },
        confirmText = stringResource(
            if (includePasswords && !download) R.string.sync_plaintext_confirm
            else R.string.continue_action
        ),
        onConfirm = { onConfirm(if (includePasswords) direction.withPasswords() else direction) },
        dismissText = stringResource(R.string.cancel),
        onDismiss = onDismiss
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(SDeckSpace.s12)
        ) {
            Text(stringResource(R.string.sync_profile_info), style = SDeckType.body.copy(color = c.textPrimary))
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(includePasswords, role = Role.Checkbox, onValueChange = { includePasswords = it }),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(includePasswords, onCheckedChange = null)
                Spacer(Modifier.width(SDeckSpace.s12))
                Text(
                    stringResource(R.string.sync_legacy),
                    modifier = Modifier.weight(1f),
                    style = SDeckType.body.copy(color = c.textPrimary)
                )
            }
            if (includePasswords) ProductNotice(
                stringResource(if (download) R.string.sync_legacy_download else R.string.sync_legacy_warning),
                error = true
            )
            Text(stringResource(R.string.sync_merge_info), style = SDeckType.meta.copy(color = c.textSecondary))
        }
    }
}
