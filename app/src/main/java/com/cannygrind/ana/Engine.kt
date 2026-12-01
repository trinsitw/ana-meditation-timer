package com.cannygrind.ana

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import com.cannygrind.ana.core.Effect
import com.cannygrind.ana.core.SitMachine
import com.cannygrind.ana.core.SitState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.util.UUID

/**
 * Runs the sit in Ana's process: the rules come from core's [SitMachine]; this object adds the clock, sounds, the
 * foreground service, the backup alarm and storage. The service keeps the process and CPU alive with the screen off.
 */
@SuppressLint("StaticFieldLeak")
object Engine {
    private lateinit var app: Context
    lateinit var store: Store
        private set
    lateinit var db: AnaDb
        private set
    val sounds = Sounds()
    private val handler = Handler(Looper.getMainLooper())
    private val io = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var lastSaved = 0L

    private val _state = MutableStateFlow<SitState>(SitState.Idle)
    val state: StateFlow<SitState> = _state

    private fun machine() = SitMachine(store.countdownSec)
    private fun now() = SystemClock.elapsedRealtime()

    fun init(context: Context) {
        if (::app.isInitialized) return
        app = context.applicationContext
        store = Store(app)
        db = AnaDb.get(app)
        com.cannygrind.ana.drive.DriveSync.init(app)
        sounds.load(app)
        val (saved, sameBoot, savedElapsed) = store.loadState()
        set(machine().restore(saved, sameBoot, savedElapsed))
        Diag.log(app, "start: saved ${name(saved)}, same boot $sameBoot -> ${name(_state.value)}")
        if (_state.value is SitState.Sitting) beginRunning()   // Android closed Ana mid-sit: carry on (L-07)
    }

    // ---- actions from the screens ----

    fun start(minutes: Int) {
        sounds.stopPreview()
        store.lastMinutes = minutes
        set(machine().start(minutes, now(), System.currentTimeMillis(), ZoneId.systemDefault().id))
        beginRunning()
    }

    fun cancelCountdown() { set(machine().cancel(_state.value)); stopRunning() }
    fun pause() { set(machine().pause(_state.value, now())); stopRunning() }
    fun resume() { set(machine().resume(_state.value, now())); beginRunning() }
    fun endEarly() { set(machine().endEarly(_state.value, now(), UUID.randomUUID().toString())); stopRunning() }

    /** Delete all history (SE-03): every sit, here; settings are kept. */
    fun deleteAll(onDone: () -> Unit = {}) {
        // Connected: the reset reaches Drive at the next sync, even from offline (design 6). Not connected: this phone only.
        if (store.account != null) store.pendingResetAt = System.currentTimeMillis()
        io.launch { db.sits().deleteAll(); onDone(); com.cannygrind.ana.drive.DriveSync.syncSoon() }
    }

    /** Hold the bin 2 s in History (H-03): gone everywhere, with a marker for sync. */
    fun deleteSit(id: String) { io.launch { db.sits().delete(id, System.currentTimeMillis()); com.cannygrind.ana.drive.DriveSync.syncSoon() } }

    /** Home, another app or a call (not the screen turning off). */
    fun onLeftApp() {
        val s = _state.value
        if (s is SitState.Countdown || s is SitState.Sitting) { set(machine().leftApp(s, now())); stopRunning() }
    }

    fun onSwipedAway() {
        val s = _state.value
        if (s is SitState.Countdown || s is SitState.Sitting) { set(machine().swipedAway(s)); stopRunning() }
    }

    fun save(onSaved: () -> Unit = {}) {
        val s = _state.value as? SitState.Complete ?: return
        set(SitState.Idle)
        io.launch { db.sits().insert(s.sit.toEntity()); onSaved(); com.cannygrind.ana.drive.DriveSync.syncSoon() }
    }

    fun discard() { if (_state.value is SitState.Complete) set(SitState.Idle) }

    // ---- running ----

    private fun set(s: SitState) {
        _state.value = s
        AnaTile.refresh(app)
        val elapsed = when (s) { is SitState.Sitting -> s.elapsedMs(now()); is SitState.Paused -> s.elapsedMs; else -> 0L }
        store.saveState(s, elapsed)
        lastSaved = now()
        scheduleBackup(s)
    }

    private fun beginRunning() {
        // Never let a refused service start stop the timer itself: the loop and the end bell must still run.
        try { app.startForegroundService(Intent(app, TimerService::class.java)) }
        catch (e: Exception) { Diag.log(app, "service refused: ${e.javaClass.simpleName}") }
        handler.removeCallbacks(loop)
        handler.post(loop)
    }

    private fun stopRunning() {
        handler.removeCallbacks(loop)
        stopService()
    }

    private fun stopService() {
        if (_state.value is SitState.Countdown || _state.value is SitState.Sitting) return
        app.stopService(Intent(app, TimerService::class.java))
    }

    private val loop = object : Runnable {
        override fun run() {
            val before = _state.value
            if (before !is SitState.Countdown && before !is SitState.Sitting) return
            val (after, effects) = machine().tick(before, now(), Alerts.dndBlocksAlarms(app), UUID.randomUUID().toString())
            effects.forEach {
                when (it) {
                    Effect.Tick -> sounds.play(store.soundSet, "tick")
                    Effect.StartSound -> sounds.play(store.soundSet, "start")
                    Effect.EndSound -> sounds.playEnd(app, store.soundSet) { stopService() }
                }
            }
            if (after != before) {
                if (after is SitState.Countdown && before is SitState.Countdown && after.endsAtMono == before.endsAtMono) _state.value = after
                else set(after)
            } else if (after is SitState.Sitting && now() - lastSaved > 5_000) {
                store.saveState(after, after.elapsedMs(now())); lastSaved = now()   // for a phone restart (L-08)
            }
            if (after is SitState.Complete) {
                // Keep the foreground service (and so the process) until the end bell has finished; at most 15 s.
                handler.removeCallbacks(this)
                handler.postDelayed({ stopService() }, 15_000)
                wakeAndShow(); Diag.log(app, "complete ${after.sit.actualSec}s"); return
            }
            handler.postDelayed(this, 100)
        }
    }

    /** Called by the backup alarm: Ana may have just been started again by Android for it. */
    fun onBackupAlarm() {
        val s = _state.value
        if (s is SitState.Sitting) { handler.removeCallbacks(loop); handler.post(loop) }
    }

    // ---- the backup alarm: an exact alarm left with Android at the planned end (design 4b, L-07) ----

    private fun name(s: SitState) = when (s) {
        SitState.Idle -> "idle"; is SitState.Countdown -> "countdown"; is SitState.Sitting -> "sitting"
        is SitState.Paused -> "paused"; is SitState.Complete -> "complete"
    }

    private fun backupIntent() = PendingIntent.getBroadcast(app, 1, Intent(app, BackupAlarm::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)


    private fun scheduleBackup(s: SitState) {
        val am = app.getSystemService(AlarmManager::class.java)
        val endsAt = when (s) {
            is SitState.Countdown -> s.endsAtMono + s.plannedSec * 1000L - (s.resumeElapsedMs ?: 0L)
            is SitState.Sitting -> s.runningSinceMono + s.plannedSec * 1000L - s.elapsedBeforeMs
            else -> { am.cancel(backupIntent()); return }
        }
        try {
            // Exact alarm to a receiver at the planned end: brings Ana back to ring the bell if Android closed it (L-07).
            val exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
            if (exact) am.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, endsAt + 500, backupIntent())
            else am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, endsAt + 500, backupIntent())
            if (s is SitState.Sitting) Diag.log(app, "backup alarm set in ${(endsAt - SystemClock.elapsedRealtime()) / 1000}s, exact $exact")
        } catch (e: Exception) { Diag.log(app, "backup alarm refused: ${e.javaClass.simpleName}") }
    }

    /** Time up: turn the screen on and show Complete, over the lock screen if locked (design 3.4). */
    @Suppress("DEPRECATION")
    private fun wakeAndShow() {
        try {
            app.getSystemService(PowerManager::class.java).newWakeLock(
                PowerManager.FULL_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP or PowerManager.ON_AFTER_RELEASE, "ana:end"
            ).acquire(10_000)
        } catch (_: Exception) {}
        try {
            app.startActivity(Intent(app, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT))
        } catch (e: Exception) { Diag.log(app, "show refused: ${e.javaClass.simpleName}") }
    }

    /** Test builds only: closes Ana the way Android does when it needs memory (not Force stop). */
    fun simulateAndroidClosingAna() {
        Diag.log(app, "simulate: Android closes Ana")
        android.os.Process.killProcess(android.os.Process.myPid())
    }
}

/**
 * Test builds only: a short log of what the engine did, readable in Settings, so a test on the phone shows where a
 * sit went wrong (for example whether the backup alarm fired after Android closed Ana).
 */
object Diag {
    private const val FILE = "diag.txt"
    fun log(c: Context, msg: String) {
        if (!BuildConfig.TEST_TOOLS) return
        try {
            val f = java.io.File(c.filesDir, FILE)
            val line = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(java.util.Date()) + "  " + msg + "\n"
            val old = if (f.exists()) f.readText().takeLast(4000) else ""
            f.writeText(old + line)
        } catch (_: Exception) {}
    }
    fun read(c: Context): String = try { java.io.File(c.filesDir, FILE).readText() } catch (_: Exception) { "" }
    fun clear(c: Context) { try { java.io.File(c.filesDir, FILE).delete() } catch (_: Exception) {} }
}

class BackupAlarm : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val done = goAsync()
        Diag.log(context, "backup alarm fired")
        Engine.init(context)
        Engine.onBackupAlarm()
        // Keep the process for the end sound and the screen to come up.
        Handler(Looper.getMainLooper()).postDelayed({ done.finish() }, 8_000)
    }
}

/** The nine alert sounds on the alarm channel (design section 4), and the preview that never overlaps. */
class Sounds {
    private lateinit var pool: SoundPool
    private val ids = HashMap<String, Int>()
    private val handler = Handler(Looper.getMainLooper())
    private val previewStreams = mutableListOf<Int>()
    private val previewSteps = mutableListOf<Runnable>()

    private val loaded = HashSet<Int>()
    private val waiting = HashMap<Int, Int>()   // sample id -> plays asked before it finished loading

    fun load(c: Context) {
        pool = SoundPool.Builder().setMaxStreams(3).setAudioAttributes(
            AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
        ).build()
        pool.setOnLoadCompleteListener { p, sample, status ->
            if (status == 0) { loaded += sample; repeat(waiting.remove(sample) ?: 0) { p.play(sample, 1f, 1f, 1, 0, 1f) } }
        }
        // Tick and start only: the end sounds ring for up to 13 s, longer than SoundPool keeps reliably; they play
        // through MediaPlayer, in a sit and in the preview alike.
        val raw = mapOf(
            "bell_tick" to R.raw.bell_tick, "bell_start" to R.raw.bell_start,
            "beep_tick" to R.raw.beep_tick, "beep_start" to R.raw.beep_start,
            "marimba_tick" to R.raw.marimba_tick, "marimba_start" to R.raw.marimba_start,
        )
        for ((k, res) in raw) try { ids[k] = pool.load(c, res, 1) } catch (_: Exception) {}
    }

    /** Plays now, or as soon as the sound has loaded (Ana may have just been started by the backup alarm). */
    fun play(set: String, kind: String): Int {
        val id = ids["${set}_$kind"] ?: return 0
        if (id !in loaded) { waiting[id] = (waiting[id] ?: 0) + 1; return 0 }
        return pool.play(id, 1f, 1f, 1, 0, 1f)
    }

    /** The end bell through MediaPlayer, loaded and played on the spot, so it never depends on SoundPool being ready. */
    /** Held until the bell has finished: a MediaPlayer nobody refers to can be collected and fall silent mid-bell. */
    private var endPlayer: android.media.MediaPlayer? = null

    private fun endRes(set: String) = when (set) { "beep" -> R.raw.beep_end; "marimba" -> R.raw.marimba_end; else -> R.raw.bell_end }

    private fun alarmPlayer(c: Context, res: Int) = android.media.MediaPlayer().apply {
        setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
        val afd = c.resources.openRawResourceFd(res)
        setDataSource(afd.fileDescriptor, afd.startOffset, afd.length); afd.close()
    }

    fun playEnd(c: Context, set: String, onDone: () -> Unit) {
        val res = endRes(set)
        try {
            endPlayer?.release()
            endPlayer = alarmPlayer(c, res).apply {
                setOnCompletionListener { mp -> Diag.log(c, "end bell finished"); mp.release(); if (endPlayer === mp) endPlayer = null; onDone() }
                prepare(); start()
            }
            Diag.log(c, "end bell playing, alarm volume ${Alerts.alarmVolume(c).first}/${Alerts.alarmVolume(c).second}")
        } catch (e: Exception) { Diag.log(c, "end bell failed: ${e.javaClass.simpleName}"); onDone() }
    }

    private var previewPlayer: android.media.MediaPlayer? = null

    fun stopPreview() {
        previewSteps.forEach { handler.removeCallbacks(it) }; previewSteps.clear()
        previewStreams.forEach { pool.stop(it) }; previewStreams.clear()
        previewPlayer?.let { runCatching { it.stop() }; it.release() }; previewPlayer = null
    }

    /** tick, start, end; tapping another set stops this one first (design section 4). */
    fun preview(c: Context, set: String) {
        stopPreview()
        previewStreams += play(set, "tick")
        val start = Runnable { previewStreams += play(set, "start") }
        val end = Runnable {
            runCatching {
                previewPlayer = alarmPlayer(c, endRes(set)).apply {
                    setOnCompletionListener { mp -> mp.release(); if (previewPlayer === mp) previewPlayer = null }
                    prepare(); start()
                }
            }
        }
        previewSteps += start; previewSteps += end
        handler.postDelayed(start, 900); handler.postDelayed(end, 2_600)
    }
}

object Alerts {
    fun alarmVolume(c: Context): Pair<Int, Int> {
        val am = c.getSystemService(AudioManager::class.java)
        return am.getStreamVolume(AudioManager.STREAM_ALARM) to am.getStreamMaxVolume(AudioManager.STREAM_ALARM)
    }

    /** Raises the alarm volume to about half, shows the system slider and plays the start sound (A-07). */
    fun volumeUp(c: Context) {
        val am = c.getSystemService(AudioManager::class.java)
        try {
            am.setStreamVolume(AudioManager.STREAM_ALARM, (am.getStreamMaxVolume(AudioManager.STREAM_ALARM) + 1) / 2, AudioManager.FLAG_SHOW_UI)
            Engine.sounds.play(Engine.store.soundSet, "start")
        } catch (_: Exception) {
            c.startActivity(Intent(android.provider.Settings.ACTION_SOUND_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun showVolumeSlider(c: Context) {
        c.getSystemService(AudioManager::class.java).adjustStreamVolume(AudioManager.STREAM_ALARM, AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI)
    }

    /** Proven on Samsung and on a Nothing Phone with Modes (design section 4). */
    fun dndBlocksAlarms(c: Context): Boolean = try {
        val nm = c.getSystemService(NotificationManager::class.java)
        when (nm.currentInterruptionFilter) {
            NotificationManager.INTERRUPTION_FILTER_NONE -> true
            NotificationManager.INTERRUPTION_FILTER_PRIORITY ->
                (nm.notificationPolicy.priorityCategories and NotificationManager.Policy.PRIORITY_CATEGORY_ALARMS) == 0
            else -> false
        }
    } catch (_: Exception) { false }
}
