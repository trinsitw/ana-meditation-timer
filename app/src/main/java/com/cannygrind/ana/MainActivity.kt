package com.cannygrind.ana

import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // The splash shows the logo for at least 0.5 s (design 3.1).
        val shownAt = SystemClock.uptimeMillis()
        installSplashScreen().setKeepOnScreenCondition { SystemClock.uptimeMillis() - shownAt < 500 }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AnaTheme {
                val c = LocalAnaColors.current
                // Stage 0 placeholder: the screens arrive from Stage 1 on (docs/build-plan.md).
                Column(Modifier.fillMaxSize().background(c.ground), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)) {
                    Image(painterResource(R.drawable.ic_splash), contentDescription = "Ana", modifier = Modifier.size(160.dp),
                        colorFilter = ColorFilter.tint(c.gold))
                    Text("Ana · Meditation Timer", style = TextStyle(fontFamily = Plex, fontSize = 18.sp, color = c.text))
                    Text(BuildConfig.VERSION_NAME, style = TextStyle(fontFamily = Plex, fontSize = 13.sp, color = c.muted))
                }
            }
        }
    }
}
