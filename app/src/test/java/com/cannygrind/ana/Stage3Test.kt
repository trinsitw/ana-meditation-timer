package com.cannygrind.ana

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.cannygrind.ana.core.Fixture
import com.cannygrind.ana.core.Sit
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.Instant
import java.time.LocalDate

/** Group ST: the Stats screen with the golden fixture, today 27 Nov 2026. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en-w390dp-h844dp")
class Stage3Test {
    @get:Rule val compose = createComposeRule()
    private val today = LocalDate.of(2026, 11, 27)
    private val sits = Fixture.parse(File("../docs/test_fixtures/golden_sits.csv").readText())
        .map { Sit(it.id, Instant.parse(it.startUtc).toEpochMilli(), it.zone, it.plannedSec, it.actualSec) }

    private fun show(list: List<Sit> = sits, onDay: (LocalDate) -> Unit = {}) {
        // Animations off, as reduced motion: the stars stand still, so the screen can settle.
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        android.provider.Settings.Global.putFloat(ctx.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        compose.setContent { AnaTheme { StatsScreen(list, {}, {}, onDay, today) } }
    }

    @Test fun `ST-01 G tiles, calendar and every card in order`() {
        show()
        compose.onAllNodesWithText("23")[0].assertIsDisplayed()          // day streak
        compose.onAllNodesWithText("47")[0].assertIsDisplayed()          // total hours
        compose.onAllNodesWithText("24")[0].assertIsDisplayed()          // per day, 28 days
        compose.onAllNodesWithText("31")[0].assertIsDisplayed()          // best streak
        compose.onNodeWithText("November 2026").assertIsDisplayed()
        compose.onNodeWithText("25 of 27 days · 11 h 0 min").assertIsDisplayed()
        listOf("History", "Last 12 weeks", "Year · 2026", "98 of 331 days · 47 h", "Time sat, all of it", "When you sit", "How long you sit", "Records")
            .forEach { compose.onNodeWithText(it).performScrollTo().assertIsDisplayed() }
        compose.onNodeWithText("2 h 20 min").performScrollTo().assertIsDisplayed()   // best day 22 Oct, 140 min
        compose.onNodeWithText("19 – 25 Oct 2026").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("31 days").performScrollTo().assertIsDisplayed()
    }

    @Test fun `ST-02 ST-03 a day with a sit opens it, a day without does nothing`() {
        var opened: LocalDate? = null
        show { opened = it }
        compose.onNodeWithContentDescription("3 November, no sit", substring = false).performClick()
        assertEquals(null, opened)
        compose.onNodeWithContentDescription("25 November", substring = true).performClick()
        assertEquals(LocalDate.of(2026, 11, 25), opened)
    }

    @Test fun `ST-04 G-08 G-09 browse back to October, next fades at this month`() {
        show()
        compose.onNodeWithContentDescription("Next month").performClick()
        compose.onNodeWithText("November 2026").assertIsDisplayed()
        compose.onNodeWithContentDescription("Previous month").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("October 2026").assertIsDisplayed()
        compose.onNodeWithText("28 of 31 days · 15 h 24 min").assertIsDisplayed()
    }

    @Test fun `ST-09 empty`() {
        show(emptyList())
        compose.onNodeWithText("0 of 27 days · 0 h 0 min").assertIsDisplayed()
        compose.onNodeWithText("Your first sit will show here.").assertIsDisplayed()
        compose.onAllNodesWithText("Records").assertCountEquals(0)
    }

    @Test @Config(qualifiers = "th-w390dp-h844dp") fun `ST-10 Thai`() {
        show()
        compose.onNodeWithText("พฤศจิกายน 2569").assertIsDisplayed()
        compose.onNodeWithText("25 จาก 27 วัน · 11 ชม. 0 นาที").assertIsDisplayed()
        compose.onNodeWithText("รายปี · 2569").performScrollTo().assertIsDisplayed()
    }
}
