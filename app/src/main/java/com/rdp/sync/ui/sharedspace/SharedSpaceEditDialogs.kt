package com.rdp.sync.ui.sharedspace

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rdp.sync.R
import com.rdp.sync.sharedspace.SharedSpaceNames
import com.rdp.sync.ui.components.ProductNotice
import com.rdp.sync.ui.designsystem.components.SDeckButtonVariant
import com.rdp.sync.ui.designsystem.components.SDeckDialog
import com.rdp.sync.ui.designsystem.components.SDeckTextField
import com.rdp.sync.ui.designsystem.theme.SDeckTheme
import com.rdp.sync.ui.designsystem.tokens.SDeckSpace
import com.rdp.sync.ui.designsystem.tokens.SDeckType

@Composable
internal fun SharedSpaceNameDialog(originalName: String?, parentPath: String, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    val c = SDeckTheme.colors
    var name by remember(originalName, parentPath) { mutableStateOf(originalName.orEmpty()) }
    val valid = name.isNotBlank() && SharedSpaceNames.nativeKey(name) != null && name != originalName
    SDeckDialog(
        onDismissRequest = onDismiss,
        title = stringResource(if (originalName == null) R.string.space_new_folder else R.string.space_rename),
        confirmText = stringResource(R.string.save),
        confirmEnabled = valid,
        onConfirm = { if (valid) onConfirm(name) },
        dismissText = stringResource(R.string.cancel),
        onDismiss = onDismiss
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(SDeckSpace.s12)) {
            Text(if (parentPath.isEmpty()) stringResource(R.string.space_title) else parentPath, style = SDeckType.meta.copy(color = c.textSecondary))
            SDeckTextField(
                value = name,
                onValueChange = { if (it.length <= 240) name = it },
                label = stringResource(R.string.space_item_name),
                errorText = if (name.isNotEmpty() && SharedSpaceNames.nativeKey(name) == null) "Invalid name" else null,
                modifier = Modifier.fillMaxWidth()
            )
            Text(stringResource(R.string.space_name_help), style = SDeckType.meta.copy(color = c.textSecondary))
        }
    }
}

@Composable
internal fun SharedSpaceDeleteDialog(relativePath: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val c = SDeckTheme.colors
    SDeckDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.space_delete_title),
        icon = { Icon(Icons.Default.DeleteOutline, null, tint = c.danger) },
        confirmText = stringResource(R.string.delete),
        confirmVariant = SDeckButtonVariant.Danger,
        onConfirm = onConfirm,
        dismissText = stringResource(R.string.cancel),
        onDismiss = onDismiss
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(SDeckSpace.s12)) {
            Text(relativePath, style = SDeckType.title.copy(color = c.textPrimary))
            ProductNotice(stringResource(R.string.space_delete_warning), error = true)
        }
    }
}
