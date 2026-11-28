package com.rdp.sync.ui.designsystem.tokens

import androidx.compose.animation.core.CubicBezierEasing

object SDeckMotion {
    const val Fast = 100
    const val Short = 150
    const val Medium = 200
    const val Long = 300
    
    val EaseOut = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
    val EaseIn = CubicBezierEasing(0.7f, 0f, 0.84f, 0f)
}
