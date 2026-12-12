package com.elitepath.study

import org.junit.Assert.assertEquals
import org.junit.Test

class FocusSessionClockTest {
    @Test
    fun deadlineUsesNonNegativeRemainingTime() {
        assertEquals(12_500L, FocusSessionClock.deadlineAfter(500L, 12))
        assertEquals(500L, FocusSessionClock.deadlineAfter(500L, -4))
    }

    @Test
    fun deadlineSaturatesInsteadOfOverflowing() {
        assertEquals(Long.MAX_VALUE, FocusSessionClock.deadlineAfter(Long.MAX_VALUE - 500L, 1))
    }

    @Test
    fun remainingSecondsRoundsUpForPartialSecond() {
        assertEquals(10, FocusSessionClock.remainingSeconds(10_000L, 1L))
        assertEquals(2, FocusSessionClock.remainingSeconds(2_001L, 500L))
        assertEquals(0, FocusSessionClock.remainingSeconds(999L, 1_000L))
    }

    @Test
    fun remainingSecondsNeverExceedsIntegerRange() {
        assertEquals(Int.MAX_VALUE, FocusSessionClock.remainingSeconds(Long.MAX_VALUE, 0L))
    }
}
