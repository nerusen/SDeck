package com.rdp.sync.ui.rdp

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rdp.sync.R
import com.rdp.sync.data.AppSettingsStore
import com.rdp.sync.data.CustomShortcutCombo
import com.rdp.sync.ui.designsystem.theme.SDeckTheme
import com.rdp.sync.ui.designsystem.tokens.SDeckType
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FloatingCustomKeyBar(
    visible: Boolean,
    customShortcutCombos: List<CustomShortcutCombo>,
    onExecuteShortcut: (CustomShortcutCombo) -> Unit
) {
    val density = LocalDensity.current
    val colors = SDeckTheme.colors
    var expanded by remember { mutableStateOf(false) }
    var offsetX by remember { mutableFloatStateOf(with(density) { 16.dp.toPx() }) }
    var offsetY by remember { mutableFloatStateOf(with(density) { 72.dp.toPx() }) }
    var cardSize by remember { mutableStateOf(IntSize.Zero) }
    val combos = customShortcutCombos.take(AppSettingsStore.MAX_CUSTOM_COMBOS)
    val moveLabel = stringResource(R.string.floating_custom_keys_move)

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val parentWidthPx = constraints.maxWidth
        val parentHeightPx = constraints.maxHeight
        val parentMaxWidth = maxWidth
        LaunchedEffect(visible, parentWidthPx, parentHeightPx, cardSize) {
            if (visible) {
                offsetX = clampFloatingKeyOffset(offsetX, parentWidthPx, cardSize.width)
                offsetY = clampFloatingKeyOffset(offsetY, parentHeightPx, cardSize.height)
            }
        }

        if (visible) {
            Box(
                Modifier
                    .offset {
                        IntOffset(offsetX.roundToInt(), offsetY.roundToInt())
                    }
                    .onSizeChanged { size ->
                        cardSize = size
                        offsetX = clampFloatingKeyOffset(offsetX, parentWidthPx, size.width)
                        offsetY = clampFloatingKeyOffset(offsetY, parentHeightPx, size.height)
                    }
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surfaceElevated,
                    border = BorderStroke(1.dp, colors.border),
                    shadowElevation = 4.dp,
                    modifier = Modifier.widthIn(max = parentMaxWidth)
                ) {
                    Column(
                        Modifier.padding(5.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val moveHandle = @Composable {
                            Surface(
                                color = colors.surface,
                                contentColor = colors.textPrimary,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier
                                    .height(32.dp)
                                    .widthIn(min = 44.dp)
                                    .pointerInput(parentWidthPx, parentHeightPx, cardSize) {
                                        detectDragGestures { change, dragAmount ->
                                            change.consume()
                                            offsetX = clampFloatingKeyOffset(
                                                offsetX + dragAmount.x,
                                                parentWidthPx,
                                                cardSize.width
                                            )
                                            offsetY = clampFloatingKeyOffset(
                                                offsetY + dragAmount.y,
                                                parentHeightPx,
                                                cardSize.height
                                            )
                                        }
                                    }
                                    .semantics {
                                        contentDescription = moveLabel
                                    }
                            ) {
                                Box(
                                    Modifier.padding(horizontal = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        moveLabel,
                                        style = SDeckType.meta.copy(
                                            color = colors.textPrimary,
                                            fontSize = 11.sp
                                        ),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        if (combos.isEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                moveHandle()
                                Text(
                                    stringResource(R.string.floating_custom_keys_none),
                                    modifier = Modifier.align(Alignment.CenterVertically),
                                    style = SDeckType.meta.copy(
                                        color = colors.textSecondary,
                                        fontSize = 11.sp
                                    ),
                                    maxLines = 1
                                )
                            }
                        } else if (expanded) {
                            moveHandle()
                            FlowRow(
                                maxItemsInEachRow = 4,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                combos.forEach { combo ->
                                    FloatingShortcutButton(combo.label) {
                                        onExecuteShortcut(combo)
                                        expanded = false
                                    }
                                }
                                FloatingShortcutButton(stringResource(R.string.floating_custom_keys_hide)) {
                                    expanded = false
                                }
                            }
                        } else {
                            FlowRow(
                                maxItemsInEachRow = 5,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                moveHandle()
                                combos.take(3).forEach { combo ->
                                    FloatingShortcutButton(combo.label) {
                                        onExecuteShortcut(combo)
                                    }
                                }
                                if (combos.size > 3) {
                                    FloatingShortcutButton(
                                        stringResource(R.string.floating_custom_keys_more, combos.size - 3)
                                    ) {
                                        expanded = true
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingShortcutButton(
    label: String,
    onClick: () -> Unit
) {
    val colors = SDeckTheme.colors
    Surface(
        color = colors.surface,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .height(32.dp)
            .widthIn(min = 44.dp, max = 76.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            Modifier.padding(horizontal = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                label,
                style = SDeckType.meta.copy(color = colors.textPrimary, fontSize = 11.sp),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

internal fun clampFloatingKeyOffset(offset: Float, parentSize: Int, contentSize: Int): Float =
    offset.coerceIn(0f, (parentSize - contentSize).coerceAtLeast(0).toFloat())
