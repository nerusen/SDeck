package com.rdp.sync.ui.screens

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.rdp.sync.data.SessionPreviewStore
import com.rdp.sync.ui.designsystem.components.SDeckButton
import com.rdp.sync.ui.designsystem.components.SDeckButtonVariant
import com.rdp.sync.ui.designsystem.components.SDeckIconButton
import com.rdp.sync.ui.designsystem.components.SectionHeader
import com.rdp.sync.ui.designsystem.theme.SDeckTheme
import com.rdp.sync.ui.designsystem.tokens.SDeckShape
import com.rdp.sync.ui.designsystem.tokens.SDeckSpace
import com.rdp.sync.ui.designsystem.tokens.SDeckType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.*

enum class LogLevel {
    OFF, WARNING, VERBOSE
}

@Composable
fun TroubleshootingScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val store = remember { AppSettingsStore(context) }
    val settings by store.settings.collectAsState(initial = com.rdp.sync.data.AppSettings())
    val scope = rememberCoroutineScope()
    val c = SDeckTheme.colors
    
    var logLevel by remember { mutableStateOf(LogLevel.WARNING) }
    var exportStatus by remember { mutableStateOf("") }
    var clearStatus by remember { mutableStateOf("") }
    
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
                    stringResource(R.string.settings_troubleshooting),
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
                        SectionHeader(stringResource(R.string.troubleshoot_log_level_title))
                        
                        LogLevel.entries.forEach { level ->
                            val label = when (level) {
                                LogLevel.OFF -> stringResource(R.string.log_level_off)
                                LogLevel.WARNING -> stringResource(R.string.log_level_warning)
                                LogLevel.VERBOSE -> stringResource(R.string.log_level_verbose)
                            }
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .selectable(
                                        selected = logLevel == level,
                                        role = Role.RadioButton,
                                        onClick = { logLevel = level }
                                    ),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = logLevel == level, onClick = null)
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
                        SectionHeader(stringResource(R.string.troubleshoot_export_title))
                        
                        SDeckButton(
                            text = stringResource(R.string.troubleshoot_export_logs),
                            onClick = {
                                scope.launch {
                                    exportStatus = context.getString(R.string.troubleshoot_exporting)
                                    val result = exportLogs(context)
                                    exportStatus = result
                                }
                            },
                            variant = SDeckButtonVariant.OnAccent,
                            modifier = Modifier.fillMaxWidth()
                        )
                        
                        if (exportStatus.isNotBlank()) {
                            Text(
                                text = exportStatus,
                                style = SDeckType.meta.copy(color = c.textSecondary)
                            )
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
                        SectionHeader(stringResource(R.string.troubleshoot_storage_title))
                        
                        SDeckButton(
                            text = stringResource(R.string.troubleshoot_clear_thumbnails),
                            onClick = {
                                scope.launch {
                                    clearStatus = context.getString(R.string.troubleshoot_clearing)
                                    withContext(Dispatchers.IO) {
                                        SessionPreviewStore.clearAll(context)
                                    }
                                    clearStatus = context.getString(R.string.troubleshoot_cleared)
                                }
                            },
                            variant = SDeckButtonVariant.Danger,
                            modifier = Modifier.fillMaxWidth()
                        )
                        
                        if (clearStatus.isNotBlank()) {
                            Text(
                                text = clearStatus,
                                style = SDeckType.meta.copy(color = c.textSecondary)
                            )
                        }
                    }
                }
                
                Spacer(Modifier.height(SDeckSpace.s16))
            }
        }
    }
}

private suspend fun exportLogs(context: Context): String = withContext(Dispatchers.IO) {
    try {
        val timestamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val filename = "SDeck-diag-$timestamp.log"
        
        val logLines = mutableListOf<String>()
        logLines.add("SDeck Diagnostic Log")
        logLines.add("Generated: $timestamp")
        logLines.add("Package: ${context.packageName}")
        logLines.add("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        logLines.add("")
        
        try {
            val process = Runtime.getRuntime().exec(arrayOf(
                "logcat", "-d", "-v", "time",
                "FreeRDP:V", "AndroidRuntime:E", "SDeck:V", "*:S"
            ))
            process.inputStream.bufferedReader().useLines { lines ->
                lines.take(5000).forEach { logLines.add(it) }
            }
        } catch (e: Exception) {
            logLines.add("Failed to capture logcat: ${e.message}")
        }
        
        val content = logLines.joinToString("\n")
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val contentValues = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, filename)
                put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
            if (uri != null) {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(content.toByteArray())
                }
                contentValues.clear()
                contentValues.put(MediaStore.Downloads.IS_PENDING, 0)
                context.contentResolver.update(uri, contentValues, null, null)
                "Exported to Downloads/$filename"
            } else {
                "Failed to create file"
            }
        } else {
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            downloadsDir.mkdirs()
            val file = File(downloadsDir, filename)
            file.writeText(content)
            "Exported to Downloads/$filename"
        }
    } catch (e: Exception) {
        "Export failed: ${e.message}"
    }
}
