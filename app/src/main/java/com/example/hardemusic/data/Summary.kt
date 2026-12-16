package com.example.hardemusic.data

import java.time.LocalDate

internal data class Listen(val id: String, val title: String, val artist: String, val album: String,
    val day: LocalDate, val hour: Int, val plays: Long, val ms: Long, val skips: Long)

internal data class Period(val from: LocalDate, val until: LocalDate, val previous: LocalDate? = null) {
    companion object {
        fun select(today: LocalDate, tab: Int, offset: Int): Period {
            val month = today.withDayOfMonth(1).minusMonths(offset.toLong())
            val year = today.withDayOfYear(1).minusYears(offset.toLong())
            return when (tab) {
                0 -> Period(today, today.plusDays(1))
                1 -> Period(today.minusDays(today.dayOfWeek.value - 1L), today.plusDays(1))
                2 -> Period(month, month.plusMonths(1), month.minusMonths(1))
                3 -> Period(year, year.plusYears(1))
                else -> Period(LocalDate.of(1970, 1, 1), today.plusDays(1))
            }
        }
    }
}

internal data class Report(val total: Long, val plays: Long, val streak: Int, val days: Map<LocalDate, Long>,
    val hours: List<Long>, val ranks: List<List<Pair<String,Long>>>, val previous: Long?) {
    val bestDay = days.maxByOrNull { it.value }
    val peak = hours.maxOrNull()?.coerceAtLeast(1) ?: 1
}

internal fun summarize(rows: List<Listen>, period: Period, genres: Map<String, String>): Report {
    val days = sortedMapOf<LocalDate, Long>()
    val hours = MutableList(24) { 0L }
    val ranks = List(5) { mutableMapOf<String, Long>() }
    var previous = 0L
    var plays = 0L
    fun add(index: Int, label: String?, count: Long) {
        if (!label.isNullOrBlank() && count > 0) ranks[index][label] = (ranks[index][label] ?: 0) + count
    }
    for (r in rows) {
        if (r.day >= period.until) continue
        if (r.day < period.from) {
            if (period.previous != null && r.day >= period.previous) previous += r.ms
            continue
        }
        if (r.ms > 0) days[r.day] = (days[r.day] ?: 0) + r.ms
        hours[r.hour] += r.ms
        plays += r.plays
        val title = r.title + " · " + r.artist
        add(0, title, r.plays)
        add(1, r.artist, r.plays)
        add(2, r.album, r.plays)
        add(3, genres[r.id], r.plays)
        add(4, title, r.skips)
    }
    return Report(hours.sum(), plays, ListeningRules.longestRun(days.keys), days, hours,
        ranks.map { it.toList().sortedWith(compareByDescending<Pair<String, Long>> { p -> p.second }
            .thenBy { p -> p.first }).take(5) }, previous.takeIf { period.previous != null && it > 0 })
}
