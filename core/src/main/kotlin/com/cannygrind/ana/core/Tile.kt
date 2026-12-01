package com.cannygrind.ana.core

/**
 * The Quick Settings tile (design 3.11): five states. Active (filled) while the clock runs, inactive (outline) when not.
 * The words under `Ana`: the last used minutes, seconds to go, time left, or the minutes waiting for Save or Discard.
 */
data class TileLook(val active: Boolean, val icon: Icon, val line: Line) {
    enum class Icon { Ring, Pause, Check }

    sealed interface Line {
        fun text(min: String): String
        data class Minutes(val n: Int) : Line { override fun text(min: String) = "$n $min" }
        data class Seconds(val n: Int) : Line { override fun text(min: String) = "$n" }
        data class Clock(val ms: Long) : Line {
            override fun text(min: String): String { val s = ((ms + 999) / 1000).coerceAtLeast(0); return "%d:%02d".format(s / 60, s % 60) }
        }
    }

    companion object {
        fun of(s: SitState, lastMinutes: Int, nowMono: Long): TileLook = when (s) {
            SitState.Idle -> TileLook(false, Icon.Ring, Line.Minutes(lastMinutes))
            is SitState.Countdown -> TileLook(true, Icon.Ring, Line.Seconds((((s.endsAtMono - nowMono) + 999) / 1000).toInt().coerceAtLeast(0)))
            is SitState.Sitting -> TileLook(true, Icon.Ring, Line.Clock(s.plannedSec * 1000L - s.elapsedMs(nowMono)))
            is SitState.Paused -> TileLook(false, Icon.Pause, Line.Clock(s.plannedSec * 1000L - s.elapsedMs))
            is SitState.Complete -> TileLook(false, Icon.Check, Line.Minutes(Days.minutes(s.sit.actualSec)))
        }
    }
}
