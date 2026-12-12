package com.elitepath.study

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CurriculumCatalogTest {
    @Test
    fun thirdSecondaryGeneralHasDistinctTracks() {
        val tracks = CurriculumCatalog.tracks("التعليم العام", "الثالث الثانوي")
        assertEquals(listOf("علمي علوم", "علمي رياضة", "أدبي"), tracks)
    }

    @Test
    fun commonArabicBankIsSharedAcrossScienceAndLiteraryTracks() {
        val science = StarterQuestionBank.forSubject(
            "الثالث الثانوي", "التعليم العام", "علمي علوم", "اللغة العربية"
        )
        val math = StarterQuestionBank.forSubject(
            "الثالث الثانوي", "التعليم العام", "علمي رياضة", "اللغة العربية"
        )
        val literary = StarterQuestionBank.forSubject(
            "الثالث الثانوي", "التعليم العام", "أدبي", "اللغة العربية"
        )

        assertEquals(listOf("ar1", "ar2"), science.map { it.id })
        assertEquals(science.map { it.id }, math.map { it.id })
        assertEquals(science.map { it.id }, literary.map { it.id })
    }

    @Test
    fun everyStarterQuestionHasAUsableAnswerKeyOrEssayRubric() {
        val questions = listOf(
            "علمي علوم", "علمي رياضة", "أدبي", "عام"
        ).flatMap { track ->
            listOf("الأحياء", "الرياضيات", "الفيزياء", "الكيمياء", "اللغة العربية", "اللغة الإنجليزية")
                .flatMap { subject ->
                    StarterQuestionBank.forSubject("الثالث الثانوي", "التعليم العام", track, subject)
                }
        }.distinctBy { it.id }

        assertTrue(questions.isNotEmpty())
        assertEquals(questions.size, questions.map { it.id }.toSet().size)
        questions.forEach { question ->
            when (question.type) {
                BankQuestionType.MCQ -> {
                    assertTrue(question.options.size >= 2)
                    assertTrue(question.correctIndex in question.options.indices)
                    assertFalse(question.explanation.isBlank())
                }
                BankQuestionType.ESSAY -> {
                    assertFalse(question.modelAnswer.isBlank())
                    assertTrue(question.rubric.isNotEmpty())
                }
            }
            assertFalse(question.sourceLabel.isBlank())
        }
    }

    @Test
    fun targetCountsAreGoalsNotClaimsAboutCurrentCoverage() {
        assertEquals(50, StarterQuestionBank.TARGET_MCQ)
        assertEquals(20, StarterQuestionBank.TARGET_ESSAY)
        val arabic = StarterQuestionBank.forSubject(
            "الثالث الثانوي", "التعليم العام", "علمي علوم", "اللغة العربية"
        )
        assertTrue(arabic.count { it.type == BankQuestionType.MCQ } < StarterQuestionBank.TARGET_MCQ)
        assertTrue(arabic.count { it.type == BankQuestionType.ESSAY } < StarterQuestionBank.TARGET_ESSAY)
    }
}
