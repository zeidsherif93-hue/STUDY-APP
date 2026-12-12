package com.elitepath.study

import org.junit.Assert.assertEquals
import org.junit.Test

class McqProgressTrackerTest {
    @Test
    fun firstCorrectAnswerIncreasesAnsweredAndCorrectCounts() {
        assertEquals(McqProgress(1, 1), McqProgressTracker.record(McqProgress(), null, 2, 2))
    }

    @Test
    fun firstWrongAnswerIncreasesOnlyAnsweredCount() {
        assertEquals(McqProgress(1, 0), McqProgressTracker.record(McqProgress(), null, 1, 2))
    }

    @Test
    fun changingWrongAnswerToCorrectUpdatesOnlyCorrectCount() {
        assertEquals(McqProgress(1, 1), McqProgressTracker.record(McqProgress(1, 0), 1, 2, 2))
    }

    @Test
    fun changingCorrectAnswerToWrongDecreasesCorrectCount() {
        assertEquals(McqProgress(1, 0), McqProgressTracker.record(McqProgress(1, 1), 2, 1, 2))
    }

    @Test
    fun retryDoesNotDoubleCountQuestion() {
        assertEquals(McqProgress(3, 2), McqProgressTracker.record(McqProgress(3, 2), 0, 1, 1))
    }
}
