package com.cannygrind.ana.batterytest

import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RunTest {
    @Test fun oneMinuteRunEndsByTheTimerAndReports() {
        val c = ApplicationProvider.getApplicationContext<android.app.Application>()
        Run.start(c, 1)
        val svc = Robolectric.buildService(TestService::class.java).create().startCommand(0, 1).get()
        repeat(70) { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1)) }
        assertFalse(Run.running(c))
        val r = Run.report(c)
        assertTrue(r, r.contains("Minutes the timer was alive: 1 of 1"))
        assertTrue(r, r.contains("Ended by: the timer (normal)"))
        svc.onDestroy()
    }
}
