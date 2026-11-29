package com.rdp.sync.ui.rdp

/** Keep unfinished IME composition local; only committed text reaches Windows. */
class RemoteImeBuffer(
    private val sendText: (String) -> Unit, 
    private val sendKey: (Int) -> Unit,
    private val sendScancode: (Int, Boolean) -> Unit = { _, _ -> },
    private val hasModifiers: () -> Boolean = { false }
) {
    var composing = ""
        private set
    fun compose(text: String) { composing = text }
    fun commit(text: String) { 
        composing = ""
        if (text.isEmpty()) return
        
        // If modifiers are latched, convert to hardware scancodes for Windows shortcuts
        if (hasModifiers()) {
            text.forEach { char ->
                val scancode = charToScancode(char)
                if (scancode != null) {
                    sendScancode(scancode, true)
                    sendScancode(scancode, false)
                } else {
                    sendText(char.toString())
                }
            }
        } else {
            sendText(text)
        }
    }
    fun finish() { val text = composing; composing = ""; if (text.isNotEmpty()) sendText(text) }
    fun clear() { composing = "" }
    fun deleteCodeUnits(before: Int, after: Int) = delete(before, after, false)
    fun deleteCodePoints(before: Int, after: Int) = delete(before, after, true)
    private fun delete(before: Int, after: Int, codePoints: Boolean) {
        if (composing.isNotEmpty()) {
            var end = if (codePoints) {
                val points = composing.codePointCount(0, composing.length)
                composing.offsetByCodePoints(0, (points - before.coerceAtLeast(0)).coerceAtLeast(0))
            } else (composing.length - before.coerceAtLeast(0)).coerceAtLeast(0)
            // Do not retain half a surrogate even if a broken IME splits it.
            if (end > 0 && end < composing.length && composing[end - 1].isHighSurrogate() && composing[end].isLowSurrogate()) end--
            composing = composing.substring(0, end)
        } else repeat(before.coerceIn(0, 1000)) { sendKey(0x0E) }
        repeat(after.coerceIn(0, 1000)) { sendKey(0xE053) }
    }
    
    private fun charToScancode(char: Char): Int? = when (char.lowercaseChar()) {
        'a' -> 0x1E; 'b' -> 0x30; 'c' -> 0x2E; 'd' -> 0x20; 'e' -> 0x12; 'f' -> 0x21
        'g' -> 0x22; 'h' -> 0x23; 'i' -> 0x17; 'j' -> 0x24; 'k' -> 0x25; 'l' -> 0x26
        'm' -> 0x32; 'n' -> 0x31; 'o' -> 0x18; 'p' -> 0x19; 'q' -> 0x10; 'r' -> 0x13
        's' -> 0x1F; 't' -> 0x14; 'u' -> 0x16; 'v' -> 0x2F; 'w' -> 0x11; 'x' -> 0x2D
        'y' -> 0x15; 'z' -> 0x2C
        '0' -> 0x0B; '1' -> 0x02; '2' -> 0x03; '3' -> 0x04; '4' -> 0x05
        '5' -> 0x06; '6' -> 0x07; '7' -> 0x08; '8' -> 0x09; '9' -> 0x0A
        ' ' -> 0x39; '-' -> 0x0C; '=' -> 0x0D; '[' -> 0x1A; ']' -> 0x1B; '\\' -> 0x2B
        ';' -> 0x27; '\'' -> 0x28; ',' -> 0x33; '.' -> 0x34; '/' -> 0x35; '`' -> 0x29
        else -> null
    }
}
