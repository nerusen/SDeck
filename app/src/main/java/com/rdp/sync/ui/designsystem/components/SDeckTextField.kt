package com.rdp.sync.ui.designsystem.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.graphics.lerp as lerpColor
import com.rdp.sync.ui.designsystem.theme.SDeckTheme
import com.rdp.sync.ui.designsystem.tokens.MonoFont
import com.rdp.sync.ui.designsystem.tokens.SDeckMotion
import com.rdp.sync.ui.designsystem.tokens.SDeckShape
import com.rdp.sync.ui.designsystem.tokens.SDeckSpace
import com.rdp.sync.ui.designsystem.tokens.SDeckType
import com.rdp.sync.ui.designsystem.tokens.UiFont

@Composable
fun SDeckTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    mono: Boolean = false,
    errorText: String? = null,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onBlur: (() -> Unit)? = null,
) {
    val c = SDeckTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val isFocused by interaction.collectIsFocusedAsState()
    val focusManager = LocalFocusManager.current
    val borderProgress = remember { Animatable(0f) }
    
    LaunchedEffect(isFocused) {
        borderProgress.animateTo(
            targetValue = if (isFocused) 1f else 0f,
            animationSpec = tween(SDeckMotion.Short, easing = SDeckMotion.EaseOut)
        )
    }
    
    Column(modifier) {
        if (label.isNotEmpty()) {
            Text(
                text = label,
                style = SDeckType.meta.copy(color = c.textSecondary),
                modifier = Modifier.padding(bottom = SDeckSpace.s8)
            )
        }
        
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .onFocusChanged { state ->
                    if (!state.isFocused && onBlur != null) onBlur()
                }
                .clip(SDeckShape.control)
                .background(c.surface)
                .drawBehind {
                    val borderColor = if (errorText != null) c.danger
                    else if (isFocused) c.borderFocused else c.border
                    val borderWidth = 1f
                    val hw = borderWidth / 2f
                    val r = SDeckShape.controlRadius.toPx()
                    
                    drawRoundRect(
                        color = borderColor,
                        topLeft = Offset(hw, hw),
                        size = Size(size.width - borderWidth, size.height - borderWidth),
                        cornerRadius = CornerRadius(r - hw),
                        style = Stroke(borderWidth)
                    )
                },
            enabled = enabled,
            textStyle = SDeckType.body.copy(
                color = c.textPrimary,
                fontFamily = if (mono) MonoFont else UiFont
            ),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            singleLine = singleLine,
            interactionSource = interaction,
            visualTransformation = visualTransformation,
            cursorBrush = SolidColor(c.textPrimary),
            decorationBox = { innerTextField ->
                Row(
                    Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (leading != null) {
                        leading()
                        Spacer(Modifier.width(8.dp))
                    }
                    Box(Modifier.weight(1f)) {
                        if (value.isEmpty() && placeholder != null) {
                            Text(
                                text = placeholder,
                                style = SDeckType.body.copy(
                                    color = c.textTertiary,
                                    fontFamily = if (mono) MonoFont else UiFont
                                ),
                                maxLines = 1
                            )
                        }
                        innerTextField()
                    }
                    if (trailing != null) {
                        Spacer(Modifier.width(8.dp))
                        trailing()
                    }
                }
            }
        )
        
        if (errorText != null) {
            Text(
                text = errorText,
                style = SDeckType.meta.copy(color = c.danger),
                modifier = Modifier
                    .padding(top = SDeckSpace.s8)
                    .semantics { error(errorText) }
            )
        }
    }
}
