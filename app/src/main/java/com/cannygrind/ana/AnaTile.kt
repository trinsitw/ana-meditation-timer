package com.cannygrind.ana

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.os.SystemClock
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.cannygrind.ana.core.SitState
import com.cannygrind.ana.core.TileLook
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The Ana tile in Quick Settings (design 3.11, group Q). Filled while the clock runs, outline when not; tapping starts
 * the last used duration when nothing is going on, otherwise opens the screen of the sit. Android asks to unlock first.
 */
class AnaTile : TileService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var ticking: Job? = null

    override fun onStartListening() {
        Engine.init(this)
        ticking?.cancel()
        ticking = scope.launch { while (true) { draw(); delay(if (Engine.state.value.let { it is SitState.Countdown || it is SitState.Sitting }) 1000 else 5000) } }
    }

    override fun onStopListening() { ticking?.cancel() }

    override fun onDestroy() { scope.coroutineContext[Job]?.cancel(); super.onDestroy() }

    private fun draw() {
        val tile = qsTile ?: return
        val look = TileLook.of(Engine.state.value, Engine.store.lastMinutes, SystemClock.elapsedRealtime())
        tile.state = if (look.active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.icon = Icon.createWithResource(this, when (look.icon) {
            TileLook.Icon.Ring -> R.drawable.ic_tile_ring
            TileLook.Icon.Pause -> R.drawable.ic_tile_pause
            TileLook.Icon.Check -> R.drawable.ic_tile_check
        })
        tile.label = "Ana"
        tile.subtitle = look.line.text(getString(R.string.min))
        tile.contentDescription = "Ana, ${tile.subtitle}"
        tile.updateTile()
    }

    override fun onClick() {
        val open = Runnable {
            val i = Intent(this, MainActivity::class.java).setAction(FROM_TILE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (Build.VERSION.SDK_INT >= 34) startActivityAndCollapse(PendingIntent.getActivity(this, 0, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            else @Suppress("DEPRECATION") startActivityAndCollapse(i)
        }
        if (isLocked) unlockAndRun(open) else open.run()   // Q-04
    }

    companion object {
        const val FROM_TILE = "com.cannygrind.ana.FROM_TILE"

        /** Asks Android to redraw the tile after the sit changes state. */
        fun refresh(c: Context) { runCatching { requestListeningState(c, ComponentName(c, AnaTile::class.java)) } }
    }
}
