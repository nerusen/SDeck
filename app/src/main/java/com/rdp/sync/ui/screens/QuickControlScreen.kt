package com.rdp.sync.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rdp.sync.R
import com.rdp.sync.RdpSyncApplication
import com.rdp.sync.data.Device
import com.rdp.sync.database.DeviceDatabase
import com.rdp.sync.network.ServerProbeResult
import com.rdp.sync.network.ServerStatusProbe
import com.rdp.sync.service.SDeckQuickSettingsTileService
import com.rdp.sync.ui.designsystem.components.SDeckButton
import com.rdp.sync.ui.designsystem.components.SDeckButtonVariant
import com.rdp.sync.ui.designsystem.components.SDeckDialog
import com.rdp.sync.ui.designsystem.components.SDeckIconButton
import com.rdp.sync.ui.designsystem.theme.SDeckTheme
import com.rdp.sync.ui.designsystem.tokens.SDeckShape
import com.rdp.sync.ui.designsystem.tokens.SDeckSpace
import com.rdp.sync.ui.designsystem.tokens.SDeckType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun QuickControlScreen(
    onBack: () -> Unit,
    onQuickRun: (Long) -> Unit,
    onHome: () -> Unit,
    onSettings: () -> Unit
) {
    val context = LocalContext.current
    val store = (context.applicationContext as RdpSyncApplication).settingsStore
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) SDeckQuickSettingsTileService.requestRefresh(context)
    }
    val pinnedDeviceId by store.pinnedDeviceId.collectAsState()
    var device by remember { mutableStateOf<Device?>(null) }
    var probeResult by remember { mutableStateOf<ServerProbeResult>(ServerProbeResult.Checking) }
    var refreshCount by remember { mutableIntStateOf(0) }
    var showNoPinnedPrompt by remember { mutableStateOf(false) }
    val colors = SDeckTheme.colors

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(pinnedDeviceId, refreshCount) {
        probeResult = ServerProbeResult.Checking
        device = if (pinnedDeviceId > 0) {
            withContext(Dispatchers.IO) {
                DeviceDatabase.getDatabase(context).deviceDao().getDeviceById(pinnedDeviceId)
            }
        } else null
        val selected = device
        probeResult = if (selected == null) {
            ServerProbeResult.Offline(context.getString(R.string.no_pinned_server))
        } else {
            ServerStatusProbe.invalidate(selected.host, selected.port)
            ServerStatusProbe.probe(selected.host, selected.port)
        }
    }

    Box(Modifier.fillMaxSize().background(colors.canvas)) {
        Column(
            Modifier.fillMaxWidth().padding(SDeckSpace.s16),
            verticalArrangement = Arrangement.spacedBy(SDeckSpace.s16)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SDeckIconButton(
                    icon = rememberVectorPainter(Icons.AutoMirrored.Filled.ArrowBack),
                    contentDescription = stringResource(R.string.back),
                    onClick = onBack
                )
                Text(stringResource(R.string.quick_control_title), style = SDeckType.heading.copy(color = colors.textPrimary))
                SDeckIconButton(
                    icon = rememberVectorPainter(Icons.Default.Refresh),
                    contentDescription = stringResource(R.string.refresh_status),
                    onClick = { refreshCount++ }
                )
            }
            Column(
                Modifier.fillMaxWidth()
                    .clip(SDeckShape.card)
                    .background(colors.surface)
                    .border(SDeckShape.hairline, colors.border, SDeckShape.card)
                    .padding(SDeckSpace.s16),
                verticalArrangement = Arrangement.spacedBy(SDeckSpace.s8)
            ) {
                Text(device?.name ?: stringResource(R.string.app_name), style = SDeckType.title.copy(color = colors.textPrimary))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SDeckSpace.s8)) {
                    Box(
                        Modifier.size(8.dp).clip(CircleShape).background(
                            when (probeResult) {
                                is ServerProbeResult.Online -> colors.success
                                is ServerProbeResult.Offline -> colors.danger
                                ServerProbeResult.Checking -> colors.warning
                            }
                        )
                    )
                    Text(
                        if (device == null) stringResource(R.string.no_pinned_server) else when (val result = probeResult) {
                            is ServerProbeResult.Online -> stringResource(R.string.server_online_latency, result.latencyMs)
                            is ServerProbeResult.Offline -> stringResource(R.string.server_offline)
                            ServerProbeResult.Checking -> stringResource(R.string.server_checking)
                        },
                        style = SDeckType.body.copy(color = colors.textSecondary, fontFamily = SDeckType.mono)
                    )
                }
            }
            SDeckButton(
                text = stringResource(R.string.quick_run),
                onClick = { device?.let { onQuickRun(it.id) } ?: run { showNoPinnedPrompt = true } },
                enabled = true,
                variant = SDeckButtonVariant.Default,
                modifier = Modifier.fillMaxWidth()
            )
            SDeckButton(text = stringResource(R.string.home), onClick = onHome,
                variant = SDeckButtonVariant.Default, modifier = Modifier.fillMaxWidth())
            SDeckButton(
                text = stringResource(R.string.settings),
                onClick = onSettings,
                variant = SDeckButtonVariant.Default,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
    if (showNoPinnedPrompt) {
        SDeckDialog(
            onDismissRequest = { showNoPinnedPrompt = false },
            title = stringResource(R.string.no_pinned_server),
            confirmText = stringResource(R.string.home),
            onConfirm = { showNoPinnedPrompt = false; onHome() },
            dismissText = stringResource(R.string.cancel),
            onDismiss = { showNoPinnedPrompt = false }
        ) {
            Text(stringResource(R.string.quick_run_no_pinned_body), style = SDeckType.body.copy(color = colors.textSecondary))
        }
    }
}
