package com.cannygrind.ana

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.getValue
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.Constraints
import com.cannygrind.ana.core.ConfirmGate
import kotlinx.coroutines.delay
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/**
 * Colours of Countdown, Sitting and Paused, in both themes (owner, 1 Dec 2026: they follow the phone's theme like every
 * other screen). The light set is built from the light tokens of design section 3, kept quiet for a sit.
 */
data class SitPalette(
    val ground: Color, val deep: Color, val card: Color, val line: Color, val text: Color, val muted: Color, val dim: Color,
    val gold: Color, val ringTrack: Color, val sitRing: Color, val sitTrack: Color, val sitText: Color, val onGold: Color,
)

// Sitting and Paused are as bright as Countdown (owner, 1 Dec 2026): the screen itself dims 10 s into a sit, so the
// colours need not. The sit names (deep, dim, sitRing, sitTrack, sitText) now hold Countdown's colours.
val DarkSit = SitPalette(
    ground = Color(0xFF0F1115), deep = Color(0xFF0F1115), card = Color(0xFF1A1D23), line = Color(0xFF2A2E36), text = Color(0xFFE8E6E1),
    muted = Color(0xFF9AA0A6), dim = Color(0xFFE8E6E1), gold = Color(0xFFE0B872), ringTrack = Color(0xFF22262D),
    sitRing = Color(0xFFE0B872), sitTrack = Color(0xFF22262D), sitText = Color(0xFF9AA0A6), onGold = Color(0xFF15120B),
)

val LightSit = SitPalette(
    ground = Color(0xFFF5F2EA), deep = Color(0xFFF5F2EA), card = Color(0xFFFFFFFF), line = Color(0xFFE2DCCD), text = Color(0xFF1F1D18),
    muted = Color(0xFF6B665B), dim = Color(0xFF1F1D18), gold = Color(0xFFA67C2E), ringTrack = Color(0xFFE7E1D3),
    sitRing = Color(0xFFA67C2E), sitTrack = Color(0xFFE7E1D3), sitText = Color(0xFF6B665B), onGold = Color(0xFFFFFFFF),
)

val Night: SitPalette
    @Composable @ReadOnlyComposable get() = if (LocalAnaColors.current == DarkColors) DarkSit else LightSit

val Red = Color(0xFFE0806F)
val Orange = Color(0xFFF0A04B)
val OrangeFill = Color(0xFF2A1E10)

/** Text in IBM Plex Sans Thai. */
@Composable
fun T(s: String, size: TextUnit = 16.sp, color: Color = LocalAnaColors.current.text, weight: FontWeight = FontWeight.Normal,
      modifier: Modifier = Modifier, center: Boolean = false) =
    Text(s, modifier = modifier, style = TextStyle(fontFamily = Plex, fontSize = size, color = color, fontWeight = weight,
        // Tabular figures: every digit is as wide as the others, so a running time never shifts left and right.
        fontFeatureSettings = "tnum",
        textAlign = if (center) androidx.compose.ui.text.style.TextAlign.Center else androidx.compose.ui.text.style.TextAlign.Unspecified))

/**
 * The ground of a full screen: a faint warm light from the top, fading into the ground colour, so the dark theme is
 * not a flat black (and the light theme a touch warmer at the top).
 */
@Composable
fun Modifier.screen(): Modifier {
    val c = LocalAnaColors.current
    val top = androidx.compose.ui.graphics.lerp(c.ground, c.gold, if (c == DarkColors) 0.07f else 0.05f)
    return this.background(androidx.compose.ui.graphics.Brush.verticalGradient(0f to top, 0.5f to c.ground, 1f to c.ground))
}

/** A gentle press: the control sinks a little and springs back, instead of Android's grey ripple. */
@Composable
fun Modifier.pressable(onLongClick: (() -> Unit)? = null, onLongClickLabel: String? = null, onClick: () -> Unit): Modifier {
    val source = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(if (pressed) 0.96f else 1f,
        androidx.compose.animation.core.spring(dampingRatio = 0.6f, stiffness = 600f), label = "press")
    return this.graphicsLayer { scaleX = scale; scaleY = scale }
        .combinedClickable(interactionSource = source, indication = null, onLongClick = onLongClick, onLongClickLabel = onLongClickLabel, onClick = onClick)
}

fun Modifier.cardBox(fill: Color, stroke: Color, radius: Dp = 18.dp) =
    this.clip(RoundedCornerShape(radius)).background(fill).border(1.5.dp, stroke, RoundedCornerShape(radius))

/**
 * Acts only after being held for [millis]; a ring fills while held, letting go early does nothing and a short tap only
 * flashes the ring (design 3.4, 3.5). With TalkBack or Switch Access, the accessibility click is a two-step confirm
 * (design 3c): the first fills half the ring and says [confirmHint], a second within 5 s acts, else it says Cancelled.
 */
@Composable
fun HoldButton(millis: Int, onDone: () -> Unit, label: String, modifier: Modifier = Modifier, color: Color = Red,
               border: Color = Night.line, size: Dp = 72.dp, confirmHint: String = "", content: @Composable () -> Unit) {
    val progress = remember { Animatable(0f) }
    Box(modifier.size(size).clip(CircleShape).border(1.5.dp, border, CircleShape).holdToAct(millis, progress, label, confirmHint, onDone),
        contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            if (progress.value > 0f) {
                drawCircle(color.copy(alpha = 0.18f))
                drawArc(color, -90f, 360f * progress.value, false, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round),
                    topLeft = Offset(2.dp.toPx(), 2.dp.toPx()), size = Size(this.size.width - 4.dp.toPx(), this.size.height - 4.dp.toPx()))
            }
        }
        content()
    }
}

/** The hold of [HoldButton] and of Delete all's wide button: touch holds; accessibility clicks confirm in two steps. */
@Composable
fun Modifier.holdToAct(millis: Int, progress: Animatable<Float, *>, label: String, confirmHint: String, onDone: () -> Unit): Modifier {
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val gate = remember { ConfirmGate(5000) }
    val expiry = remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val cancelled = stringResource(R.string.cancelled)
    val done by rememberUpdatedState(onDone)
    return this.semantics {
        contentDescription = label
        role = Role.Button
        onClick {
            when (gate.activate(SystemClock.uptimeMillis())) {
                ConfirmGate.Result.Armed -> {
                    scope.launch { progress.snapTo(0.5f) }
                    if (confirmHint.isNotEmpty()) view.announceForAccessibility(confirmHint)
                    expiry.value?.cancel()
                    expiry.value = scope.launch {
                        delay(5000)
                        gate.cancel(); progress.snapTo(0f); view.announceForAccessibility(cancelled)
                    }
                }
                ConfirmGate.Result.Act -> { expiry.value?.cancel(); scope.launch { progress.snapTo(0f) }; done() }
            }
            true
        }
    }.pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown()
            gate.cancel()
            val job = scope.launch {
                progress.snapTo(0f)
                progress.animateTo(1f, tween(millis, easing = LinearEasing))
                done()
                progress.snapTo(0f)
            }
            waitForUpOrCancellation()
            if (job.isActive) {
                job.cancel()
                scope.launch { progress.snapTo(0.25f); progress.animateTo(0f, tween(300)) }
            }
        }
    }
}

/** A text size that follows the phone's font size up to [max] sp (design 3b: big numbers grow with a ceiling). */
@Composable
fun capped(base: Float, max: Float): TextUnit {
    val fs = LocalDensity.current.fontScale
    return (minOf(base * fs, max) / fs).sp
}

/**
 * Side by side when everything fits at its natural width, one above the other when it does not (design 3b: change only
 * what no longer fits, only when it no longer fits). In a row the children share the width equally.
 */
@Composable
fun RowOrColumn(modifier: Modifier = Modifier, gap: Dp = 10.dp, equal: Boolean = true, content: @Composable () -> Unit) {
    Layout(content, modifier) { ms, c ->
        val gapPx = gap.roundToPx()
        val fits = ms.sumOf { it.maxIntrinsicWidth(c.maxHeight) } + gapPx * (ms.size - 1) <= c.maxWidth
        if (fits && ms.isNotEmpty()) {
            val each = if (equal) (c.maxWidth - gapPx * (ms.size - 1)) / ms.size else 0
            val ps = ms.map { m -> if (equal) m.measure(Constraints.fixedWidth(each).copy(maxHeight = c.maxHeight)) else m.measure(c.copy(minWidth = 0)) }
            val h = ps.maxOf { it.height }
            layout(c.maxWidth, h) {
                if (equal) { var x = 0; ps.forEach { it.place(x, 0); x += it.width + gapPx } }
                else { ps.first().place(0, (h - ps.first().height) / 2); ps.drop(1).forEach { it.place(c.maxWidth - it.width, (h - it.height) / 2) } }
            }
        } else {
            val ps = ms.map { it.measure(c.copy(minWidth = c.maxWidth, minHeight = 0)) }
            layout(c.maxWidth, ps.sumOf { it.height } + gapPx * (ps.size - 1).coerceAtLeast(0)) {
                var y = 0; ps.forEach { it.place(0, y); y += it.height + gapPx }
            }
        }
    }
}

@Composable
fun Header(title: String, onBack: () -> Unit) {
    val c = LocalAnaColors.current
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onBack).semantics { contentDescription = "back" },
            contentAlignment = Alignment.Center) { Icon(Icons.back, 24.dp, c.text) }
        T(title, 18.sp, modifier = Modifier.weight(1f).padding(start = 4.dp))
    }
}

/** A ring showing a fraction; used for the countdown and the sit (time left). */
@Composable
fun Ring(fraction: Float, size: Dp, color: Color, track: Color, width: Dp = 4.dp) {
    Canvas(Modifier.size(size)) {
        val w = width.toPx()
        drawCircle(track, radius = this.size.minDimension / 2 - w, style = Stroke(w))
        drawArc(color, -90f, 360f * fraction.coerceIn(0f, 1f), false, style = Stroke(w, cap = StrokeCap.Round),
            topLeft = Offset(w, w), size = Size(this.size.width - 2 * w, this.size.height - 2 * w))
    }
}

// ---- tiny line icons, drawn by hand (24 x 24 grid) ----

/** One stroke for every line icon, whatever its size, so small and large icons look like one family. */
val ICON_STROKE = 1.7.dp

object Icons {
    val back: DrawScope.(Color) -> Unit = { c -> line(c, 15f to 6f, 9f to 12f, 15f to 18f) }
    val gear: DrawScope.(Color) -> Unit = { c ->
        line(c, 4f to 7f, 13f to 7f); line(c, 17f to 7f, 20f to 7f); line(c, 4f to 17f, 7f to 17f); line(c, 11f to 17f, 20f to 17f)
        ring(c, 15f, 7f, 2f); ring(c, 9f, 17f, 2f)
    }
    val stats: DrawScope.(Color) -> Unit = { c -> line(c, 5f to 20f, 5f to 11f); line(c, 12f to 20f, 12f to 4f); line(c, 19f to 20f, 19f to 13f) }
    val flame: DrawScope.(Color) -> Unit = { c ->
        val s = size.width / 24f
        val p = Path().apply {
            moveTo(12f * s, 3f * s); cubicTo(13f * s, 6.5f * s, 17f * s, 8.5f * s, 17f * s, 13f * s)
            cubicTo(17f * s, 19.6f * s, 7f * s, 19.6f * s, 7f * s, 13f * s)
            cubicTo(7f * s, 10.5f * s, 8.5f * s, 9f * s, 9.5f * s, 7.5f * s)
            cubicTo(9.8f * s, 9f * s, 10.5f * s, 10f * s, 11.5f * s, 10.5f * s)
            cubicTo(12f * s, 8f * s, 11.5f * s, 5.5f * s, 12f * s, 3f * s); close()
        }
        drawPath(p, c, style = Stroke(ICON_STROKE.toPx()))
    }
    val bin: DrawScope.(Color) -> Unit = { c ->
        line(c, 3f to 6f, 21f to 6f); line(c, 8f to 6f, 8f to 4f, 16f to 4f, 16f to 6f); line(c, 19f to 6f, 18f to 20f, 6f to 20f, 5f to 6f)
    }
    val calendar: DrawScope.(Color) -> Unit = { c ->
        line(c, 3.5f to 5f, 20.5f to 5f, 20.5f to 20.5f, 3.5f to 20.5f, 3.5f to 5f); line(c, 3.5f to 10f, 20.5f to 10f)
        line(c, 8f to 3f, 8f to 7f); line(c, 16f to 3f, 16f to 7f)
    }
    val avg: DrawScope.(Color) -> Unit = { c -> ring(c, 12f, 12f, 7f); line(c, 5f to 19f, 19f to 5f) }
    val cup: DrawScope.(Color) -> Unit = { c ->
        line(c, 8f to 4f, 16f to 4f, 16f to 9f); line(c, 8f to 4f, 8f to 9f)
        val s = size.width / 24f
        drawArc(c, 0f, 180f, false, topLeft = Offset(8f * s, 5f * s), size = Size(8f * s, 8f * s), style = Stroke(ICON_STROKE.toPx(), cap = StrokeCap.Round))
        line(c, 8f to 6f, 5f to 6f); line(c, 16f to 6f, 19f to 6f); line(c, 12f to 13f, 12f to 17f); line(c, 8f to 20f, 16f to 20f)
    }
    val list: DrawScope.(Color) -> Unit = { c ->
        line(c, 8f to 6f, 20f to 6f); line(c, 8f to 12f, 20f to 12f); line(c, 8f to 18f, 20f to 18f)
        ring(c, 4f, 6f, 1f); ring(c, 4f, 12f, 1f); ring(c, 4f, 18f, 1f)
    }
    val cloud: DrawScope.(Color) -> Unit = { c ->
        val s = size.width / 24f
        drawPath(Path().apply {
            moveTo(7f * s, 18f * s); cubicTo(3f * s, 18f * s, 3f * s, 12f * s, 7f * s, 12f * s)
            cubicTo(7.5f * s, 7f * s, 15f * s, 6f * s, 16.5f * s, 10.5f * s); cubicTo(21f * s, 10.5f * s, 21.5f * s, 18f * s, 17f * s, 18f * s); close()
        }, c, style = Stroke(ICON_STROKE.toPx(), join = androidx.compose.ui.graphics.StrokeJoin.Round))
    }
    val cloudOff: DrawScope.(Color) -> Unit = { c -> cloud(c); line(c, 4f to 4f, 20f to 20f) }
    val warning: DrawScope.(Color) -> Unit = { c -> line(c, 12f to 3.5f, 21.5f to 20f, 2.5f to 20f, 12f to 3.5f); line(c, 12f to 9.5f, 12f to 14f); line(c, 12f to 17f, 12.01f to 17f) }
    val phone: DrawScope.(Color) -> Unit = { c -> line(c, 7f to 3f, 17f to 3f, 17f to 21f, 7f to 21f, 7f to 3f); line(c, 11f to 18f, 13f to 18f) }
    val gift: DrawScope.(Color) -> Unit = { c ->
        line(c, 4f to 9f, 20f to 9f, 20f to 13f, 4f to 13f, 4f to 9f); line(c, 5.5f to 13f, 5.5f to 20f, 18.5f to 20f, 18.5f to 13f)
        line(c, 12f to 9f, 12f to 20f); line(c, 12f to 9f, 8f to 5f); line(c, 12f to 9f, 16f to 5f)
    }
    val lock: DrawScope.(Color) -> Unit = { c ->
        line(c, 5f to 11f, 19f to 11f, 19f to 20f, 5f to 20f, 5f to 11f)
        val s = size.width / 24f
        drawArc(c, 180f, 180f, false, topLeft = Offset(8f * s, 4f * s), size = Size(8f * s, 8f * s), style = Stroke(ICON_STROKE.toPx(), cap = StrokeCap.Round))
        line(c, 8f to 8f, 8f to 11f); line(c, 16f to 8f, 16f to 11f)
    }
    val code: DrawScope.(Color) -> Unit = { c -> line(c, 9f to 7f, 4f to 12f, 9f to 17f); line(c, 15f to 7f, 20f to 12f, 15f to 17f) }
    val book: DrawScope.(Color) -> Unit = { c ->
        line(c, 12f to 6f, 12f to 20f); line(c, 12f to 6f, 4f to 5f, 4f to 18f, 12f to 20f); line(c, 12f to 6f, 20f to 5f, 20f to 18f, 12f to 20f)
    }
    val question: DrawScope.(Color) -> Unit = { c ->
        ring(c, 12f, 12f, 9f)
        val s = size.width / 24f
        drawArc(c, 180f, 250f, false, topLeft = Offset(9f * s, 6.5f * s), size = Size(6f * s, 6f * s), style = Stroke(ICON_STROKE.toPx(), cap = StrokeCap.Round))
        line(c, 12f to 12.5f, 12f to 14f); line(c, 12f to 17f, 12.01f to 17f)
    }
    val close: DrawScope.(Color) -> Unit = { c -> line(c, 6f to 6f, 18f to 18f); line(c, 18f to 6f, 6f to 18f) }
    val check: DrawScope.(Color) -> Unit = { c -> line(c, 4f to 12f, 9f to 17f, 20f to 6f) }
    val bell: DrawScope.(Color) -> Unit = { c ->
        val s = size.width / 24f
        drawPath(Path().apply {
            moveTo(6f * s, 17f * s); lineTo(6f * s, 10f * s); cubicTo(6f * s, 2f * s, 18f * s, 2f * s, 18f * s, 10f * s)
            lineTo(18f * s, 17f * s); lineTo(20f * s, 17f * s); lineTo(4f * s, 17f * s); close()
        }, c, style = Stroke(ICON_STROKE.toPx()))
        line(c, 10.5f to 20.5f, 13.5f to 20.5f)
    }
    val beep: DrawScope.(Color) -> Unit = { c -> line(c, 2f to 15f, 5f to 15f, 5f to 9f, 9f to 9f, 9f to 15f, 12f to 15f, 12f to 9f, 16f to 9f, 16f to 15f, 19f to 15f, 19f to 9f, 22f to 9f) }
    val marimba: DrawScope.(Color) -> Unit = { c ->
        line(c, 3f to 4f, 6.5f to 4f, 6.5f to 20f, 3f to 20f, 3f to 4f)
        line(c, 8.5f to 6f, 12f to 6f, 12f to 18f, 8.5f to 18f, 8.5f to 6f)
        line(c, 14f to 8f, 17.5f to 8f, 17.5f to 16f, 14f to 16f, 14f to 8f)
        line(c, 22f to 3f, 18f to 7f)
    }
    val alarm: DrawScope.(Color) -> Unit = { c -> ring(c, 12f, 13f, 7f); line(c, 12f to 10f, 12f to 13f, 14f to 14.5f); line(c, 5f to 4f, 3f to 6f); line(c, 19f to 4f, 21f to 6f) }
    val info: DrawScope.(Color) -> Unit = { c -> ring(c, 12f, 12f, 9f); line(c, 12f to 11f, 12f to 17f); line(c, 12f to 7.5f, 12.01f to 7.5f) }
    val reset: DrawScope.(Color) -> Unit = { c ->
        val s = size.width / 24f
        drawArc(c, 200f, 290f, false, topLeft = Offset(3f * s, 3f * s), size = Size(18f * s, 18f * s), style = Stroke(ICON_STROKE.toPx(), cap = StrokeCap.Round))
        line(c, 3f to 4f, 3f to 9f, 8f to 9f)
    }

    private fun DrawScope.line(c: Color, vararg pts: Pair<Float, Float>) {
        val s = size.width / 24f
        val p = Path()
        pts.forEachIndexed { i, (x, y) -> if (i == 0) p.moveTo(x * s, y * s) else p.lineTo(x * s, y * s) }
        drawPath(p, c, style = Stroke(ICON_STROKE.toPx(), cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
    }

    private fun DrawScope.ring(c: Color, x: Float, y: Float, r: Float) {
        val s = size.width / 24f
        drawCircle(c, r * s, Offset(x * s, y * s), style = Stroke(ICON_STROKE.toPx()))
    }
}

@Composable
fun Icon(draw: DrawScope.(Color) -> Unit, size: Dp, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) { draw(color) }
}
