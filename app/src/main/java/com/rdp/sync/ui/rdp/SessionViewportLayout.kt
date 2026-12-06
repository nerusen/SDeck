package com.rdp.sync.ui.rdp

import android.os.Build
import android.view.View
import android.view.ViewTreeObserver
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import kotlin.math.roundToInt

/**
 * Full-window session layout with Magnetic Edge-Docked HUD & optional IME Quick-Bar.
 * Neither the edge HUD nor the IME Quick-Bar ever alters the logical DISP resolution.
 * The full-window loading overlay is used only while disconnected; active desktop hit-testing remains native.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SessionViewportLayout(
    onLogicalViewport: (IntSize) -> Unit,
    fullscreen: Boolean = false,
    hudDockState: HudDockState? = null,
    keyboardViewportMode: String = "RESIZE",
    compatImeBottomPx: Int = 0,
    onLocalDesktopSize: (IntSize) -> Unit = {},
    header: @Composable () -> Unit,
    desktop: @Composable () -> Unit,
    windowOverlay: @Composable () -> Unit = {},
    windowOverlayVisible: Boolean = false,
    toolbar: @Composable () -> Unit,
    imeQuickBar: @Composable () -> Unit = {},
    imeControls: @Composable () -> Unit
) {
    val host = LocalView.current
    val composeSafe = WindowInsets.systemBarsIgnoringVisibility.union(WindowInsets.displayCutout)
    val composeFullscreenSafe = WindowInsets.displayCutout.union(WindowInsets.captionBar)
    val composeVisibleSafe = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    val composeIme = WindowInsets.ime
    val composeStatus = WindowInsets.statusBars
    val composeNavigation = WindowInsets.navigationBars
    val root = host.rootView
    var rootSize by remember(root) { mutableStateOf(IntSize(root.width, root.height)) }
    val legacyHideMask = View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
    var legacyUiVisibility by remember(root) { mutableIntStateOf(root.windowSystemUiVisibility and legacyHideMask) }
    var layoutOrigin by remember(root) { mutableStateOf(IntOffset.Zero) }
    var floatingChromeActive by remember { mutableStateOf(fullscreen) }
    val rootLocation = remember { IntArray(2) }

    DisposableEffect(root) {
        val listener = View.OnLayoutChangeListener { _, left, top, right, bottom, _, _, _, _ ->
            rootSize = IntSize(right - left, bottom - top)
        }
        root.addOnLayoutChangeListener(listener)
        val observer = root.viewTreeObserver
        val visibilityListener = ViewTreeObserver.OnPreDrawListener {
            val flags = root.windowSystemUiVisibility and legacyHideMask
            if (flags != legacyUiVisibility) legacyUiVisibility = flags
            true
        }
        if (Build.VERSION.SDK_INT < 30) observer.addOnPreDrawListener(visibilityListener)
        onDispose {
            root.removeOnLayoutChangeListener(listener)
            if (Build.VERSION.SDK_INT < 30 && observer.isAlive) observer.removeOnPreDrawListener(visibilityListener)
        }
    }

    Layout(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned {
                val position = it.positionInWindow()
                root.getLocationInWindow(rootLocation)
                layoutOrigin = IntOffset(
                    position.x.roundToInt() - rootLocation[0],
                    position.y.roundToInt() - rootLocation[1]
                )
            },
        content = {
                Box(Modifier.inactiveChrome(floatingChromeActive || windowOverlayVisible)) { header() }
            Box { desktop() }
                Box(Modifier.inactiveChrome(floatingChromeActive || windowOverlayVisible)) { toolbar() }
                Box(Modifier.inactiveChrome(!floatingChromeActive || windowOverlayVisible)) { imeControls() }
            Box(
                Modifier
                    .then(
                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
                            Modifier.offset { IntOffset(0, -compatImeBottomPx) }
                        } else {
                            Modifier
                        }
                    )
                    .zIndex(2f)
            ) { imeQuickBar() }
            Box(Modifier.zIndex(3f)) { windowOverlay() }
        }
    ) { children, constraints ->
        val originX = layoutOrigin.x
        val originY = layoutOrigin.y
        val logicalInsets = if (fullscreen) composeFullscreenSafe else composeSafe
        val fallbackSafe = SessionSafeInsets(
            logicalInsets.getLeft(this, layoutDirection),
            logicalInsets.getTop(this),
            logicalInsets.getRight(this, layoutDirection),
            logicalInsets.getBottom(this)
        )
        val fallbackVisibleSafe = SessionSafeInsets(
            composeVisibleSafe.getLeft(this, layoutDirection),
            composeVisibleSafe.getTop(this),
            composeVisibleSafe.getRight(this, layoutDirection),
            composeVisibleSafe.getBottom(this)
        )
        val insets = ViewCompat.getRootWindowInsets(host)
        val logicalTypes = WindowInsetsCompat.Type.displayCutout() or
            if (fullscreen) WindowInsetsCompat.Type.captionBar() else WindowInsetsCompat.Type.systemBars()
        val platformSafe = insets?.getInsetsIgnoringVisibility(logicalTypes)
        val safe = platformSafe?.let { SessionSafeInsets(it.left, it.top, it.right, it.bottom) } ?: fallbackSafe
        val visibleSafe = if (Build.VERSION.SDK_INT < 30) {
            val status = insets?.getInsets(WindowInsetsCompat.Type.statusBars())?.let {
                SessionSafeInsets(it.left, it.top, it.right, it.bottom)
            } ?: SessionSafeInsets(
                composeStatus.getLeft(this, layoutDirection),
                composeStatus.getTop(this),
                composeStatus.getRight(this, layoutDirection),
                composeStatus.getBottom(this)
            )
            val navigation = insets?.getInsets(WindowInsetsCompat.Type.navigationBars())?.let {
                SessionSafeInsets(it.left, it.top, it.right, it.bottom)
            } ?: SessionSafeInsets(
                composeNavigation.getLeft(this, layoutDirection),
                composeNavigation.getTop(this),
                composeNavigation.getRight(this, layoutDirection),
                composeNavigation.getBottom(this)
            )
            val permanent = insets?.getInsetsIgnoringVisibility(
                WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.captionBar()
            )?.let {
                SessionSafeInsets(it.left, it.top, it.right, it.bottom)
            } ?: SessionSafeInsets(
                composeFullscreenSafe.getLeft(this, layoutDirection),
                composeFullscreenSafe.getTop(this),
                composeFullscreenSafe.getRight(this, layoutDirection),
                composeFullscreenSafe.getBottom(this)
            )
            SessionInsetPolicy.visibleInsets(Build.VERSION.SDK_INT, legacyUiVisibility, status, navigation, permanent)
        } else {
            insets?.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
                ?.let { SessionSafeInsets(it.left, it.top, it.right, it.bottom) }
                ?: fallbackVisibleSafe
        }
        val localSafe = if (fullscreen) visibleSafe else safe
        val stableControlSafe = insets?.getInsetsIgnoringVisibility(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
        )?.let {
            SessionSafeInsets(it.left, it.top, it.right, it.bottom)
        } ?: SessionSafeInsets(
            composeSafe.getLeft(this, layoutDirection),
            composeSafe.getTop(this),
            composeSafe.getRight(this, layoutDirection),
            composeSafe.getBottom(this)
        )
        val detectedIme = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            compatImeBottomPx
        } else {
            val animatedIme = composeIme.getBottom(this)
            if (animatedIme > 0) animatedIme else insets?.getInsets(WindowInsetsCompat.Type.ime())?.bottom ?: 0
        }
        val ime = if (keyboardViewportMode == "FIXED_SCROLLABLE") 0 else detectedIme
        val windowWidth = rootSize.width.takeIf { it > 0 } ?: (constraints.maxWidth + originX)
        val windowHeight = rootSize.height.takeIf { it > 0 } ?: (constraints.maxHeight + originY)
        val base = SessionViewportGeometry.calculate(
            windowWidth,
            windowHeight,
            constraints.maxWidth,
            constraints.maxHeight,
            originX,
            originY,
            safe,
            ime,
            0,
            0,
            fullscreen,
            localSafe
        )
        val chromeConstraints = Constraints(
            minWidth = base.width,
            maxWidth = base.width,
            maxHeight = base.logicalDesktopHeight
        )
        val headerPlaceable = children[0].measure(chromeConstraints)
        val toolbarPlaceable = children[2].measure(chromeConstraints)
        val controlsPlaceable = children[3].measure(chromeConstraints.copy(minWidth = 0))
        val quickBarPlaceable = children[4].measure(chromeConstraints.copy(minWidth = 0))
        val windowOverlayPlaceable = children[5].measure(Constraints.fixed(constraints.maxWidth, constraints.maxHeight))
        val geometry = SessionViewportGeometry.calculate(
            windowWidth,
            windowHeight,
            constraints.maxWidth,
            constraints.maxHeight,
            originX,
            originY,
            safe,
            ime,
            headerPlaceable.height,
            toolbarPlaceable.height,
            fullscreen,
            localSafe
        )
        floatingChromeActive = fullscreen || geometry.imeOccluded || detectedIme > 0
        val quickBarReserve = if (geometry.imeOccluded) quickBarPlaceable.height.coerceAtMost(geometry.localDesktopHeight / 3) else 0
        val effectiveLocalDesktopHeight = (geometry.localDesktopHeight - quickBarReserve).coerceAtLeast(0)
        val desktopPlaceable = children[1].measure(Constraints.fixed(geometry.width, effectiveLocalDesktopHeight))
        onLogicalViewport(IntSize(geometry.logicalDesktopWidth, geometry.logicalDesktopHeight))
        onLocalDesktopSize(IntSize(geometry.width, effectiveLocalDesktopHeight))

        layout(constraints.maxWidth, constraints.maxHeight) {
            desktopPlaceable.place(geometry.left, geometry.desktopTop)
            if (geometry.imeOccluded && quickBarPlaceable.height > 0) {
                quickBarPlaceable.place(geometry.left, geometry.desktopTop + effectiveLocalDesktopHeight)
            } else if (quickBarPlaceable.height > 0) {
                val aboveIme = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
                    constraints.maxHeight - quickBarPlaceable.height
                } else if (detectedIme > 0) {
                    windowHeight - detectedIme - originY - quickBarPlaceable.height
                } else {
                    constraints.maxHeight - quickBarPlaceable.height
                }
                val maxTop = (constraints.maxHeight - quickBarPlaceable.height).coerceAtLeast(0)
                quickBarPlaceable.place(geometry.left, aboveIme.coerceIn(0, maxTop))
            }
            if (fullscreen || geometry.imeOccluded || detectedIme > 0) {
                val cs = SessionInsetPolicy.controlInsets(Build.VERSION.SDK_INT, fullscreen, stableControlSafe, localSafe)
                val safeLeft = maxOf(geometry.left, (cs.left - originX).coerceAtLeast(0))
                val safeRight = minOf(
                    geometry.left + geometry.width,
                    (windowWidth - cs.right - originX).coerceAtLeast(safeLeft)
                )
                val safeTop = maxOf(geometry.desktopTop, (cs.top - originY).coerceAtLeast(0))
                val bottomInset = maxOf(cs.bottom, detectedIme)
                val safeBottom = minOf(
                    geometry.desktopTop + effectiveLocalDesktopHeight,
                    (windowHeight - bottomInset - originY).coerceAtLeast(safeTop)
                )
                val availW = (safeRight - safeLeft - controlsPlaceable.width).coerceAtLeast(0)
                val availH = (safeBottom - safeTop - controlsPlaceable.height).coerceAtLeast(0)

                if (hudDockState != null) {
                    val baseX = if (hudDockState.dockRight) safeLeft + availW else safeLeft
                    val baseY = safeTop + (availH * hudDockState.verticalFraction).roundToInt()
                    val x = (baseX + hudDockState.dragOffsetX.roundToInt()).coerceIn(safeLeft, safeLeft + availW)
                    val y = (baseY + hudDockState.dragOffsetY.roundToInt()).coerceIn(safeTop, safeTop + availH)
                    controlsPlaceable.place(x, y)
                } else {
                    controlsPlaceable.place(
                        safeLeft + availW,
                        safeTop + (availH * 0.28f).roundToInt()
                    )
                }
            } else {
                headerPlaceable.place(geometry.left, geometry.top)
                toolbarPlaceable.place(geometry.left, geometry.desktopTop + geometry.localDesktopHeight)
            }
            windowOverlayPlaceable.place(0, 0)
        }
    }
}

private fun Modifier.inactiveChrome(inactive: Boolean): Modifier =
    if (inactive) clearAndSetSemantics { }.focusProperties { canFocus = false } else this
