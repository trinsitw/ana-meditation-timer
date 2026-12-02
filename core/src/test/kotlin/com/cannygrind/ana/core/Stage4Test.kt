package com.cannygrind.ana.core

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.time.Instant
import java.time.LocalDate

/** Stage 4 rules: the TalkBack two-step confirm (X-04), the help reader (SE-02), the spoken chart summaries (X-06). */
class Stage4Test {
    // ---- X-04 ----

    @Test fun `X-04 first activation arms, a second within 5 s acts`() {
        val g = ConfirmGate(5000)
        assertEquals(ConfirmGate.Result.Armed, g.activate(1000))
        assertEquals(ConfirmGate.Result.Act, g.activate(5999))
        assertEquals(false, g.armed)
    }

    @Test fun `X-04 after 5 s the gate falls back and a new activation only arms again`() {
        val g = ConfirmGate(5000)
        g.activate(0)
        assertEquals(true, g.expired(5000))
        assertEquals(ConfirmGate.Result.Armed, g.activate(5001))
        g.cancel()
        assertEquals(false, g.armed)
    }

    // ---- SE-02 ----

    @Test fun `SE-02 the help reader keeps every word of the manual`() {
        val text = File(System.getProperty("ana.fixtures"), "../help/manual.en.md").readText()
        val blocks = Markdown.parse(text)
        assertEquals(Markdown.Block(Markdown.Kind.Title, listOf(Markdown.Span("Manual", false))), blocks.first())
        assertEquals(Markdown.Kind.Heading, blocks[1].kind)
        val words = { s: String -> s.replace(Regex("[#*\\-]"), " ").split(Regex("\\s+")).filter { it.isNotBlank() } }
        assertEquals(words(text), blocks.flatMap { b -> b.spans.flatMap { words(it.text) } })
    }

    @Test fun `SE-02 bold, bullets and paragraphs`() {
        val b = Markdown.parse("## Head\nA line\nand more **bold** end.\n\n- one\n- two **b**")
        assertEquals(listOf(Markdown.Kind.Heading, Markdown.Kind.Paragraph, Markdown.Kind.Bullet, Markdown.Kind.Bullet), b.map { it.kind })
        assertEquals(listOf("A line and more ", "bold", " end."), b[1].spans.map { it.text })
        assertEquals(listOf(false, true, false), b[1].spans.map { it.bold })
        assertEquals("two ", b[3].spans[0].text)
    }

    // ---- X-06 ----

    @Test fun `X-06 when you sit, the busiest hour and a second one only if it is busy enough and apart`() {
        val h = IntArray(24); h[5] = 73; h[6] = 25; h[21] = 17; h[20] = 13
        assertEquals(listOf(5), Speech.busiestHours(h))          // 21 has 17 < 73 / 2
        h[21] = 40
        assertEquals(listOf(5, 21), Speech.busiestHours(h))
        val near = IntArray(24); near[5] = 10; near[6] = 9
        assertEquals(listOf(5), Speech.busiestHours(near))       // only 1 hour apart
        assertEquals(emptyList<Int>(), Speech.busiestHours(IntArray(24)))
    }

    @Test fun `X-06 golden fixture summaries`() {
        val dir = File(System.getProperty("ana.fixtures"))
        val sits = Fixture.parse(File(dir, "golden_sits.csv").readText()).map {
            Sit(it.id, Instant.parse(it.startUtc).toEpochMilli(), it.zone, it.plannedSec, it.actualSec)
        }
        val st = Stats(sits)
        assertEquals(listOf(5), Speech.busiestHours(st.byHour()))
        // How long you sit: the two biggest bars, most first.
        assertEquals(listOf("15", "20"), Speech.topBars(st.lengths()).map { it.label })
        // Time sat by week: the 12 weeks on screen at first, from Monday 7 Sep.
        val w = st.periods(Stats.Span.Week, LocalDate.of(2026, 11, 27)).takeLast(12)
        assertEquals(LocalDate.of(2026, 9, 7), w.first().start)
        assertEquals(w.sumOf { it.sec } / 3600, Tiles.hours(w.sumOf { it.sec }))
    }
}
