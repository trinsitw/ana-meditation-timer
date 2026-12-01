package com.cannygrind.ana.core

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/**
 * Every number on Stats (design 3.6), from the saved sits. Days and hours are local where each sit happened; totals are
 * summed in seconds and only rounded down when shown. Checked in full against the golden fixture (group G).
 */
class Stats(private val sits: List<Sit>) {
    data class Summary(val daysSat: Int, val ofDays: Int, val sec: Long)
    data class Run(val first: LocalDate, val last: LocalDate) { val days get() = (ChronoUnit.DAYS.between(first, last) + 1).toInt() }
    data class Bar(val label: String, val count: Int, val from: Int = 0, val to: Int = 0)
    data class Records(
        val longestSit: Sit,
        val bestDay: Pair<LocalDate, Long>,
        val bestWeek: Pair<LocalDate, Long>,      // the Monday
        val bestMonth: Pair<YearMonth, Long>,
        val longestStreak: Run,
    )

    /** Seconds sat per day. */
    private val byDay: Map<LocalDate, Long> = sits.groupBy { it.day }.mapValues { (_, l) -> l.sumOf { it.actualSec.toLong() } }

    val totalSec: Long = sits.sumOf { it.actualSec.toLong() }
    val firstDay: LocalDate? = byDay.keys.minOrNull()
    val days: Set<LocalDate> get() = byDay.keys

    fun streak(today: LocalDate) = Days.streak(byDay.keys, today)

    /** The longest run of days in a row; the latest one when two are as long. */
    fun bestStreak(): Run? {
        var best: Run? = null
        var start: LocalDate? = null
        var prev: LocalDate? = null
        for (d in byDay.keys.sorted()) {
            if (prev == null || d != prev.plusDays(1)) start = d
            val run = Run(start!!, d)
            if (best == null || run.days >= best.days) best = run
            prev = d
        }
        return best
    }

    /** Average minutes per day over the last 28 days, today included, rest days counted. */
    fun perDay28(today: LocalDate): Int =
        (today.minusDays(27).daysTo(today).sumOf { byDay[it] ?: 0L } / 60 / 28).toInt()

    /** `20 of 27 days · 8 h 49 min`: days so far in the current month, all days of a past one. */
    fun month(m: YearMonth, today: LocalDate): Summary {
        val end = if (YearMonth.from(today) == m) today else m.atEndOfMonth()
        return summary(m.atDay(1), end)
    }

    /** `98 of 331 days · 47 h`: days so far in the current year, all days of a past one. */
    fun year(y: Int, today: LocalDate): Summary {
        val end = if (today.year == y) today else LocalDate.of(y, 12, 31)
        return summary(LocalDate.of(y, 1, 1), end)
    }

    private fun summary(from: LocalDate, to: LocalDate): Summary {
        val range = from.daysTo(to)
        return Summary(range.count { it in byDay }, range.count(), range.sumOf { byDay[it] ?: 0L })
    }

    /** Seconds per week (Monday first) for the 12 weeks up to this one, oldest first. */
    fun last12Weeks(today: LocalDate): List<Pair<LocalDate, Long>> {
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        return (11 downTo 0).map { k ->
            val s = monday.minusWeeks(k.toLong())
            s to (0L..6L).sumOf { byDay[s.plusDays(it)] ?: 0L }
        }
    }

    /** Sits started in each hour of the day, where they happened. */
    fun byHour(): IntArray = IntArray(24).also { a -> sits.forEach { a[Days.hourOf(it.startWallMs, it.zone)]++ } }

    /**
     * How long you sit (owner, 1 Dec 2026): sits by the minutes actually sat (rounded down) in eleven fixed bars, the
     * default timer values and 240. Each bar holds the minutes above the bar before it, up to its own value: 16–20 in 20,
     * 91–120 in 120, 121–240 in 240. A 20-minute timer ended at 5 minutes counts in 5.
     */
    fun lengths(): List<Bar> {
        val n = IntArray(LENGTH_EDGES.size)
        sits.forEach { s -> n[LENGTH_EDGES.indexOfFirst { Days.minutes(s.actualSec) <= it }.takeIf { it >= 0 } ?: LENGTH_EDGES.lastIndex]++ }
        return LENGTH_EDGES.mapIndexed { i, e -> Bar("$e", n[i], (LENGTH_EDGES.getOrNull(i - 1) ?: 0) + 1, e) }
    }

    /** Longest sit, best day, week (from Monday) and month by time sat, longest streak; the earliest when tied. */
    fun records(): Records? {
        if (sits.isEmpty()) return null
        fun <K : Comparable<K>> best(m: Map<K, Long>) = m.entries.sortedBy { it.key }.maxBy { it.value }.let { it.key to it.value }
        val weeks = byDay.entries.groupBy({ it.key.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) }, { it.value }).mapValues { it.value.sum() }
        val months = byDay.entries.groupBy({ YearMonth.from(it.key) }, { it.value }).mapValues { it.value.sum() }
        return Records(sits.sortedBy { it.startWallMs }.maxBy { it.actualSec }, best(byDay), best(weeks), best(months), bestStreak()!!)
    }

    /** Seconds sat up to and including each day, from the first sit's day to today. */
    fun cumulative(today: LocalDate): List<Pair<LocalDate, Long>> {
        val first = firstDay ?: return emptyList()
        var acc = 0L
        return first.daysTo(today).map { d -> acc += byDay[d] ?: 0L; d to acc }
    }

    companion object {
        val LENGTH_EDGES = TimerButtons.DEFAULTS + TimerButtons.MAX

        /** `11 h 0 min`, rounded down to the minute. */
        fun hm(sec: Long, h: String, min: String) = "${sec / 3600} $h ${sec % 3600 / 60} $min"
    }
}

/** Days from one date to another, both included. */
fun LocalDate.daysTo(to: LocalDate): List<LocalDate> =
    generateSequence(this) { it.plusDays(1) }.takeWhile { !it.isAfter(to) }.toList()

private fun List<LocalDate>.sumOf(f: (LocalDate) -> Long): Long = fold(0L) { a, d -> a + f(d) }
