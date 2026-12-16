package com.example.hardemusic.data

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class PolishTest {
    @Test fun accentsPunctuationAndWordOrder() {
        val key = SearchKey.of("¿Cómo estás?") + " " + SearchKey.of("AC/DC")
        assertTrue(SearchKey.matches(key, SearchKey.terms("acdc COMO")))
        assertTrue(SearchKey.matches(key, SearchKey.terms("  estás   AC/DC ")))
        assertFalse(SearchKey.matches(key, SearchKey.terms("como jazz")))
        assertFalse(SearchKey.matches(key, SearchKey.terms("!?")))
        assertEquals("beyonce", SearchKey.of("BEYONCÉ"))
    }

    @Test fun supportsNonLatinScripts() {
        assertTrue(SearchKey.matches(SearchKey.of("東京・音楽"), SearchKey.terms("音楽 東京")))
    }

    @Test fun deadlineUsesElapsedTimeAcrossTracks() {
        val plan = SleepPlan(5, 1000)
        assertFalse(plan.due(300999, completed = true))
        assertTrue(plan.due(301000))
        assertEquals(0L, plan.remaining(500000))
    }

    @Test fun endModeIgnoresTime() {
        val plan = SleepPlan(0, 100)
        assertFalse(plan.due(900000))
        assertTrue(plan.due(900000, true))
    }

    private val today = LocalDate.of(2024, 3, 1)
    @Test fun periodsIncludeLeapDayAndCrossYears() {
        val feb = Period.select(today, 2, 1)
        assertEquals(today.minusDays(29), feb.from)
        assertEquals(today, feb.until)
        assertEquals(LocalDate.of(2023,12,1), Period.select(today, 2, 2).previous)
        assertEquals(LocalDate.of(2023,1,1), Period.select(today, 3, 1).from)
        assertEquals(today.minusDays(4), Period.select(today, 1, 0).from)
    }

    private fun row(day: Int, plays: Long, ms: Long, skips: Long = 0) =
        Listen("id", "Song", "Artist", "Album", today.plusDays(day.toLong()), 23, plays, ms, skips)

    @Test fun monthlyStatsSeparateSkipsAndPreviousMonth() {
        val report = summarize(listOf(row(-1, 7, 70000), row(0, 1, 12000), row(1, 0, 1500, 1),
            row(2, 2, 18000), row(31, 10, 100000)), Period.select(today, 2, 0), mapOf("id" to "Rock"))
        assertEquals(70000L, report.previous)
        assertEquals(31500L, report.total)
        assertEquals(3L, report.plays)
        assertEquals(3, report.streak)
        assertEquals(today.plusDays(2), report.bestDay?.key)
        assertEquals(31500L, report.hours[23])
        assertEquals("Rock" to 3L, report.ranks[3].single())
        assertEquals(1L, report.ranks[4].single().second)
    }

    @Test fun absentHistoryDoesNotInventRankings() {
        val report = summarize(emptyList(), Period.select(today, 2, 0), emptyMap())
        assertNull(report.previous)
        assertNull(report.bestDay)
        assertTrue(report.ranks.all { it.isEmpty() })
        assertEquals(0, report.streak)
    }
}
