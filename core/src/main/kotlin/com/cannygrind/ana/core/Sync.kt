package com.cannygrind.ana.core

/** A synced setting with the moment it was last changed: the last change wins (owner, 1 Dec 2026). */
data class Stamped<T>(val value: T, val at: Long)

/** The settings that sync (design 6): countdown, last used duration, the ten timer buttons. Sound and volume never do. */
data class Settings(
    val countdown: Stamped<Int> = Stamped(10, 0),
    val last: Stamped<Int> = Stamped(20, 0),
    val buttons: Stamped<List<Int>> = Stamped(TimerButtons.DEFAULTS, 0),
) {
    fun merge(o: Settings) = Settings(newer(countdown, o.countdown), newer(last, o.last), newer(buttons, o.buttons))
    private fun <T> newer(a: Stamped<T>, b: Stamped<T>) = if (b.at > a.at) b else a
}

/** `ana.json` in the Drive app data folder, the one file (design 6). */
data class LogFile(
    val logbookId: String,
    val resetAt: Long,
    val sessions: List<Sit>,
    val deleted: Map<String, Long>,
    val settings: Settings,
)

/**
 * What one device holds: its sits and delete markers, the logbook it last synced with and the reset it has applied,
 * which sits are known to be in Drive, a Delete all done here and not yet synced, and the synced settings.
 */
data class Local(
    val sits: List<Sit> = emptyList(),
    val deleted: Map<String, Long> = emptyMap(),
    val logbookId: String? = null,
    val resetAt: Long = 0,
    val synced: Set<String> = emptySet(),
    val pendingResetAt: Long? = null,
    val settings: Settings = Settings(),
) {
    /** Sits saved here that are not in Drive yet (`2 sits not synced`). */
    val unsynced get() = sits.count { it.id !in synced }
}

/** The sync rules of design section 6, as pure functions; the app reads and writes the file around [merge]. */
object Sync {
    class Result(val local: Local, val file: LogFile)

    /**
     * Merges this device with Drive's file (or no file yet). Union by id; delete markers win; a Delete all (`resetAt`)
     * removes the sits that started before it, but only sits that belonged to the logbook: those already in Drive, and
     * this device's sits that had been synced. A sit that never belonged to it is uploaded whole (Y-16).
     */
    fun merge(local: Local, remote: LogFile?, now: Long, newId: () -> String): Result {
        val pending = local.pendingResetAt
        val remoteReset = remote?.resetAt ?: 0L
        val reset = maxOf(remoteReset, pending ?: 0L, local.resetAt.takeIf { remote == null } ?: 0L)
        val newReset = pending != null && pending > remoteReset
        val logbook = if (remote == null || newReset) newId() else remote.logbookId

        val fromDrive = remote?.sessions.orEmpty().filter { !(newReset && it.startWallMs < reset) }
        val fromHere = local.sits.filter { !(local.resetAt < reset && it.id in local.synced && it.startWallMs < reset) }
        val markers = (remote?.deleted.orEmpty().entries + local.deleted.entries)
            .groupBy({ it.key }, { it.value }).mapValues { it.value.max() }
            .filterValues { it >= reset }
        val sessions = (fromDrive + fromHere).distinctBy { it.id }.filter { it.id !in markers }.sortedBy { it.startWallMs }
        val settings = remote?.settings?.let { local.settings.merge(it) } ?: local.settings

        val file = LogFile(logbook, reset, sessions, markers, settings)
        val after = Local(sessions, markers, logbook, reset, sessions.map { it.id }.toSet(), null, settings)
        return Result(after, file)
    }

    /** Hold the bin in History: gone here, with a marker for the other devices. */
    fun delete(local: Local, id: String, at: Long) =
        local.copy(sits = local.sits.filter { it.id != id }, deleted = local.deleted + (id to at))

    /**
     * Delete all history. Connected: everything goes here at once, and the reset reaches Drive at the next sync, even
     * from offline. Not connected: only this device's history (the app holds nothing that is also in Drive).
     */
    fun deleteAll(local: Local, at: Long) =
        local.copy(sits = emptyList(), deleted = emptyMap(), pendingResetAt = if (local.logbookId != null) at else null)

    /** Disconnect, after a last sync: the history leaves the app and stays in that account's Drive; settings stay. */
    fun disconnect(local: Local) = Local(settings = local.settings)
}

/** The four states of the Drive card (design 6, boards 6 and 6b to 6d), and whether Disconnect is offered. */
enum class DriveCard(val disconnect: Boolean) {
    NotConnected(false), Connected(true), Offline(false), SignedOut(false),
    /** Reconnect failed for good: Disconnect comes back, warning that unsynced sits will be lost (Y-11). */
    SignedOutLost(true);

    companion object {
        fun of(email: String?, signedOut: Boolean, online: Boolean, unsynced: Int, reconnectFailed: Boolean) = when {
            email == null -> NotConnected
            signedOut -> if (reconnectFailed) SignedOutLost else SignedOut
            !online && unsynced > 0 -> Offline
            else -> Connected
        }
    }
}
