package com.cannygrind.ana.core

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/** A saved sit (design section 5): start (UTC epoch ms) with the time zone where it happened, planned and actual seconds. */
data class Sit(val id: String, val startWallMs: Long, val zone: String, val plannedSec: Int, val actualSec: Int) {
    val day: LocalDate get() = Days.dayOf(startWallMs, zone)
}

/** The ten timer buttons (design 3.2): 1 to 240 minutes, duplicates allowed, always in ascending order. */
object TimerButtons {
    val DEFAULTS = listOf(5, 10, 15, 20, 25, 30, 45, 60, 90, 120)
    const val MIN = 1
    const val MAX = 240

    fun step(v: Int, by: Int) = (v + by).coerceIn(MIN, MAX)

    fun edit(buttons: List<Int>, index: Int, value: Int): List<Int> =
        buttons.toMutableList().also { it[index] = value.coerceIn(MIN, MAX) }.sorted()

    fun encode(buttons: List<Int>) = buttons.joinToString(",")

    fun decode(s: String?): List<Int> {
        val l = s?.split(",")?.map { it.trim().toIntOrNull() ?: return DEFAULTS } ?: return DEFAULTS
        return if (l.size == 10 && l.all { it in MIN..MAX }) l.sorted() else DEFAULTS
    }
}

/** History (design 3.7) and its calendar sheet. */
object History {
    class Day(val date: LocalDate, val sits: List<Sit>)

    /** Dates newest first; the sits within a date in the order they happened. */
    fun group(sits: List<Sit>): List<Day> =
        sits.groupBy { it.day }.toSortedMap(reverseOrder()).map { (d, l) -> Day(d, l.sortedBy { it.startWallMs }) }

    /** Start time in the zone where the sit happened. */
    fun time(s: Sit): String = Instant.ofEpochMilli(s.startWallMs).atZone(ZoneId.of(s.zone)).let { "%02d:%02d".format(it.hour, it.minute) }

    /** Minutes sat, and the planned minutes when the sit was ended early (`9 / 20`). */
    fun minutes(s: Sit): Pair<Int, Int?> = Days.minutes(s.actualSec) to (s.plannedSec / 60).takeIf { s.actualSec < s.plannedSec }

    /** The calendar's four gold shades by minutes sat: 1–14, 15–29, 30–44, 45+ (0 = no sit). */
    fun shade(minutes: Int) = when { minutes >= 45 -> 4; minutes >= 30 -> 3; minutes >= 15 -> 2; minutes > 0 -> 1; else -> 0 }

    /** Minutes sat per day, summed in seconds first. */
    fun minutesByDay(sits: List<Sit>): Map<LocalDate, Int> =
        sits.groupBy { it.day }.mapValues { (_, l) -> Days.minutes(l.sumOf { it.actualSec }) }

    fun firstMonth(sits: List<Sit>): YearMonth? = sits.minOfOrNull { it.day }?.let { YearMonth.from(it) }

    /** A month as calendar cells, weeks starting on Monday; null for the blanks before the 1st. */
    fun monthCells(m: YearMonth): List<LocalDate?> =
        List(m.atDay(1).dayOfWeek.value - 1) { null } + (1..m.lengthOfMonth()).map { m.atDay(it) }
}

/** Complete's two tiles (design 3.5). */
object Tiles {
    fun hours(totalSec: Long) = totalSec / 3600

    /** `+0.3` for a 20-minute sit; nothing when the sit adds less than 0.05 h (no `+0.0`). */
    fun hoursDelta(sec: Int): String = "+%.1f".format(java.util.Locale.ROOT, sec / 3600.0).takeIf { it != "+0.0" } ?: ""

    /** The streak before and after a sit on [sitDay] joins the saved days. */
    fun streaks(saved: Set<LocalDate>, sitDay: LocalDate, today: LocalDate) =
        Days.streak(saved, today) to Days.streak(saved + sitDay, today)
}
