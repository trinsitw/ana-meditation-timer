package com.cannygrind.ana

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.cannygrind.ana.core.Fixture
import com.cannygrind.ana.core.PendingSit
import com.cannygrind.ana.core.Sit
import com.cannygrind.ana.core.SitState
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.Instant
import java.time.LocalDate

/** Thai at 200 % text (design 3b), for a look by eye; only with -Dana.shots=<dir>. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "th-w390dp-h844dp-xhdpi")
class BigTextShots {
    @get:Rule val compose = createComposeRule()
    private val dir = System.getProperty("ana.shots")
    private val sits = Fixture.parse(File("../docs/test_fixtures/golden_sits.csv").readText())
        .map { Sit(it.id, Instant.parse(it.startUtc).toEpochMilli(), it.zone, it.plannedSec, it.actualSec) }
    private val now get() = android.os.SystemClock.elapsedRealtime()

    private fun shot(name: String, scale: Float = 2f, dark: Boolean = true, content: @Composable () -> Unit) {
        assumeTrue(dir != null)
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        android.provider.Settings.Global.putFloat(ctx.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        Engine.init(ctx)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            val d = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(d.density, scale)) { AnaTheme(forceDark = dark) { content() } }
        }
        compose.mainClock.advanceTimeBy(500)
        val img = compose.onRoot().captureToImage().asAndroidBitmap()
        File(dir).mkdirs(); File(dir, "$name.png").outputStream().use { img.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun timer() = shot("200-timer") { TimerScreen(23, {}, {}) }
    @Test fun countdown() = shot("200-countdown") { CountdownScreen(SitState.Countdown(1200, 0, "Asia/Bangkok", now + 7500, 10, null)) }
    @Test fun sitting() = shot("200-sitting") { SittingScreen(SitState.Sitting(1200, 0, "Asia/Bangkok", now - 600_000, 0)) {} }
    @Test fun paused() = shot("200-paused") { PausedScreen(SitState.Paused(1200, 0, "Asia/Bangkok", 600_000)) }
    @Test fun complete() = shot("200-complete") { CompleteScreen(SitState.Complete(PendingSit("x", 0, "Asia/Bangkok", 1200, 1200), true), 23, 24, 171_127) }
    @Test fun settings() = shot("200-settings") { SettingsScreen(sits, {}) {} }
    @Test fun history() = shot("200-history") { HistoryScreen(sits, null, {}) {} }
    @Test @Config(qualifiers = "th-w390dp-h3600dp-xhdpi") fun stats() = shot("200-stats") { StatsScreen(sits, {}, {}, {}, LocalDate.of(2026, 11, 27)) }
    @Test @Config(qualifiers = "th-w390dp-h2600dp-xhdpi") fun statsLight() = shot("light-stats", 1f, false) { StatsScreen(sits, {}, {}, {}, LocalDate.of(2026, 11, 27)) }
    @Test fun countdownLight() = shot("light-countdown", 1f, false) { CountdownScreen(SitState.Countdown(60, 0, "Asia/Bangkok", now + 3500, 10, null)) }
    @Test fun sittingLight() = shot("light-sitting", 1f, false) { SittingScreen(SitState.Sitting(60, 0, "Asia/Bangkok", now - 2000, 0)) {} }
    @Test fun pausedLight() = shot("light-paused", 1f, false) { PausedScreen(SitState.Paused(60, 0, "Asia/Bangkok", 2000)) }
    @Test @Config(qualifiers = "th-w390dp-h1000dp-xhdpi") fun about() = shot("about-th", 1f) { AboutScreen({}) {} }
    @Test @Config(qualifiers = "en-w390dp-h1000dp-xhdpi") fun aboutEn() = shot("about-en", 1f, false) { AboutScreen({}) {} }
    @Test @Config(qualifiers = "th-w390dp-h1400dp-xhdpi") fun aboutBig() = shot("200-about", 2f) { AboutScreen({}) {} }
    @Test @Config(qualifiers = "th-w390dp-h1400dp-xhdpi") fun settingsLight() = shot("light-settings", 1f, false) { SettingsScreen(sits, {}) {} }
}

/** Manual and FAQ side by side (owner, 1 Dec 2026). Pictures only. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "th-w390dp-h844dp-xhdpi")
class HelpShots {
    @get:Rule val compose = createComposeRule()
    private val dir = System.getProperty("ana.shots")
    private fun shot(name: String, content: @Composable () -> Unit) {
        assumeTrue(dir != null)
        compose.setContent { AnaTheme(forceDark = true) { content() } }
        val img = compose.onRoot().captureToImage().asAndroidBitmap()
        File(dir).mkdirs(); File(dir, "$name.png").outputStream().use { img.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
    @Test fun faq() = shot("help-faq") { HelpScreen("faq", "คำถามที่พบบ่อย") {} }
    @Test fun manual() = shot("help-manual") { HelpScreen("manual", "คู่มือ") {} }
}

/** The polish of 1 Dec 2026: the Timer, and the Complete animation frame by frame. Pictures only. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-w390dp-h844dp-xhdpi")
class PolishShots {
    @get:Rule val compose = createComposeRule()
    private val dir = System.getProperty("ana.shots")

    @Test fun timer() {
        assumeTrue(dir != null)
        Engine.init(androidx.test.core.app.ApplicationProvider.getApplicationContext())
        compose.mainClock.autoAdvance = false
        compose.setContent { AnaTheme(forceDark = true) { TimerScreen(12, {}, {}) } }
        compose.mainClock.advanceTimeBy(300)
        val img = compose.onRoot().captureToImage().asAndroidBitmap()
        File(dir).mkdirs(); File(dir, "polish-timer.png").outputStream().use { img.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun complete() {
        assumeTrue(dir != null)
        Engine.init(androidx.test.core.app.ApplicationProvider.getApplicationContext())
        compose.mainClock.autoAdvance = false
        compose.setContent { AnaTheme(forceDark = true) { CompleteScreen(SitState.Complete(PendingSit("x", 0, "UTC", 1200, 1200), false), 11, 12, 669_600) } }
        File(dir, "frames").mkdirs()
        for (i in 0 until 28) {
            val img = compose.onRoot().captureToImage().asAndroidBitmap()
            File(dir, "frames/c%02d.png".format(i)).outputStream().use { img.compress(Bitmap.CompressFormat.PNG, 100, it) }
            compose.mainClock.advanceTimeBy(40)
        }
    }
}
