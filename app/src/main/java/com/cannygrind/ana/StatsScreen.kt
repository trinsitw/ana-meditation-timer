package com.cannygrind.ana

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import kotlinx.coroutines.launch
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cannygrind.ana.core.History
import com.cannygrind.ana.core.Sit
import com.cannygrind.ana.core.Stats
import com.cannygrind.ana.core.Tiles
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/** The one gold of the bar charts (owner). */
private val BarGold = Color(0xFFD2AA64)

private fun shortMonth(m: YearMonth, l: Locale) = m.format(DateTimeFormatter.ofPattern("MMM", l))
private fun shortMonthYear(m: YearMonth, l: Locale) = "${shortMonth(m, l)} ${yearOf(m.year, l)}"

/** `19 – 25 Oct 2026`, or `28 Sep – 4 Oct 2026` across months, or with both years across years. */
private fun span(a: LocalDate, b: LocalDate, l: Locale): String = when {
    a.year != b.year -> "${dateLabel(a, l)} – ${dateLabel(b, l)}"
    a.month != b.month -> "${a.dayOfMonth} ${shortMonth(YearMonth.from(a), l)} – ${dateLabel(b, l)}"
    else -> "${a.dayOfMonth} – ${dateLabel(b, l)}"
}

/**
 * Stats (design 3.6, board Stats): tiles, month calendar, History row, Last 12 weeks, Year, Time sat, When you sit,
 * How long you sit, Records. With no sits, the tiles and calendar with the first-sit message (board StatsEmpty).
 */
@Composable
fun StatsScreen(sits: List<Sit>, onBack: () -> Unit, openHistory: () -> Unit, openDay: (LocalDate) -> Unit,
                today: LocalDate = LocalDate.now()) {
    val c = LocalAnaColors.current
    val l = locale()
    val st = remember(sits) { Stats(sits) }
    val h = stringResource(R.string.h)
    val min = stringResource(R.string.min)
    val daysW = stringResource(R.string.days)
    Column(Modifier.fillMaxSize().screen().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Header(stringResource(R.string.stats), onBack)

        // 1. Tiles
        val best = st.bestStreak()?.days ?: 0
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            RowOrColumn {
                StatTile(Modifier, Icons.flame, c.gold, "${st.streak(today)}", "", stringResource(R.string.day_streak))
                StatTile(Modifier, Icons.alarm, c.muted, "${Tiles.hours(st.totalSec)}", "", stringResource(R.string.total_hours))
            }
            RowOrColumn {
                StatTile(Modifier, Icons.avg, c.muted, "${st.perDay28(today)}", min, stringResource(R.string.per_day_28))
                StatTile(Modifier, Icons.cup, c.muted, "$best", daysW, stringResource(R.string.best_streak))
            }
        }

        // 2. Month calendar, then History
        MonthCard(sits, st, today, openDay)
        Row(Modifier.fillMaxWidth().height(56.dp).cardBox(c.card, c.line, 18.dp).clickable(onClick = openHistory).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.list, 20.dp, c.muted); Spacer(Modifier.width(12.dp))
            T(stringResource(R.string.history), 16.sp, modifier = Modifier.weight(1f))
            Icon(Icons.back, 18.dp, c.muted, Modifier.graphicsLayer(scaleX = -1f))
        }

        if (sits.isEmpty()) {
            Column(Modifier.fillMaxWidth().cardBox(c.card, c.line, 18.dp).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                T(stringResource(R.string.no_sits), 16.sp)
                T(stringResource(R.string.first_sit), 14.sp, c.muted)
            }
            return@Column
        }

        // 3. Time sat by day, week or month
        TimeSatBars(st, today, h, min)

        // 4. Year
        YearCard(sits, st, today)

        // 5. Time sat, all of it
        TimeSatCard(st, today, h, min)

        // 6. When you sit
        Card(stringResource(R.string.when_title), said = whenSaid(st.byHour())) { WhenDial(st.byHour()) }

        // 7. How long you sit
        val lengths = remember(st) { st.lengths() }
        Card(stringResource(R.string.length_title), stringResource(R.string.sits_unit), lengthSaid(lengths)) { LengthBars(lengths) }

        // 8. Records
        st.records()?.let { r ->
            Column(Modifier.fillMaxWidth().cardBox(c.card, c.line, 18.dp).padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp)) {
                T(stringResource(R.string.records_title), 15.sp, modifier = Modifier.padding(bottom = 6.dp))
                Record(stringResource(R.string.r_longest), dateLabel(r.longestSit.day, l), "${r.longestSit.actualSec / 60} $min")
                Record(stringResource(R.string.r_day), dateLabel(r.bestDay.first, l), Stats.hm(r.bestDay.second, h, min))
                Record(stringResource(R.string.r_week), span(r.bestWeek.first, r.bestWeek.first.plusDays(6), l), Stats.hm(r.bestWeek.second, h, min))
                Record(stringResource(R.string.r_month), shortMonthYear(r.bestMonth.first, l), Stats.hm(r.bestMonth.second, h, min))
                Record(stringResource(R.string.r_streak), span(r.longestStreak.first, r.longestStreak.last, l), "${r.longestStreak.days} $daysW")
            }
        }
    }
}

@Composable
private fun StatTile(modifier: Modifier, icon: DrawScope.(Color) -> Unit, iconColor: Color, value: String, unit: String, label: String) {
    val c = LocalAnaColors.current
    Column(modifier.cardBox(c.card, c.line, 18.dp).padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, 20.dp, iconColor); Spacer(Modifier.width(8.dp))
            T(value, 26.sp)
            if (unit.isNotEmpty()) { Spacer(Modifier.width(6.dp)); T(unit, 13.sp, c.muted, modifier = Modifier.padding(top = 6.dp)) }
        }
        T(label, 13.sp, c.muted)
    }
}

@Composable
private fun Card(title: String, unit: String = "", said: String = "", content: @Composable () -> Unit) {
    val c = LocalAnaColors.current
    Column(Modifier.fillMaxWidth().cardBox(c.card, c.line, 18.dp).padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            T(title, 15.sp, modifier = Modifier.weight(1f))
            if (unit.isNotEmpty()) T(unit, 12.sp, c.muted)
        }
        // A chart is read as one short summary (design 3c); its drawing and labels are not read one by one.
        if (said.isEmpty()) content() else Column(Modifier.clearAndSetSemantics { contentDescription = said }, verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
    }
}

@Composable
private fun whenSaid(byHour: IntArray): String {
    val hs = com.cannygrind.ana.core.Speech.busiestHours(byHour)
    fun span(h: Int) = "%02d:00–%02d:00".format(h, (h + 1) % 24)
    return when (hs.size) {
        0 -> stringResource(R.string.no_sits)
        1 -> stringResource(R.string.say_when_one, span(hs[0]))
        else -> stringResource(R.string.say_when_two, span(hs[0]), span(hs[1]))
    }
}

@Composable
private fun lengthSaid(bars: List<Stats.Bar>): String {
    val t = com.cannygrind.ana.core.Speech.topBars(bars)
    return when (t.size) {
        0 -> stringResource(R.string.no_sits)
        1 -> stringResource(R.string.say_len_one, t[0].from, t[0].to, t[0].count)
        else -> stringResource(R.string.say_len_two, t[0].from, t[0].to, t[0].count, t[1].from, t[1].to, t[1].count)
    }
}

/** How many labels to skip so that labels of [chars] letters at [sp] fit in slots [slot] wide: 1 = every label. */
@Composable
fun labelStep(chars: Int, sp: Float, slot: Dp): Int {
    val fs = LocalDensity.current.fontScale
    val need = chars * sp * 0.62f * fs + 4f
    return kotlin.math.ceil(need / slot.value).toInt().coerceAtLeast(1)
}

/** ‹ title / summary › with faded arrows at the ends (ST-04). */
@Composable
private fun Browse(title: String, summary: String, canBack: Boolean, canNext: Boolean, backLabel: String, nextLabel: String,
                   onBack: () -> Unit, onNext: () -> Unit) {
    val c = LocalAnaColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).clip(CircleShape).then(if (canBack) Modifier.clickable(onClick = onBack) else Modifier)
            .semantics { contentDescription = backLabel }, contentAlignment = Alignment.Center) { Icon(Icons.back, 18.dp, if (canBack) c.muted else c.line) }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            T(title, 16.sp); T(summary, 12.sp, c.muted)
        }
        Box(Modifier.size(44.dp).clip(CircleShape).then(if (canNext) Modifier.clickable(onClick = onNext) else Modifier)
            .semantics { contentDescription = nextLabel }, contentAlignment = Alignment.Center) {
            Icon(Icons.back, 18.dp, if (canNext) c.muted else c.line, Modifier.graphicsLayer(scaleX = -1f))
        }
    }
}

@Composable
private fun MonthCard(sits: List<Sit>, st: Stats, today: LocalDate, openDay: (LocalDate) -> Unit) {
    val c = LocalAnaColors.current
    val l = locale()
    val now = YearMonth.from(today)
    val first = st.firstDay?.let { YearMonth.from(it) } ?: now
    var month by rememberSaveable { mutableStateOf(now.toString()) }
    val m = YearMonth.parse(month)
    val sum = st.month(m, today)
    val byDay = remember(sits) { History.minutesByDay(sits) }
    val shades = remember(sits) { History.Shades.of(sits) }
    // Date circles grow with the text, from 32 to at most 42 dp (design 3b).
    val dayCircle = (32f * LocalDensity.current.fontScale).coerceIn(32f, 42f).dp
    Column(Modifier.fillMaxWidth().cardBox(c.card, c.line, 18.dp).padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Browse(monthLabel(m, l), stringResource(R.string.summary_days, sum.daysSat, sum.ofDays, Stats.hm(sum.sec, stringResource(R.string.h), stringResource(R.string.min))),
            m > first, m < now, stringResource(R.string.prev_month), stringResource(R.string.next_month),
            { month = m.minusMonths(1).toString() }, { month = m.plusMonths(1).toString() })
        val weekdays = (1..7).map { java.time.DayOfWeek.of(it).getDisplayName(java.time.format.TextStyle.NARROW, l) }
        Row(Modifier.fillMaxWidth()) { weekdays.forEach { Box(Modifier.weight(1f).heightIn(min = 18.dp), contentAlignment = Alignment.Center) { T(it, 11.sp, c.muted) } } }
        History.monthCells(m).chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                (0 until 7).forEach { i ->
                    val d = week.getOrNull(i)
                    Box(Modifier.weight(1f).height(dayCircle + 4.dp), contentAlignment = Alignment.Center) {
                        if (d != null) {
                            val mins = byDay[d] ?: 0
                            val lv = shades.level(mins)
                            val said = if (mins > 0) stringResource(R.string.day_minutes, dayMonth(d, l), mins) else stringResource(R.string.day_no_sit, dayMonth(d, l))
                            var mod = Modifier.size(dayCircle)
                            if (d == today) mod = mod.border(1.5.dp, c.text, CircleShape).padding(3.dp)
                            mod = mod.clip(CircleShape)
                            if (lv > 0) mod = mod.background(shadeFill[lv]).clickable { openDay(d) }
                            Box(mod.semantics { contentDescription = said }, contentAlignment = Alignment.Center) {
                                T("${d.dayOfMonth}", capped(12f, 24f), when { lv > 0 -> shadeInk[lv]; d > today -> c.line; else -> c.muted },
                                    if (lv > 0) FontWeight.Medium else FontWeight.Normal)
                            }
                        }
                    }
                }
            }
        }
        val legend = stringResource(R.string.legend)
        Row(Modifier.fillMaxWidth().padding(top = 4.dp).semantics { contentDescription = legend }, horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End)) {
            Box(Modifier.size(10.dp).border(1.5.dp, c.line, CircleShape))
            (1..4).forEach { Box(Modifier.size(10.dp).clip(CircleShape).background(shadeFill[it])) }
        }
    }
}

/** Bars in one gold, the value over each, a label under each; nothing highlighted. */
@Composable
private fun Bars(values: List<Double>, tops: List<String>, labels: List<String>) {
    val c = LocalAnaColors.current
    val max = values.maxOrNull()?.takeIf { it > 0 } ?: 1.0
    val topsFit = labelStep(tops.maxOf { it.length }, 10f, 24.dp) == 1
    Row(Modifier.fillMaxWidth().height(110.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
        values.forEachIndexed { i, v ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (topsFit) T(tops[i], 10.sp, c.muted)
                Box(Modifier.fillMaxWidth().height((80 * v / max).coerceAtLeast(2.0).dp).clip(RoundedCornerShape(5.dp)).background(BarGold))
            }
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val slot = (maxWidth + 6.dp) / labels.size
        val step = labelStep(labels.maxOf { it.length }, 10f, slot)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            labels.forEachIndexed { i, l ->
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    if (i % step == 0) T(l, 10.sp, c.muted, modifier = Modifier.wrapContentWidth(unbounded = true))
                }
            }
        }
    }
}

/** `45 min` under an hour, `2 h 30 min` from an hour. */
private fun dur(sec: Long, h: String, min: String) = if (sec < 3600) "${sec / 60} $min" else Stats.hm(sec, h, min)

/** `7 Sep to 29 Nov 2026`: the year once when both dates share it. */
private fun rangeSaid(a: LocalDate, b: LocalDate, l: Locale, to: String): String =
    if (a.year == b.year) "${a.dayOfMonth} ${shortMonth(YearMonth.from(a), l)} $to ${dateLabel(b, l)}" else "${dateLabel(a, l)} $to ${dateLabel(b, l)}"

/**
 * Time sat by day, week or month (design 3.6.3, owner 2 Dec 2026, after Canny Grind's chart): Day · Week · Month,
 * remembered on this phone; one bar per period from the first sit's to today's, opening at today on the right and
 * scrolling left to the first; one axis for the whole history of the span, so bars never stretch while scrolling; a
 * line above names the latest period, or the tapped one. TalkBack reads it as one item with Earlier / Later.
 */
@Composable
private fun TimeSatBars(st: Stats, today: LocalDate, h: String, min: String) {
    val c = LocalAnaColors.current
    val l = locale()
    val ctx = LocalContext.current
    val prefs = remember { Store(ctx) }
    var by by remember { mutableStateOf(runCatching { Stats.Span.valueOf(prefs.statsSpan) }.getOrDefault(Stats.Span.Week)) }
    val periods = remember(st, today, by) { st.periods(by, today) }
    if (periods.isEmpty()) return
    val axis = remember(periods) { Stats.axis(by, periods) }
    val reversed = remember(periods) { periods.asReversed() }
    val perScreen = if (by == Stats.Span.Day) 14 else 12
    val state = remember(by, reversed.first().start) { LazyListState() }
    var picked by remember(by) { mutableStateOf<LocalDate?>(null) }
    val named = reversed.firstOrNull { it.start == picked } ?: reversed.first()

    fun label(p: Stats.Period): String = when (by) {
        Stats.Span.Day -> dateLabel(p.start, l)
        Stats.Span.Week -> span(p.start, p.start.plusDays(6), l)
        Stats.Span.Month -> shortMonthYear(YearMonth.from(p.start), l)
    }
    fun last(p: Stats.Period): LocalDate = when (by) {
        Stats.Span.Day -> p.start
        Stats.Span.Week -> p.start.plusDays(6)
        Stats.Span.Month -> p.start.plusMonths(1).minusDays(1)
    }
    fun under(i: Int): String {          // i in oldest-first order
        val p = periods[i]; val prev = periods.getOrNull(i - 1)
        return when (by) {
            Stats.Span.Day -> if (p.start.dayOfMonth == 1) shortMonth(YearMonth.from(p.start), l) else "${p.start.dayOfMonth}"
            Stats.Span.Week -> if (prev == null || prev.start.month != p.start.month) shortMonth(YearMonth.from(p.start), l) else "${p.start.dayOfMonth}"
            Stats.Span.Month -> if (p.start.monthValue == 1) "${yearOf(p.start.year, l)}" else shortMonth(YearMonth.from(p.start), l)
        }
    }
    val namedLine = "${label(named)} · ${dur(named.sec, h, min)}"

    // What TalkBack reads: the periods on screen, their total, then the named period.
    val visible by remember(state, reversed) {
        derivedStateOf {
            val items = state.layoutInfo.visibleItemsInfo
            if (items.isEmpty()) 0 to minOf(perScreen, reversed.size) - 1 else items.minOf { it.index } to items.maxOf { it.index }
        }
    }
    val (newest, oldest) = visible
    val shown = reversed.subList(newest.coerceIn(0, reversed.lastIndex), oldest.coerceIn(0, reversed.lastIndex) + 1)
    val spanWord = stringResource(when (by) { Stats.Span.Day -> R.string.say_span_day; Stats.Span.Week -> R.string.say_span_week; Stats.Span.Month -> R.string.say_span_month })
    val toWord = if (l.thai()) "ถึง" else "to"
    val total = shown.sumOf { it.sec }
    val range = rangeSaid(shown.last().start, last(shown.first()), l, toWord)
    val namedSaid = "${label(named)}: ${dur(named.sec, h, min)}"
    val said = if (by == Stats.Span.Day) stringResource(R.string.say_timesat_min, spanWord, range, (total / 60).toInt(), namedSaid)
        else stringResource(R.string.say_timesat_h, spanWord, range, (total / 3600).toInt(), namedSaid)
    val scope = rememberCoroutineScope()
    val earlier = stringResource(R.string.earlier)
    val later = stringResource(R.string.later)

    Column(Modifier.fillMaxWidth().cardBox(c.card, c.line, 18.dp).padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            T(stringResource(R.string.timesat_title), 15.sp, modifier = Modifier.weight(1f))
            T(if (by == Stats.Span.Day) min else h, 12.sp, c.muted)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(Stats.Span.Day to R.string.span_day, Stats.Span.Week to R.string.span_week, Stats.Span.Month to R.string.span_month).forEach { (sp, res) ->
                val on = by == sp
                Box(Modifier.weight(1f).heightIn(min = 40.dp).clip(RoundedCornerShape(12.dp)).background(if (on) c.selectedFill else c.ground)
                    .border(1.5.dp, if (on) c.gold else c.line, RoundedCornerShape(12.dp))
                    .selectable(selected = on, role = Role.Tab) { by = sp; prefs.statsSpan = sp.name }
                    .padding(horizontal = 6.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                    T(stringResource(res), 14.sp, if (on) c.goldText else c.text, center = true)
                }
            }
        }
        T(namedLine, 13.sp, c.muted)
        val chartH = 132.dp
        val inset = 8.dp
        Row(Modifier.fillMaxWidth()) {
            // The axis numbers, each centred on its grid line; the column is as wide as the widest number.
            val ticks = (0..axis.top / axis.step).map { it * axis.step }
            // The column runs below the chart by half a label, so "0" can sit centred on the bottom line too.
            Layout(content = { ticks.forEach { T("$it", 10.sp, c.muted) } }, modifier = Modifier.padding(end = 6.dp)) { ms, cs ->
                val ps = ms.map { it.measure(androidx.compose.ui.unit.Constraints()) }
                val w = ps.maxOf { it.width }
                val chart = chartH.roundToPx(); val top = inset.roundToPx(); val hh = chart - top
                layout(w, chart + ps.first().height / 2) {
                    ps.forEachIndexed { k, p ->
                        val y = chart - hh * ticks[k] / axis.top
                        p.place(w - p.width, maxOf(0, y - p.height / 2))
                    }
                }
            }
            BoxWithConstraints(Modifier.weight(1f)) {
                val slot = maxWidth / perScreen
                val step = labelStep(periods.indices.maxOf { under(it).length }.coerceAtLeast(2), 10f, slot)
                LazyRow(state = state, reverseLayout = true, modifier = Modifier.fillMaxWidth().testTag("time-bars").clearAndSetSemantics {
                    contentDescription = said
                    customActions = listOf(
                        CustomAccessibilityAction(earlier) { scope.launch { state.animateScrollToItem(minOf(reversed.lastIndex, newest + perScreen)) }; true },
                        CustomAccessibilityAction(later) { scope.launch { state.animateScrollToItem(maxOf(0, newest - perScreen)) }; true },
                    )
                }) {
                    items(reversed.size, key = { reversed[it].start.toEpochDay() }) { i ->
                        val p = reversed[i]
                        val sel = picked == p.start
                        Column(Modifier.width(slot).pointerInput(p.start) { detectTapGestures { picked = if (picked == p.start) null else p.start } },
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            Canvas(Modifier.width(slot).height(chartH)) {
                                val top = inset.toPx(); val hh = size.height - top
                                if (sel) drawRect(c.text.copy(alpha = 0.07f), Offset(0f, 0f), size)
                                ticks.forEach { t -> val y = size.height - hh * t / axis.top; drawLine(c.line, Offset(0f, y), Offset(size.width, y), 1f) }
                                val bw = size.width * 0.62f; val x = (size.width - bw) / 2
                                val bh = (by.value(p.sec) / axis.top * hh).toFloat().coerceAtLeast(2.dp.toPx())
                                val r = minOf(5.dp.toPx(), bw / 3, bh / 2)
                                drawRoundRect(BarGold, Offset(x, size.height - bh), Size(bw, bh), CornerRadius(r))
                            }
                            // Every bar keeps a label line, empty or not, so the row is as tall at any text size.
                            T(if (i % step == 0) under(periods.size - 1 - i) else " ", 10.sp, if (sel) c.text else c.muted,
                                modifier = Modifier.padding(top = 4.dp).wrapContentWidth(unbounded = true))
                        }
                    }
                }
            }
        }
    }
}

/**
 * How long you sit (owner, 1 Dec 2026): eleven fixed bars over a ruler. A tick at every edge between bars, the planned
 * minutes under each tick (0 5 10 … 120 240), so each bar reads as the minutes between its two numbers.
 */
@Composable
fun LengthBars(bars: List<Stats.Bar>) {
    val c = LocalAnaColors.current
    val max = bars.maxOf { it.count }.coerceAtLeast(1)
    // At large text the counts above are dropped and every other number under the ruler stays (design 3b).
    val countsFit = labelStep(bars.maxOf { "${it.count}".length }, 10f, 24.dp) == 1
    Column {
        Row(Modifier.fillMaxWidth().height(110.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
            bars.forEach { b ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (countsFit) T(if (b.count > 0) "${b.count}" else "", 10.sp, c.muted)
                    Box(Modifier.fillMaxWidth().height((80f * b.count / max).coerceAtLeast(2f).dp).clip(RoundedCornerShape(5.dp)).background(BarGold))
                }
            }
        }
        val n = bars.size
        // The ruler: a line under the bars and a tick at each edge; edge i sits in the gap before bar i.
        Canvas(Modifier.fillMaxWidth().height(7.dp).padding(top = 2.dp)) {
            val gap = 6.dp.toPx()
            val slot = (size.width + gap) / n
            val w = 1.dp.toPx()
            drawLine(c.muted, Offset(0f, w / 2), Offset(size.width, w / 2), w)
            for (i in 0..n) {
                val x = (i * slot - gap / 2).coerceIn(w / 2, size.width - w / 2)
                drawLine(c.muted, Offset(x, 0f), Offset(x, size.height), w)
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth().heightIn(min = 14.dp)) {
            val slot = (maxWidth + 6.dp) / n
            val values = listOf(0) + bars.map { it.to }
            val every = labelStep(3, 9f, slot)
            values.forEachIndexed { i, v ->
                // The last number always shows; the one before it goes when they would touch.
                if ((i % every != 0 && i != values.lastIndex) || (every > 1 && i == values.lastIndex - 1)) return@forEachIndexed
                when (i) {
                    0 -> T("$v", 9.sp, c.muted)
                    values.lastIndex -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) { T("$v", 9.sp, c.muted) }
                    else -> T("$v", 9.sp, c.muted, modifier = Modifier.offset(x = slot * i - 3.dp - 12.dp).width(24.dp), center = true)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        T(stringResource(R.string.length_note), 11.sp, c.muted)
    }
}

@Composable
private fun YearCard(sits: List<Sit>, st: Stats, today: LocalDate) {
    val c = LocalAnaColors.current
    val l = locale()
    val firstYear = st.firstDay?.year ?: today.year
    var year by rememberSaveable { mutableStateOf(today.year) }
    val sum = st.year(year, today)
    val byDay = remember(sits) { History.minutesByDay(sits) }
    val shades = remember(sits) { History.Shades.of(sits) }
    val label = "${stringResource(R.string.year_title)} · ${yearOf(year, l)}"
    val summary = stringResource(R.string.year_summary, sum.daysSat, sum.ofDays, (sum.sec / 3600).toInt())
    Column(Modifier.fillMaxWidth().cardBox(c.card, c.line, 18.dp).padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Browse(label, summary, year > firstYear, year < today.year, stringResource(R.string.prev_year), stringResource(R.string.next_year),
            { year-- }, { year++ })
        val jan1 = LocalDate.of(year, 1, 1)
        val lead = jan1.dayOfWeek.value - 1
        val n = jan1.lengthOfYear()
        val cols = (lead + n + 6) / 7
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val step = maxWidth / cols
            Box(Modifier.fillMaxWidth().heightIn(min = 12.dp)) {
                // Every other month; every third once the names no longer fit (design 3b).
                val every = if (labelStep(4, 10f, step * 8.6f) > 1) 3 else 2
                (1..12 step every).forEach { mo ->
                    val d0 = LocalDate.of(year, mo, 1).dayOfYear - 1
                    T(shortMonth(YearMonth.of(year, mo), l), 10.sp, c.muted, modifier = Modifier.offset(x = step * ((d0 + lead) / 7)))
                }
            }
        }
        val future = c.line.copy(alpha = 0.35f)
        Canvas(Modifier.fillMaxWidth().height(42.dp).semantics { contentDescription = "$label: $summary" }) {
            val stepPx = size.width / cols
            val dot = minOf(4.5.dp.toPx(), stepPx * 0.75f)
            for (i in 0 until n) {
                val d = jan1.plusDays(i.toLong())
                val k = i + lead
                val x = (k / 7) * stepPx + (stepPx - dot) / 2
                val y = (k % 7) * 6.dp.toPx()
                val lv = shades.level(byDay[d] ?: 0)
                val col = when { d > today -> future; lv > 0 -> shadeFill[lv]; else -> c.line }
                drawRoundRect(col, Offset(x, y), Size(dot, dot), CornerRadius(1.5.dp.toPx()))
                if (d == today) drawRoundRect(c.text, Offset(x - 1.5f, y - 1.5f), Size(dot + 3f, dot + 3f), CornerRadius(2.dp.toPx()), style = Stroke(1.dp.toPx()))
            }
        }
    }
}

@Composable
private fun TimeSatCard(st: Stats, today: LocalDate, h: String, min: String) {
    val c = LocalAnaColors.current
    val l = locale()
    val pts = remember(st, today) { st.cumulative(today) }
    var sel by remember { mutableStateOf<Int?>(null) }
    val i = sel ?: pts.lastIndex
    val (date, sec) = pts[i]
    Card(stringResource(R.string.time_title), said = stringResource(R.string.say_time, (pts.last().second / 3600).toInt(), dateLabel(pts.first().first, l))) {
        RowOrColumn(gap = 2.dp, equal = false) {
            T(dateLabel(date, l), 13.sp, c.muted)
            Row(verticalAlignment = Alignment.Bottom) { T("${sec / 3600}", 24.sp); T(" $h ", 13.sp, c.muted); T("${sec % 3600 / 60}", 24.sp); T(" $min", 13.sp, c.muted) }
        }
        val maxSec = pts.last().second.coerceAtLeast(1)
        val endPad = with(LocalDensity.current) { 8.dp.toPx() }
        fun pick(x: Float, w: Float) { sel = ((x / (w - endPad)).coerceIn(0f, 1f) * pts.lastIndex).toInt().let { kotlin.math.round(it.toFloat()).toInt() } }
        Canvas(Modifier.fillMaxWidth().height(130.dp)
            .pointerInput(pts) { detectTapGestures(onPress = { pick(it.x, size.width.toFloat()); tryAwaitRelease(); sel = null }) }
            .pointerInput(pts) {
                detectHorizontalDragGestures(onDragEnd = { sel = null }, onDragCancel = { sel = null }) { ch, _ -> pick(ch.position.x, size.width.toFloat()) }
            }) {
            val w = size.width - endPad
            val bottom = 120.dp.toPx()
            val top = 8.dp.toPx()
            fun x(k: Int) = if (pts.size == 1) w else w * k / pts.lastIndex
            fun y(s: Long) = bottom - (bottom - top) * s / maxSec
            drawLine(c.line, Offset(0f, bottom), Offset(size.width, bottom), 1f)
            val line = Path().apply { pts.forEachIndexed { k, (_, s) -> if (k == 0) moveTo(x(k), y(s)) else lineTo(x(k), y(s)) } }
            val area = Path().apply { addPath(line); lineTo(w, bottom); lineTo(0f, bottom); close() }
            drawPath(area, c.gold.copy(alpha = 0.25f))
            drawPath(line, c.gold, style = Stroke(2.dp.toPx()))
            val sx = x(i); val sy = y(sec)
            drawLine(c.text, Offset(sx, 0f), Offset(sx, bottom), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 3.dp.toPx())))
            drawCircle(c.card, 4.5.dp.toPx(), Offset(sx, sy))
            drawCircle(c.text, 4.5.dp.toPx(), Offset(sx, sy), style = Stroke(2.dp.toPx()))
        }
        // Labels under their real dates: months while the history is up to about 14 months, then years at 1 January.
        BoxWithConstraints(Modifier.fillMaxWidth().heightIn(min = 14.dp)) {
            val w = maxWidth - 8.dp
            val first = pts.first().first
            val n = pts.lastIndex.coerceAtLeast(1)
            fun at(d: LocalDate) = w * (ChronoUnit.DAYS.between(first, d).toFloat() / n)
            val labels = mutableListOf<Pair<Dp, String>>()
            if (ChronoUnit.DAYS.between(first, today) <= 426) {
                labels += 0.dp to shortMonthYear(YearMonth.from(first), l)
                var m = YearMonth.from(first).plusMonths(1)
                while (!m.atDay(1).isAfter(today)) {
                    val xx = at(m.atDay(1))
                    // Room for the label before it (about 6 dp a letter) and for the end of the chart.
                    val (px, ps) = labels.last()
                    val roomNeeded = (if (labels.size == 1) ps.length * 6 + 18 else 44).dp
                    if (xx - px >= roomNeeded && w - xx >= 16.dp) labels += xx to shortMonth(m, l)
                    m = m.plusMonths(1)
                }
            } else {
                var y = first.year + 1
                while (y <= today.year) { labels += at(LocalDate.of(y, 1, 1)) to "${yearOf(y, l)}"; y++ }
            }
            labels.forEachIndexed { k, (xx, s) ->
                T(s, 10.sp, c.muted, modifier = Modifier.offset(x = if (k == 0 && xx == 0.dp) 0.dp else xx - 10.dp))
            }
        }
    }
}

/**
 * When you sit (design 3.6.6): a 24-hour dial, 06 at 9 o'clock, 12 on top, clockwise; day sky above, night below; bars by
 * sits started in each hour; even hours numbered, 0 6 12 18 brighter; clouds and stars placed anew each time.
 */
@Composable
private fun WhenDial(byHour: IntArray) {
    val c = LocalAnaColors.current
    val measurer = rememberTextMeasurer()
    val ctx = LocalContext.current
    val still = remember { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
    // Still when the system asks for reduced motion (animations off).
    val phase = if (still) 0f else rememberInfiniteTransition(label = "stars")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(3200, easing = LinearEasing), RepeatMode.Restart), label = "t").value
    // Sky, in a 240 x 240 box: positions kept for this visit (ST-08).
    val sky = remember {
        val r = Random(System.nanoTime())
        val keepOff = listOf(Triple(120f, 24f, 36f), Triple(120f, 216f, 18f))
        fun place(n: Int, a0: Float, a1: Float, r0: Float, r1: Float, gap: Float): List<Offset> {
            val pts = mutableListOf<Offset>()
            var tries = 0
            while (pts.size < n && tries++ < 500) {
                val a = (a0 + r.nextFloat() * (a1 - a0)) * PI.toFloat() / 180
                val rr = r0 + r.nextFloat() * (r1 - r0)
                val p = Offset(120 + cos(a) * rr, 120 + sin(a) * rr)
                if (keepOff.any { (x, y, d) -> hypot(x - p.x, y - p.y) < d }) continue
                if (pts.all { hypot(it.x - p.x, it.y - p.y) >= gap }) pts += p
            }
            return pts
        }
        Pair(place(4, 200f, 340f, 72f, 98f, 34f).map { it to 0.7f + r.nextFloat() * 0.35f },
            place(11, 15f, 165f, 62f, 106f, 14f).map { it to 0.9f + r.nextFloat() * 0.7f })
    }
    val mainSize = capped(11f, 16f)
    val smallSize = capped(10f, 15f)
    val crowded = LocalDensity.current.fontScale * 10f > 13f
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(240.dp)) {
            val k = size.width / 240f
            fun o(x: Float, y: Float) = Offset(x * k, y * k)
            drawArc(Color(0xFF3E6A8E), 180f, 180f, true, o(8f, 8f), Size(224 * k, 224 * k))
            drawArc(Color(0xFF141C34), 0f, 180f, true, o(8f, 8f), Size(224 * k, 224 * k))
            // Soft, rounded clouds (owner, 1 Dec 2026): a big puff on top, two smaller ones at the sides, a flat base; one
            // shape lit from above (white to a pale blue-grey) with a faint shadow under it.
            sky.first.forEach { (p, s) ->
                fun puff(x: Float, y: Float, r: Float) = Path().apply { addOval(androidx.compose.ui.geometry.Rect(o(x, y), r * s * k)) }
                fun union(a: Path, b: Path) = Path.combine(androidx.compose.ui.graphics.PathOperation.Union, a, b)
                val base = Path().apply {
                    addRoundRect(androidx.compose.ui.geometry.RoundRect(
                        androidx.compose.ui.geometry.Rect(o(p.x - 13 * s, p.y - 3 * s), o(p.x + 13 * s, p.y + 5 * s)), CornerRadius(4 * s * k)))
                }
                val cloud = union(union(union(base, puff(p.x - 7.5f, p.y + 0.5f, 5.5f)), puff(p.x + 1f, p.y - 4f, 8f)), puff(p.x + 8.5f, p.y, 5.5f))
                val shadow = Path().apply { addPath(cloud, Offset(0f, 1.6f * k)) }
                drawPath(shadow, Color(0xFF0B1A2A).copy(alpha = 0.22f))
                drawPath(cloud, androidx.compose.ui.graphics.Brush.verticalGradient(
                    0f to Color.White, 0.55f to Color(0xFFF2F6FA), 1f to Color(0xFFB9C9DB),
                    startY = (p.y - 12f * s) * k, endY = (p.y + 5f * s) * k))
            }
            sky.second.forEachIndexed { idx, (p, rad) ->
                val a = if (still) 0.7f else 0.25f + 0.75f * (0.5f - 0.5f * cos(2 * PI.toFloat() * (phase + (idx % 3) / 3f)))
                drawCircle(Color(0xFFE8EEFF).copy(alpha = a), rad * k, o(p.x, p.y))
            }
            // sun at 12, moon at 0
            drawCircle(Color(0xFFF2D58A), 5.5f * k, o(120f, 24f), style = Stroke(1.6f * k))
            for (j in 0 until 8) {
                val a = j * PI.toFloat() / 4
                drawLine(Color(0xFFF2D58A), o(120 + cos(a) * 8.5f, 24 + sin(a) * 8.5f), o(120 + cos(a) * 11f, 24 + sin(a) * 11f), 1.6f * k, StrokeCap.Round)
            }
            val moon = Path().apply {
                addOval(androidx.compose.ui.geometry.Rect(o(111.5f, 207.5f), Size(17 * k, 17 * k)))
            }
            val bite = Path().apply { addOval(androidx.compose.ui.geometry.Rect(o(115.5f, 204.5f), Size(15 * k, 15 * k))) }
            drawPath(Path.combine(androidx.compose.ui.graphics.PathOperation.Difference, moon, bite), Color(0xFFC9D6F0), style = Stroke(1.6f * k))
            drawLine(Color(0xFF3A3F47), o(8f, 120f), o(232f, 120f), 1f * k, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3 * k, 4 * k)))
            drawCircle(c.card, 56 * k, o(120f, 120f))
            drawCircle(c.line, 56 * k, o(120f, 120f), style = Stroke(1.5f * k))
            val hMax = (byHour.maxOrNull() ?: 0).coerceAtLeast(1)
            for (hh in 0 until 24) {
                val a = hh / 24f * 2 * PI.toFloat() + PI.toFloat() / 2
                drawLine(Color(0xFF3A3F47), o(120 + cos(a) * 60, 120 + sin(a) * 60), o(120 + cos(a) * 64, 120 + sin(a) * 64), 1.5f * k, StrokeCap.Round)
                val n = byHour[hh]
                if (n > 0) {
                    val len = 6 + 36f * n / hMax
                    drawLine(BarGold, o(120 + cos(a) * 68, 120 + sin(a) * 68), o(120 + cos(a) * (68 + len), 120 + sin(a) * (68 + len)), 7 * k, StrokeCap.Round)
                }
                // Even hours; at large text the numbers grow to 16 sp, and the in-between ones go once they would collide.
                val main = hh % 6 == 0
                if (hh % 2 == 0 && (main || !crowded)) {
                    val t = measurer.measure("$hh", TextStyle(fontFamily = Plex, fontSize = if (main) mainSize else smallSize, color = if (main) c.muted else Color(0xFF5E636B)))
                    val rr = if (main) 46f else 43f
                    val center = o(120 + cos(a) * rr, 120 + sin(a) * rr)
                    drawText(t, topLeft = Offset(center.x - t.size.width / 2f, center.y - t.size.height / 2f))
                }
            }
        }
    }
}

@Composable
private fun Record(label: String, whenText: String, value: String) {
    val c = LocalAnaColors.current
    Column {
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
        RowOrColumn(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 10.dp), gap = 4.dp, equal = false) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) { T(label, 15.sp); T(whenText, 12.sp, c.muted) }
            Box(contentAlignment = Alignment.CenterEnd) { T(value, 18.sp) }
        }
    }
}
