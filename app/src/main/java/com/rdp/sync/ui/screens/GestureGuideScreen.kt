package com.rdp.sync.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rdp.sync.R
import com.rdp.sync.ui.designsystem.components.SDeckButton
import com.rdp.sync.ui.designsystem.components.SDeckButtonVariant
import com.rdp.sync.ui.designsystem.components.SDeckIconButton
import com.rdp.sync.ui.designsystem.theme.SDeckTheme
import com.rdp.sync.ui.designsystem.tokens.SDeckShape
import com.rdp.sync.ui.designsystem.tokens.SDeckSpace
import com.rdp.sync.ui.designsystem.tokens.SDeckType

@Composable
fun GestureGuideScreen(onBack: () -> Unit, onOpenControls: () -> Unit) {
    val colors = SDeckTheme.colors
    val safe = WindowInsets.safeDrawing.asPaddingValues()
    val direction = LocalLayoutDirection.current
    val gestures = listOf(
        R.string.gesture_single_tap_title to R.string.gesture_single_tap_desc,
        R.string.gesture_double_tap_title to R.string.gesture_double_tap_desc,
        R.string.gesture_hold_title to R.string.gesture_hold_desc,
        R.string.gesture_hold_drag_title to R.string.gesture_hold_drag_desc,
        R.string.gesture_precision_drag_title to R.string.gesture_precision_drag_desc,
        R.string.gesture_two_tap_title to R.string.gesture_two_tap_desc,
        R.string.gesture_two_drag_title to R.string.gesture_two_drag_desc,
        R.string.gesture_pinch_title to R.string.gesture_pinch_desc,
        R.string.gesture_three_swipe_title to R.string.gesture_three_swipe_desc
    )

    Column(
        Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .padding(horizontal = SDeckSpace.s8, vertical = SDeckSpace.s8),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SDeckSpace.s8)
        ) {
            SDeckIconButton(
                icon = androidx.compose.ui.graphics.vector.rememberVectorPainter(Icons.AutoMirrored.Filled.ArrowBack),
                contentDescription = stringResource(R.string.back),
                onClick = onBack
            )
            Text(
                stringResource(R.string.gesture_guide_title),
                style = SDeckType.heading.copy(color = colors.textPrimary)
            )
        }

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = safe.calculateStartPadding(direction) + SDeckSpace.s16,
                    top = SDeckSpace.s12,
                    end = safe.calculateEndPadding(direction) + SDeckSpace.s16,
                    bottom = safe.calculateBottomPadding() + SDeckSpace.s16
                ),
            verticalArrangement = Arrangement.spacedBy(SDeckSpace.s8)
        ) {
            Text(
                stringResource(R.string.gesture_guide_intro),
                style = SDeckType.secondary.copy(color = colors.textSecondary),
                modifier = Modifier.padding(bottom = SDeckSpace.s4)
            )
            gestures.forEach { (title, description) ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(SDeckShape.card)
                        .background(colors.surface)
                        .border(SDeckShape.hairline, colors.border, SDeckShape.card)
                        .padding(SDeckSpace.s16),
                    verticalArrangement = Arrangement.spacedBy(SDeckSpace.s4)
                ) {
                    Text(stringResource(title), style = SDeckType.body.copy(color = colors.textPrimary))
                    Text(stringResource(description), style = SDeckType.secondary.copy(color = colors.textSecondary))
                }
            }
            SDeckButton(
                text = stringResource(R.string.gesture_guide_open_controls),
                variant = SDeckButtonVariant.Default,
                onClick = onOpenControls
            )
        }
    }
}
