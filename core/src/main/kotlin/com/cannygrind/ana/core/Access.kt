package com.cannygrind.ana.core

/**
 * The two-step confirm of a hold button for TalkBack and Switch Access (design 3c): the first accessibility click arms
 * it, a second within the window acts. Only accessibility clicks come here; touch keeps the hold rule.
 */
class ConfirmGate(private val windowMs: Long = 5000) {
    enum class Result { Armed, Act }

    private var armedAt: Long? = null
    val armed get() = armedAt != null

    fun activate(now: Long): Result {
        val at = armedAt
        return if (at != null && now - at < windowMs) { armedAt = null; Result.Act } else { armedAt = now; Result.Armed }
    }

    /** True once the window has passed; the button then returns to normal and TalkBack says Cancelled. */
    fun expired(now: Long): Boolean = armedAt?.let { now - it >= windowMs } ?: false

    fun cancel() { armedAt = null }
}

/** The Manual and FAQ as shipped in docs/help (design 3.8): titles, headings, bullets, paragraphs, bold. */
object Markdown {
    enum class Kind { Title, Heading, Bullet, Paragraph }
    data class Span(val text: String, val bold: Boolean)
    data class Block(val kind: Kind, val spans: List<Span>)

    fun parse(md: String): List<Block> {
        val out = mutableListOf<Block>()
        val para = mutableListOf<String>()
        fun flush() { if (para.isNotEmpty()) { out += Block(Kind.Paragraph, spans(para.joinToString(" "))); para.clear() } }
        for (raw in md.lines()) {
            val line = raw.trimEnd()
            when {
                line.isBlank() -> flush()
                line.startsWith("## ") -> { flush(); out += Block(Kind.Heading, spans(line.removePrefix("## "))) }
                line.startsWith("# ") -> { flush(); out += Block(Kind.Title, spans(line.removePrefix("# "))) }
                line.startsWith("- ") || line.startsWith("* ") -> { flush(); out += Block(Kind.Bullet, spans(line.drop(2))) }
                else -> para += line
            }
        }
        flush()
        return out
    }

    private fun spans(s: String): List<Span> =
        s.split("**").mapIndexedNotNull { i, part -> if (part.isEmpty()) null else Span(part, i % 2 == 1) }
}

/** What TalkBack says for the charts (design 3c), as numbers; the words come from the app's strings. */
object Speech {
    /** The busiest hour; a second only if it has at least half as many sits and is at least 2 hours away. */
    fun busiestHours(byHour: IntArray): List<Int> {
        val order = byHour.indices.filter { byHour[it] > 0 }.sortedWith(compareByDescending<Int> { byHour[it] }.thenBy { it })
        val first = order.firstOrNull() ?: return emptyList()
        val second = order.drop(1).firstOrNull { h ->
            val apart = minOf((h - first + 24) % 24, (first - h + 24) % 24)
            apart >= 2 && byHour[h] * 2 >= byHour[first]
        }
        return listOfNotNull(first, second?.takeIf { byHour[it] * 2 >= byHour[first] })
    }

    /** The two biggest bars, most first (empty bars left out). */
    fun topBars(bars: List<Stats.Bar>): List<Stats.Bar> = bars.filter { it.count > 0 }.sortedByDescending { it.count }.take(2)
}
