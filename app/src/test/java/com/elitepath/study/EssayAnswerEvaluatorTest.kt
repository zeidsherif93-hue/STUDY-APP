package com.elitepath.study

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EssayAnswerEvaluatorTest {
    @Test
    fun matchesArabicTermsIgnoringDiacriticsAndAlifVariants() {
        val result = EssayAnswerEvaluator.evaluate(
            "تُعَدّ الخلية وحدة البناء والوظيفة في الكائن الحي.",
            "الخلية هي وحدة البناء والوظيفة"
        )
        assertTrue(result.coveragePercent >= 75)
        assertTrue(result.matchedTerms >= 3)
    }

    @Test
    fun reportsMissingReferenceTermsWithoutClaimingSemanticGrading() {
        val result = EssayAnswerEvaluator.evaluate(
            "الطاقة تنتقل بين الكائنات عبر السلاسل الغذائية",
            "الطاقة تنتقل"
        )
        assertTrue(result.missingTerms.isNotEmpty())
        assertTrue(result.coveragePercent < 100)
    }

    @Test
    fun blankAnswerReturnsZeroCoverage() {
        val result = EssayAnswerEvaluator.evaluate("الخلية وحدة البناء والوظيفة", "")
        assertEquals(0, result.coveragePercent)
        assertTrue(result.missingTerms.isNotEmpty())
    }
}
