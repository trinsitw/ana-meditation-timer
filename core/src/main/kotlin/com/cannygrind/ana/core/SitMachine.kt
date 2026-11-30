package com.cannygrind.ana.core

/** A finished sit waiting for Save or Discard. startWallMs is when the first countdown began (design section 5). */
data class PendingSit(val id: String, val startWallMs: Long, val zone: String, val plannedSec: Int, val actualSec: Int)

/**
 * The state of a sit. Times named `mono` are the phone's uptime clock in ms (SystemClock.elapsedRealtime): it keeps
 * counting while Ana is closed and starts again at a phone restart. `wall` is epoch ms.
 */
sealed interface SitState {
    data object Idle : SitState

    /** [resumeElapsedMs] is set when this countdown follows ▶ on Paused; null for a new sit. */
    data class Countdown(
        val plannedSec: Int, val startWallMs: Long, val zone: String,
        val endsAtMono: Long, val totalSec: Int, val resumeElapsedMs: Long?, val lastTick: Int = -1,
    ) : SitState

    data class Sitting(
        val plannedSec: Int, val startWallMs: Long, val zone: String,
        val runningSinceMono: Long, val elapsedBeforeMs: Long,
    ) : SitState {
        fun elapsedMs(nowMono: Long) = elapsedBeforeMs + (nowMono - runningSinceMono)
    }

    data class Paused(val plannedSec: Int, val startWallMs: Long, val zone: String, val elapsedMs: Long) : SitState

    data class Complete(val sit: PendingSit, val dndSilenced: Boolean) : SitState
}

enum class Effect { Tick, StartSound, EndSound }

/** The rules of a sit (design 3.3 to 3.5 and 4b), with no clock of its own: every call is given the time. */
class SitMachine(private val countdownSec: Int) {

    fun start(minutes: Int, nowMono: Long, nowWall: Long, zone: String): SitState =
        SitState.Countdown(minutes * 60, nowWall, zone, nowMono + countdownSec * 1000L, countdownSec, null)

    /** Advances the clock: ticks each countdown second, the start sound at second 0, the end sound when time is up. */
    fun tick(s: SitState, nowMono: Long, dndBlocksAlarms: Boolean, newId: String): Pair<SitState, List<Effect>> = when (s) {
        is SitState.Countdown -> {
            val left = s.endsAtMono - nowMono
            if (left <= 0) {
                SitState.Sitting(s.plannedSec, s.startWallMs, s.zone, s.endsAtMono, s.resumeElapsedMs ?: 0L) to listOf(Effect.StartSound)
            } else {
                val sec = ((left + 999) / 1000).toInt()
                if (sec != s.lastTick) s.copy(lastTick = sec) to listOf(Effect.Tick) else s to emptyList()
            }
        }
        is SitState.Sitting ->
            if (s.elapsedMs(nowMono) >= s.plannedSec * 1000L)
                SitState.Complete(PendingSit(newId, s.startWallMs, s.zone, s.plannedSec, s.plannedSec), dndBlocksAlarms) to listOf(Effect.EndSound)
            else s to emptyList()
        else -> s to emptyList()
    }

    /** ✕ on the countdown: a new sit is given up; a countdown after ▶ goes back to Paused unchanged. */
    fun cancel(s: SitState): SitState = when (s) {
        is SitState.Countdown -> s.resumeElapsedMs?.let { SitState.Paused(s.plannedSec, s.startWallMs, s.zone, it) } ?: SitState.Idle
        else -> s
    }

    fun pause(s: SitState, nowMono: Long): SitState =
        if (s is SitState.Sitting) SitState.Paused(s.plannedSec, s.startWallMs, s.zone, s.elapsedMs(nowMono)) else s

    /** ▶: the full countdown again, then the sit goes on from where it stopped. */
    fun resume(s: SitState, nowMono: Long): SitState =
        if (s is SitState.Paused) SitState.Countdown(s.plannedSec, s.startWallMs, s.zone, nowMono + countdownSec * 1000L, countdownSec, s.elapsedMs) else s

    /** ■ held 1 s: no end sound; under a minute is discarded silently. */
    fun endEarly(s: SitState, nowMono: Long, newId: String): SitState {
        val (planned, start, zone, elapsed) = when (s) {
            is SitState.Sitting -> Quad(s.plannedSec, s.startWallMs, s.zone, s.elapsedMs(nowMono))
            is SitState.Paused -> Quad(s.plannedSec, s.startWallMs, s.zone, s.elapsedMs)
            else -> return s
        }
        val actual = (elapsed / 1000).toInt()
        return if (actual < 60) SitState.Idle else SitState.Complete(PendingSit(newId, start, zone, planned, actual), dndSilenced = false)
    }

    /** Home, another app or a call. */
    fun leftApp(s: SitState, nowMono: Long): SitState = when (s) {
        is SitState.Countdown -> cancel(s)
        is SitState.Sitting -> pause(s, nowMono)
        else -> s
    }

    /** Swiping Ana away from recent apps: a running sit is discarded; a pending one stays. */
    fun swipedAway(s: SitState): SitState = when (s) {
        is SitState.Countdown, is SitState.Sitting -> SitState.Idle
        else -> s
    }

    /**
     * Ana starts again with a saved state. Same boot (Android closed Ana): a sit goes on, its time still counted by
     * the uptime clock. After a phone restart: Paused at the time sat when the phone went off ([savedElapsedMs]).
     * A countdown is never resumed: a new sit is dropped, a countdown after ▶ goes back to Paused.
     */
    fun restore(s: SitState, sameBoot: Boolean, savedElapsedMs: Long): SitState = when (s) {
        is SitState.Countdown -> cancel(s)
        is SitState.Sitting -> if (sameBoot) s else SitState.Paused(s.plannedSec, s.startWallMs, s.zone, savedElapsedMs)
        else -> s
    }

    /** Time left of the sit (the number and the ring); during a countdown, the countdown's time left. */
    fun timeLeftMs(s: SitState, nowMono: Long): Long = when (s) {
        is SitState.Countdown -> (s.endsAtMono - nowMono).coerceAtLeast(0)
        is SitState.Sitting -> (s.plannedSec * 1000L - s.elapsedMs(nowMono)).coerceAtLeast(0)
        is SitState.Paused -> (s.plannedSec * 1000L - s.elapsedMs).coerceAtLeast(0)
        else -> 0
    }

    private data class Quad(val planned: Int, val start: Long, val zone: String, val elapsed: Long)
}
