package com.cannygrind.ana

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Shows docs/help/<name>.<en|th>.md word for word: "## " headings, "- " bullets, **bold**, paragraphs. */
@Composable
fun HelpScreen(name: String, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val text = remember(name) {
        val file = "help/$name.${if (isThai) "th" else "en"}.md"
        try { ctx.assets.open(file).bufferedReader().readText() } catch (_: Exception) { "" }
    }
    val lines = text.lines()
    val title = lines.firstOrNull { it.startsWith("# ") }?.removePrefix("# ") ?: ""
    Column(Modifier.fillMaxSize().background(C.ground).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Header(title, onBack)
        lines.filter { it.isNotBlank() && !it.startsWith("# ") }.forEach { line ->
            when {
                line.startsWith("## ") -> { Spacer(Modifier.height(8.dp)); T(line.removePrefix("## "), 18.sp, C.gold, FontWeight.Medium) }
                line.startsWith("- ") -> Row { T("•", 15.sp, C.muted); Spacer(Modifier.width(10.dp)); Rich(line.removePrefix("- ")) }
                else -> Rich(line)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun Rich(s: String) {
    val parts = s.split("**")
    Text(buildAnnotatedString {
        parts.forEachIndexed { i, p -> if (i % 2 == 1) withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = C.text)) { append(p) } else append(p) }
    }, style = TextStyle(fontSize = 15.sp, color = Color(0xFFCFCDC8), lineHeight = 22.sp))
}

