package com.rdp.sync.ui.rdp

import org.junit.Assert.assertEquals
import org.junit.Test

class FloatingCustomKeyBarTest {
    @Test
    fun offsetIsClampedToTheAvailableContentBounds() {
        assertEquals(0f, clampFloatingKeyOffset(-12f, 300, 80), 0f)
        assertEquals(180f, clampFloatingKeyOffset(240f, 300, 120), 0f)
    }

    @Test
    fun oversizedContentRemainsAtTheOnlyNonClippingOrigin() {
        assertEquals(0f, clampFloatingKeyOffset(48f, 80, 120), 0f)
    }
}
