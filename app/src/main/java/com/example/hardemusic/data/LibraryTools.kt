package com.example.hardemusic.data

import java.text.Normalizer

internal object SearchKey {
    private val separators = Regex("[^\\p{L}\\p{N}]+")
    fun of(text: String) = Normalizer.normalize(text.lowercase(), Normalizer.Form.NFKD)
        .replace(separators, "")
    fun terms(query: String) = query.trim().split(Regex("\\s+")).map(::of).filter(String::isNotEmpty).distinct()
    fun matches(key: String, terms: List<String>) = terms.isNotEmpty() && terms.all(key::contains)
}

internal data class SleepPlan(val minutes: Int, val started: Long) {
    val atEnd get() = minutes == 0
    fun remaining(now: Long) = (minutes * 60000L - (now - started)).coerceAtLeast(0)
    fun due(now: Long, completed: Boolean = false) = if (atEnd) completed else remaining(now) == 0L
}
