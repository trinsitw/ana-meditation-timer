package com.cannygrind.ana

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import com.cannygrind.ana.core.PendingSit
import com.cannygrind.ana.core.SitState
import com.cannygrind.ana.core.TimerButtons
import org.json.JSONObject

/**
 * Settings and the state of a sit, kept in SharedPreferences and written at once (commit), so a sit survives Ana
 * being closed or the phone restarting (design 4b). Saved sits live in Room ([AnaDb]).
 */
class Store(context: Context) {
    private val p = context.getSharedPreferences("ana", Context.MODE_PRIVATE)
    private val resolver = context.contentResolver

    var soundSet: String
        get() = p.getString("soundSet", "bell")!!
        set(v) { p.edit().putString("soundSet", v).apply() }

    var countdownSec: Int
        get() = p.getInt("countdown", 10)
        set(v) { p.edit().putInt("countdown", v).apply() }

    var lastMinutes: Int
        get() = p.getInt("last", 20)
        set(v) { p.edit().putInt("last", v).apply() }

    /** The ten timer buttons, ascending (design 3.2). */
    var buttons: List<Int>
        get() = TimerButtons.decode(p.getString("buttons", null))
        set(v) { p.edit().putString("buttons", TimerButtons.encode(v.sorted())).apply() }

    /** The moment of the last Delete all history, for sync (design 6); 0 = never. */
    var resetAt: Long
        get() = p.getLong("resetAt", 0)
        set(v) { p.edit().putLong("resetAt", v).apply() }

    /** The phone's boot count: tells a phone restart apart from Android closing Ana. */
    fun bootCount(): Int = try { Settings.Global.getInt(resolver, Settings.Global.BOOT_COUNT) } catch (_: Exception) { -1 }

    @SuppressLint("ApplySharedPref")
    fun saveState(s: SitState, elapsedMs: Long) {
        p.edit().putString("state", encode(s)).putLong("savedElapsed", elapsedMs).putInt("boot", bootCount()).commit()
    }

    /** The saved state, whether this is the same boot, and the time sat when it was last saved. */
    fun loadState(): Triple<SitState, Boolean, Long> {
        val s = p.getString("state", null)?.let { decode(it) } ?: SitState.Idle
        return Triple(s, p.getInt("boot", -2) == bootCount(), p.getLong("savedElapsed", 0))
    }

    private fun encode(s: SitState): String = JSONObject().apply {
        when (s) {
            SitState.Idle -> put("k", "idle")
            is SitState.Countdown -> put("k", "countdown").put("planned", s.plannedSec).put("start", s.startWallMs).put("zone", s.zone)
                .put("ends", s.endsAtMono).put("total", s.totalSec).put("resume", s.resumeElapsedMs ?: -1L)
            is SitState.Sitting -> put("k", "sitting").put("planned", s.plannedSec).put("start", s.startWallMs).put("zone", s.zone)
                .put("since", s.runningSinceMono).put("before", s.elapsedBeforeMs)
            is SitState.Paused -> put("k", "paused").put("planned", s.plannedSec).put("start", s.startWallMs).put("zone", s.zone)
                .put("elapsed", s.elapsedMs)
            is SitState.Complete -> put("k", "complete").put("id", s.sit.id).put("start", s.sit.startWallMs).put("zone", s.sit.zone)
                .put("planned", s.sit.plannedSec).put("actual", s.sit.actualSec).put("dnd", s.dndSilenced)
        }
    }.toString()

    private fun decode(t: String): SitState = try {
        val o = JSONObject(t)
        when (o.getString("k")) {
            "countdown" -> SitState.Countdown(o.getInt("planned"), o.getLong("start"), o.getString("zone"), o.getLong("ends"),
                o.getInt("total"), o.getLong("resume").takeIf { it >= 0 })
            "sitting" -> SitState.Sitting(o.getInt("planned"), o.getLong("start"), o.getString("zone"), o.getLong("since"), o.getLong("before"))
            "paused" -> SitState.Paused(o.getInt("planned"), o.getLong("start"), o.getString("zone"), o.getLong("elapsed"))
            "complete" -> SitState.Complete(PendingSit(o.getString("id"), o.getLong("start"), o.getString("zone"), o.getInt("planned"),
                o.getInt("actual")), o.getBoolean("dnd"))
            else -> SitState.Idle
        }
    } catch (_: Exception) { SitState.Idle }
}
