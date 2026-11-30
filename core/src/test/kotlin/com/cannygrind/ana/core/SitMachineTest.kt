package com.cannygrind.ana.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The sit, as pure logic with a fake clock (docs/test-cases.md groups S, L, E).
 * mono = the phone's uptime clock in ms (survives Ana being closed, restarts at a phone restart);
 * wall = epoch ms. Countdown 10 s unless a test says otherwise.
 */
class SitMachineTest {
    private val zone = "Asia/Bangkok"
    private val wall0 = 1_795_000_000_000L
    private var mono = 1_000_000L
    private val m = SitMachine(countdownSec = 10)

    private fun start(min: Int): SitState = m.start(min, mono, wall0, zone)
    private fun step(s: SitState, ms: Long, dnd: Boolean = false): Pair<SitState, List<Effect>> {
        var st = s; val fx = mutableListOf<Effect>()
        var left = ms
        while (left > 0) { val d = minOf(100L, left); mono += d; left -= d; val (n, e) = m.tick(st, mono, dnd, "id"); st = n; fx += e }
        return st to fx
    }

    @Test fun `S-01 ten ticks then the start sound and the sit begins`() {
        val (s, fx) = step(start(20), 10_050)
        assertEquals(10, fx.count { it == Effect.Tick })
        assertEquals(1, fx.count { it == Effect.StartSound })
        assertTrue(s is SitState.Sitting)
    }

    @Test fun `S-02 cancel a new sit's countdown goes back to Idle`() {
        val (s, _) = step(start(20), 3_000)
        assertEquals(SitState.Idle, m.cancel(s))
    }

    @Test fun `S-03 cancel the countdown after resume goes back to Paused unchanged`() {
        var (s, _) = step(start(20), 10_000 + 60_000)
        s = m.pause(s, mono)
        val paused = s as SitState.Paused
        val (c, _) = step(m.resume(s, mono), 4_000)
        assertEquals(paused, m.cancel(c))
    }

    @Test fun `S-12 time up rings once and completes with the full time`() {
        val (s, fx) = step(start(1), 10_000 + 60_000 + 200)
        assertEquals(1, fx.count { it == Effect.EndSound })
        val c = s as SitState.Complete
        assertEquals(60, c.sit.actualSec)
        assertEquals(60, c.sit.plannedSec)
        assertEquals(false, c.dndSilenced)
    }

    @Test fun `A-10 DND blocking alarms at the end marks Complete`() {
        val (s, _) = step(start(1), 70_200, dnd = true)
        assertTrue((s as SitState.Complete).dndSilenced)
    }

    @Test fun `S-13 S-14 paused time is not counted and the start stays the first countdown's`() {
        var (s, _) = step(start(20), 10_000 + 5 * 60_000)
        s = m.pause(s, mono); mono += 5 * 60_000
        s = m.resume(s, mono)
        var r = step(s, 10_000 + 10 * 60_000); s = r.first; s = m.pause(s, mono); mono += 5 * 60_000
        s = m.resume(s, mono)
        r = step(s, 10_000 + 5 * 60_000 + 200); s = r.first
        val c = s as SitState.Complete
        assertEquals(1200, c.sit.actualSec)
        assertEquals(wall0, c.sit.startWallMs)
    }

    @Test fun `S-11 end early at 9 min 40 s gives 9 of 20 and no end sound`() {
        val (s, fx) = step(start(20), 10_000 + 580_000)
        val c = m.endEarly(s, mono, "id") as SitState.Complete
        assertEquals(580, c.sit.actualSec)
        assertEquals(0, fx.count { it == Effect.EndSound })
    }

    @Test fun `E-01 under a minute is discarded silently`() {
        val (s, _) = step(start(20), 10_000 + 40_000)
        assertEquals(SitState.Idle, m.endEarly(s, mono, "id"))
    }

    @Test fun `E-02 exactly one minute is kept`() {
        val (s, _) = step(start(20), 10_000 + 60_000)
        assertEquals(60, (m.endEarly(s, mono, "id") as SitState.Complete).sit.actualSec)
    }

    @Test fun `L-03 leaving during the sit pauses`() {
        val (s, _) = step(start(20), 10_000 + 60_000)
        assertTrue(m.leftApp(s, mono) is SitState.Paused)
    }

    @Test fun `L-04 leaving during a new sit's countdown cancels, after resume goes back to Paused`() {
        val (s, _) = step(start(20), 3_000)
        assertEquals(SitState.Idle, m.leftApp(s, mono))
        var (t, _) = step(start(20), 10_000 + 60_000)
        t = m.pause(t, mono)
        val paused = t
        val (c, _) = step(m.resume(t, mono), 2_000)
        assertEquals(paused, m.leftApp(c, mono))
    }

    @Test fun `L-05 swiping Ana away discards a running sit but keeps a pending one`() {
        val (s, _) = step(start(20), 10_000 + 60_000)
        assertEquals(SitState.Idle, m.swipedAway(s))
        val (c, _) = step(start(1), 70_200)
        assertTrue(m.swipedAway(c) is SitState.Complete)
    }

    @Test fun `L-07 Android closes Ana mid-sit, same boot - the sit goes on and ends on time`() {
        val (s, _) = step(start(3), 10_000 + 60_000)
        val restored = m.restore(s, sameBoot = true, savedElapsedMs = 60_000)
        assertTrue(restored is SitState.Sitting)
        val (done, fx) = step(restored, 2 * 60_000 + 200)
        assertEquals(180, (done as SitState.Complete).sit.actualSec)
        assertEquals(1, fx.count { it == Effect.EndSound })
    }

    @Test fun `L-08 phone restart mid-sit gives Paused with the time sat when it went off`() {
        val (s, _) = step(start(20), 10_000 + 7 * 60_000)
        val restored = m.restore(s, sameBoot = false, savedElapsedMs = 6 * 60_000)
        assertEquals(6 * 60_000L, (restored as SitState.Paused).elapsedMs)
    }

    @Test fun `L-07 L-08 restart during a new countdown gives Idle, during a resume countdown gives Paused`() {
        val (s, _) = step(start(20), 3_000)
        assertEquals(SitState.Idle, m.restore(s, sameBoot = false, savedElapsedMs = 0))
        var (t, _) = step(start(20), 10_000 + 60_000)
        t = m.pause(t, mono); val paused = t
        val (c, _) = step(m.resume(t, mono), 2_000)
        assertEquals(paused, m.restore(c, sameBoot = false, savedElapsedMs = 60_000))
    }

    @Test fun `L-09 a pending sit survives anything`() {
        val (c, _) = step(start(1), 70_200)
        assertEquals(c, m.restore(c, sameBoot = false, savedElapsedMs = 0))
    }

    @Test fun `S-04 time left drives the ring`() {
        val (s, _) = step(start(20), 10_000 + 5 * 60_000)
        assertEquals(15 * 60_000L, m.timeLeftMs(s, mono))
    }
}
