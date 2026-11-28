package com.rdp.sync.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import com.rdp.sync.R
import com.rdp.sync.data.Device
import com.rdp.sync.ui.components.*
import com.rdp.sync.ui.designsystem.components.*
import com.rdp.sync.ui.designsystem.theme.SDeckTheme
import com.rdp.sync.ui.designsystem.tokens.SDeckShape
import com.rdp.sync.ui.designsystem.tokens.SDeckSpace
import com.rdp.sync.ui.designsystem.tokens.SDeckType

private val ResolutionOptions = listOf(
    "1920×1080" to (1920 to 1080),
    "1280×720" to (1280 to 720),
    "1024×768" to (1024 to 768),
)

@Composable
fun DeviceEditScreen(
    device: Device?,
    onSave: (Device) -> Unit,
    onCancel: () -> Unit,
    errorMessage: String? = null,
    isSaving: Boolean = false
) {
    val context = LocalContext.current
    var name by rememberSaveable(device?.id) { mutableStateOf(device?.name.orEmpty()) }
    var host by rememberSaveable(device?.id) { mutableStateOf(device?.host.orEmpty()) }
    var portText by rememberSaveable(device?.id) { mutableStateOf((device?.port ?: 3389).toString()) }
    var username by rememberSaveable(device?.id) { mutableStateOf(device?.username.orEmpty()) }
    var password by remember(device?.id) { mutableStateOf(device?.password.orEmpty()) }
    var domain by rememberSaveable(device?.id) { mutableStateOf(device?.domain.orEmpty()) }
    var rdpServerName by rememberSaveable(device?.id) { mutableStateOf(device?.rdpServerName.orEmpty()) }
    var showPassword by remember { mutableStateOf(false) }
    var attemptedSave by remember { mutableStateOf(false) }

    val currentRes = "${device?.width ?: 1920}×${device?.height ?: 1080}"
    val selectedIndex = ResolutionOptions.indexOfFirst { it.first == currentRes }.coerceAtLeast(0)
    var resolutionIndex by remember { mutableIntStateOf(selectedIndex) }
    
    var clipboardSync by rememberSaveable(device?.id) { mutableStateOf(device?.clipboardSync ?: true) }
    var remoteAudio by rememberSaveable(device?.id) { mutableStateOf(device?.remoteAudio ?: true) }
    var adminMode by rememberSaveable(device?.id) { mutableStateOf(device?.adminMode ?: false) }

    val port = portText.toIntOrNull()
    val validPort = port != null && port in 1..65535
    val validRequired = name.isNotBlank() && host.isNotBlank()
    val canSave = !isSaving && (device?.credentialUnavailable != true || password.isNotEmpty())

    fun save() {
        attemptedSave = true
        if (!canSave || !validPort || !validRequired) return
        val (w, h) = ResolutionOptions[resolutionIndex].second
        onSave(
            Device(
                id = device?.id ?: 0,
                name = name,
                host = host,
                port = requireNotNull(port),
                username = username,
                password = password,
                domain = domain,
                rdpServerName = rdpServerName,
                width = w,
                height = h,
                clipboardSync = clipboardSync,
                remoteAudio = remoteAudio,
                adminMode = adminMode
            )
        )
    }

    BackHandler(enabled = isSaving) {}

    Box(Modifier.fillMaxSize().background(SDeckTheme.colors.canvas)) {
        val safe = WindowInsets.safeDrawing.asPaddingValues()
        val dir = LocalLayoutDirection.current

        Column(Modifier.fillMaxSize()) {
            GlassEditHeader(
                title = stringResource(if (device == null) R.string.add_device else R.string.edit_device),
                onBack = onCancel,
                canGoBack = !isSaving
            )

            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = safe.calculateStartPadding(dir) + SDeckSpace.s16,
                        top = safe.calculateTopPadding() + SDeckSpace.s12,
                        end = safe.calculateEndPadding(dir) + SDeckSpace.s16,
                        bottom = safe.calculateBottomPadding() + SDeckSpace.s16,
                    ),
                verticalArrangement = Arrangement.spacedBy(SDeckSpace.s16)
            ) {
                if (!errorMessage.isNullOrBlank()) {
                    ProductNotice(UiMessages.text(context, errorMessage), error = true)
                }
                if (device?.credentialUnavailable == true) {
                    ProductNotice(
                        stringResource(
                            if (device.passwordFormat == 2) R.string.credential_missing_help
                            else R.string.credential_locked_help
                        ),
                        error = true
                    )
                }

                Box(Modifier.clip(SDeckShape.card).background(SDeckTheme.colors.surface).border(SDeckShape.hairline, SDeckTheme.colors.border, SDeckShape.card)) {
                    Column(
                        Modifier.padding(SDeckSpace.s16),
                        verticalArrangement = Arrangement.spacedBy(SDeckSpace.s16)
                    ) {
                        SectionHeader(stringResource(R.string.connection_info))
                        SDeckTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = stringResource(R.string.connection_name),
                            singleLine = true,
                            enabled = !isSaving,
                            errorText = if (attemptedSave && name.isBlank()) stringResource(R.string.validation_required) else null
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(SDeckSpace.s8)
                        ) {
                            SDeckTextField(
                                value = host,
                                onValueChange = { host = it },
                                label = stringResource(R.string.host),
                                mono = true,
                                singleLine = true,
                                enabled = !isSaving,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                                errorText = if (attemptedSave && host.isBlank()) stringResource(R.string.validation_required) else null,
                                modifier = Modifier.weight(0.7f)
                            )
                            SDeckTextField(
                                value = portText,
                                onValueChange = { portText = it },
                                label = stringResource(R.string.port),
                                mono = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                enabled = !isSaving,
                                errorText = if (attemptedSave && !validPort) stringResource(R.string.validation_port) else null,
                                modifier = Modifier.weight(0.3f)
                            )
                        }
                    }
                }

                Box(Modifier.clip(SDeckShape.card).background(SDeckTheme.colors.surface).border(SDeckShape.hairline, SDeckTheme.colors.border, SDeckShape.card)) {
                    Column(
                        Modifier.padding(SDeckSpace.s16),
                        verticalArrangement = Arrangement.spacedBy(SDeckSpace.s16)
                    ) {
                        SectionHeader(stringResource(R.string.credentials_section))
                        SDeckTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = stringResource(R.string.username),
                            mono = true,
                            singleLine = true,
                            enabled = !isSaving
                        )
                        SDeckTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = stringResource(R.string.password),
                            singleLine = true,
                            enabled = !isSaving,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            trailing = {
                                SDeckIconButton(
                                    icon = rememberVectorPainter(if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility),
                                    contentDescription = stringResource(
                                        if (showPassword) R.string.hide_password else R.string.show_password
                                    ),
                                    onClick = { showPassword = !showPassword }
                                )
                            }
                        )
                        Text(
                            stringResource(R.string.credentials_help),
                            style = SDeckType.secondary.copy(color = SDeckTheme.colors.textSecondary)
                        )
                    }
                }

                Box(Modifier.clip(SDeckShape.card).background(SDeckTheme.colors.surface).border(SDeckShape.hairline, SDeckTheme.colors.border, SDeckShape.card)) {
                    Column(
                        Modifier.padding(SDeckSpace.s16),
                        verticalArrangement = Arrangement.spacedBy(SDeckSpace.s16)
                    ) {
                        SectionHeader(stringResource(R.string.display_section))
                        Text(
                            stringResource(R.string.resolution),
                            style = SDeckType.secondary.copy(color = SDeckTheme.colors.textSecondary)
                        )
                        SegmentedControl(
                            options = ResolutionOptions.map { it.first },
                            selectedOption = ResolutionOptions[resolutionIndex].first,
                            onOptionSelected = { selected -> 
                                resolutionIndex = ResolutionOptions.indexOfFirst { it.first == selected }
                            }
                        )
                    }
                }

                Box(Modifier.clip(SDeckShape.card).background(SDeckTheme.colors.surface).border(SDeckShape.hairline, SDeckTheme.colors.border, SDeckShape.card)) {
                    Column(
                        Modifier.padding(SDeckSpace.s16),
                        verticalArrangement = Arrangement.spacedBy(SDeckSpace.s16)
                    ) {
                        SectionHeader(stringResource(R.string.advanced_section))
                        SDeckTextField(
                            value = domain,
                            onValueChange = { domain = it },
                            label = stringResource(R.string.domain),
                            mono = true,
                            singleLine = true,
                            enabled = !isSaving
                        )
                        SDeckTextField(
                            value = rdpServerName,
                            onValueChange = { rdpServerName = it },
                            label = stringResource(R.string.server_name),
                            placeholder = stringResource(R.string.server_name_hint),
                            mono = true,
                            singleLine = true,
                            enabled = !isSaving
                        )
                        Text(
                            stringResource(R.string.server_name_help),
                            style = SDeckType.secondary.copy(color = SDeckTheme.colors.textSecondary)
                        )
                    }
                }

                SessionOptionsGroup(
                    clipboardSync = clipboardSync,
                    onClipboardSyncChange = { clipboardSync = it },
                    remoteAudio = remoteAudio,
                    onRemoteAudioChange = { remoteAudio = it },
                    adminMode = adminMode,
                    onAdminModeChange = { adminMode = it },
                    enabled = !isSaving
                )

                SDeckButton(
                    text = stringResource(if (isSaving) R.string.saving else R.string.save_connection),
                    onClick = ::save,
                    enabled = canSave,
                    variant = SDeckButtonVariant.Default,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(SDeckSpace.s16))
            }
        }
    }
}

@Composable
private fun GlassEditHeader(title: String, onBack: () -> Unit, canGoBack: Boolean) {
    val c = SDeckTheme.colors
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
            onClick = onBack,
            enabled = canGoBack
        )
        Text(
            title,
            style = SDeckType.heading.copy(color = c.textPrimary),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SessionOptionsGroup(
    clipboardSync: Boolean,
    onClipboardSyncChange: (Boolean) -> Unit,
    remoteAudio: Boolean,
    onRemoteAudioChange: (Boolean) -> Unit,
    adminMode: Boolean,
    onAdminModeChange: (Boolean) -> Unit,
    enabled: Boolean
) {
    Box(Modifier.clip(SDeckShape.card).background(SDeckTheme.colors.surface).border(SDeckShape.hairline, SDeckTheme.colors.border, SDeckShape.card)) {
        Column(
            Modifier.padding(SDeckSpace.s16),
            verticalArrangement = Arrangement.spacedBy(SDeckSpace.s12)
        ) {
            SectionHeader(stringResource(R.string.session_options_title))
            SDeckToggleRow(
                label = stringResource(R.string.session_option_clipboard),
                checked = clipboardSync,
                onCheckedChange = onClipboardSyncChange,
                enabled = enabled
            )
            SDeckToggleRow(
                label = stringResource(R.string.session_option_audio),
                checked = remoteAudio,
                onCheckedChange = onRemoteAudioChange,
                enabled = enabled
            )
            SDeckToggleRow(
                label = stringResource(R.string.session_option_admin),
                checked = adminMode,
                onCheckedChange = onAdminModeChange,
                enabled = enabled
            )
        }
    }
}
