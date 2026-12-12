package com.elitepath.study

data class QuizProgress(
    val attempts: Int = 0,
    val lastScore: Int = -1,
    val bestScore: Int = 0
)

object StudyProgressTracker {
    fun record(previous: QuizProgress, score: Int): QuizProgress {
        val safeScore = score.coerceIn(0, 100)
        return QuizProgress(
            attempts = previous.attempts + 1,
            lastScore = safeScore,
            bestScore = maxOf(previous.bestScore.coerceIn(0, 100), safeScore)
        )
    }

    fun nextDifficulty(current: Int, score: Int): Int = when {
        score >= 80 -> (current + 1).coerceAtMost(3)
        score <= 50 -> (current - 1).coerceAtLeast(1)
        else -> current.coerceIn(1, 3)
    }
}
