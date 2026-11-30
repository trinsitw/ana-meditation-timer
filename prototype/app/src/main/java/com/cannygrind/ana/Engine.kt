package com.cannygrind.ana

import android.annotation.SuppressLint
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.ZoneId
import java.util.UUID

sealed interface Phase {
    data object Idle : Phase
    /** endsAt is in SystemClock.elapsedRealtime(). resumeElapsedMs is set when this countdown follows ▶ on Paused. */
    data class Countdown(val plannedSec: Int, val startMillis: Long, val endsAt: Long, val totalSec: Int, val resumeElapsedMs: Long?) : Phase
    data class Sitting(val plannedSec: Int, val startMillis: Long, val runningSince: Long, val elapsedBeforeMs: Long) : Phase {
        fun elapsedMs(now: Long = SystemClock.elapsedRealtime()) = elapsedBeforeMs + (now - runningSince)
    }
    data class Paused(val plannedSec: Int, val startMillis: Long, val elapsedMs: Long) : Phase
    data class Complete(val sit: Sit, val dndSilenced: Boolean) : Phase
}

/** The whole timer lives here, in the app process, so it keeps going while the screen is off (the service keeps the process alive). */
@SuppressLint("StaticFieldLeak")
object Engine {
    private lateinit var app: Context
    lateinit var store: Store
        private set
    private lateinit var sounds: SoundPool
    private val ids = HashMap<String, Int>()
    private val handler = Handler(Looper.getMainLooper())
    private var lastTickSecond = -1

    private val _phase = MutableStateFlow<Phase>(Phase.Idle)
    val phase: StateFlow<Phase> = _phase
    /** Bumped whenever saved sits change, so screens re-read them. */
    val dataVersion = MutableStateFlow(0)

    fun init(context: Context) {
        if (::app.isInitialized) return
        app = context.applicationContext
        store = Store(app)
        sounds = SoundPool.Builder().setMaxStreams(3).setAudioAttributes(
            AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
        ).build()
        // Referenced directly (not by name) so the release build's resource shrinker keeps every sound.
        val raw = mapOf(
            "bell_tick" to R.raw.bell_tick, "bell_start" to R.raw.bell_start, "bell_end" to R.raw.bell_end,
            "beep_tick" to R.raw.beep_tick, "beep_start" to R.raw.beep_start, "beep_end" to R.raw.beep_end,
            "marimba_tick" to R.raw.marimba_tick, "marimba_start" to R.raw.marimba_start, "marimba_end" to R.raw.marimba_end
        )
        for ((name, res) in raw) {
            try { ids[name] = sounds.load(app, res, 1) } catch (_: Exception) { /* a missing sound must never stop the app */ }
        }
        // Coming back after the app was closed or the phone restarted.
        store.pending()?.let { (sit, dnd) -> _phase.value = Phase.Complete(sit, dnd); return }
        store.paused()?.let { (start, planned, elapsed) -> _phase.value = Phase.Paused(planned, start, elapsed) }
    }

    fun play(kind: String, set: String = store.soundSet): Int =
        ids["${set}_$kind"]?.let { sounds.play(it, 1f, 1f, 1, 0, 1f) } ?: 0

    // A preview in progress: its sound streams and its delayed steps, so a new tap can stop it at once.
    private val previewStreams = mutableListOf<Int>()
    private val previewSteps = mutableListOf<Runnable>()

    fun stopPreview() {
        previewSteps.forEach { handler.removeCallbacks(it) }
        previewSteps.clear()
        previewStreams.forEach { sounds.stop(it) }
        previewStreams.clear()
    }

    /** tick, start, end of one set. Tapping another set stops this one first, so two previews never overlap. */
    fun preview(set: String) {
        stopPreview()
        previewStreams += play("tick", set)
        listOf(900L to "start", 2600L to "end").forEach { (at, kind) ->
            val step = Runnable { previewStreams += play(kind, set) }
            previewSteps += step
            handler.postDelayed(step, at)
        }
    }

    // ---- actions ----

    fun start(minutes: Int) {
        stopPreview()
        store.lastMinutes = minutes
        val cd = store.countdownSec
        _phase.value = Phase.Countdown(minutes * 60, System.currentTimeMillis(), SystemClock.elapsedRealtime() + cd * 1000L, cd, null)
        beginRunning()
    }

    fun cancelCountdown() {
        val p = _phase.value as? Phase.Countdown ?: return
        _phase.value = if (p.resumeElapsedMs != null) Phase.Paused(p.plannedSec, p.startMillis, p.resumeElapsedMs) else Phase.Idle
        stopRunning()
    }

    fun pause() {
        val p = _phase.value as? Phase.Sitting ?: return
        val e = p.elapsedMs()
        _phase.value = Phase.Paused(p.plannedSec, p.startMillis, e)
        store.savePaused(p.startMillis, p.plannedSec, e)
        stopRunning()
    }

    fun resume() {
        val p = _phase.value as? Phase.Paused ?: return
        val cd = store.countdownSec
        _phase.value = Phase.Countdown(p.plannedSec, p.startMillis, SystemClock.elapsedRealtime() + cd * 1000L, cd, p.elapsedMs)
        beginRunning()
    }

    /** ■ held for 1 s: no end sound. */
    fun endEarly() {
        val e = when (val p = _phase.value) {
            is Phase.Sitting -> p.elapsedMs()
            is Phase.Paused -> p.elapsedMs
            else -> return
        }
        val p = _phase.value
        val planned = if (p is Phase.Sitting) p.plannedSec else (p as Phase.Paused).plannedSec
        val start = if (p is Phase.Sitting) p.startMillis else (p as Phase.Paused).startMillis
        finish(planned, start, e, rang = false)
    }

    /** Leaving Ana (Home, another app, a call) pauses. A new sit's countdown is simply cancelled in the prototype. */
    fun onLeftApp() {
        when (val p = _phase.value) {
            is Phase.Sitting -> pause()
            is Phase.Countdown -> cancelCountdown().also { if (p.resumeElapsedMs != null) store.savePaused(p.startMillis, p.plannedSec, p.resumeElapsedMs) }
            else -> {}
        }
    }

    /** Swiping Ana away during a sit discards it; a sit waiting for Save stays. */
    fun onSwipedAway() {
        when (_phase.value) {
            is Phase.Countdown, is Phase.Sitting, is Phase.Paused -> { store.clearPaused(); _phase.value = Phase.Idle; stopRunning() }
            else -> {}
        }
    }

    fun save() {
        val p = _phase.value as? Phase.Complete ?: return
        store.add(p.sit)
        store.savePending(null, false)
        _phase.value = Phase.Idle
        dataVersion.value++
    }

    fun discard() {
        store.savePending(null, false)
        _phase.value = Phase.Idle
    }

    fun deleteSit(id: String) { store.delete(id); dataVersion.value++ }
    fun deleteAll() { store.deleteAll(); dataVersion.value++ }
    fun addSamples() { store.addSampleSits(); dataVersion.value++ }

    // ---- running ----

    private fun beginRunning() {
        lastTickSecond = -1
        store.clearPaused()
        app.startForegroundService(Intent(app, TimerService::class.java))
        handler.removeCallbacks(loop)
        handler.post(loop)
    }

    private fun stopRunning() {
        handler.removeCallbacks(loop)
        app.stopService(Intent(app, TimerService::class.java))
    }

    private val loop = object : Runnable {
        override fun run() {
            val now = SystemClock.elapsedRealtime()
            when (val p = _phase.value) {
                is Phase.Countdown -> {
                    val left = p.endsAt - now
                    if (left <= 0) {
                        play("start")
                        _phase.value = Phase.Sitting(p.plannedSec, p.startMillis, now, p.resumeElapsedMs ?: 0L)
                    } else {
                        val sec = ((left + 999) / 1000).toInt()
                        if (sec != lastTickSecond) { lastTickSecond = sec; play("tick") }
                    }
                }
                is Phase.Sitting -> if (p.elapsedMs(now) >= p.plannedSec * 1000L) {
                    finish(p.plannedSec, p.startMillis, p.plannedSec * 1000L, rang = true)
                    return
                }
                else -> return
            }
            handler.postDelayed(this, 100)
        }
    }

    private fun finish(plannedSec: Int, startMillis: Long, elapsedMs: Long, rang: Boolean) {
        stopRunning()
        store.clearPaused()
        val actual = (elapsedMs / 1000).toInt()
        if (actual < 60) { _phase.value = Phase.Idle; return }   // under a minute: discarded silently
        val dnd = rang && Alerts.dndBlocksAlarms(app)
        if (rang) play("end")
        val sit = Sit(UUID.randomUUID().toString(), startMillis, ZoneId.systemDefault().id, plannedSec, actual)
        store.savePending(sit, dnd)
        _phase.value = Phase.Complete(sit, dnd)
        if (rang) wakeAndShow()
    }

    /** The experiment: turn the screen on and show Complete over the lock screen, with no special permission. */
    @Suppress("DEPRECATION")
    private fun wakeAndShow() {
        try {
            val pm = app.getSystemService(PowerManager::class.java)
            pm.newWakeLock(PowerManager.FULL_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP or PowerManager.ON_AFTER_RELEASE, "ana:end")
                .acquire(10_000)
        } catch (_: Exception) {}
        try {
            app.startActivity(Intent(app, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT))
        } catch (_: Exception) {}
    }
}

object Alerts {
    fun alarmVolume(ctx: Context): Pair<Int, Int> {
        val am = ctx.getSystemService(AudioManager::class.java)
        return am.getStreamVolume(AudioManager.STREAM_ALARM) to am.getStreamMaxVolume(AudioManager.STREAM_ALARM)
    }

    /** Raises the alarm volume to about half and shows the system slider. */
    fun volumeUp(ctx: Context) {
        val am = ctx.getSystemService(AudioManager::class.java)
        try {
            am.setStreamVolume(AudioManager.STREAM_ALARM, (am.getStreamMaxVolume(AudioManager.STREAM_ALARM) + 1) / 2, AudioManager.FLAG_SHOW_UI)
            Engine.play("start")
        } catch (_: Exception) {
            ctx.startActivity(Intent(android.provider.Settings.ACTION_SOUND_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun showVolumeSlider(ctx: Context) {
        ctx.getSystemService(AudioManager::class.java)
            .adjustStreamVolume(AudioManager.STREAM_ALARM, AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI)
    }

    /** The second experiment: can an ordinary app tell that Do Not Disturb blocks alarms? */
    fun dndBlocksAlarms(ctx: Context): Boolean = try {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        when (nm.currentInterruptionFilter) {
            NotificationManager.INTERRUPTION_FILTER_NONE -> true
            NotificationManager.INTERRUPTION_FILTER_PRIORITY ->
                (nm.notificationPolicy.priorityCategories and NotificationManager.Policy.PRIORITY_CATEGORY_ALARMS) == 0
            else -> false
        }
    } catch (_: Exception) { false }

    fun dndDebug(ctx: Context): String = try {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        val f = nm.currentInterruptionFilter
        val cats = try { nm.notificationPolicy.priorityCategories.toString() } catch (e: Exception) { "policy error: ${e.javaClass.simpleName}" }
        "filter=$f categories=$cats"
    } catch (e: Exception) { "error: ${e.javaClass.simpleName}" }
}
