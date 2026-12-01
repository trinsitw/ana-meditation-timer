package com.cannygrind.ana

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Two options for the countdown's planned minutes inside the ring (owner, 1 Dec 2026). Pictures only. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "th-w390dp-h844dp-xxhdpi")
class CountdownPreview {
    @get:Rule val compose = createComposeRule()
    private val dir = System.getProperty("ana.shots")

    private val now get() = android.os.SystemClock.elapsedRealtime()

    private fun shot(name: String, content: @Composable () -> Unit) {
        assumeTrue(dir != null)
        compose.mainClock.autoAdvance = false
        compose.setContent { AnaTheme(forceDark = true) { Box(Modifier.fillMaxSize().background(Night.deep)) { content() } } }
        compose.mainClock.advanceTimeBy(50)
        val img = compose.onRoot().captureToImage().asAndroidBitmap()
        File(dir).mkdirs(); File(dir, "$name.png").outputStream().use { img.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun c4() = shot("cd-4") { CountdownScreen(com.cannygrind.ana.core.SitState.Countdown(60, 0, "Asia/Bangkok", now + 3500, 10, null)) }
    @Test fun c20() = shot("cd-20") { CountdownScreen(com.cannygrind.ana.core.SitState.Countdown(1200, 0, "Asia/Bangkok", now + 19500, 20, null)) }
    @Test fun sit() = shot("sit") { SittingScreen(com.cannygrind.ana.core.SitState.Sitting(60, 0, "Asia/Bangkok", now - 2000, 0)) { } }
    @Test fun paused() = shot("paused") { PausedScreen(com.cannygrind.ana.core.SitState.Paused(60, 0, "Asia/Bangkok", 2000)) }
}
