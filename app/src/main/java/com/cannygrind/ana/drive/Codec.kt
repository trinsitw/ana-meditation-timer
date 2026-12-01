package com.cannygrind.ana.drive

import com.cannygrind.ana.core.LogFile
import com.cannygrind.ana.core.Settings
import com.cannygrind.ana.core.Sit
import com.cannygrind.ana.core.Stamped
import com.cannygrind.ana.core.TimerButtons
import org.json.JSONArray
import org.json.JSONObject

/** `ana.json` (design 6): logbookId and resetAt, sessions, deleted markers, the synced settings. Version 1. */
object Codec {
    fun write(f: LogFile): String = JSONObject()
        .put("v", 1)
        .put("logbookId", f.logbookId)
        .put("resetAt", f.resetAt)
        .put("sessions", JSONArray().apply {
            f.sessions.forEach { put(JSONObject().put("id", it.id).put("start", it.startWallMs).put("zone", it.zone).put("planned", it.plannedSec).put("actual", it.actualSec)) }
        })
        .put("deleted", JSONObject().apply { f.deleted.forEach { (id, at) -> put(id, at) } })
        .put("settings", JSONObject()
            .put("countdown", JSONObject().put("v", f.settings.countdown.value).put("at", f.settings.countdown.at))
            .put("last", JSONObject().put("v", f.settings.last.value).put("at", f.settings.last.at))
            .put("buttons", JSONObject().put("v", JSONArray(f.settings.buttons.value)).put("at", f.settings.buttons.at)))
        .toString()

    fun read(text: String): LogFile {
        val o = JSONObject(text)
        val ss = o.optJSONArray("sessions") ?: JSONArray()
        val sessions = (0 until ss.length()).map { i ->
            val s = ss.getJSONObject(i)
            Sit(s.getString("id"), s.getLong("start"), s.getString("zone"), s.getInt("planned"), s.getInt("actual"))
        }
        val d = o.optJSONObject("deleted") ?: JSONObject()
        val deleted = d.keys().asSequence().associateWith { d.getLong(it) }
        val st = o.optJSONObject("settings") ?: JSONObject()
        fun int(k: String, def: Int) = st.optJSONObject(k)?.let { Stamped(it.optInt("v", def), it.optLong("at")) } ?: Stamped(def, 0L)
        val buttons = st.optJSONObject("buttons")?.let { b ->
            val a = b.optJSONArray("v")
            val l = (0 until (a?.length() ?: 0)).map { a!!.getInt(it) }
            Stamped(if (l.size == 10) l else TimerButtons.DEFAULTS, if (l.size == 10) b.optLong("at") else 0L)
        } ?: Stamped(TimerButtons.DEFAULTS, 0L)
        return LogFile(o.getString("logbookId"), o.optLong("resetAt"), sessions, deleted, Settings(int("countdown", 10), int("last", 20), buttons))
    }
}
