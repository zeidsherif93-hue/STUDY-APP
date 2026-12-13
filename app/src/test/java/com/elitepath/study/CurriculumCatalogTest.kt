package com.elitepath.study

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CurriculumCatalogTest {
    @Test fun sixthSecondaryTracksAndSubjects() {
        assertEquals(listOf("علمي علوم","علمي رياضة","أدبي"),CurriculumCatalog.tracks("التعليم العام","السادس الثانوي"))
        assertTrue(CurriculumCatalog.subjects("السادس الثانوي","التعليم العام","علمي علوم").contains("الأحياء"))
        assertTrue(CurriculumCatalog.subjects("السادس الثانوي","التعليم العام","علمي رياضة").contains("الرياضيات"))
        assertTrue(CurriculumCatalog.subjects("السادس الثانوي","التعليم العام","أدبي").contains("التاريخ"))
    }


    @Test fun onlySixthSecondaryGeneralAndAzharAreAvailable() {
        assertEquals(listOf("السادس الثانوي"), CurriculumCatalog.grades)
        assertEquals(listOf("التعليم العام","التعليم الأزهري"), CurriculumCatalog.systems)
        assertEquals(listOf("التعليم العام","التعليم الأزهري"), CurriculumCatalog.systemsForGrade("السادس الثانوي"))
        assertEquals(listOf("علمي","أدبي"), CurriculumCatalog.tracks("التعليم الأزهري","السادس الثانوي"))
    }

    @Test fun mapSeparatesCommonAndPathway() {
        val science=CurriculumCatalog.mapFor("السادس الثانوي","التعليم العام","علمي علوم")
        val math=CurriculumCatalog.mapFor("السادس الثانوي","التعليم العام","علمي رياضة")
        assertTrue(science.commonSubjects.contains("اللغة العربية"))
        assertTrue(science.pathwaySubjects.contains("الأحياء"))
        assertTrue(math.pathwaySubjects.contains("الرياضيات"))
        assertEquals(science.commonSubjects,math.commonSubjects)
    }

    @Test fun originalPracticeBankIsVisibleForGradeTwelveSubjects() {
        val cases=listOf(
            Triple("علمي علوم","الأحياء","الأحياء"),
            Triple("علمي علوم","الكيمياء","الكيمياء"),
            Triple("علمي رياضة","الفيزياء","الفيزياء"),
            Triple("علمي رياضة","الرياضيات","الرياضيات"),
            Triple("أدبي","التاريخ","التاريخ"),
            Triple("أدبي","الجغرافيا","الجغرافيا"),
            Triple("أدبي","الإحصاء","الإحصاء"),
            Triple("علمي علوم","عام","اللغة العربية"),
            Triple("علمي علوم","عام","اللغة الأجنبية الأولى")
        )
        cases.forEach { (track,_,subject) ->
            val questions=StarterQuestionBank.forSubject("السادس الثانوي","التعليم العام",track,subject)
            assertTrue("Expected visible original practice for $subject / $track",questions.isNotEmpty())
            assertTrue("Question IDs must be unique",questions.map{it.id}.distinct().size==questions.size)
            questions.filter{it.type==BankQuestionType.MCQ}.forEach {
                assertTrue(it.options.size>=2)
                assertTrue(it.correctIndex in it.options.indices)
            }
        }
    }

    @Test fun eachGradeTwelveSubjectHasSeventyMcqAndThirtyWrittenQuestions() {
        val cases=listOf(
            Triple("علمي علوم","الأحياء","الأحياء"),
            Triple("علمي علوم","الكيمياء","الكيمياء"),
            Triple("علمي علوم","الفيزياء","الفيزياء"),
            Triple("علمي رياضة","الرياضيات","الرياضيات"),
            Triple("أدبي","التاريخ","التاريخ"),
            Triple("أدبي","الجغرافيا","الجغرافيا"),
            Triple("أدبي","الإحصاء","الإحصاء"),
            Triple("علمي علوم","اللغة العربية","اللغة العربية"),
            Triple("علمي علوم","اللغة الأجنبية الأولى","اللغة الإنجليزية")
        )
        cases.forEach { (track,display,subject) ->
            val questions=StarterQuestionBank.forSubject("السادس الثانوي","التعليم العام",track,subject)
            assertEquals("$display MCQ count",70,questions.count{it.type==BankQuestionType.MCQ})
            assertEquals("$display written count",30,questions.count{it.type==BankQuestionType.ESSAY})
            assertEquals("$display unique question IDs",100,questions.map{it.id}.distinct().size)
            questions.filter{it.type==BankQuestionType.MCQ}.forEach {
                assertEquals("$display options must be distinct for ${it.id}",it.options.size,it.options.distinct().size)
                assertTrue("$display answer index valid for ${it.id}",it.correctIndex in it.options.indices)
                assertTrue("$display explanation missing for ${it.id}",it.explanation.isNotBlank())
            }
            questions.filter{it.type==BankQuestionType.ESSAY}.forEach {
                assertTrue("$display model answer missing for ${it.id}",it.modelAnswer.isNotBlank())
            }
        }
    }

    @Test fun gradeTwelveCurriculumOutlineCoversEveryGeneralTrackSubject() {
        val subjects=listOf("اللغة العربية","اللغة الأجنبية الأولى","الأحياء","الكيمياء","الفيزياء","الرياضيات","التاريخ","الجغرافيا","الإحصاء")
        subjects.forEach { subject ->
            assertFalse("Missing outline for $subject",CurriculumNavigation.sections("السادس الثانوي","التعليم العام",subject).isEmpty())
        }
    }

    @Test fun biologyIncludesEarthScienceWithinBiology() {
        val sections=CurriculumNavigation.sections("السادس الثانوي","التعليم العام","الأحياء")
        assertTrue(sections.any{it.title.contains("علوم الأرض")})
        assertFalse(CurriculumCatalog.subjects("السادس الثانوي","التعليم العام","علمي علوم").contains("الجيولوجيا"))
    }

    @Test fun arabicHasSeparateBranches() {
        assertEquals(listOf("النحو","القراءة","النصوص","القصة"),CurriculumNavigation.sections("السادس الثانوي","التعليم العام","اللغة العربية").map{it.title})
    }
}
