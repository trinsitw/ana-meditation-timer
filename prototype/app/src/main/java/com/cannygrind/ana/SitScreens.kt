package com.cannygrind.ana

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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.os.SystemClock
import androidx.compose.foundation.layout.offset
import kotlinx.coroutines.delay

/** Recomposes every 100 ms while a clock is shown. */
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

@Composable
fun Ring(fraction: Float, size: Int, color: Color, track: Color, width: Float = 4f) {
    Canvas(Modifier.size(size.dp)) {
        val w = width.dp.toPx()
        drawCircle(track, radius = this.size.minDimension / 2 - w, style = Stroke(w))
        drawArc(color, -90f, 360f * fraction.coerceIn(0f, 1f), false, style = Stroke(w, cap = StrokeCap.Round),
            topLeft = androidx.compose.ui.geometry.Offset(w, w),
            size = androidx.compose.ui.geometry.Size(this.size.width - 2 * w, this.size.height - 2 * w))
    }
}

@Composable
fun CountdownScreen(p: Phase.Countdown) {
    val now = rememberNow()
    val left = p.endsAt - now
    val pulse = rememberInfiniteTransition(label = "pulse")
    val scale by pulse.animateFloat(1f, 1.12f, infiniteRepeatable(tween(1000), RepeatMode.Restart), label = "s")
    Column(Modifier.fillMaxSize().background(C.ground).padding(top = 72.dp, bottom = 64.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        T("${p.plannedSec / 60} ${tr("min", "นาที")}", 18.sp, C.muted)
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Box(Modifier.size(260.dp).graphicsLayer { scaleX = scale; scaleY = scale; alpha = ((1.12f - scale) * 4f).coerceIn(0f, 1f) }.border(2.dp, C.gold, CircleShape))
            Ring(left / (p.totalSec * 1000f), 260, C.gold, Color(0xFF22262D))
            T("${((left + 999) / 1000).coerceAtLeast(0)}", 112.sp, weight = FontWeight.Light)
        }
        Box(Modifier.size(64.dp).clip(CircleShape).background(C.card).border(1.5.dp, C.line, CircleShape)
            .clickable { Engine.cancelCountdown() }, contentAlignment = Alignment.Center) {
            Icon(Icons.close, 24.dp, C.text)
        }
    }
}

@Composable
fun SittingScreen(p: Phase.Sitting, setDim: (Boolean) -> Unit) {
    val now = rememberNow()
    val elapsed = p.elapsedMs(now)
    val left = p.plannedSec * 1000L - elapsed
    // Dim 10 s after the sit begins; a tap brings brightness back for 10 s.
    var brightUntil by remember { mutableLongStateOf(p.runningSince + 10_000) }
    LaunchedEffect(now >= brightUntil) { setDim(now >= brightUntil) }
    // OLED care: drift a few pixels every minute.
    val minute = (elapsed / 60_000).toInt()
    val drift = IntOffset(((minute * 7) % 9) - 4, ((minute * 5) % 9) - 4)
    Column(Modifier.fillMaxSize().background(C.night).pointerInput(Unit) { detectTapGestures { brightUntil = SystemClock.elapsedRealtime() + 10_000 } }
        .padding(top = 72.dp, bottom = 64.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f).offset { drift }, contentAlignment = Alignment.Center) {
            Ring(left / (p.plannedSec * 1000f), 280, Color(0xFF5C4E33), Color(0xFF15171B), 2f)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                T(clock(left), 64.sp, Color(0xFF6E737B), FontWeight.Light)
                T("/ ${p.plannedSec / 60} ${tr("min", "นาที")}", 15.sp, Color(0xFF8E949C))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(40.dp)) {
            Box(Modifier.size(72.dp).clip(CircleShape).border(1.5.dp, C.line, CircleShape).clickable { Engine.pause() }, contentAlignment = Alignment.Center) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { repeat(2) { Box(Modifier.size(5.dp, 18.dp).background(Color(0xFF8E949C), RoundedCornerShape(1.dp))) } }
            }
            HoldButton(1000, { Engine.endEarly() }, color = C.muted) {
                Box(Modifier.size(14.dp).background(Color(0xFF8E949C), RoundedCornerShape(2.dp)))
            }
        }
    }
}

@Composable
fun PausedScreen(p: Phase.Paused) {
    val t = rememberInfiniteTransition(label = "fade")
    val a by t.animateFloat(1f, 0.3f, infiniteRepeatable(tween(1000), RepeatMode.Reverse), label = "a")
    Column(Modifier.fillMaxSize().background(C.night).padding(top = 72.dp, bottom = 64.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Ring((p.plannedSec * 1000L - p.elapsedMs) / (p.plannedSec * 1000f), 280, Color(0xFF5C4E33), Color(0xFF15171B), 2f)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                T(clock(p.plannedSec * 1000L - p.elapsedMs), 64.sp, Color(0xFF6E737B), FontWeight.Light, Modifier.alpha(a))
                T("/ ${p.plannedSec / 60} ${tr("min", "นาที")}", 15.sp, Color(0xFF8E949C))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(40.dp)) {
            Box(Modifier.size(72.dp).clip(CircleShape).background(C.gold).clickable { Engine.resume() }, contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(24.dp)) {
                    val s = size.width / 24f
                    drawPath(androidx.compose.ui.graphics.Path().apply { moveTo(8 * s, 5 * s); lineTo(19.5f * s, 12 * s); lineTo(8 * s, 19 * s); close() }, Color(0xFF15120B))
                }
            }
            HoldButton(1000, { Engine.endEarly() }, color = C.muted) {
                Box(Modifier.size(14.dp).background(Color(0xFF8E949C), RoundedCornerShape(2.dp)))
            }
        }
    }
}

@Composable
fun CompleteScreen(p: Phase.Complete) {
    val sits = remember { Engine.store.sits() }
    val today = java.time.LocalDate.now()
    val daysBefore = sits.map { it.day }.toSet()
    val before = Calc.streak(daysBefore, today)
    val after = Calc.streak(daysBefore + p.sit.day, today)
    val totalBefore = Calc.totalSec(sits)
    val early = p.sit.actualSec < p.sit.plannedSec
    Column(Modifier.fillMaxSize().background(C.ground).padding(start = 20.dp, end = 20.dp, top = 56.dp, bottom = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterVertically)) {
            Box(Modifier.size(72.dp).clip(CircleShape).background(C.selFill).border(1.5.dp, C.gold, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.check, 30.dp, C.gold)
            }
            Row(verticalAlignment = Alignment.Bottom) {
                T("${p.sit.minutes}", 120.sp, weight = FontWeight.Light)
                if (early) T(" / ${p.sit.plannedMin}", 32.sp, C.dim, modifier = Modifier.padding(bottom = 22.dp))
                T(" ${tr("min", "นาที")}", 22.sp, C.muted, modifier = Modifier.padding(bottom = 22.dp))
            }
            if (p.dndSilenced) T("⊖  " + tr("Do Not Disturb silenced the end bell", "โหมดห้ามรบกวนปิดเสียงจบไว้"), 14.sp, C.orange)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Tile(Modifier.weight(1f), Icons.flame, C.gold, "$after", if (after > before) "+${after - before}" else "", tr("day streak", "วันติดต่อกัน"))
                Tile(Modifier.weight(1f), Icons.alarm, C.muted, "${(totalBefore + p.sit.actualSec) / 3600}", "+%.1f".format(p.sit.actualSec / 3600.0).let { if (it == "+0.0") "" else it } /* a sit under 3 minutes adds no visible tenth */, tr("total hours", "ชั่วโมงรวม"))
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            HoldButton(2000, { Engine.discard() }) { Icon(Icons.bin, 24.dp, C.muted) }
            Box(Modifier.weight(1f).height(72.dp).clip(RoundedCornerShape(20.dp)).background(C.gold).clickable { Engine.save() }, contentAlignment = Alignment.Center) {
                T(tr("Save", "บันทึก"), 20.sp, Color(0xFF15120B), FontWeight.Medium)
            }
        }
    }
}

@Composable
fun Tile(modifier: Modifier, icon: androidx.compose.ui.graphics.drawscope.DrawScope.(Color) -> Unit, iconColor: Color, value: String, delta: String, label: String) {
    Column(modifier.cardBox(20.dp).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, 22.dp, iconColor)
            Spacer(Modifier.width(8.dp))
            T(value, 30.sp)
            if (delta.isNotEmpty()) { Spacer(Modifier.width(6.dp)); T(delta, 15.sp, C.gold) }
        }
        Spacer(Modifier.height(4.dp))
        T(label, 14.sp, C.muted)
    }
}
