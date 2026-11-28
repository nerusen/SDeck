package com.rdp.sync.ui.designsystem.glass

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import com.rdp.sync.ui.designsystem.theme.AmbientMode
import com.rdp.sync.ui.designsystem.theme.LocalAmbientMode
import com.rdp.sync.ui.designsystem.theme.SDeckTheme
import com.rdp.sync.ui.designsystem.tokens.GlowBlob
import kotlin.math.max
import kotlin.math.sin

private const val TWO_PI = (2.0 * Math.PI).toFloat()

private fun DrawScope.drawGlow(blobs: List<GlowBlob>, phaseOf: (Int) -> Float) {
    val maxDim = max(size.width, size.height)
    blobs.forEachIndexed { i, b ->
        val t = phaseOf(i)
        val center = Offset(
            size.width * (b.anchorX + b.driftX * sin(t + b.phase)),
            size.height * (b.anchorY + b.driftY * sin(2f * t + b.phase)),
        )
        val r = maxDim * b.radius * (1f + 0.06f * sin(3f * t + b.phase))
        val edge = b.color.copy(alpha = 0f)
        drawCircle(
            brush = Brush.radialGradient(
                0.00f to b.color.copy(alpha = b.alpha),
                0.35f to b.color.copy(alpha = b.alpha * 0.60f),
                0.70f to b.color.copy(alpha = b.alpha * 0.18f),
                1.00f to edge,
                center = center,
                radius = r,
            ),
            radius = r,
            center = center,
        )
    }
}

@Composable
private fun Modifier.driftingGlow(blobs: List<GlowBlob>): Modifier {
    val transition = rememberInfiniteTransition(label = "ambient")
    val phases = blobs.map { b ->
        transition.animateFloat(
            initialValue = 0f,
            targetValue = TWO_PI,
            animationSpec = infiniteRepeatable(tween(b.periodMs, easing = LinearEasing)),
            label = "blob",
        )
    }
    return androidx.compose.ui.draw.drawBehind { drawGlow(blobs) { i -> phases[i].value } }
}

@Composable
fun AmbientBackdrop(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val c = SDeckTheme.colors
    Box(modifier.fillMaxSize().background(Brush.verticalGradient(listOf(c.canvas, c.canvasAlt)))) {
        when (LocalAmbientMode.current) {
            AmbientMode.Drifting -> Spacer(
                Modifier.matchParentSize().graphicsLayer {}.driftingGlow(c.glow)
            )
            AmbientMode.Static -> Spacer(
                Modifier.matchParentSize().graphicsLayer {}
                    .androidx.compose.ui.draw.drawBehind { drawGlow(c.glow) { 0f } }
            )
            AmbientMode.Off -> Unit
        }
        content()
    }
}
