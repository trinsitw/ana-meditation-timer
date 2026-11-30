package com.cannygrind.ana.core

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Days and streaks (design section 5). Today is always passed in. */
object Days {
    /** A sit belongs to the local date, where it happened, of the moment its countdown started. */
    fun dayOf(startWallMs: Long, zone: String): LocalDate = Instant.ofEpochMilli(startWallMs).atZone(ZoneId.of(zone)).toLocalDate()

    fun hourOf(startWallMs: Long, zone: String): Int = Instant.ofEpochMilli(startWallMs).atZone(ZoneId.of(zone)).hour

    /** Shown in whole minutes, rounded down. */
    fun minutes(sec: Int): Int = sec / 60

    /** Today is not missed until it is over: with sits up to yesterday, the streak keeps its count. */
    fun streak(days: Set<LocalDate>, today: LocalDate): Int {
        var d = if (today in days) today else today.minusDays(1)
        var n = 0
        while (d in days) { n++; d = d.minusDays(1) }
        return n
    }
}
