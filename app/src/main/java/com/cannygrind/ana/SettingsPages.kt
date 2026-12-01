package com.cannygrind.ana

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Image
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cannygrind.ana.core.Markdown

const val SOURCE_URL = "https://github.com/trinsitw/ana-meditation-timer"
const val PRIVACY_URL = "$SOURCE_URL/blob/main/docs/privacy.md"

/** A full-width row of Settings: icon, words, and › when it opens a page. */
@Composable
fun SettingsRow(icon: DrawScope.(Color) -> Unit, label: String, color: Color = LocalAnaColors.current.text, arrow: Boolean = true,
                onClick: () -> Unit) {
    val c = LocalAnaColors.current
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).cardBox(c.card, c.line, 18.dp).clickable(onClick = onClick)
        .padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, 20.dp, if (color == c.text) c.muted else color); Spacer(Modifier.width(12.dp))
        T(label, 16.sp, color, modifier = Modifier.weight(1f))
        if (arrow) Icon(Icons.back, 18.dp, c.muted, Modifier.graphicsFlipX())
    }
}

fun Modifier.graphicsFlipX() = this.graphicsLayer(scaleX = -1f)

/** Google Drive card (design 6, board 6b): in Stage 4 only the Not connected state; Connect arrives in Stage 5. */
@Composable
fun DriveCard() {
    val c = LocalAnaColors.current
    Column(Modifier.fillMaxWidth().cardBox(c.card, c.line, 20.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.cloud, 20.dp, c.muted); Spacer(Modifier.width(10.dp)); T(stringResource(R.string.sync)) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).clip(CircleShape).background(c.ground).border(1.5.dp, c.line, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.phone, 18.dp, c.muted)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                T(stringResource(R.string.not_connected), 15.sp)
                T(stringResource(R.string.only_this_phone), 13.sp, c.muted)
            }
        }
        Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp)).background(c.gold.copy(alpha = if (BuildConfig.TEST_TOOLS) 0.45f else 1f))
            .padding(10.dp), contentAlignment = Alignment.Center) {
            T(stringResource(R.string.connect), 16.sp, Color(0xFF15120B), FontWeight.Medium)
        }
        Row {
            Icon(Icons.info, 14.dp, c.muted, Modifier.padding(top = 3.dp)); Spacer(Modifier.width(8.dp))
            T(stringResource(R.string.connect_note), 13.sp, c.muted)
        }
        if (BuildConfig.TEST_TOOLS) T(stringResource(R.string.drive_later), 12.sp, Orange)
    }
}

/** Manual and FAQ (design 3.8): the help text in the phone's language, word for word from docs/help. */
@Composable
fun HelpScreen(name: String, title: String, onBack: () -> Unit) {
    val c = LocalAnaColors.current
    val ctx = LocalContext.current
    val l = locale()
    val blocks = remember(name, l) {
        val file = "help/$name.${if (l.thai()) "th" else "en"}.md"
        Markdown.parse(ctx.assets.open(file).bufferedReader().use { it.readText() })
    }
    val pauseInline = mapOf("pause" to androidx.compose.foundation.text.InlineTextContent(
        androidx.compose.ui.text.Placeholder(14.sp, 16.sp, androidx.compose.ui.text.PlaceholderVerticalAlign.TextCenter)) {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
            repeat(2) { Box(Modifier.width(3.5.dp).fillMaxSize(0.75f).background(c.text, RoundedCornerShape(1.dp))) }
        }
    })
    Column(Modifier.fillMaxSize().background(c.ground).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Header(title, onBack)
        blocks.drop(1).forEach { b ->   // the first block is the page title, shown in the header
            // ⏸ is not in the font and would fall back to a coloured emoji: it is drawn as the app's own pause bars.
            val text = buildAnnotatedString {
                b.spans.forEach { sp ->
                    val parts = sp.text.replace("\uFE0E", "").split("⏸")
                    parts.forEachIndexed { i, part ->
                        if (sp.bold) withStyle(SpanStyle(fontWeight = FontWeight.Medium, color = c.text)) { append(part) } else append(part)
                        if (i < parts.lastIndex) appendInlineContent("pause", "⏸")
                    }
                }
            }
            when (b.kind) {
                Markdown.Kind.Title, Markdown.Kind.Heading ->
                    androidx.compose.material3.Text(text, Modifier.padding(top = 10.dp).semantics { heading() },
                        style = TextStyle(fontFamily = Plex, fontSize = 18.sp, color = c.gold, fontWeight = FontWeight.Medium))
                Markdown.Kind.Bullet -> Row {
                    T("•", 16.sp, c.muted, modifier = Modifier.width(18.dp))
                    androidx.compose.material3.Text(text, style = TextStyle(fontFamily = Plex, fontSize = 16.sp, color = c.text, lineHeight = 24.sp),
                        inlineContent = pauseInline)
                }
                Markdown.Kind.Paragraph ->
                    androidx.compose.material3.Text(text, style = TextStyle(fontFamily = Plex, fontSize = 16.sp, color = c.text, lineHeight = 24.sp),
                        inlineContent = pauseInline)
            }
        }
    }
}

/** About (design 3.10): logo, name, version, four facts, three links, Made by Canny Grind Studio. */
@Composable
fun AboutScreen(onBack: () -> Unit, openLicenses: () -> Unit) {
    val c = LocalAnaColors.current
    val ctx = LocalContext.current
    fun open(url: String) = ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    Column(Modifier.fillMaxSize().background(c.ground).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Header(stringResource(R.string.about), onBack)
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(88.dp).clip(RoundedCornerShape(22.dp)).background(Night.ground), contentAlignment = Alignment.Center) {
                Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.size(88.dp))
            }
            T("Ana · Meditation Timer", 20.sp)
            T("${stringResource(R.string.version)} ${BuildConfig.VERSION_NAME}", 14.sp, c.muted)
        }
        Column(Modifier.fillMaxWidth().cardBox(c.card, c.line, 18.dp).padding(horizontal = 16.dp, vertical = 4.dp)) {
            listOf(Icons.gift to R.string.fact_free, Icons.lock to R.string.fact_private, Icons.cloud to R.string.fact_data, Icons.code to R.string.fact_open)
                .forEachIndexed { i, (ic, s) ->
                    if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
                    Row(Modifier.padding(vertical = 12.dp)) {
                        Icon(ic, 20.dp, c.gold, Modifier.padding(top = 2.dp)); Spacer(Modifier.width(12.dp)); T(stringResource(s), 15.sp)
                    }
                }
        }
        SettingsRow(Icons.code, stringResource(R.string.source_code)) { open(SOURCE_URL) }
        SettingsRow(Icons.lock, stringResource(R.string.privacy_policy)) { open(PRIVACY_URL) }
        SettingsRow(Icons.list, stringResource(R.string.licenses), onClick = openLicenses)
        Column(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            T(stringResource(R.string.made_by), 12.sp, c.muted); T("Canny Grind Studio", 15.sp)
        }
    }
}

/** Open-source licenses (design 3.10): the third-party notices; About itself names none of them. */
@Composable
fun LicensesScreen(onBack: () -> Unit) {
    val c = LocalAnaColors.current
    val ctx = LocalContext.current
    val ofl = remember { ctx.resources.openRawResource(R.raw.ofl_ibm_plex).bufferedReader().use { it.readText() } }
    val apache = "Licensed under the Apache License, Version 2.0 (the \"License\"); you may not use this file except in compliance " +
        "with the License. You may obtain a copy of the License at https://www.apache.org/licenses/LICENSE-2.0. Unless required by " +
        "applicable law or agreed to in writing, software distributed under the License is distributed on an \"AS IS\" BASIS, " +
        "WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied."
    Column(Modifier.fillMaxSize().background(c.ground).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Header(stringResource(R.string.licenses), onBack)
        listOf(
            "AndroidX, Jetpack Compose, Room" to "Copyright The Android Open Source Project. $apache",
            "Kotlin, kotlinx.coroutines" to "Copyright JetBrains s.r.o. and Kotlin Programming Language contributors. $apache",
            "IBM Plex Sans Thai" to ofl,
        ).forEach { (name, text) ->
            Column(Modifier.fillMaxWidth().cardBox(c.card, c.line, 18.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                T(name, 15.sp); T(text, 12.sp, c.muted)
            }
        }
    }
}

/**
 * Delete all history (design 3.9, board 7): what will be lost, where (this phone; Drive too once connected in Stage 5),
 * and a wide 2-second Hold to delete button with its words.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeleteAllSheet(sits: Int, hours: Long, streak: Int, onDismiss: () -> Unit, onDelete: () -> Unit) {
    val c = LocalAnaColors.current
    val progress = remember { Animatable(0f) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = c.card) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            T(stringResource(R.string.delete_all_q), 20.sp)
            RowOrColumn(gap = 8.dp) {
                listOf("$sits" to R.string.sessions, "$hours" to R.string.total_hours, "$streak" to R.string.day_streak).forEach { (v, l) ->
                    Column(Modifier.cardBox(c.ground, c.line, 14.dp).padding(12.dp)) { T(v, 22.sp); T(stringResource(l), 12.sp, c.muted) }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.phone, 20.dp, c.muted); Spacer(Modifier.width(10.dp)); T(stringResource(R.string.this_phone), 15.sp)
            }
            Box(Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(18.dp)).border(1.5.dp, Red, RoundedCornerShape(18.dp))
                .drawBehind { if (progress.value > 0f) drawRect(Red.copy(alpha = 0.35f), size = size.copy(width = size.width * progress.value)) }
                .holdToAct(2000, progress, stringResource(R.string.delete_all_hold), stringResource(R.string.again_delete), onDelete)
                .padding(12.dp), contentAlignment = Alignment.Center) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.bin, 20.dp, Red); Spacer(Modifier.width(10.dp)); T(stringResource(R.string.hold_to_delete), 17.sp, Red, FontWeight.Medium)
                }
            }
            Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp)).clickable(onClick = onDismiss).padding(10.dp),
                contentAlignment = Alignment.Center) { T(stringResource(R.string.cancel), 16.sp, c.muted) }
        }
    }
}
