package com.cannygrind.ana

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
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

/**
 * The Google Play screenshots (docs/store/listing.md), from the real screens with the golden fixture's sits, in
 * English and Thai, 411 x 731 dp at xxhdpi (about 1080 x 1920). Only with -Dana.shots=<dir>.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
abstract class StoreShotsBase(private val lang: String) {
    @get:Rule val compose = createComposeRule()
    private val dir = System.getProperty("ana.shots")
    private val sits = Fixture.parse(File("../docs/test_fixtures/golden_sits.csv").readText())
        .map { Sit(it.id, Instant.parse(it.startUtc).toEpochMilli(), it.zone, it.plannedSec, it.actualSec) }
    private val today = LocalDate.of(2026, 11, 27)
    private val now get() = android.os.SystemClock.elapsedRealtime()

    private fun shot(name: String, dark: Boolean = true, content: @Composable () -> Unit) {
        assumeTrue(dir != null)
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        android.provider.Settings.Global.putFloat(ctx.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        Engine.init(ctx)
        // A normal alarm volume, so no "Alarm volume is 0" banner (the test phone starts at 0).
        ctx.getSystemService(android.media.AudioManager::class.java).setStreamVolume(android.media.AudioManager.STREAM_ALARM, 5, 0)
        compose.mainClock.autoAdvance = false
        compose.setContent { AnaTheme(forceDark = dark) { content() } }
        compose.mainClock.advanceTimeBy(1500)
        val img = compose.onRoot().captureToImage().asAndroidBitmap()
        File(dir, lang).mkdirs(); File(File(dir, lang), "$name.png").outputStream().use { img.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun timer() = shot("01-timer") { TimerScreen(23, {}, {}) }
    @Test fun countdown() = shot("02-countdown") { CountdownScreen(SitState.Countdown(1200, 0, "Asia/Bangkok", now + 6500, 10, null)) }
    @Test fun sitting() = shot("03-sitting") { SittingScreen(SitState.Sitting(1200, 0, "Asia/Bangkok", now - 445_000, 0)) {} }
    @Test fun complete() = shot("04-complete") { CompleteScreen(SitState.Complete(PendingSit("x", 0, "Asia/Bangkok", 1200, 1200), false), 23, 24, 171_127) }
    @Test fun stats() = shot("05-stats") { StatsScreen(sits, {}, {}, {}, today) }
    @Test @Config(qualifiers = "+h2600dp") fun statsAll() = shot("06-stats-tall") { StatsScreen(sits, {}, {}, {}, today) }
    @Test fun history() = shot("07-history") { HistoryScreen(sits, null, {}) {} }
    // For the website (cannygrind.com/ana): the light theme, and text at 200 %.
    @Test fun timerLight() = shot("web-light", dark = false) { TimerScreen(23, {}, {}) }
    @Test @Config(fontScale = 2.0f) fun historyBig() = shot("web-big") { HistoryScreen(sits, null, {}) {} }
}

@Config(sdk = [35], qualifiers = "en-w411dp-h731dp-xxhdpi")
class StoreShotsEn : StoreShotsBase("en")

@Config(sdk = [35], qualifiers = "th-w411dp-h731dp-xxhdpi")
class StoreShotsTh : StoreShotsBase("th")
