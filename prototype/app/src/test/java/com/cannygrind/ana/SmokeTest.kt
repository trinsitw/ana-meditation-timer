package com.cannygrind.ana

import android.os.Looper
import androidx.test.core.app.ActivityScenario
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration
import java.time.LocalDate

/** Smoke test for the prototype: the whole loop runs without crashing, and the stats rules hold. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SmokeTest {
    private fun advance(ms: Long) {
        var left = ms
        while (left > 0) { val step = minOf(100L, left); shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(step)); left -= step }
    }

    @Test fun wholeSit() {
        ActivityScenario.launch(MainActivity::class.java).use { sc ->
            Engine.store.countdownSec = 5
            Engine.start(1)
            assertTrue(Engine.phase.value is Phase.Countdown)
            advance(5_200)
            assertTrue(Engine.phase.value is Phase.Sitting)
            advance(20_000)
            Engine.pause()
            assertTrue(Engine.phase.value is Phase.Paused)
            Engine.resume()
            advance(5_200)
            assertTrue(Engine.phase.value is Phase.Sitting)
            advance(41_000)
            val done = Engine.phase.value
            assertTrue("expected Complete, got $done", done is Phase.Complete)
            assertEquals(60, (done as Phase.Complete).sit.actualSec)
            Engine.save()
            assertEquals(1, Engine.store.sits().size)
            assertTrue(Engine.phase.value is Phase.Idle)
            sc.onActivity { }
        }
    }

    @Test fun underAMinuteIsDiscarded() {
        ActivityScenario.launch(MainActivity::class.java).use {
            Engine.store.countdownSec = 5
            Engine.start(20)
            advance(5_200 + 30_000)
            Engine.endEarly()
            assertTrue(Engine.phase.value is Phase.Idle)
        }
    }

    @Test fun streakKeepsUntilTodayIsOver() {
        val today = LocalDate.of(2026, 11, 27)
        val days = setOf(today.minusDays(1), today.minusDays(2), today.minusDays(3))
        assertEquals(3, Calc.streak(days, today))
        assertEquals(4, Calc.streak(days + today, today))
        assertEquals(0, Calc.streak(days, today.plusDays(1)))
        assertEquals(3, Calc.bestStreak(days))
    }

    @Test fun screensOpenWithSampleData() {
        ActivityScenario.launch(MainActivity::class.java).use {
            Engine.addSamples()
            assertTrue(Engine.store.sits().size > 40)
            Calc.last12Weeks(Engine.store.sits(), LocalDate.now())
        }
    }
}
