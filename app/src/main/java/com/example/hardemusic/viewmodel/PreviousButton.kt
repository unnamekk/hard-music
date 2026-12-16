package com.example.hardemusic.viewmodel

/** One instance per player. Use monotonic time for all input sources. */
internal class PreviousButton {
    private var firstPress: Long? = null

    fun reset() {
        firstPress = null
    }

    fun press(nowMs: Long, hasPrevious: Boolean): Action {
        val first = firstPress
        if (first != null && nowMs - first in 0L..DOUBLE_PRESS_MS) {
            reset()
            if (hasPrevious) return Action.PREVIOUS
        } else {
            firstPress = nowMs
        }
        return Action.RESTART
    }

    enum class Action { RESTART, PREVIOUS }

    private companion object {
        const val DOUBLE_PRESS_MS = 1_200L
    }
}
