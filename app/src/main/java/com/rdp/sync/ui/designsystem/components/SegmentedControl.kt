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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.rdp.sync.ui.designsystem.motion.pressFeedback
import com.rdp.sync.ui.designsystem.theme.SDeckTheme
import com.rdp.sync.ui.designsystem.tokens.SDeckMotion
import com.rdp.sync.ui.designsystem.tokens.SDeckShape
import com.rdp.sync.ui.designsystem.tokens.SDeckSpace
import com.rdp.sync.ui.designsystem.tokens.SDeckType

@Composable
fun <T> SegmentedControl(
    options: List<T>,
    selectedOption: T,
    onOptionSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    optionLabel: (T) -> String = { it.toString() },
) {
    val c = SDeckTheme.colors
    val selectedIndex = options.indexOf(selectedOption).coerceAtLeast(0)
    val density = LocalDensity.current
    val segmentWidth = remember { Animatable(0f) }
    val offsetX = remember { Animatable(0f) }
    val segmentWidthPx = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    
    LaunchedEffect(segmentWidthPx.floatValue) {
        if (segmentWidthPx.floatValue > 0f) {
            segmentWidth.snapTo(segmentWidthPx.floatValue)
        }
    }
    
    LaunchedEffect(selectedIndex) {
        offsetX.animateTo(
            targetValue = selectedIndex * segmentWidth.value,
            animationSpec = tween(SDeckMotion.Medium, easing = SDeckMotion.EaseOut)
        )
    }
    
    Box(
        modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(SDeckShape.control)
            .background(c.surface)
            .padding(SDeckSpace.s4)
    ) {
        Box(
            Modifier
                .width(with(density) { segmentWidth.value.toDp() })
                .height(32.dp)
                .offset { IntOffset(offsetX.value.toInt(), 0) }
                .clip(SDeckShape.control)
                .background(c.accentPrimary)
        )
        
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            options.forEachIndexed { index, option ->
                val interaction = remember { MutableInteractionSource() }
                val isSelected = index == selectedIndex
                Box(
                    Modifier
                        .weight(1f)
                        .height(32.dp)
                        .onSizeChanged { size ->
                            if (index == 0 && size.width > 0) {
                                segmentWidthPx.floatValue = size.width.toFloat()
                            }
                        }
                        .pressFeedback(interaction)
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            role = Role.Tab,
                            onClick = { onOptionSelected(option) }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = optionLabel(option),
                        style = SDeckType.secondary.copy(
                            color = if (isSelected) c.onAccentPrimary else c.textSecondary
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}
