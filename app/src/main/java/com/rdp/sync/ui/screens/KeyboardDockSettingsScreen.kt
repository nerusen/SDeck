package com.rdp.sync.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rdp.sync.R
import com.rdp.sync.RdpSyncApplication
import com.rdp.sync.data.AppSettings
import com.rdp.sync.data.AppSettingsStore
import com.rdp.sync.data.CustomShortcutCombo
import com.rdp.sync.ui.designsystem.components.SDeckButton
import com.rdp.sync.ui.designsystem.components.SDeckIconButton
import com.rdp.sync.ui.designsystem.theme.SDeckTheme
import com.rdp.sync.ui.designsystem.tokens.SDeckShape
import com.rdp.sync.ui.designsystem.tokens.SDeckSpace
import com.rdp.sync.ui.designsystem.tokens.SDeckType
import java.util.UUID

private data class ShortcutTarget(val code: String, val label: String)

private val shortcutTargets = buildList {
    addAll(('A'..'Z').map { ShortcutTarget(it.toString(), it.toString()) })
    addAll(('0'..'9').map { ShortcutTarget(it.toString(), it.toString()) })
    addAll((1..12).map { ShortcutTarget("F$it", "F$it") })
    addAll(
        listOf(
            ShortcutTarget("ENTER", "Enter"), ShortcutTarget("TAB", "Tab"),
            ShortcutTarget("ESC", "Esc"), ShortcutTarget("SPACE", "Space"),
            ShortcutTarget("BACKSPACE", "Bksp"), ShortcutTarget("DELETE", "Del"),
            ShortcutTarget("INSERT", "Ins"), ShortcutTarget("HOME", "Home"),
            ShortcutTarget("END", "End"), ShortcutTarget("PGUP", "PgUp"),
            ShortcutTarget("PGDN", "PgDn"), ShortcutTarget("LEFT", "←"),
            ShortcutTarget("UP", "↑"), ShortcutTarget("DOWN", "↓"),
            ShortcutTarget("RIGHT", "→")
        )
    )
}
private val characterShortcutTargets = ('A'..'Z').map { it.toString() } + ('0'..'9').map { it.toString() }

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun KeyboardDockSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as RdpSyncApplication
    val store = remember(app) { app.settingsStore }
    val settings by store.settings.collectAsState(initial = AppSettings())
    val colors = SDeckTheme.colors
    val safe = WindowInsets.safeDrawing.asPaddingValues()
    val layoutDirection = LocalLayoutDirection.current
    var showBuilder by remember { mutableStateOf(false) }
    var editingCombo by remember { mutableStateOf<CustomShortcutCombo?>(null) }

    Box(Modifier.fillMaxSize().background(colors.canvas)) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth()
                    .background(colors.surface)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .padding(horizontal = SDeckSpace.s8, vertical = SDeckSpace.s8),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SDeckSpace.s8)
            ) {
                SDeckIconButton(
                    icon = androidx.compose.ui.graphics.vector.rememberVectorPainter(Icons.AutoMirrored.Filled.ArrowBack),
                    contentDescription = stringResource(R.string.back),
                    onClick = onBack
                )
                Text(stringResource(R.string.settings_keyboard_dock), style = SDeckType.heading.copy(color = colors.textPrimary))
            }

            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(
                    start = safe.calculateStartPadding(layoutDirection) + SDeckSpace.s16,
                    top = SDeckSpace.s12,
                    end = safe.calculateEndPadding(layoutDirection) + SDeckSpace.s16,
                    bottom = safe.calculateBottomPadding() + SDeckSpace.s16
                ),
                verticalArrangement = Arrangement.spacedBy(SDeckSpace.s12)
            ) {
                Column(
                    Modifier.fillMaxWidth().clip(SDeckShape.card).background(colors.surface)
                        .border(SDeckShape.hairline, colors.border, SDeckShape.card)
                        .padding(SDeckSpace.s16),
                    verticalArrangement = Arrangement.spacedBy(SDeckSpace.s8)
                ) {
                    Text(stringResource(R.string.keyboard_dock_pinned_title), style = SDeckType.body.copy(color = colors.textPrimary))
                    Text(stringResource(R.string.keyboard_dock_pinned_desc), style = SDeckType.secondary.copy(color = colors.textSecondary))
                }

                Row(
                    Modifier.fillMaxWidth().clip(SDeckShape.card).background(colors.surface)
                        .border(SDeckShape.hairline, colors.border, SDeckShape.card)
                        .padding(SDeckSpace.s16),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(SDeckSpace.s12)
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(SDeckSpace.s4)) {
                        Text(stringResource(R.string.floating_custom_key_bar_title), style = SDeckType.body.copy(color = colors.textPrimary))
                        Text(stringResource(R.string.floating_custom_key_bar_desc), style = SDeckType.secondary.copy(color = colors.textSecondary))
                    }
                    Switch(
                        checked = settings.floatingCustomKeyBarEnabled,
                        onCheckedChange = store::updateFloatingCustomKeyBarEnabled
                    )
                }

                Row(
                    Modifier.fillMaxWidth().clip(SDeckShape.card).background(colors.surface)
                        .border(SDeckShape.hairline, colors.border, SDeckShape.card)
                        .padding(SDeckSpace.s16),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(SDeckSpace.s12)
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(SDeckSpace.s4)) {
                        Text(stringResource(R.string.auto_hide_floating_key_bar_title), style = SDeckType.body.copy(color = colors.textPrimary))
                        Text(stringResource(R.string.auto_hide_floating_key_bar_desc), style = SDeckType.secondary.copy(color = colors.textSecondary))
                    }
                    Switch(
                        checked = settings.autoHideFloatingKeyBar,
                        onCheckedChange = store::updateAutoHideFloatingKeyBar
                    )
                }

                Column(
                    Modifier.fillMaxWidth().clip(SDeckShape.card).background(colors.surface)
                        .border(SDeckShape.hairline, colors.border, SDeckShape.card)
                        .padding(SDeckSpace.s16),
                    verticalArrangement = Arrangement.spacedBy(SDeckSpace.s12)
                ) {
                    Text(
                        stringResource(R.string.keyboard_dock_combos_count, settings.customShortcutCombos.size, AppSettingsStore.MAX_CUSTOM_COMBOS),
                        style = SDeckType.body.copy(color = colors.textPrimary)
                    )
                    settings.customShortcutCombos.forEach { combo ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                                .padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = colors.canvas,
                                shape = RoundedCornerShape(8.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, colors.border)
                            ) {
                                Text(
                                    combo.label,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    style = SDeckType.secondary.copy(color = colors.textPrimary),
                                    maxLines = 1
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = { editingCombo = combo; showBuilder = true }) {
                                Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.edit), tint = colors.textSecondary)
                            }
                            IconButton(onClick = {
                                store.updateCustomShortcutCombos(settings.customShortcutCombos.filterNot { it.id == combo.id })
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete), tint = colors.textSecondary)
                            }
                        }
                    }
                    if (settings.customShortcutCombos.size >= AppSettingsStore.MAX_CUSTOM_COMBOS) {
                        Text(stringResource(R.string.keyboard_dock_max_combos), style = SDeckType.secondary.copy(color = colors.textSecondary))
                    }
                    SDeckButton(
                        text = stringResource(R.string.keyboard_dock_add_combo),
                        onClick = { editingCombo = null; showBuilder = true },
                        enabled = settings.customShortcutCombos.size < AppSettingsStore.MAX_CUSTOM_COMBOS,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Column(
                    Modifier.fillMaxWidth().clip(SDeckShape.card).background(colors.surface)
                        .border(SDeckShape.hairline, colors.border, SDeckShape.card)
                        .padding(SDeckSpace.s16),
                    verticalArrangement = Arrangement.spacedBy(SDeckSpace.s8)
                ) {
                    Text(stringResource(R.string.keyboard_dock_extra_keys), style = SDeckType.body.copy(color = colors.textPrimary))
                    Text(stringResource(R.string.keyboard_dock_extra_desc), style = SDeckType.secondary.copy(color = colors.textSecondary))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        dockExtraKeyLabels.forEach { (key, label) ->
                            val enabled = key in settings.enabledDockExtraKeys
                            FilterChip(
                                selected = enabled,
                                onClick = {
                                    val updated = if (enabled) settings.enabledDockExtraKeys - key
                                    else settings.enabledDockExtraKeys + key
                                    store.updateEnabledDockExtraKeys(updated)
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showBuilder) {
        ModalBottomSheet(
            onDismissRequest = { showBuilder = false },
            containerColor = colors.surface,
            contentColor = colors.textPrimary
        ) {
            ShortcutComboBuilder(
                initial = editingCombo,
                onSave = { combo ->
                    val updated = settings.customShortcutCombos.toMutableList()
                    val index = updated.indexOfFirst { it.id == combo.id }
                    if (index >= 0) updated[index] = combo else updated.add(combo)
                    store.updateCustomShortcutCombos(updated)
                    showBuilder = false
                },
                onCancel = { showBuilder = false }
            )
        }
    }
}

private val dockExtraKeyLabels = listOf(
    "ALT" to "Alt", "WIN" to "Win", "BACKSPACE" to "Backspace", "DELETE" to "Del",
    "HOME" to "Home", "END" to "End", "PGUP" to "PgUp", "PGDN" to "PgDn"
) + (1..12).map { "F$it" to "F$it" }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShortcutComboBuilder(
    initial: CustomShortcutCombo?,
    onSave: (CustomShortcutCombo) -> Unit,
    onCancel: () -> Unit
) {
    val colors = SDeckTheme.colors
    var selectedModifiers by remember(initial) { mutableStateOf(initial?.modifiers.orEmpty()) }
    var selectedKey by remember(initial) { mutableStateOf(initial?.keyCode ?: "V") }
    var customLabel by remember(initial) { mutableStateOf(initial?.label.orEmpty()) }
    val selectedTarget = shortcutTargets.first { it.code == selectedKey }
    val valid = selectedModifiers.isNotEmpty() || selectedKey !in characterShortcutTargets

    Column(
        Modifier.fillMaxWidth().navigationBarsPadding().imePadding()
            .padding(horizontal = SDeckSpace.s16).padding(bottom = SDeckSpace.s16),
        verticalArrangement = Arrangement.spacedBy(SDeckSpace.s12)
    ) {
        Text(stringResource(if (initial == null) R.string.keyboard_dock_add_combo else R.string.keyboard_dock_edit_combo), style = SDeckType.heading.copy(color = colors.textPrimary))
        Text(stringResource(R.string.keyboard_dock_modifiers), style = SDeckType.body.copy(color = colors.textPrimary))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("CTRL" to "Ctrl", "SHIFT" to "Shift", "ALT" to "Alt", "WIN" to "Win").forEach { (code, label) ->
                FilterChip(
                    selected = code in selectedModifiers,
                    onClick = {
                        selectedModifiers = if (code in selectedModifiers) selectedModifiers - code
                        else selectedModifiers + code
                    },
                    label = { Text(label) }
                )
            }
        }
        Text(stringResource(R.string.keyboard_dock_target_key, selectedTarget.label), style = SDeckType.body.copy(color = colors.textPrimary))
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 54.dp),
            modifier = Modifier.fillMaxWidth().height(220.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(shortcutTargets, key = { it.code }) { target ->
                FilterChip(
                    selected = selectedKey == target.code,
                    onClick = { selectedKey = target.code },
                    label = { Text(target.label, maxLines = 1) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        OutlinedTextField(
            value = customLabel,
            onValueChange = { customLabel = it.take(14) },
            label = { Text(stringResource(R.string.keyboard_dock_custom_label)) },
            supportingText = { Text(stringResource(R.string.keyboard_dock_custom_label_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (!valid) Text(stringResource(R.string.keyboard_dock_modifier_required), style = SDeckType.secondary.copy(color = colors.textSecondary))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onCancel, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.cancel)) }
            Button(onClick = {
                val modifiers = listOf("CTRL", "SHIFT", "ALT", "WIN").filter { it in selectedModifiers }
                val label = customLabel.trim().ifBlank { shortcutLabel(modifiers, selectedTarget.label) }.take(14)
                onSave(CustomShortcutCombo(initial?.id ?: UUID.randomUUID().toString(), label, modifiers, selectedKey))
            }, enabled = valid, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.save))
            }
        }
    }
}

private fun shortcutLabel(modifiers: List<String>, key: String): String {
    val labels = mapOf("CTRL" to "Ctrl", "SHIFT" to "Shift", "ALT" to "Alt", "WIN" to "Win")
    return (modifiers.mapNotNull(labels::get) + key).joinToString("+")
}
