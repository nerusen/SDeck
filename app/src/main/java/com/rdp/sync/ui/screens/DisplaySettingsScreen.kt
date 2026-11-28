package com.rdp.sync.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.rdp.sync.R
import com.rdp.sync.data.AppSettingsStore
import com.rdp.sync.data.ResolutionPreset
import com.rdp.sync.data.SessionOrientation
import com.rdp.sync.ui.designsystem.components.SDeckButton
import com.rdp.sync.ui.designsystem.components.SDeckButtonVariant
import com.rdp.sync.ui.designsystem.components.SDeckDialog
import com.rdp.sync.ui.designsystem.components.SDeckIconButton
import com.rdp.sync.ui.designsystem.components.SDeckTextField
import com.rdp.sync.ui.designsystem.components.SDeckToggleRow
import com.rdp.sync.ui.designsystem.components.SectionHeader
import com.rdp.sync.ui.designsystem.theme.SDeckTheme
import com.rdp.sync.ui.designsystem.tokens.SDeckShape
import com.rdp.sync.ui.designsystem.tokens.SDeckSpace
import com.rdp.sync.ui.designsystem.tokens.SDeckType
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun DisplaySettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val store = remember { AppSettingsStore(context) }
    val settings by store.settings.collectAsState(initial = com.rdp.sync.data.AppSettings())
    val scope = rememberCoroutineScope()
    val c = SDeckTheme.colors
    
    var showResolutionDialog by remember { mutableStateOf(false) }
    var editingPreset by remember { mutableStateOf<ResolutionPreset?>(null) }
    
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
                    stringResource(R.string.settings_display),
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
                        SectionHeader(stringResource(R.string.display_orientation_title))
                        
                        SessionOrientation.entries.forEach { orientation ->
                            val label = when (orientation) {
                                SessionOrientation.LANDSCAPE -> stringResource(R.string.orientation_landscape)
                                SessionOrientation.PORTRAIT -> stringResource(R.string.orientation_portrait)
                                SessionOrientation.AUTO -> stringResource(R.string.orientation_auto)
                            }
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .selectable(
                                        selected = settings.sessionOrientation == orientation,
                                        role = Role.RadioButton,
                                        onClick = { scope.launch { store.updateSessionOrientation(orientation) } }
                                    ),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = settings.sessionOrientation == orientation,
                                    onClick = null
                                )
                                Spacer(Modifier.width(SDeckSpace.s12))
                                Text(label, style = SDeckType.body.copy(color = c.textPrimary))
                            }
                        }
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
                        SectionHeader(stringResource(R.string.display_resolution_title))
                        
                        ResolutionModeCard(
                            label = stringResource(R.string.resolution_match_device),
                            selected = settings.defaultResolutionMode == "MATCH_DEVICE",
                            onClick = { scope.launch { store.updateDefaultResolutionMode("MATCH_DEVICE") } }
                        )
                        
                        ResolutionModeCard(
                            label = stringResource(R.string.resolution_1280_720),
                            selected = settings.defaultResolutionMode == "PRESET_1280x720",
                            onClick = { scope.launch { store.updateDefaultResolutionMode("PRESET_1280x720") } }
                        )
                        
                        ResolutionModeCard(
                            label = stringResource(R.string.resolution_1920_1080),
                            selected = settings.defaultResolutionMode == "PRESET_1920x1080",
                            onClick = { scope.launch { store.updateDefaultResolutionMode("PRESET_1920x1080") } }
                        )
                        
                        settings.customResolutionPresets.forEach { preset ->
                            CustomResolutionCard(
                                preset = preset,
                                selected = settings.defaultResolutionMode == preset.id,
                                onClick = { scope.launch { store.updateDefaultResolutionMode(preset.id) } },
                                onEdit = { editingPreset = preset; showResolutionDialog = true },
                                onDelete = {
                                    scope.launch {
                                        val updated = settings.customResolutionPresets.filter { it.id != preset.id }
                                        store.updateCustomResolutionPresets(updated)
                                        if (settings.defaultResolutionMode == preset.id) {
                                            store.updateDefaultResolutionMode("MATCH_DEVICE")
                                        }
                                    }
                                }
                            )
                        }
                        
                        SDeckButton(
                            text = stringResource(R.string.add_custom_resolution),
                            onClick = { editingPreset = null; showResolutionDialog = true },
                            variant = SDeckButtonVariant.OnAccent,
                            modifier = Modifier.fillMaxWidth()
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
                        SectionHeader(stringResource(R.string.display_hardware_title))
                        
                        SDeckToggleRow(
                            label = stringResource(R.string.display_hardware_accel),
                            checked = settings.useHardwareAcceleration,
                            onCheckedChange = { scope.launch { store.updateUseHardwareAcceleration(it) } }
                        )
                    }
                }
                
                Spacer(Modifier.height(SDeckSpace.s16))
            }
        }
    }
    
    if (showResolutionDialog) {
        ResolutionDialog(
            preset = editingPreset,
            onDismiss = { showResolutionDialog = false },
            onSave = { name, width, height, scaling ->
                scope.launch {
                    val id = editingPreset?.id ?: "custom_${UUID.randomUUID()}"
                    val newPreset = ResolutionPreset(id, name, width, height, scaling)
                    val updated = if (editingPreset != null) {
                        settings.customResolutionPresets.map { if (it.id == id) newPreset else it }
                    } else {
                        settings.customResolutionPresets + newPreset
                    }
                    store.updateCustomResolutionPresets(updated)
                    showResolutionDialog = false
                }
            }
        )
    }
}

@Composable
private fun ResolutionModeCard(label: String, selected: Boolean, onClick: () -> Unit) {
    val c = SDeckTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(SDeckSpace.s12))
        Text(label, style = SDeckType.body.copy(color = c.textPrimary))
    }
}

@Composable
private fun CustomResolutionCard(
    preset: ResolutionPreset,
    selected: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val c = SDeckTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(SDeckSpace.s12))
        Column(Modifier.weight(1f)) {
            Text("${preset.width} × ${preset.height}, ${preset.scalingPercent}% scaling", 
                style = SDeckType.body.copy(color = c.textPrimary))
            if (preset.name.isNotBlank()) {
                Text(preset.name, style = SDeckType.meta.copy(color = c.textSecondary))
            }
        }
        SDeckIconButton(
            icon = rememberVectorPainter(Icons.Default.Edit),
            contentDescription = stringResource(R.string.edit),
            onClick = onEdit
        )
        SDeckIconButton(
            icon = rememberVectorPainter(Icons.Default.Delete),
            contentDescription = stringResource(R.string.delete),
            onClick = onDelete
        )
    }
}

@Composable
private fun ResolutionDialog(
    preset: ResolutionPreset?,
    onDismiss: () -> Unit,
    onSave: (String, Int, Int, Int) -> Unit
) {
    val context = LocalContext.current
    var name by remember(preset) { mutableStateOf(preset?.name ?: "") }
    var widthText by remember(preset) { mutableStateOf((preset?.width ?: 1920).toString()) }
    var heightText by remember(preset) { mutableStateOf((preset?.height ?: 1080).toString()) }
    var scalingText by remember(preset) { mutableStateOf((preset?.scalingPercent ?: 100).toString()) }
    
    val width = widthText.toIntOrNull()
    val height = heightText.toIntOrNull()
    val scaling = scalingText.toIntOrNull()
    
    val validWidth = width != null && width in 320..7680
    val validHeight = height != null && height in 240..4320
    val validScaling = scaling != null && scaling in 100..500
    val canSave = validWidth && validHeight && validScaling
    
    SDeckDialog(
        onDismissRequest = onDismiss,
        title = stringResource(if (preset == null) R.string.add_custom_resolution else R.string.edit_resolution),
        confirmText = stringResource(R.string.save),
        confirmEnabled = canSave,
        onConfirm = {
            if (canSave) onSave(name, width!!, height!!, scaling!!)
        },
        dismissText = stringResource(R.string.cancel),
        onDismiss = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(SDeckSpace.s12)) {
            SDeckTextField(
                value = name,
                onValueChange = { name = it },
                label = stringResource(R.string.resolution_name_optional),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(SDeckSpace.s8)) {
                SDeckTextField(
                    value = widthText,
                    onValueChange = { widthText = it },
                    label = stringResource(R.string.resolution_width),
                    mono = true,
                    singleLine = true,
                    errorText = if (widthText.isNotBlank() && !validWidth) "320-7680" else null,
                    modifier = Modifier.weight(1f)
                )
                SDeckTextField(
                    value = heightText,
                    onValueChange = { heightText = it },
                    label = stringResource(R.string.resolution_height),
                    mono = true,
                    singleLine = true,
                    errorText = if (heightText.isNotBlank() && !validHeight) "240-4320" else null,
                    modifier = Modifier.weight(1f)
                )
            }
            SDeckTextField(
                value = scalingText,
                onValueChange = { scalingText = it },
                label = stringResource(R.string.resolution_scaling),
                mono = true,
                singleLine = true,
                errorText = if (scalingText.isNotBlank() && !validScaling) "100-500%" else null,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
