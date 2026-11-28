package com.rdp.sync.ui.sharedspace

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.rdp.sync.R
import com.rdp.sync.ui.components.ProductNotice
import com.rdp.sync.ui.designsystem.components.SDeckDialog
import com.rdp.sync.ui.designsystem.theme.SDeckTheme
import com.rdp.sync.ui.designsystem.tokens.SDeckSpace
import com.rdp.sync.ui.designsystem.tokens.SDeckType

/** Every opening starts read-only. Closing, Back, or declining grants no access. */
@Composable
internal fun SharedDriveConsentDialog(onConfirm: (readOnly: Boolean) -> Unit, onDismiss: () -> Unit, reconnectRequired: Boolean = true, serverLabel: String? = null) {
    val c = SDeckTheme.colors
    var writable by remember { mutableStateOf(false) }
    var acknowledged by remember { mutableStateOf(false) }
    SDeckDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.drive_consent_title),
        icon = { Icon(Icons.Default.FolderShared, null, tint = c.textPrimary) },
        confirmText = stringResource(if (reconnectRequired) { if (writable) R.string.drive_enable_rw else R.string.drive_enable_ro } else { if (writable) R.string.drive_connect_rw else R.string.drive_connect_ro }),
        confirmEnabled = !writable || acknowledged,
        onConfirm = { onConfirm(!writable) },
        dismissText = stringResource(R.string.cancel),
        onDismiss = onDismiss
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(SDeckSpace.s16)) {
            if (!serverLabel.isNullOrBlank()) Text(serverLabel, style = SDeckType.title.copy(color = c.textPrimary))
            Text(stringResource(R.string.drive_consent_scope), style = SDeckType.body.copy(color = c.textPrimary))
            ProductNotice(stringResource(if (reconnectRequired) R.string.drive_reconnect_warning else R.string.drive_connect_warning))
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(writable, role = Role.Switch, onValueChange = { writable = it; acknowledged = false }),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SDeckSpace.s12)) {
                Switch(writable, onCheckedChange = null)
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.drive_allow_write), style = SDeckType.labelSmall.copy(color = c.textPrimary))
                    Text(stringResource(if (writable) R.string.drive_mode_rw else R.string.drive_mode_ro), style = SDeckType.meta.copy(color = c.textSecondary))
                }
            }
            if (writable) {
                ProductNotice(stringResource(R.string.drive_write_warning), error = true)
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(acknowledged, role = Role.Checkbox, onValueChange = { acknowledged = it }), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(acknowledged, onCheckedChange = null)
                    Spacer(Modifier.width(SDeckSpace.s12))
                    Text(stringResource(R.string.drive_write_ack), modifier = Modifier.weight(1f), style = SDeckType.body.copy(color = c.textPrimary))
                }
            }
            Text(stringResource(R.string.drive_no_autosync), style = SDeckType.meta.copy(color = c.textSecondary))
        }
    }
}
