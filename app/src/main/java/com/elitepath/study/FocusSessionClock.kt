package com.elitepath.study

object FocusSessionClock {
    fun deadlineAfter(nowMillis: Long, remainingSeconds: Int): Long =
        nowMillis + remainingSeconds.coerceAtLeast(0) * 1_000L

    fun remainingSeconds(deadlineMillis: Long, nowMillis: Long): Int {
        if (deadlineMillis <= nowMillis) return 0
        val remainingMillis = deadlineMillis - nowMillis
        return ((remainingMillis + 999L) / 1_000L)
            .coerceAtMost(Int.MAX_VALUE.toLong())
            .toInt()
    }
}
