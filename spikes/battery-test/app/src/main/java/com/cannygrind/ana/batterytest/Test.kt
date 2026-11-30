package com.cannygrind.ana.batterytest

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock

/**
 * Stage 0 spike: does a foreground-service timer survive a long sit with the screen off on this phone?
 * Everything it learns is written to SharedPreferences at once, so it survives the process being killed.
 */
object Run {
    private fun p(c: Context) = c.getSharedPreferences("run", Context.MODE_PRIVATE)

    fun start(c: Context, minutes: Int) {
        val now = SystemClock.elapsedRealtime()
        val pm = c.getSystemService(PowerManager::class.java)
        p(c).edit().clear()
            .putBoolean("running", true).putInt("minutes", minutes)
            .putLong("startElapsed", now).putLong("startWall", System.currentTimeMillis())
            .putLong("target", now + minutes * 60_000L)
            .putBoolean("saverStart", pm.isPowerSaveMode)
            .putBoolean("ignoringOptimizations", pm.isIgnoringBatteryOptimizations(c.packageName))
            .putString("beats", "")
            .apply()
        scheduleBackup(c, now + minutes * 60_000L)
        c.startForegroundService(Intent(c, TestService::class.java))
    }

    fun running(c: Context) = p(c).getBoolean("running", false)
    fun target(c: Context) = p(c).getLong("target", 0)
    fun startElapsed(c: Context) = p(c).getLong("startElapsed", 0)
    fun minutes(c: Context) = p(c).getInt("minutes", 0)

    /** One heartbeat a minute while the service is alive: the minute index since the start. */
    fun beat(c: Context, minute: Int) {
        val prefs = p(c)
        val beats = prefs.getString("beats", "")!!
        if (beats.split(",").lastOrNull() == minute.toString()) return
        prefs.edit().putString("beats", if (beats.isEmpty()) "$minute" else "$beats,$minute").apply()
    }

    fun processStarted(c: Context) {
        if (!running(c)) return
        val m = ((SystemClock.elapsedRealtime() - startElapsed(c)) / 60_000).toInt()
        val prefs = p(c)
        prefs.edit().putString("restarts", (prefs.getString("restarts", "") + " $m").trim()).apply()
    }

    @Synchronized
    fun finish(c: Context, by: String) {
        val prefs = p(c)
        if (!prefs.getBoolean("running", false)) return
        val late = SystemClock.elapsedRealtime() - target(c)
        prefs.edit().putBoolean("running", false).putString("endedBy", by).putLong("lateMs", late)
            .putBoolean("saverEnd", c.getSystemService(PowerManager::class.java).isPowerSaveMode).apply()
        ring(c)
        wake(c)
        c.stopService(Intent(c, TestService::class.java))
    }

    fun cancel(c: Context) {
        p(c).edit().clear().apply()
        c.stopService(Intent(c, TestService::class.java))
        c.getSystemService(AlarmManager::class.java).cancel(backupIntent(c))
    }

    private fun ring(c: Context) {
        try {
            MediaPlayer().apply {
                setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                val afd = c.resources.openRawResourceFd(R.raw.bell_end)
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length); afd.close()
                setOnCompletionListener { it.release() }
                prepare(); start()
            }
        } catch (_: Exception) {}
    }

    @Suppress("DEPRECATION")
    private fun wake(c: Context) {
        try {
            c.getSystemService(PowerManager::class.java).newWakeLock(
                PowerManager.FULL_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP or PowerManager.ON_AFTER_RELEASE, "batterytest:end"
            ).acquire(10_000)
        } catch (_: Exception) {}
        try { c.startActivity(Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {}
    }

    private fun backupIntent(c: Context) =
        PendingIntent.getBroadcast(c, 1, Intent(c, BackupAlarm::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    /** A second, independent way to end: if the service was killed, this alarm still fires (and tells us so). */
    private fun scheduleBackup(c: Context, at: Long) {
        val am = c.getSystemService(AlarmManager::class.java)
        // 5 s after the service should have ended, so the service wins when it is alive.
        val time = at + 5_000
        try {
            if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms())
                am.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, time, backupIntent(c))
            else am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, time, backupIntent(c))
        } catch (_: Exception) {}
    }

    fun report(c: Context): String {
        val prefs = p(c)
        if (!prefs.contains("startWall")) return ""
        val minutes = prefs.getInt("minutes", 0)
        val beats = prefs.getString("beats", "")!!.split(",").filter { it.isNotBlank() }.map { it.toInt() }
        var gap = 0; var prev = 0
        for (b in beats) { gap = maxOf(gap, b - prev); prev = b }
        if (!prefs.getBoolean("running", false)) gap = maxOf(gap, minutes - prev)
        val ended = prefs.getString("endedBy", null)
        return buildString {
            appendLine("Ana battery test")
            appendLine("Phone: ${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("Planned: $minutes min, started ${java.text.SimpleDateFormat("d MMM HH:mm", java.util.Locale.US).format(prefs.getLong("startWall", 0))}")
            appendLine("Battery saver: start ${prefs.getBoolean("saverStart", false)}, end ${if (prefs.contains("saverEnd")) prefs.getBoolean("saverEnd", false) else "-"}")
            appendLine("Exempt from battery optimisation: ${prefs.getBoolean("ignoringOptimizations", false)}")
            appendLine("Minutes the timer was alive: ${beats.filter { it < minutes }.toSet().size} of $minutes")
            appendLine("Longest gap without the timer: $gap min")
            appendLine("App restarted by the system at minute: ${prefs.getString("restarts", "").orEmpty().ifEmpty { "never" }}")
            if (ended == null) appendLine("Result: still running (or not ended yet)")
            else appendLine("Ended by: ${if (ended == "service") "the timer (normal)" else "the backup alarm (the timer had stopped)"}, " +
                "bell ${"%.1f".format(prefs.getLong("lateMs", 0) / 1000.0)} s after the planned time")
        }
    }
}

class TestApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Run.processStarted(this) // a start while a run is going means Android killed and restarted us
    }
}

class TestService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var cpu: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("test", "Battery test", NotificationManager.IMPORTANCE_MIN))
        val n = Notification.Builder(this, "test").setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Ana battery test").setOngoing(true).build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE) else startForeground(1, n)
        if (cpu == null) cpu = getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "batterytest:cpu")
            .also { it.acquire(3 * 60 * 60 * 1000L) }
        if (!Run.running(this)) { stopSelf(); return START_NOT_STICKY }
        handler.removeCallbacks(loop); handler.post(loop)
        return START_STICKY // if Android kills us, ask to be restarted (the restart is recorded)
    }

    private val loop = object : Runnable {
        @SuppressLint("ApplySharedPref")
        override fun run() {
            val c = this@TestService
            if (!Run.running(c)) { stopSelf(); return }
            val now = SystemClock.elapsedRealtime()
            Run.beat(c, ((now - Run.startElapsed(c)) / 60_000).toInt())
            if (now >= Run.target(c)) { Run.finish(c, "service"); return }
            handler.postDelayed(this, minOf(15_000L, Run.target(c) - now).coerceAtLeast(200))
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(loop)
        cpu?.let { if (it.isHeld) it.release() }
        super.onDestroy()
    }
}

class BackupAlarm : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Run.finish(context, "alarm")
    }
}
