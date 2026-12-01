package com.rdp.sync.network

object KeyboardShortcutScancodes {
    data class CharacterKey(val scancode: Int, val needsShift: Boolean)

    private val scans = buildMap {
        putAll(
            listOf(
                0x1E, 0x30, 0x2E, 0x20, 0x12, 0x21, 0x22, 0x23, 0x17, 0x24, 0x25, 0x26,
                0x32, 0x31, 0x18, 0x19, 0x10, 0x13, 0x1F, 0x14, 0x16, 0x2F, 0x11, 0x2D,
                0x15, 0x2C
            ).mapIndexed { index, scan -> ('A' + index).toString() to scan }
        )
        putAll(listOf(
            "1" to 0x02, "2" to 0x03, "3" to 0x04, "4" to 0x05, "5" to 0x06,
            "6" to 0x07, "7" to 0x08, "8" to 0x09, "9" to 0x0A, "0" to 0x0B,
            "ENTER" to 0x1C, "TAB" to 0x0F, "ESC" to 0x01, "SPACE" to 0x39,
            "BACKSPACE" to 0x0E, "DELETE" to 0xE053, "INSERT" to 0xE052,
            "LEFT" to 0xE04B, "UP" to 0xE048, "DOWN" to 0xE050, "RIGHT" to 0xE04D,
            "HOME" to 0xE047, "END" to 0xE04F, "PGUP" to 0xE049, "PGDN" to 0xE051
        ))
        putAll((1..10).map { "F$it" to (0x3A + it) })
        put("F11", 0x57)
        put("F12", 0x58)
    }

    private val modifierScans = mapOf(
        "CTRL" to 0x1D,
        "SHIFT" to 0x2A,
        "ALT" to 0x38,
        "WIN" to 0xE05B
    )
    private val shiftedSymbolScans = mapOf(
        '!' to 0x02, '@' to 0x03, '#' to 0x04, '$' to 0x05, '%' to 0x06,
        '^' to 0x07, '&' to 0x08, '*' to 0x09, '(' to 0x0A, ')' to 0x0B,
        '_' to 0x0C, '+' to 0x0D, '{' to 0x1A, '}' to 0x1B, '|' to 0x2B,
        ':' to 0x27, '"' to 0x28, '<' to 0x33, '>' to 0x34, '?' to 0x35,
        '~' to 0x29
    )
    private val plainSymbolScans = mapOf(
        '-' to 0x0C, '=' to 0x0D, '[' to 0x1A, ']' to 0x1B, '\\' to 0x2B,
        ';' to 0x27, '\'' to 0x28, ',' to 0x33, '.' to 0x34, '/' to 0x35,
        '`' to 0x29
    )

    fun keyCode(keyCode: String): Int? = scans[keyCode.uppercase()]

    fun modifierCode(modifier: String): Int? = modifierScans[modifier]

    fun characterKey(character: Char): CharacterKey? {
        val direct = when (character) {
            '\n', '\r' -> "ENTER"
            '\t' -> "TAB"
            ' ' -> "SPACE"
            else -> null
        }?.let(::keyCode)
        if (direct != null) return CharacterKey(direct, false)

        shiftedSymbolScans[character]?.let { return CharacterKey(it, true) }
        if (character in 'A'..'Z') {
            return keyCode(character.toString())?.let { CharacterKey(it, true) }
        }
        plainSymbolScans[character]?.let { return CharacterKey(it, false) }
        return keyCode(character.toString())?.let { CharacterKey(it, false) }
    }

    fun orderedModifiers(modifiers: List<String>): List<Int>? {
        if (modifiers.any { it !in modifierScans }) return null
        return modifierScans.mapNotNull { (name, scan) -> scan.takeIf { name in modifiers } }
    }
}
