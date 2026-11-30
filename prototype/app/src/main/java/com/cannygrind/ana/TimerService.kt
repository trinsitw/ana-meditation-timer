package com.cannygrind.ana

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager

/**
 * Keeps the process and the CPU alive while a countdown or sit runs, so the timer and its sounds work with the screen off.
 * Ana asks for no notification permission; on Android 13+ the system then simply does not show this notification.
 */
class TimerService : Service() {
    private var cpu: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("timer", "Timer", NotificationManager.IMPORTANCE_MIN))
        val n = Notification.Builder(this, "timer")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Ana")
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(1, n)
        if (cpu == null) {
            cpu = getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "ana:timer").also {
                it.acquire(4 * 60 * 60 * 1000L) // never longer than 4 hours, whatever happens
            }
        }
        return START_NOT_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        Engine.onSwipedAway()
        stopSelf()
    }

    override fun onDestroy() {
        cpu?.let { if (it.isHeld) it.release() }
        cpu = null
        super.onDestroy()
    }
}
