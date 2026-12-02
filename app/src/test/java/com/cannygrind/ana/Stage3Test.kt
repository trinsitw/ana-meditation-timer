package com.cannygrind.ana

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import org.junit.Assert.assertTrue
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
        listOf("History", "Time sat", "Year · 2026", "98 of 331 days · 47 h", "Time sat, all of it", "When you sit", "How long you sit", "Records")
            .forEach { compose.onNodeWithText(it).performScrollTo().assertIsDisplayed() }
        compose.onNodeWithText("2 h 20 min").performScrollTo().assertIsDisplayed()   // best day 22 Oct, 140 min
        compose.onNodeWithText("19 – 25 Oct 2026").performScrollTo().assertIsDisplayed()
        // The longest streak is the "best streak" tile at the top only, not a Records row too (owner, 2 Dec 2026).
        compose.onAllNodesWithText("Longest streak").assertCountEquals(0)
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

    @Test fun `G-16b time sat - Week first, the latest named, a tapped bar named, the choice remembered`() {
        show()
        compose.onNodeWithText("23 – 29 Nov 2026 · 2 h 30 min").performScrollTo().assertIsDisplayed()   // latest week
        // TalkBack: one item, what the screen shows, the named period, and earlier / later a screen at a time.
        val chart = compose.onNodeWithTag("time-bars")
        val said = chart.fetchSemanticsNode().config[SemanticsProperties.ContentDescription].joinToString()
        assertTrue(said, said.startsWith("Time sat by week, 7 Sep to 29 Nov 2026: 36 hours in all. 23 – 29 Nov 2026: 2 h 30 min"))
        val actions = chart.fetchSemanticsNode().config[SemanticsActions.CustomActions].map { it.label }
        assertEquals(listOf("Earlier", "Later"), actions)

        compose.onNodeWithText("Day").performClick()
        compose.onNodeWithText("27 Nov 2026 · 0 min").assertIsDisplayed()                   // today, nothing yet
        chart.performScrollTo()
        val w = chart.fetchSemanticsNode().size.width.toFloat()
        chart.performTouchInput { click(Offset(w - w / 14 * 1.5f, height / 2f)) }            // the bar before today
        compose.onNodeWithText("26 Nov 2026 · 45 min").assertIsDisplayed()
        chart.performTouchInput { click(Offset(w - w / 14 * 1.5f, height / 2f)) }            // again: back to the latest
        compose.onNodeWithText("27 Nov 2026 · 0 min").assertIsDisplayed()

        compose.onNodeWithText("Month").performClick()
        compose.onNodeWithText("Nov 2026 · 11 h 0 min").assertIsDisplayed()
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        assertEquals("Month", Store(ctx).statsSpan)                                         // remembered on this phone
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
