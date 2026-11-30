package com.rdp.sync.ui.rdp

import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Shared atomic modifier state between MagneticEdgeHud and RdpDesktopView.
 * When HUD latches a modifier, the DOWN scancode is sent immediately and this
 * state is set. When soft keyboard commits text, RdpDesktopView checks this state
 * and sends hardware scancodes instead of Unicode, then releases non-locked modifiers.
 */
class ModifierState {
    private val state = AtomicInteger(0)
    private val _ctrlActive = MutableStateFlow(false)
    private val _altActive = MutableStateFlow(false)
    private val _shiftActive = MutableStateFlow(false)
    private val _metaActive = MutableStateFlow(false)
    val ctrlActive: StateFlow<Boolean> = _ctrlActive.asStateFlow()
    val altActive: StateFlow<Boolean> = _altActive.asStateFlow()
    val shiftActive: StateFlow<Boolean> = _shiftActive.asStateFlow()
    val metaActive: StateFlow<Boolean> = _metaActive.asStateFlow()

    private fun syncFlows(value: Int) {
        _ctrlActive.value = (value and CTRL_MASK) != 0
        _altActive.value = (value and ALT_MASK) != 0
        _shiftActive.value = (value and SHIFT_MASK) != 0
        _metaActive.value = (value and META_MASK) != 0
    }
    
    var ctrlLatched: Boolean
        get() = (state.get() and CTRL_MASK) != 0
        set(value) { state.getAndUpdate { if (value) it or CTRL_MASK else it and CTRL_MASK.inv() }; syncFlows(state.get()) }
    
    var altLatched: Boolean
        get() = (state.get() and ALT_MASK) != 0
        set(value) { state.getAndUpdate { if (value) it or ALT_MASK else it and ALT_MASK.inv() }; syncFlows(state.get()) }
    
    var shiftLatched: Boolean
        get() = (state.get() and SHIFT_MASK) != 0
        set(value) { state.getAndUpdate { if (value) it or SHIFT_MASK else it and SHIFT_MASK.inv() }; syncFlows(state.get()) }
    
    var metaLatched: Boolean
        get() = (state.get() and META_MASK) != 0
        set(value) { state.getAndUpdate { if (value) it or META_MASK else it and META_MASK.inv() }; syncFlows(state.get()) }
    
    val hasModifiers: Boolean get() = state.get() != 0

    fun isLatched(mask: Int): Boolean = (state.get() and mask) != 0
    fun isLocked(mask: Int): Boolean = (state.get() and (mask shl 4)) != 0

    fun tap(mask: Int): Boolean {
        while (true) {
            val current = state.get()
            val active = (current and mask) != 0
            val updated = if (active) current and mask.inv() else current or mask
            if (state.compareAndSet(current, updated)) {
                syncFlows(updated)
                return (updated and mask) != 0
            }
        }
    }

    fun releaseLatched(mask: Int) {
        state.getAndUpdate { it and mask.inv() }
        syncFlows(state.get())
    }
    
    fun releaseAll() { state.set(0); syncFlows(0) }
    
    companion object {
        private const val CTRL_MASK = 1 shl 0
        private const val ALT_MASK = 1 shl 1
        private const val SHIFT_MASK = 1 shl 2
        private const val META_MASK = 1 shl 3
        const val CTRL = CTRL_MASK
        const val ALT = ALT_MASK
        const val SHIFT = SHIFT_MASK
        const val META = META_MASK
    }
}
