package com.cannygrind.ana.core

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

/** Group G in full: every stat against the golden fixture (docs/test_fixtures), made outside the app. */
class StatsTest {
    private val dir = File(System.getProperty("ana.fixtures"))
    private val sits = Fixture.parse(File(dir, "golden_sits.csv").readText()).map {
        Sit(it.id, Instant.parse(it.startUtc).toEpochMilli(), it.zone, it.plannedSec, it.actualSec)
    }
    private val exp = JSONObject(File(dir, "golden_expected.json").readText())
    private val today = LocalDate.of(2026, 11, 27)
    private val st = Stats(sits)

    @Test fun `G-01 G-02 sits and total`() {
        assertEquals(133, sits.size)
        assertEquals(171_127L, st.totalSec)
        assertEquals(47L, Tiles.hours(st.totalSec))
    }

    @Test fun `G-06 best streak`() {
        assertEquals(31, st.bestStreak()?.days)
    }

    @Test fun `G-07 per day over 28 days, rest days counted`() {
        assertEquals(24, st.perDay28(today))
    }

    @Test fun `G-08 G-09 month summaries`() {
        val nov = st.month(YearMonth.of(2026, 11), today)
        assertEquals(25, nov.daysSat); assertEquals(27, nov.ofDays); assertEquals(660L, nov.sec / 60)
        val oct = st.month(YearMonth.of(2026, 10), today)
        assertEquals(28, oct.daysSat); assertEquals(31, oct.ofDays); assertEquals(924L, oct.sec / 60)
        assertEquals("11 h", Stats.duration(nov.sec, "h", "min"))            // never a zero part
        assertEquals("15 h 24 min", Stats.duration(oct.sec, "h", "min"))
    }

    @Test fun `G-10 October day levels, relative to the usual day`() {
        val want = exp.getJSONObject("oct_levels")
        val mins = History.minutesByDay(sits)
        val sh = History.Shades.of(sits)
        assertEquals(exp.getDouble("usual_day_minutes"), sh.usual, 0.0)
        for (d in 1..31) assertEquals("Oct $d", want.getInt("$d"), sh.level(mins[LocalDate.of(2026, 10, d)] ?: 0))
    }

    @Test fun `G-10 a steady short sitter sees their usual days bright`() {
        val steady = (1..30).map { Sit("s$it", it * 86_400_000L, "UTC", 600, 600) }   // 10 minutes every day
        assertEquals(3, History.Shades.of(steady).level(10))
        assertEquals(0, History.Shades.of(emptyList<Sit>()).level(0))
    }

    @Test fun `G-11 to G-15 edge sits`() {
        val byId = sits.associateBy { it.id }
        assertEquals(LocalDate.of(2026, 10, 20), byId["edge-midnight"]!!.day)
        assertEquals(LocalDate.of(2026, 10, 21), byId["edge-across"]!!.day)
        assertEquals(20 to null, History.minutes(byId["edge-seconds"]!!))
        assertEquals(9 to 20, History.minutes(byId["edge-early"]!!))
        assertEquals(9, Days.hourOf(byId["edge-tokyo"]!!.startWallMs, "Asia/Tokyo"))
    }

    @Test fun `G-16 time sat by day, week and month, from the first sit to today`() {
        val want = exp.getJSONObject("periods")
        for (span in Stats.Span.entries) {
            val w = want.getJSONObject(span.name.lowercase())
            val got = st.periods(span, today)
            assertEquals(span.name, LocalDate.parse(w.getString("first")), got.first().start)
            assertEquals(span.name, w.getInt("count"), got.size)
            assertEquals(span.name, w.getInt("empty"), got.count { it.sec == 0L })
            assertEquals(span.name, w.getLong("sum_sec"), got.sumOf { it.sec })
            val last3 = w.getJSONArray("last3_sec")
            assertEquals(span.name, (0 until 3).map { last3.getLong(it) }, got.takeLast(3).map { it.sec })
            assertEquals(span.name, Stats.Axis(w.getInt("axis_top"), w.getInt("axis_step")), Stats.axis(span, got))
        }
        assertEquals(today, st.periods(Stats.Span.Day, today).last().start)                       // today on the right
        assertEquals(LocalDate.of(2026, 11, 23), st.periods(Stats.Span.Week, today).last().start)  // this week's Monday
        assertEquals(LocalDate.of(2026, 11, 1), st.periods(Stats.Span.Month, today).last().start)
    }

    @Test fun `G-16a the axis - tiny and empty histories still get a step, values in the span unit`() {
        val tiny = Stats(listOf(Sit("t", 0L, "UTC", 120, 120)))          // 2 minutes on 1 Jan 1970
        val d = LocalDate.of(1970, 1, 3)
        assertEquals(Stats.Axis(5, 5), Stats.axis(Stats.Span.Day, tiny.periods(Stats.Span.Day, d)))
        assertEquals(Stats.Axis(1, 1), Stats.axis(Stats.Span.Week, tiny.periods(Stats.Span.Week, d)))
        assertEquals(listOf(120L, 0L, 0L), tiny.periods(Stats.Span.Day, d).map { it.sec })
        assertEquals(emptyList<Stats.Period>(), Stats(emptyList()).periods(Stats.Span.Day, d))
        assertEquals(Stats.Axis(5, 5), Stats.axis(Stats.Span.Day, emptyList()))
        assertEquals(20.0, Stats.Span.Day.value(1200), 0.0)                // minutes
        assertEquals(2.5, Stats.Span.Week.value(9000), 0.0)                // hours
        // A long day: 4 hours needs the 60-minute step (five steps of 30 reach only 150).
        val long = Stats(listOf(Sit("l", 0L, "UTC", 14400, 14400)))
        assertEquals(Stats.Axis(240, 60), Stats.axis(Stats.Span.Day, long.periods(Stats.Span.Day, LocalDate.of(1970, 1, 1))))
    }

    @Test fun `G-21 short durations - no zero part (owner, 4 Dec 2026)`() {
        assertEquals("45 min", Stats.duration(45 * 60L + 59, "h", "min"))
        assertEquals("1 h", Stats.duration(3600L + 59, "h", "min"))
        assertEquals("1 h 15 min", Stats.duration(4500L, "h", "min"))
        assertEquals("11 h", Stats.duration(39_600L, "h", "min"))
        assertEquals("0 min", Stats.duration(0L, "h", "min"))
    }

    @Test fun `G-17 year 2026`() {
        val y = st.year(2026, today)
        assertEquals(98, y.daysSat); assertEquals(331, y.ofDays); assertEquals(47L, y.sec / 3600)
        assertEquals(365, st.year(2025, today).ofDays)   // a past year counts all its days
    }

    @Test fun `G-18 when you sit`() {
        val want = exp.getJSONArray("sits_by_hour")
        assertEquals((0 until 24).map { want.getInt(it) }, st.byHour().toList())
    }

    @Test fun `G-19 how long you sit, eleven fixed bars by minutes sat`() {
        val want = exp.getJSONObject("minutes_sat_bars")
        assertEquals(Stats.LENGTH_EDGES.map { "$it" to want.getInt("$it") }, st.lengths().map { it.label to it.count })
    }

    @Test fun `G-19 minutes sat, not the timer, and odd values fall into the bar at or above them`() {
        // A 20-minute timer ended at 5 minutes counts in 5; 20 min 59 s counts in 20.
        val early = Stats(listOf(Sit("e", 0, "UTC", 1200, 300), Sit("f", 0, "UTC", 1200, 1259))).lengths()
        assertEquals(1, early[0].count); assertEquals(1, early[3].count)
        val odd = listOf(1, 5, 6, 17, 28, 37, 46, 61, 91, 240).mapIndexed { i, m -> Sit("o$i", 0, "UTC", 240 * 60, m * 60) }
        assertEquals(listOf(2, 1, 0, 1, 0, 1, 1, 1, 1, 1, 1), Stats(odd).lengths().map { it.count })
        val bars = Stats(emptyList()).lengths()
        assertEquals(11, bars.size)
        assertEquals(16 to 20, bars[3].from to bars[3].to)
        assertEquals(121 to 240, bars[10].from to bars[10].to)
    }

    @Test fun `G-20 records`() {
        val r = st.records()!!
        assertEquals("edge-longest", r.longestSit.id); assertEquals(120, r.longestSit.actualSec / 60)
        assertEquals(LocalDate.of(2026, 10, 22), r.bestDay.first); assertEquals(140L, r.bestDay.second / 60)
        assertEquals(LocalDate.of(2026, 10, 19), r.bestWeek.first); assertEquals(358L, r.bestWeek.second / 60)
        assertEquals(YearMonth.of(2026, 10), r.bestMonth.first); assertEquals(924L, r.bestMonth.second / 60)
        assertEquals(31, r.longestStreak.days)
    }

    @Test fun `G-21 first sit and the cumulative line`() {
        assertEquals(LocalDate.of(2026, 8, 11), st.firstDay)
        val c = st.cumulative(today)
        assertEquals(LocalDate.of(2026, 8, 11), c.first().first)
        assertEquals(today, c.last().first)
        assertEquals(171_127L, c.last().second)
        assertEquals(c.size.toLong(), java.time.temporal.ChronoUnit.DAYS.between(LocalDate.of(2026, 8, 11), today) + 1)
    }

    @Test fun `ST-09 empty`() {
        val e = Stats(emptyList())
        assertEquals(0L, e.totalSec); assertEquals(0, e.perDay28(today)); assertEquals(null, e.bestStreak())
        assertEquals(Stats.Summary(0, 27, 0), e.month(YearMonth.of(2026, 11), today))
        assertEquals(null, e.records())
        assertEquals(emptyList<Pair<LocalDate, Long>>(), e.cumulative(today))
    }
}
