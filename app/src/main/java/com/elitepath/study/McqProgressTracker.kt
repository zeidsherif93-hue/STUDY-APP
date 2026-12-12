package com.elitepath.study

data class McqProgress(
    val answeredCount: Int = 0,
    val correctCount: Int = 0
)

object McqProgressTracker {
    fun record(
        progress: McqProgress,
        previousAnswer: Int?,
        newAnswer: Int,
        correctIndex: Int
    ): McqProgress {
        if (newAnswer < 0) return progress
        val wasAnswered = previousAnswer != null
        val previousAnswerIsKnown = previousAnswer != null && previousAnswer >= 0
        val previousWasCorrect = previousAnswerIsKnown && previousAnswer == correctIndex
        val newIsCorrect = newAnswer == correctIndex
        return McqProgress(
            answeredCount = (progress.answeredCount + if (wasAnswered) 0 else 1).coerceAtLeast(0),
            correctCount = if (previousAnswer != null && !previousAnswerIsKnown) {
                // Legacy progress stored only a boolean, so its previous correctness is unknowable.
                // Preserve the aggregate rather than inventing a correction.
                progress.correctCount.coerceIn(0, progress.answeredCount)
            } else {
                (progress.correctCount - (if (previousWasCorrect) 1 else 0) +
                    (if (newIsCorrect) 1 else 0)).coerceIn(0, progress.answeredCount + if (wasAnswered) 0 else 1)
            }
        )
    }
}
