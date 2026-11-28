package com.rdp.sync.ui.permissions

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

data class RedirectionPermissionState(
    val microphoneGranted: Boolean = false,
    val cameraGranted: Boolean = false,
    val locationGranted: Boolean = false,
    val storageGranted: Boolean = false
)

@Composable
fun rememberRedirectionPermissionState(): RedirectionPermissionState {
    val context = LocalContext.current
    var state by remember { mutableStateOf(RedirectionPermissionState()) }

    LaunchedEffect(Unit) {
        state = getRedirectionPermissionState(context)
    }

    return state
}

fun getRedirectionPermissionState(context: Context): RedirectionPermissionState {
    return RedirectionPermissionState(
        microphoneGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED,
        cameraGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED,
        locationGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED,
        storageGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            android.os.Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED && ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    )
}

@Composable
fun RedirectionPermissionHandler(
    requestMicrophone: Boolean,
    requestCamera: Boolean,
    requestLocation: Boolean,
    requestStorage: Boolean,
    onPermissionsResult: (RedirectionPermissionState) -> Unit
) {
    val context = LocalContext.current
    var currentState by remember { mutableStateOf(getRedirectionPermissionState(context)) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        currentState = getRedirectionPermissionState(context)
        onPermissionsResult(currentState)
    }

    val storageIntentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        currentState = getRedirectionPermissionState(context)
        onPermissionsResult(currentState)
    }

    LaunchedEffect(requestMicrophone, requestCamera, requestLocation, requestStorage) {
        val permissionsToRequest = mutableListOf<String>()

        if (requestMicrophone && !currentState.microphoneGranted) {
            permissionsToRequest.add(Manifest.permission.RECORD_AUDIO)
        }
        if (requestCamera && !currentState.cameraGranted) {
            permissionsToRequest.add(Manifest.permission.CAMERA)
        }
        if (requestLocation && !currentState.locationGranted) {
            permissionsToRequest.add(Manifest.permission.ACCESS_FINE_LOCATION)
            permissionsToRequest.add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }

        if (permissionsToRequest.isNotEmpty()) {
            permissionLauncher.launch(permissionsToRequest.toTypedArray())
        }

        if (requestStorage && !currentState.storageGranted) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                try {
                    val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                        data = Uri.parse("package:${context.packageName}")
                    }
                    storageIntentLauncher.launch(intent)
                } catch (e: Exception) {
                    val intent = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                    storageIntentLauncher.launch(intent)
                }
            } else {
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.READ_EXTERNAL_STORAGE,
                        Manifest.permission.WRITE_EXTERNAL_STORAGE
                    )
                )
            }
        }
    }
}

fun requestRedirectionPermissionsIfNeeded(
    context: Context,
    redirectMicrophone: Boolean,
    redirectCamera: Boolean,
    redirectLocation: Boolean,
    redirectStorage: Boolean
): List<String> {
    val state = getRedirectionPermissionState(context)
    val missing = mutableListOf<String>()

    if (redirectMicrophone && !state.microphoneGranted) missing.add("Microphone")
    if (redirectCamera && !state.cameraGranted) missing.add("Camera")
    if (redirectLocation && !state.locationGranted) missing.add("Location")
    if (redirectStorage && !state.storageGranted) missing.add("Storage")

    return missing
}
