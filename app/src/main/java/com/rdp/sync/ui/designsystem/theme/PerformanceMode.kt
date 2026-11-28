package com.rdp.sync.ui.designsystem.theme

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

enum class AmbientMode { Drifting, Static, Off }
enum class GlassTier { Backdrop, Translucent }

val LocalAmbientMode = compositionLocalOf { AmbientMode.Static }
val LocalGlassTier = compositionLocalOf { GlassTier.Translucent }
val LocalSessionActive = compositionLocalOf { false }

@Composable
fun rememberPowerSave(): State<Boolean> {
    val context = LocalContext.current
    val pm = remember(context) { context.getSystemService(PowerManager::class.java) }
    val state = remember { mutableStateOf(pm.isPowerSaveMode) }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) { state.value = pm.isPowerSaveMode }
        }
        ContextCompat.registerReceiver(
            context, receiver, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        onDispose { context.unregisterReceiver(receiver) }
    }
    return state
}

private fun readAnimatorScale(resolver: android.content.ContentResolver): Float =
    Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)

@Composable
fun rememberAnimatorScale(): State<Float> {
    val resolver = LocalContext.current.contentResolver
    val state = remember(resolver) { mutableFloatStateOf(readAnimatorScale(resolver)) }
    DisposableEffect(resolver) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) { state.floatValue = readAnimatorScale(resolver) }
        }
        resolver.registerContentObserver(
            Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
            false, observer,
        )
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    return state
}

@Composable
fun ProvidePerformanceMode(sessionActive: Boolean, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val powerSave by rememberPowerSave()
    val animScale by rememberAnimatorScale()
    val lowRam = remember { context.getSystemService(ActivityManager::class.java).isLowRamDevice }
    val ambient = when {
        sessionActive -> AmbientMode.Off
        lowRam || powerSave || animScale == 0f -> AmbientMode.Static
        else -> AmbientMode.Drifting
    }
    val glass = when {
        sessionActive || lowRam || powerSave -> GlassTier.Translucent
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S -> GlassTier.Translucent
        else -> GlassTier.Backdrop
    }
    CompositionLocalProvider(
        LocalAmbientMode provides ambient, LocalGlassTier provides glass,
        LocalSessionActive provides sessionActive, content = content,
    )
}
