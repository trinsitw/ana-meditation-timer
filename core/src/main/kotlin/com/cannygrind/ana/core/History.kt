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

    /**
     * The calendar's four gold shades (Stats' month and Year, History's date sheet), relative to the user's usual day
     * (owner, 1 Dec 2026): the median of the minutes sat on every day with a sit. Under half of it 1, under it 2, under
     * 1.5 times it 3, else 4; 0 = no sit. A steady sitter's usual days are bright, however short. Taken over the whole
     * history, the usual day moves slowly, so past days keep their shade.
     */
    class Shades(val usual: Double) {
        fun level(minutes: Int) = when {
            minutes <= 0 -> 0
            minutes * 2 < usual -> 1
            minutes < usual -> 2
            minutes * 2 < usual * 3 -> 3
            else -> 4
        }

        companion object {
            @JvmName("ofMinutes") fun of(dayMinutes: List<Int>): Shades {
                val m = dayMinutes.filter { it > 0 }.sorted()
                return Shades(if (m.isEmpty()) 1.0 else (m[m.size / 2] + m[(m.size - 1) / 2]) / 2.0)
            }

            fun of(sits: List<Sit>): Shades = of(minutesByDay(sits).values.toList())
        }
    }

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

    /** What this sit adds to total hours, in whole minutes: `20` shows as `(+20 min)`. */
    fun minutesAdded(sec: Int) = Days.minutes(sec)

    /** The streak before and after a sit on [sitDay] joins the saved days. */
    fun streaks(saved: Set<LocalDate>, sitDay: LocalDate, today: LocalDate) =
        Days.streak(saved, today) to Days.streak(saved + sitDay, today)
}
