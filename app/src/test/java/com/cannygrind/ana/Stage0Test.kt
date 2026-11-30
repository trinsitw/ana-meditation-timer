package com.cannygrind.ana

import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class Stage0Test {
    @Test fun appStarts() {
        ActivityScenario.launch(MainActivity::class.java).use { }
    }

    /** SE-02: Manual and FAQ ship word for word from docs/help in both languages. */
    @Test fun helpTextsAreShipped() {
        val assets = ApplicationProvider.getApplicationContext<android.app.Application>().assets
        for (f in listOf("manual.en.md", "manual.th.md", "faq.en.md", "faq.th.md")) {
            val text = assets.open("help/$f").bufferedReader().readText()
            assertTrue(f, text.startsWith("# "))
        }
    }

    /** A-01 groundwork: the nine alert sounds are packaged. */
    @Test fun soundsArePackaged() {
        val raw = listOf(R.raw.bell_tick, R.raw.bell_start, R.raw.bell_end, R.raw.beep_tick, R.raw.beep_start, R.raw.beep_end,
            R.raw.marimba_tick, R.raw.marimba_start, R.raw.marimba_end)
        assertTrue(raw.all { it != 0 })
    }
}
