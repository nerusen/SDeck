package com.rdp.sync.ui.rdp

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

internal enum class ScrollLockAxis {
    UNDECIDED,
    VERTICAL_Y,
    HORIZONTAL_X,
    DIAGONAL_XY
}

internal class ScrollAxisLock(private val touchSlopPx: Float) {
    var axis = ScrollLockAxis.UNDECIDED
        private set
    var initialDx = 0f
        private set
    var initialDy = 0f
        private set

    fun reset() {
        axis = ScrollLockAxis.UNDECIDED
        initialDx = 0f
        initialDy = 0f
    }

    fun observe(dx: Float, dy: Float): ScrollLockAxis {
        if (axis != ScrollLockAxis.UNDECIDED) return axis
        initialDx += dx
        initialDy += dy
        if (hypot(initialDx, initialDy) < touchSlopPx) return axis

        val angleDeg = Math.toDegrees(atan2(abs(initialDy), abs(initialDx)).toDouble())
        axis = when {
            angleDeg > 62.0 -> ScrollLockAxis.VERTICAL_Y
            angleDeg < 28.0 -> ScrollLockAxis.HORIZONTAL_X
            else -> ScrollLockAxis.DIAGONAL_XY
        }
        return axis
    }
}
