package com.rdp.sync.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.graphics.drawable.Icon
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import com.rdp.sync.MainActivity
import com.rdp.sync.R
import com.rdp.sync.RdpSyncApplication
import com.rdp.sync.database.DeviceDatabase
import com.rdp.sync.network.ServerProbeResult
import com.rdp.sync.network.ServerStatusProbe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job

class SDeckQuickSettingsTileService : TileService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var probeJob: Job? = null

    override fun onStartListening() {
        super.onStartListening()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            qsTile?.icon = Icon.createWithResource(this, R.drawable.ic_qs_sdeck_link)
        }
        probeJob?.cancel()
        probeJob = serviceScope.launch {
            val pinnedId = (application as RdpSyncApplication).settingsStore.pinnedDeviceId.value
            val device = if (pinnedId > 0) {
                DeviceDatabase.getDatabase(applicationContext).deviceDao().getDeviceById(pinnedId)
            } else null
            if (device == null) {
                updateTile(null, ServerProbeResult.Offline(getString(R.string.no_pinned_server)))
                updateNotification(null, ServerProbeResult.Offline(getString(R.string.no_pinned_server)))
            } else {
                updateTile(device.name, ServerProbeResult.Checking)
                val result = ServerStatusProbe.probe(device.host, device.port)
                updateTile(device.name, result)
                updateNotification(device.name, result)
            }
        }
    }

    override fun onClick() {
        super.onClick()
        val intent = Intent(this, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_OPEN_QUICK_CONTROLS, true)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        startActivityAndCollapse(intent)
    }

    private fun updateTile(name: String?, result: ServerProbeResult) {
        val tile = qsTile ?: return
        tile.label = name ?: getString(R.string.app_name)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = if (name == null) getString(R.string.no_pinned_server) else when (result) {
                is ServerProbeResult.Online -> getString(R.string.server_online_latency, result.latencyMs)
                is ServerProbeResult.Offline -> getString(R.string.server_offline)
                ServerProbeResult.Checking -> getString(R.string.server_checking)
            }
        }
        tile.state = if (result is ServerProbeResult.Online) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }

    private fun updateNotification(name: String?, result: ServerProbeResult) {
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.quick_control_notification_channel),
                    NotificationManager.IMPORTANCE_LOW
                ).apply { setShowBadge(false) }
            )
        }
        val status = if (name == null) getString(R.string.no_pinned_server) else when (result) {
            is ServerProbeResult.Online -> getString(R.string.server_online_latency, result.latencyMs)
            is ServerProbeResult.Offline -> getString(R.string.server_offline)
            ServerProbeResult.Checking -> getString(R.string.server_checking)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(name ?: getString(R.string.quick_control_title))
            .setContentText(status)
            .setContentIntent(activityIntent(MainActivity.EXTRA_OPEN_QUICK_CONTROLS, 0))
            .addAction(R.drawable.ic_notification, getString(R.string.quick_run), activityIntent(MainActivity.EXTRA_AUTO_CONNECT_DEVICE_ID, 1))
            .addAction(R.drawable.ic_notification, getString(R.string.home), activityIntent(MainActivity.EXTRA_OPEN_HOME, 2))
            .addAction(R.drawable.ic_notification, getString(R.string.settings), activityIntent(MainActivity.EXTRA_OPEN_SETTINGS, 3))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(false)
            .build()
        manager.notify(NOTIFICATION_ID, notification)
    }

    private fun activityIntent(extra: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            if (extra == MainActivity.EXTRA_AUTO_CONNECT_DEVICE_ID) {
                putExtra(extra, (application as RdpSyncApplication).settingsStore.pinnedDeviceId.value)
            } else {
                putExtra(extra, true)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        return PendingIntent.getActivity(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "sdeck_quick_control"
        private const val NOTIFICATION_ID = 1002

        fun requestRefresh(context: Context) {
            TileService.requestListeningState(
                context,
                ComponentName(context, SDeckQuickSettingsTileService::class.java)
            )
        }
    }
}
