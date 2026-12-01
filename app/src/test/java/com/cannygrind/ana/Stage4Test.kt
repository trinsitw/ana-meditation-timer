package com.cannygrind.ana

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ApplicationProvider
import com.cannygrind.ana.core.Sit
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Stage 4 on Android: Settings pages, Delete all, the TalkBack two-step, page titles (groups SE, X). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en-w390dp-h844dp")
class Stage4Test {
    @get:Rule val compose = createComposeRule()

    @Before fun setUp() { Engine.init(ApplicationProvider.getApplicationContext()) }

    @Test fun `SE-02 Manual opens with its headings from docs help`() {
        compose.setContent { AnaTheme { HelpScreen("manual", "Manual") {} } }
        compose.onNodeWithText("Manual").assertIsDisplayed()
        compose.onNodeWithText("Start a sit").assertIsDisplayed()
        compose.onNodeWithText("Do Not Disturb").performScrollTo().assertIsDisplayed()
    }

    @Test @Config(qualifiers = "th-w390dp-h844dp") fun `SE-02 FAQ in Thai`() {
        compose.setContent { AnaTheme { HelpScreen("faq", "คำถามที่พบบ่อย") {} } }
        compose.onNodeWithText("คำถามที่พบบ่อย").assertIsDisplayed()
    }

    @Test fun `SE-03 Delete all history removes every sit and keeps settings`() = runBlocking {
        val dao = Engine.db.sits()
        dao.insert(Sit("a", 1, "UTC", 600, 600).toEntity()); dao.insert(Sit("b", 2, "UTC", 600, 600).toEntity())
        dao.delete("b", 5)
        Engine.store.countdownSec = 15
        dao.deleteAll()
        assertEquals(0, dao.allOnce().size)
        assertEquals(0, dao.deletedIds().size)
        assertEquals(15, Engine.store.countdownSec)
    }

    @Test fun `SE-05 SE-06 About has its title, the name's origin, version, four facts, three links and the maker`() {
        compose.setContent { AnaTheme { AboutScreen({}) {} } }
        compose.onNodeWithText("About").assertIsDisplayed()
        compose.onNodeWithText("Version ${BuildConfig.VERSION_NAME}").assertIsDisplayed()
        compose.onNodeWithText("Ana — from Anapanasati, mindfulness of breathing").assertIsDisplayed()   // where the name comes from
        listOf("Free. No ads, no purchases.", "No account. No tracking.", "Open source under GPL-3.0.", "Source code", "Privacy policy",
            "Open-source licenses", "Canny Grind Studio").forEach { compose.onNodeWithText(it).performScrollTo().assertIsDisplayed() }
        compose.onAllNodesWithText("Apache", substring = true).assertCountEquals(0)   // no library names on About
    }

    @Test fun `SE-03 the Delete all sheet shows what is lost and where`() {
        compose.setContent { AnaTheme { DeleteAllSheet(12, 3, 2, {}, {}) } }
        compose.onNodeWithText("Delete all history?").assertIsDisplayed()
        compose.onNodeWithText("This phone").assertIsDisplayed()
        compose.onNodeWithText("Hold to delete").assertIsDisplayed()
    }

    @Test fun `X-04 TalkBack two-step on a hold button, touch untouched`() {
        var done = 0
        compose.setContent { AnaTheme { HoldButton(2000, { done++ }, "Delete, hold for 2 seconds", confirmHint = "Double tap again to delete") { } } }
        val bin = compose.onNodeWithContentDescription("Delete, hold for 2 seconds")
        bin.performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(0, done)                                  // first: armed only
        bin.performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(1, done)                                  // second within 5 s: acts
        bin.performSemanticsAction(SemanticsActions.OnClick)
        compose.mainClock.advanceTimeBy(5_100)
        bin.performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(1, done)                                  // the window passed: armed again, nothing done
        bin.performClick()                                      // a quick touch tap never acts
        assertEquals(1, done)
    }

    @Test fun `X-07 a timer button offers Edit to TalkBack`() {
        compose.setContent { AnaTheme { TimerScreen(0, {}, {}) } }
        compose.onNodeWithContentDescription("20 minutes, start").assert(SemanticsMatcher("has Edit") { n ->
            n.config.getOrElse(androidx.compose.ui.semantics.SemanticsActions.CustomActions) { emptyList() }.any { it.label == "Edit" }
        })
    }
}
