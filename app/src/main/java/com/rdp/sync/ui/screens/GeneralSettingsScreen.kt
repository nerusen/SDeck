package com.rdp.sync.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rdp.sync.R
import com.rdp.sync.data.AppSettingsStore
import com.rdp.sync.data.AppThemeMode
import com.rdp.sync.ui.designsystem.components.SectionHeader
import com.rdp.sync.ui.designsystem.components.SDeckIconButton
import com.rdp.sync.ui.designsystem.components.SDeckToggleRow
import com.rdp.sync.ui.designsystem.components.SDeckButton
import com.rdp.sync.ui.designsystem.components.SDeckButtonVariant
import com.rdp.sync.ui.designsystem.theme.SDeckTheme
import com.rdp.sync.ui.designsystem.tokens.SDeckShape
import com.rdp.sync.ui.designsystem.tokens.SDeckSpace
import com.rdp.sync.ui.designsystem.tokens.SDeckType
import kotlinx.coroutines.launch
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.Intent

@Composable
fun GeneralSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val store = remember { AppSettingsStore(context) }
    val settings by store.settings.collectAsState(initial = com.rdp.sync.data.AppSettings())
    val scope = rememberCoroutineScope()
    val c = SDeckTheme.colors
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            try {
                context.contentResolver.takePersistableUriPermission(uri, flags)
            } catch (_: Exception) {}
            val segments = uri.pathSegments
            val encoded = segments.lastOrNull().orEmpty()
            val nativePath = when {
                encoded.startsWith("primary:", ignoreCase = true) ->
                    "/storage/emulated/0/" + encoded.substringAfter("primary:")
                encoded.isNotBlank() ->
                    "/storage/emulated/0/" + encoded.substringAfter(":", encoded)
                else -> context.getExternalFilesDir("SDeckTransfer")?.absolutePath.orEmpty()
            }
            scope.launch { store.updateCustomTransferFolder(uri.toString(), nativePath) }
        }
    }
    
    Box(
        Modifier
            .fillMaxSize()
            .background(c.canvas)
    ) {
        val safe = WindowInsets.safeDrawing.asPaddingValues()
        val dir = LocalLayoutDirection.current
        
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(c.surface)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .padding(horizontal = SDeckSpace.s8, vertical = SDeckSpace.s8),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SDeckSpace.s8)
            ) {
                SDeckIconButton(
                    icon = rememberVectorPainter(Icons.AutoMirrored.Filled.ArrowBack),
                    contentDescription = stringResource(R.string.back),
                    onClick = onBack
                )
                Text(
                    stringResource(R.string.settings_general),
                    style = SDeckType.heading.copy(color = c.textPrimary),
                    modifier = Modifier.weight(1f)
                )
            }
            
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = safe.calculateStartPadding(dir) + SDeckSpace.s16,
                        top = SDeckSpace.s12,
                        end = safe.calculateEndPadding(dir) + SDeckSpace.s16,
                        bottom = safe.calculateBottomPadding() + SDeckSpace.s16
                    ),
                verticalArrangement = Arrangement.spacedBy(SDeckSpace.s16)
            ) {
                Box(
                    Modifier
                        .clip(SDeckShape.card)
                        .background(c.surface)
                        .border(SDeckShape.hairline, c.border, SDeckShape.card)
                ) {
                    Column(
                        Modifier.padding(SDeckSpace.s16),
                        verticalArrangement = Arrangement.spacedBy(SDeckSpace.s12)
                    ) {
                        SectionHeader(stringResource(R.string.touch_actions))
                        Text(
                            stringResource(R.string.two_finger_tap_action),
                            style = SDeckType.body.copy(color = c.textPrimary)
                        )
                        Text(stringResource(R.string.keyboard_viewport_behavior), style = SDeckType.body.copy(color = c.textPrimary))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Box(
                                Modifier.weight(1f).clip(SDeckShape.card)
                                    .border(
                                        width = if (settings.keyboardViewportMode == "RESIZE") 2.dp else SDeckShape.hairline,
                                        color = if (settings.keyboardViewportMode == "RESIZE") c.accentPrimary else c.border,
                                        shape = SDeckShape.card
                                    )
                                    .clickable { scope.launch { store.updateKeyboardViewportMode("RESIZE") } }
                                    .padding(SDeckSpace.s12)
                            ) { Text(stringResource(R.string.keyboard_resize), style = SDeckType.secondary.copy(color = c.textPrimary)) }
                            Box(
                                Modifier.weight(1f).clip(SDeckShape.card)
                                    .border(
                                        width = if (settings.keyboardViewportMode == "FIXED_SCROLLABLE") 2.dp else SDeckShape.hairline,
                                        color = if (settings.keyboardViewportMode == "FIXED_SCROLLABLE") c.accentPrimary else c.border,
                                        shape = SDeckShape.card
                                    )
                                    .clickable { scope.launch { store.updateKeyboardViewportMode("FIXED_SCROLLABLE") } }
                                    .padding(SDeckSpace.s12)
                            ) { Text(stringResource(R.string.keyboard_fixed_scrollable), style = SDeckType.secondary.copy(color = c.textPrimary)) }
                        }

                        Text(stringResource(R.string.two_finger_scroll_sensitivity), style = SDeckType.body.copy(color = c.textPrimary))
                        Slider(
                            value = settings.twoFingerScrollSensitivity,
                            onValueChange = { scope.launch { store.updateTwoFingerScrollSensitivity(it) } },
                            valueRange = 0.5f..4.0f,
                            steps = 0
                        )

                        Text(stringResource(R.string.right_click_trigger), style = SDeckType.body.copy(color = c.textPrimary))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Box(
                                Modifier.weight(1f).clip(SDeckShape.card)
                                    .border(width = if (settings.rightClickTriggerMode == "ON_HOLD") 2.dp else SDeckShape.hairline, color = if (settings.rightClickTriggerMode == "ON_HOLD") c.accentPrimary else c.border, shape = SDeckShape.card)
                                    .clickable { scope.launch { store.updateRightClickTriggerMode("ON_HOLD") } }
                                    .padding(SDeckSpace.s12)
                            ) { Text(stringResource(R.string.right_click_on_hold), style = SDeckType.secondary.copy(color = c.textPrimary)) }
                            Box(
                                Modifier.weight(1f).clip(SDeckShape.card)
                                    .border(width = if (settings.rightClickTriggerMode == "ON_RELEASE") 2.dp else SDeckShape.hairline, color = if (settings.rightClickTriggerMode == "ON_RELEASE") c.accentPrimary else c.border, shape = SDeckShape.card)
                                    .clickable { scope.launch { store.updateRightClickTriggerMode("ON_RELEASE") } }
                                    .padding(SDeckSpace.s12)
                            ) { Text(stringResource(R.string.right_click_on_release), style = SDeckType.secondary.copy(color = c.textPrimary)) }
                        }
                        Text(stringResource(R.string.right_click_hold_delay, settings.rightClickHoldDelayMs), style = SDeckType.secondary.copy(color = c.textSecondary))
                        Slider(
                            value = settings.rightClickHoldDelayMs.toFloat(),
                            onValueChange = { scope.launch { store.updateRightClickHoldDelayMs((it / 50f).toInt() * 50) } },
                            valueRange = 250f..1000f,
                            steps = 14
                        )
                        SDeckToggleRow(label = stringResource(R.string.lock_viewport_zoom), checked = settings.lockViewportZoom, onCheckedChange = { scope.launch { store.updateLockViewportZoom(it) } })

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Box(
                                Modifier.weight(1f).clip(SDeckShape.card)
                                    .border(
                                        width = if (settings.twoFingerTapAction == "RIGHT_CLICK") 2.dp else SDeckShape.hairline,
                                        color = if (settings.twoFingerTapAction == "RIGHT_CLICK") c.accentPrimary else c.border,
                                        shape = SDeckShape.card
                                    )
                                    .clickable { scope.launch { store.updateTwoFingerTapAction("RIGHT_CLICK") } }
                                    .padding(SDeckSpace.s12)
                            ) { Text(stringResource(R.string.two_finger_right_click), style = SDeckType.secondary.copy(color = c.textPrimary)) }
                            Box(
                                Modifier.weight(1f).clip(SDeckShape.card)
                                    .border(
                                        width = if (settings.twoFingerTapAction == "KEYBOARD") 2.dp else SDeckShape.hairline,
                                        color = if (settings.twoFingerTapAction == "KEYBOARD") c.accentPrimary else c.border,
                                        shape = SDeckShape.card
                                    )
                                    .clickable { scope.launch { store.updateTwoFingerTapAction("KEYBOARD") } }
                                    .padding(SDeckSpace.s12)
                            ) { Text(stringResource(R.string.two_finger_keyboard), style = SDeckType.secondary.copy(color = c.textPrimary)) }
                        }

                        SectionHeader(stringResource(R.string.custom_transfer_folder))
                        Text(
                            settings.customTransferFolderPath.ifBlank {
                                context.getExternalFilesDir("SDeckTransfer")?.absolutePath.orEmpty()
                            },
                            style = SDeckType.secondary.copy(color = c.textSecondary)
                        )
                        SDeckButton(
                            text = stringResource(R.string.change_folder),
                            variant = com.rdp.sync.ui.designsystem.components.SDeckButtonVariant.Default,
                            onClick = { folderPicker.launch(null) }
                        )
                    }
                }

                Box(
                    Modifier
                        .clip(SDeckShape.card)
                        .background(c.surface)
                        .border(SDeckShape.hairline, c.border, SDeckShape.card)
                ) {
                    Column(
                        Modifier.padding(SDeckSpace.s16),
                        verticalArrangement = Arrangement.spacedBy(SDeckSpace.s4)
                    ) {
                        SectionHeader(stringResource(R.string.settings_session_network))
                        
                        SDeckToggleRow(
                            label = stringResource(R.string.settings_allow_display_auto_lock),
                            checked = settings.allowDisplayAutoLock,
                            onCheckedChange = { scope.launch { store.updateAllowDisplayAutoLock(it) } }
                        )
                        
                        SDeckToggleRow(
                            label = stringResource(R.string.settings_use_udp_transport),
                            checked = settings.useUdpTransport,
                            onCheckedChange = { scope.launch { store.updateUseUdpTransport(it) } }
                        )
                        
                        SDeckToggleRow(
                            label = stringResource(R.string.settings_use_scancode_input),
                            checked = settings.useScancodeInput,
                            onCheckedChange = { scope.launch { store.updateUseScancodeInput(it) } }
                        )
                        
                        SDeckToggleRow(
                            label = stringResource(R.string.settings_use_teams_optimizations),
                            checked = settings.useTeamsOptimizations,
                            onCheckedChange = { scope.launch { store.updateUseTeamsOptimizations(it) } }
                        )
                        
                        SDeckToggleRow(
                            label = stringResource(R.string.settings_use_enhanced_touchpad),
                            checked = settings.useEnhancedTouchpadHandling,
                            onCheckedChange = { scope.launch { store.updateUseEnhancedTouchpadHandling(it) } }
                        )
                    }
                }
                
                Box(
                    Modifier
                        .clip(SDeckShape.card)
                        .background(c.surface)
                        .border(SDeckShape.hairline, c.border, SDeckShape.card)
                ) {
                    Column(
                        Modifier.padding(SDeckSpace.s16),
                        verticalArrangement = Arrangement.spacedBy(SDeckSpace.s12)
                    ) {
                        SectionHeader(stringResource(R.string.settings_theme))
                        
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ThemeSkeletonCard(
                                label = stringResource(R.string.theme_light),
                                mode = AppThemeMode.LIGHT,
                                selected = settings.themeMode == AppThemeMode.LIGHT,
                                onClick = { scope.launch { store.updateThemeMode(AppThemeMode.LIGHT) } },
                                modifier = Modifier.weight(1f)
                            )
                            
                            ThemeSkeletonCard(
                                label = stringResource(R.string.theme_dark),
                                mode = AppThemeMode.DARK,
                                selected = settings.themeMode == AppThemeMode.DARK,
                                onClick = { scope.launch { store.updateThemeMode(AppThemeMode.DARK) } },
                                modifier = Modifier.weight(1f)
                            )
                            
                            ThemeSkeletonCard(
                                label = stringResource(R.string.theme_system),
                                mode = AppThemeMode.SYSTEM,
                                selected = settings.themeMode == AppThemeMode.SYSTEM,
                                onClick = { scope.launch { store.updateThemeMode(AppThemeMode.SYSTEM) } },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                
                Spacer(Modifier.height(SDeckSpace.s16))
            }
        }
    }
}

@Composable
private fun ThemeSkeletonCard(
    label: String,
    mode: AppThemeMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = SDeckTheme.colors
    
    Column(
        modifier
            .clip(SDeckShape.card)
            .border(
                width = if (selected) 2.dp else SDeckShape.hairline,
                color = if (selected) c.accentPrimary else c.border,
                shape = SDeckShape.card
            )
            .clickable(onClick = onClick)
            .padding(SDeckSpace.s12),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SDeckSpace.s8)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.5f)
                .clip(SDeckShape.card)
        ) {
            Canvas(Modifier.fillMaxSize()) {
                when (mode) {
                    AppThemeMode.LIGHT -> {
                        drawRect(Color(0xFFF5F5F7))
                        val cardY = size.height * 0.15f
                        val cardHeight = size.height * 0.3f
                        drawRoundRect(
                            color = Color(0xFFFFFFFF),
                            topLeft = Offset(size.width * 0.1f, cardY),
                            size = Size(size.width * 0.8f, cardHeight),
                            cornerRadius = CornerRadius(4.dp.toPx())
                        )
                        drawRoundRect(
                            color = Color(0xFFFFFFFF),
                            topLeft = Offset(size.width * 0.1f, cardY + cardHeight + size.height * 0.05f),
                            size = Size(size.width * 0.8f, cardHeight),
                            cornerRadius = CornerRadius(4.dp.toPx())
                        )
                        val buttonY = size.height * 0.85f
                        drawRoundRect(
                            color = Color(0xFF18181B),
                            topLeft = Offset(size.width * 0.3f, buttonY),
                            size = Size(size.width * 0.4f, size.height * 0.08f),
                            cornerRadius = CornerRadius(12.dp.toPx())
                        )
                    }
                    AppThemeMode.DARK -> {
                        drawRect(Color(0xFF000000))
                        val cardY = size.height * 0.15f
                        val cardHeight = size.height * 0.3f
                        drawRoundRect(
                            color = Color(0xFF121214),
                            topLeft = Offset(size.width * 0.1f, cardY),
                            size = Size(size.width * 0.8f, cardHeight),
                            cornerRadius = CornerRadius(4.dp.toPx())
                        )
                        drawRoundRect(
                            color = Color(0xFF121214),
                            topLeft = Offset(size.width * 0.1f, cardY + cardHeight + size.height * 0.05f),
                            size = Size(size.width * 0.8f, cardHeight),
                            cornerRadius = CornerRadius(4.dp.toPx())
                        )
                        val buttonY = size.height * 0.85f
                        drawRoundRect(
                            color = Color(0xFFF4F4F5),
                            topLeft = Offset(size.width * 0.3f, buttonY),
                            size = Size(size.width * 0.4f, size.height * 0.08f),
                            cornerRadius = CornerRadius(12.dp.toPx())
                        )
                    }
                    AppThemeMode.SYSTEM -> {
                        drawRect(Color(0xFFF5F5F7), size = Size(size.width / 2f, size.height))
                        drawRect(
                            Color(0xFF000000),
                            topLeft = Offset(size.width / 2f, 0f),
                            size = Size(size.width / 2f, size.height)
                        )
                        val cardY = size.height * 0.15f
                        val cardHeight = size.height * 0.3f
                        drawRoundRect(
                            color = Color(0xFFFFFFFF),
                            topLeft = Offset(size.width * 0.05f, cardY),
                            size = Size(size.width * 0.4f, cardHeight),
                            cornerRadius = CornerRadius(4.dp.toPx())
                        )
                        drawRoundRect(
                            color = Color(0xFF121214),
                            topLeft = Offset(size.width * 0.55f, cardY),
                            size = Size(size.width * 0.4f, cardHeight),
                            cornerRadius = CornerRadius(4.dp.toPx())
                        )
                        val buttonY = size.height * 0.75f
                        drawRoundRect(
                            color = Color(0xFF18181B),
                            topLeft = Offset(size.width * 0.15f, buttonY),
                            size = Size(size.width * 0.2f, size.height * 0.08f),
                            cornerRadius = CornerRadius(8.dp.toPx())
                        )
                        drawRoundRect(
                            color = Color(0xFFF4F4F5),
                            topLeft = Offset(size.width * 0.65f, buttonY),
                            size = Size(size.width * 0.2f, size.height * 0.08f),
                            cornerRadius = CornerRadius(8.dp.toPx())
                        )
                    }
                }
            }
        }
        
        Text(
            text = label,
            style = SDeckType.secondary.copy(color = if (selected) c.textPrimary else c.textSecondary)
        )
        
        if (selected) {
            Box(
                Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(c.accentPrimary)
            )
        } else {
            Spacer(Modifier.height(8.dp))
        }
    }
}
