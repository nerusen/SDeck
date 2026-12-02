package com.rdp.sync.ui.rdp

import android.view.ViewConfiguration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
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
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private const val FLOATING_KEY_BAR_AUTO_HIDE_DELAY_MS = 5_000L
private val floatingKeyButtonSize = 32.dp

private class FloatingKeyBarLayoutInfo {
    var parentCoordinates: LayoutCoordinates? = null
    var handleCoordinates: LayoutCoordinates? = null
    var contentSize: IntSize = IntSize.Zero
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FloatingCustomKeyBar(
    visible: Boolean,
    autoHide: Boolean,
    customShortcutCombos: List<CustomShortcutCombo>,
    onExecuteShortcut: (CustomShortcutCombo) -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val touchSlop = remember(context, density) {
        ViewConfiguration.get(context).scaledTouchSlop.toFloat()
    }
    val colors = SDeckTheme.colors
    var expanded by remember { mutableStateOf(false) }
    var isMinimized by remember { mutableStateOf(false) }
    var handlePressed by remember { mutableStateOf(false) }
    var lastInteractionTick by remember { mutableIntStateOf(0) }
    var offsetX by remember { mutableFloatStateOf(with(density) { 16.dp.toPx() }) }
    var offsetY by remember { mutableFloatStateOf(with(density) { 72.dp.toPx() }) }
    var cardSize by remember { mutableStateOf(IntSize.Zero) }
    val layoutInfo = remember { FloatingKeyBarLayoutInfo() }
    val combos = customShortcutCombos.take(AppSettingsStore.MAX_CUSTOM_COMBOS)
    val toggleDescription = stringResource(R.string.floating_custom_keys_toggle_description)

    fun toggleMinimized() {
        lastInteractionTick++
        if (isMinimized) {
            isMinimized = false
        } else {
            isMinimized = true
            expanded = false
        }
    }

    LaunchedEffect(visible, autoHide, isMinimized, lastInteractionTick, handlePressed) {
        if (visible && autoHide && !isMinimized && !handlePressed) {
            delay(FLOATING_KEY_BAR_AUTO_HIDE_DELAY_MS)
            isMinimized = true
            expanded = false
        }
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned { layoutInfo.parentCoordinates = it }
    ) {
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
                        layoutInfo.contentSize = size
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
                    val toggleHandle: @Composable () -> Unit = {
                        Surface(
                            color = colors.surface,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier
                                .size(floatingKeyButtonSize)
                                .onGloballyPositioned { layoutInfo.handleCoordinates = it }
                                .pointerInput(parentWidthPx, parentHeightPx) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        val startX = offsetX
                                        val startY = offsetY
                                        val parentCoordinates = checkNotNull(layoutInfo.parentCoordinates)
                                        val handleCoordinates = checkNotNull(layoutInfo.handleCoordinates)
                                        val downPosition = parentCoordinates.localPositionOf(
                                            handleCoordinates,
                                            down.position
                                        )
                                        var dragging = false
                                        var pointerPressed = true
                                        handlePressed = true
                                        lastInteractionTick++
                                        down.consume()
                                        try {
                                            while (pointerPressed) {
                                                val change = awaitPointerEvent().changes
                                                    .firstOrNull { it.id == down.id } ?: break
                                                val currentParentCoordinates =
                                                    checkNotNull(layoutInfo.parentCoordinates)
                                                val currentHandleCoordinates =
                                                    checkNotNull(layoutInfo.handleCoordinates)
                                                val currentPosition = currentParentCoordinates.localPositionOf(
                                                    currentHandleCoordinates,
                                                    change.position
                                                )
                                                val totalDelta = currentPosition - downPosition
                                                if (!dragging && totalDelta.getDistance() >= touchSlop) {
                                                    dragging = true
                                                }
                                                if (dragging) {
                                                    offsetX = clampFloatingKeyOffset(
                                                        startX + totalDelta.x,
                                                        parentWidthPx,
                                                        layoutInfo.contentSize.width
                                                    )
                                                    offsetY = clampFloatingKeyOffset(
                                                        startY + totalDelta.y,
                                                        parentHeightPx,
                                                        layoutInfo.contentSize.height
                                                    )
                                                    lastInteractionTick++
                                                }
                                                change.consume()
                                                pointerPressed = change.pressed
                                            }
                                            if (!dragging) toggleMinimized()
                                        } finally {
                                            handlePressed = false
                                            lastInteractionTick++
                                        }
                                    }
                                }
                                .semantics {
                                    contentDescription = toggleDescription
                                    onClick {
                                        toggleMinimized()
                                        true
                                    }
                                }
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Canvas(Modifier.size(18.dp)) {
                                    val dotSize = 2.5.dp.toPx()
                                    val gap = 3.5.dp.toPx()
                                    val footprint = dotSize * 3 + gap * 2
                                    val start = (size.width - footprint) / 2
                                    val dotColor = Color.Gray.copy(alpha = 0.68f)
                                    for (row in 0..2) {
                                        for (column in 0..2) {
                                            drawRoundRect(
                                                color = dotColor,
                                                topLeft = Offset(
                                                    start + column * (dotSize + gap),
                                                    start + row * (dotSize + gap)
                                                ),
                                                size = Size(dotSize, dotSize),
                                                cornerRadius = CornerRadius(0.5.dp.toPx())
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (isMinimized) {
                        Box(
                            Modifier.padding(5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            toggleHandle()
                        }
                    } else {
                        Column(
                            Modifier.padding(5.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (combos.isEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    toggleHandle()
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
                                toggleHandle()
                                FlowRow(
                                    maxItemsInEachRow = 4,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    combos.forEach { combo ->
                                        FloatingShortcutButton(combo.label) {
                                            lastInteractionTick++
                                            onExecuteShortcut(combo)
                                            expanded = false
                                        }
                                    }
                                    FloatingShortcutButton(stringResource(R.string.floating_custom_keys_hide)) {
                                        lastInteractionTick++
                                        expanded = false
                                    }
                                }
                            } else {
                                FlowRow(
                                    maxItemsInEachRow = 5,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    toggleHandle()
                                    combos.take(3).forEach { combo ->
                                        FloatingShortcutButton(combo.label) {
                                            lastInteractionTick++
                                            onExecuteShortcut(combo)
                                        }
                                    }
                                    if (combos.size > 3) {
                                        FloatingShortcutButton(
                                            stringResource(R.string.floating_custom_keys_more, combos.size - 3)
                                        ) {
                                            lastInteractionTick++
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
            .height(floatingKeyButtonSize)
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
