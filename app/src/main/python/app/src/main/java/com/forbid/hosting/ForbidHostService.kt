package com.forbid.hosting

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import kotlin.concurrent.thread

class ForbidHostService : Service() {
    private var wakeLock: PowerManager.WakeLock? = null

    companion object {
        @Volatile
        private var isEngineRunning = false
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundNotification()
        acquireWakeLock()

        if (!isEngineRunning) {
            isEngineRunning = true
            thread(start = true) {
                try {
                    if (!Python.isStarted()) {
                        Python.start(AndroidPlatform(this))
                    }
                    val deviceId = Settings.Secure.getString(
                        contentResolver,
                        Settings.Secure.ANDROID_ID
                    ) ?: "unknown"
                    val py = Python.getInstance()
                    py.getModule("android_boot").callAttr("start_host", deviceId)
                } catch (t: Throwable) {
                    isEngineRunning = false
                    Log.e("FORB1D", "Python engine failed", t)
                }
            }
        }
        return START_STICKY
    }

    private fun startForegroundNotification() {
        val channelId = "forbid_host_channel"
        val channel = NotificationChannel(
            channelId,
            "FORB1D HOSTING",
            NotificationManager.IMPORTANCE_LOW
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)

        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("FORB1D HOSTING • ONLINE")
            .setContentText("Running local engine in background")
            .setSmallIcon(android.R.drawable.stat_sys_upload)
            .setOngoing(true)
            .build()

        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, 1, notification, fgsType)
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "FORB1D::HostWakeLock")
        wakeLock?.acquire(10 * 60 * 60 * 1000L) // 10 hours
    }

    override fun onDestroy() {
        if (wakeLock?.isHeld == true) {
            wakeLock?.release()
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
