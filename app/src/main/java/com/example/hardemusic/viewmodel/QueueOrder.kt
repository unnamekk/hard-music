package com.example.hardemusic.viewmodel

import kotlin.random.Random

internal object QueueOrder {
    /** Keep the requested track first so the whole shuffled list can be heard. */
    fun <T> shuffled(items: List<T>, first: Int, random: Random = Random.Default): List<T> {
        if (items.size < 2) return items
        val copy = items.toMutableList()
        if (first !in items.indices) copy.shuffle(random)
        else {
            copy[first] = copy[0]
            copy[0] = items[first]
            copy.subList(1, copy.size).shuffle(random)
        }
        return copy
    }

    fun next(index: Int, size: Int, repeat: Int, completed: Boolean): Int? = when {
        index !in 0 until size -> null
        completed && repeat == 2 -> index
        index + 1 < size -> index + 1
        repeat == 1 -> 0
        else -> null
    }

    fun <T> remove(items: List<T>, index: Int, deleted: (T) -> Boolean): Pair<List<T>, Int> {
        val kept = ArrayList<T>(items.size)
        var before = 0
        items.forEachIndexed { i, item ->
            if (!deleted(item)) {
                if (i < index) before++
                kept.add(item)
            }
        }
        return kept to if (index < 0) -1 else before.coerceAtMost(kept.lastIndex)
    }
}
