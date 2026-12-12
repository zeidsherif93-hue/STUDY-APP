package com.elitepath.study

data class EssayMatchResult(
    val matchedTerms: Int,
    val totalTerms: Int,
    val coveragePercent: Int,
    val missingTerms: List<String>
)

object EssayAnswerEvaluator {
    private val stopWords = setOf(
        "الذي", "التي", "الذين", "هذا", "هذه", "ذلك", "تلك", "هناك", "من", "إلى", "على", "عن",
        "في", "أن", "إن", "كان", "كانت", "يكون", "تكون", "هو", "هي", "هم", "هن", "مع", "ما",
        "كما", "قد", "كل", "بعد", "قبل", "بين", "عند", "حيث", "حتى", "ثم", "أو", "وهو", "وهي",
        "هذا", "هذه", "وذلك", "وهي", "وهو", "the", "this", "that", "with", "from", "have",
        "has", "were", "was", "are", "and", "for"
    )

    fun normalizeWords(text: String): List<String> {
        val normalized = text.lowercase()
            .replace(Regex("[\\u064B-\\u065F\\u0670]"), "")
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ى', 'ي')
            .replace('ؤ', 'و')
            .replace('ئ', 'ي')
            .replace("ـ", "")
        return Regex("[\\p{L}\\p{N}]{3,}")
            .findAll(normalized)
            .map { it.value }
            .filter { it !in stopWords }
            .toList()
    }

    fun evaluate(reference: String, answer: String): EssayMatchResult {
        val keyTerms = normalizeWords(reference).distinct()
        val answerTerms = normalizeWords(answer).toSet()
        if (keyTerms.isEmpty() || answer.isBlank()) {
            return EssayMatchResult(0, keyTerms.size, 0, keyTerms)
        }
        val missing = keyTerms.filterNot { it in answerTerms }
        val matched = keyTerms.size - missing.size
        return EssayMatchResult(
            matchedTerms = matched,
            totalTerms = keyTerms.size,
            coveragePercent = (matched * 100 / keyTerms.size).coerceIn(0, 100),
            missingTerms = missing.take(12)
        )
    }
}
