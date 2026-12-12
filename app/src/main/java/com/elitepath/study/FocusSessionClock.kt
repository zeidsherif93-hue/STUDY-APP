package com.elitepath.study

object FocusSessionClock {
    fun deadlineAfter(nowMillis: Long, remainingSeconds: Int): Long {
        val durationMillis = remainingSeconds.coerceAtLeast(0).toLong() * 1_000L
        return if (nowMillis > Long.MAX_VALUE - durationMillis) {
            Long.MAX_VALUE
        } else {
            nowMillis + durationMillis
        }
    }

    fun remainingSeconds(deadlineMillis: Long, nowMillis: Long): Int {
        if (deadlineMillis <= nowMillis) return 0
        val remainingMillis = deadlineMillis - nowMillis
        val wholeSeconds = remainingMillis / 1_000L
        val roundedSeconds = wholeSeconds + if (remainingMillis % 1_000L == 0L) 0L else 1L
        return roundedSeconds.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }
}
