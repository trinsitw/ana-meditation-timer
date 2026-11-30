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
 * Keeps Ana's process and the CPU alive during a countdown or a sit, so the timer and its sounds work with the screen
 * off. Ana asks for no notification permission; on Android 13+ the system then does not show this notification.
 */
class TimerService : Service() {
    private var cpu: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("timer", getString(R.string.app_name), NotificationManager.IMPORTANCE_MIN))
        val n = Notification.Builder(this, "timer").setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(getString(R.string.app_name)).setOngoing(true).build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE) else startForeground(1, n)
        if (cpu == null) cpu = getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "ana:timer")
            .also { it.acquire(4 * 60 * 60 * 1000L) }   // never longer than 4 hours, whatever happens
        return START_NOT_STICKY   // the backup alarm, not a restart, brings Ana back if Android closes it
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        Engine.onSwipedAway()   // L-05
        stopSelf()
    }

    override fun onDestroy() {
        cpu?.let { if (it.isHeld) it.release() }
        cpu = null
        super.onDestroy()
    }
}
