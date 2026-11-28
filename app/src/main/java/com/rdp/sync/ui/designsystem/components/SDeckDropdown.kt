package com.rdp.sync.ui.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp
import com.rdp.sync.ui.designsystem.theme.SDeckTheme
import com.rdp.sync.ui.designsystem.tokens.SDeckShape
import com.rdp.sync.ui.designsystem.tokens.SDeckSpace
import com.rdp.sync.ui.designsystem.tokens.SDeckType

@Composable
fun SDeckDropdown(
    label: String,
    options: List<Pair<String, String>>,
    selectedValue: String,
    onSelect: (String) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = options.find { it.first == selectedValue }?.second ?: ""
    val c = SDeckTheme.colors

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SDeckSpace.s4)) {
        Text(
            label,
            style = SDeckType.secondary.copy(color = c.textSecondary)
        )
        Box {
            Box(
                Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(SDeckShape.control)
                    .background(c.surfaceElevated)
                    .border(SDeckShape.hairline, c.border, SDeckShape.control)
                    .clickable(enabled = enabled) { expanded = true }
                    .padding(horizontal = SDeckSpace.s12, vertical = SDeckSpace.s12),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        selectedLabel,
                        style = SDeckType.body.copy(color = if (enabled) c.textPrimary else c.textSecondary),
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        Icons.Default.ArrowDropDown,
                        contentDescription = null,
                        tint = c.textSecondary,
                        modifier = Modifier.rotate(if (expanded) 180f else 0f)
                    )
                }
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface)
                    .border(SDeckShape.hairline, c.border, SDeckShape.control)
            ) {
                options.forEach { (value, label) ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                label,
                                style = SDeckType.body.copy(
                                    color = if (value == selectedValue) c.accentPrimary else c.textPrimary
                                )
                            )
                        },
                        onClick = {
                            onSelect(value)
                            expanded = false
                        },
                        modifier = Modifier.background(c.surface)
                    )
                }
            }
        }
    }
}
