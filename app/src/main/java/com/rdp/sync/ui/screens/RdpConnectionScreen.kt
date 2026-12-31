package com.rdp.sync.ui.screens

import com.rdp.sync.R
import com.rdp.sync.RdpSyncApplication
import com.rdp.sync.MainActivity
import com.rdp.sync.ui.components.UiMessages
import android.os.Build
import android.os.SystemClock
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.rdp.sync.storage.PhoneStorageAccess
import com.rdp.sync.ui.sharedspace.SharedDriveStatusDialog
import com.rdp.sync.network.SharedDriveAttemptGrant
import com.rdp.sync.network.SharedDriveMode
import com.rdp.sync.network.SharedDriveState
import com.rdp.sync.network.SharedDriveStatus
import com.rdp.sync.network.effectiveSharedDriveMode
import com.rdp.sync.network.permitsAutomaticActivationRetry
import com.rdp.sync.ui.rdp.FloatingCustomKeyBar
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.rdp.sync.ui.components.ProductNotice
import com.rdp.sync.ui.components.SectionHeading
import com.rdp.sync.ui.designsystem.components.SDeckButton
import com.rdp.sync.ui.designsystem.components.SDeckButtonVariant
import com.rdp.sync.ui.designsystem.components.SDeckDialog
import com.rdp.sync.ui.designsystem.components.SDeckTextField
import com.rdp.sync.ui.designsystem.theme.SDeckTheme
import com.rdp.sync.ui.designsystem.tokens.SDeckSpace
import com.rdp.sync.ui.designsystem.tokens.SDeckType
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.app.PictureInPictureParams
import android.net.Uri
import android.util.Rational
import java.io.File
import androidx.activity.compose.BackHandler
import android.net.TrafficStats
import android.os.Process
import com.rdp.sync.data.SessionHistoryEntity
import com.rdp.sync.service.RdpSessionForegroundService
import androidx.activity.ComponentActivity
import androidx.core.util.Consumer
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.PopupProperties
import com.rdp.sync.data.Device
import com.rdp.sync.data.SessionPreviewStore
import com.rdp.sync.display.DisplayQuality
import com.rdp.sync.display.SessionDisplaySettings
import com.rdp.sync.display.DeviceDisplayResolution
import com.rdp.sync.network.CertificateChallenge
import com.rdp.sync.network.RdpConnector
import com.rdp.sync.security.AndroidCertificatePinStorage
import com.rdp.sync.security.CertificateAttemptGuard
import com.rdp.sync.security.CertificateChallengeSnapshot
import com.rdp.sync.security.CertificateEndpoint
import com.rdp.sync.security.CertificateTrustPolicy
import com.rdp.sync.ui.permissions.requestRedirectionPermissionsIfNeeded
import com.rdp.sync.security.CertificateTrustStore
import com.rdp.sync.security.PendingCertificateTrust
import com.rdp.sync.network.RdpInputDispatcher
import com.rdp.sync.ui.rdp.RdpDesktopView
import com.rdp.sync.ui.rdp.MultiSessionManager
import com.rdp.sync.ui.rdp.MultiSessionEntry
import com.rdp.sync.ui.rdp.rememberSessionOrientation
import com.rdp.sync.ui.rdp.SessionSystemBars
import android.content.pm.ActivityInfo
import android.app.Activity
import android.content.ContextWrapper
import android.provider.Settings
import android.os.Environment
import android.Manifest
import android.content.ClipboardManager
import android.view.ViewTreeObserver
import android.view.inputmethod.InputMethodManager
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.rdp.sync.ui.rdp.SessionUiDefaults
import com.rdp.sync.ui.rdp.HudDockState
import com.rdp.sync.ui.rdp.MagneticEdgeHud
import com.rdp.sync.ui.rdp.SessionImeQuickBar
import com.rdp.sync.ui.rdp.SessionViewportLayout
import com.rdp.sync.ui.rdp.rememberCompatImeState
import com.rdp.sync.ui.rdp.rememberHudDockState
import com.rdp.sync.ui.rdp.ModifierState
import com.rdp.sync.ui.rdp.PipPermissionHelper
import com.rdp.sync.transfer.TransferController
import com.rdp.sync.transfer.TransferFailure
import com.rdp.sync.ui.transfer.FileTransferDirection
import com.rdp.sync.ui.transfer.SessionFileTransferUi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import com.rdp.sync.database.DeviceDatabase
import com.rdp.sync.repository.DeviceRepository

// Prevent a canceled screen's asynchronous teardown from disconnecting its successor.
private val sessionOwnership = Mutex()

private data class SessionConnectionSnapshot(
    val status: String,
    val connected: Boolean,
    val certificateChallenge: CertificateChallenge?,
    val everConnected: Boolean,
    val connectFinished: Boolean,
    val hasRenderedFrame: Boolean
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RdpConnectionScreen(device: Device, initialSharedDriveMode: SharedDriveMode = SharedDriveMode.OFF, onBack: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as RdpSyncApplication
    val appSettings by app.settingsStore.settings.collectAsState(initial = com.rdp.sync.data.AppSettings())
    
    // Task 3: Apply orientation lock when entering connection screen
    val activity = context.findActivity()
    var isInPictureInPicture by remember(activity) {
        mutableStateOf(activity?.isInPictureInPictureMode == true)
    }
    val effectiveOrientation = when (device.orientationOverride) {
        "LANDSCAPE" -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        "PORTRAIT" -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        "AUTO" -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        else -> when (appSettings.sessionOrientation.name) {
            "LANDSCAPE" -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            "PORTRAIT" -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            else -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }
    
    LaunchedEffect(effectiveOrientation) {
        activity?.requestedOrientation = effectiveOrientation
    }

    LaunchedEffect(appSettings.keyboardViewportMode) {
        activity?.window?.setSoftInputMode(
            if (appSettings.keyboardViewportMode == "FIXED_SCROLLABLE")
                android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
            else
                android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        )
    }
    
    DisposableEffect(Unit) {
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }
    
    // Configuration orientation is stable while the IME animates; viewport height is not.
    val configuration = LocalConfiguration.current
    val landscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val wideLandscapeToolbar = configuration.screenWidthDp >= 520
    var fullscreen by remember(device.id) { mutableStateOf(SessionUiDefaults.FULLSCREEN) }
    SessionSystemBars(fullscreen)
    val rotateScreen = rememberSessionOrientation(device.id)
    var expandedLandscapeTools by remember(device.id) { mutableStateOf(false) }
    val compactLandscape = landscape && !expandedLandscapeTools
    val preferences = remember(context) { context.getSharedPreferences("session_preferences", Context.MODE_PRIVATE) }
    val hudDockState = rememberHudDockState(preferences)
    var localDesktopSize by remember(device.id) { mutableStateOf(IntSize.Zero) }
    var peerIsUnix by remember(device.id) { mutableStateOf(false) }
    LaunchedEffect(preferences) {
        if (preferences.contains("linux_ime_mode")) {
            preferences.edit().remove("linux_ime_mode").apply()
        }
    }
    var settings by remember { mutableStateOf(SessionUiDefaults.displaySettings(
        preferences.getString("display_quality", null), preferences.getString("resolution_mode", null),
        preferences.getBoolean("adaptive_quality", false),
        preferences.getBoolean("hardware_decode", false)
    )) }
    var pointerMode by remember(device.id) { mutableStateOf(device.inputMode == "TRACKPAD") }
    var imeVisible by remember(device.id) { mutableStateOf(false) }
    val imeState = rememberCompatImeState(imeVisible)
    val imeHeightPx = imeState.bottomPx
    var attempt by remember(device.id) { mutableIntStateOf(0) }
    val endpoint = remember(device.id, device.host, device.port, device.rdpServerName) {
        CertificateEndpoint.of(device.id, device.host, device.port, device.rdpServerName)
    }
    // Clipboard-enabled profiles also negotiate file-stream capability; actual
    // publication and receipt still require an explicit user action in this route.
    var fileTransferEnabled by remember(endpoint, device.clipboardSync) {
        mutableStateOf(device.clipboardSync)
    }
    // Ephemeral consent only: never persisted in the profile or restored from a route argument.
    var sharedDriveMode by remember(endpoint) { mutableStateOf(initialSharedDriveMode) }
    val connectionSharedDriveMode = effectiveSharedDriveMode(
        sharedDriveMode,
        PhoneStorageAccess.hasAllFilesAccess(context),
        File(PhoneStorageAccess.storageRootPath()).isDirectory
    )
    var showDriveStatus by remember(endpoint) { mutableStateOf(false) }
    var sharedDriveState by remember(endpoint, attempt) { mutableStateOf(SharedDriveState(
        mode = sharedDriveMode, status = if (sharedDriveMode == SharedDriveMode.OFF) SharedDriveStatus.OFF else SharedDriveStatus.REQUESTED)) }
    var driveActionError by remember(endpoint, attempt) { mutableStateOf("") }
    var driveActionBusy by remember(endpoint, attempt) { mutableStateOf(false) }
    var showFileEnable by remember(endpoint) { mutableStateOf(false) }
    var showFileTransfer by remember(endpoint) { mutableStateOf(false) }
    var fileDirection by remember(endpoint) { mutableStateOf(FileTransferDirection.SEND) }
    val attemptDriveGrant = remember(endpoint, attempt) {
        SharedDriveAttemptGrant(connectionSharedDriveMode)
    }
    val credentialsUnavailable = device.credentialUnavailable
    val attemptNonce = remember(endpoint, attempt, credentialsUnavailable) { UUID.randomUUID().toString() }
    val trustGuard = remember(endpoint, attempt, credentialsUnavailable) { CertificateAttemptGuard() }
    val trustStore = remember(context.applicationContext) { CertificateTrustStore(AndroidCertificatePinStorage(context.applicationContext)) }
    val deviceRepository = remember(context.applicationContext) {
        DeviceRepository(DeviceDatabase.getDatabase(context.applicationContext))
    }
    var pendingTrust by remember(endpoint, attempt, credentialsUnavailable) { mutableStateOf<PendingCertificateTrust?>(null) }
    var dismissedCertificateGeneration by remember(endpoint, attempt, credentialsUnavailable) { mutableLongStateOf(-1L) }
    var savingTrust by remember(endpoint, attempt, credentialsUnavailable) { mutableStateOf(false) }
    var trustError by remember(endpoint, attempt, credentialsUnavailable) { mutableStateOf("") }
    val uiScope = rememberCoroutineScope()
    DisposableEffect(activity) {
        val componentActivity = activity as? ComponentActivity
        val listener = Consumer<androidx.core.app.PictureInPictureModeChangedInfo> { info ->
            isInPictureInPicture = info.isInPictureInPictureMode
        }
        componentActivity?.addOnPictureInPictureModeChangedListener(listener)
        onDispose {
            componentActivity?.removeOnPictureInPictureModeChangedListener(listener)
        }
    }
    var status by remember(endpoint, attempt, credentialsUnavailable) { mutableStateOf(context.getString(R.string.measuring_screen)) }
    var isConnected by remember(endpoint, attempt, credentialsUnavailable) { mutableStateOf(false) }
    var connecting by remember(endpoint, attempt, credentialsUnavailable) { mutableStateOf(true) }
    var pipDesktopWidth by remember(device.id) { mutableIntStateOf(device.width.coerceIn(100, 7680)) }
    var pipDesktopHeight by remember(device.id) { mutableIntStateOf(device.height.coerceIn(100, 7680)) }
    var viewportSize by remember(device.id) { mutableStateOf(IntSize.Zero) }
    var inputWarning by remember(endpoint, attempt, credentialsUnavailable) { mutableStateOf("") }
    var displaySummary by remember(endpoint, attempt, credentialsUnavailable) { mutableStateOf("") }
    var adaptiveReason by remember(endpoint, attempt, credentialsUnavailable) { mutableStateOf(context.getString(R.string.waiting_measurement)) }
    var reconnectRequired by remember(endpoint, attempt, credentialsUnavailable) { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showPaste by remember { mutableStateOf(false) }
    var showDiagnostics by remember { mutableStateOf(false) }
    var showPipPermissionDialog by remember { mutableStateOf(false) }
    var diagnostics by remember { mutableStateOf("") }
    var showReconnect by remember { mutableStateOf(false) }
    var showDisconnectConfirmDialog by remember { mutableStateOf(false) }
    var userRequestedDisconnect by remember(endpoint) { mutableStateOf(false) }
    val sessionStartedAt = remember(device.id) { System.currentTimeMillis() }
    val baselineRx = remember(device.id) { TrafficStats.getUidRxBytes(Process.myUid()).coerceAtLeast(0) }
    val baselineTx = remember(device.id) { TrafficStats.getUidTxBytes(Process.myUid()).coerceAtLeast(0) }
    var liveRxBytes by remember(device.id) { mutableLongStateOf(0) }
    var liveTxBytes by remember(device.id) { mutableLongStateOf(0) }
    var autoReconnectActive by remember(endpoint, credentialsUnavailable) { mutableStateOf(false) }
    var autoReconnectAttempts by remember(endpoint, credentialsUnavailable) { mutableIntStateOf(0) }
    var reconnectErrorCaption by remember(endpoint, credentialsUnavailable) { mutableStateOf("") }
    var hasEverConnected by remember(endpoint, credentialsUnavailable) { mutableStateOf(false) }
    var hasEverRenderedFrame by remember(endpoint, credentialsUnavailable) { mutableStateOf(false) }
    var foregroundServiceStarted by remember(endpoint, credentialsUnavailable) { mutableStateOf(false) }
    var desktopView by remember(endpoint, attempt, credentialsUnavailable) { mutableStateOf<RdpDesktopView?>(null) }
    var transferController by remember(endpoint, attempt, credentialsUnavailable) { mutableStateOf<TransferController?>(null) }
    var transferSetupError by remember(endpoint, attempt, credentialsUnavailable) { mutableStateOf("") }
    LaunchedEffect(activity, isConnected, pipDesktopWidth, pipDesktopHeight, showDisconnectConfirmDialog) {
        (activity as? MainActivity)?.updateRdpSessionPipState(
            isConnected, pipDesktopWidth, pipDesktopHeight, showDisconnectConfirmDialog
        )
    }
    DisposableEffect(activity) {
        onDispose {
            (activity as? MainActivity)?.updateRdpSessionPipState(
                false, pipDesktopWidth, pipDesktopHeight, false
            )
        }
    }
    LaunchedEffect(isInPictureInPicture) {
        if (isInPictureInPicture) {
            imeVisible = false
            desktopView?.hideKeyboard()
        }
    }
    LaunchedEffect(imeHeightPx) {
        if (imeHeightPx == 0 && imeVisible) {
            imeVisible = false
            desktopView?.hideKeyboard()
        }
    }
    fun setPointerMode(trackpad: Boolean) {
        pointerMode = trackpad
        val inputMode = if (trackpad) "TRACKPAD" else "DIRECT_TOUCH"
        uiScope.launch(Dispatchers.IO) {
            app.settingsStore.setDefaultInputMode(inputMode)
            val dao = DeviceDatabase.getDatabase(context).deviceDao()
            dao.getDeviceById(device.id)?.copy(inputMode = inputMode)?.let { dao.updateDevice(it) }
        }
    }
    val clipboard = LocalClipboardManager.current
    val localView = LocalView.current
    DisposableEffect(localView, isConnected, device.clipboardSync) {
        if (!isConnected || !device.clipboardSync) onDispose {}
        else {
            val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            val primaryChanged = ClipboardManager.OnPrimaryClipChangedListener {
                RdpConnector.readAndSendAndroidClipboard(context)
            }
            val windowFocusChanged = ViewTreeObserver.OnWindowFocusChangeListener { hasFocus ->
                if (hasFocus) {
                    RdpConnector.readAndSendAndroidClipboard(context)
                    if (!imeVisible) {
                        localView.clearFocus()
                        (context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                            .hideSoftInputFromWindow(localView.windowToken, 0)
                    }
                }
            }
            manager?.addPrimaryClipChangedListener(primaryChanged)
            localView.viewTreeObserver.addOnWindowFocusChangeListener(windowFocusChanged)
            if (localView.hasWindowFocus()) RdpConnector.readAndSendAndroidClipboard(context)
            onDispose {
                manager?.removePrimaryClipChangedListener(primaryChanged)
                localView.viewTreeObserver.removeOnWindowFocusChangeListener(windowFocusChanged)
            }
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, localView) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && !imeVisible) {
                localView.clearFocus()
                (context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                    .hideSoftInputFromWindow(localView.windowToken, 0)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val latestSettings by rememberUpdatedState(settings)
    val modifierState = remember(endpoint, attempt, credentialsUnavailable) { ModifierState() }
    val input = remember(endpoint, attempt, credentialsUnavailable) { RdpInputDispatcher(
        touchSender = RdpConnector::sendTouchEvent,
        wheelSender = RdpConnector::sendWheelEvent,
        hwheelSender = RdpConnector::sendHWheelEvent,
        pointerSender = RdpConnector::sendPointerEvent,
        mouseButtonSender = RdpConnector::sendMouseButton,
        mouseMoveSender = RdpConnector::sendMouseMove,
        keySender = RdpConnector::sendKeyEvent,
        textSender = RdpConnector::sendTextInput
    ) }
    fun inputDiagnostics(): String = buildString {
        append(RdpConnector.getDiag())
        append(input.inputDiagnostics()).append('\n')
        desktopView?.let { append(it.gestureInputDiagnostics()).append('\n') }
    }
    var ownSessionId by remember(endpoint, attempt) { mutableLongStateOf(0L) }
    var showMultiConnect by remember { mutableStateOf(false) }
    var multiConnectDevices by remember { mutableStateOf<List<Device>>(emptyList()) }
    var multiConnectInProgress by remember { mutableStateOf(false) }
    var multiConnectStatus by remember { mutableStateOf("") }
    var pendingMultiTrust by remember { mutableStateOf<PendingCertificateTrust?>(null) }
    var multiTrustTarget by remember { mutableStateOf<Device?>(null) }
    var multiTrustSessionId by remember { mutableLongStateOf(0L) }
    var multiTrustSaving by remember { mutableStateOf(false) }
    var multiTrustError by remember { mutableStateOf("") }
    val multiSessions by MultiSessionManager.sessions.collectAsState()
    val multiActiveId by MultiSessionManager.activeId.collectAsState()

    LaunchedEffect(showMultiConnect) {
        if (showMultiConnect) {
            // Passwords are ciphertext in the raw DAO row; the repository decodes them
            // exactly like the main connect path, otherwise RDP authentication fails.
            multiConnectDevices = deviceRepository.getAllDevices().first()
        }
    }

    LaunchedEffect(multiSessions.isNotEmpty()) {
        while (true) {
            val ids = multiSessions.map { it.sessionId }
            if (ids.isNotEmpty()) {
                withContext(Dispatchers.IO) {
                    ids.forEach { id ->
                        MultiSessionManager.update(
                            id,
                            connected = RdpConnector.sessionConnected(id),
                            pingMs = RdpConnector.sessionPing(id)
                        )
                    }
                }
            }
            delay(1000)
        }
    }

    fun switchSession(id: Long) {
        if (id <= 0L || !RdpConnector.isSessionAlive(id)) return
        if (RdpConnector.activeSessionId() == id) {
            MultiSessionManager.setActive(id)
            return
        }
        // Release held keys/buttons on the session we are leaving before swapping the active JNI target.
        modifierState.releaseAll()
        input.releasePressedInputs()
        if (!RdpConnector.setActiveSession(id)) return
        MultiSessionManager.setActive(id)
        desktopView?.clearFrame()
        if (id == ownSessionId) {
            isConnected = RdpConnector.sessionConnected(ownSessionId)
            connecting = !isConnected && RdpConnector.isSessionAlive(ownSessionId)
            status = if (isConnected) context.getString(R.string.connected)
                else RdpConnector.sessionStatus(ownSessionId)
        } else {
            isConnected = true
            connecting = false
            status = context.getString(R.string.connected)
        }
    }

    fun restoreOwnSession() {
        val own = ownSessionId
        if (own <= 0L) return
        RdpConnector.setActiveSession(own)
        MultiSessionManager.setActive(own)
        desktopView?.clearFrame()
        isConnected = RdpConnector.sessionConnected(own)
        connecting = !isConnected && RdpConnector.isSessionAlive(own)
        status = if (isConnected) context.getString(R.string.connected)
            else RdpConnector.sessionStatus(own)
    }

    fun startMultiConnect(target: Device) {
        if (target.id == device.id || ownSessionId <= 0L) return
        if (multiSessions.any { it.deviceId == target.id && pendingMultiTrust == null }) {
            showMultiConnect = false
            return
        }
        val targetEndpoint = CertificateEndpoint.of(target.id, target.host, target.port, target.rdpServerName)
        if (target.credentialUnavailable || targetEndpoint == null) {
            showMultiConnect = false
            android.widget.Toast.makeText(context, context.getString(R.string.multi_connect_failed, target.name),
                android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        showMultiConnect = false
        multiConnectInProgress = true
        multiConnectStatus = context.getString(R.string.multi_connect_connecting, target.name)
        uiScope.launch {
            val fingerprint = withContext(Dispatchers.IO) { trustStore.fingerprint(targetEndpoint) }.orEmpty()
            val started = withContext(Dispatchers.IO) {
                try {
                    val targetLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
                    val display = DeviceDisplayResolution.resolve(context, target, appSettings, targetLandscape)
                    RdpConnector.connectSession(
                        host = targetEndpoint.host, port = targetEndpoint.port,
                        username = target.username, password = target.password, domain = target.domain,
                        rdpServerName = targetEndpoint.effectiveServerName,
                        width = display.size.width, height = display.size.height,
                        enableTouchInput = true, compatibilityMode = false,
                        expectedFingerprint = fingerprint,
                        fileTransferEnabled = target.clipboardSync,
                        sharedDriveMode = SharedDriveMode.OFF,
                        hardwareDecode = latestSettings.hardwareDecode,
                        clipboardSync = target.clipboardSync,
                        remoteAudio = target.soundMode == "LOCAL",
                        adminMode = target.adminMode,
                        scalingPercent = display.scalingPercent,
                        launchMode = target.launchMode,
                        remoteAppProgram = target.remoteAppProgram,
                        remoteAppArgs = target.remoteAppArgs,
                        remoteAppWorkDir = target.remoteAppWorkDir
                    )
                } catch (_: Throwable) { 0L }
            }
            if (started <= 0L) {
                multiConnectInProgress = false
                multiConnectStatus = ""
                withContext(Dispatchers.IO) { RdpConnector.setActiveSession(ownSessionId) }
                android.widget.Toast.makeText(context, context.getString(R.string.multi_connect_failed, target.name),
                    android.widget.Toast.LENGTH_SHORT).show()
                return@launch
            }
            MultiSessionManager.register(MultiSessionEntry(started, target.id, target.name,
                "${target.host}:${target.port}"))
            val deadline = SystemClock.elapsedRealtime() + 90_000L
            var trustProposal: PendingCertificateTrust? = null
            while (isActive && SystemClock.elapsedRealtime() < deadline) {
                // New session is active while connecting, so its certificate challenge is visible here.
                val challenge = withContext(Dispatchers.IO) { RdpConnector.certificateChallenge() }
                if (challenge != null) {
                    trustProposal = CertificateTrustPolicy.propose(targetEndpoint, attemptNonce, challenge.snapshot(), fingerprint)
                    if (trustProposal != null) break
                }
                if (withContext(Dispatchers.IO) { RdpConnector.sessionConnected(started) }) break
                val alive = withContext(Dispatchers.IO) { RdpConnector.isSessionAlive(started) }
                if (!alive) break
                multiConnectStatus = withContext(Dispatchers.IO) { RdpConnector.sessionStatus(started) }
                delay(200)
            }
            val connected = withContext(Dispatchers.IO) { RdpConnector.sessionConnected(started) }
            if (connected) {
                MultiSessionManager.update(started, true,
                    withContext(Dispatchers.IO) { RdpConnector.sessionPing(started) })
                isConnected = true
                connecting = false
                multiConnectInProgress = false
                multiConnectStatus = ""
                status = context.getString(R.string.connected)
                desktopView?.clearFrame()
            } else if (trustProposal != null) {
                pendingMultiTrust = trustProposal
                multiTrustTarget = target
                multiTrustSessionId = started
                multiTrustError = ""
            } else {
                withContext(Dispatchers.IO) { RdpConnector.closeSession(started) }
                MultiSessionManager.remove(started)
                multiConnectInProgress = false
                multiConnectStatus = ""
                restoreOwnSession()
                android.widget.Toast.makeText(context, context.getString(R.string.multi_connect_failed, target.name),
                    android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }

    DisposableEffect(lifecycleOwner, modifierState, input) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                modifierState.releaseAll()
                input.releasePressedInputs()
                imeVisible = false
                desktopView?.hideKeyboard()
                (context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                    .hideSoftInputFromWindow(localView.windowToken, 0)
                localView.clearFocus()
            } else if (event == Lifecycle.Event.ON_STOP) {
                imeVisible = false
                desktopView?.hideKeyboard()
            } else if (event == Lifecycle.Event.ON_RESUME && !imeVisible) {
                localView.clearFocus()
                (context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                    .hideSoftInputFromWindow(localView.windowToken, 0)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(settings) { RdpConnector.configureDisplay(settings) }
    LaunchedEffect(endpoint, attempt, credentialsUnavailable) {
        val connectionFileTransferEnabled = fileTransferEnabled
        if (credentialsUnavailable) {
            status = if (device.passwordFormat == 2) context.getString(R.string.connect_missing_password)
                else context.getString(R.string.connect_locked_password)
            connecting = false
            return@LaunchedEffect
        }
        val missingPermissions = requestRedirectionPermissionsIfNeeded(
            context, device.redirectMicrophone, device.redirectCamera, device.redirectLocation, device.redirectStorage
        )
        if (missingPermissions.isNotEmpty()) {
            status = context.getString(R.string.connect_missing_permissions, missingPermissions.joinToString(", "))
            connecting = false
            return@LaunchedEffect
        }
        val connectionEndpoint = endpoint
        if (connectionEndpoint == null) {
            status = context.getString(R.string.connect_invalid_endpoint)
            connecting = false
            return@LaunchedEffect
        }
        while (viewportSize.width <= 0 || viewportSize.height <= 0) delay(50)
        sessionOwnership.withLock {
            try {
                RdpConnector.configureDisplay(latestSettings)
                val connectionAppSettings = app.settingsStore.settings.first()
                val targetLandscape = when (device.orientationOverride) {
                    "LANDSCAPE" -> true
                    "PORTRAIT" -> false
                    "AUTO" -> configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
                    else -> when (connectionAppSettings.sessionOrientation.name) {
                        "LANDSCAPE" -> true
                        "PORTRAIT" -> false
                        else -> configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
                    }
                }
                val profileDisplay = DeviceDisplayResolution.resolve(context, device, connectionAppSettings, targetLandscape)
                val resolvedTargetWidth = profileDisplay.size.width
                val resolvedTargetHeight = profileDisplay.size.height
                val resolvedScaleFactor = profileDisplay.scalingPercent
                val size = com.rdp.sync.display.DesktopSize(resolvedTargetWidth, resolvedTargetHeight)
                status = context.getString(R.string.connecting_size, size.width, size.height)
                val expectedFingerprint = withContext(Dispatchers.IO) { trustStore.fingerprint(connectionEndpoint) }
                val connectionUsername = device.username
                val connectionPassword = device.password
                val connectionDomain = device.domain
                val initialHardwareDecode = latestSettings.hardwareDecode
                var createdSessionId = 0L
                suspend fun connect(touch: Boolean, compatibility: Boolean, hwDecode: Boolean = initialHardwareDecode) = withContext(Dispatchers.IO) {
                    attemptDriveGrant.connect { grantedMode ->
                        val newId = RdpConnector.connectSession(
                            connectionEndpoint.host, connectionEndpoint.port, connectionUsername, connectionPassword,
                            connectionDomain, connectionEndpoint.effectiveServerName, size.width, size.height,
                            touch, compatibility, expectedFingerprint.orEmpty(),
                            fileTransferEnabled = connectionFileTransferEnabled || device.clipboardSync,
                            sharedDriveMode = grantedMode,
                            hardwareDecode = hwDecode && !compatibility,
                            clipboardSync = device.clipboardSync,
                            remoteAudio = device.soundMode == "LOCAL",
                            adminMode = device.adminMode,
                            scalingPercent = resolvedScaleFactor,
                            launchMode = device.launchMode,
                            remoteAppProgram = device.remoteAppProgram,
                            remoteAppArgs = device.remoteAppArgs,
                            remoteAppWorkDir = device.remoteAppWorkDir
                        )
                        if (newId > 0L) createdSessionId = newId
                        (newId > 0L) to RdpConnector.sessionGeneration()
                    }
                }
                suspend fun registerOwnSession() {
                    val id = createdSessionId
                    if (id > 0L) {
                        val stale = MultiSessionManager.sessions.value
                            .filter { it.deviceId == device.id && it.sessionId != id }
                            .map { it.sessionId }
                        ownSessionId = id
                        MultiSessionManager.register(MultiSessionEntry(
                            sessionId = id, deviceId = device.id, name = device.name,
                            hostPort = "${connectionEndpoint.host}:${connectionEndpoint.port}"
                        ))
                        if (stale.isNotEmpty()) {
                            withContext(Dispatchers.IO) { stale.forEach { RdpConnector.closeSession(it) } }
                        }
                    }
                }
                suspend fun retryConnect(touch: Boolean, compatibility: Boolean, hwDecode: Boolean = initialHardwareDecode): Boolean {
                    val previous = ownSessionId
                    ownSessionId = 0L
                    if (previous > 0L) {
                        MultiSessionManager.remove(previous)
                        withContext(Dispatchers.IO) { RdpConnector.closeSession(previous) }
                    }
                    val ok = connect(touch, compatibility, hwDecode)
                    if (ok) registerOwnSession()
                    return ok
                }
                if (!connect(true, false, initialHardwareDecode)) {
                    status = withContext(Dispatchers.IO) { RdpConnector.getStatus() }
                    connecting = false
                    // A rejected TLS handshake may carry a certificate challenge.
                    // Keep its generation alive until an explicit decision/retry.
                } else {
                    registerOwnSession()
                }
                var compatibilityRetried = false
                var hwFallbackRetried = false
                var transferSetupTried = false
                while (isActive) {
                    val observingOwn = ownSessionId <= 0L ||
                        withContext(Dispatchers.IO) { RdpConnector.activeSessionId() } == ownSessionId
                    if (!observingOwn) { delay(1000); continue }
                    val snapshot = withContext(Dispatchers.IO) {
                        SessionConnectionSnapshot(
                            status = RdpConnector.getStatus(),
                            connected = RdpConnector.isConnected(),
                            certificateChallenge = RdpConnector.certificateChallenge(),
                            everConnected = RdpConnector.hasConnected(),
                            connectFinished = RdpConnector.connectFinished(),
                            hasRenderedFrame = RdpConnector.hasRenderedFrame()
                        )
                    }
                    status = snapshot.status
                    if (snapshot.connected || snapshot.everConnected) hasEverConnected = true
                    if (snapshot.hasRenderedFrame) hasEverRenderedFrame = true
                    if (snapshot.connectFinished) connecting = false
                    val wasConnected = isConnected
                    if (input.overloadCount > 0) inputWarning = context.getString(R.string.input_busy)
                    if (input.failedTextSends > 0) inputWarning = context.getString(R.string.text_interrupted)
                    if (input.failedInputSendCount > 0) inputWarning = context.getString(R.string.input_send_failed)
                    isConnected = snapshot.connected
                    if (wasConnected && !isConnected) desktopView?.clearFrame()
                    sharedDriveState = withContext(Dispatchers.IO) { RdpConnector.sharedDriveState() }
                    if (isConnected) {
                        val dimensions = withContext(Dispatchers.IO) {
                            RdpConnector.getWidth() to RdpConnector.getHeight()
                        }
                        pipDesktopWidth = dimensions.first.coerceIn(100, 7680)
                        pipDesktopHeight = dimensions.second.coerceIn(100, 7680)
                    }
                    val challenge = snapshot.certificateChallenge
                    if (challenge != null) {
                        autoReconnectActive = false
                        connecting = false
                        val proposal = CertificateTrustPolicy.propose(connectionEndpoint, attemptNonce, challenge.snapshot(), expectedFingerprint)
                        if (proposal == null) status = context.getString(R.string.certificate_mismatch)
                        else if (pendingTrust == null && challenge.generation != dismissedCertificateGeneration && trustGuard.isActive()) pendingTrust = proposal
                    }
                    if (isConnected) {
                        autoReconnectActive = false
                        autoReconnectAttempts = 0
                        reconnectErrorCaption = ""
                        connecting = false
                        peerIsUnix = withContext(Dispatchers.IO) { RdpConnector.isPeerUnix() }
                        // Task 2: Start foreground service on first successful connection
                        if (!foregroundServiceStarted) {
                            RdpSessionForegroundService.start(context.applicationContext, device.name)
                            foregroundServiceStarted = true
                        }
                        val display = withContext(Dispatchers.IO) {
                            RdpConnector.updateDisplay()
                        }
                        displaySummary = display.summary
                        adaptiveReason = display.adaptiveReason
                        reconnectRequired = display.reconnectRequired
                        if (connectionFileTransferEnabled && !transferSetupTried) {
                            transferSetupTried = true
                            try {
                                // Assign inside IO so cancellation on returning to the UI
                                // cannot orphan a private staging root before finally closes it.
                                withContext(Dispatchers.IO) {
                                    transferController = TransferController.create(context.applicationContext,
                                        RdpConnector.sessionGeneration(), attemptNonce)
                                }
                            } catch (cancelled: CancellationException) { throw cancelled }
                            catch (_: Exception) { transferSetupError = context.getString(R.string.transfer_init_error) }
                        }
                        try { transferController?.refreshCapability() }
                        catch (cancelled: CancellationException) { throw cancelled }
                        catch (_: Exception) {
                            transferController?.close()
                            transferController = null
                            transferSetupError = context.getString(R.string.transfer_check_error)
                        }
                    } else {
                        transferController?.close()
                        transferController = null
                        val intentionalDisconnect = status.contains("Server signed out of the session") ||
                            status.contains("Server rejected RemoteApp")
                        if (intentionalDisconnect) autoReconnectActive = false
                        val certificateFailure = status.contains("证书") ||
                            status.contains("certificate", ignoreCase = true)
                        if (shouldAutomaticallyReconnect(
                                hasRenderedDesktopFrame = hasEverRenderedFrame,
                                connecting = connecting,
                                certificateChallengePending = challenge != null,
                                certificateFailure = certificateFailure,
                                intentionalDisconnect = intentionalDisconnect,
                                userRequestedDisconnect = userRequestedDisconnect
                            )) {
                            connecting = false
                            reconnectErrorCaption = RdpConnector.disconnectErrorCodeCaption()
                            autoReconnectActive = true
                        }
                    }
                    if (challenge == null && !isConnected && !hwFallbackRetried && initialHardwareDecode &&
                        status.contains("H.264 硬件解码不兼容")) {
                        hwFallbackRetried = true
                        settings = settings.copy(hardwareDecode = false)
                        preferences.edit().putBoolean("hardware_decode", false).apply()
                        if (permitsAutomaticActivationRetry(connectionSharedDriveMode)) {
                            connecting = true
                            if (!retryConnect(true, false, false)) connecting = false
                        } else {
                            connecting = false
                        }
                    }
                    // Retain the existing, narrowly scoped RDPEI activation compatibility retry.
                    if (challenge == null && !isConnected && !hasEverConnected && !compatibilityRetried &&
                        (status.contains("0x0002001c", ignoreCase = true) || status.contains("Timeout waiting for activation", ignoreCase = true))) {
                        if (permitsAutomaticActivationRetry(connectionSharedDriveMode)) {
                            compatibilityRetried = true
                            status = context.getString(R.string.touch_compat_retry)
                            connecting = true
                            if (!retryConnect(false, true, false)) connecting = false
                        } else {
                            // Reusing a captured grant here could resurrect drive access after a
                            // concurrent Stop sharing. No automatic new drive-enabled generation.
                            connecting = false
                            status = context.getString(R.string.drive_compatibility_manual)
                        }
                    }
                    delay(1000)
                }
            } finally {
                // Cancellation of the Compose scope must not cancel key releases/disconnect.
                attemptDriveGrant.requestRevocation()
                withContext(NonCancellable + Dispatchers.IO) {
                    attemptDriveGrant.revoke(RdpConnector::revokeSharedDrive)
                    transferController?.close()
                    transferController = null
                    input.shutdownAndJoin()
                    val ownId = ownSessionId
                    ownSessionId = 0L
                    MultiSessionManager.remove(ownId)
                    if (ownId > 0L) RdpConnector.closeSession(ownId)
                    val otherSessionsAlive = MultiSessionManager.sessions.value.isNotEmpty()
                    if (!otherSessionsAlive || userRequestedDisconnect) {
                        // Real disconnect / last session ended: reset the whole multi-connect group.
                        MultiSessionManager.clear()
                        RdpConnector.disconnect()
                        RdpSessionForegroundService.stop(context.applicationContext)
                    }
                }
            }
        }
    }
    DisposableEffect(input, trustGuard, attemptDriveGrant) { onDispose { attemptDriveGrant.requestRevocation(); trustGuard.invalidate(); input.shutdown() } }

    fun reconnect(automatic: Boolean = false) {
        userRequestedDisconnect = false
        desktopView?.clearFrame()
        transferController?.close()
        transferController = null
        trustGuard.invalidate()
        pendingTrust = null
        desktopView?.hideKeyboard()
        input.shutdown()
        isConnected = false
        connecting = true
        val previous = ownSessionId
        ownSessionId = 0L
        if (previous > 0L) {
            MultiSessionManager.remove(previous)
            uiScope.launch(Dispatchers.IO) { RdpConnector.closeSession(previous) }
        }
        if (!automatic) {
            autoReconnectActive = false
            autoReconnectAttempts = 0
            reconnectErrorCaption = ""
        }
        attempt++
    }

    LaunchedEffect(autoReconnectActive, isConnected, connecting, attempt) {
        if (autoReconnectActive && !isConnected && !connecting) {
            val backoffMillis = when (autoReconnectAttempts) {
                0 -> 500L
                1 -> 1_000L
                else -> 2_000L
            }
            delay(backoffMillis)
            if (autoReconnectActive && !isConnected && !connecting) {
                autoReconnectAttempts++
                reconnect(automatic = true)
            }
        }
    }

    fun saveSettings(value: SessionDisplaySettings) {
        val hwChanged = value.hardwareDecode != settings.hardwareDecode
        settings = value
        preferences.edit().putString("display_quality", value.quality.name)
            .putString("resolution_mode", value.resolution.name)
            .putBoolean("adaptive_quality", value.adaptive)
            .putBoolean("hardware_decode", value.hardwareDecode).apply()
        if (hwChanged && isConnected) reconnectRequired = true
    }
    val registryOwner = LocalActivityResultRegistryOwner.current
    val legacyDrivePermLauncher = if (registryOwner != null) {
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestMultiplePermissions()
        ) { results ->
            if (results.values.all { it } || PhoneStorageAccess.hasAllFilesAccess(context)) {
                PhoneStorageAccess.setSharePhoneStorageEnabled(context, true)
                showDriveStatus = false
                sharedDriveMode = SharedDriveMode.READ_WRITE
                reconnect()
            } else {
                driveActionError = context.getString(R.string.phone_storage_permission_needed)
            }
        }
    } else null

    BackHandler(enabled = true) {
        if (!showDisconnectConfirmDialog) showDisconnectConfirmDialog = true
    }

    LaunchedEffect(isConnected) {
        if (isConnected) while (true) {
            liveRxBytes = (TrafficStats.getUidRxBytes(Process.myUid()).coerceAtLeast(0) - baselineRx).coerceAtLeast(0)
            liveTxBytes = (TrafficStats.getUidTxBytes(Process.myUid()).coerceAtLeast(0) - baselineTx).coerceAtLeast(0)
            kotlinx.coroutines.delay(1000)
        }
    }

    fun exitSession() {
        userRequestedDisconnect = true
        autoReconnectActive = false
        desktopView?.getCurrentFrameBitmap()?.let { frame ->
            SessionPreviewStore.saveSessionSnapshot(context, device.id, frame)
        }
        attemptDriveGrant.requestRevocation()
        transferController?.close()
        transferController = null
        trustGuard.invalidate()
        pendingTrust = null
        input.shutdown()
        desktopView?.clearFrame()
        activity?.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        val endedAt = System.currentTimeMillis()
        uiScope.launch(Dispatchers.IO) {
            val rx = (TrafficStats.getUidRxBytes(Process.myUid()).coerceAtLeast(0) - baselineRx).coerceAtLeast(0)
            val tx = (TrafficStats.getUidTxBytes(Process.myUid()).coerceAtLeast(0) - baselineTx).coerceAtLeast(0)
            DeviceDatabase.getDatabase(context).sessionHistoryDao().insert(SessionHistoryEntity(
                deviceId = device.id, deviceName = device.name, host = "${device.host}:${device.port}",
                startedAt = sessionStartedAt, endedAt = endedAt,
                durationSeconds = ((endedAt - sessionStartedAt) / 1000).coerceAtLeast(0),
                rxBytes = rx, txBytes = tx, disconnectReason = "USER_DISCONNECT"
            ))
        }
        showDisconnectConfirmDialog = false
        onBack()
    }

    fun cancelAutoReconnect() {
        if (!autoReconnectActive) return
        exitSession()
    }

    fun requestExit() {
        if (!showDisconnectConfirmDialog) showDisconnectConfirmDialog = true
    }
    fun openFiles(direction: FileTransferDirection) {
        desktopView?.hideKeyboard()
        fileDirection = direction
        if (fileTransferEnabled) showFileTransfer = true else showFileEnable = true
    }

    fun shareSelectedRemoteFiles() {
        if (!device.clipboardSync) {
            android.widget.Toast.makeText(
                context, context.getString(R.string.quick_share_clipboard_disabled), android.widget.Toast.LENGTH_SHORT
            ).show()
            return
        }
        val controller = transferController
        if (controller == null) {
            android.widget.Toast.makeText(
                context,
                transferSetupError.ifBlank { context.getString(R.string.transfer_check_error) },
                android.widget.Toast.LENGTH_SHORT
            ).show()
            return
        }
        RdpConnector.requestQuickFilePull(appSettings.customTransferFolderUri, appSettings.customTransferFolderPath)
        input.enqueueShortcut(0x1D, 0x2E)
        uiScope.launch {
            val previousIds = controller.state.value.completed.mapTo(hashSetOf()) { it.id }
            val deadline = SystemClock.elapsedRealtime() + 2_500L
            delay(250)
            while (isActive && SystemClock.elapsedRealtime() < deadline) {
                controller.requestReceiveOffer(
                    timeoutMillis = (deadline - SystemClock.elapsedRealtime()).coerceAtLeast(1L)
                )
                if (controller.state.value.remoteOffer != null) break
                if (controller.state.value.error == TransferFailure.Reason.TIMEOUT.message) break
                delay(150)
            }
            val offer = controller.state.value.remoteOffer
            if (offer == null) {
                val offerError = controller.state.value.error
                val message = if (offerError == null ||
                    offerError == TransferFailure.Reason.UNSUPPORTED.message ||
                    offerError == TransferFailure.Reason.FILES_ONLY.message ||
                    offerError == TransferFailure.Reason.TIMEOUT.message
                ) context.getString(R.string.quick_share_no_file) else offerError
                android.widget.Toast.makeText(
                    context, message, android.widget.Toast.LENGTH_SHORT
                ).show()
                return@launch
            }

            controller.acceptReceive()
            val error = controller.state.value.error
            if (error != null) {
                android.widget.Toast.makeText(context, error, android.widget.Toast.LENGTH_LONG).show()
                return@launch
            }
            val received = controller.state.value.completed.filterNot { it.id in previousIds }
            if (received.isEmpty()) {
                android.widget.Toast.makeText(
                    context, context.getString(R.string.quick_share_no_file), android.widget.Toast.LENGTH_SHORT
                ).show()
                return@launch
            }
            for (file in received) {
                val destination = appSettings.customTransferFolderUri.takeIf { it.isNotBlank() }?.let(Uri::parse)
                if (destination != null) controller.exportCompleted(file.id, destination)
                else {
                    val folder = appSettings.customTransferFolderPath.takeIf { it.isNotBlank() }
                        ?.let { java.io.File(it) } ?: context.getExternalFilesDir("SDeckTransfer")
                    if (folder == null) {
                        android.widget.Toast.makeText(context, context.getString(R.string.transfer_check_error), android.widget.Toast.LENGTH_LONG).show()
                        return@launch
                    }
                    controller.exportCompletedToPath(file.id, folder)
                }
                val exportError = controller.state.value.error
                if (exportError != null) {
                    android.widget.Toast.makeText(context, exportError, android.widget.Toast.LENGTH_LONG).show()
                    return@launch
                }
            }
        }
    }

    fun openSharedDrive() {
        desktopView?.hideKeyboard()
        input.releasePressedInputs()
        driveActionError = ""
        showDriveStatus = true
    }
    fun enterPictureInPicture() {
        if (!PipPermissionHelper.isPictureInPictureAllowed(context)) {
            showPipPermissionDialog = true
            return
        }
        val params = (activity as? MainActivity)?.buildPictureInPictureParams()
            ?: PictureInPictureParams.Builder()
                .setAspectRatio(Rational(pipDesktopWidth.coerceIn(100, 7680), pipDesktopHeight.coerceIn(100, 7680)))
                .build()
        activity?.enterPictureInPictureMode(params)
    }
    fun revokeSharedDrive() {
        if (driveActionBusy) return
        driveActionBusy = true
        driveActionError = ""
        attemptDriveGrant.requestRevocation() // Nonblocking even while connect is publishing its generation.
        sharedDriveMode = SharedDriveMode.OFF
        uiScope.launch {
            val stopped = withContext(Dispatchers.IO) { attemptDriveGrant.revoke(RdpConnector::revokeSharedDrive) }
            if (trustGuard.isActive()) {
                sharedDriveState = withContext(Dispatchers.IO) { RdpConnector.sharedDriveState() }
                driveActionBusy = false
                if (!stopped) driveActionError = context.getString(R.string.drive_stop_failed)
            }
        }
    }
    fun dismissCertificate() {
        attemptDriveGrant.requestRevocation()
        sharedDriveMode = SharedDriveMode.OFF
        dismissedCertificateGeneration = pendingTrust?.challenge?.generation ?: -1L
        trustGuard.invalidate()
        pendingTrust = null
        status = context.getString(R.string.trust_cancelled)
        connecting = false
    }

    SessionViewportLayout(
        fullscreen = fullscreen,
        hudDockState = hudDockState,
        keyboardViewportMode = appSettings.keyboardViewportMode,
        compatImeBottomPx = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) imeHeightPx else 0,
        onLocalDesktopSize = { localDesktopSize = it },
        onLogicalViewport = {
            if (it.width > 0 && it.height > 0) {
                viewportSize = it
                desktopView?.setLogicalViewport(it.width, it.height)
            }
        },
        header = {
            if (!isInPictureInPicture && !compactLandscape) TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = { Column { Text(device.name, maxLines = 1); Text(if (isConnected) context.getString(R.string.connected) else UiMessages.text(context, status), style = MaterialTheme.typography.labelSmall, maxLines = 1) } },
                navigationIcon = { IconButton(onClick = ::requestExit) { Icon(Icons.AutoMirrored.Filled.ArrowBack, context.getString(R.string.back)) } },
                actions = {
                    IconButton(onClick = { fullscreen = true }) { Icon(Icons.Default.Fullscreen, context.getString(R.string.fullscreen)) }
                    if (landscape) IconButton(onClick = { expandedLandscapeTools = false }) { Icon(Icons.Default.Fullscreen, context.getString(R.string.collapse_tools)) }
                    IconButton(onClick = { showSettings = true }) { Icon(Icons.Default.Settings, context.getString(R.string.display_settings)) }
                    IconButton(onClick = ::requestExit) { Icon(Icons.Default.Stop, context.getString(R.string.disconnect)) }
                }
            )
        },
        desktop = {
            Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
                if (isConnected || autoReconnectActive) {
                    AndroidView(
                        factory = {
                            RdpDesktopView(
                                it,
                                input,
                                modifierState,
                                onSoftKeyboardVisibilityChanged = { visible ->
                                    imeVisible = visible
                                    (activity as? MainActivity)?.setSoftKeyboardVisible(visible)
                                }
                            ).also { view ->
                            desktopView = view
                            view.setPointerMode(pointerMode)
                            view.setTwoFingerTapAction(appSettings.twoFingerTapAction)
                            view.setGestureSettings(appSettings.twoFingerScrollSensitivity, appSettings.rightClickTriggerMode, appSettings.rightClickHoldDelayMs, appSettings.lockViewportZoom)
                            view.setKeyboardViewportState(
                                appSettings.keyboardViewportMode == "FIXED_SCROLLABLE",
                                imeHeightPx
                            )
                            view.setLogicalViewport(viewportSize.width, viewportSize.height)
                        } },
                        update = {
                            it.setPointerMode(pointerMode)
                            it.setTwoFingerTapAction(appSettings.twoFingerTapAction)
                            it.setGestureSettings(appSettings.twoFingerScrollSensitivity, appSettings.rightClickTriggerMode, appSettings.rightClickHoldDelayMs, appSettings.lockViewportZoom)
                            it.setKeyboardViewportState(
                                appSettings.keyboardViewportMode == "FIXED_SCROLLABLE",
                                imeHeightPx
                            )
                            it.setLogicalViewport(viewportSize.width, viewportSize.height)
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                    if (autoReconnectActive) {
                        Box(
                            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.28f)),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = SDeckTheme.colors.surface,
                                border = BorderStroke(1.dp, SDeckTheme.colors.border),
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp)
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            context.getString(
                                                R.string.reconnecting_to_device,
                                                device.name,
                                                if (connecting) autoReconnectAttempts.coerceAtLeast(1)
                                                else autoReconnectAttempts + 1
                                            ),
                                            style = SDeckType.body.copy(color = SDeckTheme.colors.textPrimary),
                                            maxLines = 1
                                        )
                                        if (reconnectErrorCaption.isNotBlank()) {
                                            Text(
                                                reconnectErrorCaption,
                                                style = SDeckType.meta.copy(color = SDeckTheme.colors.textSecondary),
                                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                            )
                                        }
                                    }
                                    SDeckButton(
                                        text = context.getString(R.string.disconnect),
                                        onClick = ::cancelAutoReconnect,
                                        variant = SDeckButtonVariant.Default
                                    )
                                }
                            }
                        }
                    }
                }
                FloatingCustomKeyBar(
                    visible = isConnected &&
                        !isInPictureInPicture &&
                        !autoReconnectActive &&
                        appSettings.floatingCustomKeyBarEnabled &&
                        !imeState.isKeyboardVisible,
                    autoHide = appSettings.autoHideFloatingKeyBar,
                    customShortcutCombos = appSettings.customShortcutCombos,
                    onExecuteShortcut = { combo ->
                        input.enqueueAction {
                            RdpConnector.sendShortcutCombo(combo.modifiers, combo.keyCode)
                        }
                    }
                )
            }
        },
        windowOverlay = {
            if (!isConnected || multiConnectInProgress) {
                ConnectionLoadingOverlay(
                    status = if (multiConnectInProgress) multiConnectStatus.ifBlank { context.getString(R.string.connecting) }
                    else if (autoReconnectActive) {
                        context.getString(
                            R.string.reconnecting_to_device,
                            device.name,
                            if (connecting) autoReconnectAttempts.coerceAtLeast(1) else autoReconnectAttempts + 1
                        )
                    } else UiMessages.text(context, status),
                    detail = if (autoReconnectActive) reconnectErrorCaption else RdpConnector.disconnectInfo(),
                    connecting = connecting || autoReconnectActive || multiConnectInProgress,
                    autoReconnectActive = autoReconnectActive,
                    onReconnect = { showReconnect = true },
                    onCancelAutoReconnect = ::cancelAutoReconnect,
                    onDiagnostics = {
                        diagnostics = inputDiagnostics().ifBlank { context.getString(R.string.no_diagnostics) }
                        showDiagnostics = true
                    }
                )
            }
        },
        windowOverlayVisible = !isConnected || multiConnectInProgress,
        toolbar = {
            if (!isInPictureInPicture) Surface(tonalElevation = 6.dp) {
                if (compactLandscape) Column(Modifier.fillMaxWidth()) {
                    // Reserve only 56dp for tools, not a header plus static hints.
                    // Telemetry text never changes this geometry.
                    Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = ::requestExit) { Icon(Icons.Default.Stop, context.getString(R.string.disconnect)) }
                        if (wideLandscapeToolbar) Column(Modifier.weight(1f)) {
                            Text(device.name, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            Text(when {
                                inputWarning.isNotBlank() -> context.getString(R.string.input_warning)
                                reconnectRequired -> context.getString(R.string.display_reconnect_required)
                                isConnected -> context.getString(R.string.connected)
                                else -> UiMessages.text(context, status)
                            }, style = MaterialTheme.typography.labelSmall, maxLines = 1,
                                color = if (inputWarning.isNotBlank()) MaterialTheme.colorScheme.error else LocalContentColor.current)
                        }
                        IconButton(onClick = { setPointerMode(!pointerMode) }, enabled = isConnected) {
                            Icon(if (pointerMode) Icons.Default.Mouse else Icons.Default.TouchApp, if (pointerMode) context.getString(R.string.direct_touch) else context.getString(R.string.trackpad))
                        }
                        IconButton(onClick = { if (imeVisible || imeHeightPx > 0) desktopView?.hideKeyboard() else desktopView?.showKeyboard() }, enabled = isConnected) { Icon(Icons.Default.Keyboard, context.getString(R.string.toggle_keyboard)) }
                        if (wideLandscapeToolbar) {
                            IconButton(onClick = { showPaste = true }, enabled = isConnected) { Icon(Icons.Default.ContentPaste, context.getString(R.string.send_text)) }
                            IconButton(onClick = { desktopView?.resetZoom() }, enabled = isConnected) { Icon(Icons.Default.ZoomOutMap, context.getString(R.string.reset_view)) }
                        }
                        IconButton(onClick = { showSettings = true }) { Icon(Icons.Default.Settings, context.getString(R.string.display_settings)) }
                        IconButton(onClick = { fullscreen = true }) { Icon(Icons.Default.Fullscreen, context.getString(R.string.fullscreen)) }
                        IconButton(onClick = { expandedLandscapeTools = true }) { Icon(Icons.Default.FullscreenExit, context.getString(R.string.expand_tools)) }
                    }
                } else {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { setPointerMode(!pointerMode) }, enabled = isConnected) {
                                Icon(if (pointerMode) Icons.Default.Mouse else Icons.Default.TouchApp, if (pointerMode) context.getString(R.string.direct_touch) else context.getString(R.string.trackpad))
                            }
                            IconButton(onClick = { if (imeVisible || imeHeightPx > 0) desktopView?.hideKeyboard() else desktopView?.showKeyboard() }, enabled = isConnected) { Icon(Icons.Default.Keyboard, context.getString(R.string.toggle_keyboard)) }
                            IconButton(onClick = { showPaste = true }, enabled = isConnected) { Icon(Icons.Default.ContentPaste, context.getString(R.string.send_text)) }
                            TextButton(onClick = { desktopView?.resetZoom() }, enabled = isConnected) { Text(context.getString(R.string.reset_view)) }
                            TextButton(onClick = { showSettings = true }) { Text(context.getString(R.string.quality_short)) }
                        }
                        Text(if (pointerMode) context.getString(R.string.trackpad_hint) else context.getString(R.string.touch_hint), style = MaterialTheme.typography.labelSmall, minLines = 2, maxLines = 2, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                        // Always reserve exactly two text lines. Status wrapping must not
                        // change our viewport and trigger a resize/ack/resize feedback loop.
                        Text(
                            text = UiMessages.text(context, inputWarning).ifBlank { if (reconnectRequired) context.getString(R.string.display_reconnect_summary, UiMessages.text(context, displaySummary)) else UiMessages.text(context, displaySummary).ifBlank { context.getString(R.string.waiting_display) } },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (inputWarning.isNotBlank()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                            minLines = 2, maxLines = 2,
                            modifier = Modifier.fillMaxWidth().clickable(enabled = reconnectRequired) { showReconnect = true }
                        )
                    }
                }
            }
        },
        imeQuickBar = {
            SessionImeQuickBar(
                visible = !isInPictureInPicture && imeState.isKeyboardVisible && isConnected,
                input = input,
                modifierState = modifierState,
                onHideKeyboard = { desktopView?.hideKeyboard() },
                customShortcutCombos = appSettings.customShortcutCombos,
                enabledDockExtraKeys = appSettings.enabledDockExtraKeys
            )
        },
        imeControls = {
            if (!isInPictureInPicture) MagneticEdgeHud(
                dockState = hudDockState,
                viewportWidthPx = localDesktopSize.width.takeIf { it > 0 } ?: viewportSize.width,
                viewportHeightPx = localDesktopSize.height.takeIf { it > 0 } ?: viewportSize.height,
        input = input,
        deviceName = multiSessions.firstOrNull { it.sessionId == multiActiveId }?.name ?: device.name,
        sessionHostPort = multiSessions.firstOrNull { it.sessionId == multiActiveId }?.hostPort ?: "${device.host}:${device.port}",
        sessionPingMs = multiSessions.firstOrNull { it.sessionId == multiActiveId }?.pingMs ?: -1,
        sessions = multiSessions,
        activeSessionId = multiActiveId,
        onSelectSession = { id -> switchSession(id) },
        onMultiConnect = { showMultiConnect = true },
        peerIsUnix = peerIsUnix,
                fullscreen = fullscreen,
                imeVisible = imeVisible || imeHeightPx > 0,
                pointerMode = pointerMode,
                connected = isConnected,
                rxBytes = liveRxBytes,
                txBytes = liveTxBytes,
                onKeyboard = { if (imeVisible || imeHeightPx > 0) desktopView?.hideKeyboard() else desktopView?.showKeyboard() },
                onPointerMode = { setPointerMode(!pointerMode) },
                onChromeMode = { fullscreen = !fullscreen },
                onSettings = { showSettings = true },
                onPaste = { showPaste = true },
                onResetZoom = { desktopView?.resetZoom() },
                onLockZoom = { locked -> desktopView?.setZoomLocked(locked) },
                onShareFile = ::shareSelectedRemoteFiles,
                onSendFiles = { openFiles(FileTransferDirection.SEND) },
                onReceiveFiles = { openFiles(FileTransferDirection.RECEIVE) },
                onExit = if (autoReconnectActive) ::cancelAutoReconnect else ::requestExit,
                onSharedDrive = ::openSharedDrive,
                onRotateScreen = {
                    rotateScreen()
                    if (!isConnected || !RdpConnector.rotateTargetDisplay()) {
                        android.widget.Toast.makeText(
                            context,
                            context.getString(R.string.display_rotate_failed),
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                onPictureInPicture = ::enterPictureInPicture,
                modifierState = modifierState
            )
        }
    )
    
    if (!isInPictureInPicture) {
    if (showDisconnectConfirmDialog) {
        SDeckDialog(
            onDismissRequest = { showDisconnectConfirmDialog = false },
            title = context.getString(R.string.disconnect_session_title),
            confirmText = context.getString(R.string.disconnect),
            dismissText = context.getString(R.string.stay_connected),
            onConfirm = ::exitSession,
            onDismiss = { showDisconnectConfirmDialog = false },
            confirmVariant = SDeckButtonVariant.Danger
        ) {
            Text(context.getString(R.string.disconnect_session_body, device.name), style = SDeckType.body.copy(color = SDeckTheme.colors.textPrimary))
        }
    }
    if (showPipPermissionDialog) {
        SDeckDialog(
            onDismissRequest = { showPipPermissionDialog = false },
            title = context.getString(R.string.pip_permission_title),
            confirmText = context.getString(R.string.grant_permission),
            onConfirm = {
                showPipPermissionDialog = false
                context.startActivity(
                    Intent(
                        "android.settings.PICTURE_IN_PICTURE_SETTINGS",
                        Uri.parse("package:${context.packageName}")
                    )
                )
            },
            dismissText = context.getString(R.string.cancel),
            onDismiss = { showPipPermissionDialog = false }
        ) {
            Text(context.getString(R.string.pip_permission_body), style = SDeckType.body.copy(color = SDeckTheme.colors.textPrimary))
        }
    }
    if (showDriveStatus) SharedDriveStatusDialog(
        state = sharedDriveState,
        onStopSharing = ::revokeSharedDrive,
        onReconnect = {
            if (PhoneStorageAccess.hasAllFilesAccess(context)) {
                PhoneStorageAccess.setSharePhoneStorageEnabled(context, true)
                showDriveStatus = false
                sharedDriveMode = SharedDriveMode.READ_WRITE
                reconnect()
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                PhoneStorageAccess.openManageAllFilesSettings(context)
                driveActionError = context.getString(R.string.phone_storage_permission_needed)
            } else {
                legacyDrivePermLauncher?.launch(PhoneStorageAccess.legacyPermissions())
            }
        },
        onDismiss = { showDriveStatus = false },
        actionError = driveActionError,
        busy = driveActionBusy,
        canStop = sharedDriveMode != SharedDriveMode.OFF || sharedDriveState.mayRevoke
    )
    transferController?.let { controller ->
        SessionFileTransferUi(controller, showFileTransfer, fileDirection,
            onReconnect = { showFileTransfer = false; showReconnect = true },
            onDismiss = { showFileTransfer = false })
    }
    if (showFileTransfer && isConnected && transferController == null && transferSetupError.isNotBlank()) {
        SDeckDialog(
            onDismissRequest = { showFileTransfer = false },
            title = context.getString(R.string.transfer_unavailable),
            confirmText = context.getString(R.string.close),
            onConfirm = { showFileTransfer = false }
        ) {
            Text(transferSetupError, style = SDeckType.body.copy(color = SDeckTheme.colors.textPrimary))
        }
    }
    if (showFileEnable) {
        SDeckDialog(
            onDismissRequest = { showFileEnable = false },
            title = context.getString(R.string.transfer_enable_title),
            confirmText = context.getString(R.string.enable_reconnect),
            onConfirm = {
                showFileEnable = false
                fileTransferEnabled = true
                showFileTransfer = true
                reconnect()
            },
            dismissText = context.getString(R.string.cancel),
            onDismiss = { showFileEnable = false }
        ) {
            Text(context.getString(R.string.transfer_enable_body), style = SDeckType.body.copy(color = SDeckTheme.colors.textPrimary))
        }
    }
    pendingTrust?.let { pending ->
        CertificateTrustDialog(pending, savingTrust, trustError, onCancel = ::dismissCertificate, onTrust = {
            if (!savingTrust && pendingTrust == pending && endpoint == pending.endpoint && trustGuard.isActive()) {
                savingTrust = true
                trustError = ""
                uiScope.launch {
                    val saved = withContext(Dispatchers.IO) {
                        trustGuard.approveIfActive {
                            trustStore.approve(pending, pending.endpoint, attemptNonce, RdpConnector.certificateChallenge()?.snapshot())
                        }
                    }
                    if (pendingTrust == pending && trustGuard.isActive()) {
                        savingTrust = false
                        if (saved) reconnect()
                        else trustError = context.getString(R.string.trust_save_error)
                    }
                }
            }
        })
    }
    pendingMultiTrust?.let { pending ->
        CertificateTrustDialog(pending, multiTrustSaving, multiTrustError, onCancel = {
            if (!multiTrustSaving) {
                val failedId = multiTrustSessionId
                pendingMultiTrust = null
                multiTrustTarget = null
                multiTrustSessionId = 0L
                multiTrustError = ""
                multiConnectInProgress = false
                multiConnectStatus = ""
                uiScope.launch {
                    withContext(Dispatchers.IO) {
                        if (failedId > 0L) RdpConnector.closeSession(failedId)
                    }
                    MultiSessionManager.remove(failedId)
                    restoreOwnSession()
                }
            }
        }, onTrust = {
            if (!multiTrustSaving) {
                val target = multiTrustTarget
                if (target != null) {
                    multiTrustSaving = true
                    multiTrustError = ""
                    uiScope.launch {
                        // Keep the failed B session active until approval reads its live challenge.
                        val live = withContext(Dispatchers.IO) { RdpConnector.certificateChallenge()?.snapshot() }
                        val saved = withContext(Dispatchers.IO) {
                            trustStore.approve(pending, pending.endpoint, attemptNonce, live)
                        }
                        multiTrustSaving = false
                        if (saved) {
                            val failedId = multiTrustSessionId
                            withContext(Dispatchers.IO) {
                                if (failedId > 0L) RdpConnector.closeSession(failedId)
                            }
                            MultiSessionManager.remove(failedId)
                            pendingMultiTrust = null
                            multiTrustTarget = null
                            multiTrustSessionId = 0L
                            multiTrustError = ""
                            multiConnectInProgress = false
                            multiConnectStatus = ""
                            startMultiConnect(target)
                        } else {
                            multiTrustError = context.getString(R.string.trust_save_error)
                        }
                    }
                }
            }
        })
    }
    if (showSettings) DisplaySettingsDialog(settings, device,
        sessionInfo = UiMessages.text(context, displaySummary.ifBlank { status }), adaptiveInfo = UiMessages.text(context, adaptiveReason),
        inputWarning = UiMessages.text(context, inputWarning), reconnectRequired = reconnectRequired,
        fileTransferConnected = isConnected,
        onSendFiles = { showSettings = false; openFiles(FileTransferDirection.SEND) },
        onReceiveFiles = { showSettings = false; openFiles(FileTransferDirection.RECEIVE) },
        onReconnect = { showSettings = false; showReconnect = true },
        onSharedDrive = { showSettings = false; openSharedDrive() },
        onChange = ::saveSettings, onDismiss = { showSettings = false }, onDiagnostics = {
        diagnostics = inputDiagnostics().ifBlank { context.getString(R.string.no_diagnostics) }; showDiagnostics = true
    })
    if (showReconnect) {
        SDeckDialog(
            onDismissRequest = { showReconnect = false },
            title = context.getString(R.string.reconnect_title),
            confirmText = context.getString(R.string.reconnect),
            onConfirm = { showReconnect = false; reconnect() },
            dismissText = context.getString(R.string.cancel),
            onDismiss = { showReconnect = false }
        ) {
            Text(context.getString(R.string.reconnect_body), style = SDeckType.body.copy(color = SDeckTheme.colors.textPrimary))
        }
    }
    if (showPaste) {
        var text by remember { mutableStateOf(clipboard.getText()?.text.orEmpty()) }
        SDeckDialog(
            onDismissRequest = { showPaste = false },
            title = context.getString(R.string.send_text),
            confirmText = context.getString(R.string.send),
            confirmEnabled = isConnected && text.isNotEmpty(),
            onConfirm = {
                val payload = text
                showPaste = false
                if (payload.isNotEmpty()) {
                    uiScope.launch {
                        val rc = withContext(Dispatchers.IO) { RdpConnector.sendBulkText(payload) }
                        if (rc != 0) {
                            inputWarning = context.getString(R.string.text_interrupted)
                        }
                    }
                }
            },
            dismissText = context.getString(R.string.cancel),
            onDismiss = { showPaste = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(SDeckSpace.s12)) {
                SDeckTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = context.getString(R.string.text_field),
                    singleLine = false,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(context.getString(R.string.text_input_help), style = SDeckType.meta.copy(color = SDeckTheme.colors.textSecondary))
            }
        }
    }
    if (showDiagnostics) {
        SDeckDialog(
            onDismissRequest = { showDiagnostics = false },
            title = context.getString(R.string.diagnostics),
            confirmText = context.getString(R.string.copy_close),
            onConfirm = { clipboard.setText(AnnotatedString(diagnostics)); showDiagnostics = false },
            dismissText = context.getString(R.string.close),
            onDismiss = { showDiagnostics = false }
        ) {
            Text(diagnostics, modifier = Modifier.verticalScroll(rememberScrollState()), style = SDeckType.meta.copy(color = SDeckTheme.colors.textPrimary))
        }
    }
    if (showMultiConnect) {
        val excluded = multiSessions.map { it.deviceId }.toSet() + device.id
        val candidates = multiConnectDevices.filter { it.id !in excluded }
        SDeckDialog(
            onDismissRequest = { showMultiConnect = false },
            title = context.getString(R.string.multi_connect_title),
            dismissText = context.getString(R.string.close),
            onDismiss = { showMultiConnect = false }
        ) {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(SDeckSpace.s8)
            ) {
                Text(context.getString(R.string.multi_connect_hint),
                    style = SDeckType.meta.copy(color = SDeckTheme.colors.textSecondary))
                if (candidates.isEmpty()) {
                    Text(context.getString(R.string.multi_connect_empty),
                        style = SDeckType.body.copy(color = SDeckTheme.colors.textTertiary))
                } else {
                    candidates.forEach { candidate ->
                        Surface(
                            color = SDeckTheme.colors.surfaceElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SDeckTheme.colors.border),
                            modifier = Modifier.fillMaxWidth().clickable { startMultiConnect(candidate) }
                        ) {
                            Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                Text(candidate.name,
                                    style = SDeckType.body.copy(color = SDeckTheme.colors.textPrimary),
                                    maxLines = 1)
                                Text("${candidate.host}:${candidate.port}",
                                    style = SDeckType.meta.copy(color = SDeckTheme.colors.textSecondary,
                                        fontFamily = SDeckType.mono),
                                    maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun ConnectionLoadingOverlay(
    status: String,
    detail: String,
    connecting: Boolean,
    autoReconnectActive: Boolean,
    onReconnect: () -> Unit,
    onCancelAutoReconnect: () -> Unit,
    onDiagnostics: () -> Unit
) {
    BoxWithConstraints(
        Modifier.fillMaxSize().pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) awaitPointerEvent()
            }
        }
    ) {
        val landscape = maxWidth > maxHeight
        val viewportWidth = maxWidth
        val logoSize = if (landscape) {
            (maxHeight * 0.38f).coerceIn(130.dp, 200.dp)
        } else {
            (maxWidth * 0.54f).coerceIn(170.dp, 240.dp)
        }
        val context = LocalContext.current

        Image(
            painter = painterResource(
                if (landscape) R.drawable.connection_background_landscape
                else R.drawable.connection_background_portrait
            ),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Image(
            painter = painterResource(R.drawable.connection_loading_logo),
            contentDescription = context.getString(R.string.app_name),
            modifier = Modifier.size(logoSize).align(Alignment.Center)
        )

        if (!connecting || autoReconnectActive) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .padding(horizontal = 16.dp, vertical = 16.dp)
                    .widthIn(max = 480.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.42f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            status,
                            color = Color.White,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (detail.isNotBlank()) {
                            Text(
                                detail,
                                color = Color.White.copy(alpha = 0.82f),
                                style = SDeckType.meta,
                                textAlign = TextAlign.Center,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (autoReconnectActive) {
                        ConnectionActionChip(
                            text = stringResource(R.string.disconnect),
                            primary = false,
                            onClick = onCancelAutoReconnect
                        )
                    }
                }
            }
        }

        val footerInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
        Box(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(footerInsets)
        ) {
            val copyright = context.getString(R.string.loading_copyright)
            val copyrightStyle = MaterialTheme.typography.labelSmall.copy(
                color = Color.White.copy(alpha = 0.70f),
                fontSize = 10.sp,
                shadow = Shadow(Color.Black.copy(alpha = 0.75f), Offset(1f, 1f), 3f)
            )
            val copyrightBackground = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(Color.Black.copy(alpha = 0.24f))
                .padding(horizontal = 6.dp, vertical = 4.dp)

            if (viewportWidth < 480.dp) {
                Text(
                    copyright,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 16.dp, end = 16.dp, bottom = 56.dp)
                        .then(copyrightBackground),
                    style = copyrightStyle
                )
                Row(
                    modifier = Modifier.align(Alignment.BottomEnd).padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (connecting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Text(
                            status,
                            color = Color.White,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 80.dp)
                        )
                    }
                    ConnectionActionChip(
                        text = stringResource(R.string.reconnect),
                        primary = true,
                        onClick = onReconnect
                    )
                    ConnectionActionChip(
                        text = stringResource(R.string.view_diagnostics),
                        primary = false,
                        onClick = onDiagnostics
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        copyright,
                        modifier = Modifier.weight(1f).then(copyrightBackground),
                        style = copyrightStyle
                    )
                    if (connecting) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Text(
                                status,
                                color = Color.White,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 80.dp)
                            )
                        }
                    }
                    ConnectionActionChip(
                        text = stringResource(R.string.reconnect),
                        primary = true,
                        onClick = onReconnect
                    )
                    ConnectionActionChip(
                        text = stringResource(R.string.view_diagnostics),
                        primary = false,
                        onClick = onDiagnostics
                    )
                }
            }
        }
    }
}

@Composable
private fun ConnectionActionChip(
    text: String,
    primary: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(8.dp)
    Surface(
        modifier = Modifier
            .height(32.dp)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick),
        shape = shape,
        color = if (primary) Color.White else Color.Black.copy(alpha = 0.42f),
        contentColor = if (primary) Color.Black else Color.White,
        border = if (primary) null else BorderStroke(1.dp, Color.White.copy(alpha = 0.48f))
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(text, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1)
        }
    }
}


@Composable
internal fun SessionFloatingControls(input: RdpInputDispatcher, fullscreen: Boolean, imeVisible: Boolean,
    pointerMode: Boolean, connected: Boolean, onKeyboard: () -> Unit, onPointerMode: () -> Unit,
    onChromeMode: () -> Unit, onSettings: () -> Unit, onPaste: () -> Unit, onResetZoom: () -> Unit,
    onSendFiles: () -> Unit, onReceiveFiles: () -> Unit, onExit: () -> Unit,
    onSharedSpace: () -> Unit = {}, onSharedDrive: () -> Unit = {}, onRotateScreen: () -> Unit = {}) {
    val context = LocalContext.current
    val dockState = remember { HudDockState() }
    MagneticEdgeHud(
        dockState = dockState,
        viewportWidthPx = 0,
        viewportHeightPx = 0,
        input = input,
        deviceName = context.getString(R.string.app_name),
        peerIsUnix = false,
        fullscreen = fullscreen,
        imeVisible = imeVisible,
        pointerMode = pointerMode,
        connected = connected,
        onKeyboard = onKeyboard,
        onPointerMode = onPointerMode,
        onChromeMode = onChromeMode,
        onSettings = onSettings,
        onPaste = onPaste,
        onResetZoom = onResetZoom,
        onSendFiles = onSendFiles,
        onReceiveFiles = onReceiveFiles,
        onExit = onExit,
        onSharedSpace = onSharedSpace,
        onSharedDrive = onSharedDrive,
        onRotateScreen = onRotateScreen
    )
}


@Composable
internal fun DisplaySettingsDialog(settings: SessionDisplaySettings, device: Device, sessionInfo: String, adaptiveInfo: String, inputWarning: String,
    reconnectRequired: Boolean, fileTransferConnected: Boolean, onSendFiles: () -> Unit, onReceiveFiles: () -> Unit,
    onReconnect: () -> Unit, onChange: (SessionDisplaySettings) -> Unit, onDismiss: () -> Unit, onDiagnostics: () -> Unit,
    onSharedSpace: () -> Unit = {}, onSharedDrive: () -> Unit = {}) {
    val context = LocalContext.current
    val c = SDeckTheme.colors
    SDeckDialog(onDismissRequest = onDismiss, title = context.getString(R.string.display_network),
        confirmText = context.getString(R.string.done), onConfirm = onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(SDeckSpace.s12)) {
            Text(context.getString(R.string.session_status), style = SDeckType.labelSmall.copy(color = c.textSecondary))
            Text(sessionInfo, style = SDeckType.meta.copy(color = c.textPrimary))
            Text(if (settings.adaptive) context.getString(R.string.adaptive_status, adaptiveInfo) else context.getString(R.string.adaptive_off), style = SDeckType.meta.copy(color = c.textPrimary))
            if (inputWarning.isNotBlank()) Text(inputWarning, style = SDeckType.meta.copy(color = c.danger))
            if (reconnectRequired) SDeckButton(text = context.getString(R.string.reconnect_settings), onClick = onReconnect, variant = SDeckButtonVariant.OnAccent)
            Spacer(Modifier.height(SDeckSpace.s8))
            Text(context.getString(R.string.drive_status_title), style = SDeckType.labelSmall.copy(color = c.textSecondary))
            SDeckButton(text = context.getString(R.string.phone_storage_share_title), onClick = onSharedDrive, variant = SDeckButtonVariant.OnAccent, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(SDeckSpace.s8))
            Text(context.getString(R.string.remote_resolution), style = SDeckType.labelSmall.copy(color = c.textSecondary))
            Text(context.getString(R.string.remote_resolution_locked), style = SDeckType.meta.copy(color = c.textSecondary))
            Text(context.getString(R.string.quality_limit), style = SDeckType.labelSmall.copy(color = c.textSecondary))
            Text(context.getString(R.string.quality_help), style = SDeckType.meta.copy(color = c.textSecondary))
            DisplayQuality.entries.forEach { quality ->
                val qualityLabel = context.getString(when (quality) { DisplayQuality.ECONOMY -> R.string.quality_economy; DisplayQuality.BALANCED -> R.string.quality_balanced; DisplayQuality.SHARP -> R.string.quality_sharp })
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(
                    selected = settings.quality == quality, role = Role.RadioButton,
                    onClick = { onChange(settings.copy(quality = quality)) }
                ).semantics { contentDescription = context.getString(R.string.quality_a11y, qualityLabel) }, verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(settings.quality == quality, onClick = null)
                    Spacer(Modifier.width(SDeckSpace.s12))
                    Text(qualityLabel, modifier = Modifier.weight(1f), style = SDeckType.body.copy(color = c.textPrimary))
                }
            }
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(
                value = settings.adaptive, role = Role.Switch,
                onValueChange = { onChange(settings.copy(adaptive = it)) }
            ).semantics { contentDescription = context.getString(R.string.adaptive_quality) }, verticalAlignment = Alignment.CenterVertically) {
                Switch(settings.adaptive, onCheckedChange = null)
                Spacer(Modifier.width(SDeckSpace.s12))
                Text(context.getString(R.string.adaptive_quality), style = SDeckType.body.copy(color = c.textPrimary))
            }
            Text(context.getString(R.string.adaptive_help), style = SDeckType.meta.copy(color = c.textSecondary))
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(
                value = settings.hardwareDecode, role = Role.Switch,
                onValueChange = { onChange(settings.copy(hardwareDecode = it)) }
            ).semantics { contentDescription = context.getString(R.string.hardware_decode) }, verticalAlignment = Alignment.CenterVertically) {
                Switch(settings.hardwareDecode, onCheckedChange = null)
                Spacer(Modifier.width(SDeckSpace.s12))
                Text(context.getString(R.string.hardware_decode), style = SDeckType.body.copy(color = c.textPrimary))
            }
            Text(context.getString(R.string.hardware_decode_help), style = SDeckType.meta.copy(color = c.textSecondary))
            Spacer(Modifier.height(SDeckSpace.s8))
            Text(context.getString(R.string.gesture_help), style = SDeckType.meta.copy(color = c.textSecondary))
            Spacer(Modifier.height(SDeckSpace.s8))
            Text(context.getString(R.string.security_help), style = SDeckType.meta.copy(color = c.danger))
            SDeckButton(text = context.getString(R.string.view_diagnostics_full), onClick = onDiagnostics, variant = SDeckButtonVariant.OnAccent)
        }
    }
}


private fun CertificateChallenge.snapshot() = CertificateChallengeSnapshot(
    generation, fingerprint, subject, issuer, host, port, effectiveServerName, reason
)

@Composable
internal fun CertificateTrustDialog(pending: PendingCertificateTrust, saving: Boolean, error: String, onCancel: () -> Unit, onTrust: () -> Unit) {
    val context = LocalContext.current
    val c = SDeckTheme.colors
    var independentlyChecked by remember(pending) { mutableStateOf(false) }
    SDeckDialog(
        onDismissRequest = { if (!saving) onCancel() },
        title = if (pending.changed) context.getString(R.string.certificate_changed) else context.getString(R.string.certificate_confirm),
        icon = { Icon(if (pending.changed) Icons.Default.WarningAmber else Icons.Default.VerifiedUser, null, tint = if (pending.changed) c.danger else c.accentPrimary) },
        confirmText = if (saving) context.getString(R.string.saving) else if (pending.changed) context.getString(R.string.fingerprint_replace) else context.getString(R.string.fingerprint_save),
        confirmEnabled = independentlyChecked && !saving,
        onConfirm = onTrust,
        dismissText = context.getString(R.string.cancel_connection),
        onDismiss = onCancel,
        properties = DialogProperties(dismissOnBackPress = !saving, dismissOnClickOutside = !saving)
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(SDeckSpace.s12)) {
            ProductNotice(if (pending.changed) context.getString(R.string.certificate_changed_warning) else context.getString(R.string.certificate_first_warning), error = pending.changed)
            Spacer(Modifier.height(SDeckSpace.s8))
            Text(context.getString(R.string.certificate_address, pending.endpoint.host, pending.endpoint.port), style = SDeckType.body.copy(color = c.textPrimary))
            Text(context.getString(R.string.certificate_server, pending.endpoint.effectiveServerName), style = SDeckType.body.copy(color = c.textPrimary))
            Text(context.getString(R.string.certificate_subject, pending.challenge.subject.take(512)), style = SDeckType.meta.copy(color = c.textSecondary))
            Text(context.getString(R.string.certificate_issuer, pending.challenge.issuer.take(512)), style = SDeckType.meta.copy(color = c.textSecondary))
            pending.previousFingerprint?.let { old ->
                Spacer(Modifier.height(SDeckSpace.s8))
                Text(context.getString(R.string.fingerprint_previous), style = SDeckType.labelSmall.copy(color = c.textSecondary))
                Text(old, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, style = SDeckType.meta.copy(color = c.textPrimary))
            }
            Spacer(Modifier.height(SDeckSpace.s8))
            Text(context.getString(R.string.fingerprint_new), style = SDeckType.labelSmall.copy(color = c.textSecondary))
            Text(pending.challenge.fingerprint, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, style = SDeckType.meta.copy(color = c.textPrimary))
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(value = independentlyChecked, enabled = !saving, role = Role.Checkbox, onValueChange = { independentlyChecked = it }), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(independentlyChecked, onCheckedChange = null, enabled = !saving)
                Spacer(Modifier.width(SDeckSpace.s12))
                Text(context.getString(R.string.fingerprint_verified), style = SDeckType.meta.copy(color = c.textPrimary))
            }
            Text(context.getString(R.string.fingerprint_scope), style = SDeckType.meta.copy(color = c.textSecondary))
            if (error.isNotEmpty()) Text(error, style = SDeckType.meta.copy(color = c.danger))
        }
    }
}
