package com.rdp.sync.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rdp.sync.R
import com.rdp.sync.data.SessionPreviewStore
import com.rdp.sync.database.DeviceDatabase
import com.rdp.sync.data.DeviceTrafficSummary
import kotlinx.coroutines.flow.first
import com.rdp.sync.network.ServerProbeResult
import com.rdp.sync.ui.designsystem.theme.SDeckTheme
import com.rdp.sync.ui.designsystem.tokens.SDeckShape
import com.rdp.sync.ui.designsystem.tokens.SDeckType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class DeviceOsKind { Windows, Linux, Unknown }

@Immutable
data class DeviceCardUi(
    val id: Long,
    val name: String,
    val hostPort: String,
    val resolution: String,
    val os: DeviceOsKind = DeviceOsKind.Unknown,
    val nla: Boolean = false,
    val admin: Boolean = false,
)

@Composable
private fun relativeTimeText(timestamp: Long?): String {
    if (timestamp == null) return stringResource(R.string.ready_to_connect)
    val now = System.currentTimeMillis()
    val diff = now - timestamp
    val hours = diff / (1000 * 60 * 60)
    return when {
        hours < 1 -> stringResource(R.string.used_moments_ago)
        hours < 24 -> stringResource(R.string.used_hours_ago, hours)
        hours < 48 -> stringResource(R.string.used_yesterday)
        else -> stringResource(R.string.used_days_ago, hours / 24)
    }
}

@Composable
fun DevicePreviewCard(
    device: DeviceCardUi,
    onConnect: () -> Unit,
    onOpenDetail: () -> Unit,
    modifier: Modifier = Modifier,
    pinned: Boolean = false,
    probeResult: ServerProbeResult = ServerProbeResult.Checking,
    onTogglePin: () -> Unit = {},
    compact: Boolean = false,
) {
    val context = LocalContext.current
    val c = SDeckTheme.colors
    
    val previewFile = produceState<ImageBitmap?>(initialValue = null, device.id) {
        value = withContext(Dispatchers.IO) {
            SessionPreviewStore.getSessionPreviewFile(context, device.id)?.let { file ->
                SessionPreviewStore.loadPreviewBitmap(file)
            }
        }
    }.value
    
    val lastConnected = produceState<Long?>(initialValue = null, device.id) {
        value = withContext(Dispatchers.IO) {
            SessionPreviewStore.getLastConnectedAt(context, device.id)
        }
    }.value
    
    var menuExpanded by remember(device.id) { mutableStateOf(false) }
    
    Column(
        modifier
            .fillMaxWidth()
            .clip(SDeckShape.card)
            .background(c.surface)
            .border(1.dp, c.border, SDeckShape.card)
    ) {
        // Top preview area
        Box(
            Modifier
                .fillMaxWidth()
                .height(if (compact) 88.dp else 168.dp)
                .clip(RectangleShape)
        ) {
            if (previewFile != null) {
                Image(
                    bitmap = previewFile,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    Modifier
                        .padding(10.dp)
                        .clip(SDeckShape.control)
                        .background(c.canvas.copy(alpha = 0.8f))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painterResource(R.drawable.ic_device_desktop),
                            contentDescription = null,
                            tint = c.textPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            device.resolution,
                            style = SDeckType.labelSmall.copy(color = c.textPrimary),
                            maxLines = 1
                        )
                    }
                }
            } else {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(c.surfaceElevated),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            painterResource(R.drawable.ic_device_desktop),
                            contentDescription = null,
                            tint = c.textSecondary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            stringResource(R.string.no_session_preview),
                            style = SDeckType.labelSmall.copy(color = c.textTertiary)
                        )
                    }
                }
            }
            if (pinned) {
                if (compact) {
                    Box(
                        Modifier.align(Alignment.TopEnd).padding(8.dp).size(22.dp).clip(CircleShape)
                            .background(c.surfaceElevated).border(1.dp, c.border, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.PushPin, contentDescription = stringResource(R.string.pinned), tint = c.accentPrimary, modifier = Modifier.size(12.dp))
                    }
                } else {
                    Row(
                        Modifier.align(Alignment.TopEnd).padding(10.dp).clip(SDeckShape.control)
                            .background(c.surfaceElevated).border(1.dp, c.border, SDeckShape.control)
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Default.PushPin, contentDescription = null, tint = c.textSecondary, modifier = Modifier.size(12.dp))
                        Text(stringResource(R.string.pinned), style = SDeckType.labelSmall.copy(color = c.textSecondary, fontSize = 11.sp))
                    }
                }
            }
            Spacer(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(c.border)
                    .align(Alignment.BottomCenter)
            )
        }
        
        // Bottom footer
        if (compact) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(
                                when (probeResult) {
                                    is ServerProbeResult.Online -> c.success
                                    is ServerProbeResult.Offline -> c.danger
                                    ServerProbeResult.Checking -> c.warning
                                }
                            )
                    )
                    Text(
                        device.name,
                        style = SDeckType.titleMedium.copy(color = c.textPrimary),
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Box {
                        Box(
                            Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button) { menuExpanded = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.MoreVert,
                                contentDescription = stringResource(R.string.device_details),
                                tint = c.textTertiary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(if (pinned) R.string.unpin_connection else R.string.pin_connection)) },
                                leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null) },
                                onClick = { menuExpanded = false; onTogglePin() }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.device_details)) },
                                onClick = { menuExpanded = false; onOpenDetail() }
                            )
                        }
                    }
                }
                Text(
                    device.hostPort,
                    style = SDeckType.bodySmall.copy(color = c.textSecondary, fontFamily = SDeckType.mono),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when (val result = probeResult) {
                        is ServerProbeResult.Online -> stringResource(R.string.server_online_latency, result.latencyMs)
                        is ServerProbeResult.Offline -> stringResource(R.string.server_offline)
                        ServerProbeResult.Checking -> stringResource(R.string.server_checking)
                    },
                    style = SDeckType.labelSmall.copy(
                        color = when (probeResult) {
                            is ServerProbeResult.Online -> c.success
                            is ServerProbeResult.Offline -> c.danger
                            ServerProbeResult.Checking -> c.warning
                        },
                        fontFamily = SDeckType.mono
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .clip(SDeckShape.fab)
                        .background(c.accentPrimary)
                        .clickable(role = Role.Button, onClick = onConnect),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = c.onAccentPrimary, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        stringResource(R.string.action_connect),
                        style = SDeckType.labelSmall.copy(color = c.onAccentPrimary),
                        maxLines = 1
                    )
                }
            }
        } else {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                when (probeResult) {
                                    is ServerProbeResult.Online -> c.success
                                    is ServerProbeResult.Offline -> c.danger
                                    ServerProbeResult.Checking -> c.warning
                                }
                            )
                    )
                    Text(
                        device.name,
                        style = SDeckType.titleMedium.copy(color = c.textPrimary),
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    device.hostPort,
                    style = SDeckType.bodySmall.copy(color = c.textSecondary, fontFamily = SDeckType.mono),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when (val result = probeResult) {
                        is ServerProbeResult.Online -> stringResource(R.string.server_online_latency, result.latencyMs)
                        is ServerProbeResult.Offline -> stringResource(R.string.server_offline)
                        ServerProbeResult.Checking -> stringResource(R.string.server_checking)
                    },
                    style = SDeckType.labelSmall.copy(
                        color = when (probeResult) {
                            is ServerProbeResult.Online -> c.success
                            is ServerProbeResult.Offline -> c.danger
                            ServerProbeResult.Checking -> c.warning
                        },
                        fontFamily = SDeckType.mono
                    ),
                    maxLines = 1
                )
                Text(
                    relativeTimeText(lastConnected),
                    style = SDeckType.labelSmall.copy(color = c.textTertiary),
                    maxLines = 1
                )
            }
            
            Box {
                Box(
                    Modifier
                    .size(40.dp)
                    .clip(SDeckShape.control)
                    .background(c.surfaceElevated)
                    .border(1.dp, c.border, SDeckShape.control)
                    .clickable(role = Role.Button) { menuExpanded = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.device_details), tint = c.textPrimary, modifier = Modifier.size(20.dp))
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(if (pinned) R.string.unpin_connection else R.string.pin_connection)) },
                        leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null) },
                        onClick = { menuExpanded = false; onTogglePin() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.device_details)) },
                        onClick = { menuExpanded = false; onOpenDetail() }
                    )
                }
            }
            
            Row(
                Modifier
                    .height(40.dp)
                    .clip(SDeckShape.fab)
                    .background(c.accentPrimary)
                    .clickable(role = Role.Button, onClick = onConnect)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = c.onAccentPrimary, modifier = Modifier.size(16.dp))
                Text(
                    stringResource(R.string.action_connect),
                    style = SDeckType.labelLarge.copy(color = c.onAccentPrimary)
                )
            }
        }
    }
}
}

@Composable
fun HeroDeviceCard(
    device: DeviceCardUi,
    label: String,
    onConnect: () -> Unit,
    onOpenDetail: () -> Unit,
    openLabel: String,
    modifier: Modifier = Modifier,
    pinned: Boolean = false,
    probeResult: ServerProbeResult = ServerProbeResult.Checking,
    onTogglePin: () -> Unit = {},
) {
    DevicePreviewCard(device, onConnect, onOpenDetail, modifier, pinned, probeResult, onTogglePin)
}

@Composable
fun DeviceGlassCard(
    device: DeviceCardUi,
    onOpenDetail: () -> Unit,
    openLabel: String,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    DevicePreviewCard(device, onOpenDetail, onOpenDetail, modifier)
}
