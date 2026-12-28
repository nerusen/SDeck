package com.rdp.sync.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.net.wifi.WifiManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.rdp.sync.MainActivity
import com.rdp.sync.R

class RdpSessionForegroundService : Service() {
    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null
    private var deviceName: String = ""

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    private fun acquireSessionLocks() {
        if (wakeLock?.isHeld != true) {
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "SDeck::RdpSessionWakeLock"
        ).apply { acquire() }
        }
        if (wifiLock?.isHeld != true) {
        val wifiManager = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        wifiLock = wifiManager.createWifiLock(
            WifiManager.WIFI_MODE_FULL_HIGH_PERF,
            "SDeck::RdpSessionWifiLock"
        ).apply { 
            setReferenceCounted(false)
            acquire() 
        }
        }
    }

    private fun releaseSessionLocks() {
        if (wakeLock?.isHeld == true) wakeLock?.release()
        wakeLock = null
        if (wifiLock?.isHeld == true) wifiLock?.release()
        wifiLock = null
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_DISCONNECT) {
            stopSession()
            stopSelf()
            return START_NOT_STICKY
        }
        deviceName = intent?.getStringExtra(EXTRA_DEVICE_NAME) ?: "Remote Desktop"
        acquireSessionLocks()
        val notification = createNotification(deviceName)
        val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE or ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, serviceType)
        
        return START_NOT_STICKY
    }

    private fun createNotification(deviceName: String): Notification {
        val mainIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val mainPendingIntent = PendingIntent.getActivity(
            this, 0, mainIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        
        val disconnectIntent = Intent(this, RdpSessionForegroundService::class.java).apply {
            action = ACTION_DISCONNECT
        }
        val disconnectPendingIntent = PendingIntent.getService(
            this, 1, disconnectIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("SDeck — $deviceName")
            .setContentText(getString(R.string.session_running_notification))
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(mainPendingIntent)
            .addAction(
                R.drawable.ic_notification,
                getString(R.string.disconnect),
                disconnectPendingIntent
            )
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "RDP Session",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Active remote desktop sessions"
                setShowBadge(false)
            }
            
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        stopSession()
        super.onDestroy()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        stopSession()
        stopSelf()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun stopSession() {
        com.rdp.sync.ui.rdp.MultiSessionManager.clear()
        com.rdp.sync.network.RdpConnector.disconnect()
        releaseSessionLocks()
        ServiceCompat.stopForeground(this, STOP_FOREGROUND_REMOVE)
    }

    companion object {
        private const val CHANNEL_ID = "rdp_session_channel"
        private const val NOTIFICATION_ID = 1001
        private const val ACTION_DISCONNECT = "com.rdp.sync.ACTION_DISCONNECT"
        private const val ACTION_STOP = "com.rdp.sync.ACTION_STOP"
        const val EXTRA_DEVICE_NAME = "device_name"
        
        fun start(context: Context, deviceName: String) {
            val intent = Intent(context, RdpSessionForegroundService::class.java).apply {
                putExtra(EXTRA_DEVICE_NAME, deviceName)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
        
        fun stop(context: Context) {
            val intent = Intent(context, RdpSessionForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            context.stopService(intent)
        }
    }
}
