package com.cannygrind.ana

import android.os.SystemClock
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cannygrind.ana.core.SitState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Animatable

/** Recomposes every 100 ms while a clock is on screen. */
@Composable
fun rememberNow(): Long {
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(Unit) { while (true) { now = SystemClock.elapsedRealtime(); delay(100) } }
    return now
}

fun clock(ms: Long): String {
    val s = ((ms + 999) / 1000).coerceAtLeast(0)
    return "%d:%02d".format(s / 60, s % 60)
}

/**
 * The ring of Countdown, Sitting and Paused (design 3.3, 3.4): the same size and place on all three, `/ 20 min` always at
 * the same spot under the centre; only the number above it changes. The screens around it keep a 72 dp top and a 72 dp
 * control row, so the ring never moves when one screen follows another.
 */
@Composable
fun Dial(fraction: Float, color: Color, track: Color, width: androidx.compose.ui.unit.Dp, plannedSec: Int,
         labelColor: Color, modifier: Modifier = Modifier, behind: @Composable () -> Unit = {}, number: @Composable () -> Unit) {
    Box(modifier.size(DIAL), contentAlignment = Alignment.Center) {
        behind()
        Ring(fraction, DIAL, color, track, width)
        Box(Modifier.fillMaxSize().padding(bottom = 36.dp), contentAlignment = Alignment.Center) { number() }
        T("/ ${plannedSec / 60} ${stringResource(R.string.min)}", 15.sp, labelColor, modifier = Modifier.offset(y = 56.dp))
    }
}

val DIAL = 280.dp

/** Design 3.3: a large number in the pulsing ring, the planned minutes under it, ✕ to cancel. */
@Composable
fun CountdownScreen(s: SitState.Countdown) {
    val now = rememberNow()
    val left = (s.endsAtMono - now).coerceAtLeast(0)
    val said = stringResource(R.string.say_countdown, s.totalSec)
    val view = LocalView.current
    LaunchedEffect(Unit) { view.announceForAccessibility(said) }   // once on arrival (design 3c)
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(1f, 1.12f, infiniteRepeatable(tween(1000), RepeatMode.Restart), label = "p")
    Column(Modifier.fillMaxSize().background(Night.ground).padding(top = 72.dp, bottom = 64.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Dial(left / (s.totalSec * 1000f), Night.gold, Night.ringTrack, 4.dp, s.plannedSec, Night.muted, behind = {
                Box(Modifier.fillMaxSize().graphicsLayer { scaleX = pulse; scaleY = pulse; alpha = ((1.12f - pulse) * 4f).coerceIn(0f, 1f) }
                    .border(2.dp, Night.gold, CircleShape))
            }) { T("${(left + 999) / 1000}", capped(120f, 120f), Night.text, FontWeight.Light, Modifier.clearAndSetSemantics { }) }
        }
        val cancel = stringResource(R.string.cancel)
        Box(Modifier.height(72.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(64.dp).clip(CircleShape).background(Night.card).border(1.5.dp, Night.line, CircleShape)
                .clickable { Engine.cancelCountdown() }.semantics { contentDescription = cancel }, contentAlignment = Alignment.Center) {
                Icon(Icons.close, 24.dp, Night.text)
            }
        }
    }
}

/** Design 3.4: dim after 10 s, a tap brightens for 10 s, the ring shows the time left, drift each minute. */
@Composable
fun SittingScreen(s: SitState.Sitting, setDim: (Boolean) -> Unit) {
    val now = rememberNow()
    val elapsed = s.elapsedMs(now)
    val left = s.plannedSec * 1000L - elapsed
    var brightUntil by remember { mutableLongStateOf(s.runningSinceMono + 10_000) }
    val dim = now >= brightUntil
    LaunchedEffect(dim) { setDim(dim) }
    val minute = (elapsed / 60_000).toInt()
    val drift = IntOffset(((minute * 7) % 9) - 4, ((minute * 5) % 9) - 4)
    Column(Modifier.fillMaxSize().background(Night.deep)
        .pointerInput(Unit) { detectTapGestures { brightUntil = SystemClock.elapsedRealtime() + 10_000 } }
        .padding(top = 24.dp, bottom = 64.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        // Test builds only (L-07): close Ana the way Android does, in the middle of a real sit.
        Box(Modifier.fillMaxWidth().height(48.dp).wrapContentHeight(unbounded = true), contentAlignment = Alignment.CenterEnd) {
            if (BuildConfig.TEST_TOOLS) T(stringResource(R.string.simulate_close), 13.sp, LocalAnaColors.current.warn,
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { Engine.simulateAndroidClosingAna() }.padding(12.dp))
        }
        Box(Modifier.weight(1f).offset { drift }, contentAlignment = Alignment.Center) {
            Dial(left / (s.plannedSec * 1000f), Night.sitRing, Night.sitTrack, 4.dp, s.plannedSec, Night.sitText) {
                val sec = ((left + 999) / 1000).coerceAtLeast(0)
                val said = stringResource(R.string.say_left, (sec / 60).toInt(), (sec % 60).toInt(), s.plannedSec / 60)
                T(clock(left), capped(64f, 80f), Night.dim, FontWeight.Light, Modifier.clearAndSetSemantics { contentDescription = said })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(40.dp)) {
            val pause = stringResource(R.string.pause)
            Box(Modifier.size(72.dp).clip(CircleShape).border(1.5.dp, Night.line, CircleShape).clickable { Engine.pause() }
                .semantics { contentDescription = pause }, contentAlignment = Alignment.Center) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { repeat(2) { Box(Modifier.size(5.dp, 18.dp).background(Night.sitText, RoundedCornerShape(1.dp))) } }
            }
            HoldButton(1000, { Engine.endEarly() }, stringResource(R.string.end_hold), color = Night.muted, confirmHint = stringResource(R.string.again_end)) {
                Box(Modifier.size(14.dp).background(Night.sitText, RoundedCornerShape(2.dp)))
            }
        }
    }
}

/** Design 4b: time left frozen and fading 100 → 30 → 100 % over 2 s; ▶ and ■. */
@Composable
fun PausedScreen(s: SitState.Paused) {
    val a by rememberInfiniteTransition(label = "fade").animateFloat(1f, 0.3f, infiniteRepeatable(tween(1000), RepeatMode.Reverse), label = "a")
    val left = s.plannedSec * 1000L - s.elapsedMs
    val said = stringResource(R.string.say_paused, (left / 60_000).toInt())
    val view = LocalView.current
    LaunchedEffect(Unit) { view.announceForAccessibility(said) }
    Column(Modifier.fillMaxSize().background(Night.deep).padding(top = 72.dp, bottom = 64.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Dial(left / (s.plannedSec * 1000f), Night.sitRing, Night.sitTrack, 4.dp, s.plannedSec, Night.sitText) {
                T(clock(left), capped(64f, 80f), Night.dim, FontWeight.Light, Modifier.graphicsLayer { alpha = a })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(40.dp)) {
            val resume = stringResource(R.string.resume)
            val onGold = Night.onGold
            Box(Modifier.size(72.dp).clip(CircleShape).background(Night.gold).clickable { Engine.resume() }
                .semantics { contentDescription = resume }, contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(24.dp)) {
                    val k = size.width / 24f
                    drawPath(Path().apply { moveTo(8 * k, 5 * k); lineTo(19.5f * k, 12 * k); lineTo(8 * k, 19 * k); close() }, onGold)
                }
            }
            HoldButton(1000, { Engine.endEarly() }, stringResource(R.string.end_hold), color = Night.muted, confirmHint = stringResource(R.string.again_end)) {
                Box(Modifier.size(14.dp).background(Night.sitText, RoundedCornerShape(2.dp)))
            }
        }
    }
}

/** Design 3.5: minutes sat, the streak and total hours with their change, Save, and Discard held 2 s. */
@Composable
fun CompleteScreen(s: SitState.Complete, streakBefore: Int, streakAfter: Int, totalSecBefore: Long) {
    val c = LocalAnaColors.current
    val early = s.sit.actualSec < s.sit.plannedSec
    val delta = "(+${com.cannygrind.ana.core.Tiles.minutesAdded(s.sit.actualSec)} ${stringResource(R.string.min)})"
    val minutes = s.sit.actualSec / 60
    val ring = remember(s.sit.id) { Animatable(0f) }
    val tick = remember(s.sit.id) { Animatable(0f) }
    val shown = remember(s.sit.id) { mutableIntStateOf(0) }
    val calm = LocalContext.current.let { android.provider.Settings.Global.getFloat(it.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
    LaunchedEffect(s.sit.id) {
        if (calm) { ring.snapTo(1f); tick.snapTo(1f); shown.intValue = minutes; return@LaunchedEffect }
        launch { ring.animateTo(1f, tween(500, easing = FastOutSlowInEasing)) }
        launch { delay(250); tick.animateTo(1f, tween(350, easing = FastOutSlowInEasing)) }
        // The minutes count up over about 0.7 s, easing out, and land on the real number.
        val steps = 24
        for (i in 1..steps) { val f = i / steps.toFloat(); shown.intValue = (minutes * (1 - (1 - f) * (1 - f) * (1 - f))).toInt(); delay(30) }
        shown.intValue = minutes
    }
    val said = stringResource(R.string.say_complete, s.sit.actualSec / 60)
    val view = LocalView.current
    LaunchedEffect(s.sit.id) { view.announceForAccessibility(said) }
    Column(Modifier.fillMaxSize().screen().padding(start = 20.dp, end = 20.dp, top = 56.dp, bottom = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterVertically)) {
            // On arrival the ring closes and the check draws itself, then the minutes count up: a quiet "done".
            Canvas(Modifier.size(72.dp)) {
                val w = 1.5.dp.toPx()
                drawCircle(c.selectedFill)
                drawArc(c.gold, -90f, 360f * ring.value, false, topLeft = Offset(w / 2, w / 2),
                    size = Size(size.width - w, size.height - w), style = Stroke(w))
                val k = size.width / 72f
                val pts = listOf(Offset(25f * k, 37f * k), Offset(32f * k, 44f * k), Offset(47f * k, 29f * k))
                val len1 = (pts[1] - pts[0]).getDistance(); val len2 = (pts[2] - pts[1]).getDistance()
                val drawn = (len1 + len2) * tick.value
                val path = Path().apply {
                    moveTo(pts[0].x, pts[0].y)
                    if (drawn <= len1) lineTo(pts[0].x + (pts[1].x - pts[0].x) * drawn / len1, pts[0].y + (pts[1].y - pts[0].y) * drawn / len1)
                    else { lineTo(pts[1].x, pts[1].y); val f = (drawn - len1) / len2; lineTo(pts[1].x + (pts[2].x - pts[1].x) * f, pts[1].y + (pts[2].y - pts[1].y) * f) }
                }
                if (tick.value > 0f) drawPath(path, c.gold, style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            Row(verticalAlignment = Alignment.Bottom) {
                T("${shown.intValue}", capped(120f, 120f), c.text, FontWeight.Light, Modifier.semantics { contentDescription = "${s.sit.actualSec / 60}" })
                if (early) T(" / ${s.sit.plannedSec / 60}", 32.sp, c.muted, modifier = Modifier.padding(bottom = 22.dp))
                T(" ${stringResource(R.string.min)}", 22.sp, c.muted, modifier = Modifier.padding(bottom = 22.dp))
            }
            if (s.dndSilenced) T("⊖  " + stringResource(R.string.dnd_silenced), 14.sp, c.warn)
            val streakSaid = stringResource(R.string.say_streak, streakAfter, streakAfter - streakBefore)
            val hoursSaid = stringResource(R.string.say_hours, com.cannygrind.ana.core.Tiles.hours(totalSecBefore + s.sit.actualSec).toInt(),
                com.cannygrind.ana.core.Tiles.minutesAdded(s.sit.actualSec))
            // The tiles stack when they no longer fit side by side (design 3b).
            RowOrColumn(Modifier.fillMaxWidth(), gap = 12.dp) {
                Tile(Modifier.clearAndSetSemantics { contentDescription = streakSaid }, Icons.flame, c.gold, "$streakAfter", if (streakAfter > streakBefore) "(+${streakAfter - streakBefore})" else "",
                    stringResource(R.string.day_streak))
                Tile(Modifier.clearAndSetSemantics { contentDescription = hoursSaid }, Icons.alarm, c.muted, "${com.cannygrind.ana.core.Tiles.hours(totalSecBefore + s.sit.actualSec)}", delta, stringResource(R.string.total_hours))
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            HoldButton(2000, { Engine.discard() }, stringResource(R.string.discard_hold), border = c.line, confirmHint = stringResource(R.string.again_discard)) {
                Icon(Icons.bin, 24.dp, c.muted)
            }
            Box(Modifier.weight(1f).height(72.dp).pressable { Engine.save() }.clip(RoundedCornerShape(20.dp)).background(c.gold),
                contentAlignment = Alignment.Center) {
                T(stringResource(R.string.save), 20.sp, Color(0xFF15120B), FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun Tile(modifier: Modifier, icon: androidx.compose.ui.graphics.drawscope.DrawScope.(Color) -> Unit, iconColor: Color,
                 value: String, delta: String, label: String) {
    val c = LocalAnaColors.current
    Column(modifier.cardBox(c.card, c.line, 20.dp).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, 22.dp, iconColor); Spacer(Modifier.width(8.dp)); T(value, 30.sp)
            if (delta.isNotEmpty()) { Spacer(Modifier.width(6.dp)); T(delta, 15.sp, c.goldText) }
        }
        Spacer(Modifier.height(4.dp))
        T(label, 14.sp, c.muted)
    }
}
