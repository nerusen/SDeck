package com.rdp.sync.ui.screens

import android.os.Build
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.rdp.sync.R
import com.rdp.sync.data.Device
import com.rdp.sync.network.SharedDriveMode
import com.rdp.sync.storage.PhoneStorageAccess
import com.rdp.sync.ui.components.*
import com.rdp.sync.ui.designsystem.components.*
import com.rdp.sync.ui.designsystem.glass.AmbientBackdrop
import com.rdp.sync.ui.designsystem.glass.GlassSurface
import com.rdp.sync.ui.designsystem.theme.SDeckTheme
import com.rdp.sync.ui.designsystem.tokens.SDeckSpace
import com.rdp.sync.ui.designsystem.tokens.SDeckType

@Composable
fun DeviceDetailScreen(
    device: Device,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onConnect: () -> Unit,
    onDelete: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onConnectWithSharedDrive: ((SharedDriveMode) -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasFileAccess by remember { mutableStateOf(PhoneStorageAccess.hasAllFilesAccess(context)) }
    var shareEnabled by remember { mutableStateOf(PhoneStorageAccess.isSharePhoneStorageEnabled(context)) }
    var pendingEnableAfterGrant by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val registryOwner = LocalActivityResultRegistryOwner.current
    val legacyPermissionLauncher = if (registryOwner != null) {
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

    AmbientBackdrop {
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
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = safe.calculateStartPadding(dir) + SDeckSpace.s16,
                        top = safe.calculateTopPadding() + 72.dp,
                        end = safe.calculateEndPadding(dir) + SDeckSpace.s16,
                        bottom = safe.calculateBottomPadding() + 96.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(SDeckSpace.s16)
            ) {
                GlassSurface {
                    Column(
                        Modifier.padding(SDeckSpace.s16),
                        verticalArrangement = Arrangement.spacedBy(SDeckSpace.s16)
                    ) {
                        DeviceOsBadge(DeviceOsKind.Unknown, onAccent = false, modifier = Modifier.align(Alignment.CenterHorizontally))
                        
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
                    GlassSurface {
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
                    GlassSurface(raised = true) {
                        Column(
                            Modifier.padding(SDeckSpace.s16),
                            verticalArrangement = Arrangement.spacedBy(SDeckSpace.s12)
                        ) {
                            SDeckToggleRow(
                                label = stringResource(R.string.phone_storage_share_title),
                                description = stringResource(
                                    if (activeMountReady) R.string.phone_storage_share_ready
                                    else R.string.phone_storage_share_desc
                                ),
                                checked = activeMountReady,
                                onCheckedChange = ::togglePhoneStorage,
                                icon = Icons.Default.FolderShared
                            )
                            if (!hasFileAccess && shareEnabled) {
                                SDeckButton(
                                    text = stringResource(R.string.phone_storage_grant_action),
                                    onClick = { togglePhoneStorage(true) },
                                    variant = SDeckButtonVariant.Secondary,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                GlassSurface {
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

                GlassSurface {
                    Row(
                        Modifier.padding(SDeckSpace.s16),
                        horizontalArrangement = Arrangement.spacedBy(SDeckSpace.s12),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Security,
                            contentDescription = null,
                            tint = c.accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            stringResource(R.string.connection_security),
                            style = SDeckType.secondary.copy(color = c.textSecondary)
                        )
                    }
                }

                SDeckButton(
                    text = stringResource(R.string.delete_confirm),
                    onClick = { confirmDelete = true },
                    variant = SDeckButtonVariant.Danger,
                    icon = Icons.Default.DeleteOutline,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Box(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                    .padding(SDeckSpace.s16)
            ) {
                SDeckButton(
                    text = stringResource(if (device.credentialUnavailable) R.string.edit_device else R.string.connect),
                    onClick = if (device.credentialUnavailable) onEdit else onConnect,
                    variant = SDeckButtonVariant.Primary,
                    icon = if (device.credentialUnavailable) Icons.Default.Edit else Icons.Default.PlayArrow,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            icon = { Icon(Icons.Default.DeleteOutline, null) },
            title = { Text(stringResource(R.string.delete_title)) },
            text = {
                Text(
                    stringResource(R.string.delete_body, device.name),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { confirmDelete = false; onDelete() },
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text(stringResource(R.string.delete_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun DetailHeader(title: String, onBack: () -> Unit, onEdit: () -> Unit) {
    val c = SDeckTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .background(c.glassFill)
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
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.back),
                onClick = onBack
            )
            Text(
                title,
                style = SDeckType.heading.copy(color = c.textPrimary)
            )
        }
        SDeckIconButton(
            icon = Icons.Default.Edit,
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
    val c = SDeckTheme.colors
    val main = if (large) SDeckType.metricLarge else SDeckType.metricMedium
    Text(
        text = androidx.compose.ui.text.buildAnnotatedString {
            append(value)
            if (unit != null) {
                withStyle(androidx.compose.ui.text.SpanStyle(fontSize = main.fontSize * 0.5f, color = c.textSecondary)) {
                    append(" ")
                    append(unit)
                }
            }
        },
        style = main.copy(color = c.textPrimary),
        maxLines = 1,
        modifier = modifier,
    )
}
