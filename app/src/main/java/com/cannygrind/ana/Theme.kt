package com.cannygrind.ana

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

/** Colour tokens from docs/design.md section 3 (dark and light). */
data class AnaColors(
    val ground: Color, val card: Color, val line: Color, val text: Color, val muted: Color,
    val gold: Color, val goldText: Color, val selectedFill: Color,
    /** Warnings in words (DND line, Drive status, errors); readable at 4.5:1 or more on ground and cards. */
    val warn: Color,
)

val DarkColors = AnaColors(
    ground = Color(0xFF0F1115), card = Color(0xFF1A1D23), line = Color(0xFF2A2E36), text = Color(0xFFE8E6E1),
    muted = Color(0xFF9AA0A6), gold = Color(0xFFE0B872), goldText = Color(0xFFE0B872), selectedFill = Color(0xFF1E1A12),
    warn = Color(0xFFF0A04B),
)

val LightColors = AnaColors(
    ground = Color(0xFFF5F2EA), card = Color(0xFFFFFFFF), line = Color(0xFFE2DCCD), text = Color(0xFF1F1D18),
    muted = Color(0xFF6B665B), gold = Color(0xFFA67C2E), goldText = Color(0xFF86631F), selectedFill = Color(0xFFFBF3E0),
    warn = Color(0xFFA9520E),
)

/** IBM Plex Sans Thai (OFL), which also carries IBM Plex Sans's Latin letters, so one family serves both languages. */
val Plex = FontFamily(
    Font(R.font.plex_thai_light, FontWeight.Light),
    Font(R.font.plex_thai_regular, FontWeight.Normal),
    Font(R.font.plex_thai_medium, FontWeight.Medium),
)

val LocalAnaColors = staticCompositionLocalOf { DarkColors }

/** Follows the system theme; there is no theme switch in Ana. [forceDark] is for pictures in tests only. */
@Composable
fun AnaTheme(forceDark: Boolean = false, content: @Composable () -> Unit) {
    val colors = if (forceDark || isSystemInDarkTheme()) DarkColors else LightColors
    CompositionLocalProvider(LocalAnaColors provides colors, content = content)
}
