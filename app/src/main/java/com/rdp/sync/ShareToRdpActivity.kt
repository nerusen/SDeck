package com.rdp.sync

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.rdp.sync.data.AppSettings
import com.rdp.sync.data.AppSettingsStore
import com.rdp.sync.ui.designsystem.components.SDeckButton
import com.rdp.sync.ui.designsystem.components.SDeckButtonVariant
import com.rdp.sync.ui.designsystem.theme.SDeckTheme
import com.rdp.sync.ui.designsystem.tokens.SDeckShape
import com.rdp.sync.ui.designsystem.tokens.SDeckSpace
import com.rdp.sync.ui.designsystem.tokens.SDeckType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.lifecycle.lifecycleScope
import java.io.File
import java.io.FileOutputStream

class ShareToRdpActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uris = when (intent?.action) {
            Intent.ACTION_SEND -> {
                val uri = if (android.os.Build.VERSION.SDK_INT >= 33) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri
                }
                uri?.let { listOf(it) }.orEmpty()
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                if (android.os.Build.VERSION.SDK_INT >= 33) {
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty()
                }
            }
            else -> emptyList()
        }
        val store = AppSettingsStore(applicationContext)
        val folderPicker = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            if (uri != null) {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                try { contentResolver.takePersistableUriPermission(uri, flags) } catch (_: Exception) {}
                val segments = uri.pathSegments
                val encoded = segments.lastOrNull().orEmpty()
                val nativePath = when {
                    encoded.startsWith("primary:", true) ->
                        "/storage/emulated/0/" + encoded.substringAfter("primary:")
                    encoded.isNotBlank() ->
                        "/storage/emulated/0/" + encoded.substringAfter(":", encoded)
                    else -> getExternalFilesDir("SDeckTransfer")?.absolutePath.orEmpty()
                }
                lifecycleScope.launch {
                    store.updateCustomTransferFolder(uri.toString(), nativePath)
                }
            }
        }

        setContent {
            val colors = SDeckTheme.colors
            val settings by store.settings.collectAsState(initial = AppSettings())
            var status by remember { mutableStateOf("") }
            var transferring by remember { mutableStateOf(false) }
            val scope = rememberCoroutineScope()
            val names = remember(uris) {
                uris.map { uri ->
                    contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) cursor.getString(cursor.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME))
                        else uri.lastPathSegment?.substringAfterLast('/') ?: "shared-file"
                    } ?: uri.lastPathSegment?.substringAfterLast('/') ?: "shared-file"
                }
            }
            val targetText = remember(settings.customTransferFolderUri, settings.customTransferFolderPath) {
                settings.customTransferFolderPath.ifBlank {
                    getExternalFilesDir("SDeckTransfer")?.absolutePath.orEmpty()
                }
            }

            SDeckTheme {
                androidx.compose.material3.Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = colors.canvas
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(SDeckSpace.s16),
                        verticalArrangement = Arrangement.spacedBy(SDeckSpace.s12)
                    ) {
                        Text(getString(R.string.share_to_rdp_title), style = SDeckType.heading.copy(color = colors.textPrimary))
                        Text(
                            getString(R.string.selected_files_count, names.size),
                            style = SDeckType.body.copy(color = colors.textPrimary)
                        )
                        names.forEach { name ->
                            Text(name, style = SDeckType.secondary.copy(color = colors.textSecondary))
                        }
                        Box(
                            Modifier.fillMaxWidth()
                                .border(SDeckShape.hairline, colors.border, SDeckShape.card)
                                .background(colors.surface)
                                .padding(SDeckSpace.s12)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(SDeckSpace.s8)) {
                                Text(targetText, style = SDeckType.secondary.copy(color = colors.textSecondary))
                                SDeckButton(
                                    text = getString(R.string.change_folder),
                                    variant = SDeckButtonVariant.Default,
                                    onClick = { folderPicker.launch(null) }
                                )
                            }
                        }
                        SDeckButton(
                            text = getString(R.string.transfer_to_folder),
                            enabled = !transferring,
                            variant = SDeckButtonVariant.OnAccent,
                            onClick = {
                                transferring = true
                                scope.launch {
                                    status = copyShares(store, uris)
                                    transferring = false
                                }
                            }
                        )
                        if (status.isNotBlank()) {
                            Text(status, style = SDeckType.secondary.copy(color = colors.textPrimary))
                            SDeckButton(
                                text = getString(R.string.open_active_session),
                                variant = SDeckButtonVariant.Default,
                                onClick = {
                                    startActivity(Intent(this@ShareToRdpActivity, MainActivity::class.java).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                                    })
                                    finish()
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    private suspend fun copyShares(store: AppSettingsStore, uris: List<Uri>): String =
        withContext(Dispatchers.IO) {
            val settings = store.settings.first()
            val customUri = settings.customTransferFolderUri.takeIf { it.isNotBlank() }?.let(Uri::parse)
            var success = 0
            uris.forEachIndexed { index, uri ->
                val name = contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(cursor.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME))
                    else uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "shared-$index" } ?: "shared-$index"
                } ?: uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "shared-$index" } ?: "shared-$index"
                try {
                    val input = contentResolver.openInputStream(uri) ?: return@forEachIndexed
                    if (customUri != null) {
                        val treeId = DocumentsContract.getTreeDocumentId(customUri)
                        val parentUri = DocumentsContract.buildDocumentUriUsingTree(customUri, treeId)
                        val mimeType = contentResolver.getType(uri) ?: "*/*"
                        val created = DocumentsContract.createDocument(contentResolver, parentUri, mimeType, name)
                        val output = created?.let { contentResolver.openOutputStream(it, "wa") }
                        if (output != null) {
                            input.use { source -> output.use { source.copyTo(it) } }
                            success++
                        }
                    } else {
                        val folder = getExternalFilesDir("SDeckTransfer") ?: return@forEachIndexed
                        if (!folder.exists()) folder.mkdirs()
                        val output = FileOutputStream(File(folder, name), true)
                        input.use { source -> output.use { source.copyTo(it) } }
                        success++
                    }
                } catch (_: Exception) {}
            }
            getString(R.string.share_transfer_complete, success, "SDeckTransfer")
        }
}
