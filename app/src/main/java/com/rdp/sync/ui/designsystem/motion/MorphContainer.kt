package com.rdp.sync.ui.designsystem.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import com.rdp.sync.ui.designsystem.tokens.SDeckMotion
import com.rdp.sync.ui.designsystem.tokens.SDeckShape
import kotlin.math.min

val LocalLayerActive = compositionLocalOf { true }

@Composable
fun Modifier.layerClickable(
    onClick: () -> Unit,
    onClickLabel: String? = null,
    role: Role? = Role.Button,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
): Modifier {
    val isActiveLayer = LocalLayerActive.current
    return this.then(
        if (isActiveLayer) Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            role = role,
            onClickLabel = onClickLabel,
            onClick = onClick,
        ) else Modifier
    )
}

private fun morphRadius(size: Size, t: Float, corner: Float) =
    lerp(min(size.width, size.height) / 2f, corner, t)

private class MorphShape(private val t: Float, private val corner: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density) =
        Outline.Rounded(
            RoundRect(
                Rect(Offset.Zero, size),
                CornerRadius(morphRadius(size, t, corner))
            )
        )
}

private fun fadeOutCurve(t: Float) = (1f - t / 0.5f).coerceIn(0f, 1f)
private fun fadeInCurve(t: Float) = ((t - 0.35f) / 0.65f).coerceIn(0f, 1f)

@Composable
private fun MorphLayer(
    active: Boolean,
    size: DpSize,
    alphaProvider: () -> Float,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        Modifier
            .zIndex(if (active) 1f else 0f)
            .requiredSize(size)
            .graphicsLayer { this.alpha = alphaProvider() }
            .drawWithContent { if (alphaProvider() > 0f) drawContent() }
            .then(if (active) Modifier else Modifier.clearAndSetSemantics {}),
    ) {
        CompositionLocalProvider(LocalLayerActive provides active) { content() }
    }
}

@Composable
fun MorphContainer(
    expanded: Boolean,
    collapsedSize: DpSize,
    expandedSize: DpSize,
    fill: Color,
    border: Brush?,
    modifier: Modifier = Modifier,
    expandedCorner: Dp = 16.dp,
    contentAlignment: Alignment = Alignment.Center,
    collapsedContent: @Composable BoxScope.() -> Unit,
    expandedContent: @Composable BoxScope.() -> Unit,
) {
    val progress = remember { Animatable(if (expanded) 1f else 0f) }
    LaunchedEffect(expanded) {
        progress.animateTo(
            targetValue = if (expanded) 1f else 0f,
            animationSpec = tween(
                durationMillis = if (expanded) SDeckMotion.Long else SDeckMotion.Medium,
                easing = if (expanded) SDeckMotion.EaseOut else SDeckMotion.EaseIn,
            ),
        )
    }
    val borderWidth = SDeckShape.hairline

    Box(
        modifier
            .layout { measurable, _ ->
                val t = progress.value
                val w = lerp(collapsedSize.width.roundToPx(), expandedSize.width.roundToPx(), t)
                val h = lerp(collapsedSize.height.roundToPx(), expandedSize.height.roundToPx(), t)
                val p = measurable.measure(Constraints.fixed(w, h))
                layout(w, h) { p.place(0, 0) }
            }
            .graphicsLayer {
                shape = MorphShape(progress.value, expandedCorner.toPx())
                clip = true
            }
            .drawBehind {
                drawRect(fill)
                if (border != null) {
                    val sw = borderWidth.toPx()
                    val hw = sw / 2f
                    val r = morphRadius(size, progress.value, expandedCorner.toPx())
                    drawRoundRect(
                        brush = border,
                        topLeft = Offset(hw, hw),
                        size = Size(size.width - sw, size.height - sw),
                        cornerRadius = CornerRadius((r - hw).coerceAtLeast(0f)),
                        style = Stroke(sw),
                    )
                }
            },
        contentAlignment = contentAlignment,
    ) {
        MorphLayer(
            active = !expanded,
            size = collapsedSize,
            alphaProvider = { fadeOutCurve(progress.value) },
            content = collapsedContent
        )
        MorphLayer(
            active = expanded,
            size = expandedSize,
            alphaProvider = { fadeInCurve(progress.value) },
            content = expandedContent
        )
    }
}
