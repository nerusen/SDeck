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
import com.rdp.sync.network.RdpConnector
import com.rdp.sync.network.RdpInputDispatcher
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 120Hz LTPO-ready desktop surface with zero-latency vector cursor, ballistic sub-pixel
 * trackpad acceleration, double-tap-and-drag, density-normalized two-finger scroll/right-click,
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
    private var pendingHorizontalWheel = 0
    private var pendingVerticalWheel = 0
    private var pendingHorizontalWheelTarget = ViewportTransform.Point(0f, 0f)
    private var pendingVerticalWheelTarget = ViewportTransform.Point(0f, 0f)
    private var frameFling: InertialScroll? = null
    private var lastFlingFrameNanos = 0L
    private var running = false
    private var pointerMode = false
    private var isSoftKeyboardVisible = false
    private var cursorX = 0f
    private var cursorY = 0f
    private var lastLocalPointerMotionNanos = Long.MIN_VALUE
    private var lastMoveEventMs = 0L
    private var rippleX = 0f
    private var rippleY = 0f
    private var rippleStartNanos = 0L

    private var primaryId = -1
    private var multiGesture = false
    private var twoFingerTapCandidate = false
    private var twoFingerDownTime = 0L
    private var twoFingerFirstUpTime = Long.MIN_VALUE
    private var twoFingerStartCenterX = 0f
    private var twoFingerStartCenterY = 0f
    private var twoFingerRemainingId = -1
    private var twoFingerRemainingStartX = 0f
    private var twoFingerRemainingStartY = 0f
    private var twoFingerPinching = false
    private var scrollVelocityX = 0f
    private var scrollVelocityY = 0f
    private var scrollRemainderX = 0f
    private var scrollRemainderY = 0f
    private var lastScrollEventTime = 0L
    private var lastX = 0f
    private var lastY = 0f
    private var downX = 0f
    private var downY = 0f
    private var downTime = 0L
    private var lastPointerTapUpTime = Long.MIN_VALUE
    private var lastPointerTapX = 0f
    private var lastPointerTapY = 0f
    private var moved = false
    private var mouseDragging = false
    private enum class MouseDragMode { NONE, SELECT, FREE_LEFT_BUTTON_DRAG }
    private var mouseDragMode = MouseDragMode.NONE
    private var primaryDownTarget = ViewportTransform.Point(0f, 0f)
    private var keyboardManualPan = false
    private var fixedKeyboardViewport = false
    private var imeHeightPx = 0
    private var cursorFollowPaused = false
    private var mouseButtons = 0
    private val unicodeKeys = mutableSetOf<Int>()
    private var deadAccent = 0
    private var previousSpan = 0f
    private var twoFingerInitialSpan = 0f
    private var previousCenterX = 0f
    private var previousCenterY = 0f
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
    private val scrollAxisLock = ScrollAxisLock(4f * density)
    private var twoFingerScrollSensitivity = 2.2f
    private var rightClickTriggerMode = "ON_HOLD"
    private var rightClickHoldDelayMs = 450
    private var zoomLocked = true
    private val gestureHandler = Handler(Looper.getMainLooper())
    private var rightClickConsumed = false
    private var rightClickArmed = false
    private var rightClickRunnable: Runnable? = null
    private var precisionHoldRunnable: Runnable? = null
    private var threeFingerDownTime = 0L
    private var threeFingerStartY = 0f
    private var threeFingerTriggered = false
    private var isLeftMouseDown = false

    private enum class GesturePhase {
        IDLE,
        PENDING_SINGLE_FINGER,
        TRACKPAD_CURSOR_MOVE,
        DIRECT_TOUCH_DRAG,
        SELECT_DRAG,
        PENDING_SECOND_TAP,
        PENDING_DOUBLE_TAP_HOLD,
        FREE_LEFT_BUTTON_DRAG,
        TWO_FINGER_ACTIVE,
        TWO_FINGER_SCROLL,
        TWO_FINGER_PINCH_ZOOM,
        THREE_FINGER_SWIPE,
        CONSUMED_WAIT_ALL_UP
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

    fun setRetainedFrame(frame: Bitmap?) {
        if (frame == null) return
        bitmap = frame
        updateViewport()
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
        stepFrameFling(frameTimeNanos)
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

    private fun ballisticGain(dxPx: Float, dyPx: Float, dtMs: Long): Float {
        val speedDpPerMs = (hypot(dxPx, dyPx) / density) / dtMs.coerceAtLeast(4L).toFloat()
        return when {
            speedDpPerMs < 0.35f -> 0.88f
            speedDpPerMs < 1.80f -> 0.88f + (speedDpPerMs - 0.35f) * 0.72f
            else -> min(2.35f, 1.92f + (speedDpPerMs - 1.80f) * 0.25f)
        }
    }

    private fun resolveTargetDesktopPoint(touchX: Float, touchY: Float): ViewportTransform.Point {
        val point = if (pointerMode || mouseDragMode == MouseDragMode.FREE_LEFT_BUTTON_DRAG) {
            ViewportTransform.Point(cursorX, cursorY)
        } else {
            viewport.toRemote(touchX, touchY, clamp = true) ?: ViewportTransform.Point(cursorX, cursorY)
        }
        if (!pointerMode) {
            cursorX = point.x
            cursorY = point.y
            cursorFollowPaused = false
            lastLocalPointerMotionNanos = System.nanoTime()
            postInvalidateOnAnimation()
        }
        return point
    }

    private fun queuePointerMove(target: ViewportTransform.Point) {
        cancelFrameFling()
        pendingPointerMove = target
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
            input.enqueuePointerMove(target.x.toInt(), target.y.toInt())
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
        frameFling = InertialScroll(scrollVelocityX, scrollVelocityY)
        lastFlingFrameNanos = 0L
        postInvalidateOnAnimation()
    }

    private fun stepFrameFling(frameTimeNanos: Long) {
        val fling = frameFling ?: return
        if (lastFlingFrameNanos == 0L) {
            lastFlingFrameNanos = frameTimeNanos
            return
        }
        val elapsedMillis = ((frameTimeNanos - lastFlingFrameNanos) / 1_000_000L).coerceAtLeast(1L)
        lastFlingFrameNanos = frameTimeNanos
        val step = fling.step(elapsedMillis)
        queueWheel(true, cursorX.toInt(), cursorY.toInt(), step.x)
        queueWheel(false, cursorX.toInt(), cursorY.toInt(), step.y)
        if (!step.active) {
            frameFling = null
            lastFlingFrameNanos = 0L
        }
    }

    private fun cancelFrameFling() {
        frameFling = null
        lastFlingFrameNanos = 0L
    }

    private fun enqueuePointerClick(target: ViewportTransform.Point, button: Int) {
        flushPendingOutboundInput()
        input.enqueuePointerClick(target.x.toInt(), target.y.toInt(), button)
    }

    private fun movePointerDrag(x: Float, y: Float) {
        cursorX = (cursorX + (x - lastX) / viewport.scale)
            .coerceIn(0f, (viewport.remoteWidth - 1).toFloat())
        cursorY = (cursorY + (y - lastY) / viewport.scale)
            .coerceIn(0f, (viewport.remoteHeight - 1).toFloat())
        lastX = x
        lastY = y
        cursorFollowPaused = false
        val target = resolveTargetDesktopPoint(x, y)
        lastInputTarget = target
        queuePointerMove(target)
    }

    private fun pressLeftMouseDown(target: ViewportTransform.Point) {
        if (!isLeftMouseDown) {
            flushPendingOutboundInput()
            isLeftMouseDown = true
            lastInputTarget = target
            input.enqueueMouseButton(target.x.toInt(), target.y.toInt(), 1, true)
        }
    }

    private fun releaseLeftMouseUp(target: ViewportTransform.Point) {
        if (isLeftMouseDown) {
            lastInputTarget = target
            flushPendingOutboundInput()
            isLeftMouseDown = false
            input.enqueueMouseButton(target.x.toInt(), target.y.toInt(), 1, false)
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

    override fun onTouchEvent(event: MotionEvent): Boolean {
        framePacer.notifyUserInteraction(System.nanoTime(), panelMaxFps)
        if (event.isFromSource(InputDevice.SOURCE_MOUSE)) return handleMouse(event)
        if (bitmap == null) return true

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                flushPendingOutboundInput()
                cancelFrameFling()
                input.cancelScrollFling()
                parent?.requestDisallowInterceptTouchEvent(true)
                primaryId = event.getPointerId(0)
                downX = event.x; downY = event.y; lastX = event.x; lastY = event.y
                downTime = event.eventTime; lastMoveEventMs = event.eventTime
                moved = false; multiGesture = false; mouseDragging = false
                mouseDragMode = MouseDragMode.NONE
                keyboardManualPan = false
                rightClickConsumed = false
                rightClickArmed = false
                rightClickRunnable?.let(gestureHandler::removeCallbacks)
                precisionHoldRunnable?.let(gestureHandler::removeCallbacks)
                precisionHoldRunnable = null
                val secondTapRadius = (28f * density).coerceAtLeast(touchSlop * 2f)
                if (gesturePhase == GesturePhase.PENDING_SECOND_TAP &&
                    event.eventTime - lastPointerTapUpTime in 1L..240L &&
                    hypot(event.x - lastPointerTapX, event.y - lastPointerTapY) <= secondTapRadius) {
                    gesturePhase = GesturePhase.PENDING_DOUBLE_TAP_HOLD
                    precisionHoldRunnable = Runnable {
                        if (gesturePhase == GesturePhase.PENDING_DOUBLE_TAP_HOLD) {
                            gesturePhase = GesturePhase.FREE_LEFT_BUTTON_DRAG
                            val target = resolveTargetDesktopPoint(lastPointerTapX, lastPointerTapY)
                            primaryDownTarget = target
                            pressLeftMouseDown(target)
                            mouseDragMode = MouseDragMode.FREE_LEFT_BUTTON_DRAG
                            mouseDragging = true
                            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            invalidate()
                        }
                    }.also { gestureHandler.postDelayed(it, 150L) }
                } else {
                    gesturePhase = GesturePhase.PENDING_SINGLE_FINGER
                }
                rightClickRunnable = Runnable {
                    if (gesturePhase == GesturePhase.PENDING_SINGLE_FINGER && !moved && !rightClickConsumed) {
                        if (rightClickTriggerMode == "ON_HOLD") {
                            rightClickConsumed = true
                            val target = resolveTargetDesktopPoint(downX, downY)
                            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            enqueuePointerClick(target, 2)
                            gesturePhase = GesturePhase.CONSUMED_WAIT_ALL_UP
                        } else {
                            rightClickArmed = true
                        }
                    }
                }.also { gestureHandler.postDelayed(it, rightClickHoldDelayMs.toLong()) }
                twoFingerTapCandidate = false; twoFingerPinching = false
                twoFingerFirstUpTime = Long.MIN_VALUE
                twoFingerRemainingId = -1
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                val fingerArrivalElapsed = event.eventTime - downTime
                if (event.pointerCount == 2) {
                    val previousPhase = gesturePhase
                    val primaryIndex = event.findPointerIndex(primaryId).takeIf { it >= 0 } ?: 0
                    // This only classifies a two-finger tap; it never gates promotion to scrolling.
                    val eligibleForTwoFingerTap = previousPhase == GesturePhase.PENDING_SINGLE_FINGER &&
                        !rightClickArmed &&
                        fingerArrivalElapsed in 0L..220L &&
                        hypot(event.getX(primaryIndex) - downX, event.getY(primaryIndex) - downY) < 12f * density
                    flushPendingOutboundInput()
                    rightClickRunnable?.let(gestureHandler::removeCallbacks)
                    rightClickRunnable = null
                    precisionHoldRunnable?.let(gestureHandler::removeCallbacks)
                    precisionHoldRunnable = null
                    rightClickConsumed = true
                    rightClickArmed = false
                    lastPointerTapUpTime = Long.MIN_VALUE
                    releaseLeftMouseDown()
                    gesturePhase = GesturePhase.TWO_FINGER_ACTIVE
                    twoFingerTapCandidate = eligibleForTwoFingerTap
                    twoFingerPinching = false
                    twoFingerDownTime = event.eventTime
                    twoFingerFirstUpTime = Long.MIN_VALUE
                    twoFingerRemainingId = -1
                    scrollAxisLock.reset()
                    scrollVelocityX = 0f
                    scrollVelocityY = 0f
                    lastScrollEventTime = event.eventTime
                    updateMultiOrigin(event)
                    twoFingerStartCenterX = previousCenterX
                    twoFingerStartCenterY = previousCenterY
                    twoFingerInitialSpan = previousSpan
                    scrollRemainderX = 0f
                    scrollRemainderY = 0f
                }
                if (event.pointerCount == 3 && fingerArrivalElapsed <= 150L) {
                    gesturePhase = GesturePhase.THREE_FINGER_SWIPE
                    threeFingerDownTime = event.eventTime
                    threeFingerStartY = (event.getY(0) + event.getY(1) + event.getY(2)) / 3f
                    threeFingerTriggered = false
                    releaseLeftMouseDown()
                }
                multiGesture = true
            }
            MotionEvent.ACTION_MOVE -> {
                if (gesturePhase == GesturePhase.PENDING_SINGLE_FINGER) {
                    val dx = event.getX(0) - downX
                    val dy = event.getY(0) - downY
                    if (hypot(dx, dy) > touchSlop) {
                        rightClickRunnable?.let(gestureHandler::removeCallbacks)
                        val heldForDrag = event.eventTime - downTime >= 320L
                        if ((rightClickArmed && rightClickTriggerMode == "ON_RELEASE") || heldForDrag) {
                            // Hold-then-drag: hold armed, now moved -> select drag
                            gesturePhase = GesturePhase.SELECT_DRAG
                            rightClickArmed = false
                            val target = resolveTargetDesktopPoint(downX, downY)
                            primaryDownTarget = target
                            mouseDragMode = MouseDragMode.SELECT
                            mouseDragging = true
                            pressLeftMouseDown(target)
                            moved = true
                        } else if (pointerMode) {
                            gesturePhase = GesturePhase.TRACKPAD_CURSOR_MOVE
                            moved = true
                        } else {
                            gesturePhase = GesturePhase.DIRECT_TOUCH_DRAG
                            val target = resolveTargetDesktopPoint(downX, downY)
                            primaryDownTarget = target
                            pressLeftMouseDown(target)
                            moved = true
                        }
                    }
                } else if (gesturePhase == GesturePhase.PENDING_DOUBLE_TAP_HOLD) {
                    val fingerDx = event.getX(0) - downX
                    val fingerDy = event.getY(0) - downY
                    if ((event.eventTime - downTime >= 150L ||
                            (event.eventTime - downTime >= 110L && hypot(fingerDx, fingerDy) > touchSlop))) {
                        gesturePhase = GesturePhase.FREE_LEFT_BUTTON_DRAG
                        precisionHoldRunnable?.let(gestureHandler::removeCallbacks)
                        precisionHoldRunnable = null
                        val target = resolveTargetDesktopPoint(lastPointerTapX, lastPointerTapY)
                        primaryDownTarget = target
                        pressLeftMouseDown(target)
                        mouseDragMode = MouseDragMode.FREE_LEFT_BUTTON_DRAG
                        mouseDragging = true
                        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    }
                }

                if (gesturePhase == GesturePhase.TRACKPAD_CURSOR_MOVE) {
                    val index = event.findPointerIndex(primaryId)
                    if (index >= 0) {
                        val x = event.getX(index); val y = event.getY(index)
                        for (h in 0 until event.historySize) {
                            val hx = event.getHistoricalX(index, h); val hy = event.getHistoricalY(index, h)
                            val ht = event.getHistoricalEventTime(h)
                            val gain = ballisticGain(hx - lastX, hy - lastY, ht - lastMoveEventMs)
                            cursorX = (cursorX + (hx - lastX) * gain / viewport.scale).coerceIn(0f, (viewport.remoteWidth - 1).toFloat())
                            cursorY = (cursorY + (hy - lastY) * gain / viewport.scale).coerceIn(0f, (viewport.remoteHeight - 1).toFloat())
                            lastX = hx; lastY = hy; lastMoveEventMs = ht
                        }
                        val gain = ballisticGain(x - lastX, y - lastY, event.eventTime - lastMoveEventMs)
                        cursorX = (cursorX + (x - lastX) * gain / viewport.scale).coerceIn(0f, (viewport.remoteWidth - 1).toFloat())
                        cursorY = (cursorY + (y - lastY) * gain / viewport.scale).coerceIn(0f, (viewport.remoteHeight - 1).toFloat())
                        val target = resolveTargetDesktopPoint(x, y)
                        lastInputTarget = target
                        queuePointerMove(target)
                        lastX = x; lastY = y; lastMoveEventMs = event.eventTime
                    }
                } else if (gesturePhase == GesturePhase.DIRECT_TOUCH_DRAG) {
                    movePointerDrag(event.getX(0), event.getY(0))
                } else if (gesturePhase == GesturePhase.SELECT_DRAG || gesturePhase == GesturePhase.FREE_LEFT_BUTTON_DRAG) {
                    val index = event.findPointerIndex(primaryId).takeIf { it >= 0 } ?: 0
                    movePointerDrag(event.getX(index), event.getY(index))
                } else if (gesturePhase == GesturePhase.TWO_FINGER_ACTIVE &&
                    twoFingerTapCandidate && twoFingerRemainingId >= 0 && event.pointerCount == 1) {
                    val index = event.findPointerIndex(twoFingerRemainingId)
                    if (index >= 0 && hypot(
                            event.getX(index) - twoFingerRemainingStartX,
                            event.getY(index) - twoFingerRemainingStartY
                        ) >= 12f * density) {
                        twoFingerTapCandidate = false
                    }
                } else if (gesturePhase == GesturePhase.THREE_FINGER_SWIPE) {
                    if (event.pointerCount == 3) {
                        val elapsed = event.eventTime - threeFingerDownTime
                        val centerY = (event.getY(0) + event.getY(1) + event.getY(2)) / 3f
                        val downDistance = centerY - threeFingerStartY
                        if (!threeFingerTriggered && elapsed in 1L..400L && downDistance >= 48f * density) {
                            threeFingerTriggered = true
                            input.enqueueShortcut(0xE05B, 0xE037)
                            gesturePhase = GesturePhase.CONSUMED_WAIT_ALL_UP
                        }
                    }
                } else if (event.pointerCount >= 2 &&
                    (gesturePhase == GesturePhase.TWO_FINGER_ACTIVE ||
                        gesturePhase == GesturePhase.TWO_FINGER_SCROLL ||
                        gesturePhase == GesturePhase.TWO_FINGER_PINCH_ZOOM)) {
                        val centerX = (event.getX(0) + event.getX(1)) / 2f
                        val centerY = (event.getY(0) + event.getY(1)) / 2f
                        val span = hypot(event.getX(0) - event.getX(1), event.getY(0) - event.getY(1))
                        val dCenterX = centerX - previousCenterX
                        val dCenterY = centerY - previousCenterY
                        val centroidTravel = hypot(
                            centerX - twoFingerStartCenterX,
                            centerY - twoFingerStartCenterY
                        )
                        val spanTravel = abs(span - twoFingerInitialSpan)
                        if (centroidTravel >= 4f * density) {
                            twoFingerTapCandidate = false
                        }
                        var scrollJustActivated = false
                        if (gesturePhase == GesturePhase.TWO_FINGER_ACTIVE) {
                            if (!zoomLocked && spanTravel >= 14f * density &&
                                spanTravel > centroidTravel * 1.05f) {
                                gesturePhase = GesturePhase.TWO_FINGER_PINCH_ZOOM
                            } else {
                                if (scrollAxisLock.observe(dCenterX, dCenterY) != ScrollLockAxis.UNDECIDED) {
                                    gesturePhase = GesturePhase.TWO_FINGER_SCROLL
                                    scrollJustActivated = true
                                }
                            }
                            if (gesturePhase != GesturePhase.TWO_FINGER_ACTIVE) {
                                twoFingerTapCandidate = false
                            }
                        }
                        if (gesturePhase == GesturePhase.TWO_FINGER_PINCH_ZOOM) {
                            twoFingerPinching = true
                            val factor = if (previousSpan > touchSlop) span / previousSpan else 1f
                            viewport.transform(factor, dCenterX, dCenterY, previousCenterX, previousCenterY)
                        } else if (gesturePhase == GesturePhase.TWO_FINGER_SCROLL) {
                            val axis = scrollAxisLock.axis
                            val dx = if (scrollJustActivated) scrollAxisLock.initialDx else dCenterX
                            val dy = if (scrollJustActivated) scrollAxisLock.initialDy else dCenterY
                            if (axis != ScrollLockAxis.VERTICAL_Y) {
                                scrollRemainderX += -dx * pointerTwoFingerWheelScale * twoFingerScrollSensitivity
                                val wheel = scrollRemainderX.roundToInt()
                                scrollRemainderX -= wheel
                                queueWheel(true, cursorX.toInt(), cursorY.toInt(), wheel)
                            }
                            if (axis != ScrollLockAxis.HORIZONTAL_X) {
                                if (fixedKeyboardViewport && imeHeightPx > 0) {
                                    keyboardManualPan = true
                                    cursorFollowPaused = true
                                    viewport.setPanY(viewport.panY + dy, -keyboardMaxPanUp(), 0f)
                                } else {
                                    scrollRemainderY += dy * pointerTwoFingerWheelScale * twoFingerScrollSensitivity
                                    val wheel = scrollRemainderY.roundToInt()
                                    scrollRemainderY -= wheel
                                    queueWheel(false, cursorX.toInt(), cursorY.toInt(), wheel)
                                }
                            }
                            val now = event.eventTime
                            val elapsed = now - lastScrollEventTime
                            if (elapsed > 80L) {
                                scrollVelocityX = 0f
                                scrollVelocityY = 0f
                            } else {
                                val dt = elapsed.coerceAtLeast(4L).toFloat()
                                val frameWheelDx = -dCenterX * pointerTwoFingerWheelScale * twoFingerScrollSensitivity
                                val frameWheelDy = dCenterY * pointerTwoFingerWheelScale * twoFingerScrollSensitivity
                                val velocityX = if (axis == ScrollLockAxis.VERTICAL_Y) {
                                    0f
                                } else {
                                    frameWheelDx / dt * 1000f
                                }
                                val velocityY = if (axis == ScrollLockAxis.HORIZONTAL_X || keyboardManualPan) {
                                    0f
                                } else {
                                    frameWheelDy / dt * 1000f
                                }
                                scrollVelocityX = scrollVelocityX * 0.6f + velocityX * 0.4f
                                scrollVelocityY = scrollVelocityY * 0.6f + velocityY * 0.4f
                            }
                            lastScrollEventTime = now
                        } else {
                            lastScrollEventTime = event.eventTime
                        }
                        updateMultiOrigin(event)
                        postInvalidateOnAnimation()
                }
            }
            MotionEvent.ACTION_POINTER_UP -> {
                if (event.pointerCount == 2 &&
                    gesturePhase in setOf(GesturePhase.SELECT_DRAG, GesturePhase.FREE_LEFT_BUTTON_DRAG) &&
                    event.getPointerId(event.actionIndex) == primaryId) {
                    val remainingIndex = if (event.actionIndex == 0) 1 else 0
                    primaryId = event.getPointerId(remainingIndex)
                    lastX = event.getX(remainingIndex)
                    lastY = event.getY(remainingIndex)
                }
                if (event.pointerCount == 2 && gesturePhase in setOf(
                        GesturePhase.TWO_FINGER_ACTIVE,
                        GesturePhase.TWO_FINGER_SCROLL,
                        GesturePhase.TWO_FINGER_PINCH_ZOOM
                    )
                ) {
                    val awaitingTapRelease = gesturePhase == GesturePhase.TWO_FINGER_ACTIVE &&
                        twoFingerTapCandidate && !twoFingerPinching &&
                        event.eventTime - twoFingerDownTime < 220L
                    if (awaitingTapRelease) {
                        twoFingerFirstUpTime = event.eventTime
                        val remainingIndex = if (event.actionIndex == 0) 1 else 0
                        twoFingerRemainingId = event.getPointerId(remainingIndex)
                        twoFingerRemainingStartX = event.getX(remainingIndex)
                        twoFingerRemainingStartY = event.getY(remainingIndex)
                    } else {
                        twoFingerTapCandidate = false
                        if (gesturePhase == GesturePhase.TWO_FINGER_SCROLL &&
                            scrollAxisLock.axis != ScrollLockAxis.UNDECIDED) {
                            flushPendingOutboundInput()
                            if (!keyboardManualPan) {
                                startFrameFling()
                            }
                        }
                        if (pointerMode) {
                            val remainingIndex = if (event.actionIndex == 0) 1 else 0
                            primaryId = event.getPointerId(remainingIndex)
                            lastX = event.getX(remainingIndex)
                            lastY = event.getY(remainingIndex)
                            lastMoveEventMs = event.eventTime
                            gesturePhase = GesturePhase.TRACKPAD_CURSOR_MOVE
                        } else {
                            gesturePhase = GesturePhase.CONSUMED_WAIT_ALL_UP
                        }
                        scrollVelocityX = 0f
                        scrollVelocityY = 0f
                        scrollRemainderX = 0f
                        scrollRemainderY = 0f
                    }
                }
                multiGesture = true
                previousSpan = 0f
            }
            MotionEvent.ACTION_UP -> try {
                rightClickRunnable?.let(gestureHandler::removeCallbacks)
                precisionHoldRunnable?.let(gestureHandler::removeCallbacks)
                precisionHoldRunnable = null
                if (gesturePhase == GesturePhase.TRACKPAD_CURSOR_MOVE) {
                    val index = event.findPointerIndex(primaryId)
                    if (index >= 0) {
                        val x = event.getX(index)
                        val y = event.getY(index)
                        val gain = ballisticGain(x - lastX, y - lastY, event.eventTime - lastMoveEventMs)
                        cursorX = (cursorX + (x - lastX) * gain / viewport.scale)
                            .coerceIn(0f, (viewport.remoteWidth - 1).toFloat())
                        cursorY = (cursorY + (y - lastY) * gain / viewport.scale)
                            .coerceIn(0f, (viewport.remoteHeight - 1).toFloat())
                        lastX = x
                        lastY = y
                        val target = resolveTargetDesktopPoint(x, y)
                        lastInputTarget = target
                        queuePointerMove(target)
                    }
                }
                // Determine next phase before cleanup; PENDING_SECOND_TAP must survive.
                var nextPhase = GesturePhase.IDLE
                when (gesturePhase) {
                    GesturePhase.PENDING_SINGLE_FINGER -> {
                        val movement = hypot(event.x - downX, event.y - downY)
                        if (movement <= touchSlop && event.eventTime - downTime < rightClickHoldDelayMs) {
                            nextPhase = GesturePhase.PENDING_SECOND_TAP
                            lastPointerTapUpTime = event.eventTime
                            lastPointerTapX = event.x
                            lastPointerTapY = event.y
                            rightClickRunnable = Runnable {
                                if (gesturePhase == GesturePhase.PENDING_SECOND_TAP) {
                                    val target = resolveTargetDesktopPoint(lastPointerTapX, lastPointerTapY)
                                    val screen = viewport.toScreen(target.x, target.y)
                                    triggerTapRipple(screen.x, screen.y)
                                    enqueuePointerClick(target, 1)
                                    gesturePhase = GesturePhase.IDLE
                                    performClick()
                                }
                            }.also { gestureHandler.postDelayed(it, 240L) }
                        } else if (rightClickArmed && rightClickTriggerMode == "ON_RELEASE" &&
                            movement <= touchSlop) {
                            val target = resolveTargetDesktopPoint(event.x, event.y)
                            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            enqueuePointerClick(target, 2)
                        }
                    }
                    GesturePhase.PENDING_DOUBLE_TAP_HOLD -> {
                        val movement = hypot(event.x - downX, event.y - downY)
                        if (event.eventTime - downTime >= 150L) {
                            val target = resolveTargetDesktopPoint(lastPointerTapX, lastPointerTapY)
                            primaryDownTarget = target
                            mouseDragMode = MouseDragMode.FREE_LEFT_BUTTON_DRAG
                            pressLeftMouseDown(target)
                        } else if (movement <= touchSlop) {
                            val target = resolveTargetDesktopPoint(event.x, event.y)
                            val screen = viewport.toScreen(target.x, target.y)
                            triggerTapRipple(screen.x, screen.y)
                            enqueuePointerClick(target, 1)
                            gestureHandler.postDelayed({
                                enqueuePointerClick(target, 1)
                            }, 40L)
                        }
                    }
                    GesturePhase.TRACKPAD_CURSOR_MOVE -> flushPendingOutboundInput()
                    GesturePhase.DIRECT_TOUCH_DRAG -> {
                        movePointerDrag(event.x, event.y)
                        releaseLeftMouseDown()
                    }
                    GesturePhase.SELECT_DRAG, GesturePhase.FREE_LEFT_BUTTON_DRAG -> {
                        val index = event.findPointerIndex(primaryId).takeIf { it >= 0 } ?: 0
                        movePointerDrag(event.getX(index), event.getY(index))
                        val target = resolveTargetDesktopPoint(event.x, event.y)
                        releaseLeftMouseUp(target)
                    }
                    GesturePhase.TWO_FINGER_SCROLL -> {
                        if (scrollAxisLock.axis != ScrollLockAxis.UNDECIDED) {
                            flushPendingOutboundInput()
                            if (!keyboardManualPan) {
                                startFrameFling()
                            }
                        }
                    }
                    GesturePhase.TWO_FINGER_ACTIVE -> {
                        if (twoFingerTapCandidate &&
                            twoFingerFirstUpTime != Long.MIN_VALUE &&
                            event.eventTime - twoFingerDownTime < 220L &&
                            twoFingerFirstUpTime - twoFingerDownTime < 220L &&
                            event.eventTime - twoFingerFirstUpTime < 220L &&
                            hypot(event.x - twoFingerRemainingStartX, event.y - twoFingerRemainingStartY) < 12f * density
                        ) {
                            if (twoFingerTapAction == "KEYBOARD") {
                                showKeyboard()
                            } else {
                                val target = resolveTargetDesktopPoint(previousCenterX, previousCenterY)
                                lastInputTarget = target
                                val screen = viewport.toScreen(target.x, target.y)
                                triggerTapRipple(screen.x, screen.y)
                                enqueuePointerClick(target, 2)
                            }
                        }
                    }
                    else -> Unit
                }
                primaryId = -1; multiGesture = false; mouseDragging = false
                mouseDragMode = MouseDragMode.NONE
                twoFingerTapCandidate = false; twoFingerPinching = false
                twoFingerFirstUpTime = Long.MIN_VALUE
                twoFingerRemainingId = -1
                keyboardManualPan = false
                scrollAxisLock.reset()
                scrollVelocityX = 0f; scrollVelocityY = 0f
                scrollRemainderX = 0f; scrollRemainderY = 0f
                gesturePhase = nextPhase
                rightClickArmed = false
                parent?.requestDisallowInterceptTouchEvent(false)
                invalidate()
            } finally {
                releaseLeftMouseDown()
            }
            MotionEvent.ACTION_CANCEL -> cancelGesture()
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private fun updateMultiOrigin(event: MotionEvent) {
        previousCenterX = (event.getX(0) + event.getX(1)) / 2f
        previousCenterY = (event.getY(0) + event.getY(1)) / 2f
        previousSpan = hypot(event.getX(0) - event.getX(1), event.getY(0) - event.getY(1))
    }

    private fun cancelGesture() {
        rightClickRunnable?.let(gestureHandler::removeCallbacks)
        rightClickRunnable = null
        precisionHoldRunnable?.let(gestureHandler::removeCallbacks)
        precisionHoldRunnable = null
        rightClickConsumed = false
        rightClickArmed = false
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
        primaryId = -1; mouseButtons = 0; multiGesture = false; keyboardManualPan = false
        lastPointerTapUpTime = Long.MIN_VALUE
        twoFingerTapCandidate = false; twoFingerPinching = false
        twoFingerFirstUpTime = Long.MIN_VALUE
        twoFingerRemainingId = -1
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
        queuePointerMove(remote)
        val current = if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) {
            0
        } else event.buttonState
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
                    val activeModifier = modifierState.hasModifiers
                    if (activeModifier && textString.isNotEmpty()) {
                        textString.forEach { character ->
                            val scancode = when (character.lowercaseChar()) {
                                'a' -> 0x1E; 'b' -> 0x30; 'c' -> 0x2E; 'd' -> 0x20
                                'e' -> 0x12; 'f' -> 0x21; 'g' -> 0x22; 'h' -> 0x23
                                'i' -> 0x17; 'j' -> 0x24; 'k' -> 0x25; 'l' -> 0x26
                                'm' -> 0x32; 'n' -> 0x31; 'o' -> 0x18; 'p' -> 0x19
                                'q' -> 0x10; 'r' -> 0x13; 's' -> 0x1F; 't' -> 0x14
                                'u' -> 0x16; 'v' -> 0x2F; 'w' -> 0x11; 'x' -> 0x2D
                                'y' -> 0x15; 'z' -> 0x2C; '\n' -> 0x1C; '\t' -> 0x0F
                                ' ' -> 0x39; in '0'..'9' -> 0x0B + (character - '0')
                                else -> 0
                            }
                            if (scancode != 0) input.enqueueKeyStroke(scancode)
                        }
                    } else {
                        buffer.commit(textString)
                    }
                    if (textString.isNotEmpty()) releaseActiveModifiers()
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
