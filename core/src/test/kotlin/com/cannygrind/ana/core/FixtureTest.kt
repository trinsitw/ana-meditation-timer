package com.cannygrind.ana.core

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/** Stage 0: the golden fixture is reachable from the core tests (G-01). Later stages add the G group in full. */
class FixtureTest {
    private val dir = File(System.getProperty("ana.fixtures"))

    @Test fun `G-01 golden fixture has 133 sits`() {
        val sits = Fixture.parse(File(dir, "golden_sits.csv").readText())
        assertEquals(133, sits.size)
        assertEquals(171_127, sits.sumOf { it.actualSec })
    }
}
