package com.cannygrind.ana.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime

/** Stage 2 rules: timer buttons (T), History (H), Complete's tiles (E-08 to E-11). */
class Stage2Test {
    private val bkk = "Asia/Bangkok"
    private fun wall(d: Int, h: Int, mi: Int, zone: String = bkk, mo: Int = 11) =
        ZonedDateTime.of(2026, mo, d, h, mi, 0, 0, ZoneId.of(zone)).toInstant().toEpochMilli()
    private fun sit(id: String, d: Int, h: Int, mi: Int, planned: Int, actual: Int = planned, zone: String = bkk, mo: Int = 11) =
        Sit(id, wall(d, h, mi, zone, mo), zone, planned * 60, actual * 60)

    // ---- T ----

    @Test fun `T-01 the ten defaults`() {
        assertEquals(listOf(5, 10, 15, 20, 25, 30, 45, 60, 90, 120), TimerButtons.DEFAULTS)
    }

    @Test fun `T-03 editing re-sorts the buttons`() {
        val after = TimerButtons.edit(TimerButtons.DEFAULTS, 6, 48)   // 45 is the seventh button
        assertEquals(listOf(5, 10, 15, 20, 25, 30, 48, 60, 90, 120), after)
        assertEquals(listOf(5, 10, 15, 20, 25, 30, 60, 90, 120, 121), TimerButtons.edit(TimerButtons.DEFAULTS, 6, 121))
    }

    @Test fun `T-04 one to two hundred and forty`() {
        assertEquals(1, TimerButtons.step(1, -1))
        assertEquals(240, TimerButtons.step(240, +1))
        assertEquals(41, TimerButtons.step(40, +1))
        assertEquals(240, TimerButtons.edit(TimerButtons.DEFAULTS, 0, 999).last())
    }

    @Test fun `T-06 duplicates are allowed`() {
        val after = TimerButtons.edit(TimerButtons.DEFAULTS, 0, 20)
        assertEquals(listOf(10, 15, 20, 20, 25, 30, 45, 60, 90, 120), after)
    }

    @Test fun `T-07 stored as text and read back, anything broken falls back to the defaults`() {
        val l = listOf(3, 20, 20, 240, 1, 7, 8, 9, 10, 11)
        assertEquals(l.sorted(), TimerButtons.decode(TimerButtons.encode(l)))
        assertEquals(TimerButtons.DEFAULTS, TimerButtons.decode(null))
        assertEquals(TimerButtons.DEFAULTS, TimerButtons.decode("1,2,x"))
        assertEquals(TimerButtons.DEFAULTS, TimerButtons.decode("1,2,3"))
    }

    // ---- H ----

    @Test fun `H-01 dates newest first, sits within a date earliest first`() {
        val sits = listOf(sit("a", 25, 5, 30, 20), sit("b", 26, 21, 10, 20, 14), sit("c", 26, 5, 45, 30), sit("d", 27, 5, 30, 20))
        val g = History.group(sits)
        assertEquals(listOf(LocalDate.of(2026, 11, 27), LocalDate.of(2026, 11, 26), LocalDate.of(2026, 11, 25)), g.map { it.date })
        assertEquals(listOf("c", "b"), g[1].sits.map { it.id })
    }

    @Test fun `H-01 a sit counts on the day where it happened`() {
        // 23:30 in Tokyo on the 26th is 21:30 in Bangkok: still the 26th, at 23:30 on the row.
        val tokyo = sit("t", 26, 23, 30, 20, zone = "Asia/Tokyo")
        val g = History.group(listOf(tokyo))
        assertEquals(LocalDate.of(2026, 11, 26), g[0].date)
        assertEquals("23:30", History.time(tokyo))
    }

    @Test fun `H-02 the row shows start time and minutes, 9 slash 20 when ended early`() {
        assertEquals("05:30", History.time(sit("a", 25, 5, 30, 20)))
        assertEquals(20 to null, History.minutes(sit("a", 25, 5, 30, 20)))
        assertEquals(9 to 20, History.minutes(Sit("e", 0, bkk, 1200, 9 * 60 + 59)))
        // Ended early by less than a whole minute still reads as the full count, with the planned minutes after it.
        assertEquals(19 to 20, History.minutes(Sit("e", 0, bkk, 1200, 1199)))
    }

    @Test fun `H-04 the calendar shades and which months it reaches`() {
        // Relative to the usual day: here a median of 20 minutes, so under 10 is 1, under 20 is 2, under 30 is 3, 30 on is 4.
        val sh = History.Shades.of(listOf(10, 20, 20, 30, 40))
        assertEquals(20.0, sh.usual, 0.0)
        assertEquals(listOf(0, 1, 2, 2, 3, 3, 4, 4), listOf(0, 9, 10, 19, 20, 29, 30, 120).map { sh.level(it) })
        val sits = listOf(sit("a", 2, 6, 0, 20, mo = 9), sit("b", 2, 18, 0, 10, mo = 9), sit("c", 27, 5, 30, 20))
        val m = History.minutesByDay(sits)
        assertEquals(30, m[LocalDate.of(2026, 9, 2)])
        assertEquals(20, m[LocalDate.of(2026, 11, 27)])
        assertEquals(YearMonth.of(2026, 9), History.firstMonth(sits))
        assertEquals(null, History.firstMonth(emptyList()))
    }

    @Test fun `H-04 the month grid starts on Monday`() {
        // 1 November 2026 is a Sunday: six blanks, then 30 days.
        val cells = History.monthCells(YearMonth.of(2026, 11))
        assertEquals(6, cells.takeWhile { it == null }.size)
        assertEquals(LocalDate.of(2026, 11, 30), cells.last())
        assertEquals(36, cells.size)
    }

    @Test fun `H-03 a deleted sit is gone from every list`() {
        val sits = listOf(sit("a", 25, 5, 30, 20), sit("b", 26, 5, 30, 20))
        assertEquals(listOf("b"), History.group(sits.filter { it.id != "a" }).flatMap { g -> g.sits.map { it.id } })
    }

    // ---- E tiles ----

    @Test fun `E-08 E-09 total hours and the minutes this sit adds`() {
        assertEquals(20, Tiles.minutesAdded(20 * 60))
        assertEquals(1, Tiles.minutesAdded(60))
        assertEquals(9, Tiles.minutesAdded(9 * 60 + 59))
        val sits = Fixture.parse(File(System.getProperty("ana.fixtures"), "golden_sits.csv").readText())
        val total = sits.sumOf { it.actualSec.toLong() }
        assertEquals(47L, Tiles.hours(total + 20 * 60))
    }

    @Test fun `E-10 E-11 the streak change, and a sit saved later counts on its own day`() {
        val today = LocalDate.of(2026, 11, 27)
        val before = setOf(LocalDate.of(2026, 11, 25), LocalDate.of(2026, 11, 26))
        assertEquals(2 to 3, Tiles.streaks(before, today, today))
        assertEquals(3 to 3, Tiles.streaks(before + today, today, today))
        // A sit from the 24th saved on the 27th joins the run.
        assertEquals(2 to 3, Tiles.streaks(before, LocalDate.of(2026, 11, 24), today))
        assertFalse(Tiles.streaks(before, LocalDate.of(2026, 11, 20), today).let { it.second > it.first })
    }
}
