package com.rdp.sync.ui.designsystem.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.rdp.sync.ui.designsystem.theme.SDeckTheme
import com.rdp.sync.ui.designsystem.tokens.SDeckMotion
import com.rdp.sync.ui.designsystem.tokens.SDeckShape
import com.rdp.sync.ui.designsystem.tokens.SDeckSpace
import com.rdp.sync.ui.designsystem.tokens.SDeckType

enum class StatusBadgeState { Idle, Active, Error }

@Composable
fun StatusBadge(
    state: StatusBadgeState,
    text: String? = null,
    modifier: Modifier = Modifier,
) {
    val c = SDeckTheme.colors
    val hasText = text != null
    val fill = when (state) {
        StatusBadgeState.Idle -> c.glassFillRaised
        StatusBadgeState.Active -> c.success
        StatusBadgeState.Error -> c.danger
    }
    val dotColor = when (state) {
        StatusBadgeState.Idle -> c.textTertiary
        StatusBadgeState.Active -> Color.White
        StatusBadgeState.Error -> Color.White
    }
    
    AnimatedContent(
        targetState = hasText,
        transitionSpec = {
            if (targetState) {
                (fadeIn(tween(SDeckMotion.Medium)) + 
                    slideInHorizontally(tween(SDeckMotion.Medium)) { it / 4 }) togetherWith
                (fadeOut(tween(SDeckMotion.Fast)) +
                    slideOutHorizontally(tween(SDeckMotion.Fast)) { -it / 4 })
            } else {
                (fadeIn(tween(SDeckMotion.Fast)) +
                    slideInHorizontally(tween(SDeckMotion.Fast)) { -it / 4 }) togetherWith
                (fadeOut(tween(SDeckMotion.Medium)) +
                    slideOutHorizontally(tween(SDeckMotion.Medium)) { it / 4 })
            } using SizeTransform(clip = false)
        },
        label = "badge",
        modifier = modifier
    ) { expanded ->
        if (expanded && text != null) {
            Box(
                Modifier
                    .clip(SDeckShape.control)
                    .background(fill)
                    .padding(horizontal = SDeckSpace.s12, vertical = SDeckSpace.s8),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = text,
                    style = SDeckType.meta.copy(color = if (state == StatusBadgeState.Idle) c.textPrimary else Color.White),
                    maxLines = 1
                )
            }
        } else {
            Box(
                Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(fill),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
        }
    }
}
