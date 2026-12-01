package com.cannygrind.ana.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Group Y: the sync rules of design section 6, with a fake Drive (one `ana.json`). */
class SyncTest {
    private var ids = 0
    private fun newId() = "L${++ids}"
    private fun sit(id: String, start: Long) = Sit(id, start, "UTC", 1200, 1200)

    /** A fake Drive: the one file, or none. */
    private class FakeDrive { var file: LogFile? = null; var writes = 0 }

    /** One sync of a device against the fake Drive, as the app does it: read, merge, write the file, keep the result. */
    private fun sync(d: FakeDrive, local: Local, now: Long = 1_000): Local {
        val r = Sync.merge(local, d.file, now, ::newId)
        d.file = r.file; d.writes++
        return r.local
    }

    private val empty = Local()

    @Test fun `Y-01 connect with sits in the app and an empty Drive uploads them`() {
        val d = FakeDrive()
        val a = sync(d, empty.copy(sits = listOf(sit("a", 10), sit("b", 20))))
        assertEquals(setOf("a", "b"), d.file!!.sessions.map { it.id }.toSet())
        assertEquals(0, a.unsynced)
        assertEquals(d.file!!.logbookId, a.logbookId)
    }

    @Test fun `Y-02 connect with an empty app downloads the history`() {
        val d = FakeDrive().apply { file = LogFile("L0", 0, listOf(sit("x", 5)), emptyMap(), Settings()) }
        assertEquals(listOf("x"), sync(d, empty).sits.map { it.id })
    }

    @Test fun `Y-03 Y-04 union by id, and two devices see both`() {
        val d = FakeDrive().apply { file = LogFile("L0", 0, listOf(sit("x", 5), sit("a", 10)), emptyMap(), Settings()) }
        var a = sync(d, empty.copy(sits = listOf(sit("a", 10), sit("b", 20))))
        assertEquals(setOf("x", "a", "b"), a.sits.map { it.id }.toSet())
        var b = sync(d, empty)
        b = b.copy(sits = b.sits + sit("c", 30))
        a = a.copy(sits = a.sits + sit("d", 40))
        b = sync(d, b); a = sync(d, a); b = sync(d, b)
        assertEquals(setOf("x", "a", "b", "c", "d"), a.sits.map { it.id }.toSet())
        assertEquals(a.sits.map { it.id }.toSet(), b.sits.map { it.id }.toSet())
    }

    @Test fun `Y-05 a sit deleted on A is gone on B and never comes back`() {
        val d = FakeDrive()
        var a = sync(d, empty.copy(sits = listOf(sit("a", 10), sit("b", 20))))
        var b = sync(d, empty)
        a = Sync.delete(a, "a", 500)
        a = sync(d, a)
        assertEquals(mapOf("a" to 500L), d.file!!.deleted)
        b = sync(d, b)
        assertEquals(listOf("b"), b.sits.map { it.id })
        b = sync(d, b.copy(sits = b.sits + sit("a", 10)))   // an old copy pushed again
        assertEquals(listOf("b"), b.sits.map { it.id })
    }

    @Test fun `Y-06 Y-07 delete all on A while B is offline keeps B's later sit`() {
        val d = FakeDrive()
        var a = sync(d, empty.copy(sits = listOf(sit("old1", 100), sit("old2", 200))))
        a = sync(d, Sync.delete(a, "old2", 250))                 // a marker older than the reset
        var b = sync(d, empty)                                   // B has old1
        a = Sync.deleteAll(a, 1_000)                             // A deletes all at 1000, offline
        assertTrue(a.sits.isEmpty())
        b = b.copy(sits = b.sits + sit("later", 2_000))          // B saves a sit after the delete, offline
        a = sync(d, a, now = 3_000)                              // A comes back first
        b = sync(d, b, now = 3_100)
        a = sync(d, a, now = 3_200)
        assertEquals(listOf("later"), b.sits.map { it.id })
        assertEquals(listOf("later"), a.sits.map { it.id })
        assertEquals(1_000L, d.file!!.resetAt)
        assertTrue(d.file!!.deleted.isEmpty())                   // Y-07: markers older than resetAt dropped
        assertEquals(a.logbookId, b.logbookId)
    }

    @Test fun `Y-06 B comes back before A`() {
        val d = FakeDrive()
        var a = sync(d, empty.copy(sits = listOf(sit("old", 100))))
        var b = sync(d, empty)
        a = Sync.deleteAll(a, 1_000)
        b = sync(d, b.copy(sits = b.sits + sit("later", 2_000)))  // B syncs first: old and later are in Drive
        a = sync(d, a); b = sync(d, b)
        assertEquals(listOf("later"), a.sits.map { it.id })
        assertEquals(listOf("later"), b.sits.map { it.id })
    }

    @Test fun `Y-16 a sit that never belonged to the logbook is uploaded whole`() {
        val d = FakeDrive()
        var a = sync(d, empty.copy(sits = listOf(sit("old", 100))))
        a = sync(d, Sync.deleteAll(a, 1_000))
        // A phone that was never connected, with a sit from before the reset, connects to this account.
        val c = sync(d, empty.copy(sits = listOf(sit("mine", 500))))
        assertEquals(listOf("mine"), c.sits.map { it.id })
        assertEquals(listOf("mine"), d.file!!.sessions.map { it.id })
    }

    @Test fun `Y-08 disconnect empties the app and keeps the settings`() {
        val d = FakeDrive()
        val a = sync(d, empty.copy(sits = listOf(sit("a", 10)), settings = Settings(countdown = Stamped(15, 5))))
        val off = Sync.disconnect(a)
        assertTrue(off.sits.isEmpty()); assertNull(off.logbookId)
        assertEquals(15, off.settings.countdown.value)
        assertEquals(listOf("a"), d.file!!.sessions.map { it.id })   // the history stays in Drive
    }

    @Test fun `Y-15 one file, rewritten in place`() {
        val d = FakeDrive()
        var a = sync(d, empty.copy(sits = listOf(sit("a", 10))))
        repeat(3) { a = sync(d, a) }
        assertEquals(4, d.writes)
        assertEquals(1, d.file!!.sessions.size)
    }

    @Test fun `settings, the last edit wins, and Y-17 sound is not part of it`() {
        val d = FakeDrive()
        var a = sync(d, empty.copy(settings = Settings(buttons = Stamped(TimerButtons.DEFAULTS, 100))))
        var b = sync(d, empty)
        b = b.copy(settings = b.settings.copy(buttons = Stamped(TimerButtons.edit(TimerButtons.DEFAULTS, 6, 48), 200)))
        a = a.copy(settings = a.settings.copy(countdown = Stamped(20, 300)))
        b = sync(d, b); a = sync(d, a); b = sync(d, b)
        assertEquals(48, a.settings.buttons.value[6]); assertEquals(20, b.settings.countdown.value)
        assertFalse(Settings::class.java.declaredFields.any { it.name.contains("sound", true) || it.name.contains("volume", true) })
    }

    @Test fun `unsynced counts sits not yet in Drive`() {
        val d = FakeDrive()
        var a = sync(d, empty.copy(sits = listOf(sit("a", 10))))
        a = a.copy(sits = a.sits + sit("b", 20) + sit("c", 30))
        assertEquals(2, a.unsynced)
    }

    // ---- the Drive card (design 6, Y-08 to Y-11) ----

    @Test fun `Y-08 to Y-11 the four states of the card`() {
        assertEquals(DriveCard.NotConnected, DriveCard.of(null, signedOut = false, online = true, unsynced = 0, reconnectFailed = false))
        assertEquals(DriveCard.Connected, DriveCard.of("a@b", false, true, 0, false))
        assertEquals(DriveCard.Connected, DriveCard.of("a@b", false, false, 0, false))       // offline, all synced
        assertEquals(DriveCard.Offline, DriveCard.of("a@b", false, false, 2, false))         // Y-09: no Disconnect
        assertEquals(DriveCard.SignedOut, DriveCard.of("a@b", true, true, 2, false))         // Y-10
        assertEquals(DriveCard.SignedOutLost, DriveCard.of("a@b", true, true, 2, true))      // Y-11: Disconnect with a warning
        assertTrue(DriveCard.Connected.disconnect); assertFalse(DriveCard.Offline.disconnect); assertFalse(DriveCard.SignedOut.disconnect)
        assertTrue(DriveCard.SignedOutLost.disconnect)
    }
}
