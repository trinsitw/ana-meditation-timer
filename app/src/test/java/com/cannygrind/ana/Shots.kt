package com.cannygrind.ana

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.isDialog

import com.cannygrind.ana.core.Sit
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.ZoneId
import java.time.ZonedDateTime

/** Pictures of the Stage 2 screens for a look by eye; only with -Dana.shots=<dir>. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class Shots {
    @get:Rule val compose = createComposeRule()
    private val dir = System.getProperty("ana.shots")

    private fun at(mo: Int, d: Int, h: Int, mi: Int) = ZonedDateTime.of(2026, mo, d, h, mi, 0, 0, ZoneId.of("Asia/Bangkok")).toInstant().toEpochMilli()
    private val sits = listOf(
        Sit("a", at(11, 24, 5, 30), "Asia/Bangkok", 2400, 2400), Sit("b", at(11, 24, 21, 0), "Asia/Bangkok", 900, 900),
        Sit("c", at(11, 25, 5, 30), "Asia/Bangkok", 1200, 1200), Sit("d", at(11, 26, 5, 45), "Asia/Bangkok", 1800, 1800),
        Sit("e", at(11, 26, 21, 10), "Asia/Bangkok", 1200, 840), Sit("f", at(11, 27, 5, 30), "Asia/Bangkok", 1200, 1200),
        Sit("g", at(11, 11, 5, 30), "Asia/Bangkok", 2700, 2700), Sit("h", at(11, 5, 5, 30), "Asia/Bangkok", 600, 600))

    private fun save(name: String, dialog: Boolean = false) {
        val img = (if (dialog) compose.onAllNodes(isDialog(), useUnmergedTree = false)[0] else compose.onRoot()).captureToImage().asAndroidBitmap()
        File(dir).mkdirs()
        File(dir, "$name.png").outputStream().use { img.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun history() {
        assumeTrue(dir != null)
        compose.setContent { AnaTheme { HistoryScreen(sits, null, {}) {} } }
        save("history")
        compose.onNodeWithContentDescription("Go to a date").performClick()
        compose.mainClock.advanceTimeBy(1000)
        save("picker", dialog = true)
    }

    @Test fun timer() {
        assumeTrue(dir != null)
        Engine.init(androidx.test.core.app.ApplicationProvider.getApplicationContext())
        compose.setContent { AnaTheme { TimerScreen(3, {}, {}) } }
        save("timer")
    }

    @Test fun empty() {
        assumeTrue(dir != null)
        compose.setContent { AnaTheme { HistoryScreen(emptyList(), null, {}) {} } }
        save("empty")
    }
}
