package com.example.hardemusic.data

import java.time.LocalDate
import kotlin.math.*

internal object ListeningRules {
    fun overlap(seconds: Int, duration: Int, next: Int) =
        minOf(seconds.coerceIn(0, 12) * 1000, duration / 2, next / 2).coerceAtLeast(0)

    fun gains(fraction: Float): Pair<Float, Float> {
        val angle = fraction.coerceIn(0f, 1f) * PI / 2
        return cos(angle).toFloat() to sin(angle).toFloat()
    }

    fun threshold(duration: Int) = if (duration > 0) min(5000, duration / 2).coerceAtLeast(1) else 5000

    fun longestRun(days: Collection<LocalDate>): Int {
        val sorted = days.distinct().sorted()
        var best = 0
        var run = 0
        for ((i, day) in sorted.withIndex()) {
            run = if (i > 0 && sorted[i - 1].plusDays(1) == day) run + 1 else 1
            best = max(best, run)
        }
        return best
    }

    fun fileName(pattern: String, title: String, artist: String, album: String?, number: Int?, extension: String = "mp3"): String {
        val tokens = mapOf("title" to title, "artist" to artist, "album" to album.orEmpty(),
            "track" to number?.toString().orEmpty().padStart(2, '0'))
        val raw = Regex("[{](title|artist|album|track)[}]").replace(pattern) {
            tokens.getValue(it.groupValues[1])
        }
        return raw.map { if (it.code < 32 || it in "/\\:*?\"<>|") '_' else it }.joinToString("")
            .trim(' ', '.').removeSuffix(".$extension").take(60).trimEnd() + ".$extension"
    }
}
