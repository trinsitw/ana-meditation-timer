package com.cannygrind.ana

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.cannygrind.ana.core.Sit
import com.cannygrind.ana.core.TimerButtons
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.ZoneId
import java.time.ZonedDateTime

/** Stage 2 on Android (Robolectric): storage of buttons and deletes, and the History screen. Rules are tested in core. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en")
class Stage2Test {
    @get:Rule val compose = createComposeRule()

    @Before fun setUp() { Engine.init(ApplicationProvider.getApplicationContext()) }

    private fun at(d: Int, h: Int, mi: Int) = ZonedDateTime.of(2026, 11, d, h, mi, 0, 0, ZoneId.of("Asia/Bangkok")).toInstant().toEpochMilli()
    private fun sit(id: String, d: Int, h: Int, mi: Int, planned: Int, actual: Int = planned) =
        Sit(id, at(d, h, mi), "Asia/Bangkok", planned * 60, actual * 60)

    @Test fun `T-01 T-02 T-03 T-07 the buttons and the last value are kept`() {
        val st = Store(ApplicationProvider.getApplicationContext())
        assertEquals(TimerButtons.DEFAULTS, st.buttons)
        assertEquals(20, st.lastMinutes)
        st.buttons = TimerButtons.edit(st.buttons, 6, 48)
        assertEquals(48, Store(ApplicationProvider.getApplicationContext()).buttons[6])
        st.buttons = TimerButtons.DEFAULTS
        assertEquals(TimerButtons.DEFAULTS, Store(ApplicationProvider.getApplicationContext()).buttons)
    }

    @Test fun `H-03 deleting leaves a marker for sync`() = runBlocking {
        val dao = Engine.db.sits()
        dao.insert(sit("a", 25, 5, 30, 20).toEntity()); dao.insert(sit("b", 26, 5, 30, 20).toEntity())
        dao.delete("a", 123L)
        assertEquals(listOf("b"), dao.allOnce().map { it.id })
        assertEquals(listOf("a"), dao.deletedIds())
        // A deleted sit never comes back by a later insert of the same id (from sync, Stage 5).
        dao.insert(sit("a", 25, 5, 30, 20).toEntity())
        assertEquals(listOf("b"), dao.allOnce().map { it.id })
    }

    @Test fun `a version-1 database from Stage 1 opens in Stage 2 with its sits`() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val f = ctx.getDatabasePath("old.db").also { it.parentFile!!.mkdirs(); it.delete() }
        android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(f, null).apply {
            execSQL("CREATE TABLE IF NOT EXISTS `sits` (`id` TEXT NOT NULL, `startWallMs` INTEGER NOT NULL, `zone` TEXT NOT NULL, `plannedSec` INTEGER NOT NULL, `actualSec` INTEGER NOT NULL, PRIMARY KEY(`id`))")
            execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
            execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '5ef602f45bbabb4acf4a73222d8ce9d8')")
            execSQL("INSERT INTO sits VALUES ('old', 1, 'Asia/Bangkok', 1200, 1200)")
            version = 1
            close()
        }
        val db = androidx.room.Room.databaseBuilder(ctx, AnaDb::class.java, "old.db").build()
        assertEquals(listOf("old"), db.sits().allOnce().map { it.id })
        db.sits().delete("old", 1L)
        assertEquals(listOf("old"), db.sits().deletedIds())
        db.close()
    }

    @Test fun `H-01 H-02 History shows dates newest first and early sits as 14 slash 20`() {
        val sits = listOf(sit("a", 25, 5, 30, 20), sit("b", 26, 21, 10, 20, 14), sit("c", 26, 5, 45, 30), sit("d", 27, 5, 30, 20))
        compose.setContent { AnaTheme { HistoryScreen(sits, day = null, onBack = {}) } }
        compose.onNodeWithText("Friday 27 Nov 2026").assertIsDisplayed()     // the day of the week first (owner, 3 Dec 2026)
        compose.onNodeWithContentDescription("05:45, 30 min").assertIsDisplayed()
        compose.onNodeWithContentDescription("21:10, 14 / 20 min").assertIsDisplayed()
        compose.onNodeWithContentDescription("Go to a date").assertIsDisplayed()
    }

    @Test fun `H-04 Go to a date opens the calendar of the newest month`() {
        val sits = listOf(sit("a", 25, 5, 30, 20), sit("d", 27, 5, 30, 20))
        compose.setContent { AnaTheme { HistoryScreen(sits, day = null, onBack = {}) } }
        compose.onNodeWithContentDescription("Go to a date").performClick()
        compose.onNodeWithText("November 2026").assertIsDisplayed()
        compose.onNodeWithContentDescription("25 November, 20 minutes").performClick()
        compose.waitForIdle()
        compose.onAllNodesWithText("November 2026").assertCountEquals(0)
    }

    @Test fun `H-06 History headers - the full day name first, Thai without the word for day`() {
        val d = java.time.LocalDate.of(2026, 12, 2)
        assertEquals("Wednesday 2 Dec 2026", historyDate(d, java.util.Locale.ENGLISH))
        assertEquals("พุธ 2 ธ.ค. 2569", historyDate(d, java.util.Locale.forLanguageTag("th")))
        assertEquals("พฤหัสบดี 3 ธ.ค. 2569", historyDate(d.plusDays(1), java.util.Locale.forLanguageTag("th")))
    }

    @Test fun `H-07 each date header ends with the time sat that day, minutes sat as in Stats`() {
        // 26 Nov: 30 min and a sit ended at 14 of 20 = 44 min; 27 Nov: 50 + 25 = 1 h 15 min.
        val sits = listOf(sit("b", 26, 21, 10, 20, 14), sit("c", 26, 5, 45, 30), sit("d", 27, 5, 30, 50), sit("e", 27, 18, 0, 25))
        compose.setContent { AnaTheme { HistoryScreen(sits, day = null, onBack = {}) } }
        compose.onNodeWithText("1 h 15 min").assertIsDisplayed()
        compose.onNodeWithText("44 min").assertIsDisplayed()
        compose.onAllNodesWithText("0 min", substring = true).assertCountEquals(0)
        // TalkBack reads the header as one heading with the total.
        compose.onNodeWithContentDescription("Thursday 26 Nov 2026, 44 min in all").assertIsDisplayed()
    }

    @Test fun `H-07 the one-day view has its total too`() {
        val sits = listOf(sit("b", 26, 21, 10, 20, 14), sit("c", 26, 5, 45, 30))
        compose.setContent { AnaTheme { HistoryScreen(sits, day = java.time.LocalDate.of(2026, 11, 26), onBack = {}) } }
        compose.onNodeWithText("44 min").assertIsDisplayed()
    }

    @Test fun `H-07 a whole hour reads 1 h, not 1 h 0 min`() {
        val sits = listOf(sit("c", 26, 5, 45, 30), sit("d", 26, 18, 0, 30))
        compose.setContent { AnaTheme { HistoryScreen(sits, day = null, onBack = {}) } }
        compose.onNodeWithText("1 h").assertIsDisplayed()
    }

    @Test fun `H-05 empty History`() {
        compose.setContent { AnaTheme { HistoryScreen(emptyList(), day = null, onBack = {}) } }
        compose.onNodeWithText("No sits yet").assertIsDisplayed()
    }

    @Test fun `one-day view lists only that day, with no calendar button`() {
        val sits = listOf(sit("a", 25, 5, 30, 20), sit("c", 26, 5, 45, 30))
        compose.setContent { AnaTheme { HistoryScreen(sits, day = java.time.LocalDate.of(2026, 11, 26), onBack = {}) } }
        compose.onNodeWithText("Thursday 26 Nov 2026").assertIsDisplayed()
        compose.onAllNodesWithText("Wednesday 25 Nov 2026").assertCountEquals(0)
        compose.onAllNodesWithText("Go to a date").assertCountEquals(0)
    }
}
