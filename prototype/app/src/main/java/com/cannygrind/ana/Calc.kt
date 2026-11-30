package com.cannygrind.ana

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** Stats rules from docs/design.md section 5. Today is passed in, never read inside. */
object Calc {
    fun minutesByDay(sits: List<Sit>): Map<LocalDate, Int> =
        sits.groupBy { it.day }.mapValues { (_, v) -> v.sumOf { it.actualSec } / 60 }

    /** Today is not missed until it is over: with sits up to yesterday the streak keeps its count. */
    fun streak(days: Set<LocalDate>, today: LocalDate): Int {
        var d = if (today in days) today else today.minusDays(1)
        var n = 0
        while (d in days) { n++; d = d.minusDays(1) }
        return n
    }

    fun bestStreak(days: Set<LocalDate>): Int {
        var best = 0
        for (d in days) if (d.minusDays(1) !in days) {
            var n = 0; var x = d
            while (x in days) { n++; x = x.plusDays(1) }
            best = maxOf(best, n)
        }
        return best
    }

    fun totalSec(sits: List<Sit>) = sits.sumOf { it.actualSec.toLong() }

    /** Average minutes per day over the last 28 days, rest days included. */
    fun avg28(sits: List<Sit>, today: LocalDate): Int {
        val from = today.minusDays(27)
        return (sits.filter { it.day in from..today }.sumOf { it.actualSec } / 60) / 28
    }

    fun level(min: Int) = when { min <= 0 -> 0; min < 15 -> 1; min < 30 -> 2; min < 45 -> 3; else -> 4 }

    /** Hours per week for the last 12 weeks (Monday to Sunday), oldest first. */
    fun last12Weeks(sits: List<Sit>, today: LocalDate): List<Pair<LocalDate, Double>> {
        val thisMonday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        return (11 downTo 0).map { w ->
            val start = thisMonday.minusWeeks(w.toLong())
            val end = start.plusDays(6)
            start to sits.filter { it.day in start..end }.sumOf { it.actualSec } / 3600.0
        }
    }

    fun sitsByHour(sits: List<Sit>): IntArray = IntArray(24).also { a -> sits.forEach { a[it.hour]++ } }

    fun hm(sec: Long): String {
        val m = sec / 60
        return if (m >= 60) "${m / 60} ${tr("h", "ชม.")} ${m % 60} ${tr("min", "นาที")}" else "$m ${tr("min", "นาที")}"
    }
}
