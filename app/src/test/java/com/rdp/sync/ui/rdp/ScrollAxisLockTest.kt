package com.rdp.sync.ui.rdp

import org.junit.Assert.assertEquals
import org.junit.Test

class ScrollAxisLockTest {
    @Test fun locksAfterFourDpOfAccumulatedCentroidTravel() {
        val lock = ScrollAxisLock(4f)

        assertEquals(ScrollLockAxis.UNDECIDED, lock.observe(2f, 0f))
        assertEquals(ScrollLockAxis.HORIZONTAL_X, lock.observe(2f, 0f))
        assertEquals(4f, lock.initialDx, 0f)
    }

    @Test fun waitsForSlopThenLocksVerticalHorizontalOrDiagonal() {
        val lock = ScrollAxisLock(10f)

        assertEquals(ScrollLockAxis.UNDECIDED, lock.observe(3f, 4f))
        assertEquals(ScrollLockAxis.VERTICAL_Y, lock.observe(0f, 8f))
        assertEquals(ScrollLockAxis.VERTICAL_Y, lock.observe(20f, 0f))

        lock.reset()
        assertEquals(ScrollLockAxis.HORIZONTAL_X, lock.observe(11f, 3f))

        lock.reset()
        assertEquals(ScrollLockAxis.DIAGONAL_XY, lock.observe(8f, 8f))
    }

    @Test fun axisRemainsUndecidedBelowSlop() {
        val lock = ScrollAxisLock(12f)
        assertEquals(ScrollLockAxis.UNDECIDED, lock.observe(6f, 6f))
        assertEquals(ScrollLockAxis.UNDECIDED, lock.axis)
    }
}
