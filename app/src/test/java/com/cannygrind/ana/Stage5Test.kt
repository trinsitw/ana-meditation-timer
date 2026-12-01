package com.cannygrind.ana

import com.cannygrind.ana.core.LogFile
import com.cannygrind.ana.core.Settings
import com.cannygrind.ana.core.Sit
import com.cannygrind.ana.core.Stamped
import com.cannygrind.ana.drive.Codec
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Stage 5 on Android: the file format, the sync bookkeeping kept on the phone. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class Stage5Test {
    @Test fun `Y-15 ana json round trip keeps every field`() {
        val f = LogFile("L7", 1234, listOf(Sit("a", 10, "Asia/Bangkok", 1200, 1199), Sit("b", 20, "Asia/Tokyo", 600, 600)),
            mapOf("x" to 99L), Settings(Stamped(15, 5), Stamped(30, 6), Stamped(listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10), 7)))
        assertEquals(f, Codec.read(Codec.write(f)))
    }

    @Test fun `a file from a later version without settings still reads`() {
        val f = Codec.read("""{"v":2,"logbookId":"L1","resetAt":0,"sessions":[],"deleted":{},"extra":true}""")
        assertEquals(Settings(), f.settings)
    }

    @Test fun `synced settings keep their change time, and a change stamps it`() {
        val st = com.cannygrind.ana.Store(androidx.test.core.app.ApplicationProvider.getApplicationContext())
        st.syncSettings = Settings(Stamped(15, 5), Stamped(30, 6), Stamped(com.cannygrind.ana.core.TimerButtons.DEFAULTS, 7))
        assertEquals(Settings(Stamped(15, 5), Stamped(30, 6), Stamped(com.cannygrind.ana.core.TimerButtons.DEFAULTS, 7)), st.syncSettings)
        st.countdownSec = 20
        assertEquals(20, st.syncSettings.countdown.value)
        org.junit.Assert.assertTrue(st.syncSettings.countdown.at > 1_000_000)
    }

    @Test fun `after a sync the phone holds exactly the merged sits and markers`() = kotlinx.coroutines.runBlocking {
        val db = com.cannygrind.ana.AnaDb.get(androidx.test.core.app.ApplicationProvider.getApplicationContext())
        db.sits().insert(Sit("old", 1, "UTC", 600, 600).toEntity())
        db.sits().replaceAll(listOf(Sit("a", 2, "UTC", 600, 600).toEntity()), mapOf("z" to 9L))
        assertEquals(listOf("a"), db.sits().allOnce().map { it.id })
        assertEquals(listOf("z"), db.sits().deletedIds())
    }
}
