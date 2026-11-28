package com.rdp.sync.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rdp.sync.R
import com.rdp.sync.ui.designsystem.components.SDeckButton
import com.rdp.sync.ui.designsystem.components.SDeckButtonVariant
import com.rdp.sync.ui.designsystem.components.layerClickable
import com.rdp.sync.ui.designsystem.glass.GlassSurface
import com.rdp.sync.ui.designsystem.motion.pressFeedback
import com.rdp.sync.ui.designsystem.theme.SDeckTheme
import com.rdp.sync.ui.designsystem.tokens.SDeckShape
import com.rdp.sync.ui.designsystem.tokens.SDeckSpace
import com.rdp.sync.ui.designsystem.tokens.SDeckType
import androidx.compose.material3.Icon
import androidx.compose.material3.Text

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
fun DeviceOsBadge(os: DeviceOsKind, onAccent: Boolean, modifier: Modifier = Modifier) {
    val c = SDeckTheme.colors
    val icon = if (os == DeviceOsKind.Linux) R.drawable.ic_device_terminal else R.drawable.ic_device_desktop
    Box(
        modifier
            .size(SDeckSpace.s40)
            .clip(SDeckShape.control)
            .background(if (onAccent) c.onAccentSolid.copy(alpha = 0.16f) else c.glassFillRaised),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = if (onAccent) c.onAccentSolid else c.accent)
    }
}

@Composable
fun MetaChip(text: String, modifier: Modifier = Modifier, onAccent: Boolean = false) {
    val c = SDeckTheme.colors
    Text(
        text = text,
        style = SDeckType.metaMono.copy(color = if (onAccent) c.onAccentSolid else c.textSecondary),
        maxLines = 1,
        modifier = modifier
            .clip(SDeckShape.pill)
            .background(if (onAccent) c.onAccentSolid.copy(alpha = 0.16f) else c.glassFillRaised)
            .padding(horizontal = SDeckSpace.s8, vertical = SDeckSpace.s4),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeviceMetaChips(device: DeviceCardUi, onAccent: Boolean, modifier: Modifier = Modifier) {
    FlowRow(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(SDeckSpace.s8),
        verticalArrangement = Arrangement.spacedBy(SDeckSpace.s8),
    ) {
        MetaChip(device.resolution, onAccent = onAccent)
        if (device.nla) MetaChip(stringResource(R.string.device_chip_nla), onAccent = onAccent)
        if (device.admin) MetaChip(stringResource(R.string.device_chip_admin), onAccent = onAccent)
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
) {
    val c = SDeckTheme.colors
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier
            .fillMaxWidth()
            .pressFeedback(interaction)
            .clip(SDeckShape.card)
            .background(c.accentSolid)
            .drawBehind {
                drawRect(Brush.verticalGradient(listOf(c.highlight, Color.Transparent), endY = size.height * 0.35f))
            }
            .border(SDeckShape.hairline, Brush.verticalGradient(listOf(c.hairlineTop, c.hairlineBottom)), SDeckShape.card)
            .layerClickable(onClick = onOpenDetail, onClickLabel = openLabel, interactionSource = interaction)
            .padding(SDeckSpace.s16),
        verticalArrangement = Arrangement.spacedBy(SDeckSpace.s12),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(SDeckSpace.s12), verticalAlignment = Alignment.CenterVertically) {
            DeviceOsBadge(device.os, onAccent = true)
            Column(Modifier.weight(1f)) {
                Text(label, style = SDeckType.meta.copy(color = c.onAccentSolid), maxLines = 1)
                Text(device.name, style = SDeckType.heading.copy(color = c.onAccentSolid), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(device.hostPort, style = SDeckType.metricSmall.copy(color = c.onAccentSolid), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        DeviceMetaChips(device, onAccent = true)
        SDeckButton(
            text = stringResource(R.string.action_connect),
            onClick = onConnect,
            variant = SDeckButtonVariant.OnAccent,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun DeviceGlassCard(
    device: DeviceCardUi,
    onOpenDetail: () -> Unit,
    openLabel: String,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val c = SDeckTheme.colors
    GlassSurface(modifier.fillMaxWidth(), onClick = onOpenDetail, onClickLabel = openLabel) {
        Column(Modifier.padding(SDeckSpace.s16), verticalArrangement = Arrangement.spacedBy(SDeckSpace.s12)) {
            Row(horizontalArrangement = Arrangement.spacedBy(SDeckSpace.s12), verticalAlignment = Alignment.CenterVertically) {
                DeviceOsBadge(device.os, onAccent = false)
                Column(Modifier.weight(1f)) {
                    Text(device.name, style = SDeckType.heading.copy(color = c.textPrimary), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(device.hostPort, style = SDeckType.metricSmall.copy(color = c.textSecondary), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                actions()
            }
            DeviceMetaChips(device, onAccent = false)
        }
    }
}
