package com.elitepath.study

data class EssayMatchResult(
    val matchedTerms: Int,
    val totalTerms: Int,
    val coveragePercent: Int,
    val missingTerms: List<String>,
    val matchedCriteria: Int = 0,
    val totalCriteria: Int = 0,
    val missingCriteria: List<String> = emptyList()
)

/**
 * Offline checklist only. It does not understand meaning and must never be shown as an
 * official mark. Rubric items are treated as review prompts, not as a semantic judgement.
 */
object EssayAnswerEvaluator {
    private val stopWords = setOf(
        "الذي", "التي", "الذين", "هذا", "هذه", "ذلك", "تلك", "هناك", "من", "الى", "على", "عن",
        "في", "ان", "كان", "كانت", "يكون", "تكون", "هو", "هي", "هم", "هن", "مع", "ما",
        "كما", "قد", "كل", "بعد", "قبل", "بين", "عند", "حيث", "حتى", "ثم", "او", "وهو", "وهي",
        "the", "this", "that", "with", "from", "have", "has", "were", "was", "are", "and", "for", "a", "i"
    )

    fun normalizeWords(text: String): List<String> {
        val normalized = text.lowercase()
            .replace(Regex("[\\u064B-\\u065F\\u0670]"), "")
            .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا')
            .replace('ى', 'ي').replace('ؤ', 'و').replace('ئ', 'ي')
            .replace('ة', 'ه').replace("ـ", "")
            .replace('²', '2').replace('³', '3').replace('⁴', '4')
            .replace('⁵', '5').replace('⁶', '6').replace('⁷', '7')
            .replace('⁸', '8').replace('⁹', '9').replace('⁰', '0')
        return Regex("[\\p{L}\\p{N}]+")
            .findAll(normalized)
            .map { it.value }
            .map(::lightStem)
            .filter { token ->
                token !in stopWords && (token.length >= 2 || token.matches(Regex("[a-z]")) || token.all(Char::isDigit))
            }
            .toList()
    }

    private fun lightStem(word: String): String {
        var value = word
        listOf("وال", "بال", "كال", "فال", "لل", "ال", "و", "ف", "ب", "ك", "ل").firstOrNull {
            value.startsWith(it) && value.length - it.length >= 3
        }?.let { value = value.removePrefix(it) }
        listOf("يات", "ات", "ون", "ين", "ان", "ها", "هم", "كم", "ه", "ة").firstOrNull {
            value.endsWith(it) && value.length - it.length >= 3
        }?.let { value = value.removeSuffix(it) }
        return value
    }

    fun evaluate(reference: String, answer: String): EssayMatchResult =
        evaluate(reference, emptyList(), emptyList(), answer)

    fun evaluate(
        modelAnswer: String,
        acceptedMethods: List<String>,
        rubric: List<String>,
        answer: String
    ): EssayMatchResult {
        val keyTerms = normalizeWords((listOf(modelAnswer) + acceptedMethods).joinToString(" ")).distinct()
        val answerTerms = normalizeWords(answer).toSet()
        val missing = keyTerms.filterNot { it in answerTerms }
        val matched = keyTerms.size - missing.size

        // A criterion is flagged as "covered" only when at least half of its meaningful
        // terms appear. This is a transparent checklist heuristic, not semantic assessment.
        val criterionResults = rubric.map { criterion ->
            val terms = normalizeWords(criterion).distinct()
            terms.isNotEmpty() && terms.count { it in answerTerms } * 2 >= terms.size
        }
        val missingCriteria = rubric.filterIndexed { index, _ -> !criterionResults[index] }
        return EssayMatchResult(
            matchedTerms = matched,
            totalTerms = keyTerms.size,
            coveragePercent = if (keyTerms.isEmpty() || answer.isBlank()) 0
                else (matched * 100 / keyTerms.size).coerceIn(0, 100),
            missingTerms = if (answer.isBlank()) keyTerms.take(12) else missing.take(12),
            matchedCriteria = criterionResults.count { it },
            totalCriteria = rubric.size,
            missingCriteria = missingCriteria.take(8)
        )
    }
}
