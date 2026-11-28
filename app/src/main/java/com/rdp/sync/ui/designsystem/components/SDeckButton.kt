package com.rdp.sync.ui.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.rdp.sync.ui.designsystem.motion.layerClickable
import com.rdp.sync.ui.designsystem.motion.pressFeedback
import com.rdp.sync.ui.designsystem.theme.SDeckTheme
import com.rdp.sync.ui.designsystem.tokens.SDeckShape
import com.rdp.sync.ui.designsystem.tokens.SDeckSpace
import com.rdp.sync.ui.designsystem.tokens.SDeckType

enum class SDeckButtonVariant { Default, OnAccent, Danger }

@Composable
fun SDeckButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: SDeckButtonVariant = SDeckButtonVariant.Default,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = SDeckSpace.s24, vertical = SDeckSpace.s12),
) {
    val c = SDeckTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val (fill, textColor) = when (variant) {
        SDeckButtonVariant.Default -> c.accentPrimary to c.onAccentPrimary
        SDeckButtonVariant.OnAccent -> c.onAccentPrimary to c.accentPrimary
        SDeckButtonVariant.Danger -> c.surfaceElevated to c.danger
    }
    val borderBrush = if (variant == SDeckButtonVariant.Danger) c.danger else null
    Box(
        modifier
            .defaultMinSize(minHeight = 48.dp)
            .pressFeedback(interaction, enabled = enabled)
            .clip(SDeckShape.control)
            .background(if (enabled) fill else fill.copy(alpha = 0.5f))
            .then(
                if (borderBrush != null) Modifier.border(SDeckShape.hairline, borderBrush, SDeckShape.control)
                else Modifier
            )
            .then(
                if (enabled) Modifier.layerClickable(onClick = onClick, interactionSource = interaction)
                else Modifier
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = SDeckType.body.copy(color = if (enabled) textColor else textColor.copy(alpha = 0.5f)),
            maxLines = 1,
        )
    }
}
