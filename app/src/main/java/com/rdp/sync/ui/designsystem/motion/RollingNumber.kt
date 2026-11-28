package com.rdp.sync.ui.designsystem.motion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.graphics.Color
import com.rdp.sync.ui.designsystem.tokens.SDeckMotion

@Composable
fun RollingNumber(value: Int, style: TextStyle, modifier: Modifier = Modifier, minDigits: Int = 1) {
    val text = value.coerceAtLeast(0).toString().padStart(minDigits, ' ')
    val previous = remember { intArrayOf(value) }
    val up = value >= previous[0]
    SideEffect { previous[0] = value }
    Row(modifier.clearAndSetSemantics { contentDescription = value.toString() }) {
        text.forEachIndexed { i, ch ->
            key(text.length - i) {
                AnimatedContent(
                    targetState = ch,
                    transitionSpec = {
                        val d = if (up) 1 else -1
                        (slideInVertically(tween(SDeckMotion.Medium, easing = SDeckMotion.EaseOut)) { d * it / 2 } +
                            fadeIn(tween(SDeckMotion.Short))) togetherWith
                        (slideOutVertically(tween(SDeckMotion.Short, easing = SDeckMotion.EaseIn)) { -d * it / 2 } +
                            fadeOut(tween(SDeckMotion.Fast))) using SizeTransform(clip = false)
                    },
                    label = "digit",
                ) { c -> Text(c.toString(), style = style, maxLines = 1) }
            }
        }
    }
}

@Composable
fun StatusText(label: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    AnimatedContent(
        targetState = label,
        transitionSpec = {
            fadeIn(tween(SDeckMotion.Short)) togetherWith fadeOut(tween(SDeckMotion.Fast))
        },
        modifier = modifier,
        label = "status",
    ) { Text(it, style = style, color = color, maxLines = 1) }
}
