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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The whole Stats page, golden fixture, for a look by eye; only with -Dana.shots=<dir>. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StatsShots {
    @get:Rule val compose = createComposeRule()
    private val dir = System.getProperty("ana.shots")
    private val sits = Fixture.parse(File("../docs/test_fixtures/golden_sits.csv").readText())
        .map { Sit(it.id, Instant.parse(it.startUtc).toEpochMilli(), it.zone, it.plannedSec, it.actualSec) }

    private fun shot(name: String, list: List<Sit>, span: String = "Week") {
        assumeTrue(dir != null)
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        Store(ctx).statsSpan = span
        android.provider.Settings.Global.putFloat(ctx.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        compose.setContent { AnaTheme(forceDark = true) { StatsScreen(list, {}, {}, {}, LocalDate.of(2026, 11, 27)) } }
        val img = compose.onRoot().captureToImage().asAndroidBitmap()
        File(dir).mkdirs(); File(dir, "$name.png").outputStream().use { img.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test @Config(sdk = [35], qualifiers = "en-w390dp-h2300dp-xhdpi") fun en() = shot("stats-en", sits)
    @Test @Config(sdk = [35], qualifiers = "th-w390dp-h2300dp-xhdpi") fun th() = shot("stats-th", sits)
    @Test @Config(sdk = [35], qualifiers = "en-w390dp-h2300dp-xhdpi") fun day() = shot("stats-day", sits, "Day")
    @Test @Config(sdk = [35], qualifiers = "th-w390dp-h2300dp-xhdpi") fun month() = shot("stats-month-th", sits, "Month")
    @Test @Config(sdk = [35], qualifiers = "en-w390dp-h844dp-xhdpi") fun empty() = shot("stats-empty", emptyList())
}

/** The two ways to read How long you sit (owner, 1 Dec 2026). Pictures only. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LengthShots {
    @get:Rule val compose = createComposeRule()
    private val dir = System.getProperty("ana.shots")
    private val sits = listOf(10 to 23, 15 to 39, 17 to 6, 20 to 31, 25 to 1, 30 to 16, 45 to 16, 120 to 3, 180 to 2)
        .flatMap { (m, n) -> List(n) { Sit("$m-$it", 0, "UTC", m * 60, m * 60) } }

    private fun shot(name: String) {
        assumeTrue(dir != null)
        compose.setContent {
            AnaTheme(forceDark = true) {
                androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.background(LocalAnaColors.current.ground).padding(20.dp)
                    .cardBox(LocalAnaColors.current.card, LocalAnaColors.current.line, 18.dp).padding(16.dp),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
                    T(androidx.compose.ui.res.stringResource(R.string.length_title), 15.sp)
                    LengthBars(com.cannygrind.ana.core.Stats(sits).lengths())
                }
            }
        }
        val img = compose.onRoot().captureToImage().asAndroidBitmap()
        File(dir).mkdirs(); File(dir, "$name.png").outputStream().use { img.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test @Config(sdk = [35], qualifiers = "th-w390dp-h330dp-xhdpi") fun th() = shot("len-th")
    @Test @Config(sdk = [35], qualifiers = "en-w390dp-h330dp-xhdpi") fun en() = shot("len-en")
}
