package com.rdp.sync.ui.rdp

import java.util.concurrent.atomic.AtomicInteger

/**
 * Shared atomic modifier state between MagneticEdgeHud and RdpDesktopView.
 * When HUD latches a modifier, the DOWN scancode is sent immediately and this
 * state is set. When soft keyboard commits text, RdpDesktopView checks this state
 * and sends hardware scancodes instead of Unicode, then releases non-locked modifiers.
 */
class ModifierState {
    private val state = AtomicInteger(0)
    
    var ctrlLatched: Boolean
        get() = (state.get() and CTRL_MASK) != 0
        set(value) { if (value) state.getAndUpdate { it or CTRL_MASK } else state.getAndUpdate { it and CTRL_MASK.inv() } }
    
    var altLatched: Boolean
        get() = (state.get() and ALT_MASK) != 0
        set(value) { if (value) state.getAndUpdate { it or ALT_MASK } else state.getAndUpdate { it and ALT_MASK.inv() } }
    
    var shiftLatched: Boolean
        get() = (state.get() and SHIFT_MASK) != 0
        set(value) { if (value) state.getAndUpdate { it or SHIFT_MASK } else state.getAndUpdate { it and SHIFT_MASK.inv() } }
    
    var metaLatched: Boolean
        get() = (state.get() and META_MASK) != 0
        set(value) { if (value) state.getAndUpdate { it or META_MASK } else state.getAndUpdate { it and META_MASK.inv() } }
    
    val hasModifiers: Boolean get() = state.get() != 0
    
    fun releaseAll() { state.set(0) }
    
    companion object {
        private const val CTRL_MASK = 1 shl 0
        private const val ALT_MASK = 1 shl 1
        private const val SHIFT_MASK = 1 shl 2
        private const val META_MASK = 1 shl 3
    }
}
