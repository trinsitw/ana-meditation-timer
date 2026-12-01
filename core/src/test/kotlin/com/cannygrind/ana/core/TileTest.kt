package com.cannygrind.ana.core

import org.junit.Assert.assertEquals
import org.junit.Test

/** Q-01: the five states of the Quick Settings tile (design 3.11). */
class TileTest {
    private val z = "Asia/Bangkok"

    @Test fun `Q-01 Ready, outline, ring, the last used minutes`() {
        assertEquals(TileLook(false, TileLook.Icon.Ring, TileLook.Line.Minutes(20)), TileLook.of(SitState.Idle, 20, 0))
    }

    @Test fun `Q-01 Countdown, fill, ring, seconds to go`() {
        val s = SitState.Countdown(1200, 0, z, endsAtMono = 10_000, totalSec = 10, resumeElapsedMs = null)
        assertEquals(TileLook(true, TileLook.Icon.Ring, TileLook.Line.Seconds(8)), TileLook.of(s, 20, 2_500))
    }

    @Test fun `Q-01 Sitting, fill, ring, time left`() {
        val s = SitState.Sitting(1200, 0, z, runningSinceMono = 0, elapsedBeforeMs = 0)
        assertEquals(TileLook(true, TileLook.Icon.Ring, TileLook.Line.Clock(1200_000 - 65_000)), TileLook.of(s, 20, 65_000))
    }

    @Test fun `Q-01 Paused, outline, pause, time left`() {
        val s = SitState.Paused(1200, 0, z, elapsedMs = 600_000)
        assertEquals(TileLook(false, TileLook.Icon.Pause, TileLook.Line.Clock(600_000)), TileLook.of(s, 20, 0))
    }

    @Test fun `Q-01 Q-03 waiting for Save or Discard, outline, check, the minutes sat`() {
        val s = SitState.Complete(PendingSit("x", 0, z, 1200, 1200), false)
        assertEquals(TileLook(false, TileLook.Icon.Check, TileLook.Line.Minutes(20)), TileLook.of(s, 30, 0))
    }

    @Test fun `the clock shows minutes and seconds, rounded up like the sit screens`() {
        assertEquals("19:55", TileLook.Line.Clock(1194_200).text("min"))
        assertEquals("20 min", TileLook.Line.Minutes(20).text("min"))
        assertEquals("8", TileLook.Line.Seconds(8).text("min"))
    }
}
