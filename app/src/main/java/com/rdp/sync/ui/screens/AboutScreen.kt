package com.rdp.sync.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rdp.sync.BuildConfig
import com.rdp.sync.R
import com.rdp.sync.ui.designsystem.components.SDeckDialog
import com.rdp.sync.ui.designsystem.components.SDeckIconButton
import com.rdp.sync.ui.designsystem.theme.SDeckTheme
import com.rdp.sync.ui.designsystem.tokens.SDeckShape
import com.rdp.sync.ui.designsystem.tokens.SDeckSpace
import com.rdp.sync.ui.designsystem.tokens.SDeckType

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val c = SDeckTheme.colors
    
    var showLicense by remember { mutableStateOf(false) }
    var showPrivacy by remember { mutableStateOf(false) }
    var showThirdParty by remember { mutableStateOf(false) }
    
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
                    stringResource(R.string.settings_about),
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
                        top = SDeckSpace.s24,
                        end = safe.calculateEndPadding(dir) + SDeckSpace.s16,
                        bottom = safe.calculateBottomPadding() + SDeckSpace.s16
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(SDeckSpace.s16)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(SDeckSpace.s8)
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = SDeckType.heading.copy(color = c.textPrimary)
                    )
                    Text(
                        text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                        style = SDeckType.secondary.copy(color = c.textSecondary)
                    )
                    Text(
                        text = stringResource(R.string.about_package, BuildConfig.APPLICATION_ID),
                        style = SDeckType.meta.copy(color = c.textTertiary, fontFamily = SDeckType.mono)
                    )
                    Spacer(Modifier.height(SDeckSpace.s8))
                    Text(
                        text = stringResource(R.string.about_copyright),
                        style = SDeckType.meta.copy(color = c.textSecondary)
                    )
                }
                
                Spacer(Modifier.height(SDeckSpace.s16))
                
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(SDeckShape.card)
                        .background(c.surface)
                        .border(SDeckShape.hairline, c.border, SDeckShape.card)
                ) {
                    Column(Modifier.padding(SDeckSpace.s16)) {
                        LegalNoticeRow(
                            title = stringResource(R.string.about_license_title),
                            onClick = { showLicense = true }
                        )
                        Spacer(Modifier.height(SDeckSpace.s12))
                        LegalNoticeRow(
                            title = stringResource(R.string.about_privacy_title),
                            onClick = { showPrivacy = true }
                        )
                        Spacer(Modifier.height(SDeckSpace.s12))
                        LegalNoticeRow(
                            title = stringResource(R.string.about_third_party_title),
                            onClick = { showThirdParty = true }
                        )
                    }
                }
                
                Spacer(Modifier.height(SDeckSpace.s16))
            }
        }
    }
    
    if (showLicense) {
        SDeckDialog(
            onDismissRequest = { showLicense = false },
            title = stringResource(R.string.about_license_title),
            confirmText = stringResource(R.string.close),
            onConfirm = { showLicense = false }
        ) {
            Text(
                text = stringResource(R.string.about_license_content),
                style = SDeckType.meta.copy(color = SDeckTheme.colors.textPrimary),
                modifier = Modifier.verticalScroll(rememberScrollState())
            )
        }
    }
    
    if (showPrivacy) {
        SDeckDialog(
            onDismissRequest = { showPrivacy = false },
            title = stringResource(R.string.about_privacy_title),
            confirmText = stringResource(R.string.close),
            onConfirm = { showPrivacy = false }
        ) {
            Text(
                text = stringResource(R.string.about_privacy_content),
                style = SDeckType.meta.copy(color = SDeckTheme.colors.textPrimary),
                modifier = Modifier.verticalScroll(rememberScrollState())
            )
        }
    }
    
    if (showThirdParty) {
        SDeckDialog(
            onDismissRequest = { showThirdParty = false },
            title = stringResource(R.string.about_third_party_title),
            confirmText = stringResource(R.string.close),
            onConfirm = { showThirdParty = false }
        ) {
            Text(
                text = stringResource(R.string.about_third_party_content),
                style = SDeckType.meta.copy(color = SDeckTheme.colors.textPrimary),
                modifier = Modifier.verticalScroll(rememberScrollState())
            )
        }
    }
}

@Composable
private fun LegalNoticeRow(title: String, onClick: () -> Unit) {
    val c = SDeckTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(vertical = SDeckSpace.s8),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = SDeckType.body.copy(color = c.accentPrimary),
            modifier = Modifier.weight(1f)
        )
    }
}
