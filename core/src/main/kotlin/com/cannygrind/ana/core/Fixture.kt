package com.cannygrind.ana.core

/** A saved sit, as stored and as in the golden fixture: start in UTC with the time zone where it happened. */
data class SitRecord(val id: String, val startUtc: String, val zone: String, val plannedSec: Int, val actualSec: Int)

/** Reads the golden fixture's CSV (docs/test_fixtures/golden_sits.csv). */
object Fixture {
    fun parse(csv: String): List<SitRecord> = csv.lineSequence().drop(1).filter { it.isNotBlank() }.map { line ->
        val c = line.split(",")
        SitRecord(c[0], c[1], c[2], c[3].toInt(), c[4].toInt())
    }.toList()
}
