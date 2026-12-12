package com.elitepath.study

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PdfStudyEngineTest {
    @Test
    fun splitIntoLessonsSeparatesParagraphsAndDropsShortFragments() {
        val source = "هذه فقرة تعليمية طويلة تحتوي على معلومات مفيدة للطالب وتشرح فكرة الدرس بصورة واضحة ومتكاملة.\n\nقصير"
        val lessons = PdfStudyEngine.splitIntoLessons(source)
        assertEquals(1, lessons.size)
        assertTrue(lessons.first().contains("فقرة تعليمية"))
    }

    @Test
    fun generatedQuestionsHaveValidAnswerAndDistinctOptions() {
        val source = listOf(
            "الخلية وحدة البناء والوظيفة في الكائنات الحية وتقوم بالعمليات الحيوية المختلفة داخل الجسم.",
            "تنتقل الطاقة في النظام البيئي بين الكائنات الحية عبر السلاسل الغذائية المعروفة.",
            "تساعد أجهزة الجسم المختلفة على تنظيم الوظائف الحيوية والمحافظة على الاتزان الداخلي."
        ).joinToString(" ")
        val questions = PdfStudyEngine.makePracticeQuestions(source, 10, 4)
        assertFalse(questions.isEmpty())
        questions.forEach { question ->
            assertEquals(4, question.options.size)
            assertEquals(4, question.options.distinct().size)
            assertTrue(question.correctIndex in question.options.indices)
            assertTrue(question.prompt.contains("ــــــــــــ"))
        }
    }

    @Test
    fun difficultyChangesNumberOfChoices() {
        val source = listOf(
            "الخلية وحدة البناء والوظيفة في الكائنات الحية وتقوم بالعمليات الحيوية المختلفة داخل الجسم.",
            "تنتقل الطاقة في النظام البيئي بين الكائنات الحية عبر السلاسل الغذائية المعروفة.",
            "تساعد أجهزة الجسم المختلفة على تنظيم الوظائف الحيوية والمحافظة على الاتزان الداخلي."
        ).joinToString(" ")
        val easy = PdfStudyEngine.makePracticeQuestions(source, 10, 3)
        val hard = PdfStudyEngine.makePracticeQuestions(source, 10, 5)
        assertTrue(easy.isNotEmpty())
        assertTrue(hard.isNotEmpty())
        assertEquals(3, easy.first().options.size)
        assertEquals(5, hard.first().options.size)
    }

    @Test
    fun questionGeneratorHonorsTwoOptionMinimumAndZeroLimit() {
        val source = listOf(
            "الخلية وحدة البناء والوظيفة في الكائنات الحية وتقوم بالعمليات الحيوية المختلفة داخل الجسم.",
            "تنتقل الطاقة في النظام البيئي بين الكائنات الحية عبر السلاسل الغذائية المعروفة.",
            "تساعد أجهزة الجسم المختلفة على تنظيم الوظائف الحيوية والمحافظة على الاتزان الداخلي."
        ).joinToString(" ")
        val twoOptions = PdfStudyEngine.makePracticeQuestions(source, 10, 2)
        assertTrue(twoOptions.isNotEmpty())
        assertEquals(2, twoOptions.first().options.size)
        assertTrue(PdfStudyEngine.makePracticeQuestions(source, 0, 4).isEmpty())
    }

    @Test
    fun splitIntoLessonsFallsBackToSentenceGroupsWhenPdfHasNoBlankLines() {
        val source = (1..14).joinToString(" ") {
            "تشرح هذه الجملة مفهومًا دراسيًا مهمًا وتوضح علاقته ببقية عناصر الدرس رقم $it."
        }
        val lessons = PdfStudyEngine.splitIntoLessons(source)
        assertTrue(lessons.size >= 2)
        assertTrue(lessons.all { it.length >= 80 })
        assertEquals(source.length, lessons.joinToString(" ").length)
    }

    @Test
    fun splitIntoLessonsReturnsEmptyForVeryShortText() {
        assertTrue(PdfStudyEngine.splitIntoLessons("نص قصير").isEmpty())
    }

    @Test
    fun normalizeExtractedTextJoinsWrappedLinesAndKeepsParagraphs() {
        val source = "First line-\ncontinues\nnext paragraph\n\nSecond   paragraph\r\nend"
        assertEquals(
            "First linecontinues next paragraph\n\nSecond paragraph end",
            PdfStudyEngine.normalizeExtractedText(source)
        )
    }

    @Test
    fun normalizeExtractedTextCollapsesExcessBlankLines() {
        val source = "Alpha\n\n\n\nBeta"
        assertEquals("Alpha\n\nBeta", PdfStudyEngine.normalizeExtractedText(source))
    }
}
