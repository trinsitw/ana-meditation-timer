package com.cannygrind.ana.core

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/** Group D, and the golden values Complete needs (G-03 to G-05). */
class DaysTest {
    private fun wall(y: Int, mo: Int, d: Int, h: Int, mi: Int, s: Int, zone: String = "Asia/Bangkok") =
        ZonedDateTime.of(y, mo, d, h, mi, s, 0, ZoneId.of(zone)).toInstant().toEpochMilli()

    @Test fun `D-01 to D-03 the streak keeps until today is over`() {
        val days = setOf(LocalDate.of(2026, 11, 24), LocalDate.of(2026, 11, 25), LocalDate.of(2026, 11, 26))
        val today = LocalDate.of(2026, 11, 27)
        assertEquals(3, Days.streak(days, today))
        assertEquals(4, Days.streak(days + today, today))
        assertEquals(0, Days.streak(days, today.plusDays(1)))
    }

    @Test fun `D-04 countdown tapped 23-59-55 belongs to that day`() {
        assertEquals(LocalDate.of(2026, 10, 20), Days.dayOf(wall(2026, 10, 20, 23, 59, 55), "Asia/Bangkok"))
    }

    @Test fun `D-07 a sit in Tokyo uses Tokyo's date and hour`() {
        val w = wall(2026, 8, 20, 9, 0, 0, "Asia/Tokyo")
        assertEquals(LocalDate.of(2026, 8, 20), Days.dayOf(w, "Asia/Tokyo"))
        assertEquals(9, Days.hourOf(w, "Asia/Tokyo"))
    }

    @Test fun `D-09 minutes are rounded down`() {
        assertEquals(20, Days.minutes(20 * 60 + 59))
    }

    @Test fun `G-03 to G-05 streak from the golden fixture`() {
        val sits = Fixture.parse(File(System.getProperty("ana.fixtures"), "golden_sits.csv").readText())
        val days = sits.map { Days.dayOf(java.time.Instant.parse(it.startUtc).toEpochMilli(), it.zone) }.toSet()
        val today = LocalDate.of(2026, 11, 27)
        assertEquals(23, Days.streak(days, today))
        assertEquals(24, Days.streak(days + today, today))
        assertEquals(0, Days.streak(days, today.plusDays(1)))
        assertEquals(47, sits.sumOf { it.actualSec.toLong() } / 3600)
    }
}
