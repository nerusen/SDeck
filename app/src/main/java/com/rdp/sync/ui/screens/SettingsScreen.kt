package com.rdp.sync.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rdp.sync.R
import com.rdp.sync.ui.designsystem.components.SDeckIconButton
import com.rdp.sync.ui.designsystem.theme.SDeckTheme
import com.rdp.sync.ui.designsystem.tokens.SDeckShape
import com.rdp.sync.ui.designsystem.tokens.SDeckSpace
import com.rdp.sync.ui.designsystem.tokens.SDeckType
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.rdp.sync.ui.designsystem.components.SDeckButton
import com.rdp.sync.ui.designsystem.components.SDeckButtonVariant

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onNavigateToGeneral: () -> Unit,
    onNavigateToGestureGuide: () -> Unit,
    onNavigateToKeyboardDock: () -> Unit,
    onNavigateToDisplay: () -> Unit,
    onNavigateToGateway: () -> Unit,
    onNavigateToCredentials: () -> Unit,
    onNavigateToTroubleshooting: () -> Unit,
    onNavigateToAbout: () -> Unit
) {
    val c = SDeckTheme.colors
    val context = LocalContext.current
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    val batteryExemptionRequired = remember(context) {
        mutableStateOf(!powerManager.isIgnoringBatteryOptimizations(context.packageName))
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
                    stringResource(R.string.settings),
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
                verticalArrangement = Arrangement.spacedBy(SDeckSpace.s12)
            ) {
                if (batteryExemptionRequired.value) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(SDeckShape.card)
                            .background(c.surface)
                            .border(SDeckShape.hairline, c.border, SDeckShape.card)
                            .padding(SDeckSpace.s16),
                        verticalArrangement = Arrangement.spacedBy(SDeckSpace.s8)
                    ) {
                        Text(
                            "保持后台会话",
                            style = SDeckType.body.copy(color = c.textPrimary)
                        )
                        Text(
                            "允许 SDeck 在后台运行远程桌面，避免 HyperOS/Android 系统冻结网络连接。",
                            style = SDeckType.secondary.copy(color = c.textSecondary)
                        )
                        SDeckButton(
                            text = "允许后台运行",
                            variant = SDeckButtonVariant.Default,
                            onClick = {
                                context.startActivity(
                                    Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    }
                                )
                            }
                        )
                    }
                }
                SettingsCategoryCard(
                    title = stringResource(R.string.settings_general),
                    subtitle = stringResource(R.string.settings_general_desc),
                    onClick = onNavigateToGeneral
                )

                SettingsCategoryCard(
                    title = stringResource(R.string.settings_gesture_guide),
                    subtitle = stringResource(R.string.settings_gesture_guide_desc),
                    onClick = onNavigateToGestureGuide
                )

                SettingsCategoryCard(
                    title = stringResource(R.string.settings_keyboard_dock),
                    subtitle = stringResource(R.string.settings_keyboard_dock_desc),
                    onClick = onNavigateToKeyboardDock
                )
                
                SettingsCategoryCard(
                    title = stringResource(R.string.settings_display),
                    subtitle = stringResource(R.string.settings_display_desc),
                    onClick = onNavigateToDisplay
                )
                
                SettingsCategoryCard(
                    title = stringResource(R.string.settings_gateway),
                    subtitle = stringResource(R.string.settings_gateway_desc),
                    onClick = onNavigateToGateway
                )
                
                SettingsCategoryCard(
                    title = stringResource(R.string.settings_credentials),
                    subtitle = stringResource(R.string.settings_credentials_desc),
                    onClick = onNavigateToCredentials
                )
                
                SettingsCategoryCard(
                    title = stringResource(R.string.settings_troubleshooting),
                    subtitle = stringResource(R.string.settings_troubleshooting_desc),
                    onClick = onNavigateToTroubleshooting
                )
                
                SettingsCategoryCard(
                    title = stringResource(R.string.settings_about),
                    subtitle = stringResource(R.string.settings_about_desc),
                    onClick = onNavigateToAbout
                )
                
                Spacer(Modifier.height(SDeckSpace.s16))
            }
        }
    }
}

@Composable
private fun SettingsCategoryCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val c = SDeckTheme.colors
    
    Box(
        Modifier
            .fillMaxWidth()
            .clip(SDeckShape.card)
            .background(c.surface)
            .border(SDeckShape.hairline, c.border, SDeckShape.card)
            .clickable(onClick = onClick)
            .padding(SDeckSpace.s16)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                Modifier.weight(1f).padding(end = SDeckSpace.s12),
                verticalArrangement = Arrangement.spacedBy(SDeckSpace.s4)
            ) {
                Text(
                    text = title,
                    style = SDeckType.body.copy(color = c.textPrimary)
                )
                Text(
                    text = subtitle,
                    style = SDeckType.secondary.copy(color = c.textSecondary)
                )
            }
            
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = c.textTertiary
            )
        }
    }
}
