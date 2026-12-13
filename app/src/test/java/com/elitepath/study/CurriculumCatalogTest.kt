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

        assertTrue(science.map { it.id }.containsAll(listOf("ar1", "ar2")))
        assertEquals(70, science.size)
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
        val history = StarterQuestionBank.forSubject(
            "الثالث الثانوي", "التعليم العام", "أدبي", "الفلسفة والمنطق"
        )
        assertTrue(history.count { it.type == BankQuestionType.MCQ } < StarterQuestionBank.TARGET_MCQ)
        assertTrue(history.count { it.type == BankQuestionType.ESSAY } < StarterQuestionBank.TARGET_ESSAY)
    }

    @Test
    fun azharFirstSecondaryUsesTheCommonCourseList() {
        assertEquals(listOf("عام"), CurriculumCatalog.tracks("التعليم الأزهري", "الأول الثانوي"))
        val subjects = CurriculumCatalog.subjects("الأول الثانوي", "التعليم الأزهري", "عام")
        assertTrue(subjects.containsAll(listOf("التفسير", "التوحيد", "الحديث", "الصرف الميسر", "المنطق", "البلاغة", "النحو")))
        assertFalse(subjects.contains("الفيزياء"))
    }

    @Test
    fun azharSecondAndThirdSecondaryOfferScienceAndLiteraryTracks() {
        listOf("الثاني الثانوي", "الثالث الثانوي").forEach { grade ->
            assertEquals(listOf("علمي", "أدبي"), CurriculumCatalog.tracks("التعليم الأزهري", grade))
            assertTrue(CurriculumCatalog.subjects(grade, "التعليم الأزهري", "علمي").contains("الفيزياء"))
            assertTrue(CurriculumCatalog.subjects(grade, "التعليم الأزهري", "أدبي").contains("التاريخ"))
        }
    }

    @Test
    fun thirdSecondaryMathScienceTrackHasExactlyFiftyMcqAndTwentyEssays() {
        val questions = StarterQuestionBank.forSubject(
            "الثالث الثانوي", "التعليم العام", "علمي رياضة", "الرياضيات"
        )
        assertEquals(70, questions.size)
        assertEquals(50, questions.count { it.type == BankQuestionType.MCQ })
        assertEquals(20, questions.count { it.type == BankQuestionType.ESSAY })
        assertEquals(questions.size, questions.map { it.id }.toSet().size)
        questions.forEach { q ->
            assertTrue(q.sourceLabel.contains("أصلي") || q.sourceLabel.contains("إعداد التطبيق"))
            if (q.type == BankQuestionType.MCQ) {
                assertTrue(q.correctIndex in q.options.indices)
                assertFalse(q.explanation.isBlank())
            } else {
                assertFalse(q.modelAnswer.isBlank())
                assertTrue(q.rubric.isNotEmpty())
            }
        }
    }


    @Test
    fun curriculumMapSeparatesCommonPathwayAndNonExamSubjects() {
        val science = CurriculumCatalog.mapFor("الثالث الثانوي", "التعليم العام", "علمي علوم")
        val math = CurriculumCatalog.mapFor("الثالث الثانوي", "التعليم العام", "علمي رياضة")
        assertTrue(science.commonSubjects.contains("اللغة العربية"))
        assertTrue(science.commonSubjects.contains("اللغة الأجنبية الأولى"))
        assertTrue(science.pathwaySubjects.contains("الأحياء"))
        assertTrue(math.pathwaySubjects.contains("الرياضيات"))
        assertTrue(science.nonExamSubjects.any { it.contains("غير مضافة") })
        assertEquals(science.commonSubjects, math.commonSubjects)
    }

    @Test
    fun everyListedGradeSystemAndTrackHasAConsistentNonEmptyCourseMap() {
        CurriculumCatalog.grades.forEach { grade ->
            CurriculumCatalog.systemsForGrade(grade).forEach { system ->
                CurriculumCatalog.tracks(system, grade).forEach { track ->
                    val map = CurriculumCatalog.mapFor(grade, system, track)
                    assertTrue("$grade / $system / $track has no subjects", map.listedSubjects.isNotEmpty())
                    assertEquals(map.listedSubjects.size, map.listedSubjects.distinct().size)
                    assertTrue(map.commonSubjects.all { it in map.listedSubjects })
                    assertTrue(map.pathwaySubjects.all { it in map.listedSubjects })
                    assertTrue(map.nonExamSubjects.all { it in map.listedSubjects })
                    assertTrue(map.commonSubjects.intersect(map.pathwaySubjects.toSet()).isEmpty())
                    assertTrue(map.pathwaySubjects.intersect(map.nonExamSubjects.toSet()).isEmpty())
                }
            }
        }
    }


    @Test
    fun thirdSecondaryArabicHasFiftyMcqAndTwentyEssays() {
        val questions = StarterQuestionBank.forSubject(
            "الثالث الثانوي", "التعليم العام", "أدبي", "اللغة العربية"
        )
        assertEquals(70, questions.size)
        assertEquals(50, questions.count { it.type == BankQuestionType.MCQ })
        assertEquals(20, questions.count { it.type == BankQuestionType.ESSAY })
        assertEquals(questions.size, questions.map { it.id }.toSet().size)
        questions.forEach { q ->
            assertFalse(q.sourceLabel.isBlank())
            if (q.type == BankQuestionType.MCQ) {
                assertEquals(4, q.options.size)
                assertTrue(q.correctIndex in q.options.indices)
                assertFalse(q.explanation.isBlank())
            } else {
                assertFalse(q.modelAnswer.isBlank())
                assertTrue(q.rubric.isNotEmpty())
            }
        }
    }


    @Test
    fun thirdSecondaryEnglishHasFiftyMcqAndTwentyEssaysAcrossTracks() {
        val tracks = listOf("علمي علوم", "علمي رياضة", "أدبي")
        val banks = tracks.map { track ->
            StarterQuestionBank.forSubject("الثالث الثانوي", "التعليم العام", track, "اللغة الإنجليزية")
        }
        banks.forEach { questions ->
            assertEquals(70, questions.size)
            assertEquals(50, questions.count { it.type == BankQuestionType.MCQ })
            assertEquals(20, questions.count { it.type == BankQuestionType.ESSAY })
            assertEquals(questions.size, questions.map { it.id }.toSet().size)
            questions.forEach { q ->
                assertFalse(q.sourceLabel.isBlank())
                if (q.type == BankQuestionType.MCQ) {
                    assertEquals(4, q.options.size)
                    assertTrue(q.correctIndex in q.options.indices)
                    assertFalse(q.explanation.isBlank())
                } else {
                    assertFalse(q.modelAnswer.isBlank())
                    assertTrue(q.rubric.isNotEmpty())
                }
            }
        }
        assertEquals(banks.first().map { it.id }, banks[1].map { it.id })
        assertEquals(banks.first().map { it.id }, banks[2].map { it.id })
    }


    @Test
    fun technicalEducationMapsShowSpecializationSpecificSubjects() {
        val industrial = CurriculumCatalog.subjects("الثاني الثانوي", "التعليم الفني", "صناعي")
        val commercial = CurriculumCatalog.subjects("الثاني الثانوي", "التعليم الفني", "تجاري")
        val agricultural = CurriculumCatalog.subjects("الثاني الثانوي", "التعليم الفني", "زراعي")
        val hotel = CurriculumCatalog.subjects("الثاني الثانوي", "التعليم الفني", "فندقي")
        val applied = CurriculumCatalog.subjects("الثاني الثانوي", "التعليم الفني", "تكنولوجيا تطبيقية")
        assertTrue(industrial.contains("الرسم الفني"))
        assertTrue(commercial.contains("المحاسبة"))
        assertTrue(agricultural.contains("الإنتاج النباتي"))
        assertTrue(hotel.contains("الخدمات الفندقية"))
        assertTrue(applied.contains("البرمجة والتكنولوجيا"))
        assertTrue(industrial.containsAll(listOf("اللغة العربية", "اللغة الأجنبية", "الرياضيات")))
    }


    @Test
    fun thirdSecondaryChemistryHasFiftyMcqAndTwentyEssaysForBothScienceTracks() {
        listOf("علمي علوم", "علمي رياضة").forEach { track ->
            val questions = StarterQuestionBank.forSubject(
                "الثالث الثانوي", "التعليم العام", track, "الكيمياء"
            )
            assertEquals(70, questions.size)
            assertEquals(50, questions.count { it.type == BankQuestionType.MCQ })
            assertEquals(20, questions.count { it.type == BankQuestionType.ESSAY })
            assertEquals(questions.size, questions.map { it.id }.toSet().size)
            questions.forEach { q ->
                if (q.type == BankQuestionType.MCQ) {
                    assertEquals(4, q.options.size)
                    assertTrue(q.correctIndex in q.options.indices)
                    assertFalse(q.explanation.isBlank())
                } else {
                    assertFalse(q.modelAnswer.isBlank())
                    assertTrue(q.rubric.isNotEmpty())
                }
            }
        }
    }


    @Test
    fun thirdSecondaryPhysicsHasFiftyMcqAndTwentyEssaysForBothScienceTracks() {
        listOf("علمي علوم", "علمي رياضة").forEach { track ->
            val questions = StarterQuestionBank.forSubject(
                "الثالث الثانوي", "التعليم العام", track, "الفيزياء"
            )
            assertEquals(70, questions.size)
            assertEquals(50, questions.count { it.type == BankQuestionType.MCQ })
            assertEquals(20, questions.count { it.type == BankQuestionType.ESSAY })
            assertEquals(questions.size, questions.map { it.id }.toSet().size)
            questions.forEach { q ->
                if (q.type == BankQuestionType.MCQ) {
                    assertEquals(4, q.options.size)
                    assertTrue(q.correctIndex in q.options.indices)
                    assertFalse(q.explanation.isBlank())
                } else {
                    assertFalse(q.modelAnswer.isBlank())
                    assertTrue(q.rubric.isNotEmpty())
                }
            }
        }
    }


    @Test
    fun thirdSecondaryBiologyHasFiftyMcqAndTwentyEssaysForScienceTrack() {
        val questions = StarterQuestionBank.forSubject(
            "الثالث الثانوي", "التعليم العام", "علمي علوم", "الأحياء"
        )
        assertEquals(70, questions.size)
        assertEquals(50, questions.count { it.type == BankQuestionType.MCQ })
        assertEquals(20, questions.count { it.type == BankQuestionType.ESSAY })
        assertEquals(questions.size, questions.map { it.id }.toSet().size)
        questions.forEach { q ->
            if (q.type == BankQuestionType.MCQ) {
                assertEquals(4, q.options.size)
                assertTrue(q.correctIndex in q.options.indices)
                assertFalse(q.explanation.isBlank())
            } else {
                assertFalse(q.modelAnswer.isBlank())
                assertTrue(q.rubric.isNotEmpty())
            }
        }
    }


    @Test
    fun thirdSecondaryLiteraryHistoryHasFiftyMcqAndTwentyEssays() {
        val questions = StarterQuestionBank.forSubject(
            "الثالث الثانوي", "التعليم العام", "أدبي", "التاريخ"
        )
        assertEquals(70, questions.size)
        assertEquals(50, questions.count { it.type == BankQuestionType.MCQ })
        assertEquals(20, questions.count { it.type == BankQuestionType.ESSAY })
        assertEquals(questions.size, questions.map { it.id }.toSet().size)
        questions.forEach { q ->
            if (q.type == BankQuestionType.MCQ) {
                assertEquals(4, q.options.size)
                assertTrue(q.correctIndex in q.options.indices)
                assertFalse(q.explanation.isBlank())
            } else {
                assertFalse(q.modelAnswer.isBlank())
                assertTrue(q.rubric.isNotEmpty())
            }
        }
    }


    @Test
    fun thirdSecondaryLiteraryGeographyHasFiftyMcqAndTwentyEssays() {
        val questions = StarterQuestionBank.forSubject(
            "الثالث الثانوي", "التعليم العام", "أدبي", "الجغرافيا"
        )
        assertEquals(70, questions.size)
        assertEquals(50, questions.count { it.type == BankQuestionType.MCQ })
        assertEquals(20, questions.count { it.type == BankQuestionType.ESSAY })
        assertEquals(questions.size, questions.map { it.id }.toSet().size)
        questions.forEach { q ->
            if (q.type == BankQuestionType.MCQ) {
                assertEquals(4, q.options.size)
                assertTrue(q.correctIndex in q.options.indices)
                assertFalse(q.explanation.isBlank())
            } else {
                assertFalse(q.modelAnswer.isBlank())
                assertTrue(q.rubric.isNotEmpty())
            }
        }
    }


    @Test
    fun thirdSecondaryLiteraryStatisticsHasFiftyMcqAndTwentyEssays() {
        val questions = StarterQuestionBank.forSubject(
            "الثالث الثانوي", "التعليم العام", "أدبي", "الإحصاء"
        )
        assertEquals(70, questions.size)
        assertEquals(50, questions.count { it.type == BankQuestionType.MCQ })
        assertEquals(20, questions.count { it.type == BankQuestionType.ESSAY })
        assertEquals(questions.size, questions.map { it.id }.toSet().size)
        questions.forEach { q ->
            if (q.type == BankQuestionType.MCQ) {
                assertEquals(4, q.options.size)
                assertTrue(q.correctIndex in q.options.indices)
                assertFalse(q.explanation.isBlank())
            } else {
                assertFalse(q.modelAnswer.isBlank())
                assertTrue(q.rubric.isNotEmpty())
            }
        }
    }


    @Test
    fun firstForeignLanguageCatalogLabelResolvesTheEnglishQuestionBank() {
        val byCatalogName = StarterQuestionBank.forSubject(
            "الثالث الثانوي", "التعليم العام", "علمي علوم", "اللغة الأجنبية الأولى"
        )
        val byBankName = StarterQuestionBank.forSubject(
            "الثالث الثانوي", "التعليم العام", "علمي علوم", "اللغة الإنجليزية"
        )
        assertEquals(70, byCatalogName.size)
        assertEquals(byBankName.map { it.id }, byCatalogName.map { it.id })
    }

    @Test
    fun allCountedThirdSecondaryGeneralSubjectsHaveTheirTargetBank() {
        val required = mapOf(
            "علمي علوم" to listOf("اللغة العربية", "اللغة الأجنبية الأولى", "الأحياء", "الكيمياء", "الفيزياء"),
            "علمي رياضة" to listOf("اللغة العربية", "اللغة الأجنبية الأولى", "الرياضيات", "الكيمياء", "الفيزياء"),
            "أدبي" to listOf("اللغة العربية", "اللغة الأجنبية الأولى", "التاريخ", "الجغرافيا", "الإحصاء")
        )
        required.forEach { (track, subjects) ->
            subjects.forEach { subject ->
                val bank = StarterQuestionBank.forSubject("الثالث الثانوي", "التعليم العام", track, subject)
                assertEquals("$track / $subject", 70, bank.size)
                assertEquals(50, bank.count { it.type == BankQuestionType.MCQ })
                assertEquals(20, bank.count { it.type == BankQuestionType.ESSAY })
            }
        }
    }

}
