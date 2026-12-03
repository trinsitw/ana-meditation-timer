package com.cannygrind.ana

import com.cannygrind.ana.core.Stats
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cannygrind.ana.core.History
import com.cannygrind.ana.core.Sit
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

// ---- dates in the phone's language; Thai uses the Buddhist year (design 2) ----

@Composable
fun locale(): Locale = LocalConfiguration.current.locales[0]

fun Locale.thai() = language == "th"
fun yearOf(y: Int, l: Locale) = if (l.thai()) y + 543 else y

private val THAI_DAYS = listOf("จันทร์", "อังคาร", "พุธ", "พฤหัสบดี", "ศุกร์", "เสาร์", "อาทิตย์")

/**
 * History's date headers (owner, 3 Dec 2026): the full day name first, `Wednesday 2 Dec 2026` / `พุธ 2 ธ.ค. 2569`
 * (Thai without the word วัน). Only in History and the one-day view, where there is room; elsewhere [dateLabel].
 */
fun historyDate(d: LocalDate, l: Locale): String {
    val day = if (l.thai()) THAI_DAYS[d.dayOfWeek.value - 1] else d.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, Locale.ENGLISH)
    return "$day ${dateLabel(d, l)}"
}

/** `27 Nov 2026` / `27 พ.ย. 2569`. */
fun dateLabel(d: LocalDate, l: Locale) = "${d.dayOfMonth} ${d.format(DateTimeFormatter.ofPattern("MMM", l))} ${yearOf(d.year, l)}"

/** `November 2026` / `พฤศจิกายน 2569`. */
fun monthLabel(m: YearMonth, l: Locale) = "${m.format(DateTimeFormatter.ofPattern("LLLL", l))} ${yearOf(m.year, l)}"

/** `27 November` / `27 พฤศจิกายน`, for TalkBack. */
fun dayMonth(d: LocalDate, l: Locale) = "${d.dayOfMonth} ${d.format(DateTimeFormatter.ofPattern("MMMM", l))}"

/** Fills and inks of the four gold shades (History's sheet, Stats' calendar and Year). */
val shadeFill = listOf(Color.Transparent, Color(0xFF5A4A2E), Color(0xFF8A7448), Color(0xFFC2A061), Color(0xFFE0B872))
val shadeInk = listOf(Color.Unspecified, Color(0xFFE8E6E1), Color(0xFFF2EDE2), Color(0xFF15120B), Color(0xFF15120B))

/**
 * History (design 3.7, boards 5d to 5g): every saved sit by date, dates newest first and the sits of a date earliest first.
 * With [day], the one-day view opened from Stats' calendar: only that day, no calendar button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(sits: List<Sit>, day: LocalDate?, onBack: () -> Unit, onDelete: (String) -> Unit = { Engine.deleteSit(it) }) {
    val c = LocalAnaColors.current
    val l = locale()
    val groups = remember(sits, day) { History.group(if (day == null) sits else sits.filter { it.day == day }) }
    val list = rememberLazyListState()
    var picking by remember { mutableStateOf(false) }
    var jumpTo by remember { mutableStateOf<LocalDate?>(null) }
    var glowing by remember { mutableStateOf<LocalDate?>(null) }
    val glow = remember { Animatable(0f) }
    val minLabel = stringResource(R.string.min)
    val hLabel = stringResource(R.string.h)

    // Index of each date's header in the list: header, then its rows.
    val headerIndex = remember(groups) {
        var i = 0
        groups.associate { g -> (g.date to i).also { i += 1 + g.sits.size } }
    }
    LaunchedEffect(jumpTo) {
        val d = jumpTo ?: return@LaunchedEffect
        headerIndex[d]?.let { list.scrollToItem(it) }
        glowing = d
        glow.snapTo(1f)
        glow.animateTo(0f, tween(1600))
        jumpTo = null
    }

    Column(Modifier.fillMaxSize().screen().padding(horizontal = 20.dp, vertical = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { Header(stringResource(R.string.history), onBack) }
            if (day == null && groups.isNotEmpty()) {
                val go = stringResource(R.string.go_to_date)
                Box(Modifier.size(48.dp).clip(CircleShape).clickable { picking = true }.semantics { contentDescription = go },
                    contentAlignment = Alignment.Center) { Icon(Icons.calendar, 22.dp, c.muted) }
            }
        }
        if (groups.isEmpty()) {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(Icons.calendar, 40.dp, c.muted)
                Spacer(Modifier.height(12.dp))
                T(stringResource(R.string.no_sits), 17.sp, c.text)
                Spacer(Modifier.height(4.dp))
                T(stringResource(R.string.first_sit), 14.sp, c.muted)
            }
            return@Column
        }
        LazyColumn(Modifier.fillMaxSize(), state = list) {
            groups.forEach { g ->
                item(key = "d" + g.date) {
                    val k = if (g.date == glowing) glow.value else 0f
                    // The day's time sat at the right, in gold (owner, 3 Dec 2026): minutes actually sat, as in Stats.
                    val sec = g.sits.sumOf { it.actualSec.toLong() }
                    val total = if (sec < 3600) "${sec / 60} $minLabel" else Stats.hm(sec, hLabel, minLabel)
                    val said = stringResource(R.string.day_total_said, historyDate(g.date, l), total)
                    Box(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 2.dp).clip(RoundedCornerShape(10.dp))
                        .drawBehind { if (k > 0f) drawRect(c.selectedFill.copy(alpha = k)) }
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                        .semantics(mergeDescendants = true) { heading(); contentDescription = said }) {
                        RowOrColumn(gap = 12.dp, equal = false) {
                            T(historyDate(g.date, l), 13.sp, lerp(c.muted, c.goldText, k))
                            T(total, 14.sp, c.goldText, FontWeight.Medium)
                        }
                    }
                }
                g.sits.forEach { s ->
                    item(key = s.id) { SitRow(s, minLabel, onDelete) }
                }
            }
        }
    }

    if (picking) {
        val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = { picking = false }, sheetState = sheet, containerColor = c.card) {
            DatePicker(sits) { d -> picking = false; jumpTo = d }
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun SitRow(s: Sit, minLabel: String, onDelete: (String) -> Unit) {
    val c = LocalAnaColors.current
    val (actual, planned) = History.minutes(s)
    val time = History.time(s)
    val said = "$time, $actual${planned?.let { " / $it" } ?: ""} $minLabel"
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        // At large text the minutes move under the time; the bin stays at the end (design 3b).
        androidx.compose.foundation.layout.FlowRow(Modifier.weight(1f).clearAndSetSemantics { contentDescription = said },
            itemVerticalAlignment = Alignment.Bottom) {
            T(time, 16.sp, c.muted, modifier = Modifier.widthIn(min = 64.dp).padding(end = 8.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                T("$actual", 18.sp, c.text, FontWeight.Medium)
                if (planned != null) T(" / $planned", 14.sp, c.muted)
                T(" $minLabel", 14.sp, c.muted)
            }
        }
        HoldButton(2000, { onDelete(s.id) }, stringResource(R.string.delete_hold), size = 44.dp, border = Color.Transparent,
            confirmHint = stringResource(R.string.again_delete)) {
            Icon(Icons.bin, 18.dp, LocalAnaColors.current.muted)
        }
    }
}

/** Go to a date (board 5e): a month with the four gold shades; ‹ › from the first sit's month to this month; only days with a sit. */
@Composable
private fun DatePicker(sits: List<Sit>, onPick: (LocalDate) -> Unit) {
    val c = LocalAnaColors.current
    val l = locale()
    val byDay = remember(sits) { History.minutesByDay(sits) }
    val shades = remember(sits) { History.Shades.of(sits) }
    val first = remember(sits) { History.firstMonth(sits) } ?: YearMonth.now()
    val today = LocalDate.now()
    val last = YearMonth.from(today)
    var month by remember { mutableStateOf(byDay.keys.maxOrNull()?.let { YearMonth.from(it) } ?: last) }
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Arrow(stringResource(R.string.prev_month), month > first, flip = false) { month = month.minusMonths(1) }
            T(monthLabel(month, l), 17.sp, c.text, FontWeight.Medium, Modifier.weight(1f).padding(horizontal = 8.dp))
            Arrow(stringResource(R.string.next_month), month < last, flip = true) { month = month.plusMonths(1) }
        }
        val weekdays = (1..7).map { java.time.DayOfWeek.of(it).getDisplayName(java.time.format.TextStyle.NARROW, l) }
        Row(Modifier.fillMaxWidth()) { weekdays.forEach { Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { T(it, 12.sp, c.muted) } } }
        History.monthCells(month).chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                (0 until 7).forEach { i ->
                    val d = week.getOrNull(i)
                    Box(Modifier.weight(1f).height(44.dp), contentAlignment = Alignment.Center) {
                        if (d != null) {
                            val m = byDay[d] ?: 0
                            val lv = shades.level(m)
                            val label = if (m > 0) stringResource(R.string.day_minutes, dayMonth(d, l), m)
                                else stringResource(R.string.day_no_sit, dayMonth(d, l))
                            var mod = Modifier.size(36.dp).clip(CircleShape)
                            if (lv > 0) mod = mod.background(shadeFill[lv]).clickable { onPick(d) }
                            if (d == today) mod = mod.border(1.5.dp, c.text, CircleShape)
                            Box(mod.semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
                                T("${d.dayOfMonth}", 13.sp, when { lv > 0 -> shadeInk[lv]; d > today -> c.line; else -> c.muted },
                                    if (lv > 0) FontWeight.Medium else FontWeight.Normal)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Arrow(label: String, enabled: Boolean, flip: Boolean, onClick: () -> Unit) {
    val c = LocalAnaColors.current
    Box(Modifier.size(48.dp).clip(CircleShape).then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
        .semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        Icon(Icons.back, 22.dp, if (enabled) c.text else c.line, if (flip) Modifier.graphicsLayer(scaleX = -1f) else Modifier)
    }
}
