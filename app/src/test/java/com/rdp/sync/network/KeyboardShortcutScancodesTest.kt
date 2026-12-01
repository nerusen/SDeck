package com.rdp.sync.network

import org.junit.Assert.assertEquals
import org.junit.AssertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardShortcutScancodesTest {
    @Test
    fun mapsCommonTargetsToWindowsSetOneScancodes() {
        assertEquals(0x1E, KeyboardShortcutScancodes.keyCode("A"))
        assertEquals(0x02, KeyboardShortcutScancodes.keyCode("1"))
        assertEquals(0x0B, KeyboardShortcutScancodes.keyCode("0"))
        assertEquals(0x3B, KeyboardShortcutScancodes.keyCode("F1"))
        assertEquals(0x58, KeyboardShortcutScancodes.keyCode("F12"))
        assertEquals(0x1C, KeyboardShortcutScancodes.keyCode("ENTER"))
        assertEquals(0x0E, KeyboardShortcutScancodes.keyCode("BACKSPACE"))
    }

    @Test
    fun extendedNavigationKeysRetainTheirExtendedScancodeBank() {
        listOf(
            "LEFT" to 0xE04B, "UP" to 0xE048, "DOWN" to 0xE050, "RIGHT" to 0xE04D,
            "INSERT" to 0xE052, "DELETE" to 0xE053, "HOME" to 0xE047, "END" to 0xE04F,
            "PGUP" to 0xE049, "PGDN" to 0xE051
        ).forEach { (key, scan) ->
            val actual = KeyboardShortcutScancodes.keyCode(key)
            assertEquals(key, scan, actual)
            assertEquals(key, 0xE000, actual!! and 0xFF00)
        }
    }

    @Test
    fun modifierSequencesUseStandardOrderAndRejectUnknownModifiers() {
        assertEquals(listOf(0x1D, 0x2A, 0x38, 0xE05B), KeyboardShortcutScancodes.orderedModifiers(listOf("WIN", "ALT", "SHIFT", "CTRL")))
        assertNull(KeyboardShortcutScancodes.orderedModifiers(listOf("CTRL", "SUPER")))
        assertTrue(KeyboardShortcutScancodes.orderedModifiers(emptyList()).orEmpty().isEmpty())
    }

    @Test
    fun mapsCommittedSymbolsToTheirPhysicalKeyAndRequiredShift() {
        assertEquals(KeyboardShortcutScancodes.CharacterKey(0x1E, true), KeyboardShortcutScancodes.characterKey('A'))
        assertEquals(KeyboardShortcutScancodes.CharacterKey(0x02, true), KeyboardShortcutScancodes.characterKey('!'))
        assertEquals(KeyboardShortcutScancodes.CharacterKey(0x0C, false), KeyboardShortcutScancodes.characterKey('-'))
        assertEquals(KeyboardShortcutScancodes.CharacterKey(0x1C, false), KeyboardShortcutScancodes.characterKey('\n'))
        assertNull(KeyboardShortcutScancodes.characterKey('中'))
    }
}
