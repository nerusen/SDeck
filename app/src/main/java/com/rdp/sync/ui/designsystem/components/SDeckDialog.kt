package com.rdp.sync.ui.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.rdp.sync.ui.designsystem.theme.SDeckTheme
import com.rdp.sync.ui.designsystem.tokens.SDeckShape
import com.rdp.sync.ui.designsystem.tokens.SDeckSpace
import com.rdp.sync.ui.designsystem.tokens.SDeckType

/**
 * Monochrome dialog matching SLand/Settings.app grouped card style.
 * Zero gradients, zero glass, solid surface with hairline border.
 */
@Composable
fun SDeckDialog(
    onDismissRequest: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
    confirmText: String? = null,
    onConfirm: (() -> Unit)? = null,
    confirmEnabled: Boolean = true,
    confirmVariant: SDeckButtonVariant = SDeckButtonVariant.Default,
    dismissText: String? = null,
    onDismiss: (() -> Unit)? = null,
    properties: DialogProperties = DialogProperties(),
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = SDeckTheme.colors
    
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = properties
    ) {
        Column(
            modifier = modifier
                .widthIn(max = 420.dp)
                .clip(SDeckShape.dialog)
                .background(c.surface)
                .border(SDeckShape.hairline, c.border, SDeckShape.dialog)
                .padding(SDeckSpace.s24),
            verticalArrangement = Arrangement.spacedBy(SDeckSpace.s16)
        ) {
            // Header
            Row(
                horizontalArrangement = Arrangement.spacedBy(SDeckSpace.s12),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (icon != null) {
                    icon()
                }
                Text(
                    text = title,
                    style = SDeckType.title.copy(color = c.textPrimary),
                    modifier = Modifier.weight(1f)
                )
            }
            
            // Content
            Column(
                modifier = Modifier.weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(SDeckSpace.s12),
                content = content
            )
            
            // Actions
            if (confirmText != null || dismissText != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(SDeckSpace.s12, Alignment.End)
                ) {
                    if (dismissText != null) {
                        SDeckButton(
                            text = dismissText,
                            onClick = onDismiss ?: onDismissRequest,
                            variant = SDeckButtonVariant.OnAccent,
                            contentPadding = PaddingValues(horizontal = SDeckSpace.s20, vertical = SDeckSpace.s12)
                        )
                    }
                    if (confirmText != null && onConfirm != null) {
                        SDeckButton(
                            text = confirmText,
                            onClick = onConfirm,
                            enabled = confirmEnabled,
                            variant = confirmVariant,
                            contentPadding = PaddingValues(horizontal = SDeckSpace.s20, vertical = SDeckSpace.s12)
                        )
                    }
                }
            }
        }
    }
}
