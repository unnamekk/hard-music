package com.example.hardemusic.ui.theme

import org.junit.Assert.*
import org.junit.Test

class LookTest {
    @Test fun restoredOrderKeepsKnownUniqueItems() {
        assertEquals(listOf("artists", "songs"), ordered(listOf("bad", "artists", "songs", "artists"), tabs, tabs))
        assertEquals(tabs, ordered(emptyList(), tabs, tabs))
        assertEquals(Look().home, ordered(listOf("?"), sections, Look().home))
    }

    @Test fun rgbInputIsStrict() {
        assertEquals(0x0011ff, Colors.parse("#0011Ff"))
        assertEquals(0xffffff, Colors.parse("ffffff"))
        for (text in listOf("123", "#fe3", "abcz00", "-12345", "11223344", "##123456")) assertNull(Colors.parse(text))
    }

    @Test fun transparentArtworkFallsBackAndColorNoiseIsGrouped() {
        assertNull(Colors.fromArt(intArrayOf(0, 0x00ff00ff)))
        val palette = Colors.fromArt(intArrayOf(0xfff52244.toInt(), 0xfff82148.toInt(), 0xff1000ff.toInt()))!!
        assertTrue((palette.bg shr 16) > (palette.bg and 255))
        assertEquals(palette, palette.readable())
    }

    @Test fun presetsAndCustomBackgroundsMeetContrast() {
        for (c in presets.values + (0..255).map { Colors(it * 0x010101, 0xaaaaaa, 0x335577) }) {
            val safe = c.readable()
            assertEquals(c.bg, safe.bg)
            val b = Colors.luminance(c.bg)
            for (color in listOf(safe.ink, safe.accent)) {
                val v = Colors.luminance(color)
                assertTrue((maxOf(b, v) + .05) / (minOf(b, v) + .05) >= 4.5)
            }
        }
    }
}
