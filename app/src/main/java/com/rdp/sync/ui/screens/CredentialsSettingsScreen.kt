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
import com.rdp.sync.data.SavedCredential
import com.rdp.sync.ui.designsystem.components.*
import com.rdp.sync.ui.designsystem.theme.SDeckTheme
import com.rdp.sync.ui.designsystem.tokens.SDeckShape
import com.rdp.sync.ui.designsystem.tokens.SDeckSpace
import com.rdp.sync.ui.designsystem.tokens.SDeckType
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun CredentialsSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val db = remember {
        com.rdp.sync.database.DeviceDatabase.getDatabase(context)
    }
    val credentials by db.savedCredentialDao().getAllFlow().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val c = SDeckTheme.colors
    
    var showDialog by remember { mutableStateOf(false) }
    var editingCredential by remember { mutableStateOf<SavedCredential?>(null) }
    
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
                    stringResource(R.string.settings_credentials),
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
                credentials.forEach { credential ->
                    CredentialCard(
                        credential = credential,
                        onEdit = { editingCredential = credential; showDialog = true },
                        onDelete = { scope.launch { db.savedCredentialDao().delete(credential) } }
                    )
                }
                
                SDeckButton(
                    text = stringResource(R.string.add_credential),
                    onClick = { editingCredential = null; showDialog = true },
                    variant = SDeckButtonVariant.Default,
                    modifier = Modifier.fillMaxWidth()
                )
                
                Spacer(Modifier.height(SDeckSpace.s16))
            }
        }
    }
    
    if (showDialog) {
        CredentialDialog(
            credential = editingCredential,
            onDismiss = { showDialog = false },
            onSave = { credential ->
                scope.launch {
                    db.savedCredentialDao().insert(credential)
                    showDialog = false
                }
            }
        )
    }
}

@Composable
private fun CredentialCard(
    credential: SavedCredential,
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
                    text = if (credential.label.isNotBlank()) credential.label else credential.username,
                    style = SDeckType.body.copy(color = c.textPrimary)
                )
                if (credential.label.isNotBlank()) {
                    Text(
                        text = credential.username,
                        style = SDeckType.meta.copy(color = c.textSecondary, fontFamily = SDeckType.mono)
                    )
                }
                if (credential.domain.isNotBlank()) {
                    Text(
                        text = credential.domain,
                        style = SDeckType.meta.copy(color = c.textSecondary)
                    )
                }
                Text(
                    text = "••••••••",
                    style = SDeckType.meta.copy(color = c.textTertiary)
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
private fun CredentialDialog(
    credential: SavedCredential?,
    onDismiss: () -> Unit,
    onSave: (SavedCredential) -> Unit
) {
    val context = LocalContext.current
    var label by remember(credential) { mutableStateOf(credential?.label ?: "") }
    var username by remember(credential) { mutableStateOf(credential?.username ?: "") }
    var password by remember(credential) { mutableStateOf(credential?.password ?: "") }
    var domain by remember(credential) { mutableStateOf(credential?.domain ?: "") }
    var showPassword by remember { mutableStateOf(false) }
    
    val canSave = username.isNotBlank() && password.isNotBlank()
    
    SDeckDialog(
        onDismissRequest = onDismiss,
        title = stringResource(if (credential == null) R.string.add_credential else R.string.edit_credential),
        confirmText = stringResource(R.string.save),
        confirmEnabled = canSave,
        onConfirm = {
            if (canSave) {
                val id = credential?.id ?: UUID.randomUUID().toString()
                onSave(SavedCredential(id, label, username, password, domain))
            }
        },
        dismissText = stringResource(R.string.cancel),
        onDismiss = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(SDeckSpace.s12)) {
            SDeckTextField(
                value = label,
                onValueChange = { label = it },
                label = stringResource(R.string.credential_label),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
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
            SDeckTextField(
                value = domain,
                onValueChange = { domain = it },
                label = stringResource(R.string.domain_optional),
                mono = true,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
