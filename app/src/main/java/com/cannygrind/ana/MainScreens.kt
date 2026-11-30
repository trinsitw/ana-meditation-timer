package com.cannygrind.ana

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/** Stage 1 Timer (design 3.2): the ten default buttons, the streak, the two orange banners. Editing comes in Stage 2. */
@Composable
fun TimerScreen(streak: Int, openSettings: () -> Unit) {
    val c = LocalAnaColors.current
    val ctx = LocalContext.current
    var volZero by remember { mutableStateOf(false) }
    var dnd by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { while (true) { volZero = Alerts.alarmVolume(ctx).first == 0; dnd = Alerts.dndBlocksAlarms(ctx); delay(1000) } }
    val last = Engine.store.lastMinutes
    val minLabel = stringResource(R.string.min)
    Column(Modifier.fillMaxSize().background(c.ground).verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.flame, 22.dp, if (streak > 0) c.gold else c.muted, Modifier.padding(start = 4.dp))
            Spacer(Modifier.width(8.dp))
            T("$streak", 20.sp, if (streak > 0) c.text else c.muted, FontWeight.Medium)
            Spacer(Modifier.weight(1f))
            val settings = stringResource(R.string.settings)
            Box(Modifier.size(48.dp).clip(CircleShape).clickable(onClick = openSettings).semantics { contentDescription = settings },
                contentAlignment = Alignment.Center) { Icon(Icons.gear, 24.dp, c.muted) }
        }
        // While Do Not Disturb blocks alarms, Android also reports the alarm volume as 0: only the DND banner then (A-08).
        if (dnd) Banner(stringResource(R.string.dnd_title), stringResource(R.string.not_hear_bell), stringResource(R.string.open_settings)) {
            ctx.startActivity(Intent("android.settings.ZEN_MODE_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } else if (volZero) Banner(stringResource(R.string.volume_zero_title), stringResource(R.string.not_hear_bell), stringResource(R.string.volume_up)) {
            Alerts.volumeUp(ctx)
        }
        Spacer(Modifier.height(16.dp))
        listOf(5, 10, 15, 20, 25, 30, 45, 60, 90, 120).chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                pair.forEach { v ->
                    val sel = v == last
                    val label = stringResource(R.string.minutes_start, v)
                    Box(Modifier.weight(1f).height(112.dp).clip(RoundedCornerShape(24.dp)).background(if (sel) c.selectedFill else c.card)
                        .border(1.5.dp, if (sel) c.gold else c.line, RoundedCornerShape(24.dp)).clickable { Engine.start(v) }
                        .semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
                        T("$v", 54.sp, if (sel) c.goldText else c.text, FontWeight.Light)
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { T(minLabel, 18.sp, c.muted) }
    }
}

@Composable
private fun Banner(title: String, body: String, button: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 8.dp).cardBox(OrangeFill, Orange).clickable(onClick = onClick).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        T(title, 15.sp, Color(0xFFF6C38A), FontWeight.Medium)
        T(body, 13.sp, Color(0xFFD9B58A))
        Box(Modifier.clip(RoundedCornerShape(12.dp)).background(Orange).padding(horizontal = 12.dp, vertical = 8.dp)) {
            T(button, 14.sp, Color(0xFF15120B), FontWeight.Medium)
        }
    }
}

/** Stage 1 Settings: the Alert card and the Countdown card; the rest arrives in Stage 4. Test tools in test builds. */
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val c = LocalAnaColors.current
    val ctx = LocalContext.current
    var set by remember { mutableStateOf(Engine.store.soundSet) }
    var cd by remember { mutableIntStateOf(Engine.store.countdownSec) }
    var vol by remember { mutableStateOf(Alerts.alarmVolume(ctx)) }
    LaunchedEffect(Unit) { while (true) { vol = Alerts.alarmVolume(ctx); delay(1000) } }
    DisposableEffect(Unit) { onDispose { Engine.sounds.stopPreview() } }   // A-04
    Column(Modifier.fillMaxSize().background(c.ground).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Header(stringResource(R.string.settings), onBack)
        Column(Modifier.cardBox(c.card, c.line, 20.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.bell, 20.dp, c.muted); Spacer(Modifier.width(10.dp)); T(stringResource(R.string.alert)) }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(Triple("bell", Icons.bell, R.string.bell), Triple("beep", Icons.beep, R.string.beep), Triple("marimba", Icons.marimba, R.string.marimba))
                    .forEach { (k, ic, name) ->
                        val on = set == k
                        val label = stringResource(name)
                        Box(Modifier.weight(1f).height(64.dp).clip(RoundedCornerShape(16.dp)).background(if (on) c.selectedFill else c.ground)
                            .border(1.5.dp, if (on) c.gold else c.line, RoundedCornerShape(16.dp))
                            .clickable { set = k; Engine.store.soundSet = k; Engine.sounds.preview(k) }
                            .semantics { contentDescription = label }, contentAlignment = Alignment.Center) { Icon(ic, 26.dp, if (on) c.gold else c.muted) }
                    }
            }
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.ground).clickable { Alerts.showVolumeSlider(ctx) }
                .heightIn(min = 48.dp).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.alarm, 20.dp, c.muted); Spacer(Modifier.width(12.dp))
                T(stringResource(R.string.alarm_volume), 15.sp, modifier = Modifier.weight(1f))
                T("${vol.first * 100 / vol.second.coerceAtLeast(1)}% ›", 15.sp, c.muted)
            }
        }
        Column(Modifier.cardBox(c.card, c.line, 20.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row { T(stringResource(R.string.countdown), modifier = Modifier.weight(1f)); T(stringResource(R.string.sec), 14.sp, c.muted) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 10, 15, 20).forEach { s ->
                    val on = cd == s
                    Box(Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).background(if (on) c.selectedFill else c.ground)
                        .border(1.5.dp, if (on) c.gold else c.line, RoundedCornerShape(14.dp)).clickable { cd = s; Engine.store.countdownSec = s },
                        contentAlignment = Alignment.Center) { T("$s", 18.sp, if (on) c.goldText else c.text) }
                }
            }
        }
        if (BuildConfig.TEST_TOOLS) {
            Column(Modifier.cardBox(c.ground, Orange, 20.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                T(stringResource(R.string.test_tools), 14.sp, Orange)
                T(stringResource(R.string.simulate_close_note), 13.sp, c.muted)
                var log by remember { mutableStateOf(Diag.read(ctx)) }
                T(log.ifEmpty { "–" }, 11.sp, c.text)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(12.dp)).background(c.card).clickable {
                        ctx.getSystemService(android.content.ClipboardManager::class.java)
                            .setPrimaryClip(android.content.ClipData.newPlainText("Ana log", "Ana ${BuildConfig.VERSION_NAME}, ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}, Android ${android.os.Build.VERSION.RELEASE}\n" + log))
                    }, contentAlignment = Alignment.Center) { T("Copy log", 14.sp, Orange) }
                    Box(Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(12.dp)).background(c.card).clickable { Diag.clear(ctx); log = "" },
                        contentAlignment = Alignment.Center) { T("Clear log", 14.sp, Orange) }
                }
            }
        }
        T("Ana ${BuildConfig.VERSION_NAME}", 12.sp, c.muted)
    }
}
