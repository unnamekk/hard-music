package com.example.hardemusic.data

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class ListeningRulesTest {
    @Test fun disabledMixAndShortTracks() {
        assertEquals(0, ListeningRules.overlap(0, 50000, 120000))
        assertEquals(12000, ListeningRules.overlap(13, 50000, 120000))
        assertEquals(1500, ListeningRules.overlap(10, 3000, 25000))
        assertEquals(1000, ListeningRules.overlap(10, 30000, 2000))
        assertEquals(0, ListeningRules.overlap(8, 30000, -1))
    }

    @Test fun gainsStayBoundedWithConstantPower() {
        var last = 1f
        for (i in -1..101) {
            val (a,b) = ListeningRules.gains(i / 100f)
            assertTrue(a in 0f..last && b in 0f..1f)
            assertEquals(1f, a*a+b*b, 0.0001f)
            last = a
        }
    }

    @Test fun lengthControlsMinimumListeningTime() {
        assertEquals(5000, ListeningRules.threshold(300000))
        assertEquals(1500, ListeningRules.threshold(3000))
        assertEquals(5000, ListeningRules.threshold(0))
    }

    @Test fun streakIgnoresDuplicatesAndCrossesYears() {
        val day = LocalDate.of(2025,12,31)
        assertEquals(3, ListeningRules.longestRun(listOf(day.plusDays(1),day,day,day.minusDays(1),day.plusDays(3))))
        assertEquals(0, ListeningRules.longestRun(emptyList()))
    }

    @Test fun patternsStayInsideOneFileName() {
        assertEquals("03 - AC_DC - Star_.mp3",
            ListeningRules.fileName("{track} - {artist} - {title}", "Star?", "AC/DC", null, 3))
        assertFalse(ListeningRules.fileName("../{album}", "a", "b", "..\\c", 1).contains("/"))
        assertEquals("A.mp3", ListeningRules.fileName("{title}.mp3", "A", "B", "", 0))
    }
}
