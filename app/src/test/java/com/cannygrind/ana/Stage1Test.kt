package com.cannygrind.ana

import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.cannygrind.ana.core.PendingSit
import com.cannygrind.ana.core.SitState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

/** Stage 1 on Android (Robolectric): the engine, the service and Room together. Rules are tested in core. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class Stage1Test {
    // The engine alone, without the screens: animations make Robolectric frames far too slow for minutes of fake time.
    @org.junit.Before fun setUp() { Engine.init(ApplicationProvider.getApplicationContext()) }

    private fun advance(ms: Long) {
        var left = ms
        while (left > 0) { val d = minOf(100L, left); shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(d)); left -= d }
    }

    @Test fun `S-01 S-12 E-03 a whole one-minute sit, then Save keeps it in Room`() {
        run {
            Engine.store.countdownSec = 5
            Engine.start(1)
            assertTrue(Engine.state.value is SitState.Countdown)
            advance(5_200)
            assertTrue(Engine.state.value is SitState.Sitting)
            advance(60_200)
            val done = Engine.state.value as SitState.Complete
            assertEquals(60, done.sit.actualSec)
            Engine.save()
            assertEquals(SitState.Idle, Engine.state.value)
            var saved = 0
            repeat(50) { if (saved == 0) { Thread.sleep(50); saved = runBlocking { Engine.db.sits().allOnce().size } } }
            assertEquals(1, saved)
        }
    }

    @Test fun `L-03 L-04 leaving pauses a sit and cancels a new countdown`() {
        run {
            Engine.store.countdownSec = 5
            Engine.start(20); advance(2_000)
            Engine.onLeftApp()
            assertEquals(SitState.Idle, Engine.state.value)
            Engine.start(20); advance(5_200 + 60_000)
            Engine.onLeftApp()
            assertTrue(Engine.state.value is SitState.Paused)
        }
    }

    @Test fun `E-05 Discard keeps nothing`() {
        run {
            Engine.store.countdownSec = 5
            Engine.start(1); advance(5_200 + 60_200)
            Engine.discard()
            assertEquals(SitState.Idle, Engine.state.value)
            Thread.sleep(200)
            assertEquals(0, runBlocking { Engine.db.sits().allOnce().size })
        }
    }

    @Test fun `L-08 L-09 the state survives in the store, every kind`() {
        val store = Store(ApplicationProvider.getApplicationContext())
        val states = listOf(
            SitState.Idle,
            SitState.Countdown(1200, 1L, "Asia/Bangkok", 99L, 10, 300_000L),
            SitState.Sitting(1200, 1L, "Asia/Bangkok", 50L, 60_000L),
            SitState.Paused(1200, 1L, "Asia/Bangkok", 90_000L),
            SitState.Complete(PendingSit("x", 1L, "Asia/Bangkok", 1200, 580), true),
        )
        for (s in states) {
            store.saveState(s, 42L)
            val (back, _, elapsed) = store.loadState()
            assertEquals(s, back)
            assertEquals(42L, elapsed)
        }
    }
}
