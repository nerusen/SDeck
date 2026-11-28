package com.rdp.sync.ui.sharedspace

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rdp.sync.R
import com.rdp.sync.network.SharedDriveMode
import com.rdp.sync.network.SharedDriveState
import com.rdp.sync.network.SharedDriveStatus
import com.rdp.sync.ui.components.ProductNotice
import com.rdp.sync.ui.components.SectionHeading
import com.rdp.sync.ui.designsystem.components.SDeckButton
import com.rdp.sync.ui.designsystem.components.SDeckButtonVariant
import com.rdp.sync.ui.designsystem.components.SDeckDialog
import com.rdp.sync.ui.designsystem.theme.SDeckTheme
import com.rdp.sync.ui.designsystem.tokens.SDeckSpace
import com.rdp.sync.ui.designsystem.tokens.SDeckType

/** Uses actual native milestones; capabilities alone are never presented as an accepted drive. */
@Composable
internal fun SharedDriveStatusDialog(
    state: SharedDriveState,
    @Suppress("UNUSED_PARAMETER") onOpenSpace: () -> Unit = {},
    onStopSharing: () -> Unit,
    onReconnect: () -> Unit,
    onDismiss: () -> Unit,
    actionError: String = "",
    busy: Boolean = false,
    canStop: Boolean = state.mayRevoke
) {
    val c = SDeckTheme.colors
    var confirmStop by remember(state.generation) { mutableStateOf(false) }
    val status = when (state.status) {
        SharedDriveStatus.OFF -> R.string.drive_status_off
        SharedDriveStatus.REQUESTED -> R.string.drive_status_requested
        SharedDriveStatus.CAPABLE -> R.string.drive_status_capable
        SharedDriveStatus.ACCEPTED -> R.string.drive_status_accepted
        SharedDriveStatus.USED -> R.string.drive_status_used
        SharedDriveStatus.UNSUPPORTED -> R.string.drive_status_unsupported
        SharedDriveStatus.REJECTED -> R.string.drive_status_rejected
        SharedDriveStatus.REVOKED -> R.string.drive_status_revoked
        SharedDriveStatus.TRANSPORT_UNAVAILABLE -> R.string.drive_status_transport
        SharedDriveStatus.PROTOCOL_FAILED -> R.string.drive_status_failed
        SharedDriveStatus.UNKNOWN -> R.string.drive_status_unknown
    }
    SDeckDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.drive_status_title),
        icon = { Icon(Icons.Default.FolderShared, null, tint = c.textPrimary) },
        confirmText = stringResource(R.string.return_desktop),
        onConfirm = onDismiss
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(SDeckSpace.s16)) {
            ProductNotice(stringResource(status), error = state.status.nativeValue < 0)
            if (actionError.isNotBlank()) ProductNotice(actionError, error = true)
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (state.mode != SharedDriveMode.OFF) {
                SectionHeading(stringResource(R.string.drive_scope_title), stringResource(R.string.drive_scope_value))
                Text(
                    stringResource(if (state.mode == SharedDriveMode.READ_WRITE) R.string.drive_mode_rw else R.string.drive_mode_ro),
                    style = SDeckType.labelSmall.copy(color = c.textPrimary)
                )
            }
            if (state.accepted) Text(stringResource(R.string.drive_explorer_help), style = SDeckType.body.copy(color = c.textPrimary))
            if (state.status in setOf(
                    SharedDriveStatus.REVOKED,
                    SharedDriveStatus.TRANSPORT_UNAVAILABLE,
                    SharedDriveStatus.PROTOCOL_FAILED,
                    SharedDriveStatus.UNKNOWN
                )
            ) {
                Text(stringResource(R.string.drive_stale_icon), style = SDeckType.body.copy(color = c.textPrimary))
            }
            Text(stringResource(R.string.drive_status_lifetime), style = SDeckType.meta.copy(color = c.textSecondary))
            if (canStop) {
                SDeckButton(
                    text = stringResource(R.string.stop_sharing),
                    onClick = { confirmStop = true },
                    enabled = !busy,
                    variant = SDeckButtonVariant.Danger,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (!state.accepted && !state.mayRevoke) {
                SDeckButton(
                    text = stringResource(if (state.mode == SharedDriveMode.OFF) R.string.drive_enable_action else R.string.reconnect),
                    onClick = onReconnect,
                    enabled = !busy,
                    variant = SDeckButtonVariant.OnAccent,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
    if (confirmStop) {
        SDeckDialog(
            onDismissRequest = { confirmStop = false },
            title = stringResource(R.string.drive_stop_title),
            confirmText = stringResource(R.string.drive_stop_confirm),
            confirmEnabled = canStop && !busy,
            confirmVariant = SDeckButtonVariant.Danger,
            onConfirm = { confirmStop = false; onStopSharing() },
            dismissText = stringResource(R.string.cancel),
            onDismiss = { confirmStop = false }
        ) {
            Text(stringResource(R.string.drive_stop_warning), style = SDeckType.body.copy(color = c.textPrimary), modifier = Modifier.verticalScroll(rememberScrollState()))
        }
    }
}
