package com.rdp.sync.ui.rdp

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.Choreographer
import android.view.HapticFeedbackConstants
import android.view.InputDevice
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.inputmethod.BaseInputConnection
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedText
import android.view.inputmethod.ExtractedTextRequest
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import com.rdp.sync.R
import com.rdp.sync.network.InertialScroll
import com.rdp.sync.network.KeyboardShortcutScancodes
import com.rdp.sync.network.RdpConnector
import com.rdp.sync.network.RdpInputDispatcher
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * 120Hz LTPO-ready desktop surface with a virtual cursor, native touch gestures,
 * double-tap-and-drag, density-normalized two-finger scroll/right-click,
 * and full Chinese IME composition.
 */
@SuppressLint("ViewConstructor")
class RdpDesktopView(
    context: Context,
    private val input: RdpInputDispatcher,
    private val modifierState: ModifierState,
    private val onSoftKeyboardVisibilityChanged: (Boolean) -> Unit = {},
    private var twoFingerTapAction: String = "RIGHT_CLICK"
) : View(context), Choreographer.FrameCallback {
    data class ImeDiagnostic(
        val connection: Long,
        val operation: String,
        val argumentLength: Int,
        val composingBefore: Int,
        val composingAfter: Int
    )

    private var imeConnectionSequence = 0L
    private var imeDiagnosticCount = 0
    var imeDiagnosticDropped = 0
        private set
    var imeDiagnosticObserver: ((ImeDiagnostic) -> Unit)? = null
        set(value) {
            field = value
            imeDiagnosticCount = 0
            imeDiagnosticDropped = 0
        }

    private fun releaseActiveModifiers() {
        if (modifierState.isLatched(ModifierState.CTRL)) input.enqueueKey(0x1D, false)
        if (modifierState.isLatched(ModifierState.ALT)) input.enqueueKey(0x38, false)
        if (modifierState.isLatched(ModifierState.SHIFT)) input.enqueueKey(0x2A, false)
        if (modifierState.isLatched(ModifierState.META)) input.enqueueKey(0xE05B, false)
        modifierState.releaseAll()
    }

    private fun traceIme(connection: Long, operation: String, argumentLength: Int, before: Int, after: Int) {
        val observer = imeDiagnosticObserver ?: return
        if (imeDiagnosticCount >= 128) {
            imeDiagnosticDropped++
            return
        }
        imeDiagnosticCount++
        runCatching { observer(ImeDiagnostic(connection, operation, argumentLength, before, after)) }
    }

    private val density = resources.displayMetrics.density.coerceAtLeast(1f)
    private val pointerTwoFingerWheelScale = 3.5f / density
    private val viewport = ViewportTransform()
    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val cursorBitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val cursorFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }
    private val cursorOutlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(225, 15, 23, 42)
        style = Paint.Style.STROKE
        strokeWidth = 1.6f * density
        strokeJoin = Paint.Join.ROUND
    }
    private val cursorDragDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(45, 212, 191)
        style = Paint.Style.FILL
    }
    private val ripplePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(125, 219, 201)
        style = Paint.Style.STROKE
        strokeWidth = 2f * density
    }
    private val cursorPath = Path()
    private var bitmap: Bitmap? = null
    private var serverCursor = RdpConnector.cursorSnapshot()
    private var logicalViewportWidth = 0
    private var logicalViewportHeight = 0
    private var lastInputTarget: ViewportTransform.Point? = null
    private val framePacer = FramePacer()
    private var panelMaxFps = 60
    private var pendingCopyNanos = 0L
    private var pendingFrame = false
    private var lastOutboundFrameNanos = 0L
    private var pendingPointerMove: ViewportTransform.Point? = null
    private var pendingPointerButton = 0
    private var pendingHorizontalWheel = 0
    private var pendingVerticalWheel = 0
    private var pendingHorizontalWheelTarget = ViewportTransform.Point(0f, 0f)
    private var pendingVerticalWheelTarget = ViewportTransform.Point(0f, 0f)
    private var frameFling: InertialScroll? = null
    private var flingRunnable: Runnable? = null
    private var lastFlingTimeMs = 0L
    private var running = false
    private var pointerMode = false
    private var isSoftKeyboardVisible = false
    private var cursorX = 0f
    private var cursorY = 0f
    private var lastLocalPointerMotionNanos = Long.MIN_VALUE
    private var rippleX = 0f
    private var rippleY = 0f
    private var rippleStartNanos = 0L

    private var primaryId = -1
    private val trackpadSensitivity = 1f
    private var twoFingerDownTime = 0L
    private var twoFingerMoved = false
    private var twoFingerPinching = false
    private var keyboardManualPan = false
    private var scrollVelocityX = 0f
    private var scrollVelocityY = 0f
    private var scrollRemainderX = 0f
    private var scrollRemainderY = 0f
    private var lastScrollEventTime = 0L
    private var lastX = 0f
    private var lastY = 0f
    private var downX = 0f
    private var downY = 0f
    private var lastPointerTapUpTime = Long.MIN_VALUE
    private var lastPointerTapX = 0f
    private var lastPointerTapY = 0f
    private var mouseDragging = false
    private enum class MouseDragMode { NONE, SELECT, FREE_LEFT_BUTTON_DRAG }
    private var mouseDragMode = MouseDragMode.NONE
    private var primaryDownTarget = ViewportTransform.Point(0f, 0f)
    private var fixedKeyboardViewport = false
    private var imeHeightPx = 0
    private var cursorFollowPaused = false
    private var mouseButtons = 0
    private val unicodeKeys = mutableSetOf<Int>()
    private var deadAccent = 0
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
    private val scrollAxisLock = ScrollAxisLock(6f * density)
    private var twoFingerScrollSensitivity = 2.2f
    private var rightClickTriggerMode = "ON_HOLD"
    private var rightClickHoldDelayMs = 450
    private var zoomLocked = true
    private val mainHandler = Handler(Looper.getMainLooper())
    private var holdTimerRunnable: Runnable? = null
    private var pendingSingleClickRunnable: Runnable? = null
    private var doubleTapHoldRunnable: Runnable? = null
    private var isHoldArmed = false
    private var secondTapDownTime = 0L
    private var initialMidX = 0f
    private var initialMidY = 0f
    private var lastMidX = 0f
    private var lastMidY = 0f
    private var initialSpan = 0f
    private var lastSpan = 0f
    private var threeFingerDownTime = 0L
    private var threeFingerStartY = 0f
    private var threeFingerTriggered = false
    private var isLeftMouseDown = false
    private var touchEventCount = 0L
    private var mouseToolEventCount = 0L
    private var lastTouchSource = 0
    private var lastTouchToolType = MotionEvent.TOOL_TYPE_UNKNOWN

    private enum class GesturePhase {
        IDLE,
        PENDING_SINGLE,
        TRACKPAD_MOVE,
        DIRECT_TOUCH_DRAG,
        SELECT_DRAG,
        HOLD_ARMED,
        PENDING_DOUBLE_TAP,
        FREE_LEFT_DRAG,
        TWO_FINGER_ACTIVE,
        THREE_FINGER_SWIPE,
        CONSUMED_UNTIL_ALL_UP
    }
    private var gesturePhase = GesturePhase.IDLE

    init {
        isFocusable = false
        isFocusableInTouchMode = false
        contentDescription = "远程桌面，单指触摸，双指缩放和平移"
        setBackgroundColor(Color.BLACK)
        keepScreenOn = true
    }

    fun setPointerMode(enabled: Boolean) {
        if (pointerMode == enabled) return
        cancelGesture()
        pointerMode = enabled
        contentDescription = if (enabled) "远程桌面，触控板模式" else "远程桌面，直接触摸模式"
        invalidate()
    }

    fun setTwoFingerTapAction(action: String) {
        twoFingerTapAction = if (action == "KEYBOARD") "KEYBOARD" else "RIGHT_CLICK"
    }

    fun setGestureSettings(sensitivity: Float, triggerMode: String, holdDelayMs: Int, zoomLock: Boolean) {
        twoFingerScrollSensitivity = sensitivity.coerceIn(0.5f, 4.0f)
        rightClickTriggerMode = if (triggerMode == "ON_RELEASE") "ON_RELEASE" else "ON_HOLD"
        rightClickHoldDelayMs = holdDelayMs.coerceIn(250, 1000)
        zoomLocked = zoomLock
    }

    fun setZoomLocked(locked: Boolean) {
        zoomLocked = locked
    }

    fun setKeyboardViewportState(fixed: Boolean, keyboardHeightPx: Int) {
        val previouslyVisible = imeHeightPx > 0
        fixedKeyboardViewport = fixed
        imeHeightPx = keyboardHeightPx.coerceAtLeast(0)
        if (!fixed || imeHeightPx == 0 || !previouslyVisible) {
            cursorFollowPaused = false
        }
        if (!fixed) {
            viewport.clearPanYBounds()
        }
        invalidate()
    }

    fun resetZoom() {
        viewport.reset()
        invalidate()
    }

    fun setLogicalViewport(width: Int, height: Int) {
        if (width <= 0 || height <= 0 || (width == logicalViewportWidth && height == logicalViewportHeight)) return
        logicalViewportWidth = width
        logicalViewportHeight = height
        cancelGesture()
        updateViewport(keepInputTargetVisible = true)
        invalidate()
    }

    fun viewportSnapshot(): ViewportTransform.Snapshot = viewport.snapshot()

    fun gestureInputDiagnostics(): String =
        "touch-events=$touchEventCount mouse-tool-events=$mouseToolEventCount " +
            "last-source=0x%08X last-tool=$lastTouchToolType phase=$gesturePhase"
                .format(lastTouchSource)

    fun showKeyboard() {
        isSoftKeyboardVisible = true
        onSoftKeyboardVisibilityChanged(true)
        isFocusable = true
        isFocusableInTouchMode = true
        requestFocus()
        (context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
            .showSoftInput(this, InputMethodManager.SHOW_IMPLICIT)
    }

    fun hideKeyboard() {
        isSoftKeyboardVisible = false
        onSoftKeyboardVisibilityChanged(false)
        isFocusable = false
        isFocusableInTouchMode = false
        clearFocus()
        (context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
            .hideSoftInputFromWindow(windowToken, 0)
    }

    fun getCurrentFrameBitmap(): Bitmap? = bitmap

    fun clearFrame() {
        cancelGesture()
        bitmap = null
        cursorX = 0f
        cursorY = 0f
        lastInputTarget = null
        serverCursor = RdpConnector.cursorSnapshot()
        viewport.reset()
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        panelMaxFps = (display?.refreshRate?.roundToInt() ?: 60).coerceIn(60, 144)
        running = true
        RdpConnector.setSurfaceAvailable(true)
        Choreographer.getInstance().postFrameCallback(this)
    }

    override fun onDetachedFromWindow() {
        running = false
        Choreographer.getInstance().removeFrameCallback(this)
        RdpConnector.setSurfaceAvailable(false)
        cancelGesture()
        super.onDetachedFromWindow()
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        if (hasWindowFocus && !isSoftKeyboardVisible) {
            clearFocus()
            (context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                .hideSoftInputFromWindow(windowToken, 0)
        } else if (!hasWindowFocus) {
            cancelGesture()
        }
    }

    private fun updateKeyboardCursorPan() {
        if (!fixedKeyboardViewport || width <= 0 || height <= 0 || viewport.remoteHeight <= 0) return
        val currentPan = viewport.panY
        if (imeHeightPx <= 0) {
            val maxPan = ((viewport.remoteHeight * viewport.scale - height) / 2f).coerceAtLeast(0f)
            viewport.setPanY(currentPan, -maxPan, maxPan)
            if (abs(currentPan) > 0.5f) {
                val target = currentPan * 0.72f
                viewport.setPanY(target, -maxPan, maxPan)
                invalidate()
            } else if (currentPan != 0f) {
                viewport.setPanY(0f, -maxPan, maxPan)
                invalidate()
            }
            return
        }
        if (cursorFollowPaused) return
        val maxPanUp = keyboardMaxPanUp()
        viewport.setPanY(viewport.panY, -maxPanUp, 0f)
        val marginTop = 16f * density
        val marginBottom = 28f * density
        val visibleBottom = (height - imeHeightPx - marginBottom).coerceAtLeast(marginTop)
        val cursorScreenY = viewport.toScreen(cursorX, cursorY).y
        val adjustment = when {
            cursorScreenY > visibleBottom -> visibleBottom - cursorScreenY
            cursorScreenY < marginTop -> marginTop - cursorScreenY
            else -> 0f
        }
        if (adjustment == 0f) return
        val boundedCurrentPan = viewport.panY
        val targetPan = (boundedCurrentPan + adjustment).coerceIn(-maxPanUp, 0f)
        val nextPan = boundedCurrentPan + (targetPan - boundedCurrentPan) * 0.42f
        viewport.setPanY(nextPan, -maxPanUp, 0f)
        invalidate()
    }

    private fun keyboardMaxPanUp(): Float {
        val baseOffsetY = (height - viewport.remoteHeight * viewport.scale) / 2f
        return (baseOffsetY + viewport.remoteHeight * viewport.scale -
            (height - imeHeightPx)).coerceAtLeast(0f)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        cancelGesture()
        updateViewport(keepInputTargetVisible = true)
    }

    private fun updateViewport(keepInputTargetVisible: Boolean = false) {
        val frame = bitmap ?: return
        viewport.update(width, height, frame.width, frame.height, width, height)
        if (keepInputTargetVisible) {
            lastInputTarget?.let { viewport.ensureVisible(it, 16f * density) }
        }
        cursorX = cursorX.coerceIn(0f, (frame.width - 1).toFloat())
        cursorY = cursorY.coerceIn(0f, (frame.height - 1).toFloat())
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!running) return
        if (lastOutboundFrameNanos == 0L || frameTimeNanos - lastOutboundFrameNanos >= 16_000_000L) {
            flushPendingOutboundInput()
            lastOutboundFrameNanos = frameTimeNanos
        }
        val latestCursor = RdpConnector.cursorSnapshot()
        if (latestCursor.revision != serverCursor.revision) {
            serverCursor = latestCursor
            val localMotionIsRecent = lastLocalPointerMotionNanos != Long.MIN_VALUE &&
                System.nanoTime() - lastLocalPointerMotionNanos < 250_000_000L
            if (latestCursor.positionReceived && !localMotionIsRecent) {
                cursorX = latestCursor.desktopX.coerceIn(0f, (viewport.remoteWidth - 1).toFloat())
                cursorY = latestCursor.desktopY.coerceIn(0f, (viewport.remoteHeight - 1).toFloat())
                cursorFollowPaused = false
            }
            invalidate()
        }
        updateKeyboardCursorPan()
        if (isShown && windowVisibility == VISIBLE &&
            framePacer.shouldPoll(frameTimeNanos, RdpConnector.targetFrameRate(), panelMaxFps)
        ) {
            if (!RdpConnector.isConnected()) {
                if (bitmap != null) clearFrame()
            } else {
                val started = System.nanoTime()
                val frame = RdpConnector.pollFrameBitmap()
                if (frame != null) {
                    pendingCopyNanos = System.nanoTime() - started
                    pendingFrame = true
                    val previous = bitmap
                    if (previous == null) {
                        cursorX = frame.bitmap.width / 2f
                        cursorY = frame.bitmap.height / 2f
                    }
                    val resized = previous != null &&
                        (previous.width != frame.bitmap.width || previous.height != frame.bitmap.height)
                    if (resized) {
                        cancelGesture()
                        viewport.reset()
                    }
                    bitmap = frame.bitmap
                    updateViewport(keepInputTargetVisible = resized)
                    invalidate()
                } else if (rippleStartNanos != 0L) {
                    invalidate()
                }
            }
        }
        Choreographer.getInstance().postFrameCallback(this)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.BLACK)
        val frame = bitmap ?: return
        val started = System.nanoTime()
        val transform = viewport.snapshot()
        val baseScale = transform.scale
        bitmapPaint.isFilterBitmap = abs(baseScale - 1f) > 0.01f
        canvas.save()
        canvas.translate(transform.left, transform.top)
        canvas.scale(baseScale, baseScale)
        RdpConnector.withFrameLock { canvas.drawBitmap(frame, 0f, 0f, bitmapPaint) }

        val cursor = serverCursor
        if (cursor.visible) {
            val desktopX = cursorX
            val desktopY = cursorY
            when {
                cursor.bitmap != null && !cursor.useDefaultCursor ->
                    canvas.drawBitmap(
                        cursor.bitmap,
                        desktopX - cursor.hotSpotX,
                        desktopY - cursor.hotSpotY,
                        cursorBitmapPaint
                    )
                cursor.useDefaultCursor && !cursor.hasServerBitmap ->
                    drawVectorArrowCursor(canvas, desktopX, desktopY)
            }
        }
        canvas.restore()

        if (rippleStartNanos != 0L) {
            val elapsedMs = (System.nanoTime() - rippleStartNanos) / 1_000_000f
            if (elapsedMs in 0f..180f) {
                val progress = elapsedMs / 180f
                ripplePaint.alpha = ((1f - progress) * 185f).roundToInt().coerceIn(0, 255)
                canvas.drawCircle(rippleX, rippleY, (6f + 16f * progress) * density, ripplePaint)
                postInvalidateOnAnimation()
            } else {
                rippleStartNanos = 0L
            }
        }

        if (pendingFrame) {
            RdpConnector.recordRenderedFrame(pendingCopyNanos, System.nanoTime() - started)
            pendingFrame = false
        }
    }

    private fun drawVectorArrowCursor(canvas: Canvas, tipX: Float, tipY: Float) {
        val s = density / viewport.scale
        cursorPath.reset()
        cursorPath.moveTo(tipX, tipY)
        cursorPath.lineTo(tipX, tipY + 17.5f * s)
        cursorPath.lineTo(tipX + 4.6f * s, tipY + 13.5f * s)
        cursorPath.lineTo(tipX + 7.8f * s, tipY + 20.5f * s)
        cursorPath.lineTo(tipX + 10.4f * s, tipY + 19.3f * s)
        cursorPath.lineTo(tipX + 7.2f * s, tipY + 12.3f * s)
        cursorPath.lineTo(tipX + 12.8f * s, tipY + 12.3f * s)
        cursorPath.close()
        canvas.drawPath(cursorPath, cursorOutlinePaint)
        canvas.drawPath(cursorPath, cursorFillPaint)
        if (mouseDragging) {
            canvas.drawCircle(tipX + 12f * s, tipY + 4f * s, 3.5f * s, cursorDragDotPaint)
        }
    }

    private fun triggerTapRipple(screenX: Float, screenY: Float) {
        rippleX = screenX
        rippleY = screenY
        rippleStartNanos = System.nanoTime()
        invalidate()
    }

    private fun resolveTargetDesktopPoint(touchX: Float, touchY: Float): Pair<Int, Int> {
        val width = viewport.remoteWidth.coerceAtLeast(1)
        val height = viewport.remoteHeight.coerceAtLeast(1)
        val point = if (pointerMode) {
            ViewportTransform.Point(cursorX.roundToInt().toFloat(), cursorY.roundToInt().toFloat())
        } else {
            viewport.toRemote(touchX, touchY, clamp = true) ?: ViewportTransform.Point(cursorX, cursorY)
        }
        val x = point.x.roundToInt().coerceIn(0, width - 1)
        val y = point.y.roundToInt().coerceIn(0, height - 1)
        if (!pointerMode) {
            cursorX = x.toFloat()
            cursorY = y.toFloat()
            cursorFollowPaused = false
            lastLocalPointerMotionNanos = System.nanoTime()
            postInvalidateOnAnimation()
        }
        return x to y
    }

    private fun desktopPoint(point: Pair<Int, Int>) =
        ViewportTransform.Point(point.first.toFloat(), point.second.toFloat())

    private fun queuePointerMove(target: ViewportTransform.Point, button: Int = 0) {
        cancelFrameFling()
        pendingPointerMove = target
        pendingPointerButton = button
        lastLocalPointerMotionNanos = System.nanoTime()
        postInvalidateOnAnimation()
    }

    private fun queueWheel(horizontal: Boolean, x: Int, y: Int, delta: Int) {
        if (delta == 0) return
        val target = ViewportTransform.Point(x.toFloat(), y.toFloat())
        if (horizontal) {
            pendingHorizontalWheel = (pendingHorizontalWheel.toLong() + delta)
                .coerceIn(-32767L, 32767L).toInt()
            pendingHorizontalWheelTarget = target
        } else {
            pendingVerticalWheel = (pendingVerticalWheel.toLong() + delta)
                .coerceIn(-32767L, 32767L).toInt()
            pendingVerticalWheelTarget = target
        }
        postInvalidateOnAnimation()
    }

    private fun flushPendingOutboundInput() {
        pendingPointerMove?.let { target ->
            pendingPointerMove = null
            if (pendingPointerButton == 0) {
                input.enqueuePointerMove(target.x.roundToInt(), target.y.roundToInt())
            } else {
                input.enqueueMouseMove(target.x.roundToInt(), target.y.roundToInt(), pendingPointerButton)
            }
            pendingPointerButton = 0
        }
        if (pendingHorizontalWheel != 0) {
            val delta = pendingHorizontalWheel
            val target = pendingHorizontalWheelTarget
            pendingHorizontalWheel = 0
            input.enqueueHWheel(target.x.toInt(), target.y.toInt(), delta)
        }
        if (pendingVerticalWheel != 0) {
            val delta = pendingVerticalWheel
            val target = pendingVerticalWheelTarget
            pendingVerticalWheel = 0
            input.enqueueWheel(target.x.toInt(), target.y.toInt(), delta)
        }
    }

    private fun startFrameFling() {
        if (abs(scrollVelocityX) < 60f && abs(scrollVelocityY) < 60f) return
        cancelFrameFling()
        frameFling = InertialScroll(scrollVelocityX, scrollVelocityY)
        lastFlingTimeMs = android.os.SystemClock.uptimeMillis()
        val runnable = object : Runnable {
            override fun run() {
                val activeFling = frameFling ?: return
                val now = android.os.SystemClock.uptimeMillis()
                val step = activeFling.step(now - lastFlingTimeMs)
                lastFlingTimeMs = now
                if (step.x != 0) input.enqueueHWheel(cursorX.roundToInt(), cursorY.roundToInt(), step.x)
                if (step.y != 0) input.enqueueWheel(cursorX.roundToInt(), cursorY.roundToInt(), step.y)
                if (step.active) {
                    mainHandler.postDelayed(this, 16L)
                } else {
                    frameFling = null
                    flingRunnable = null
                }
            }
        }
        flingRunnable = runnable
        mainHandler.postDelayed(runnable, 16L)
    }

    private fun cancelFrameFling() {
        flingRunnable?.let(mainHandler::removeCallbacks)
        flingRunnable = null
        frameFling = null
        lastFlingTimeMs = 0L
    }

    private fun movePointerDrag(x: Float, y: Float) {
        val target = if (pointerMode || mouseDragMode != MouseDragMode.NONE) {
            cursorX = (cursorX + (x - lastX) * trackpadSensitivity / viewport.scale)
                .coerceIn(0f, (viewport.remoteWidth - 1).toFloat())
            cursorY = (cursorY + (y - lastY) * trackpadSensitivity / viewport.scale)
                .coerceIn(0f, (viewport.remoteHeight - 1).toFloat())
            ViewportTransform.Point(cursorX.roundToInt().toFloat(), cursorY.roundToInt().toFloat())
        } else {
            desktopPoint(resolveTargetDesktopPoint(x, y))
        }
        lastInputTarget = target
        queuePointerMove(target, button = 1)
        lastX = x
        lastY = y
    }

    private fun pressLeftMouseDown(target: ViewportTransform.Point) {
        if (!isLeftMouseDown) {
            flushPendingOutboundInput()
            isLeftMouseDown = true
            lastInputTarget = target
            input.enqueueMouseButton(target.x.toInt(), target.y.toInt(), 1, true)
        }
    }

    private fun releaseLeftMouseDown() {
        if (isLeftMouseDown) {
            flushPendingOutboundInput()
            isLeftMouseDown = false
            val target = lastInputTarget ?: primaryDownTarget
            input.enqueueMouseButton(target.x.toInt(), target.y.toInt(), 1, false)
        }
    }

    private fun fireMouseClick(target: ViewportTransform.Point, button: Int) {
        flushPendingOutboundInput()
        lastInputTarget = target
        input.enqueueMouseButton(target.x.roundToInt(), target.y.roundToInt(), button, true)
        input.enqueueMouseButton(target.x.roundToInt(), target.y.roundToInt(), button, false)
    }

    private fun cancelHoldTimer() {
        holdTimerRunnable?.let(mainHandler::removeCallbacks)
        holdTimerRunnable = null
    }

    private fun cancelDoubleTapHoldTimer() {
        doubleTapHoldRunnable?.let(mainHandler::removeCallbacks)
        doubleTapHoldRunnable = null
    }

    private fun cancelPendingSingleClick() {
        pendingSingleClickRunnable?.let(mainHandler::removeCallbacks)
        pendingSingleClickRunnable = null
    }

    private fun fireSingleClickLater(screenX: Float, screenY: Float) {
        val target = desktopPoint(resolveTargetDesktopPoint(screenX, screenY))
        lateinit var click: Runnable
        click = Runnable {
            if (pendingSingleClickRunnable === click) pendingSingleClickRunnable = null
            fireMouseClick(target, 1)
            val screen = viewport.toScreen(target.x, target.y)
            triggerTapRipple(screen.x, screen.y)
            performClick()
            lastPointerTapUpTime = Long.MIN_VALUE
        }
        pendingSingleClickRunnable = click
        mainHandler.postDelayed(click, 230L)
    }

    private fun fireDoubleClick(screenX: Float, screenY: Float) {
        val target = desktopPoint(resolveTargetDesktopPoint(screenX, screenY))
        fireMouseClick(target, 1)
        mainHandler.postDelayed({ fireMouseClick(target, 1) }, 35L)
        val screen = viewport.toScreen(target.x, target.y)
        triggerTapRipple(screen.x, screen.y)
        performClick()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        framePacer.notifyUserInteraction(System.nanoTime(), panelMaxFps)
        lastTouchSource = event.source
        touchEventCount++
        val toolIndex = event.actionIndex.takeIf { it in 0 until event.pointerCount }
        lastTouchToolType = toolIndex?.let(event::getToolType) ?: MotionEvent.TOOL_TYPE_UNKNOWN
        if (event.isFromSource(InputDevice.SOURCE_MOUSE) &&
            lastTouchToolType == MotionEvent.TOOL_TYPE_MOUSE
        ) {
            mouseToolEventCount++
            return handleMouse(event)
        }
        if (bitmap == null) {
            if (gesturePhase != GesturePhase.IDLE) cancelGesture()
            return true
        }

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                flushPendingOutboundInput()
                cancelFrameFling()
                input.cancelScrollFling()
                parent?.requestDisallowInterceptTouchEvent(true)
                primaryId = event.getPointerId(0)
                downX = event.x; downY = event.y; lastX = event.x; lastY = event.y
                mouseDragging = false
                mouseDragMode = MouseDragMode.NONE
                cancelHoldTimer()
                cancelDoubleTapHoldTimer()
                isHoldArmed = false
                val secondTapRadius = 32f * density
                val now = android.os.SystemClock.uptimeMillis()
                if (lastPointerTapUpTime != Long.MIN_VALUE &&
                    now - lastPointerTapUpTime in 0L..250L &&
                    hypot(event.x - lastPointerTapX, event.y - lastPointerTapY) <= secondTapRadius
                ) {
                    cancelPendingSingleClick()
                    lastPointerTapUpTime = Long.MIN_VALUE
                    secondTapDownTime = now
                    gesturePhase = GesturePhase.PENDING_DOUBLE_TAP
                    val secondX = event.x
                    val secondY = event.y
                    doubleTapHoldRunnable = Runnable {
                        if (gesturePhase == GesturePhase.PENDING_DOUBLE_TAP) {
                            gesturePhase = GesturePhase.FREE_LEFT_DRAG
                            val target = desktopPoint(resolveTargetDesktopPoint(secondX, secondY))
                            primaryDownTarget = target
                            lastInputTarget = target
                            pressLeftMouseDown(target)
                            mouseDragMode = MouseDragMode.FREE_LEFT_BUTTON_DRAG
                            mouseDragging = true
                            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            invalidate()
                        }
                    }.also { mainHandler.postDelayed(it, 160L) }
                } else {
                    lastPointerTapUpTime = Long.MIN_VALUE
                    gesturePhase = GesturePhase.PENDING_SINGLE
                    holdTimerRunnable = Runnable {
                        if (gesturePhase == GesturePhase.PENDING_SINGLE &&
                            hypot(lastX - downX, lastY - downY) < 10f * density
                        ) {
                            if (rightClickTriggerMode == "ON_HOLD") {
                                val target = desktopPoint(resolveTargetDesktopPoint(downX, downY))
                                fireMouseClick(target, 2)
                                performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                gesturePhase = GesturePhase.CONSUMED_UNTIL_ALL_UP
                            } else {
                                isHoldArmed = true
                                gesturePhase = GesturePhase.HOLD_ARMED
                                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                        }
                    }.also { mainHandler.postDelayed(it, rightClickHoldDelayMs.toLong()) }
                }
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                if (event.pointerCount == 2) {
                    flushPendingOutboundInput()
                    cancelHoldTimer()
                    cancelDoubleTapHoldTimer()
                    cancelPendingSingleClick()
                    isHoldArmed = false
                    lastPointerTapUpTime = Long.MIN_VALUE
                    releaseLeftMouseDown()
                    gesturePhase = GesturePhase.TWO_FINGER_ACTIVE
                    twoFingerMoved = false
                    twoFingerPinching = false
                    twoFingerDownTime = android.os.SystemClock.uptimeMillis()
                    keyboardManualPan = false
                    scrollAxisLock.reset()
                    scrollVelocityX = 0f
                    scrollVelocityY = 0f
                    lastScrollEventTime = twoFingerDownTime
                    initialMidX = (event.getX(0) + event.getX(1)) * 0.5f
                    initialMidY = (event.getY(0) + event.getY(1)) * 0.5f
                    lastMidX = initialMidX
                    lastMidY = initialMidY
                    initialSpan = hypot(event.getX(0) - event.getX(1), event.getY(0) - event.getY(1))
                    lastSpan = initialSpan
                    scrollRemainderX = 0f
                    scrollRemainderY = 0f
                }
                if (event.pointerCount == 3) {
                    cancelHoldTimer()
                    cancelDoubleTapHoldTimer()
                    cancelPendingSingleClick()
                    releaseLeftMouseDown()
                    gesturePhase = GesturePhase.THREE_FINGER_SWIPE
                    threeFingerDownTime = android.os.SystemClock.uptimeMillis()
                    threeFingerStartY = (event.getY(0) + event.getY(1) + event.getY(2)) / 3f
                    threeFingerTriggered = false
                }
            }
            MotionEvent.ACTION_MOVE -> {
                val index = event.findPointerIndex(primaryId).takeIf { it >= 0 } ?: 0
                val x = event.getX(index)
                val y = event.getY(index)
                val now = android.os.SystemClock.uptimeMillis()
                if (gesturePhase == GesturePhase.PENDING_SINGLE &&
                    hypot(x - downX, y - downY) > touchSlop
                ) {
                    cancelHoldTimer()
                    lastPointerTapUpTime = Long.MIN_VALUE
                    gesturePhase = if (pointerMode) GesturePhase.TRACKPAD_MOVE else GesturePhase.DIRECT_TOUCH_DRAG
                    if (gesturePhase == GesturePhase.DIRECT_TOUCH_DRAG) {
                        val target = desktopPoint(resolveTargetDesktopPoint(downX, downY))
                        primaryDownTarget = target
                        lastInputTarget = target
                        mouseDragging = true
                        pressLeftMouseDown(target)
                    }
                } else if (gesturePhase == GesturePhase.HOLD_ARMED && isHoldArmed &&
                    hypot(x - downX, y - downY) > touchSlop
                ) {
                    isHoldArmed = false
                    gesturePhase = GesturePhase.SELECT_DRAG
                    val target = desktopPoint(resolveTargetDesktopPoint(downX, downY))
                    primaryDownTarget = target
                    lastInputTarget = target
                    mouseDragMode = MouseDragMode.SELECT
                    mouseDragging = true
                    pressLeftMouseDown(target)
                } else if (gesturePhase == GesturePhase.PENDING_DOUBLE_TAP &&
                    hypot(x - downX, y - downY) > touchSlop
                ) {
                    cancelDoubleTapHoldTimer()
                    gesturePhase = GesturePhase.FREE_LEFT_DRAG
                    val target = desktopPoint(resolveTargetDesktopPoint(downX, downY))
                    primaryDownTarget = target
                    lastInputTarget = target
                    mouseDragMode = MouseDragMode.FREE_LEFT_BUTTON_DRAG
                    mouseDragging = true
                    pressLeftMouseDown(target)
                }

                when (gesturePhase) {
                    GesturePhase.TRACKPAD_MOVE -> {
                        cursorX = (cursorX + (x - lastX) * trackpadSensitivity / viewport.scale)
                            .coerceIn(0f, (viewport.remoteWidth - 1).toFloat())
                        cursorY = (cursorY + (y - lastY) * trackpadSensitivity / viewport.scale)
                            .coerceIn(0f, (viewport.remoteHeight - 1).toFloat())
                        val point = desktopPoint(resolveTargetDesktopPoint(x, y))
                        lastInputTarget = point
                        queuePointerMove(point)
                        postInvalidateOnAnimation()
                    }
                    GesturePhase.DIRECT_TOUCH_DRAG,
                    GesturePhase.SELECT_DRAG,
                    GesturePhase.FREE_LEFT_DRAG -> movePointerDrag(x, y)
                    GesturePhase.TWO_FINGER_ACTIVE -> if (event.pointerCount >= 2) {
                        val midX = (event.getX(0) + event.getX(1)) * 0.5f
                        val midY = (event.getY(0) + event.getY(1)) * 0.5f
                        val span = hypot(event.getX(0) - event.getX(1), event.getY(0) - event.getY(1))
                        val dx = midX - lastMidX
                        val dy = midY - lastMidY
                        val spanChange = abs(span - initialSpan)
                        if (!twoFingerMoved &&
                            (hypot(midX - initialMidX, midY - initialMidY) > 6f * density ||
                                spanChange > 12f * density)
                        ) {
                            twoFingerMoved = true
                        }
                        val axis = scrollAxisLock.observe(dx, dy)
                        if (twoFingerMoved) {
                            if (!zoomLocked && spanChange > 14f * density) {
                                twoFingerPinching = true
                            }
                            if (twoFingerPinching) {
                                val factor = if (lastSpan > 0f) span / lastSpan else 1f
                                viewport.transform(factor, dx, dy, midX, midY)
                            } else {
                                if (axis != ScrollLockAxis.UNDECIDED) {
                                    val wheelX = if (axis == ScrollLockAxis.VERTICAL_Y) 0f
                                        else -dx * pointerTwoFingerWheelScale * twoFingerScrollSensitivity
                                    val panKeyboardViewport = fixedKeyboardViewport && imeHeightPx > 0 &&
                                        axis != ScrollLockAxis.HORIZONTAL_X
                                    val wheelY = if (axis == ScrollLockAxis.HORIZONTAL_X || panKeyboardViewport) 0f
                                        else dy * pointerTwoFingerWheelScale * twoFingerScrollSensitivity
                                    if (panKeyboardViewport) {
                                        keyboardManualPan = true
                                        cursorFollowPaused = true
                                        viewport.setPanY(viewport.panY + dy, -keyboardMaxPanUp(), 0f)
                                    }
                                    scrollRemainderX += wheelX
                                    scrollRemainderY += wheelY
                                    val intX = scrollRemainderX.roundToInt()
                                    val intY = scrollRemainderY.roundToInt()
                                    scrollRemainderX -= intX
                                    scrollRemainderY -= intY
                                    queueWheel(true, cursorX.roundToInt(), cursorY.roundToInt(), intX)
                                    queueWheel(false, cursorX.roundToInt(), cursorY.roundToInt(), intY)
                                    val elapsed = (now - lastScrollEventTime).coerceIn(4L, 80L).toFloat()
                                    val velocityX = wheelX / elapsed * 1000f
                                    val velocityY = if (keyboardManualPan) 0f else wheelY / elapsed * 1000f
                                    scrollVelocityX = scrollVelocityX * 0.6f + velocityX * 0.4f
                                    scrollVelocityY = scrollVelocityY * 0.6f + velocityY * 0.4f
                                }
                            }
                        }
                        lastScrollEventTime = now
                        lastMidX = midX
                        lastMidY = midY
                        lastSpan = span
                        postInvalidateOnAnimation()
                    } else {
                        if (hypot(x - lastX, y - lastY) > 6f * density) twoFingerMoved = true
                    }
                    GesturePhase.THREE_FINGER_SWIPE -> {
                        if (event.pointerCount == 3) {
                            val elapsed = now - threeFingerDownTime
                            val centerY = (event.getY(0) + event.getY(1) + event.getY(2)) / 3f
                            val downDistance = centerY - threeFingerStartY
                            if (!threeFingerTriggered && elapsed in 1L until 450L && downDistance >= 48f * density) {
                                threeFingerTriggered = true
                                input.enqueueShortcut(0xE05B, 0xE037)
                                gesturePhase = GesturePhase.CONSUMED_UNTIL_ALL_UP
                            }
                        }
                    }
                    else -> Unit
                }
                lastX = x
                lastY = y
            }
            MotionEvent.ACTION_POINTER_UP -> {
                if (gesturePhase == GesturePhase.TWO_FINGER_ACTIVE && event.pointerCount == 2) {
                    val remainingIndex = if (event.actionIndex == 0) 1 else 0
                    if (twoFingerMoved) {
                        flushPendingOutboundInput()
                        if (!twoFingerPinching && !keyboardManualPan &&
                            scrollAxisLock.axis != ScrollLockAxis.UNDECIDED
                        ) startFrameFling()
                        gesturePhase = if (pointerMode) GesturePhase.TRACKPAD_MOVE
                            else GesturePhase.CONSUMED_UNTIL_ALL_UP
                    }
                    primaryId = event.getPointerId(remainingIndex)
                    lastX = event.getX(remainingIndex)
                    lastY = event.getY(remainingIndex)
                } else if (gesturePhase == GesturePhase.THREE_FINGER_SWIPE && event.pointerCount == 3) {
                    gesturePhase = GesturePhase.CONSUMED_UNTIL_ALL_UP
                }
            }
            MotionEvent.ACTION_UP -> {
                cancelHoldTimer()
                cancelDoubleTapHoldTimer()
                if (gesturePhase == GesturePhase.TRACKPAD_MOVE) {
                    cursorX = (cursorX + (event.x - lastX) * trackpadSensitivity / viewport.scale)
                        .coerceIn(0f, (viewport.remoteWidth - 1).toFloat())
                    cursorY = (cursorY + (event.y - lastY) * trackpadSensitivity / viewport.scale)
                        .coerceIn(0f, (viewport.remoteHeight - 1).toFloat())
                    val target = desktopPoint(resolveTargetDesktopPoint(event.x, event.y))
                    lastInputTarget = target
                    queuePointerMove(target)
                } else if (gesturePhase == GesturePhase.DIRECT_TOUCH_DRAG ||
                    gesturePhase == GesturePhase.SELECT_DRAG ||
                    gesturePhase == GesturePhase.FREE_LEFT_DRAG
                ) {
                    movePointerDrag(event.x, event.y)
                }
                releaseLeftMouseDown()
                val now = android.os.SystemClock.uptimeMillis()
                val x = event.x
                val y = event.y
                when (gesturePhase) {
                    GesturePhase.PENDING_SINGLE -> if (hypot(x - downX, y - downY) <= touchSlop) {
                        lastPointerTapX = downX
                        lastPointerTapY = downY
                        lastPointerTapUpTime = now
                        fireSingleClickLater(downX, downY)
                    }
                    GesturePhase.HOLD_ARMED -> {
                        val target = desktopPoint(resolveTargetDesktopPoint(downX, downY))
                        fireMouseClick(target, 2)
                    }
                    GesturePhase.PENDING_DOUBLE_TAP -> {
                        val elapsed = now - secondTapDownTime
                        if (elapsed < 160L && hypot(x - downX, y - downY) <= touchSlop) {
                            fireDoubleClick(downX, downY)
                        } else if (elapsed >= 160L) {
                            val target = desktopPoint(resolveTargetDesktopPoint(downX, downY))
                            pressLeftMouseDown(target)
                            releaseLeftMouseDown()
                        }
                    }
                    GesturePhase.TWO_FINGER_ACTIVE -> {
                        if (!twoFingerMoved && now - twoFingerDownTime < 260L) {
                            if (twoFingerTapAction == "KEYBOARD") {
                                showKeyboard()
                            } else {
                                val target = desktopPoint(resolveTargetDesktopPoint(lastMidX, lastMidY))
                                lastInputTarget = target
                                val screen = viewport.toScreen(target.x, target.y)
                                triggerTapRipple(screen.x, screen.y)
                                fireMouseClick(target, 2)
                            }
                        } else if (twoFingerMoved && !twoFingerPinching && !keyboardManualPan &&
                            scrollAxisLock.axis != ScrollLockAxis.UNDECIDED
                        ) {
                            startFrameFling()
                        }
                    }
                    GesturePhase.TRACKPAD_MOVE -> flushPendingOutboundInput()
                    else -> Unit
                }
                primaryId = -1
                mouseDragging = false
                mouseDragMode = MouseDragMode.NONE
                isHoldArmed = false
                twoFingerMoved = false
                twoFingerPinching = false
                scrollAxisLock.reset()
                scrollVelocityX = 0f; scrollVelocityY = 0f
                scrollRemainderX = 0f; scrollRemainderY = 0f
                keyboardManualPan = false
                gesturePhase = GesturePhase.IDLE
                parent?.requestDisallowInterceptTouchEvent(false)
                invalidate()
            }
            MotionEvent.ACTION_CANCEL -> cancelGesture()
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private fun cancelGesture() {
        cancelHoldTimer()
        cancelDoubleTapHoldTimer()
        cancelPendingSingleClick()
        isHoldArmed = false
        cancelFrameFling()
        input.cancelScrollFling()
        flushPendingOutboundInput()
        if (isLeftMouseDown) {
            isLeftMouseDown = false
            val target = lastInputTarget ?: primaryDownTarget
            input.enqueueMouseButton(target.x.toInt(), target.y.toInt(), 1, false)
        }
        input.releasePressedInputs()
        mouseDragging = false; mouseDragMode = MouseDragMode.NONE
        primaryId = -1; mouseButtons = 0
        lastPointerTapUpTime = Long.MIN_VALUE
        twoFingerMoved = false
        keyboardManualPan = false
        scrollAxisLock.reset()
        scrollVelocityX = 0f; scrollVelocityY = 0f
        scrollRemainderX = 0f; scrollRemainderY = 0f
        gesturePhase = GesturePhase.IDLE
        unicodeKeys.clear(); deadAccent = 0
        parent?.requestDisallowInterceptTouchEvent(false)
    }

    private fun handleMouse(event: MotionEvent): Boolean {
        val remote = viewport.toRemote(event.x, event.y, clamp = mouseButtons != 0) ?: return true
        requestFocus()
        cursorX = remote.x; cursorY = remote.y
        if (event.actionMasked != MotionEvent.ACTION_CANCEL) lastInputTarget = remote
        val current = if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) {
            0
        } else event.buttonState
        val primaryButton = MotionEvent.BUTTON_PRIMARY
        val draggingButton = if (((current or mouseButtons) and primaryButton) != 0) 1 else 0
        queuePointerMove(remote, draggingButton)
        listOf(
            MotionEvent.BUTTON_PRIMARY to 1,
            MotionEvent.BUTTON_SECONDARY to 2,
            MotionEvent.BUTTON_TERTIARY to 3
        ).forEach { (mask, button) ->
            if ((current and mask) != (mouseButtons and mask)) {
                flushPendingOutboundInput()
                input.enqueueMouseButton(remote.x.toInt(), remote.y.toInt(), button, current and mask != 0)
            }
        }
        mouseButtons = current
        if (event.actionMasked == MotionEvent.ACTION_SCROLL) {
            queueWheel(false, remote.x.toInt(), remote.y.toInt(), (event.getAxisValue(MotionEvent.AXIS_VSCROLL) * 120).roundToInt())
            queueWheel(true, remote.x.toInt(), remote.y.toInt(), (event.getAxisValue(MotionEvent.AXIS_HSCROLL) * 120).roundToInt())
        }
        postInvalidateOnAnimation()
        return true
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean =
        if (event.isFromSource(InputDevice.SOURCE_MOUSE)) handleMouse(event) else super.onGenericMotionEvent(event)

    override fun onCheckIsTextEditor(): Boolean = isSoftKeyboardVisible

    override fun onCreateInputConnection(outAttrs: EditorInfo): InputConnection? {
        if (!isSoftKeyboardVisible) return null
        // Omit TYPE_TEXT_FLAG_NO_SUGGESTIONS so Chinese 9-key/26-key Pinyin, handwriting,
        // and voice IMEs display their full native candidate bar identically to Windows sessions.
        outAttrs.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
        outAttrs.imeOptions = EditorInfo.IME_FLAG_NO_EXTRACT_UI or
            EditorInfo.IME_FLAG_NO_FULLSCREEN or
            EditorInfo.IME_ACTION_NONE
        outAttrs.initialSelStart = 0
        outAttrs.initialSelEnd = 0
        val connection = ++imeConnectionSequence
        traceIme(connection, "create", 0, 0, 0)
        return object : BaseInputConnection(this, false) {
            private val buffer = RemoteImeBuffer(
                sendText = input::enqueueText,
                sendKey = input::enqueueKeyStroke,
                sendScancode = { scancode, down -> input.enqueueKey(scancode, down) },
                hasModifiers = { modifierState.hasModifiers }
            )

            private inline fun <T> observed(operation: String, argumentLength: Int = 0, block: () -> T): T {
                val before = buffer.composing.length
                try {
                    return block()
                } finally {
                    traceIme(connection, operation, argumentLength, before, buffer.composing.length)
                }
            }

            override fun setComposingText(text: CharSequence?, newCursorPosition: Int): Boolean =
                observed("compose", text?.length ?: -1) {
                    buffer.compose(text?.toString().orEmpty())
                    true
                }

            override fun commitText(text: CharSequence?, newCursorPosition: Int): Boolean =
                observed("commit", text?.length ?: -1) {
                    val textString = text?.toString().orEmpty()
                    if (modifierState.hasModifiers && textString.isNotEmpty()) {
                        val key = KeyboardShortcutScancodes.characterKey(textString.first())
                        if (key == null) {
                            releaseActiveModifiers()
                            buffer.commit(textString)
                        } else {
                            if (key.needsShift && !modifierState.shiftLatched) {
                                input.enqueueShortcut(0x2A, key.scancode)
                            } else {
                                input.enqueueKeyStroke(key.scancode)
                            }
                            releaseActiveModifiers()
                            textString.drop(1).takeIf { it.isNotEmpty() }?.let(buffer::commit)
                        }
                    } else {
                        buffer.commit(textString)
                    }
                    true
                }

            override fun finishComposingText(): Boolean =
                observed("finish") {
                    buffer.finish()
                    true
                }

            override fun deleteSurroundingText(beforeLength: Int, afterLength: Int): Boolean =
                observed("delete-code-units", beforeLength) {
                    if (beforeLength > 0 || afterLength > 0) {
                        input.enqueueKeyStroke(0x0E)
                        releaseActiveModifiers()
                    }
                    buffer.deleteCodeUnits(beforeLength, afterLength)
                    true
                }

            override fun deleteSurroundingTextInCodePoints(beforeLength: Int, afterLength: Int): Boolean =
                observed("delete-code-points", beforeLength) {
                    if (beforeLength > 0 || afterLength > 0) {
                        input.enqueueKeyStroke(0x0E)
                        releaseActiveModifiers()
                    }
                    buffer.deleteCodePoints(beforeLength, afterLength)
                    true
                }

            override fun closeConnection() =
                observed("close") {
                    buffer.clear()
                    super.closeConnection()
                }

            override fun performEditorAction(editorAction: Int): Boolean =
                observed("editor-action") {
                    buffer.finish()
                    input.enqueueKeyStroke(0x1C)
                    releaseActiveModifiers()
                    true
                }

            override fun sendKeyEvent(event: KeyEvent): Boolean =
                observed(
                    when (event.action) {
                        KeyEvent.ACTION_DOWN -> "key-down"
                        KeyEvent.ACTION_UP -> "key-up"
                        else -> "key-other"
                    }
                ) {
                    this@RdpDesktopView.dispatchKeyEvent(event)
                }

            override fun getExtractedText(request: ExtractedTextRequest?, flags: Int): ExtractedText =
                ExtractedText().apply {
                    text = buffer.composing
                    startOffset = 0
                    selectionStart = buffer.composing.length
                    selectionEnd = buffer.composing.length
                }

            override fun getTextBeforeCursor(n: Int, flags: Int): CharSequence =
                buffer.composing.takeLast(n.coerceAtLeast(0))

            override fun getTextAfterCursor(n: Int, flags: Int): CharSequence = ""
            override fun getSelectedText(flags: Int): CharSequence = ""
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        framePacer.notifyUserInteraction(System.nanoTime(), panelMaxFps)
        val unicode = event.unicodeChar
        if ((unicode >= 0x20 || unicode and KeyCharacterMap.COMBINING_ACCENT != 0) &&
            unicode != 0x7F && !event.isCtrlPressed && !event.isAltPressed && !event.isMetaPressed
        ) {
            unicodeKeys.add(keyCode)
            if (unicode and KeyCharacterMap.COMBINING_ACCENT != 0) {
                deadAccent = unicode and KeyCharacterMap.COMBINING_ACCENT_MASK
            } else {
                val combined = if (deadAccent != 0) KeyCharacterMap.getDeadChar(deadAccent, unicode) else unicode
                if (combined != 0) {
                    input.enqueueText(String(Character.toChars(combined)))
                } else {
                    input.enqueueText(String(Character.toChars(deadAccent)))
                    input.enqueueText(String(Character.toChars(unicode)))
                }
                deadAccent = 0
            }
            return true
        }
        val scan = keyScanCode(keyCode)
        if (scan != null) {
            input.enqueueKey(scan, true)
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (unicodeKeys.remove(keyCode)) {
            if (modifierState.hasModifiers) releaseActiveModifiers()
            return true
        }
        val scan = keyScanCode(keyCode)
        if (scan != null) {
            input.enqueueKey(scan, false)
            if (modifierState.hasModifiers) releaseActiveModifiers()
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    private fun keyScanCode(key: Int): Int? = when (key) {
        KeyEvent.KEYCODE_ESCAPE -> 0x01
        KeyEvent.KEYCODE_CAPS_LOCK -> 0x3A
        KeyEvent.KEYCODE_NUM_LOCK -> 0x45
        KeyEvent.KEYCODE_SCROLL_LOCK -> 0x46
        KeyEvent.KEYCODE_MENU -> 0xE05D
        KeyEvent.KEYCODE_DEL -> 0x0E
        KeyEvent.KEYCODE_FORWARD_DEL -> 0xE053
        KeyEvent.KEYCODE_TAB -> 0x0F
        KeyEvent.KEYCODE_ENTER -> 0x1C
        KeyEvent.KEYCODE_NUMPAD_ENTER -> 0xE01C
        KeyEvent.KEYCODE_CTRL_LEFT -> 0x1D
        KeyEvent.KEYCODE_CTRL_RIGHT -> 0xE01D
        KeyEvent.KEYCODE_SHIFT_LEFT -> 0x2A
        KeyEvent.KEYCODE_SHIFT_RIGHT -> 0x36
        KeyEvent.KEYCODE_ALT_LEFT -> 0x38
        KeyEvent.KEYCODE_ALT_RIGHT -> 0xE038
        KeyEvent.KEYCODE_META_LEFT -> 0xE05B
        KeyEvent.KEYCODE_META_RIGHT -> 0xE05C
        KeyEvent.KEYCODE_DPAD_UP -> 0xE048
        KeyEvent.KEYCODE_DPAD_DOWN -> 0xE050
        KeyEvent.KEYCODE_DPAD_LEFT -> 0xE04B
        KeyEvent.KEYCODE_DPAD_RIGHT -> 0xE04D
        KeyEvent.KEYCODE_MOVE_HOME -> 0xE047
        KeyEvent.KEYCODE_MOVE_END -> 0xE04F
        KeyEvent.KEYCODE_PAGE_UP -> 0xE049
        KeyEvent.KEYCODE_PAGE_DOWN -> 0xE051
        KeyEvent.KEYCODE_INSERT -> 0xE052
        KeyEvent.KEYCODE_F1 -> 0x3B
        KeyEvent.KEYCODE_F2 -> 0x3C
        KeyEvent.KEYCODE_F3 -> 0x3D
        KeyEvent.KEYCODE_F4 -> 0x3E
        KeyEvent.KEYCODE_F5 -> 0x3F
        KeyEvent.KEYCODE_F6 -> 0x40
        KeyEvent.KEYCODE_F7 -> 0x41
        KeyEvent.KEYCODE_F8 -> 0x42
        KeyEvent.KEYCODE_F9 -> 0x43
        KeyEvent.KEYCODE_F10 -> 0x44
        KeyEvent.KEYCODE_F11 -> 0x57
        KeyEvent.KEYCODE_F12 -> 0x58
        else -> LETTER_SCAN_CODES[key]
    }

    companion object {
        private val LETTER_SCAN_CODES = mapOf(
            KeyEvent.KEYCODE_A to 0x1E, KeyEvent.KEYCODE_B to 0x30, KeyEvent.KEYCODE_C to 0x2E,
            KeyEvent.KEYCODE_D to 0x20, KeyEvent.KEYCODE_E to 0x12, KeyEvent.KEYCODE_F to 0x21,
            KeyEvent.KEYCODE_G to 0x22, KeyEvent.KEYCODE_H to 0x23, KeyEvent.KEYCODE_I to 0x17,
            KeyEvent.KEYCODE_J to 0x24, KeyEvent.KEYCODE_K to 0x25, KeyEvent.KEYCODE_L to 0x26,
            KeyEvent.KEYCODE_M to 0x32, KeyEvent.KEYCODE_N to 0x31, KeyEvent.KEYCODE_O to 0x18,
            KeyEvent.KEYCODE_P to 0x19, KeyEvent.KEYCODE_Q to 0x10, KeyEvent.KEYCODE_R to 0x13,
            KeyEvent.KEYCODE_S to 0x1F, KeyEvent.KEYCODE_T to 0x14, KeyEvent.KEYCODE_U to 0x16,
            KeyEvent.KEYCODE_V to 0x2F, KeyEvent.KEYCODE_W to 0x11, KeyEvent.KEYCODE_X to 0x2D,
            KeyEvent.KEYCODE_Y to 0x15, KeyEvent.KEYCODE_Z to 0x2C,
            KeyEvent.KEYCODE_1 to 0x02, KeyEvent.KEYCODE_2 to 0x03, KeyEvent.KEYCODE_3 to 0x04,
            KeyEvent.KEYCODE_4 to 0x05, KeyEvent.KEYCODE_5 to 0x06, KeyEvent.KEYCODE_6 to 0x07,
            KeyEvent.KEYCODE_7 to 0x08, KeyEvent.KEYCODE_8 to 0x09, KeyEvent.KEYCODE_9 to 0x0A,
            KeyEvent.KEYCODE_0 to 0x0B, KeyEvent.KEYCODE_SPACE to 0x39
        )
    }
}
