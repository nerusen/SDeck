package com.rdp.sync.ui.designsystem.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.rdp.sync.ui.designsystem.motion.pressFeedback
import com.rdp.sync.ui.designsystem.theme.SDeckTheme
import com.rdp.sync.ui.designsystem.tokens.SDeckMotion
import com.rdp.sync.ui.designsystem.tokens.SDeckShape
import com.rdp.sync.ui.designsystem.tokens.SDeckSpace
import com.rdp.sync.ui.designsystem.tokens.SDeckType

@Composable
fun SDeckToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val c = SDeckTheme.colors
    val interaction = remember { MutableInteractionSource() }
    
    Row(
        modifier
            .fillMaxWidth()
            .pressFeedback(interaction, enabled = enabled)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Switch,
                enabled = enabled,
                onClick = { onCheckedChange(!checked) }
            )
            .padding(vertical = SDeckSpace.s12),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = SDeckType.body.copy(color = if (enabled) c.textPrimary else c.textTertiary),
            modifier = Modifier.weight(1f).padding(end = 12.dp),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        
        CustomSwitch(checked = checked, enabled = enabled)
    }
}

@Composable
private fun CustomSwitch(checked: Boolean, enabled: Boolean) {
    val c = SDeckTheme.colors
    val progress = remember { Animatable(if (checked) 1f else 0f) }
    
    LaunchedEffect(checked) {
        progress.animateTo(
            targetValue = if (checked) 1f else 0f,
            animationSpec = tween(SDeckMotion.Short, easing = SDeckMotion.EaseOut)
        )
    }
    
    Box(
        Modifier
            .size(width = 48.dp, height = 28.dp)
            .drawBehind {
                val trackColor = if (checked) c.accentPrimary else c.surfaceElevated
                val trackAlpha = if (enabled) 1f else 0.5f
                drawRoundRect(
                    color = trackColor.copy(alpha = trackAlpha),
                    cornerRadius = CornerRadius(size.height / 2f),
                    size = size
                )
                
                if (!checked && enabled) {
                    drawRoundRect(
                        color = c.border,
                        cornerRadius = CornerRadius(size.height / 2f),
                        size = size,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
                
                val thumbRadius = 10.dp.toPx()
                val thumbX = lerp(
                    thumbRadius + 4.dp.toPx(),
                    size.width - thumbRadius - 4.dp.toPx(),
                    progress.value
                )
                
                drawCircle(
                    color = if (enabled) c.onAccentPrimary else c.onAccentPrimary.copy(alpha = 0.5f),
                    radius = thumbRadius,
                    center = Offset(thumbX, size.height / 2f)
                )
            }
    )
}
