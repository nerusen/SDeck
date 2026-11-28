package com.rdp.sync.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.rdp.sync.R
import com.rdp.sync.data.SavedGateway
import com.rdp.sync.ui.designsystem.components.*
import com.rdp.sync.ui.designsystem.theme.SDeckTheme
import com.rdp.sync.ui.designsystem.tokens.SDeckShape
import com.rdp.sync.ui.designsystem.tokens.SDeckSpace
import com.rdp.sync.ui.designsystem.tokens.SDeckType
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun GatewaySettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val db = remember {
        com.rdp.sync.database.DeviceDatabase.getDatabase(context)
    }
    val gateways by db.savedGatewayDao().getAllFlow().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val c = SDeckTheme.colors
    
    var showDialog by remember { mutableStateOf(false) }
    var editingGateway by remember { mutableStateOf<SavedGateway?>(null) }
    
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
                    stringResource(R.string.settings_gateway),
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
                gateways.forEach { gateway ->
                    GatewayCard(
                        gateway = gateway,
                        onEdit = { editingGateway = gateway; showDialog = true },
                        onDelete = { scope.launch { db.savedGatewayDao().delete(gateway) } }
                    )
                }
                
                SDeckButton(
                    text = stringResource(R.string.add_gateway),
                    onClick = { editingGateway = null; showDialog = true },
                    variant = SDeckButtonVariant.Default,
                    modifier = Modifier.fillMaxWidth()
                )
                
                Spacer(Modifier.height(SDeckSpace.s16))
            }
        }
    }
    
    if (showDialog) {
        GatewayDialog(
            gateway = editingGateway,
            onDismiss = { showDialog = false },
            onSave = { gateway ->
                scope.launch {
                    db.savedGatewayDao().insert(gateway)
                    showDialog = false
                }
            }
        )
    }
}

@Composable
private fun GatewayCard(
    gateway: SavedGateway,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val c = SDeckTheme.colors
    Box(
        Modifier
            .fillMaxWidth()
            .clip(SDeckShape.card)
            .background(c.surface)
            .border(SDeckShape.hairline, c.border, SDeckShape.card)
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
                    text = gateway.name,
                    style = SDeckType.body.copy(color = c.textPrimary)
                )
                Text(
                    text = "${gateway.hostname}:${gateway.port}",
                    style = SDeckType.meta.copy(color = c.textSecondary, fontFamily = SDeckType.mono)
                )
            }
            
            Row(horizontalArrangement = Arrangement.spacedBy(SDeckSpace.s4)) {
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
    }
}

@Composable
private fun GatewayDialog(
    gateway: SavedGateway?,
    onDismiss: () -> Unit,
    onSave: (SavedGateway) -> Unit
) {
    val context = LocalContext.current
    var name by remember(gateway) { mutableStateOf(gateway?.name ?: "") }
    var hostname by remember(gateway) { mutableStateOf(gateway?.hostname ?: "") }
    var portText by remember(gateway) { mutableStateOf((gateway?.port ?: 443).toString()) }
    var useSessionCreds by remember(gateway) { mutableStateOf(gateway?.useSessionCredentials ?: true) }
    var username by remember(gateway) { mutableStateOf(gateway?.username ?: "") }
    var password by remember(gateway) { mutableStateOf(gateway?.password ?: "") }
    var showPassword by remember { mutableStateOf(false) }
    
    val port = portText.toIntOrNull()
    val validPort = port != null && port in 1..65535
    val canSave = name.isNotBlank() && hostname.isNotBlank() && validPort
    
    SDeckDialog(
        onDismissRequest = onDismiss,
        title = stringResource(if (gateway == null) R.string.add_gateway else R.string.edit_gateway),
        confirmText = stringResource(R.string.save),
        confirmEnabled = canSave,
        onConfirm = {
            if (canSave) {
                val id = gateway?.id ?: UUID.randomUUID().toString()
                onSave(SavedGateway(id, name, hostname, port!!, useSessionCreds, username, password))
            }
        },
        dismissText = stringResource(R.string.cancel),
        onDismiss = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(SDeckSpace.s12)) {
            SDeckTextField(
                value = name,
                onValueChange = { name = it },
                label = stringResource(R.string.gateway_name),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(SDeckSpace.s8)) {
                SDeckTextField(
                    value = hostname,
                    onValueChange = { hostname = it },
                    label = stringResource(R.string.gateway_hostname),
                    mono = true,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.weight(0.7f)
                )
                SDeckTextField(
                    value = portText,
                    onValueChange = { portText = it },
                    label = stringResource(R.string.port),
                    mono = true,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    errorText = if (portText.isNotBlank() && !validPort) stringResource(R.string.validation_port) else null,
                    modifier = Modifier.weight(0.3f)
                )
            }
            
            SDeckToggleRow(
                label = stringResource(R.string.gateway_use_session_creds),
                checked = useSessionCreds,
                onCheckedChange = { useSessionCreds = it }
            )
            
            if (!useSessionCreds) {
                SDeckTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = stringResource(R.string.username),
                    mono = true,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                SDeckTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = stringResource(R.string.password),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailing = {
                        SDeckIconButton(
                            icon = rememberVectorPainter(if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility),
                            contentDescription = stringResource(if (showPassword) R.string.hide_password else R.string.show_password),
                            onClick = { showPassword = !showPassword }
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
