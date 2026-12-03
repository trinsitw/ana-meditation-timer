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

    /** Time sat by day, week or month (design 3.6.3); weeks start on Monday. */
    enum class Span(private val unitSec: Int, val steps: List<Int>) {
        Day(60, listOf(5, 10, 15, 30, 60, 120)),                      // minutes
        Week(3600, listOf(1, 2, 5, 10, 20, 50, 100, 200)),            // hours
        Month(3600, listOf(1, 2, 5, 10, 20, 50, 100, 200));

        /** Seconds in this span's unit: minutes for days, hours for weeks and months. */
        fun value(sec: Long): Double = sec.toDouble() / unitSec

        fun start(d: LocalDate): LocalDate = when (this) {
            Day -> d
            Week -> d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            Month -> d.withDayOfMonth(1)
        }

        fun next(d: LocalDate): LocalDate = when (this) { Day -> d.plusDays(1); Week -> d.plusWeeks(1); Month -> d.plusMonths(1) }
    }

    data class Period(val start: LocalDate, val sec: Long)

    /** The vertical axis, in the span's unit: from 0 to [top] in steps of [step]. */
    data class Axis(val top: Int, val step: Int)

    /** Every period from the first sit's to today's, oldest first, those without sits included; empty with no sits. */
    fun periods(span: Span, today: LocalDate): List<Period> {
        val first = firstDay ?: return emptyList()
        val sums = HashMap<LocalDate, Long>()
        byDay.forEach { (d, sec) -> if (d <= today) sums.merge(span.start(d), sec, Long::plus) }
        val out = mutableListOf<Period>()
        var k = span.start(first)
        val end = span.start(today)
        while (k <= end) { out += Period(k, sums[k] ?: 0L); k = span.next(k) }
        return out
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

        /** `45 min`, `1 h`, `1 h 15 min`: rounded down to the minute, never a zero part (owner, 4 Dec 2026). */
        fun duration(sec: Long, h: String, min: String): String {
            val hours = sec / 3600; val mins = sec % 3600 / 60
            return when { hours == 0L -> "$mins $min"; mins == 0L -> "$hours $h"; else -> "$hours $h $mins $min" }
        }

        /**
         * One axis for the whole history of a span (owner, 2 Dec 2026), so it never changes while scrolling: the
         * smallest round step whose five steps reach the tallest bar, and the top the next step at or above it.
         */
        fun axis(span: Span, periods: List<Period>): Axis {
            val max = span.value(periods.maxOfOrNull { it.sec } ?: 0L)
            val step = span.steps.firstOrNull { it * 5 >= max } ?: span.steps.last()
            val top = maxOf(step, (kotlin.math.ceil(max / step) * step).toInt())
            return Axis(top, step)
        }
    }
}

/** Days from one date to another, both included. */
fun LocalDate.daysTo(to: LocalDate): List<LocalDate> =
    generateSequence(this) { it.plusDays(1) }.takeWhile { !it.isAfter(to) }.toList()

private fun List<LocalDate>.sumOf(f: (LocalDate) -> Long): Long = fold(0L) { a, d -> a + f(d) }
