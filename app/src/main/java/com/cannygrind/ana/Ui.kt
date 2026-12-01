package com.cannygrind.ana

import androidx.compose.animation.core.Animatable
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

/** Colours of the sit screens, which stay dark in both themes (design section 3). */
object Night {
    val ground = Color(0xFF0F1115)
    val deep = Color(0xFF07080A)
    val card = Color(0xFF1A1D23)
    val line = Color(0xFF2A2E36)
    val text = Color(0xFFE8E6E1)
    val muted = Color(0xFF9AA0A6)
    val dim = Color(0xFF6E737B)
    val gold = Color(0xFFE0B872)
    val ringTrack = Color(0xFF22262D)
    val sitRing = Color(0xFF5C4E33)
    val sitTrack = Color(0xFF15171B)
    val sitText = Color(0xFF8E949C)
}

val Red = Color(0xFFE0806F)
val Orange = Color(0xFFF0A04B)
val OrangeFill = Color(0xFF2A1E10)

/** Text in IBM Plex Sans Thai. */
@Composable
fun T(s: String, size: TextUnit = 16.sp, color: Color = LocalAnaColors.current.text, weight: FontWeight = FontWeight.Normal,
      modifier: Modifier = Modifier, center: Boolean = false) =
    Text(s, modifier = modifier, style = TextStyle(fontFamily = Plex, fontSize = size, color = color, fontWeight = weight,
        textAlign = if (center) androidx.compose.ui.text.style.TextAlign.Center else androidx.compose.ui.text.style.TextAlign.Unspecified))

fun Modifier.cardBox(fill: Color, stroke: Color, radius: Dp = 18.dp) =
    this.clip(RoundedCornerShape(radius)).background(fill).border(1.5.dp, stroke, RoundedCornerShape(radius))

/**
 * Acts only after being held for [millis]; a ring fills while held, letting go early does nothing and a short tap only
 * flashes the ring (design 3.4, 3.5).
 */
@Composable
fun HoldButton(millis: Int, onDone: () -> Unit, label: String, modifier: Modifier = Modifier, color: Color = Red,
               border: Color = Night.line, size: Dp = 72.dp, content: @Composable () -> Unit) {
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    Box(
        modifier.size(size).clip(CircleShape).border(1.5.dp, border, CircleShape)
            .semantics { contentDescription = label }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    val job = scope.launch {
                        progress.snapTo(0f)
                        progress.animateTo(1f, tween(millis, easing = LinearEasing))
                        onDone()
                        progress.snapTo(0f)
                    }
                    waitForUpOrCancellation()
                    if (job.isActive) {
                        job.cancel()
                        scope.launch { progress.snapTo(0.25f); progress.animateTo(0f, tween(300)) }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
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
        drawPath(p, c, style = Stroke(1.8f * s))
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
        drawArc(c, 0f, 180f, false, topLeft = Offset(8f * s, 5f * s), size = Size(8f * s, 8f * s), style = Stroke(1.8f * s, cap = StrokeCap.Round))
        line(c, 8f to 6f, 5f to 6f); line(c, 16f to 6f, 19f to 6f); line(c, 12f to 13f, 12f to 17f); line(c, 8f to 20f, 16f to 20f)
    }
    val list: DrawScope.(Color) -> Unit = { c ->
        line(c, 8f to 6f, 20f to 6f); line(c, 8f to 12f, 20f to 12f); line(c, 8f to 18f, 20f to 18f)
        ring(c, 4f, 6f, 1f); ring(c, 4f, 12f, 1f); ring(c, 4f, 18f, 1f)
    }
    val close: DrawScope.(Color) -> Unit = { c -> line(c, 6f to 6f, 18f to 18f); line(c, 18f to 6f, 6f to 18f) }
    val check: DrawScope.(Color) -> Unit = { c -> line(c, 4f to 12f, 9f to 17f, 20f to 6f) }
    val bell: DrawScope.(Color) -> Unit = { c ->
        val s = size.width / 24f
        drawPath(Path().apply {
            moveTo(6f * s, 17f * s); lineTo(6f * s, 10f * s); cubicTo(6f * s, 2f * s, 18f * s, 2f * s, 18f * s, 10f * s)
            lineTo(18f * s, 17f * s); lineTo(20f * s, 17f * s); lineTo(4f * s, 17f * s); close()
        }, c, style = Stroke(1.8f * s))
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
        drawArc(c, 200f, 290f, false, topLeft = Offset(3f * s, 3f * s), size = Size(18f * s, 18f * s), style = Stroke(1.8f * s, cap = StrokeCap.Round))
        line(c, 3f to 4f, 3f to 9f, 8f to 9f)
    }

    private fun DrawScope.line(c: Color, vararg pts: Pair<Float, Float>) {
        val s = size.width / 24f
        val p = Path()
        pts.forEachIndexed { i, (x, y) -> if (i == 0) p.moveTo(x * s, y * s) else p.lineTo(x * s, y * s) }
        drawPath(p, c, style = Stroke(1.8f * s, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
    }

    private fun DrawScope.ring(c: Color, x: Float, y: Float, r: Float) {
        val s = size.width / 24f
        drawCircle(c, r * s, Offset(x * s, y * s), style = Stroke(1.8f * s))
    }
}

@Composable
fun Icon(draw: DrawScope.(Color) -> Unit, size: Dp, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) { draw(color) }
}
