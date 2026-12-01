package com.cannygrind.ana

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.cannygrind.ana.core.Fixture
import com.cannygrind.ana.core.Sit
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

/** The whole Stats page, golden fixture, for a look by eye; only with -Dana.shots=<dir>. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StatsShots {
    @get:Rule val compose = createComposeRule()
    private val dir = System.getProperty("ana.shots")
    private val sits = Fixture.parse(File("../docs/test_fixtures/golden_sits.csv").readText())
        .map { Sit(it.id, Instant.parse(it.startUtc).toEpochMilli(), it.zone, it.plannedSec, it.actualSec) }

    private fun shot(name: String, list: List<Sit>) {
        assumeTrue(dir != null)
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        android.provider.Settings.Global.putFloat(ctx.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        compose.setContent { AnaTheme(forceDark = true) { StatsScreen(list, {}, {}, {}, LocalDate.of(2026, 11, 27)) } }
        val img = compose.onRoot().captureToImage().asAndroidBitmap()
        File(dir).mkdirs(); File(dir, "$name.png").outputStream().use { img.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test @Config(sdk = [35], qualifiers = "en-w390dp-h2300dp-xhdpi") fun en() = shot("stats-en", sits)
    @Test @Config(sdk = [35], qualifiers = "th-w390dp-h2300dp-xhdpi") fun th() = shot("stats-th", sits)
    @Test @Config(sdk = [35], qualifiers = "en-w390dp-h844dp-xhdpi") fun empty() = shot("stats-empty", emptyList())
}
