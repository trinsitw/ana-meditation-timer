package com.cannygrind.ana

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

/** One saved sit. startMillis is the moment the first countdown began; the day of the sit comes from it. */
data class Sit(val id: String, val startMillis: Long, val zone: String, val plannedSec: Int, val actualSec: Int) {
    val day: LocalDate get() = Instant.ofEpochMilli(startMillis).atZone(ZoneId.of(zone)).toLocalDate()
    val hour: Int get() = Instant.ofEpochMilli(startMillis).atZone(ZoneId.of(zone)).hour
    val minutes: Int get() = actualSec / 60
    val plannedMin: Int get() = plannedSec / 60
}

/** Prototype storage: everything in SharedPreferences as JSON. Good enough to play with; not the real app's design. */
class Store(context: Context) {
    private val p: SharedPreferences = context.getSharedPreferences("ana", Context.MODE_PRIVATE)

    var soundSet: String
        get() = p.getString("soundSet", "bell")!!
        set(v) = p.edit().putString("soundSet", v).apply()

    var countdownSec: Int
        get() = p.getInt("countdown", 10)
        set(v) = p.edit().putInt("countdown", v).apply()

    var lastMinutes: Int
        get() = p.getInt("last", 20)
        set(v) = p.edit().putInt("last", v).apply()

    var buttons: List<Int>
        get() = p.getString("buttons", null)?.split(",")?.mapNotNull { it.toIntOrNull() }?.takeIf { it.size == 10 } ?: DEFAULT_BUTTONS
        set(v) = p.edit().putString("buttons", v.sorted().joinToString(",")).apply()

    fun sits(): List<Sit> {
        val arr = JSONArray(p.getString("sits", "[]"))
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Sit(o.getString("id"), o.getLong("start"), o.getString("zone"), o.getInt("planned"), o.getInt("actual"))
        }.sortedByDescending { it.startMillis }
    }

    private fun write(list: List<Sit>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().put("id", it.id).put("start", it.startMillis).put("zone", it.zone)
                .put("planned", it.plannedSec).put("actual", it.actualSec))
        }
        p.edit().putString("sits", arr.toString()).apply()
    }

    fun add(sit: Sit) = write(sits() + sit)
    fun delete(id: String) = write(sits().filter { it.id != id })
    fun deleteAll() = write(emptyList())

    /** Prototype only: about 70 days of made-up sits, so Stats has something to show. */
    fun addSampleSits() {
        val zone = ZoneId.systemDefault()
        val rnd = java.util.Random(7)
        val list = sits().toMutableList()
        val taken = list.map { it.startMillis }.toHashSet() // pressing the button twice adds nothing new
        val today = LocalDate.now(zone)
        for (back in 70 downTo 1) {
            val day = today.minusDays(back.toLong())
            if (rnd.nextInt(10) < 2) continue
            val morning = day.atTime(5 + rnd.nextInt(2), rnd.nextInt(60)).atZone(zone).toInstant().toEpochMilli()
            val planned = listOf(10, 15, 20, 20, 20, 30, 30, 45)[rnd.nextInt(8)]
            val actual = if (rnd.nextInt(8) == 0) planned * 60 - 60 * (1 + rnd.nextInt(5)) else planned * 60
            if (taken.add(morning)) list += Sit(UUID.randomUUID().toString(), morning, zone.id, planned * 60, actual)
            if (rnd.nextInt(3) == 0) {
                val evening = day.atTime(20 + rnd.nextInt(2), rnd.nextInt(60)).atZone(zone).toInstant().toEpochMilli()
                if (taken.add(evening)) list += Sit(UUID.randomUUID().toString(), evening, zone.id, 15 * 60, 15 * 60)
            }
        }
        write(list)
    }

    // A sit waiting for Save or Discard survives the app being closed or the phone restarting.
    fun savePending(s: Sit?, dndSilenced: Boolean) {
        if (s == null) p.edit().remove("pending").apply()
        else p.edit().putString("pending", JSONObject().put("id", s.id).put("start", s.startMillis).put("zone", s.zone)
            .put("planned", s.plannedSec).put("actual", s.actualSec).put("dnd", dndSilenced).toString()).apply()
    }

    fun pending(): Pair<Sit, Boolean>? = p.getString("pending", null)?.let {
        val o = JSONObject(it)
        Sit(o.getString("id"), o.getLong("start"), o.getString("zone"), o.getInt("planned"), o.getInt("actual")) to o.optBoolean("dnd")
    }

    // A paused sit (left the app, or the phone restarted) also survives.
    fun savePaused(startMillis: Long, plannedSec: Int, elapsedMs: Long) =
        p.edit().putString("paused", JSONObject().put("start", startMillis).put("planned", plannedSec).put("elapsed", elapsedMs).toString()).apply()

    fun clearPaused() = p.edit().remove("paused").apply()

    fun paused(): Triple<Long, Int, Long>? = p.getString("paused", null)?.let {
        val o = JSONObject(it)
        Triple(o.getLong("start"), o.getInt("planned"), o.getLong("elapsed"))
    }

    companion object {
        val DEFAULT_BUTTONS = listOf(5, 10, 15, 20, 25, 30, 45, 60, 90, 120)
    }
}
