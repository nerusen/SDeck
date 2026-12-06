package com.rdp.sync.ui.rdp

import org.junit.Assert.assertEquals
import org.junit.Test

class CompatImeStateTest {
    @Test
    fun subtractsNavigationBarAndIgnoresSmallOcclusions() {
        assertEquals(680, calculateCompatImeBottomPx(2400, 1650, 70, 100))
        assertEquals(0, calculateCompatImeBottomPx(2400, 2310, 70, 100))
        assertEquals(0, calculateCompatImeBottomPx(2400, 2230, 70, 100))
    }

    @Test
    fun clampsNegativeOcclusionToZero() {
        assertEquals(0, calculateCompatImeBottomPx(2400, 2450, 70, 100))
    }
}
