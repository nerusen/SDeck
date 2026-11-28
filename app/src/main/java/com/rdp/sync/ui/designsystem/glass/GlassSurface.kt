package com.rdp.sync.ui.designsystem.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import com.rdp.sync.ui.designsystem.motion.LocalLayerActive
import com.rdp.sync.ui.designsystem.motion.pressFeedback
import com.rdp.sync.ui.designsystem.theme.SDeckTheme
import com.rdp.sync.ui.designsystem.tokens.SDeckShape

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = SDeckShape.card,
    raised: Boolean = false,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = SDeckTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val fill = if (raised) c.glassFillRaised else c.glassFill
    val interactive = onClick != null && LocalLayerActive.current
    Column(
        modifier
            .pressFeedback(interaction, enabled = interactive)
            .clip(shape)
            .background(fill)
            .androidx.compose.ui.draw.drawBehind {
                drawRect(
                    Brush.verticalGradient(
                        listOf(c.highlight, Color.Transparent),
                        endY = size.height * 0.35f
                    )
                )
            }
            .border(
                SDeckShape.hairline,
                Brush.verticalGradient(listOf(c.hairlineTop, c.hairlineBottom)),
                shape
            )
            .then(
                if (interactive) Modifier.clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Button,
                    onClickLabel = onClickLabel,
                    onClick = onClick!!,
                ) else Modifier
            ),
        content = content,
    )
}
