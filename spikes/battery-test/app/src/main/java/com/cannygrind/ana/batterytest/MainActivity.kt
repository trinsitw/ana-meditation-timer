package com.cannygrind.ana.batterytest

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val ground = Color(0xFF0F1115)
private val card = Color(0xFF1A1D23)
private val gold = Color(0xFFE0B872)
private val text = Color(0xFFE8E6E1)
private val muted = Color(0xFF9AA0A6)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        setContent { Screen() }
    }

    @Composable
    private fun Screen() {
        var tick by remember { mutableLongStateOf(0L) }
        var version by remember { mutableIntStateOf(0) }
        LaunchedEffect(Unit) { while (true) { tick = SystemClock.elapsedRealtime(); delay(1000) } }
        val running = Run.running(this)
        val report = remember(tick, version) { Run.report(this) }
        val pm = getSystemService(PowerManager::class.java)
        Column(Modifier.fillMaxSize().background(ground).safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            T("Ana battery test", 22.sp, text)
            T("ทดสอบว่าโทรศัพท์เครื่องนี้ปล่อยให้ตัวจับเวลาทำงานต่อได้ไหม ตอนปิดจอนานๆ\n" +
                "1. เลือกเวลา  2. กดปุ่ม power ปิดจอ วางเครื่องไว้ ไม่เสียบชาร์จ  3. รอจนเสียงกริ่งดัง  4. กด \"คัดลอกผล\" แล้วส่งให้ Claude", 14.sp, muted)
            T("โหมดประหยัดแบตเตอรี่ตอนนี้: " + if (pm.isPowerSaveMode) "เปิด" else "ปิด", 14.sp, gold)
            if (running) {
                val left = ((Run.target(this@MainActivity) - tick) / 1000).coerceAtLeast(0)
                T("กำลังทดสอบ ${Run.minutes(this@MainActivity)} นาที · เหลือ %d:%02d".format(left / 60, left % 60), 18.sp, text)
                Button("ยกเลิกการทดสอบ") { Run.cancel(this@MainActivity); version++ }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(1, 30, 60, 120).forEach { m ->
                        Box(Modifier.weight(1f)) { Button(if (m == 1) "1 นาที\n(ลองก่อน)" else "$m นาที") { Run.start(this@MainActivity, m); version++ } }
                    }
                }
            }
            if (report.isNotEmpty()) {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(card).padding(14.dp)) {
                    Text(report, style = TextStyle(fontSize = 13.sp, color = text, fontFamily = FontFamily.Monospace))
                }
                Button("คัดลอกผล") {
                    getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Ana battery test", report))
                }
            }
            Button("เปิดการตั้งค่าแบตเตอรี่ของแอปนี้ (ไม่ต้องเปลี่ยนอะไร แค่ดู)") {
                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:$packageName")))
            }
        }
    }

    @Composable
    private fun T(s: String, size: androidx.compose.ui.unit.TextUnit, color: Color) =
        Text(s, style = TextStyle(fontSize = size, color = color, lineHeight = size * 1.4f))

    @Composable
    private fun Button(label: String, onClick: () -> Unit) {
        Box(Modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(16.dp)).background(card).clickable(onClick = onClick),
            contentAlignment = Alignment.Center) { T(label, 15.sp, gold) }
    }
}
