package com.elitepath.study

import org.junit.Assert.assertEquals
import org.junit.Test

class StudyProgressTrackerTest {
    @Test
    fun recordsAttemptsAndKeepsBestScore() {
        val first = StudyProgressTracker.record(QuizProgress(), 76)
        val second = StudyProgressTracker.record(first, 91)
        val third = StudyProgressTracker.record(second, 63)
        assertEquals(3, third.attempts)
        assertEquals(63, third.lastScore)
        assertEquals(91, third.bestScore)
    }

    @Test
    fun clampsScoresToValidPercentRange() {
        val progress = StudyProgressTracker.record(QuizProgress(), 140)
        assertEquals(100, progress.lastScore)
        assertEquals(100, progress.bestScore)
    }

    @Test
    fun adaptsDifficultyAtDefinedScoreThresholds() {
        assertEquals(3, StudyProgressTracker.nextDifficulty(2, 80))
        assertEquals(1, StudyProgressTracker.nextDifficulty(2, 50))
        assertEquals(2, StudyProgressTracker.nextDifficulty(2, 65))
        assertEquals(3, StudyProgressTracker.nextDifficulty(3, 100))
        assertEquals(1, StudyProgressTracker.nextDifficulty(1, 0))
    }
}
