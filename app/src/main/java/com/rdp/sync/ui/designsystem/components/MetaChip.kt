package com.rdp.sync.ui.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.rdp.sync.ui.designsystem.theme.SDeckTheme
import com.rdp.sync.ui.designsystem.tokens.SDeckSpace
import com.rdp.sync.ui.designsystem.tokens.SDeckType

@Composable
fun MetaChip(text: String, modifier: Modifier = Modifier, onAccent: Boolean = false) {
    val c = SDeckTheme.colors
    Text(
        text = text,
        style = SDeckType.metaMono.copy(color = if (onAccent) c.onAccentPrimary else c.textSecondary),
        maxLines = 1,
        modifier = modifier
            .clip(CircleShape)
            .background(if (onAccent) c.onAccentPrimary.copy(alpha = 0.16f) else c.surfaceElevated)
            .padding(horizontal = SDeckSpace.s8, vertical = SDeckSpace.s4),
    )
}
