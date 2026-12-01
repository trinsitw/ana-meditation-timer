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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.role
import com.cannygrind.ana.core.TimerButtons
import kotlinx.coroutines.launch

/** Timer (design 3.2): the ten buttons, the streak, the two orange banners; long-press a button to change it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimerScreen(streak: Int, openStats: () -> Unit, openSettings: () -> Unit) {
    val c = LocalAnaColors.current
    val ctx = LocalContext.current
    var volZero by remember { mutableStateOf(false) }
    var dnd by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { while (true) { volZero = Alerts.alarmVolume(ctx).first == 0; dnd = Alerts.dndBlocksAlarms(ctx); delay(1000) } }
    var buttons by remember { mutableStateOf(Engine.store.buttons) }
    var editing by remember { mutableStateOf<Int?>(null) }
    val last = Engine.store.lastMinutes
    val minLabel = stringResource(R.string.min)
    val editLabel = stringResource(R.string.edit)
    Column(Modifier.fillMaxSize().screen().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.flame, 22.dp, if (streak > 0) c.gold else c.muted, Modifier.padding(start = 4.dp))
            Spacer(Modifier.width(8.dp))
            T("$streak", 20.sp, if (streak > 0) c.text else c.muted, FontWeight.Medium)
            Spacer(Modifier.weight(1f))
            val stats = stringResource(R.string.stats)
            Box(Modifier.size(48.dp).clip(CircleShape).clickable(onClick = openStats).semantics { contentDescription = stats },
                contentAlignment = Alignment.Center) { Icon(Icons.stats, 24.dp, c.muted) }
            Spacer(Modifier.width(4.dp))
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
        buttons.withIndex().chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                pair.forEach { (i, v) ->
                    val sel = v == last
                    val label = stringResource(R.string.minutes_start, v)
                    // The last used value: a gold edge with a soft glow around it; the others a fine line.
                    Box(Modifier.weight(1f).height(112.dp)
                        .pressable(onLongClick = { editing = i }, onLongClickLabel = editLabel) { Engine.start(v) }
                        .drawBehind {
                            if (sel) for (k in 1..3) drawRoundRect(c.gold.copy(alpha = 0.10f / k), Offset(-k * 2.dp.toPx(), -k * 2.dp.toPx()),
                                Size(size.width + k * 4.dp.toPx(), size.height + k * 4.dp.toPx()), CornerRadius((24 + k * 2).dp.toPx()))
                        }
                        .clip(RoundedCornerShape(24.dp)).background(if (sel) c.selectedFill else c.card)
                        .border(if (sel) 1.5.dp else 1.dp, if (sel) c.gold else c.line, RoundedCornerShape(24.dp))
                        .semantics {
                            contentDescription = label
                            customActions = listOf(CustomAccessibilityAction(editLabel) { editing = i; true })
                        }, contentAlignment = Alignment.Center) {
                        T("$v", capped(54f, 64f), if (sel) c.goldText else c.text, FontWeight.Light)
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { T(minLabel, 18.sp, c.muted) }
    }
    editing?.let { i ->
        EditButtonSheet(buttons[i], onDismiss = { editing = null }) { v ->
            buttons = TimerButtons.edit(buttons, i, v)
            Engine.store.buttons = buttons
            editing = null
        }
    }
}

/** Board 2b: the value in large gold digits, − and + (1 minute a tap, hold to repeat, 1 to 240), Save. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditButtonSheet(start: Int, onDismiss: () -> Unit, onSave: (Int) -> Unit) {
    val c = LocalAnaColors.current
    var v by remember { mutableIntStateOf(start) }
    val title = stringResource(R.string.change_button)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.card, modifier = Modifier.semantics { paneTitle = title }) {
        Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 32.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                StepButton(stringResource(R.string.one_less), plus = false) { v = TimerButtons.step(v, -1) }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    T("$v", 80.sp, c.gold, FontWeight.Light)
                    T(stringResource(R.string.min), 16.sp, c.muted)
                }
                StepButton(stringResource(R.string.one_more), plus = true) { v = TimerButtons.step(v, +1) }
            }
            Row(Modifier.fillMaxWidth().height(64.dp).pressable { onSave(v) }.clip(RoundedCornerShape(20.dp)).background(c.gold),
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.check, 20.dp, Color(0xFF15120B)); Spacer(Modifier.width(10.dp))
                T(stringResource(R.string.save), 18.sp, Color(0xFF15120B), FontWeight.Medium)
            }
        }
    }
}

/** One step on a tap; held, it repeats (T-05). TalkBack activates it one step at a time. */
@Composable
private fun StepButton(label: String, plus: Boolean, step: () -> Unit) {
    val c = LocalAnaColors.current
    val scope = rememberCoroutineScope()
    val now by rememberUpdatedState(step)
    Box(Modifier.size(72.dp).clip(CircleShape).background(c.ground).border(1.5.dp, c.line, CircleShape)
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown()
                now()
                val job = scope.launch { delay(450); while (true) { now(); delay(70) } }
                waitForUpOrCancellation()
                job.cancel()
            }
        }
        .semantics { contentDescription = label; role = Role.Button; onClick { now(); true } },
        contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(26.dp)) {
            val w = 2.dp.toPx()
            drawLine(c.text, Offset(size.width * 0.2f, size.height / 2), Offset(size.width * 0.8f, size.height / 2), w, StrokeCap.Round)
            if (plus) drawLine(c.text, Offset(size.width / 2, size.height * 0.2f), Offset(size.width / 2, size.height * 0.8f), w, StrokeCap.Round)
        }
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

/**
 * Settings (design 3.8): Alert, Countdown, Google Drive, Reset timer buttons, Manual, FAQ, About, Delete all history.
 * Test tools in test builds.
 */
@Composable
fun SettingsScreen(sits: List<com.cannygrind.ana.core.Sit>, onBack: () -> Unit, open: (String) -> Unit) {
    val c = LocalAnaColors.current
    val ctx = LocalContext.current
    var set by remember { mutableStateOf(Engine.store.soundSet) }
    var cd by remember { mutableIntStateOf(Engine.store.countdownSec) }
    var vol by remember { mutableStateOf(Alerts.alarmVolume(ctx)) }
    LaunchedEffect(Unit) { while (true) { vol = Alerts.alarmVolume(ctx); delay(1000) } }
    DisposableEffect(Unit) { onDispose { Engine.sounds.stopPreview() } }   // A-04
    Column(Modifier.fillMaxSize().screen().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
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
                            .pressable { set = k; Engine.store.soundSet = k; Engine.sounds.preview(ctx, k) }
                            .semantics { contentDescription = label }, contentAlignment = Alignment.Center) { Icon(ic, 26.dp, if (on) c.gold else c.muted) }
                    }
            }
            // The value drops under the label when they no longer fit side by side (design 3b).
            RowOrColumn(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.ground).clickable { Alerts.showVolumeSlider(ctx) }
                .heightIn(min = 48.dp).padding(12.dp), gap = 4.dp, equal = false) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.alarm, 20.dp, c.muted); Spacer(Modifier.width(12.dp)); T(stringResource(R.string.alarm_volume), 15.sp)
                }
                T("${vol.first * 100 / vol.second.coerceAtLeast(1)}% ›", 15.sp, c.muted)
            }
        }
        Column(Modifier.cardBox(c.card, c.line, 20.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            RowOrColumn(gap = 2.dp, equal = false) { T(stringResource(R.string.countdown)); T(stringResource(R.string.sec), 14.sp, c.muted) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 10, 15, 20).forEach { s ->
                    val on = cd == s
                    Box(Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).background(if (on) c.selectedFill else c.ground)
                        .border(1.5.dp, if (on) c.gold else c.line, RoundedCornerShape(14.dp)).pressable { cd = s; Engine.store.countdownSec = s },
                        contentAlignment = Alignment.Center) { T("$s", 18.sp, if (on) c.goldText else c.text) }
                }
            }
        }
        DriveCard()
        SettingsRow(Icons.reset, stringResource(R.string.reset_buttons), arrow = false) { Engine.store.buttons = TimerButtons.DEFAULTS }
        SettingsRow(Icons.book, stringResource(R.string.manual)) { open("manual") }
        SettingsRow(Icons.question, stringResource(R.string.faq)) { open("faq") }
        SettingsRow(Icons.info, stringResource(R.string.about)) { open("about") }
        var deleting by remember { mutableStateOf(false) }
        SettingsRow(Icons.bin, stringResource(R.string.delete_all), Red, arrow = false) { deleting = true }
        if (deleting) {
            val st = remember(sits) { com.cannygrind.ana.core.Stats(sits) }
            DeleteAllSheet(sits.size, st.totalSec / 3600, st.streak(java.time.LocalDate.now()), { deleting = false }) {
                Engine.deleteAll(); deleting = false
            }
        }
        if (BuildConfig.TEST_TOOLS) {
            Column(Modifier.cardBox(c.ground, c.warn, 20.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                T(stringResource(R.string.test_tools), 14.sp, c.warn)
                T(stringResource(R.string.simulate_close_note), 13.sp, c.muted)
                var log by remember { mutableStateOf(Diag.read(ctx)) }
                T(log.ifEmpty { "–" }, 11.sp, c.text)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(12.dp)).background(c.card).clickable {
                        ctx.getSystemService(android.content.ClipboardManager::class.java)
                            .setPrimaryClip(android.content.ClipData.newPlainText("Ana log", "Ana ${BuildConfig.VERSION_NAME}, ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}, Android ${android.os.Build.VERSION.RELEASE}\n" + log))
                    }, contentAlignment = Alignment.Center) { T("Copy log", 14.sp, c.warn) }
                    Box(Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(12.dp)).background(c.card).clickable { Diag.clear(ctx); log = "" },
                        contentAlignment = Alignment.Center) { T("Clear log", 14.sp, c.warn) }
                }
            }
        }
        T("Ana ${BuildConfig.VERSION_NAME}", 12.sp, c.muted)
    }
}
