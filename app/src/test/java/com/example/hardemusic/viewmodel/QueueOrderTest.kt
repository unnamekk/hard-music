package com.example.hardemusic.viewmodel

import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class QueueOrderTest {
    @Test fun largeShuffleKeepsAnchorAndAllTracks() {
        val tracks = (0 until 100_000).toList()
        val order = QueueOrder.shuffled(tracks, 56_789, Random(7))
        assertEquals(56_789, order.first())
        assertEquals(tracks, order.sorted())
        assertEquals(0, tracks.first())
    }

    @Test fun duplicateEntriesKeepTheirPositionsWhenAdvancing() {
        val tracks = listOf("a", "b", "a", "c")
        assertEquals(3, QueueOrder.next(2, tracks.size, 0, false))
        assertEquals(tracks.sorted(), QueueOrder.shuffled(tracks, 2).sorted())
    }

    @Test fun repeatOneOnlyOnCompletion() {
        assertEquals(1, QueueOrder.next(1, 4, 2, true))
        assertEquals(2, QueueOrder.next(1, 4, 2, false))
    }

    @Test fun handlesEmptyAndEndOfQueue() {
        assertNull(QueueOrder.next(-1, 0, 1, true))
        assertNull(QueueOrder.next(2, 3, 0, true))
        assertEquals(0, QueueOrder.next(2, 3, 1, true))
        assertEquals(0, QueueOrder.next(0, 1, 1, false))
    }

    @Test fun deletingBeforeAndAtCurrentTrackChoosesSuccessor() {
        val tracks = listOf(1, 2, 3, 2, 4, 5)
        assertEquals(listOf(1, 4, 5) to 1, QueueOrder.remove(tracks, 2) { it in 2..3 })
        assertEquals(listOf(1, 3, 4, 5) to 1, QueueOrder.remove(tracks, 2) { it == 2 })
        assertEquals(emptyList<Int>() to -1, QueueOrder.remove(tracks, 2) { true })
    }
}
