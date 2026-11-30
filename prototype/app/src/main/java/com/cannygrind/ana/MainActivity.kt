package com.cannygrind.ana

import android.os.Bundle
import android.os.PowerManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Engine.init(this)
        // Ana is drawn dark in the prototype, so the status bar icons are always light.
        enableEdgeToEdge(SystemBarStyle.dark(android.graphics.Color.TRANSPARENT), SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        setContent {
            val phase by Engine.phase.collectAsState()
            var screen by remember { mutableStateOf("timer") }
            var day by remember { mutableStateOf<LocalDate?>(null) }

            // Countdown, Sitting and Complete may show over the lock screen and turn the screen on (the end-of-sit experiment).
            LaunchedEffect(phase::class) {
                val overLock = phase is Phase.Countdown || phase is Phase.Sitting || phase is Phase.Complete
                val km = getSystemService(android.app.KeyguardManager::class.java)
                if (!overLock && km.isKeyguardLocked) {
                    // Save or Discard on the lock screen: ask for the usual unlock (PIN, fingerprint, face) and land in Ana.
                    // Only after the user unlocks or cancels does Ana stop showing over the lock screen.
                    km.requestDismissKeyguard(this@MainActivity, object : android.app.KeyguardManager.KeyguardDismissCallback() {
                        override fun onDismissSucceeded() { setShowWhenLocked(false); setTurnScreenOn(false) }
                        override fun onDismissCancelled() { setShowWhenLocked(false); setTurnScreenOn(false) }
                        override fun onDismissError() { setShowWhenLocked(false); setTurnScreenOn(false) }
                    })
                } else {
                    setShowWhenLocked(overLock)
                    setTurnScreenOn(overLock)
                }
                if (phase is Phase.Countdown || phase is Phase.Sitting) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                if (phase !is Phase.Sitting) setDim(false)
            }

            Box(Modifier.fillMaxSize().background(C.ground).safeDrawingPadding()) {
                when (val p = phase) {
                    is Phase.Countdown -> CountdownScreen(p)
                    is Phase.Sitting -> SittingScreen(p) { setDim(it) }
                    is Phase.Paused -> PausedScreen(p)
                    is Phase.Complete -> { BackHandler { /* Back does nothing until Save or Discard */ }; CompleteScreen(p) }
                    Phase.Idle -> {
                        if (screen != "timer") BackHandler { screen = when (screen) { "history", "day" -> "stats"; "manual", "faq" -> "settings"; else -> "timer" } }
                        when (screen) {
                            "stats" -> StatsScreen({ screen = it }) { day = it; screen = "day" }
                            "history" -> HistoryScreen({ screen = "stats" }, null)
                            "day" -> HistoryScreen({ screen = "stats" }, day)
                            "settings" -> SettingsScreen { screen = it }
                            "manual", "faq" -> HelpScreen(screen) { screen = "settings" }
                            else -> TimerScreen { screen = it }
                        }
                    }
                }
            }
        }
    }

    private fun setDim(dim: Boolean) {
        val lp = window.attributes
        lp.screenBrightness = if (dim) 0.02f else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        window.attributes = lp
    }

    override fun onStop() {
        super.onStop()
        // Home, another app or a call pauses the sit; the screen turning off does not.
        val interactive = getSystemService(PowerManager::class.java).isInteractive
        if (!isChangingConfigurations && interactive) Engine.onLeftApp()
    }
}
