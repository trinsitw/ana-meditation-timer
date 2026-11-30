package com.cannygrind.ana

import android.content.Intent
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.graphics.drawscope.scale
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.YearMonth

private val MON_EN = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
private val MON_TH = listOf("ม.ค.", "ก.พ.", "มี.ค.", "เม.ย.", "พ.ค.", "มิ.ย.", "ก.ค.", "ส.ค.", "ก.ย.", "ต.ค.", "พ.ย.", "ธ.ค.")
private val MONTH_EN = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
private val MONTH_TH = listOf("มกราคม", "กุมภาพันธ์", "มีนาคม", "เมษายน", "พฤษภาคม", "มิถุนายน", "กรกฎาคม", "สิงหาคม", "กันยายน", "ตุลาคม", "พฤศจิกายน", "ธันวาคม")
fun year(y: Int) = if (isThai) y + 543 else y
fun dateText(d: LocalDate) = "${d.dayOfMonth} ${(if (isThai) MON_TH else MON_EN)[d.monthValue - 1]} ${year(d.year)}"
fun monthText(m: YearMonth) = "${(if (isThai) MONTH_TH else MONTH_EN)[m.monthValue - 1]} ${year(m.year)}"

// ================= Timer =================

@Composable
fun TimerScreen(go: (String) -> Unit) {
    val ctx = LocalContext.current
    val version by Engine.dataVersion.collectAsState()
    var buttons by remember { mutableStateOf(Engine.store.buttons) }
    var editing by remember { mutableStateOf<Int?>(null) }
    val streak = remember(version) { Calc.streak(Engine.store.sits().map { it.day }.toSet(), LocalDate.now()) }
    var volZero by remember { mutableStateOf(false) }
    var dnd by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { while (true) { volZero = Alerts.alarmVolume(ctx).first == 0; dnd = Alerts.dndBlocksAlarms(ctx); delay(1000) } }
    val last = Engine.store.lastMinutes

    Column(Modifier.fillMaxSize().background(C.ground).verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.flame, 22.dp, if (streak > 0) C.gold else C.muted, Modifier.padding(start = 4.dp))
            Spacer(Modifier.width(8.dp))
            T("$streak", 20.sp, if (streak > 0) C.text else C.muted, FontWeight.Medium)
            Spacer(Modifier.weight(1f))
            IconButton(Icons.stats) { go("stats") }
            IconButton(Icons.gear) { go("settings") }
        }
        // When Do Not Disturb blocks alarms, Android also reports the alarm volume as 0; show only the DND banner then.
        if (volZero && !dnd) Banner(tr("Alarm volume is 0", "เสียงนาฬิกาปลุกเป็น 0"), tr("You will not hear the bell.", "คุณจะไม่ได้ยินเสียงระฆัง"), tr("Volume up", "เพิ่มเสียง")) { Alerts.volumeUp(ctx) }
        if (dnd) Banner(tr("Do Not Disturb blocks alarms", "โหมดห้ามรบกวนปิดเสียงปลุกอยู่"), tr("You will not hear the bell.", "คุณจะไม่ได้ยินเสียงระฆัง"), tr("Open settings", "เปิดการตั้งค่า")) {
            ctx.startActivity(Intent("android.settings.ZEN_MODE_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        Spacer(Modifier.height(16.dp))
        buttons.chunked(2).forEachIndexed { row, pair ->
            Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                pair.forEachIndexed { col, v ->
                    val sel = v == last
                    Box(Modifier.weight(1f).height(112.dp).clip(RoundedCornerShape(24.dp)).background(if (sel) C.selFill else C.card)
                        .border(1.5.dp, if (sel) C.gold else C.line, RoundedCornerShape(24.dp))
                        .pointerInput(v) { detectTapGestures(onTap = { Engine.start(v) }, onLongPress = { editing = row * 2 + col }) },
                        contentAlignment = Alignment.Center) {
                        T("$v", 54.sp, if (sel) C.gold else C.text, FontWeight.Light)
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().padding(top = 2.dp), contentAlignment = Alignment.Center) { T(tr("min", "นาที"), 18.sp, C.muted) }
    }
    editing?.let { i ->
        EditSheet(buttons[i], onDismiss = { editing = null }) { nv ->
            buttons = buttons.toMutableList().also { it[i] = nv }.sorted()
            Engine.store.buttons = buttons
            editing = null
        }
    }
}

@Composable
fun IconButton(icon: androidx.compose.ui.graphics.drawscope.DrawScope.(Color) -> Unit, color: Color = C.muted, onClick: () -> Unit) {
    Box(Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) { Icon(icon, 24.dp, color) }
}

@Composable
fun Banner(title: String, body: String, button: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 8.dp).cardBox(18.dp, C.orangeFill, C.orange).clickable(onClick = onClick).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        T(title, 15.sp, Color(0xFFF6C38A), FontWeight.Medium)
        T(body, 13.sp, Color(0xFFD9B58A))
        Box(Modifier.clip(RoundedCornerShape(12.dp)).background(C.orange).padding(horizontal = 12.dp, vertical = 8.dp)) {
            T(button, 14.sp, Color(0xFF15120B), FontWeight.Medium)
        }
    }
}

@Composable
fun EditSheet(start: Int, onDismiss: () -> Unit, onSave: (Int) -> Unit) {
    var v by remember { mutableIntStateOf(start) }
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().cardBox(28.dp).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                StepButton("−") { v = (v - 1).coerceAtLeast(1) }
                T("$v", 72.sp, C.gold, FontWeight.Light)
                StepButton("+") { v = (v + 1).coerceAtMost(240) }
            }
            T(tr("min", "นาที"), 16.sp, C.muted)
            Box(Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(16.dp)).background(C.gold).clickable { onSave(v) }, contentAlignment = Alignment.Center) {
                T(tr("Save", "บันทึก"), 18.sp, Color(0xFF15120B), FontWeight.Medium)
            }
        }
    }
}

@Composable
fun StepButton(label: String, onStep: () -> Unit) {
    // Tap for one step, hold to repeat.
    var holding by remember { mutableStateOf(false) }
    LaunchedEffect(holding) { if (holding) { delay(400); while (holding) { onStep(); delay(80) } } }
    Box(Modifier.size(56.dp).clip(CircleShape).background(C.well).border(1.5.dp, C.line, CircleShape)
        .pointerInput(Unit) { detectTapGestures(onPress = { holding = true; onStep(); tryAwaitRelease(); holding = false }) },
        contentAlignment = Alignment.Center) { T(label, 28.sp) }
}

// ================= Stats =================

@Composable
fun StatsScreen(go: (String) -> Unit, openDay: (LocalDate) -> Unit) {
    val version by Engine.dataVersion.collectAsState()
    val sits = remember(version) { Engine.store.sits() }
    val today = LocalDate.now()
    val byDay = remember(sits) { Calc.minutesByDay(sits) }
    var month by remember { mutableStateOf(YearMonth.now()) }
    var yearShown by remember { mutableIntStateOf(today.year) }
    val first = sits.minOfOrNull { it.day } ?: today
    Column(Modifier.fillMaxSize().background(C.ground).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Header(tr("Stats", "สถิติ"), { go("timer") })
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SmallTile(Modifier.weight(1f), Icons.flame, C.gold, "${Calc.streak(byDay.keys, today)}", "", tr("day streak", "วันติดต่อกัน"))
            SmallTile(Modifier.weight(1f), Icons.alarm, C.muted, "${Calc.totalSec(sits) / 3600}", "", tr("total hours", "ชั่วโมงรวม"))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SmallTile(Modifier.weight(1f), Icons.stats, C.muted, "${Calc.avg28(sits, today)}", tr("min", "นาที"), tr("per day · 28 days", "ต่อวัน · 28 วัน"))
            SmallTile(Modifier.weight(1f), Icons.check, C.muted, "${Calc.bestStreak(byDay.keys)}", tr("days", "วัน"), tr("best streak", "ติดต่อกันสูงสุด"))
        }
        // Month calendar
        Column(Modifier.cardBox().padding(10.dp)) {
            val days = (1..month.lengthOfMonth()).map { month.atDay(it) }
            val sat = days.count { it <= today && (byDay[it] ?: 0) > 0 }
            val upTo = days.count { it <= today }
            val total = days.sumOf { byDay[it] ?: 0 }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(Icons.back, if (YearMonth.from(first) < month) C.muted else Color(0xFF3A3F47)) { if (YearMonth.from(first) < month) month = month.minusMonths(1) }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    T(monthText(month), 16.sp)
                    T("$sat ${tr("of", "จาก")} $upTo ${tr("days", "วัน")} · ${Calc.hm(total * 60L)}", 12.sp, C.muted)
                }
                Box(Modifier.size(48.dp).clip(CircleShape).clickable { if (month < YearMonth.now()) month = month.plusMonths(1) }, contentAlignment = Alignment.Center) {
                    Icon({ c -> scale(-1f, 1f) { Icons.back(this, c) } }, 24.dp, if (month < YearMonth.now()) C.muted else Color(0xFF3A3F47))
                }
            }
            val wd = if (isThai) listOf("จ", "อ", "พ", "พฤ", "ศ", "ส", "อา") else listOf("M", "T", "W", "T", "F", "S", "S")
            Row { wd.forEach { T(it, 11.sp, C.muted, modifier = Modifier.weight(1f), weight = FontWeight.Normal).also { } } }
            val lead = month.atDay(1).dayOfWeek.value - 1
            val cells = List(lead) { null } + days
            cells.chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth()) {
                    (0 until 7).forEach { i ->
                        val d = week.getOrNull(i)
                        Box(Modifier.weight(1f).height(38.dp), contentAlignment = Alignment.Center) {
                            if (d != null) {
                                val m = byDay[d] ?: 0
                                val lv = Calc.level(m)
                                var mod = Modifier.size(32.dp).clip(CircleShape)
                                if (lv > 0) mod = mod.background(C.shades[lv - 1]).clickable { openDay(d) }
                                if (d == today) mod = mod.border(1.5.dp, C.text, CircleShape)
                                Box(mod, contentAlignment = Alignment.Center) {
                                    T("${d.dayOfMonth}", 12.sp, when { d > today -> Color(0xFF4A4F57); lv >= 3 -> Color(0xFF15120B); lv > 0 -> C.text; else -> C.muted },
                                        if (lv > 0) FontWeight.Medium else FontWeight.Normal)
                                }
                            }
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().cardBox().clickable { go("history") }.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            T(tr("History", "ประวัติ"), 16.sp, modifier = Modifier.weight(1f)); T("›", 20.sp, C.muted)
        }
        // Last 12 weeks
        Column(Modifier.cardBox().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            T(tr("Last 12 weeks", "12 สัปดาห์ล่าสุด"), 15.sp)
            val weeks = Calc.last12Weeks(sits, today)
            val max = (weeks.maxOfOrNull { it.second } ?: 0.0).coerceAtLeast(0.1)
            Row(Modifier.fillMaxWidth().height(100.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                weeks.forEach { (_, h) ->
                    Box(Modifier.weight(1f).height((90 * h / max).coerceAtLeast(2.0).dp).clip(RoundedCornerShape(5.dp)).background(C.goldBar))
                }
            }
        }
        // Year
        Column(Modifier.cardBox().padding(10.dp)) {
            val minYear = first.year
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(Icons.back, if (yearShown > minYear) C.muted else Color(0xFF3A3F47)) { if (yearShown > minYear) yearShown-- }
                val ds = (1..LocalDate.of(yearShown, 12, 31).dayOfYear).map { LocalDate.ofYearDay(yearShown, it) }.filter { it <= today }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    T("${tr("Year", "รายปี")} · ${year(yearShown)}", 15.sp)
                    T("${ds.count { (byDay[it] ?: 0) > 0 }} ${tr("of", "จาก")} ${ds.size} ${tr("days", "วัน")} · ${ds.sumOf { byDay[it] ?: 0 } / 60} ${tr("h", "ชม.")}", 12.sp, C.muted)
                }
                Box(Modifier.size(48.dp).clip(CircleShape).clickable { if (yearShown < today.year) yearShown++ }, contentAlignment = Alignment.Center) {
                    Icon({ c -> scale(-1f, 1f) { Icons.back(this, c) } }, 24.dp, if (yearShown < today.year) C.muted else Color(0xFF3A3F47))
                }
            }
            val jan1 = LocalDate.of(yearShown, 1, 1)
            val lead = jan1.dayOfWeek.value - 1
            val n = jan1.lengthOfYear()
            Canvas(Modifier.fillMaxWidth().aspectRatio(53f / 7.5f).padding(top = 6.dp)) {
                val cell = size.width / 53f
                val dot = cell * 0.75f
                for (i in 0 until n) {
                    val d = jan1.plusDays(i.toLong())
                    val k = i + lead
                    val col = when { d > today -> Color(0xFF15171B); else -> Calc.level(byDay[d] ?: 0).let { if (it == 0) C.line else C.shades[it - 1] } }
                    drawRoundRect(col, Offset((k / 7) * cell, (k % 7) * cell), Size(dot, dot), CornerRadius(dot / 3))
                }
            }
        }
        // When you sit: a simple 24-hour bar strip in the prototype (the dial comes later)
        Column(Modifier.cardBox().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            T(tr("When you sit", "ช่วงเวลาที่นั่ง"), 15.sp)
            val hours = Calc.sitsByHour(sits)
            val max = (hours.maxOrNull() ?: 0).coerceAtLeast(1)
            Row(Modifier.fillMaxWidth().height(70.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                hours.forEach { c -> Box(Modifier.weight(1f).height((60f * c / max).coerceAtLeast(1f).dp).background(C.goldBar, RoundedCornerShape(2.dp))) }
            }
            Row { listOf("0", "6", "12", "18", "24").forEachIndexed { i, s -> T(s, 10.sp, C.muted, modifier = Modifier.weight(if (i == 4) 0.3f else 1f)) } }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun SmallTile(modifier: Modifier, icon: androidx.compose.ui.graphics.drawscope.DrawScope.(Color) -> Unit, iconColor: Color, value: String, unit: String, label: String) {
    Column(modifier.cardBox().padding(horizontal = 14.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, 20.dp, iconColor); Spacer(Modifier.width(8.dp)); T(value, 26.sp)
            if (unit.isNotEmpty()) { Spacer(Modifier.width(6.dp)); T(unit, 13.sp, C.muted) }
        }
        T(label, 13.sp, C.muted)
    }
}

// ================= History =================

@Composable
fun HistoryScreen(onBack: () -> Unit, onlyDay: LocalDate?) {
    val version by Engine.dataVersion.collectAsState()
    val sits = remember(version) { Engine.store.sits().let { l -> if (onlyDay != null) l.filter { it.day == onlyDay } else l } }
    val groups = sits.groupBy { it.day }
    Column(Modifier.fillMaxSize().background(C.ground).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Header(tr("History", "ประวัติ"), onBack)
        if (sits.isEmpty()) T(tr("No sits yet", "ยังไม่มีรอบนั่ง"), 15.sp, C.muted, modifier = Modifier.padding(top = 40.dp).fillMaxWidth())
        groups.forEach { (day, list) ->
            T(dateText(day), 13.sp, C.muted, modifier = Modifier.padding(start = 4.dp, top = 10.dp))
            list.sortedBy { it.startMillis }.forEach { s -> // days newest first, sits within a day in the order they happened
                val t = java.time.Instant.ofEpochMilli(s.startMillis).atZone(java.time.ZoneId.of(s.zone))
                Row(Modifier.fillMaxWidth().height(60.dp).cardBox(16.dp).padding(start = 16.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    T("%02d:%02d".format(t.hour, t.minute), 15.sp, modifier = Modifier.weight(1f))
                    T("${s.minutes}", 18.sp)
                    if (s.actualSec < s.plannedSec) T(" / ${s.plannedMin}", 15.sp, C.dim)
                    T(" ${tr("min", "นาที")}", 13.sp, C.muted)
                    Spacer(Modifier.width(4.dp))
                    HoldButton(2000, { Engine.deleteSit(s.id) }, size = 44.dp) { Icon(Icons.bin, 18.dp, C.dim) }
                }
            }
        }
    }
}

// ================= Settings =================

@Composable
fun SettingsScreen(go: (String) -> Unit) {
    val ctx = LocalContext.current
    var set by remember { mutableStateOf(Engine.store.soundSet) }
    var cd by remember { mutableIntStateOf(Engine.store.countdownSec) }
    var vol by remember { mutableStateOf(Alerts.alarmVolume(ctx)) }
    var confirmAll by remember { mutableStateOf(false) }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { Engine.stopPreview() } } // leaving Settings stops a preview
    LaunchedEffect(Unit) { while (true) { vol = Alerts.alarmVolume(ctx); delay(1000) } }
    Column(Modifier.fillMaxSize().background(C.ground).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Header(tr("Settings", "ตั้งค่า"), { go("timer") })
        Column(Modifier.cardBox(20.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.bell, 20.dp, C.muted); Spacer(Modifier.width(10.dp)); T(tr("Alert", "เสียงเตือน")) }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("bell" to Icons.bell, "beep" to Icons.beep, "marimba" to Icons.marimba).forEach { (k, ic) ->
                    val on = set == k
                    Box(Modifier.weight(1f).height(64.dp).clip(RoundedCornerShape(16.dp)).background(if (on) C.selFill else C.well)
                        .border(1.5.dp, if (on) C.gold else C.line, RoundedCornerShape(16.dp))
                        .clickable { set = k; Engine.store.soundSet = k; Engine.preview(k) }, contentAlignment = Alignment.Center) {
                        Icon(ic, 26.dp, if (on) C.gold else C.muted)
                    }
                }
            }
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.well).clickable { Alerts.showVolumeSlider(ctx) }.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.alarm, 20.dp, C.muted); Spacer(Modifier.width(12.dp))
                T(tr("Alarm volume", "เสียงนาฬิกาปลุก"), 15.sp, modifier = Modifier.weight(1f))
                T("${vol.first * 100 / vol.second.coerceAtLeast(1)}% ›", 15.sp, C.muted)
            }
        }
        Column(Modifier.cardBox(20.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row { T(tr("Countdown", "นับถอยหลัง"), modifier = Modifier.weight(1f)); T(tr("sec", "วินาที"), 14.sp, C.muted) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 10, 15, 20).forEach { s ->
                    val on = cd == s
                    Box(Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).background(if (on) C.selFill else C.well)
                        .border(1.5.dp, if (on) C.gold else C.line, RoundedCornerShape(14.dp)).clickable { cd = s; Engine.store.countdownSec = s },
                        contentAlignment = Alignment.Center) { T("$s", 18.sp, if (on) C.gold else C.text) }
                }
            }
        }
        Column(Modifier.cardBox(20.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            T("Google Drive")
            T(tr("Not in the prototype.", "ยังไม่มีใน prototype"), 14.sp, C.muted)
        }
        Row(Modifier.fillMaxWidth().cardBox().clickable { Engine.store.buttons = Store.DEFAULT_BUTTONS }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.reset, 20.dp, C.muted); Spacer(Modifier.width(12.dp)); T(tr("Reset timer buttons", "คืนค่าปุ่มเวลา"))
        }
        listOf("manual" to tr("How to use", "วิธีใช้"), "faq" to tr("Questions", "คำถามที่พบบ่อย")).forEach { (k, label) ->
            Row(Modifier.fillMaxWidth().cardBox().clickable { go(k) }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                T(label, modifier = Modifier.weight(1f)); T("›", 20.sp, C.muted)
            }
        }
        // Prototype tools
        Column(Modifier.cardBox(20.dp, C.well).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            T(tr("Prototype tools", "เครื่องมือสำหรับทดสอบ"), 14.sp, C.muted)
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(C.card).clickable { Engine.addSamples() }.padding(12.dp)) {
                T(tr("Add 70 days of sample sits", "เพิ่มรอบนั่งตัวอย่าง 70 วัน"), 14.sp)
            }
            T("DND: " + Alerts.dndDebug(ctx) + " → " + (if (Alerts.dndBlocksAlarms(ctx)) "blocks alarms" else "alarms OK"), 12.sp, C.dim)
        }
        Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
            T(tr("Delete all history", "ลบประวัติทั้งหมด"), 15.sp, Color(0xFFF0A49A), modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { confirmAll = true }.padding(12.dp))
        }
        T("Ana prototype 0.9", 12.sp, C.dim, modifier = Modifier.fillMaxWidth())
    }
    if (confirmAll) {
        Dialog(onDismissRequest = { confirmAll = false }) {
            Column(Modifier.cardBox(28.dp).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                T(tr("Delete all history?", "ลบประวัติทั้งหมด?"), 20.sp, weight = FontWeight.Medium)
                T("📱 " + tr("This phone", "เครื่องนี้"), 14.sp)
                HoldButton(2000, { Engine.deleteAll(); confirmAll = false }) { Icon(Icons.bin, 24.dp, Color(0xFFF7C7BE)) }
                T(tr("Hold to delete", "กดค้างเพื่อลบ"), 14.sp, C.muted, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

private fun Modifier.fillMaxWidthCenter() = this.fillMaxWidth()

@Suppress("unused") private val unusedAlign = TextAlign.Center
