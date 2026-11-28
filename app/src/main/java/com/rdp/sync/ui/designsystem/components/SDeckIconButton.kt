package com.rdp.sync.ui.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.dp
import com.rdp.sync.ui.designsystem.motion.layerClickable
import com.rdp.sync.ui.designsystem.motion.pressFeedback
import com.rdp.sync.ui.designsystem.theme.SDeckTheme
import com.rdp.sync.ui.designsystem.tokens.SDeckShape
import com.rdp.sync.ui.designsystem.tokens.SDeckType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SDeckIconButton(
    icon: Painter,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tooltip: String? = null,
) {
    val c = SDeckTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val button = @Composable {
        Box(
            modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .pressFeedback(interaction, enabled = enabled)
                .clip(SDeckShape.control)
                .background(c.surfaceElevated)
                .layerClickable(onClick = onClick, onClickLabel = contentDescription, interactionSource = interaction),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = icon,
                contentDescription = contentDescription,
                tint = if (enabled) c.accentPrimary else c.textTertiary,
            )
        }
    }
    
    if (tooltip != null) {
        TooltipBox(
            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
            tooltip = {
                PlainTooltip {
                    Text(tooltip, style = SDeckType.meta)
                }
            },
            state = rememberTooltipState(),
        ) {
            button()
        }
    } else {
        button()
    }
}
