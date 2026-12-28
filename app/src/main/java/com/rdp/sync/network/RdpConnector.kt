package com.rdp.sync.network

import android.content.Context
import java.io.File
import android.graphics.Bitmap
import android.graphics.Rect
import android.util.Log
import android.os.SystemClock
import java.nio.ByteBuffer
import android.content.ClipboardManager
import android.content.ClipData
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.DocumentsContract
import com.rdp.sync.display.*
import com.rdp.sync.sharedspace.SharedSpaceListingResult
import com.rdp.sync.sharedspace.SharedSpaceReadResult
import com.rdp.sync.storage.PhoneStorageAccess
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object RdpConnector {
    init {
        System.loadLibrary("rdpsync")
    }

    external fun nativeConnect(host: String, port: Int, username: String, password: String, domain: String, width: Int, height: Int): Int
    external fun nativeConnect2(host: String, port: Int, username: String, password: String, domain: String, serverName: String, width: Int, height: Int): Int
    external fun nativeConnect3(host: String, port: Int, username: String, password: String, domain: String, serverName: String, width: Int, height: Int, enableTouchInput: Boolean): Int
    external fun nativeConnect4(host: String, port: Int, username: String, password: String, domain: String, serverName: String, width: Int, height: Int, enableTouchInput: Boolean, compatMode: Boolean): Int
    external fun nativeConnect5(host: String, port: Int, username: String, password: String, domain: String, serverName: String, width: Int, height: Int, enableTouchInput: Boolean, compatMode: Boolean, expectedFingerprint: String): Int
    external fun nativeConnect6(host: String, port: Int, username: String, password: String, domain: String, serverName: String, width: Int, height: Int, enableTouchInput: Boolean, compatMode: Boolean, expectedFingerprint: String, fileTransferEnabled: Boolean): Int
    external fun nativeConnect7(host: String, port: Int, username: String, password: String, domain: String, serverName: String, width: Int, height: Int, enableTouchInput: Boolean, compatMode: Boolean, expectedFingerprint: String, fileTransferEnabled: Boolean, sharedSpaceMode: Int): Int
    external fun nativeConnect8(host: String, port: Int, username: String, password: String, domain: String, serverName: String, width: Int, height: Int, enableTouchInput: Boolean, compatMode: Boolean, expectedFingerprint: String, fileTransferEnabled: Boolean, sharedSpaceMode: Int, hardwareDecode: Boolean, clipboardSync: Boolean, remoteAudio: Boolean, adminMode: Boolean): Int
    external fun nativeConnect9(host: String, port: Int, username: String, password: String, domain: String, serverName: String, width: Int, height: Int, enableTouchInput: Boolean, compatMode: Boolean, expectedFingerprint: String, fileTransferEnabled: Boolean, sharedSpaceMode: Int, hardwareDecode: Boolean, clipboardSync: Boolean, remoteAudio: Boolean, adminMode: Boolean, scalingPercent: Int): Int
    external fun nativeConnect10(host: String, port: Int, username: String, password: String, domain: String, serverName: String, width: Int, height: Int, enableTouchInput: Boolean, compatMode: Boolean, expectedFingerprint: String, fileTransferEnabled: Boolean, sharedSpaceMode: Int, hardwareDecode: Boolean, clipboardSync: Boolean, remoteAudio: Boolean, adminMode: Boolean, scalingPercent: Int, launchMode: String, remoteAppProgram: String, remoteAppArgs: String, remoteAppWorkDir: String): Int
    /**
     * Creates an additional native session and returns its stable session id (>0), or 0 on failure.
     * Existing sessions stay alive; the new session becomes the active JNI session.
     */
    external fun nativeConnect11(host: String, port: Int, username: String, password: String, domain: String, serverName: String, width: Int, height: Int, enableTouchInput: Boolean, compatMode: Boolean, expectedFingerprint: String, fileTransferEnabled: Boolean, sharedSpaceMode: Int, hardwareDecode: Boolean, clipboardSync: Boolean, remoteAudio: Boolean, adminMode: Boolean, scalingPercent: Int, launchMode: String, remoteAppProgram: String, remoteAppArgs: String, remoteAppWorkDir: String): Long
    external fun nativeActiveSessionId(): Long
    external fun nativeSetActiveSession(id: Long): Boolean
    external fun nativeCloseSession(id: Long): Int
    external fun nativeLiveSessionIds(): LongArray
    external fun nativeIsSessionAlive(id: Long): Boolean
    external fun nativeSessionConnected(id: Long): Boolean
    external fun nativeSessionStatus(id: Long): String
    external fun nativeSessionPing(id: Long): Int
    external fun nativeSetPhoneStorageRoot(path: String): Boolean
    external fun nativeSharedDriveState(): LongArray
    external fun nativeSharedDriveRevoke(expectedGeneration: Long): Int
    /** Fixed Shared-space staging ceiling; the clipboard accessor remains separately limited. */
    external fun nativeSharedSpaceOpenStaged(directoryId: String, fileId: String, expectedSize: Long): Int
    external fun nativeSharedSpaceList(path: String): SharedSpaceListingResult
    external fun nativeSharedSpaceOpenExport(path: String): LongArray
    external fun nativeSharedSpaceReadExport(handle: Long, offset: Long, length: Int): SharedSpaceReadResult
    external fun nativeSharedSpaceCloseExport(handle: Long): Int
    external fun nativeSharedSpaceImport(fd: Int, size: Long, parent: String, name: String, token: Long): Int
    external fun nativeSharedSpaceBeginImport(token: Long): Int
    external fun nativeSharedSpaceEndImport(token: Long): Int
    external fun nativeSharedSpaceCancelImport(token: Long)
    external fun nativeSharedSpaceSpace(): LongArray
    external fun nativeSharedSpaceMkdir(path: String): Int
    external fun nativeSharedSpaceRename(oldPath: String, newPath: String): Int
    external fun nativeSharedSpaceDelete(path: String): Int
    external fun nativeSharedSpaceOpenImportDirectory(path: String): LongArray
    external fun nativeSharedSpaceOpenMutation(path: String): LongArray
    external fun nativeSharedSpaceImportToDirectory(fd: Int, size: Long, parentHandle: Long, name: String, token: Long): Int
    external fun nativeSharedSpaceMkdirSelection(parentHandle: Long, name: String): Int
    external fun nativeSharedSpaceRenameSelection(handle: Long, newPath: String): Int
    external fun nativeSharedSpaceDeleteSelection(handle: Long): Int
    external fun nativeFileTransferState(): LongArray
    /** Owned readonly CLOEXEC fd; only app-private UUID staging IDs are accepted. */
    external fun nativeFileTransferOpenStaged(directoryId: String, fileId: String, expectedSize: Long): Int
    external fun nativeFileTransferOffer(expectedSessionGeneration: Long, names: Array<String>, sizes: LongArray, fds: IntArray): Long
    external fun nativeFileTransferOfferRetained(token: Long): Boolean
    external fun nativeFileTransferCancel(token: Long): Int
    external fun nativeFileTransferRequestList(expectedSessionGeneration: Long): Long
    external fun nativeFileTransferNames(token: Long): Array<String>?
    external fun nativeFileTransferSizes(token: Long): LongArray?
    external fun nativeFileTransferRequestChunk(token: Long, index: Int, offset: Long, length: Int): Int
    external fun nativeFileTransferTakeChunk(token: Long): ByteArray?
    external fun nativeFileTransferFinishReceive(token: Long): Int
    fun sessionGeneration(): Long = safeNative("sessionGeneration", 0L) { nativeGetTelemetry().getOrElse(11) { 0L } }
    external fun nativeGetCertificateChallenge(): Array<String>?
    external fun nativeDisconnect(): Int
    external fun nativeIsConnected(): Boolean
    external fun nativeHasConnected(): Boolean
    external fun nativeConnectFinished(): Boolean
    external fun nativeGetStatus(): String
    external fun nativeGetDiag(): String
    external fun nativeSetLibDir(path: String)
    external fun nativeInitialize(homePath: String, cachePath: String): Boolean
    /** Allocates/frees a context without connecting; used by runtime diagnostics and instrumentation. */
    external fun nativeCheckRuntime(): Boolean
    external fun nativeGetFrameArgb(width: Int, height: Int): IntArray?
    external fun nativeGetFrameId(): Long
    external fun nativeCopyFrameArgb(buffer: IntArray): Long
    external fun nativeCopyFrameDirtyArgb(buffer: IntArray, dirty: IntArray): Long
    external fun nativeCopyFrameToBitmap(bitmap: Bitmap, dirty: IntArray, forceFull: Boolean): Long
    external fun nativeSendPointerEvent(x: Int, y: Int, button: Int): Int
    external fun nativeSendMouseMove(x: Int, y: Int, button: Int): Int
    external fun nativeSendWheelEvent(x: Int, y: Int, delta: Int): Int
    external fun nativeSendHWheelEvent(x: Int, y: Int, delta: Int): Int
    external fun nativeSendTouchEvent(pointerId: Int, eventType: Int, x: Int, y: Int): Int
    external fun nativeSendKeyEvent(keyCode: Int, down: Int): Int
    external fun nativeSendUnicodeChar(code: Int): Int
    external fun nativeSendClipboardText(text: String): Int
    external fun nativeSetSurfaceAvailable(available: Boolean)
    external fun nativeGetRemoteClipboardText(): String?
    external fun nativeSendUbuntuText(text: String, mode: Int): Int
    external fun nativeGetPeerOsMajor(): Int
    external fun nativeEnableNextTextBridge(enabled: Boolean)
    external fun nativeEnableNextHardwareDecode(enabled: Boolean)
    external fun nativeGetWidth(): Int
    external fun nativeGetHeight(): Int
    external fun nativeRequestResize(width: Int, height: Int, desktopScale: Int): Int
    external fun nativeRequestDisplayResize(width: Int, height: Int, scalingPercent: Int): Int
    external fun nativeGetDisplayControlState(): Int
    external fun nativeGetTelemetry(): LongArray
    external fun nativeSendMouseButton(x: Int, y: Int, button: Int, down: Boolean): Int

    private const val TAG = "RdpConnector"
    @Volatile private var lastKotlinError: String = ""
    @Volatile private var lastDisconnectErrorCode: Int? = null
    @Volatile private var lastDisconnectReason: String = ""
    @Volatile private var resolvedTargetWidth = 1280
    @Volatile private var resolvedTargetHeight = 720
    @Volatile private var resolvedScaleFactor = 100
    @Volatile private var nativeInitialized = false
    @Volatile private var appContext: Context? = null
    @Volatile var clipboardSyncEnabled = false
        private set
    private val clipboardLock = Any()
    @Volatile private var bufferedAndroidClipboard = ""
    @Volatile private var lastSyncedClipboardText = ""
    private val mainHandler = Handler(Looper.getMainLooper())
    private val filePullScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile private var pendingQuickFilePull = false
    @Volatile private var quickFilePullExpiresAt = 0L
    @Volatile private var quickFileFolderUri = ""
    @Volatile private var quickFileFolderPath = ""

    fun requestQuickFilePull(folderUri: String = "", folderPath: String = "") {
        pendingQuickFilePull = true
        quickFileFolderUri = folderUri
        quickFileFolderPath = folderPath
        val expiry = SystemClock.elapsedRealtime() + 10_000L
        quickFilePullExpiresAt = expiry
        mainHandler.postDelayed({
            if (quickFilePullExpiresAt == expiry) pendingQuickFilePull = false
        }, 10_000L)
    }

    fun clearQuickFilePull() {
        val delayMillis = (quickFilePullExpiresAt - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
        if (delayMillis == 0L) pendingQuickFilePull = false
        else mainHandler.postDelayed({
            if (SystemClock.elapsedRealtime() >= quickFilePullExpiresAt) pendingQuickFilePull = false
        }, delayMillis)
    }

    fun onDisconnected(errorCode: Int, reason: String) {
        lastDisconnectErrorCode = errorCode
        lastDisconnectReason = reason
        resetFrameCache()
        resetCursorState()
    }

    fun disconnectInfo(): String {
        val code = lastDisconnectErrorCode ?: return ""
        val reason = lastDisconnectReason
        return "0x%08X%s".format(code, if (reason.isBlank()) "" else " · $reason")
    }

    fun disconnectErrorCodeCaption(): String = disconnectInfo()

    /** FreeRDP/WinPR requires a writable HOME even on Android before context creation. */
    @Synchronized fun initialize(context: Context): Boolean {
        if (nativeInitialized) return true
        val app = context.applicationContext
        appContext = app
        nativeInitialized = try {
            val home = File(app.noBackupFilesDir, "freerdp")
            val cache = File(app.cacheDir, "freerdp")
            (home.isDirectory || home.mkdirs()) && (cache.isDirectory || cache.mkdirs()) &&
                nativeInitialize(home.absolutePath, cache.absolutePath)
        } catch (_: Exception) { false }
        if (!nativeInitialized) lastKotlinError = "远程桌面运行目录初始化失败，请检查本机可用存储空间。"
        return nativeInitialized
    }
    private var cachedBitmap: Bitmap? = null
    private var cachedFrameId = 0L
    private val dirtyScratch = IntArray(4)
    private val frameLock = Any()
    data class CursorSnapshot(
        val bitmap: Bitmap?,
        val hotSpotX: Int,
        val hotSpotY: Int,
        val visible: Boolean,
        val useDefaultCursor: Boolean,
        val hasServerBitmap: Boolean,
        val positionReceived: Boolean,
        val desktopX: Float,
        val desktopY: Float,
        val revision: Long
    )
    private val cursorLock = Any()
    private var cursorBitmap: Bitmap? = null
    private var cursorHotSpotX = 0
    private var cursorHotSpotY = 0
    private var cursorVisible = true
    private var useDefaultCursor = true
    private var hasServerCursorBitmap = false
    private var serverCursorPositionReceived = false
    private var cursorDesktopX = 0f
    private var cursorDesktopY = 0f
    private var cursorRevision = 0L

    @Volatile var rdpeiConnected = false
    @Volatile var rdpeiDisabled = false
    @Volatile var compatMode = false
    @Volatile var touchFailedCode = 0

    data class DisplayStatus(
        val summary: String,
        val reconnectRequired: Boolean,
        val actual: DesktopSize,
        val requested: DesktopSize?,
        val quality: DisplayQuality,
        val capability: Int,
        val adaptiveReason: String
    )

    private var displaySettings = SessionDisplaySettings()
    private val adaptiveController = AdaptiveQualityController()
    private var renderFrames = 0L
    private var renderCopyNanos = 0L
    private var renderDrawNanos = 0L
    private var lastSampleFrames = 0L
    private var lastSampleCopyNanos = 0L
    private var lastSampleDrawNanos = 0L
    private var adaptiveReason = "自适应已关闭"
    private var connectedAtMillis = 0L
    private var lastDisplayStatus = DisplayStatus("等待连接", false, DesktopSize(1280, 720), null,
        DisplayQuality.BALANCED, 0, "自适应已关闭")

    @Synchronized fun configureDisplay(settings: SessionDisplaySettings) {
        if (displaySettings == settings) return
        displaySettings = settings
        adaptiveController.reset(settings.quality)
        adaptiveReason = if (settings.adaptive) "等待有效网络测量" else "自适应已关闭"
    }

    @Synchronized fun getDisplaySettings(): SessionDisplaySettings = displaySettings
    @Synchronized fun targetFrameRate(): Int = if (displaySettings.adaptive) adaptiveController.quality.maxFps else displaySettings.quality.maxFps
    @Synchronized fun recordRenderedFrame(copyNanos: Long, drawNanos: Long) {
        renderFrames++
        renderCopyNanos += copyNanos.coerceAtLeast(0)
        renderDrawNanos += drawNanos.coerceAtLeast(0)
    }

    @Synchronized fun updateDisplay(): DisplayStatus {
        val now = SystemClock.elapsedRealtime()
        val stats = safeNative("telemetry", longArrayOf()) { nativeGetTelemetry() }
        val frames = (renderFrames - lastSampleFrames).coerceAtLeast(0)
        val sample = QualitySample(now,
            stats.getOrNull(5)?.takeIf { it > 0 }, stats.getOrNull(6)?.takeIf { it > 0 },
            stats.getOrNull(7)?.takeIf { it >= 0 }, frames,
            if (frames > 0) (renderCopyNanos - lastSampleCopyNanos) / frames / 1_000_000.0 else 0.0,
            if (frames > 0) (renderDrawNanos - lastSampleDrawNanos) / frames / 1_000_000.0 else 0.0)
        lastSampleFrames = renderFrames; lastSampleCopyNanos = renderCopyNanos; lastSampleDrawNanos = renderDrawNanos
        if (displaySettings.adaptive) adaptiveReason = adaptiveController.observe(sample, displaySettings.quality).reason
        val quality = if (displaySettings.adaptive) adaptiveController.quality else displaySettings.quality
        val actual = if (stats.size >= 10 && stats[8] in 1..4096 && stats[9] in 1..4096)
            DesktopSize(stats[8].toInt(), stats[9].toInt()) else lastDisplayStatus.actual
        val desired = DesktopSize(resolvedTargetWidth, resolvedTargetHeight)
        val capability = safeNative("displayControl", 0) { nativeGetDisplayControlState() }
        val unsupported = capability < 0 || (capability != 2 && now - connectedAtMillis > 8_000)
        val network = if (sample.networkSampleAgeMillis?.let { it <= 10_000 } == true && sample.rttMillis != null)
            " · RTT ${sample.rttMillis} ms" else if (displaySettings.adaptive) " · 网络测量不可用 / 等待中" else ""
        val resolution = "${actual.width} × ${actual.height}"
        val summary = when {
            capability == 2 && desired != actual -> "$resolution → ${desired.width} × ${desired.height}（等待服务器）"
            unsupported && desired != actual -> "$resolution · 服务器未启用动态分辨率；重连应用设置"
            else -> "$resolution · ${quality.title}$network" + if (displaySettings.adaptive) " · $adaptiveReason" else ""
        }
        lastDisplayStatus = DisplayStatus(summary, unsupported && desired != actual,
            actual, null, quality, capability, adaptiveReason)
        return lastDisplayStatus
    }

    @Synchronized fun pollDisplayStatus(): DisplayStatus = lastDisplayStatus

    data class FrameBitmap(val bitmap: Bitmap, val frameId: Long, val dirtyRect: Rect)

    fun connectDevice(host: String, port: Int, username: String, password: String, domain: String, rdpServerName: String = "", width: Int = 1280, height: Int = 720, enableTouchInput: Boolean = true, compatibilityMode: Boolean = false, expectedFingerprint: String = "", fileTransferEnabled: Boolean = false, sharedDriveMode: SharedDriveMode = SharedDriveMode.OFF, hardwareDecode: Boolean = false, clipboardSync: Boolean = true, remoteAudio: Boolean = true, adminMode: Boolean = false, scalingPercent: Int = 100, launchMode: String = "DESKTOP", remoteAppProgram: String = "", remoteAppArgs: String = "", remoteAppWorkDir: String = ""): Boolean =
        connectSession(host, port, username, password, domain, rdpServerName, width, height,
            enableTouchInput, compatibilityMode, expectedFingerprint, fileTransferEnabled,
            sharedDriveMode, hardwareDecode, clipboardSync, remoteAudio, adminMode, scalingPercent,
            launchMode, remoteAppProgram, remoteAppArgs, remoteAppWorkDir) > 0

    /**
     * Opens an additional session without tearing down existing ones and returns its id.
     * The native "next connection" option atomics are set inside [connectLock] so
     * concurrent requests cannot consume each other's options.
     */
    fun connectSession(host: String, port: Int, username: String, password: String, domain: String, rdpServerName: String = "", width: Int = 1280, height: Int = 720, enableTouchInput: Boolean = true, compatibilityMode: Boolean = false, expectedFingerprint: String = "", fileTransferEnabled: Boolean = false, sharedDriveMode: SharedDriveMode = SharedDriveMode.OFF, hardwareDecode: Boolean = false, clipboardSync: Boolean = true, remoteAudio: Boolean = true, adminMode: Boolean = false, scalingPercent: Int = 100, launchMode: String = "DESKTOP", remoteAppProgram: String = "", remoteAppArgs: String = "", remoteAppWorkDir: String = ""): Long {
        if (!nativeInitialized) {
            lastKotlinError = "远程桌面运行目录未初始化，请重新打开应用并检查本机存储空间。"
            return 0L
        }
        return try {
            synchronized(connectLock) {
                lastKotlinError = ""
                lastDisconnectErrorCode = null
                lastDisconnectReason = ""
                synchronized(this) {
                    resolvedTargetWidth = width
                    resolvedTargetHeight = height
                    resolvedScaleFactor = scalingPercent.coerceIn(100, 500)
                    adaptiveController.reset(displaySettings.quality)
                    connectedAtMillis = SystemClock.elapsedRealtime()
                    renderFrames = 0; renderCopyNanos = 0; renderDrawNanos = 0
                    lastSampleFrames = 0; lastSampleCopyNanos = 0; lastSampleDrawNanos = 0
                }
                resetFrameCache()
                resetCursorState()
                compatMode = compatibilityMode
                clipboardSyncEnabled = clipboardSync && !compatibilityMode
                synchronized(clipboardLock) {
                    lastSyncedClipboardText = ""
                }
                rdpeiConnected = false
                rdpeiDisabled = !enableTouchInput
                touchFailedCode = 0
                nativeEnableNextTextBridge(!compatibilityMode)
                nativeEnableNextHardwareDecode(!compatibilityMode && hardwareDecode)
                val ctx = appContext
                val storageRoot = PhoneStorageAccess.storageRootPath()
                val effectiveDriveMode = effectiveSharedDriveMode(
                    sharedDriveMode,
                    ctx != null && PhoneStorageAccess.hasAllFilesAccess(ctx),
                    File(storageRoot).isDirectory
                )
                if (!nativeSetPhoneStorageRoot(if (effectiveDriveMode == SharedDriveMode.OFF) "" else storageRoot)) {
                    lastKotlinError = "无法安全设置手机存储共享目录。"
                    return 0L
                }
                val id = nativeConnect11(
                    host.trim(), port, username.trim(), password, domain.trim(), rdpServerName.trim(),
                    width, height, enableTouchInput, compatibilityMode, expectedFingerprint,
                    fileTransferEnabled || clipboardSync, effectiveDriveMode.nativeValue,
                    !compatibilityMode && hardwareDecode, clipboardSync, remoteAudio, adminMode, scalingPercent.coerceIn(100, 500), launchMode, remoteAppProgram, remoteAppArgs, remoteAppWorkDir
                )
                Log.d(TAG, "Connect result: $id")
                if (id > 0) clipboardBySession[id] = clipboardSync && !compatibilityMode
                id
            }
        } catch (e: Throwable) {
            lastKotlinError = "Native ${e::class.java.simpleName}: ${e.message}"
            Log.e(TAG, lastKotlinError, e)
            0L
        }
    }

    /** Switches the legacy JNI surface (frames, input, telemetry) to [id]. */
    fun setActiveSession(id: Long): Boolean {
        if (id <= 0L) return false
        val ok = safeNative("setActiveSession", false) { nativeSetActiveSession(id) }
        if (ok) {
            clipboardSyncEnabled = clipboardBySession[id] ?: false
            compatMode = false
            resetFrameCache()
            resetCursorState()
        }
        return ok
    }

    fun activeSessionId(): Long = safeNative("activeSessionId", 0L) { nativeActiveSessionId() }
    fun liveSessionIds(): LongArray = safeNative("liveSessionIds", LongArray(0)) { nativeLiveSessionIds() }
    fun isSessionAlive(id: Long): Boolean = id > 0L && safeNative("isSessionAlive", false) { nativeIsSessionAlive(id) }
    fun sessionConnected(id: Long): Boolean = id > 0L && safeNative("sessionConnected", false) { nativeSessionConnected(id) }
    fun sessionStatus(id: Long): String = if (id > 0L) safeNative("sessionStatus", "") { nativeSessionStatus(id) } else ""
    fun sessionPing(id: Long): Int = if (id > 0L) safeNative("sessionPing", -1) { nativeSessionPing(id) } else -1

    /** Closes one session; other sessions keep running. Returns true when it existed. */
    fun closeSession(id: Long): Boolean {
        if (id <= 0L) return false
        clipboardBySession.remove(id)
        val ok = safeNative("closeSession", -1) { nativeCloseSession(id) } == 0
        if (ok) {
            resetFrameCache()
            resetCursorState()
        }
        return ok
    }

    private val connectLock = Any()
    private val clipboardBySession = java.util.concurrent.ConcurrentHashMap<Long, Boolean>()

    @JvmStatic
    fun onSessionDisconnected(sessionId: Long, errorCode: Int, reason: String) {
        clipboardBySession.remove(sessionId)
        if (activeSessionId() == sessionId) {
            lastDisconnectErrorCode = errorCode
            lastDisconnectReason = reason
            resetFrameCache()
            resetCursorState()
        }
    }

    fun sharedDriveState(): SharedDriveState =
        SharedDriveState.fromNative(safeNative("sharedDriveState", longArrayOf()) { nativeSharedDriveState() })

    fun revokeSharedDrive(expectedGeneration: Long): Boolean = expectedGeneration > 0 &&
        safeNative("revokeSharedDrive", -1) { nativeSharedDriveRevoke(expectedGeneration) } == 0

    fun certificateChallenge(): CertificateChallenge? =
        CertificateChallenge.fromNative(safeNative("certificateChallenge", null) { nativeGetCertificateChallenge() })

    fun disconnect(): Int {
        rdpeiConnected = false
        clipboardSyncEnabled = false
        val result = safeNative("disconnect", -1) { nativeDisconnect() }
        resetFrameCache()
        resetCursorState()
        return result
    }

    fun isConnected(): Boolean = safeNative("isConnected", false) { nativeIsConnected() }
    fun hasConnected(): Boolean = safeNative("hasConnected", false) { nativeHasConnected() }
    fun connectFinished(): Boolean = safeNative("connectFinished", false) { nativeConnectFinished() }
    fun hasRenderedFrame(): Boolean = safeNative("getFrameId", 0L) { nativeGetFrameId() } > 0L

    fun sendPointerEvent(x: Int, y: Int, button: Int): Int = safeNative("sendPointerEvent", -1) { nativeSendPointerEvent(x, y, button) }
    fun sendMouseMove(x: Int, y: Int, button: Int): Int = safeNative("sendMouseMove", -1) { nativeSendMouseMove(x, y, button) }
    fun sendMouseButton(x: Int, y: Int, button: Int, down: Boolean): Int = safeNative("sendMouseButton", -1) { nativeSendMouseButton(x, y, button, down) }
    fun sendWheelEvent(x: Int, y: Int, delta: Int): Int = safeNative("sendWheelEvent", -1) { nativeSendWheelEvent(x, y, delta) }
    fun sendHWheelEvent(x: Int, y: Int, delta: Int): Int = safeNative("sendHWheelEvent", -1) { nativeSendHWheelEvent(x, y, delta) }

    fun sendTouchEvent(pointerId: Int, eventType: Int, x: Int, y: Int): Boolean {
        val rc = safeNative("sendTouchEvent", -1) { nativeSendTouchEvent(pointerId, eventType, x, y) }
        if (rc == 0) {
            if (eventType == 0) rdpeiConnected = true
            return true
        }
        touchFailedCode = rc
        return false
    }

    suspend fun sendRdpeiTap(x: Int, y: Int): Boolean {
        if (!sendTouchEvent(0, 0, x, y)) return false
        delay(30)
        return sendTouchEvent(0, 2, x, y)
    }
    suspend fun sendRdpeiDoubleTap(x: Int, y: Int): Boolean {
        if (!sendTouchEvent(0, 0, x, y)) return false
        delay(25)
        if (!sendTouchEvent(0, 2, x, y)) return false
        delay(80)
        if (!sendTouchEvent(0, 0, x, y)) return false
        delay(25)
        return sendTouchEvent(0, 2, x, y)
    }
    suspend fun sendRdpeiLongPress(x: Int, y: Int): Boolean {
        if (!sendTouchEvent(0, 0, x, y)) return false
        delay(550)
        return sendTouchEvent(0, 2, x, y)
    }

    fun getStatus(): String {
        if (lastKotlinError.isNotBlank()) return lastKotlinError
        return safeNative("getStatus", "not connected") { nativeGetStatus() }
    }

    fun getDiag(): String {
        val native = safeNative("getDiag", "") { nativeGetDiag() }
        val kotlin = buildString {
            // Only add kotlin-side rdpei status when native does not report it,
            // so we never show conflicting lines like "rdpei=not-negotiated" and
            // native "rdpei=connected" simultaneously.
            if (!native.contains("rdpei=", ignoreCase = true)) {
                if (rdpeiConnected) append("rdpei=connected\n")
                else if (rdpeiDisabled) append("rdpei=disabled\n")
                else append("rdpei=not-negotiated\n")
            }
            if (touchFailedCode != 0) append("rdpei=touch-send-failed:$touchFailedCode\n")
            if (compatMode) append("connection=compatibility-retry\n")
        }
        return "$kotlin$native"
    }

    fun getWidth(): Int = safeNative("getWidth", 1280) { nativeGetWidth().coerceIn(1, DisplayPolicy.MAX_DIMENSION) }
    fun getHeight(): Int = safeNative("getHeight", 720) { nativeGetHeight().coerceIn(1, DisplayPolicy.MAX_DIMENSION) }

    @Synchronized fun rotateTargetDisplay(): Boolean {
        val rotatedWidth = resolvedTargetHeight
        val rotatedHeight = resolvedTargetWidth
        val result = safeNative("rotateTargetDisplay", -1) {
            nativeRequestDisplayResize(rotatedWidth, rotatedHeight, resolvedScaleFactor)
        }
        if (result != 0) {
            Log.w(TAG, "Display rotation request rejected: $result")
            return false
        }
        resolvedTargetWidth = rotatedWidth
        resolvedTargetHeight = rotatedHeight
        return true
    }

    fun cursorSnapshot(): CursorSnapshot = synchronized(cursorLock) {
        CursorSnapshot(
            cursorBitmap, cursorHotSpotX, cursorHotSpotY, cursorVisible, useDefaultCursor,
            hasServerCursorBitmap, serverCursorPositionReceived, cursorDesktopX, cursorDesktopY,
            cursorRevision
        )
    }

    fun onCursorShapeUpdated(rgbaBytes: ByteArray, width: Int, height: Int, hotSpotX: Int, hotSpotY: Int) {
        val expectedBytes = width.toLong() * height * 4
        if (width !in 1..1024 || height !in 1..1024 || expectedBytes != rgbaBytes.size.toLong()) {
            Log.e(TAG, "Ignoring invalid server cursor dimensions or RGBA buffer")
            return
        }
        val decoded = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        decoded.copyPixelsFromBuffer(ByteBuffer.wrap(rgbaBytes))
        synchronized(cursorLock) {
            cursorBitmap = decoded
            cursorHotSpotX = hotSpotX.coerceIn(0, width - 1)
            cursorHotSpotY = hotSpotY.coerceIn(0, height - 1)
            hasServerCursorBitmap = true
            useDefaultCursor = false
            cursorVisible = true
            cursorRevision++
        }
    }

    fun onCursorHidden() {
        synchronized(cursorLock) {
            cursorVisible = false
            useDefaultCursor = false
            cursorRevision++
        }
    }

    fun onCursorDefault() {
        synchronized(cursorLock) {
            cursorVisible = true
            useDefaultCursor = true
            cursorRevision++
        }
    }

    fun onCursorPositionUpdated(x: Int, y: Int) {
        synchronized(cursorLock) {
            cursorDesktopX = x.toFloat()
            cursorDesktopY = y.toFloat()
            serverCursorPositionReceived = true
            cursorRevision++
        }
    }

    fun getFrameBitmap(): Bitmap? = pollFrameBitmap()?.bitmap ?: cachedBitmap

    fun pollFrameBitmap(): FrameBitmap? = synchronized(frameLock) {
        try {
            // One native lock supplies an atomic frame generation + dimensions.
            // Separate width/height calls can form an oversized hybrid during rotation.
            val latestId = nativeGetFrameId()
            if (latestId <= 0L || latestId == cachedFrameId) return@synchronized null
            val frameInfo = nativeGetTelemetry()
            if (frameInfo.size < 10) return@synchronized null
            val frameId = frameInfo[0]
            if (frameId <= 0L || frameId == cachedFrameId) return@synchronized null
            val width = frameInfo[8].toInt()
            val height = frameInfo[9].toInt()
            if (width !in 1..DisplayPolicy.MAX_DIMENSION || height !in 1..DisplayPolicy.MAX_DIMENSION ||
                width.toLong() * height > DisplayPolicy.MAX_PIXELS) return@synchronized null
            val current = cachedBitmap?.takeIf { it.width == width && it.height == height }
            val bitmap = current ?: Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val copiedFrameId = nativeCopyFrameToBitmap(bitmap, dirtyScratch, current == null)
            // Native size may advance again after metadata. Retain the previous good
            // bitmap and try the new generation next vsync; never stretch mismatched rows.
            if (copiedFrameId <= 0L) return@synchronized null
            val x = dirtyScratch[0].coerceIn(0, width - 1)
            val y = dirtyScratch[1].coerceIn(0, height - 1)
            val dirtyWidth = dirtyScratch[2].coerceIn(1, width - x)
            val dirtyHeight = dirtyScratch[3].coerceIn(1, height - y)
            cachedBitmap = bitmap
            cachedFrameId = copiedFrameId
            FrameBitmap(bitmap, copiedFrameId, Rect(x, y, x + dirtyWidth, y + dirtyHeight))
        } catch (e: Throwable) {
            Log.e(TAG, "getFrameBitmap failed", e); null
        }
    }

    fun sendKeyEvent(keyCode: Int, down: Int): Int = safeNative("sendKeyEvent", -1) { nativeSendKeyEvent(keyCode, down) }

    fun sendShortcutCombo(modifiers: List<String>, keyCode: String): Int {
        val modifierScancodes = KeyboardShortcutScancodes.orderedModifiers(modifiers) ?: return -1
        val targetScancode = KeyboardShortcutScancodes.keyCode(keyCode) ?: return -1
        var result = 0
        modifierScancodes.forEach { scan ->
            if (sendKeyEvent(scan, 1) != 0) result = -1
        }
        var targetPressed = false
        try {
            if (sendKeyEvent(targetScancode, 1) != 0) result = -1 else targetPressed = true
            Thread.sleep(15)
        } catch (interrupted: InterruptedException) {
            Thread.currentThread().interrupt()
            result = -1
        } finally {
            if (targetPressed && sendKeyEvent(targetScancode, 0) != 0) result = -1
            modifierScancodes.asReversed().forEach { scan ->
                if (sendKeyEvent(scan, 0) != 0) result = -1
            }
        }
        return result
    }

    fun isPeerUnix(): Boolean = safeNative("getPeerOsMajor", 0) { nativeGetPeerOsMajor() } == 0x0004

    fun sendTextInput(text: String): Int {
        if (text.isEmpty()) return 0
        val hasNonAscii = text.any { it.code > 0x7F }
        if (hasNonAscii && isPeerUnix()) {
            // 100% automatic backend routing in native bridge:
            // - Ubuntu GNOME Remote Desktop (Wayland): wire-synchronized 3-phase ISO-14755 hex + Wayland/IBus/e10s settle
            // - Ubuntu xrdp (X11): CB_FORMAT_LIST_RESPONSE(OK)-gated CF_UNICODETEXT paste + fallback
            return safeNative("sendUbuntuText", -1) { nativeSendUbuntuText(text, 1) }
        }
        var result = 0
        text.forEachIndexed { index, char ->
            result = when (char) {
                '\n', '\r' -> sendKeyStroke(0x1C)
                '\b' -> sendKeyStroke(0x0E)
                else -> {
                    val deadline = SystemClock.elapsedRealtime() + 2_000
                    var code: Int
                    do {
                        code = safeNative("sendUnicodeChar", -1) { nativeSendUnicodeChar(char.code) }
                        if (code == -5) Thread.sleep(4)
                    } while (code == -5 && SystemClock.elapsedRealtime() < deadline)
                    code
                }
            }
            if (result != 0) return result
            if (index > 0 && index % 64 == 0) Thread.sleep(2)
        }
        return result
    }

    fun sendKeyStroke(keyCode: Int): Int {
        val down = sendKeyEvent(keyCode, 1)
        val up = sendKeyEvent(keyCode, 0)
        return if (down == 0 && up == 0) 0 else -1
    }

    fun bufferAndroidClipboardText(text: String): Int {
        val trimmed = text
        val changed = synchronized(clipboardLock) {
            if (trimmed == lastSyncedClipboardText) return@synchronized false
            lastSyncedClipboardText = trimmed
            bufferedAndroidClipboard = trimmed
            true
        }
        if (!changed) return 0
        return if (clipboardSyncEnabled) safeNative("sendClipboardText", -1) { nativeSendClipboardText(trimmed) } else 0
    }

    fun readAndSendAndroidClipboard(context: Context): Int {
        if (!clipboardSyncEnabled || !isConnected()) return 0
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return 0
        val text = manager.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString() ?: return 0
        return bufferAndroidClipboardText(text)
    }

    fun setSurfaceAvailable(available: Boolean) {
        safeNative("setSurfaceAvailable", -1) { nativeSetSurfaceAvailable(available); 0 }
    }

    fun sendClipboardText(text: String): Int = bufferAndroidClipboardText(text)

    @JvmStatic
    fun onRemoteFileReceived(fileName: String, data: ByteArray) {
        if (!pendingQuickFilePull || SystemClock.elapsedRealtime() > quickFilePullExpiresAt) return
        val context = appContext ?: return
        val candidateName = fileName.substringAfterLast('\\').substringAfterLast('/')
        val safeName = candidateName.takeUnless {
            it.isBlank() || it == "." || it == ".." ||
                it.any { character -> character.code < 0x20 || character.code in 0x7f..0x9f }
        } ?: "shared-file"
        val folderUri = quickFileFolderUri
        val folderPath = quickFileFolderPath
        filePullScope.launch {
            try {
                if (folderUri.isNotBlank()) {
                    val treeUri = Uri.parse(folderUri)
                    if (treeUri.scheme != "content" || !DocumentsContract.isTreeUri(treeUri)) {
                        throw java.io.IOException("Quick file destination is not a document tree")
                    }
                    val parent = DocumentsContract.buildDocumentUriUsingTree(
                        treeUri, DocumentsContract.getTreeDocumentId(treeUri)
                    )
                    val document = DocumentsContract.createDocument(
                        context.contentResolver, parent, "application/octet-stream", safeName
                    ) ?: throw java.io.IOException("Could not create quick file destination")
                    try {
                        context.contentResolver.openOutputStream(document, "w")?.use { it.write(data) }
                            ?: throw java.io.IOException("Could not open quick file destination")
                    } catch (error: Exception) {
                        runCatching { DocumentsContract.deleteDocument(context.contentResolver, document) }
                        throw error
                    }
                } else {
                    val folder = folderPath.takeIf { it.isNotBlank() }?.let(::File)
                        ?: context.getExternalFilesDir("SDeckTransfer")
                        ?: throw java.io.IOException("Quick file destination is unavailable")
                    if (!folder.exists() && !folder.mkdirs()) {
                        throw java.io.IOException("Could not create quick file folder")
                    }
                    if (!folder.isDirectory) throw java.io.IOException("Quick file destination is not a folder")
                    var target = File(folder, safeName)
                    var copy = 1
                    while (target.exists()) {
                        val dot = safeName.lastIndexOf('.')
                        val candidate = if (dot > 0) "${safeName.substring(0, dot)}($copy)${safeName.substring(dot)}"
                        else "$safeName($copy)"
                        target = File(folder, candidate)
                        copy++
                    }
                    target.outputStream().use { it.write(data) }
                }
            } catch (error: Exception) {
                Log.e(TAG, "Quick file save failed", error)
            }
        }
    }

    @JvmStatic
    fun onRemoteClipboardText(text: String) {
        synchronized(clipboardLock) {
            // Track the current clipboard value, not every prior remote hash: copying
            // this text again after another value must be allowed to sync back.
            lastSyncedClipboardText = text
            bufferedAndroidClipboard = text
        }
        val context = appContext ?: return
        mainHandler.post {
            val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return@post
            manager.setPrimaryClip(ClipData.newPlainText("SDeck RDP", text))
        }
    }

    /**
     * Used by the explicit "Send text" dialog: injects arbitrary Chinese, English, or mixed text
     * via outbound CLIPRDR paste so remote Windows/Ubuntu Pinyin IMEs never intercept ASCII letters.
     */
    fun sendBulkText(text: String): Int {
        if (text.isEmpty()) return 0
        // 100% automatic universal bulk delivery across Windows, Ubuntu xrdp (X11), and Ubuntu GNOME (Wayland)
        return safeNative("sendBulkText", -1) { nativeSendUbuntuText(text, 5) }
    }

    fun <T> withFrameLock(block: () -> T): T = synchronized(frameLock) { block() }

    private fun resetFrameCache() = synchronized(frameLock) { cachedBitmap = null; cachedFrameId = 0L }

    private fun resetCursorState() = synchronized(cursorLock) {
        cursorBitmap = null
        cursorHotSpotX = 0
        cursorHotSpotY = 0
        cursorVisible = true
        useDefaultCursor = true
        hasServerCursorBitmap = false
        serverCursorPositionReceived = false
        cursorDesktopX = 0f
        cursorDesktopY = 0f
        cursorRevision++
    }

    private inline fun <T> safeNative(name: String, fallback: T, block: () -> T): T {
        return try { block() } catch (e: Throwable) { Log.e(TAG, "$name failed", e); fallback }
    }
}
