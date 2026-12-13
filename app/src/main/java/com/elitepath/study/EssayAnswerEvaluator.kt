package com.elitepath.study
data class EssayMatchResult(
 val matchedTerms:Int,val totalTerms:Int,val coveragePercent:Int,val missingTerms:List<String>,
 val matchedCriteria:Int=0,val totalCriteria:Int=0,val missingCriteria:List<String> = emptyList(),
 val answerWordCount:Int=0,val structureFeedback:List<String> = emptyList(),
 val bestReferenceIndex:Int=0,val assessmentLabel:String="تحتاج مراجعة"
)
/** Offline checklist only. Each accepted solution is compared independently. */
object EssayAnswerEvaluator {
 private val stopWords=setOf("الذي","التي","الذين","هذا","هذه","ذلك","تلك","هناك","من","الى","على","عن","في","ان","كان","كانت","يكون","تكون","هو","هي","هم","هن","مع","ما","كما","قد","كل","بعد","قبل","بين","عند","حيث","حتى","ثم","او","وهو","وهي","the","this","that","with","from","have","has","were","was","are","and","for","a","i")
 fun normalizeWords(text:String):List<String>{
  val n=text.lowercase().replace(Regex("[\\u064B-\\u065F\\u0670]"),"").replace('أ','ا').replace('إ','ا').replace('آ','ا').replace('ى','ي').replace('ؤ','و').replace('ئ','ي').replace('ة','ه').replace("ـ","").replace('²','2').replace('³','3').replace('⁴','4').replace('⁵','5').replace('⁶','6').replace('⁷','7').replace('⁸','8').replace('⁹','9').replace('⁰','0')
  return Regex("[\\p{L}\\p{N}]+").findAll(n).map{stem(it.value)}.filter{it !in stopWords&&(it.length>=2||it.matches(Regex("[a-z]"))||it.all(Char::isDigit))}.toList()
 }
 private fun stem(word:String):String{
  var v=word
  listOf("وال","بال","كال","فال","لل","ال","و","ف","ب","ك","ل").firstOrNull{v.startsWith(it)&&v.length-it.length>=3}?.let{v=v.removePrefix(it)}
  listOf("يات","ات","ون","ين","ان","ها","هم","كم","ه","ة").firstOrNull{v.endsWith(it)&&v.length-it.length>=3}?.let{v=v.removeSuffix(it)}
  return v
 }
 fun evaluate(reference:String,answer:String)=evaluate(reference,emptyList(),emptyList(),answer)
 fun evaluate(modelAnswer:String,acceptedMethods:List<String>,rubric:List<String>,answer:String):EssayMatchResult{
  val refs=(listOf(modelAnswer)+acceptedMethods).filter{it.isNotBlank()}.distinct()
  val words=normalizeWords(answer);val answerSet=words.toSet()
  val comparisons=refs.map{r->val t=normalizeWords(r).distinct();val miss=t.filterNot{it in answerSet};Triple(t,miss,if(t.isEmpty()||answer.isBlank())0 else (t.size-miss.size)*100/t.size)}
  val idx=comparisons.indices.maxByOrNull{comparisons[it].third}?:0
  val best=comparisons.getOrNull(idx);val terms=best?.first.orEmpty();val missing=best?.second.orEmpty()
  val lower=answer.lowercase()
  val feedback=buildList{
   if(answer.isBlank())add("ابدأ بكتابة إجابتك قبل المراجعة.")
   else{
    if(words.size<20)add("الإجابة قصيرة؛ راجع ما إذا كانت تغطي كل أجزاء المطلوب.")
    if(listOf("لأن","لذلك","بسبب","نتيجة","because","therefore","since").none{lower.contains(it)})add("إذا كان السؤال يطلب تفسيرًا، أضف رابطًا يوضح السبب أو النتيجة.")
    if(rubric.isNotEmpty()&&listOf("مثل","مثال","دليل","تشير","for example","evidence").none{lower.contains(it)})add("إذا كان المطلوب مناقشة أو تعليلًا، أضف مثالًا أو دليلًا مناسبًا.")
   }
  }
  val checks=rubric.map{r->val t=normalizeWords(r).distinct();t.isNotEmpty()&&t.count{it in answerSet}*2>=t.size}
  val missingCriteria=rubric.filterIndexed{i,_->!checks[i]}
  val label=when{answer.isBlank()->"لم تُكتب إجابة بعد";rubric.isEmpty()->"لا توجد عناصر تقييم موثقة كافية للحكم";missingCriteria.isEmpty()->"استوفيت عناصر المراجعة المسجلة — راجع الحل المرجعي أيضًا";else->"توجد عناصر تحتاج إلى استكمال أو مراجعة"}
  return EssayMatchResult(terms.size-missing.size,terms.size,best?.third?.coerceIn(0,100)?:0,if(answer.isBlank())terms.take(12)else missing.take(12),checks.count{it},rubric.size,missingCriteria.take(8),words.size,feedback,idx,label)
 }
}