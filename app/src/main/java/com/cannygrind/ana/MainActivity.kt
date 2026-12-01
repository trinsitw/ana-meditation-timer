package com.cannygrind.ana

import android.os.Bundle
import android.os.PowerManager
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.animation.togetherWith
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.widthIn
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.cannygrind.ana.core.Days
import com.cannygrind.ana.core.SitState
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val shownAt = SystemClock.uptimeMillis()
        installSplashScreen().setKeepOnScreenCondition { SystemClock.uptimeMillis() - shownAt < 500 }   // design 3.1
        super.onCreate(savedInstanceState)
        Engine.init(this)
        fromTile(intent)
        enableEdgeToEdge()
        setContent {
            val state by Engine.state.collectAsState()
            val sits by Engine.db.sits().all().collectAsState(initial = emptyList())
            var nav by rememberSaveable { mutableStateOf("timer") }
            val calm = remember { android.provider.Settings.Global.getFloat(contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
            val all = remember(sits) { sits.map { it.toSit() } }
            val sitDays = remember(sits) { sits.map { Days.dayOf(it.startWallMs, it.zone) }.toSet() }

            // Countdown, Sitting and Complete may show over the lock screen and turn it on; the first two keep it on.
            LaunchedEffect(state::class) {
                val overLock = state is SitState.Countdown || state is SitState.Sitting || state is SitState.Complete
                setShowWhenLocked(overLock)
                setTurnScreenOn(overLock)
                if (state is SitState.Countdown || state is SitState.Sitting) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                if (state !is SitState.Sitting) setDim(false)
            }

            val sitScreen = state is SitState.Countdown || state is SitState.Sitting || state is SitState.Paused
            AnaTheme {
                val c = LocalAnaColors.current
                LaunchedEffect(sitScreen, c) {
                    val dark = c == DarkColors
                    val style = if (dark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                        else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    enableEdgeToEdge(style, style)
                }
                // Tablets and unfolded phones: the phone layout in a centred column of at most 480 dp (design 3, X-08).
                Box(Modifier.fillMaxSize().background(if (sitScreen) Night.deep else c.ground).safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
                  Box(Modifier.widthIn(max = 480.dp).fillMaxSize()) {
                    // Screens fade into each other (a quarter of a second); not when the phone asks for reduced motion.
                    // Keyed by which screen it is, so the countdown's ticks or a running sit never restart the fade.
                    val fade = if (calm) 0 else 250
                    androidx.compose.animation.AnimatedContent(targetState = state to nav, label = "screens",
                        contentKey = { (st, sc) -> if (st is SitState.Idle) sc else st::class.simpleName },
                        transitionSpec = {
                            androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(fade)) togetherWith
                                androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(fade))
                        }) { (state, screen) ->
                    when (val s = state) {
                        is SitState.Countdown -> CountdownScreen(s)
                        is SitState.Sitting -> SittingScreen(s) { setDim(it) }
                        is SitState.Paused -> PausedScreen(s)
                        is SitState.Complete -> {
                            BackHandler { }   // Back does nothing until Save or Discard (E-06)
                            val today = LocalDate.now()
                            CompleteScreen(s, Days.streak(sitDays, today),
                                Days.streak(sitDays + Days.dayOf(s.sit.startWallMs, s.sit.zone), today),
                                sits.sumOf { it.actualSec.toLong() })
                        }
                        SitState.Idle -> {
                            if (screen != "timer") BackHandler { nav = "timer" }
                            when (screen) {
                                "settings" -> SettingsScreen(all, onBack = { nav = "timer" }) { nav = it }
                                "manual", "faq" -> {
                                    BackHandler { nav = "settings" }
                                    HelpScreen(screen, stringResource(if (screen == "manual") R.string.manual else R.string.faq)) { nav = "settings" }
                                }
                                "about" -> { BackHandler { nav = "settings" }; AboutScreen({ nav = "settings" }) { nav = "licenses" } }
                                "licenses" -> { BackHandler { nav = "about" }; LicensesScreen { nav = "about" } }
                                "stats" -> Refreshable { StatsScreen(all, onBack = { nav = "timer" },
                                    openHistory = { nav = "history" }, openDay = { nav = "day:$it" }) }
                                "history" -> {
                                    BackHandler { nav = "stats" }
                                    Refreshable { HistoryScreen(all, day = null, onBack = { nav = "stats" }) }
                                }
                                else -> if (screen.startsWith("day:")) {
                                    // One day on its own, from Stats' calendar (ST-02).
                                    BackHandler { nav = "stats" }
                                    HistoryScreen(all, day = LocalDate.parse(screen.removePrefix("day:")), onBack = { nav = "stats" })
                                } else TimerScreen(Days.streak(sitDays, LocalDate.now()), openStats = { nav = "stats" }) { nav = "settings" }
                            }
                        }
                    }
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

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        fromTile(intent)
    }

    /** The tile: Ready starts the last used duration (Q-02); any other state just shows its screen (Q-03). */
    private fun fromTile(i: android.content.Intent?) {
        if (i?.action != AnaTile.FROM_TILE) return
        i.action = null
        if (Engine.state.value == com.cannygrind.ana.core.SitState.Idle) Engine.start(Engine.store.lastMinutes)
    }

    override fun onStart() {
        super.onStart()
        com.cannygrind.ana.drive.DriveSync.syncSoon()   // on app open (design 6)
    }

    override fun onStop() {
        super.onStop()
        // Home, another app or a call pauses (or cancels a new sit's countdown); the screen turning off does not (4b).
        if (!isChangingConfigurations && getSystemService(PowerManager::class.java).isInteractive) Engine.onLeftApp()
    }
}

/** Pull to refresh on Stats and History while connected to Drive (design 6). */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@androidx.compose.runtime.Composable
private fun Refreshable(content: @androidx.compose.runtime.Composable () -> Unit) {
    val ui by com.cannygrind.ana.drive.DriveSync.ui.collectAsState()
    if (ui.email == null) content()
    else androidx.compose.material3.pulltorefresh.PullToRefreshBox(isRefreshing = ui.busy, onRefresh = { com.cannygrind.ana.drive.DriveSync.syncSoon() }) { content() }
}
