package com.rdp.sync.ui.rdp

import android.graphics.Rect
import android.os.Build
import android.view.ViewTreeObserver
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

internal data class CompatImeState(
    val bottomPx: Int,
    val isKeyboardVisible: Boolean
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun rememberCompatImeState(isSoftKeyboardVisible: Boolean): CompatImeState {
    val density = LocalDensity.current
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val imeBottomPx = WindowInsets.ime.getBottom(density)
        return CompatImeState(
            bottomPx = imeBottomPx,
            isKeyboardVisible = isSoftKeyboardVisible || imeBottomPx > 0
        )
    }

    val rootView = LocalView.current.rootView
    var compatImeBottomPx by remember(rootView) { mutableIntStateOf(0) }
    val visibilityThresholdPx = with(density) { 100.dp.roundToPx() }

    DisposableEffect(rootView, visibilityThresholdPx) {
        val visibleFrame = Rect()
        val observer = rootView.viewTreeObserver
        val listener = ViewTreeObserver.OnGlobalLayoutListener {
            rootView.getWindowVisibleDisplayFrame(visibleFrame)
            val navigationBarBottomPx = ViewCompat.getRootWindowInsets(rootView)
                ?.getInsetsIgnoringVisibility(WindowInsetsCompat.Type.navigationBars())
                ?.bottom ?: 0
            compatImeBottomPx = calculateCompatImeBottomPx(
                rootHeight = rootView.height,
                visibleFrameBottom = visibleFrame.bottom,
                navigationBarBottomPx = navigationBarBottomPx,
                visibilityThresholdPx = visibilityThresholdPx
            )
        }
        if (observer.isAlive) {
            observer.addOnGlobalLayoutListener(listener)
            listener.onGlobalLayout()
        }
        onDispose {
            if (observer.isAlive) observer.removeOnGlobalLayoutListener(listener)
        }
    }

    return CompatImeState(
        bottomPx = compatImeBottomPx,
        isKeyboardVisible = compatImeBottomPx > 0
    )
}

internal fun calculateCompatImeBottomPx(
    rootHeight: Int,
    visibleFrameBottom: Int,
    navigationBarBottomPx: Int,
    visibilityThresholdPx: Int
): Int {
    val occludedBottomPx =
        (rootHeight - visibleFrameBottom - navigationBarBottomPx).coerceAtLeast(0)
    return occludedBottomPx.takeIf { it > visibilityThresholdPx } ?: 0
}
