package com.elitepath.study
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
class CurriculumCatalogTest{
 @Test fun thirdSecondaryTracksAndSubjects(){
  assertEquals(listOf("علمي علوم","علمي رياضة","أدبي"),CurriculumCatalog.tracks("التعليم العام","الثالث الثانوي"))
  assertTrue(CurriculumCatalog.subjects("الثالث الثانوي","التعليم العام","علمي علوم").contains("الأحياء"))
  assertTrue(CurriculumCatalog.subjects("الثالث الثانوي","التعليم العام","علمي رياضة").contains("الرياضيات"))
  assertTrue(CurriculumCatalog.subjects("الثالث الثانوي","التعليم العام","أدبي").contains("التاريخ"))
 }
 @Test fun mapSeparatesCommonAndPathway(){
  val s=CurriculumCatalog.mapFor("الثالث الثانوي","التعليم العام","علمي علوم")
  val m=CurriculumCatalog.mapFor("الثالث الثانوي","التعليم العام","علمي رياضة")
  assertTrue(s.commonSubjects.contains("اللغة العربية"));assertTrue(s.pathwaySubjects.contains("الأحياء"));assertTrue(m.pathwaySubjects.contains("الرياضيات"));assertEquals(s.commonSubjects,m.commonSubjects)
 }
 @Test fun noUnverifiedAuthoredQuestionsAreExposed(){
  listOf("علمي علوم" to listOf("اللغة العربية","اللغة الأجنبية الأولى","الأحياء","الكيمياء","الفيزياء"),"علمي رياضة" to listOf("اللغة العربية","اللغة الأجنبية الأولى","الرياضيات","الكيمياء","الفيزياء"),"أدبي" to listOf("اللغة العربية","اللغة الأجنبية الأولى","التاريخ","الجغرافيا","الإحصاء")).forEach{(track,subs)->subs.forEach{s->assertTrue(StarterQuestionBank.forSubject("الثالث الثانوي","التعليم العام",track,s).isEmpty())}}
 }
 @Test fun verifiedSubjectsHaveNestedOutlines(){
  listOf("الأحياء","الفيزياء","الكيمياء").forEach{assertTrue(CurriculumNavigation.sections("الثالث الثانوي","التعليم العام",it).isNotEmpty())}
 }
 @Test fun arabicHasSeparateBranches(){
  assertEquals(listOf("النحو","القراءة","النصوص","القصة"),CurriculumNavigation.sections("الثالث الثانوي","التعليم العام","اللغة العربية").map{it.title})
 }
}