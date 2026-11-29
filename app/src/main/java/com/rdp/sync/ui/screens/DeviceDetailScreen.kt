package com.rdp.sync.ui.screens

import android.os.Build
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.rdp.sync.R
import com.rdp.sync.data.Device
import com.rdp.sync.data.SessionHistoryEntity
import com.rdp.sync.data.DeviceTrafficSummary
import com.rdp.sync.database.DeviceDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.rdp.sync.network.SharedDriveMode
import com.rdp.sync.storage.PhoneStorageAccess
import com.rdp.sync.ui.components.*
import com.rdp.sync.ui.designsystem.components.*
import com.rdp.sync.ui.designsystem.theme.SDeckTheme
import com.rdp.sync.ui.designsystem.tokens.SDeckShape
import com.rdp.sync.ui.designsystem.tokens.SDeckSpace
import com.rdp.sync.ui.designsystem.tokens.SDeckType

@Composable
fun DeviceDetailScreen(
    device: Device,
    isPinned: Boolean = false,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onConnect: () -> Unit,
    onTogglePin: () -> Unit = {},
    onDelete: () -> Unit,
    onDuplicate: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onConnectWithSharedDrive: ((SharedDriveMode) -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasFileAccess by remember { mutableStateOf(PhoneStorageAccess.hasAllFilesAccess(context)) }
    var shareEnabled by remember { mutableStateOf(PhoneStorageAccess.isSharePhoneStorageEnabled(context)) }
    var pendingEnableAfterGrant by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val registryOwner = LocalActivityResultRegistryOwner.current
    val legacyPermissionLauncher = if (registryOwner != null && Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestMultiplePermissions()
        ) { results ->
            val granted = results.values.all { it } || PhoneStorageAccess.hasAllFilesAccess(context)
            hasFileAccess = granted
            if (granted && pendingEnableAfterGrant) {
                shareEnabled = true
                PhoneStorageAccess.setSharePhoneStorageEnabled(context, true)
            }
            pendingEnableAfterGrant = false
        }
    } else null

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = PhoneStorageAccess.hasAllFilesAccess(context)
                hasFileAccess = granted
                if (granted && pendingEnableAfterGrant) {
                    shareEnabled = true
                    PhoneStorageAccess.setSharePhoneStorageEnabled(context, true)
                    pendingEnableAfterGrant = false
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun togglePhoneStorage(desired: Boolean) {
        if (!desired) {
            pendingEnableAfterGrant = false
            shareEnabled = false
            PhoneStorageAccess.setSharePhoneStorageEnabled(context, false)
            return
        }
        if (PhoneStorageAccess.hasAllFilesAccess(context)) {
            hasFileAccess = true
            shareEnabled = true
            PhoneStorageAccess.setSharePhoneStorageEnabled(context, true)
        } else {
            pendingEnableAfterGrant = true
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                PhoneStorageAccess.openManageAllFilesSettings(context)
            } else {
                legacyPermissionLauncher?.launch(PhoneStorageAccess.legacyPermissions())
            }
        }
    }

    val activeMountReady = shareEnabled && hasFileAccess
    val dao = remember(context) { DeviceDatabase.getDatabase(context).sessionHistoryDao() }
    val history by produceState(initialValue = emptyList<SessionHistoryEntity>(), device.id) {
        dao.observeHistoryForDevice(device.id).collect { value = it }
    }
    val summary by produceState(initialValue = DeviceTrafficSummary(0, 0), device.id) {
        dao.observeTotalBytesForDevice(device.id).collect { value = it ?: DeviceTrafficSummary(0, 0) }
    }
    val uiScope = rememberCoroutineScope()

    Box(Modifier.fillMaxSize().background(SDeckTheme.colors.canvas)) {
        val safe = WindowInsets.safeDrawing.asPaddingValues()
        val dir = LocalLayoutDirection.current
        val c = SDeckTheme.colors

        Column(Modifier.fillMaxSize()) {
            DetailHeader(
                title = stringResource(R.string.connection_title),
                onBack = onBack,
                onEdit = onEdit
            )

            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = safe.calculateStartPadding(dir) + SDeckSpace.s16,
                        top = safe.calculateTopPadding() + 72.dp,
                        end = safe.calculateEndPadding(dir) + SDeckSpace.s16,
                        bottom = safe.calculateBottomPadding() + 16.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(SDeckSpace.s16)
            ) {
                Box(Modifier.clip(SDeckShape.card).background(SDeckTheme.colors.surface).border(SDeckShape.hairline, SDeckTheme.colors.border, SDeckShape.card)) {
                    Column(
                        Modifier.padding(SDeckSpace.s16),
                        verticalArrangement = Arrangement.spacedBy(SDeckSpace.s16)
                    ) {
                        Box(
                            Modifier
                                .size(44.dp)
                                .clip(SDeckShape.control)
                                .background(c.surfaceElevated)
                                .align(Alignment.CenterHorizontally),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_device_desktop),
                                contentDescription = null,
                                tint = c.textSecondary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        
                        Text(
                            device.name,
                            style = SDeckType.title.copy(color = c.textPrimary),
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )

                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            MetricText(device.host, null, large = false)
                            Text(
                                ":${device.port}",
                                style = SDeckType.metricSmall.copy(color = c.textSecondary)
                            )
                        }
                    }
                }

                if (device.credentialUnavailable) {
                    Box(Modifier.clip(SDeckShape.card).background(SDeckTheme.colors.surface).border(SDeckShape.hairline, SDeckTheme.colors.border, SDeckShape.card)) {
                        Row(
                            Modifier.padding(SDeckSpace.s16),
                            horizontalArrangement = Arrangement.spacedBy(SDeckSpace.s12),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = null,
                                tint = c.danger
                            )
                            Text(
                                stringResource(
                                    if (device.passwordFormat == 2) R.string.credential_missing_help
                                    else R.string.credential_locked_help
                                ),
                                style = SDeckType.secondary.copy(color = c.textSecondary)
                            )
                        }
                    }
                }

                if (!device.credentialUnavailable) {
                    Box(Modifier.clip(SDeckShape.card).background(SDeckTheme.colors.surfaceElevated).border(SDeckShape.hairline, SDeckTheme.colors.border, SDeckShape.card)) {
                        Column(
                            Modifier.padding(SDeckSpace.s16),
                            verticalArrangement = Arrangement.spacedBy(SDeckSpace.s12)
                        ) {
                            SDeckToggleRow(
                                label = stringResource(R.string.phone_storage_share_title),
                                checked = activeMountReady,
                                onCheckedChange = ::togglePhoneStorage
                            )
                            if (!hasFileAccess && shareEnabled) {
                                SDeckButton(
                                    text = stringResource(R.string.phone_storage_grant_action),
                                    onClick = { togglePhoneStorage(true) },
                                    variant = SDeckButtonVariant.Default,
                                    modifier = Modifier.fillMaxWidth()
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
                        SectionHeader(stringResource(R.string.connection_info))
                        DetailRow(stringResource(R.string.username), device.username.ifEmpty { stringResource(R.string.not_set) })
                        DetailRow(stringResource(R.string.domain), device.domain.ifEmpty { stringResource(R.string.not_set) })
                        if (device.rdpServerName.isNotEmpty()) {
                            DetailRow(stringResource(R.string.server_name), device.rdpServerName)
                        }
                        DetailRow(
                            stringResource(R.string.input_mode),
                            stringResource(
                                if (device.inputMode == "TRACKPAD") R.string.trackpad_cursor
                                else R.string.direct_touch_option
                            )
                        )
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                stringResource(R.string.resolution),
                                style = SDeckType.secondary.copy(color = c.textSecondary)
                            )
                            MetricText("${device.width}×${device.height}", null, large = false)
                        }
                    }
                }

                Box(Modifier.clip(SDeckShape.card).background(SDeckTheme.colors.surface).border(SDeckShape.hairline, SDeckTheme.colors.border, SDeckShape.card)) {
                    Column(Modifier.padding(SDeckSpace.s16), verticalArrangement = Arrangement.spacedBy(SDeckSpace.s12)) {
                        SectionHeader(stringResource(R.string.data_usage_session_history))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(SDeckSpace.s8)) {
                            Box(Modifier.weight(1f).clip(SDeckShape.control).background(c.surfaceElevated).border(SDeckShape.hairline, c.border, SDeckShape.control).padding(SDeckSpace.s12)) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(stringResource(R.string.downloaded_rx), style = SDeckType.labelSmall.copy(color = c.textSecondary))
                                    Text(formatBytes(summary.totalRx ?: 0), style = SDeckType.metricSmall.copy(color = c.textPrimary))
                                }
                            }
                            Box(Modifier.weight(1f).clip(SDeckShape.control).background(c.surfaceElevated).border(SDeckShape.hairline, c.border, SDeckShape.control).padding(SDeckSpace.s12)) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(stringResource(R.string.uploaded_tx), style = SDeckType.labelSmall.copy(color = c.textSecondary))
                                    Text(formatBytes(summary.totalTx ?: 0), style = SDeckType.metricSmall.copy(color = c.textPrimary))
                                }
                            }
                        }
                        history.take(20).forEach { entry ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(entry.startedAt)), style = SDeckType.secondary.copy(color = c.textPrimary))
                                    Text(formatDuration(entry.durationSeconds), style = SDeckType.labelSmall.copy(color = c.textSecondary))
                                }
                                Text("↓ ${formatBytes(entry.rxBytes)} · ↑ ${formatBytes(entry.txBytes)}", style = SDeckType.labelSmall.copy(color = c.textSecondary))
                            }
                        }
                        SDeckButton(text = stringResource(R.string.clear_log), onClick = { uiScope.launch(Dispatchers.IO) { dao.clearForDevice(device.id) } }, variant = SDeckButtonVariant.Default, modifier = Modifier.fillMaxWidth())
                    }
                }

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(SDeckSpace.s8)
                ) {
                    SDeckButton(
                        text = stringResource(R.string.duplicate_connection),
                        onClick = onDuplicate,
                        variant = SDeckButtonVariant.Default,
                        modifier = Modifier.weight(1f)
                    )
                }

                SDeckButton(
                    text = stringResource(if (isPinned) R.string.unpin_connection else R.string.pin_connection),
                    onClick = onTogglePin,
                    variant = SDeckButtonVariant.Default,
                    modifier = Modifier.fillMaxWidth()
                )

                SDeckButton(
                    text = stringResource(R.string.delete_confirm),
                    onClick = { confirmDelete = true },
                    variant = SDeckButtonVariant.Danger,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Box(
                Modifier
                    .fillMaxWidth()
                    .background(c.canvas)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                    .padding(SDeckSpace.s16)
            ) {
                SDeckButton(
                    text = stringResource(if (device.credentialUnavailable) R.string.edit_device else R.string.connect),
                    onClick = if (device.credentialUnavailable) onEdit else onConnect,
                    variant = SDeckButtonVariant.Default,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (confirmDelete) {
        SDeckDialog(
            onDismissRequest = { confirmDelete = false },
            title = stringResource(R.string.delete_title),
            icon = { Icon(Icons.Default.DeleteOutline, null, tint = SDeckTheme.colors.danger) },
            confirmText = stringResource(R.string.delete_confirm),
            confirmVariant = SDeckButtonVariant.Danger,
            onConfirm = { confirmDelete = false; onDelete() },
            dismissText = stringResource(R.string.cancel),
            onDismiss = { confirmDelete = false }
        ) {
            Text(
                stringResource(R.string.delete_body, device.name),
                style = SDeckType.body.copy(color = SDeckTheme.colors.textPrimary)
            )
        }
    }
}

@Composable
private fun DetailHeader(title: String, onBack: () -> Unit, onEdit: () -> Unit) {
    val c = SDeckTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .background(c.surface)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .padding(horizontal = SDeckSpace.s8, vertical = SDeckSpace.s8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(SDeckSpace.s8),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SDeckIconButton(
                icon = rememberVectorPainter(Icons.AutoMirrored.Filled.ArrowBack),
                contentDescription = stringResource(R.string.back),
                onClick = onBack
            )
            Text(
                title,
                style = SDeckType.heading.copy(color = c.textPrimary)
            )
        }
        SDeckIconButton(
            icon = rememberVectorPainter(Icons.Default.Edit),
            contentDescription = stringResource(R.string.edit),
            onClick = onEdit
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    val c = SDeckTheme.colors
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(SDeckSpace.s4)
    ) {
        Text(
            label,
            style = SDeckType.secondary.copy(color = c.textSecondary)
        )
        Text(
            value,
            style = SDeckType.body.copy(color = c.textPrimary)
        )
    }
}

@Composable
fun MetricText(value: String, unit: String?, modifier: Modifier = Modifier, large: Boolean = true) {
    com.rdp.sync.ui.designsystem.components.MetricText(value, unit, modifier, large)
}

private fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return "%.1f KB".format(kb)
    val mb = kb / 1024.0
    if (mb < 1024) return "%.1f MB".format(mb)
    return "%.1f GB".format(mb / 1024.0)
}

private fun formatDuration(seconds: Long): String {
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val secs = seconds % 60
    return if (hours > 0) "%dh %dm %02ds".format(hours, minutes, secs)
    else "%dm %02ds".format(minutes, secs)
}
