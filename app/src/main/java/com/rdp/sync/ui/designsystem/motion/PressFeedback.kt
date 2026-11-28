package com.rdp.sync.ui.designsystem.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.rdp.sync.ui.designsystem.tokens.SDeckMotion

@Composable
fun Modifier.pressFeedback(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.97f,
): Modifier {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(interactionSource, enabled) {
        if (!enabled) return@LaunchedEffect
        interactionSource.interactions.collect { i ->
            when (i) {
                is PressInteraction.Press ->
                    scale.animateTo(pressedScale, tween(SDeckMotion.Fast, easing = SDeckMotion.EaseOut))
                is PressInteraction.Release, is PressInteraction.Cancel ->
                    scale.animateTo(1f, tween(SDeckMotion.Short, easing = SDeckMotion.EaseOut))
            }
        }
    }
    return graphicsLayer { scaleX = scale.value; scaleY = scale.value }
}
