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
        assertTrue(result.coveragePercent >= 50)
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
    fun normalizesHamzaVariantsAndTatweel() {
        val result = EssayAnswerEvaluator.evaluate(
            "مسؤولية الطالب عن تهيئة البيئة",
            "مسئوليه الطالب عن تهيئة البيئة"
        )
        assertTrue(result.matchedTerms >= 3)
    }

    @Test
    fun blankAnswerReturnsZeroCoverage() {
        val result = EssayAnswerEvaluator.evaluate("الخلية وحدة البناء والوظيفة", "")
        assertEquals(0, result.coveragePercent)
        assertTrue(result.missingTerms.isNotEmpty())
    }
    @Test
    fun evaluatesRubricItemsAsTransparentChecklist() {
        val result = EssayAnswerEvaluator.evaluate(
            "ينفصل شريطا DNA ويعمل كل شريط قالبا لتكوين شريط مكمل",
            listOf("التضاعف شبه المحافظ"),
            listOf("انفصال الشريطين", "تكوين شريط مكمل", "تكون نسختين"),
            "ينفصل شريطا DNA ثم يتكون شريط مكمل"
        )
        assertEquals(2, result.matchedCriteria)
        assertEquals(3, result.totalCriteria)
        assertTrue(result.missingCriteria.contains("تكون نسختين"))
    }

    @Test
    fun lightArabicAffixesDoNotPreventTermMatching() {
        val result = EssayAnswerEvaluator.evaluate(
            "انتقال المعلومات الوراثية بين الخلايا",
            "وتنتقل المعلومات الوراثية للخلايا"
        )
        assertTrue(result.matchedTerms >= 2)
    }


    @Test
    fun keepsSingleLetterVariablesAndNumbersInMathematicalAnswers() {
        val result = EssayAnswerEvaluator.evaluate(
            "dy/dx = 2x + 3",
            "dy/dx = 2x + 3"
        )
        assertEquals(100, result.coveragePercent)
        assertTrue(result.totalTerms >= 4)
    }

    @Test
    fun normalizesSuperscriptPowersForFormulaReview() {
        val result = EssayAnswerEvaluator.evaluate(
            "x² + 3x + 2",
            "x2 + 3x + 2"
        )
        assertEquals(100, result.coveragePercent)
    }


    @Test
    fun givesActionableStructureFeedbackWithoutPretendingToGradeMeaning() {
        val result = EssayAnswerEvaluator.evaluate(
            "Explain the causes and effects of a scientific change.",
            listOf("cause and effect reasoning"),
            listOf("explain a cause", "explain an effect"),
            "Change happens."
        )
        assertEquals(2, result.answerWordCount)
        assertTrue(result.structureFeedback.any { it.contains("قصيرة") })
        assertTrue(result.structureFeedback.any { it.contains("سبب") || it.contains("النتيجة") })
    }

    @Test
    fun alternativeSolutionsAreComparedIndependently() {
        val result = EssayAnswerEvaluator.evaluate("حل أول يتضمن النتيجة الأساسية", listOf("طريقة ثانية مختلفة تمامًا"), listOf("النتيجة الأساسية"), "طريقة ثانية مختلفة تمامًا")
        assertEquals(1, result.bestReferenceIndex)
        assertEquals("استوفيت عناصر المراجعة المسجلة — راجع الحل المرجعي أيضًا", result.assessmentLabel)
    }

    @Test
    fun blankEssayGetsAStartWritingPrompt() {
        val result = EssayAnswerEvaluator.evaluate("model answer", emptyList(), emptyList(), "")
        assertTrue(result.structureFeedback.any { it.contains("ابدأ بكتابة") })
    }

}
