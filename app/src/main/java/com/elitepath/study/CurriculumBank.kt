package com.elitepath.study

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class BankQuestionType { MCQ, ESSAY }
data class BankQuestion(
    val id: String, val grade: String, val system: String, val track: String, val subject: String,
    val type: BankQuestionType, val prompt: String, val options: List<String> = emptyList(),
    val correctIndex: Int = -1, val explanation: String = "", val modelAnswer: String = "",
    val acceptedMethods: List<String> = emptyList(), val rubric: List<String> = emptyList(),
    val sourceLabel: String, val sourceYear: String
)

object CurriculumCatalog {
    // The catalog separates school year from pathway so common subjects are never duplicated per stream.
    val grades = listOf("الأول الابتدائي","الثاني الابتدائي","الثالث الابتدائي","الرابع الابتدائي","الخامس الابتدائي","السادس الابتدائي","الأول الإعدادي","الثاني الإعدادي","الثالث الإعدادي","الأول الثانوي","الثاني الثانوي","الثالث الثانوي")
    val systems = listOf("التعليم العام","البكالوريا المصرية","التعليم الأزهري","التعليم الفني")

    private val secondaryGrades = listOf("الأول الثانوي","الثاني الثانوي","الثالث الثانوي")
    fun systemsForGrade(grade: String): List<String> =
        if (grade in secondaryGrades) systems
        else listOf("التعليم العام", "التعليم الأزهري")

    private val baccalaureatePaths = listOf("الطب وعلوم الحياة","الهندسة وعلوم الحاسب","الأعمال","الآداب والفنون")

    fun tracks(system: String, grade: String): List<String> = when {
        system == "البكالوريا المصرية" && grade == "الثاني الثانوي" -> listOf(
            "الطب وعلوم الحياة", "الهندسة وعلوم الحاسب", "الأعمال", "الآداب والفنون"
        )
        system == "البكالوريا المصرية" && grade == "الثالث الثانوي" -> baccalaureatePaths
        system == "التعليم الفني" && grade in secondaryGrades -> listOf("صناعي","تجاري","زراعي","فندقي","تكنولوجيا تطبيقية")
        system == "التعليم الأزهري" && grade in listOf("الثاني الثانوي","الثالث الثانوي") -> listOf("علمي","أدبي")
        system == "التعليم العام" && grade == "الثاني الثانوي" -> listOf("علمي","أدبي")
        system == "التعليم العام" && grade == "الثالث الثانوي" -> listOf("علمي علوم","علمي رياضة","أدبي")
        else -> listOf("عام")
    }

    fun subjects(grade: String, system: String, track: String): List<String> {
        if (system == "البكالوريا المصرية" && grade == "الثالث الثانوي") return when(track) {
            "الطب وعلوم الحياة" -> listOf("الأحياء المتقدم","الكيمياء المتقدم","التربية الدينية","التربية الرياضية")
            "الهندسة وعلوم الحاسب" -> listOf("الرياضيات المتقدم","الفيزياء المتقدم","التربية الدينية","التربية الرياضية")
            "الأعمال" -> listOf("الاقتصاد المتقدم","الرياضيات","التربية الدينية","التربية الرياضية")
            else -> listOf("الجغرافيا المتقدم","الإحصاء","التربية الدينية","التربية الرياضية")
        }
        if (system == "البكالوريا المصرية" && grade == "الثاني الثانوي") {
            val pathwayElectives = when (track) {
                "الطب وعلوم الحياة" -> listOf("الرياضيات", "الفيزياء")
                "الهندسة وعلوم الحاسب" -> listOf("الكيمياء", "البرمجة والذكاء الاصطناعي")
                "الأعمال" -> listOf("المحاسبة", "إدارة الأعمال")
                "الآداب والفنون" -> listOf("علم النفس", "اللغة الأجنبية الثانية")
                else -> emptyList()
            }
            // The pathway has two official elective alternatives; the student picks the one
            // they actually study from the subject list below.
            return listOf("اللغة العربية","اللغة الأجنبية الأولى","التاريخ المصري") +
                pathwayElectives +
                listOf("الثقافة المالية (غير مضافة للمجموع)","التربية الرياضية (نشاط)")
        }
        if (system == "التعليم العام" && grade == "الثالث الثانوي") return when(track) {
            "علمي علوم" -> listOf("اللغة العربية","اللغة الأجنبية الأولى","الأحياء","الكيمياء","الفيزياء","اللغة الأجنبية الثانية (غير مضافة)","التربية الدينية (غير مضافة)","التربية الوطنية (غير مضافة)")
            "علمي رياضة" -> listOf("اللغة العربية","اللغة الأجنبية الأولى","الرياضيات","الكيمياء","الفيزياء","اللغة الأجنبية الثانية (غير مضافة)","التربية الدينية (غير مضافة)","التربية الوطنية (غير مضافة)")
            "أدبي" -> listOf("اللغة العربية","اللغة الأجنبية الأولى","التاريخ","الجغرافيا","الإحصاء","اللغة الأجنبية الثانية (غير مضافة)","التربية الدينية (غير مضافة)","التربية الوطنية (غير مضافة)")
            else -> emptyList()
        }
        if (system == "التعليم العام" && grade == "الثاني الثانوي") return when(track) {
            "علمي" -> listOf("اللغة العربية","اللغة الأجنبية الأولى","التاريخ","الرياضيات","الأحياء","الكيمياء","الفيزياء","اللغة الأجنبية الثانية","التربية الدينية")
            "أدبي" -> listOf("اللغة العربية","اللغة الأجنبية الأولى","التاريخ","الجغرافيا","الرياضيات","علم النفس والاجتماع","اللغة الأجنبية الثانية","التربية الدينية")
            else -> emptyList()
        }
        if (system == "التعليم العام" && grade == "الأول الثانوي") return listOf(
            "اللغة العربية","اللغة الأجنبية الأولى","الرياضيات","العلوم المتكاملة","التاريخ المصري","الفلسفة والمنطق",
            "التربية الدينية (غير مضافة)","اللغة الأجنبية الثانية (غير مضافة)","البرمجة والذكاء الاصطناعي (غير مضافة)"
        )
        if (system == "التعليم الفني") return listOf("اللغة العربية","اللغة الأجنبية","الرياضيات","العلوم الفنية","التكنولوجيا والتخصص المهني","التدريب العملي")
        if (system == "التعليم الأزهري") {
            if (grade.contains("الابتدائي")) {
                val core = listOf("القرآن الكريم","اللغة العربية","الرياضيات","اللغة الإنجليزية","التربية الإسلامية")
                return if (grade in listOf("الرابع الابتدائي","الخامس الابتدائي","السادس الابتدائي")) core + listOf("العلوم","الدراسات الاجتماعية") else core
            }
            if (grade.contains("الإعدادي")) return listOf("القرآن الكريم","أصول الدين","الفقه","اللغة العربية","اللغة الأجنبية","الرياضيات","العلوم","الدراسات الاجتماعية","الثقافة الإسلامية")
            if (grade == "الأول الثانوي") return listOf(
                "التفسير","التوحيد","الحديث","الصرف الميسر","الفقه الحنفي","الفقه الشافعي","الفقه المالكي",
                "المطالعة والإنشاء","المنطق","البلاغة","تاريخ الأدب","النحو","الثقافة الإسلامية","اللغة الإنجليزية"
            )
            if (grade in listOf("الثاني الثانوي","الثالث الثانوي")) return if(track=="علمي")
                listOf("القرآن الكريم","الحديث","التفسير","التوحيد","الفقه","اللغة العربية","اللغة الأجنبية","الرياضيات","الفيزياء","الكيمياء","الأحياء")
            else listOf("القرآن الكريم","الحديث","التفسير","التوحيد","الفقه","اللغة العربية","اللغة الأجنبية","التاريخ","الجغرافيا","الفلسفة والمنطق")
        }
        if (grade in listOf("الأول الابتدائي","الثاني الابتدائي","الثالث الابتدائي")) return listOf(
            "اللغة العربية","اللغة الإنجليزية","الرياضيات","التربية الدينية","التربية البدنية والصحية","أنشطة التوكاتسو"
        )
        if (grade in listOf("الرابع الابتدائي","الخامس الابتدائي","السادس الابتدائي")) return listOf(
            "اللغة العربية","اللغة الإنجليزية","الرياضيات","العلوم","الدراسات الاجتماعية","التربية الدينية",
            "تكنولوجيا المعلومات والاتصالات","التربية الفنية","التربية البدنية والصحية"
        )
        if (grade.contains("الإعدادي")) return listOf(
            "اللغة العربية","اللغة الإنجليزية","الرياضيات","العلوم","الدراسات الاجتماعية","التربية الدينية",
            "الحاسب الآلي","التربية الفنية"
        )
        return listOf("اللغة العربية","اللغة الإنجليزية","الرياضيات","العلوم المتكاملة","التاريخ المصري","الفلسفة والمنطق","التربية الدينية")
    }
}

object StarterQuestionBank {
    const val TARGET_MCQ = 50
    const val TARGET_ESSAY = 20
    // Original starter questions. They are not represented as official past-paper questions.
    private val data = listOf(
        BankQuestion("bio1","الثالث الثانوي","التعليم العام","علمي علوم","الأحياء",BankQuestionType.MCQ,"أي الجزيئات الآتية يحمل الشفرة الوراثية في الخلية؟",listOf("DNA","الجلوكوز","الدهون الثلاثية","الماء"),0,"يحتوي DNA على المعلومات الوراثية في معظم الكائنات الحية.",sourceLabel="تدريب تأسيسي من إعداد التطبيق",sourceYear="2026/2027"),
        BankQuestion("bio2","الثالث الثانوي","التعليم العام","علمي علوم","الأحياء",BankQuestionType.ESSAY,"اشرح كيف يسهم تضاعف DNA في انتقال المعلومات الوراثية إلى الخلايا الناتجة.",modelAnswer="ينفصل شريطا DNA ويعمل كل شريط قالبًا لتكوين شريط مكمل، فتتكون نسختان تحملان المعلومات الوراثية نفسها.",acceptedMethods=listOf("التضاعف شبه المحافظ","كل شريط قديم يعمل قالبًا لشريط جديد"),rubric=listOf("انفصال الشريطين","تكوين شريط مكمل","تكون نسختين تحملان المعلومات الوراثية"),sourceLabel="تدريب تأسيسي من إعداد التطبيق",sourceYear="2026/2027"),
        BankQuestion("math1","الثالث الثانوي","التعليم العام","علمي رياضة","الرياضيات",BankQuestionType.MCQ,"إذا كانت د(س)=س²، فما قيمة د′(س)؟",listOf("س","٢س","س²","٢"),1,"باستخدام قاعدة القوة تكون المشتقة ٢س.",sourceLabel="تدريب تأسيسي من إعداد التطبيق",sourceYear="2026/2027"),
        BankQuestion("math2","الثالث الثانوي","التعليم العام","علمي رياضة","الرياضيات",BankQuestionType.ESSAY,"أوجد مشتقة ق(س)=٣س³−٤س²+٥س−٧ موضحًا خطواتك.",modelAnswer="ق′(س)=٩س²−٨س+٥.",acceptedMethods=listOf("اشتقاق كل حد منفردًا باستخدام قاعدة القوة"),rubric=listOf("مشتقة ٣س³ هي ٩س²","مشتقة −٤س² هي −٨س","مشتقة ٥س هي ٥","مشتقة الثابت صفر"),sourceLabel="تدريب تأسيسي من إعداد التطبيق",sourceYear="2026/2027"),
        BankQuestion("phy1","الثالث الثانوي","التعليم العام","علمي علوم","الفيزياء",BankQuestionType.MCQ,"وفق قانون أوم عند ثبوت درجة الحرارة، تتناسب شدة التيار طرديًا مع:",listOf("المقاومة","فرق الجهد","مربع المقاومة","مقلوب فرق الجهد"),1,"قانون أوم: شدة التيار تساوي فرق الجهد مقسومًا على المقاومة.",sourceLabel="تدريب تأسيسي من إعداد التطبيق",sourceYear="2026/2027"),
        BankQuestion("phy2","الثالث الثانوي","التعليم العام","علمي رياضة","الفيزياء",BankQuestionType.MCQ,"وفق قانون أوم عند ثبوت درجة الحرارة، تتناسب شدة التيار طرديًا مع:",listOf("المقاومة","فرق الجهد","مربع المقاومة","مقلوب فرق الجهد"),1,"قانون أوم: شدة التيار تساوي فرق الجهد مقسومًا على المقاومة.",sourceLabel="تدريب تأسيسي من إعداد التطبيق",sourceYear="2026/2027"),
        BankQuestion("chem1","الثالث الثانوي","التعليم العام","علمي علوم","الكيمياء",BankQuestionType.MCQ,"ما عدد مولات مادة كتلتها 18 g وكتلتها المولية 18 g/mol؟",listOf("0.5 mol","1 mol","2 mol","18 mol"),1,"عدد المولات = الكتلة ÷ الكتلة المولية = 18 ÷ 18 = 1 مول.",sourceLabel="تدريب تأسيسي من إعداد التطبيق",sourceYear="2026/2027"),
        BankQuestion("chem2","الثالث الثانوي","التعليم العام","علمي رياضة","الكيمياء",BankQuestionType.MCQ,"ما عدد مولات مادة كتلتها 18 g وكتلتها المولية 18 g/mol؟",listOf("0.5 mol","1 mol","2 mol","18 mol"),1,"عدد المولات = الكتلة ÷ الكتلة المولية = 18 ÷ 18 = 1 مول.",sourceLabel="تدريب تأسيسي من إعداد التطبيق",sourceYear="2026/2027"),
        BankQuestion("ar1","الثالث الثانوي","التعليم العام","عام","اللغة العربية",BankQuestionType.MCQ,"في جملة «العلمُ نورٌ»، ما نوع الخبر؟",listOf("مفرد","جملة فعلية","جملة اسمية","شبه جملة"),0,"كلمة «نور» خبر مفرد.",sourceLabel="تدريب تأسيسي من إعداد التطبيق",sourceYear="2026/2027"),
        BankQuestion("ar2","الثالث الثانوي","التعليم العام","عام","اللغة العربية",BankQuestionType.ESSAY,"اكتب فقرة قصيرة توضّح أهمية تنظيم الوقت في حياة الطالب.",modelAnswer="يساعد تنظيم الوقت الطالب على توزيع مهامه، والالتزام بالمذاكرة والراحة، وتحقيق أهدافه.",acceptedMethods=listOf("التخطيط للمهام","الموازنة بين الدراسة والراحة","ربط التنظيم بتحقيق الأهداف"),rubric=listOf("وضوح الفكرة","ترابط الجمل","سلامة اللغة"),sourceLabel="تدريب كتابي من إعداد التطبيق",sourceYear="2026/2027"),
        BankQuestion("en1","الثالث الثانوي","التعليم العام","عام","اللغة الإنجليزية",BankQuestionType.MCQ,"Choose the correct form: She ____ to school every day.",listOf("go","goes","going","gone"),1,"With she in the present simple, the verb takes -s or -es.",sourceLabel="Original practice",sourceYear="2026/2027"),
        BankQuestion("en2","الثالث الثانوي","التعليم العام","عام","اللغة الإنجليزية",BankQuestionType.ESSAY,"Write a short paragraph about how students can protect the environment.",modelAnswer="Students can protect the environment by saving water and energy, reducing waste, recycling materials, and keeping public places clean.",acceptedMethods=listOf("Saving resources","Reducing or recycling waste","Keeping the environment clean"),rubric=listOf("Relevant ideas","Clear organization","Appropriate vocabulary","Basic grammar"),sourceLabel="Original writing practice",sourceYear="2026/2027")
    )
    fun forSubject(grade:String,system:String,track:String,subject:String):List<BankQuestion> = data.filter {
        it.grade==grade && it.system==system && it.subject==subject &&
            (it.track==track || it.track=="عام" || (track=="علمي رياضة" && it.track=="علمي علوم" && subject in listOf("الفيزياء","الكيمياء")))
    }
}

@Composable
fun SmartStudyScreen(panel:Color,fg:Color,click:()->Unit,grade:String,system:String,track:String,onAcademicChange:(String,String,String)->Unit) {
    var subject by remember(grade,system,track) { mutableStateOf("") }
    var filter by remember { mutableStateOf("الكل") }
    var active by remember { mutableStateOf<BankQuestion?>(null) }
    var selected by remember { mutableIntStateOf(-1) }
    var answer by remember { mutableStateOf("") }
    var setup by remember { mutableStateOf(grade.isBlank()) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var answerPhoto by remember { mutableStateOf<Bitmap?>(null) }
    var photoBusy by remember { mutableStateOf(false) }
    var photoMessage by remember { mutableStateOf<String?>(null) }
    val answerPhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                photoBusy = true
                answerPhoto = withContext(Dispatchers.IO) { runCatching { EssayPhotoLoader.decode(context, uri) }.getOrNull() }
                photoMessage = if (answerPhoto == null) "تعذر قراءة الصورة؛ جرّب صورة أوضح." else "تم تحميل صورة الحل. يمكنك استخراج النص ومراجعته."
                photoBusy = false
            }
        }
    }
    var gradeMenu by remember { mutableStateOf(false) }
    var systemMenu by remember { mutableStateOf(false) }
    var trackMenu by remember { mutableStateOf(false) }
    val subjects=remember(grade,system,track){CurriculumCatalog.subjects(grade,system,track)}
    val bank=remember(grade,system,track,subject){StarterQuestionBank.forSubject(grade,system,track,subject)}
    val progressPrefs = remember { context.getSharedPreferences("study_bank_progress", 0) }
    val progressKey = remember(grade, system, track, subject) {
        "progress_" + listOf(grade, system, track, subject).joinToString("_") { it.replace(Regex("[^\\p{L}\\p{N}]"), "_") }
    }
    var answeredCount by remember(progressKey) { mutableIntStateOf(progressPrefs.getInt(progressKey + "_answered", 0)) }
    var correctCount by remember(progressKey) { mutableIntStateOf(progressPrefs.getInt(progressKey + "_correct", 0)) }
    var essayAnsweredCount by remember(progressKey) { mutableIntStateOf(progressPrefs.getInt(progressKey + "_essay_answered", 0)) }
    var essayDone by remember(progressKey, active?.id) { mutableStateOf(active?.let { progressPrefs.getBoolean(progressKey + "_essay_done_" + it.id, false) } ?: false) }
    val shown=when(filter){"اختيار من متعدد"->bank.filter{it.type==BankQuestionType.MCQ};"مقالي"->bank.filter{it.type==BankQuestionType.ESSAY};else->bank}
    Card(colors=CardDefaults.cardColors(containerColor=panel),shape=RoundedCornerShape(26.dp),elevation=CardDefaults.cardElevation(defaultElevation=4.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Box(
                modifier=Modifier.fillMaxWidth()
                    .background(Brush.linearGradient(listOf(Color(0xFF173B4A),Color(0xFF25314A),Color(0xFF5A4528))),RoundedCornerShape(20.dp))
                    .padding(horizontal=16.dp, vertical=18.dp)
            ) {
                Column(verticalArrangement=Arrangement.spacedBy(7.dp)) {
                    Text("STUDY SPACE  •  SMART LEARNING",color=Color(0xFFFFD27D),fontSize=10.sp,fontWeight=FontWeight.ExtraBold,letterSpacing=1.1.sp)
                    Text("بنك الأسئلة الذكي",color=Color.White,fontSize=22.sp,fontWeight=FontWeight.ExtraBold)
                    Text("تعلّم حسب مرحلتك، وتابع تقدمك سؤالًا بعد سؤال.",color=Color.White.copy(alpha=.86f),fontSize=12.sp)
                    Row(horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                        Surface(color=Color.White.copy(alpha=.14f),shape=RoundedCornerShape(50.dp)) { Text("بنك عام للمادة",color=Color.White,fontSize=10.sp,modifier=Modifier.padding(horizontal=10.dp,vertical=5.dp)) }
                        Surface(color=Color.White.copy(alpha=.14f),shape=RoundedCornerShape(50.dp)) { Text("شرح للإجابات",color=Color.White,fontSize=10.sp,modifier=Modifier.padding(horizontal=10.dp,vertical=5.dp)) }
                    }
                }
            }
            Text("اختر صفك ونظامك وشعبتك، ثم ابدأ التدريب دون رفع ملفات.",color=fg.copy(alpha=.78f),fontSize=13.sp)
            Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                AssistChip(onClick={click();setup=true},label={Text(grade.ifBlank{"اختيار السنة"})})
                AssistChip(onClick={click();setup=true},label={Text(system)})
            }
            Text("المسار / الشعبة: "+track,color=Color(0xFFFFC76A),fontWeight=FontWeight.SemiBold)
            HorizontalDivider()
            Text("المواد الدراسية",color=fg,fontWeight=FontWeight.Bold)
            subjects.chunked(2).forEach { pair ->
                Row(horizontalArrangement=Arrangement.spacedBy(6.dp),modifier=Modifier.fillMaxWidth()) {
                    pair.forEach { name -> FilterChip(selected=subject==name,onClick={click();subject=name;active=null;answer="";selected=-1},label={Text(name)},modifier=Modifier.weight(1f)) }
                    if(pair.size==1) Spacer(Modifier.weight(1f))
                }
            }
            if(subject.isNotBlank()) {
                Text(subject+" • "+bank.count { it.type==BankQuestionType.MCQ }+"/"+StarterQuestionBank.TARGET_MCQ+" اختيار من متعدد، "+bank.count { it.type==BankQuestionType.ESSAY }+"/"+StarterQuestionBank.TARGET_ESSAY+" مقالي",color=Color(0xFFFFC76A),fontWeight=FontWeight.Bold)
                Card(colors=CardDefaults.cardColors(containerColor=Color(0xFF173B4A).copy(alpha=.72f)),shape=RoundedCornerShape(14.dp)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                        Text("تقدمك المحفوظ في المادة",color=Color.White,fontWeight=FontWeight.Bold,fontSize=13.sp)
                        Text("اختيار من متعدد: $answeredCount مجاب عنها • $correctCount صحيحة",color=Color.White,fontSize=12.sp)
                        LinearProgressIndicator(progress={if(bank.count { it.type==BankQuestionType.MCQ }==0) 0f else (answeredCount.toFloat()/bank.count { it.type==BankQuestionType.MCQ }).coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth(),color=Color(0xFF55D6C2))
                        Text("المقالي: $essayAnsweredCount إجابة محفوظة كمكتملة",color=Color.White,fontSize=12.sp)
                        LinearProgressIndicator(progress={if(bank.count { it.type==BankQuestionType.ESSAY }==0) 0f else (essayAnsweredCount.toFloat()/bank.count { it.type==BankQuestionType.ESSAY }).coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth(),color=Color(0xFFFFC76A))
                    }
                }
                Row(horizontalArrangement=Arrangement.spacedBy(5.dp)) { listOf("الكل","اختيار من متعدد","مقالي").forEach { FilterChip(selected=filter==it,onClick={filter=it;active=null},label={Text(it)}) } }
                if(active==null) {
                    if(shown.isEmpty()) Text("بنك هذه المادة قيد الإعداد والمراجعة. لن نعرض أسئلة غير موثقة أو إجابات تخمينية.",color=Color(0xFFFFC76A),fontSize=13.sp)
                    shown.forEach { q -> OutlinedButton(onClick={click();active=q;selected=progressPrefs.getInt(progressKey + "_answer_" + q.id,-1);answer=progressPrefs.getString(progressKey + "_essay_" + q.id, "") ?: "";answerPhoto=null;photoMessage=null},modifier=Modifier.fillMaxWidth()) { Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.Start) { Text(if(q.type==BankQuestionType.MCQ)"اختيار من متعدد" else "سؤال مقالي",fontWeight=FontWeight.Bold);Text(q.prompt,maxLines=2) } } }
                } else {
                    val q=active!!
                    Text(q.prompt,color=fg,fontSize=17.sp,fontWeight=FontWeight.SemiBold)
                    if(q.type==BankQuestionType.MCQ) {
                        q.options.forEachIndexed { i,opt -> Row(verticalAlignment=Alignment.CenterVertically){RadioButton(selected==i,onClick={
                            if(selected!=i) {
                                val storedAnswer = progressPrefs.getInt(progressKey + "_answer_" + q.id,-1)
                                val legacyFlagKey = progressKey + "_legacy_unknown_" + q.id
                                val isLegacyUnknown = progressPrefs.getBoolean(legacyFlagKey,false) ||
                                    (storedAnswer < 0 && progressPrefs.getBoolean(progressKey + "_q_" + q.id,false))
                                if (isLegacyUnknown) progressPrefs.edit().putBoolean(legacyFlagKey,true).apply()
                                val previous = when {
                                    isLegacyUnknown -> -2
                                    storedAnswer >= 0 -> storedAnswer
                                    else -> null
                                }
                                val updated = McqProgressTracker.record(McqProgress(answeredCount,correctCount),previous,i,q.correctIndex)
                                answeredCount = updated.answeredCount
                                correctCount = updated.correctCount
                                selected=i
                                progressPrefs.edit()
                                    .putInt(progressKey + "_answer_" + q.id,i)
                                    .putInt(progressKey+"_answered",answeredCount)
                                    .putInt(progressKey+"_correct",correctCount).apply()
                            }
                        });Text(opt,color=fg)} }
                        if(selected>=0){Text(if(selected==q.correctIndex)"إجابة صحيحة" else "الإجابة الصحيحة: "+q.options[q.correctIndex],color=if(selected==q.correctIndex)Color(0xFF55D6C2) else Color(0xFFFFC76A),fontWeight=FontWeight.Bold);Text(q.explanation,color=fg,fontSize=13.sp)}
                    } else {
                        OutlinedTextField(value=answer,onValueChange={answer=it;progressPrefs.edit().putString(progressKey + "_essay_" + q.id,it).apply()},modifier=Modifier.fillMaxWidth().heightIn(min=120.dp),label={Text("اكتب إجابتك")})
                        OutlinedButton(onClick={answerPhotoPicker.launch(arrayOf("image/*"))},modifier=Modifier.fillMaxWidth(),enabled=!photoBusy){Text("رفع صورة الحل من المعرض")}
                        if(photoBusy) CircularProgressIndicator()
                        answerPhoto?.let { bitmap ->
                            Image(bitmap=bitmap.asImageBitmap(),contentDescription="صورة إجابة الطالب",modifier=Modifier.fillMaxWidth().heightIn(max=280.dp),contentScale=ContentScale.Fit)
                            OutlinedButton(onClick={
                                scope.launch {
                                    photoBusy=true
                                    try {
                                        val recognized=withContext(Dispatchers.IO){EssayPhotoOcr.recognizeArabic(context,bitmap)}
                                        if(recognized.text.isNotBlank()){answer=recognized.text;progressPrefs.edit().putString(progressKey + "_essay_" + q.id,recognized.text).apply();photoMessage="تم استخراج النص بنسبة وضوح تقريبية "+recognized.confidence+"%. راجعه وصحح أي أخطاء."}else photoMessage="لم نستطع قراءة النص بوضوح. اكتب إجابتك يدويًا أو جرّب صورة أوضح."
                                    } catch(e:Exception){photoMessage=e.message ?: "تعذر استخراج النص من الصورة."}
                                    finally{photoBusy=false}
                                }
                            },modifier=Modifier.fillMaxWidth(),enabled=!photoBusy){Text("استخراج النص من الصورة")}
                        }
                        photoMessage?.let { Text(it,color=Color(0xFFFFC76A),fontSize=12.sp) }
                        if(answer.isNotBlank()){val result=EssayAnswerEvaluator.evaluate(q.modelAnswer,q.acceptedMethods,q.rubric,answer);Text("مؤشر تطابق الكلمات: "+result.coveragePercent+"% — مؤشر آلي مبدئي وليس درجة امتحان.",color=Color(0xFFFFC76A),fontSize=12.sp);if(result.totalCriteria>0){Text("عناصر المراجعة التي ظهرت في إجابتك: "+result.matchedCriteria+" من "+result.totalCriteria,color=Color(0xFFFFC76A),fontSize=12.sp);if(result.missingCriteria.isNotEmpty())Text("راجع هذه العناصر: "+result.missingCriteria.joinToString(" • "),color=fg,fontSize=12.sp)};Text("نموذج الإجابة: "+q.modelAnswer,color=fg,fontSize=13.sp);Text("طرق وأفكار بديلة: "+q.acceptedMethods.joinToString(" • "),color=fg,fontSize=12.sp);Text("عناصر التقييم: "+q.rubric.joinToString(" • "),color=fg,fontSize=12.sp)}
                    }
                    if(q.type==BankQuestionType.ESSAY) {
                        OutlinedButton(onClick={
                            val doneKey = progressKey + "_essay_done_" + q.id
                            if(!progressPrefs.getBoolean(doneKey,false)) {
                                essayAnsweredCount += 1
                                progressPrefs.edit().putBoolean(doneKey,true).putInt(progressKey + "_essay_answered",essayAnsweredCount).apply()
                                essayDone = true
                            }
                        },enabled=answer.isNotBlank() && !essayDone,modifier=Modifier.fillMaxWidth()) {
                            Text(if(essayDone) "تم حفظ الإجابة كمكتملة" else "حفظ الإجابة كمكتملة")
                        }
                    }
                    Text("المصدر: "+q.sourceLabel+" • "+q.sourceYear,color=fg.copy(alpha=.65f),fontSize=11.sp)
                    OutlinedButton(onClick={active=null;selected=-1;answer="";answerPhoto=null;photoMessage=null},modifier=Modifier.fillMaxWidth()){Text("العودة للأسئلة")}
                }
                Text("الهدف المبدئي لكل مادة: 50 اختيارًا + 20 مقاليًا. العدد المعروض هو ما أُضيف ورُوجع فعليًا، وقد يختلف حسب المادة والصف.",color=fg.copy(alpha=.65f),fontSize=11.sp)
            }
        }
    }
    if(setup) AlertDialog(onDismissRequest={if(grade.isNotBlank())setup=false},containerColor=panel,title={Text("إعداد المرحلة الدراسية",color=fg)},text={
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Text("السنة الدراسية",color=fg)
            Box { OutlinedButton(onClick={gradeMenu=true},modifier=Modifier.fillMaxWidth()){Text(grade.ifBlank{"اختر السنة"})};DropdownMenu(expanded=gradeMenu,onDismissRequest={gradeMenu=false}){CurriculumCatalog.grades.forEach{DropdownMenuItem(text={Text(it)},onClick={val available=CurriculumCatalog.systemsForGrade(it);val nextSystem=if(system in available) system else available.first();onAcademicChange(it,nextSystem,CurriculumCatalog.tracks(nextSystem,it).first());gradeMenu=false})}} }
            Text("النظام التعليمي",color=fg)
            Box { OutlinedButton(onClick={systemMenu=true},modifier=Modifier.fillMaxWidth()){Text(system)};DropdownMenu(expanded=systemMenu,onDismissRequest={systemMenu=false}){CurriculumCatalog.systemsForGrade(grade).forEach{DropdownMenuItem(text={Text(it)},onClick={onAcademicChange(grade,it,CurriculumCatalog.tracks(it,grade).first());systemMenu=false})}} }
            val tracks=CurriculumCatalog.tracks(system,grade)
            if(tracks.size>1){Text("الشعبة / المسار",color=fg);Box{OutlinedButton(onClick={trackMenu=true},modifier=Modifier.fillMaxWidth()){Text(track)};DropdownMenu(expanded=trackMenu,onDismissRequest={trackMenu=false}){tracks.forEach{DropdownMenuItem(text={Text(it)},onClick={onAcademicChange(grade,system,it);trackMenu=false})}}}}
        }
    },confirmButton={Button(onClick={if(grade.isNotBlank())setup=false},enabled=grade.isNotBlank()){Text("حفظ ومتابعة")}})
}

@Composable
fun AcademicSettingsCard(panel: Color, fg: Color, grade: String, system: String, track: String, onChange: (String, String, String) -> Unit) {
    var gradeMenu by remember { mutableStateOf(false) }
    var systemMenu by remember { mutableStateOf(false) }
    var trackMenu by remember { mutableStateOf(false) }
    Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("المرحلة الدراسية", color = fg, fontWeight = FontWeight.Bold)
            Text("يمكنك تغيير الصف أو النظام أو الشعبة من هنا في أي وقت.", color = fg.copy(alpha = .7f), fontSize = 12.sp)
            Box {
                OutlinedButton(onClick = { gradeMenu = true }, modifier = Modifier.fillMaxWidth()) { Text(grade.ifBlank { "اختيار السنة الدراسية" }) }
                DropdownMenu(expanded = gradeMenu, onDismissRequest = { gradeMenu = false }) {
                    CurriculumCatalog.grades.forEach { item -> DropdownMenuItem(text = { Text(item) }, onClick = { val available = CurriculumCatalog.systemsForGrade(item); val nextSystem = if (system in available) system else available.first(); onChange(item, nextSystem, CurriculumCatalog.tracks(nextSystem, item).first()); gradeMenu = false }) }
                }
            }
            Box {
                OutlinedButton(onClick = { systemMenu = true }, modifier = Modifier.fillMaxWidth()) { Text(system) }
                DropdownMenu(expanded = systemMenu, onDismissRequest = { systemMenu = false }) {
                    CurriculumCatalog.systemsForGrade(grade).forEach { item -> DropdownMenuItem(text = { Text(item) }, onClick = { onChange(grade, item, CurriculumCatalog.tracks(item, grade).first()); systemMenu = false }) }
                }
            }
            val tracks = CurriculumCatalog.tracks(system, grade)
            if (tracks.size > 1) {
                Box {
                    OutlinedButton(onClick = { trackMenu = true }, modifier = Modifier.fillMaxWidth()) { Text(track) }
                    DropdownMenu(expanded = trackMenu, onDismissRequest = { trackMenu = false }) {
                        tracks.forEach { item -> DropdownMenuItem(text = { Text(item) }, onClick = { onChange(grade, system, item); trackMenu = false }) }
                    }
                }
            }
        }
    }
}
