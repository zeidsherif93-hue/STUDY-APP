package com.elitepath.study

import android.graphics.Bitmap
import android.content.Intent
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
import androidx.compose.ui.res.painterResource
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
    val sourceLabel: String, val sourceYear: String,
    val section: String = "", val chapter: String = "", val lesson: String = "",
    // Drawable resource name for a question-specific diagram; blank means no diagram.
    val diagramResourceName: String = ""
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
        if (system == "التعليم الفني") {
            val common = listOf("اللغة العربية","اللغة الأجنبية","الرياضيات")
            val specialization = when (track) {
                "صناعي" -> listOf("العلوم الفنية","الرسم الفني","تكنولوجيا التخصص الصناعي","التدريب العملي")
                "تجاري" -> listOf("المحاسبة","الاقتصاد","التسويق","التدريب العملي")
                "زراعي" -> listOf("العلوم الزراعية","الإنتاج النباتي","الإنتاج الحيواني","التدريب العملي")
                "فندقي" -> listOf("مبادئ السياحة","الخدمات الفندقية","فنون الطهي","التدريب العملي")
                "تكنولوجيا تطبيقية" -> listOf("العلوم التطبيقية","البرمجة والتكنولوجيا","المهارات المهنية","التدريب الميداني")
                else -> listOf("العلوم الفنية","التكنولوجيا والتخصص المهني","التدريب العملي")
            }
            return common + specialization
        }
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

    fun mapFor(grade: String, system: String, track: String): CurriculumMap {
        val selected = subjects(grade, system, track)
        val pathways = tracks(system, grade)
        val siblingLists = pathways.map { subjects(grade, system, it) }
        val common = if (siblingLists.isEmpty()) emptyList()
            else selected.filter { subject -> siblingLists.all { subject in it } }
        val nonExam = selected.filter { it.contains("(غير مضافة)") || it.contains("(نشاط)") }
        val pathway = selected.filter { it !in common && it !in nonExam }
        return CurriculumMap(
            grade = grade,
            system = system,
            track = track,
            commonSubjects = common,
            pathwaySubjects = pathway,
            nonExamSubjects = nonExam,
            listedSubjects = selected
        )
    }
}

data class CurriculumMap(
    val grade: String,
    val system: String,
    val track: String,
    val commonSubjects: List<String>,
    val pathwaySubjects: List<String>,
    val nonExamSubjects: List<String>,
    val listedSubjects: List<String>
)

object StarterQuestionBank {
    const val TARGET_MCQ = 70
    const val TARGET_ESSAY = 30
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
    ) + arabicVocabularyAndWritingExpansion() + englishVocabularyAndWritingExpansion() + chemistryConceptExpansion() + physicsConceptExpansion() + biologyConceptExpansion() + historyConceptExpansion() + geographyConceptExpansion() + statisticsConceptExpansion() + mathematicsExpansion()

    private fun arabicVocabularyAndWritingExpansion(): List<BankQuestion> {
        val vocabulary = listOf(
            "اسم الفاعل|مشتق يدل على من قام بالفعل أو اتصف به",
            "اسم المفعول|مشتق يدل على من وقع عليه الفعل",
            "صيغة المبالغة|مشتق يدل على كثرة وقوع الفعل أو قوته من صاحبه",
            "اسم التفضيل|مشتق يدل على اشتراك شيئين في صفة وزيادة أحدهما فيها",
            "المصدر|اسم يدل على الحدث مجردًا من الزمن",
            "اسم الزمان|مشتق يدل على زمن وقوع الفعل",
            "اسم المكان|مشتق يدل على مكان وقوع الفعل",
            "اسم الآلة|مشتق يدل على الأداة التي يؤدى بها الفعل",
            "الممنوع من الصرف|اسم لا يقبل التنوين ويجر بالفتحة نيابة عن الكسرة في مواضع محددة",
            "النعت|تابع يوضح صفة في متبوعه أو يخصصه",
            "العطف|تابع يتوسط بينه وبين متبوعه حرف من حروف العطف",
            "التوكيد|تابع يرفع احتمال السهو أو المجاز عن متبوعه",
            "البدل|تابع مقصود بالحكم يمهد له متبوعه",
            "الحال|اسم نكرة منصوب يبين هيئة صاحبه وقت وقوع الفعل",
            "التمييز|اسم نكرة يزيل إبهامًا في ذات أو نسبة",
            "المفعول المطلق|مصدر منصوب من لفظ الفعل يذكر لتوكيده أو بيان نوعه أو عدده",
            "المفعول لأجله|مصدر منصوب يبين سبب وقوع الفعل",
            "المفعول فيه|ظرف زمان أو مكان منصوب يبين زمن الفعل أو مكانه",
            "المفعول معه|اسم منصوب يأتي بعد واو بمعنى مع ليدل على المصاحبة",
            "نائب الفاعل|اسم مرفوع يحل محل الفاعل بعد بناء الفعل للمجهول",
            "كان وأخواتها|أفعال ناسخة ترفع المبتدأ وتنصب الخبر",
            "إن وأخواتها|حروف ناسخة تنصب المبتدأ وترفع الخبر",
            "لا النافية للجنس|حرف ناسخ يعمل عمل إن وينفي الحكم عن جنس اسمه",
            "الفعل المضارع المنصوب|فعل مضارع سبقته أداة نصب فأثرت في إعرابه",
            "الفعل المضارع المجزوم|فعل مضارع سبقته أداة جزم فأثرت في إعرابه",
            "همزة القطع|همزة تنطق في ابتداء الكلام ووصله وتكتب فوق الألف أو تحتها",
            "ألف الوصل|ألف تثبت في الابتداء وتسقط في درج الكلام",
            "التشبيه|عقد مماثلة بين أمرين في صفة مشتركة بأداة أو بدونها",
            "الاستعارة|تشبيه حذف أحد طرفيه واستعمل اللفظ في غير معناه الأصلي لعلاقة المشابهة",
            "الكناية|تعبير يقصد به معنى ملازم مع جواز إرادة المعنى الأصلي",
            "الطباق|الجمع بين لفظين متضادين في المعنى",
            "المقابلة|الإتيان بمعنيين أو أكثر ثم بما يقابلها على الترتيب",
            "الجناس|تشابه لفظين في النطق أو الكتابة مع اختلاف المعنى",
            "السجع|توافق أواخر الجمل في الحرف أو النغمة في النثر",
            "التورية|لفظ له معنيان قريب ظاهر وبعيد خفي ويراد المعنى البعيد",
            "الاقتباس|تضمين الكلام شيئًا من القرآن أو الحديث دون التصريح غالبًا",
            "الصورة الكلية|تكوين فني تتآزر فيه الصور الجزئية لتقديم مشهد متكامل",
            "الوحدة العضوية|ترابط أجزاء العمل الأدبي بحيث تخدم فكرة وشعورًا عامًا",
            "التجربة الشعرية|مجموعة المشاعر والأفكار التي يعبر عنها الشاعر في تجربته",
            "مدرسة الإحياء والبعث|اتجاه شعري أحيا البناء التقليدي مع تناول قضايا العصر",
            "مدرسة الديوان|اتجاه نقدي وشعري اهتم بالوجدان والوحدة العضوية والتأمل",
            "مدرسة أبوللو|اتجاه رومانسي اهتم بالذات والطبيعة والوجدان",
            "مدرسة المهجر|اتجاه أدبي ارتبط بأدباء عرب هاجروا إلى الأمريكتين",
            "الشعر الواقعي|شعر يتناول قضايا المجتمع والإنسان والحياة اليومية",
            "المقال|فن نثري يعالج فكرة أو قضية بأسلوب منظم وحجة واضحة",
            "الرواية|عمل سردي طويل يعرض شخصيات وأحداثًا في زمان ومكان",
            "المسرحية|عمل أدبي يقوم على الحوار والصراع ويعد للتمثيل",
            "الفكرة الرئيسة|المعنى المحوري الذي يدور حوله النص",
            "الدلالة السياقية|المعنى الذي يتحدد من خلال موقع اللفظ وما يحيط به من كلام",
            "الحجة|دليل أو تعليل يقدم لدعم رأي أو نتيجة"
        ).map { it.split("|", limit = 2) }
        val mcq = vocabulary.mapIndexed { index, pair ->
            val correct = pair[1]
            val distractors = listOf(1, 2, 3).map { offset ->
                vocabulary[(index + offset * 13) % vocabulary.size][1]
            }
            val answerIndex = index % 4
            val options = distractors.toMutableList().apply { add(answerIndex, correct) }
            BankQuestion(
                id = "ar_vocab_${(index + 1).toString().padStart(2, '0')}",
                grade = "الثالث الثانوي", system = "التعليم العام", track = "عام", subject = "اللغة العربية",
                type = BankQuestionType.MCQ, prompt = "ما المعنى الأدق لكلمة «${pair[0]}»؟",
                options = options, correctIndex = answerIndex,
                explanation = "${pair[0]}: ${correct}.",
                sourceLabel = "تدريب مفردات أصلي من إعداد التطبيق", sourceYear = "2026/2027"
            )
        }
        val essays = listOf(
            "اكتب فقرة عن أثر الإيثار في تقوية الروابط الاجتماعية.|يساعد الإيثار على نشر الثقة والتراحم؛ فعندما يقدم الفرد العون للآخرين يشعر المجتمع بالتكافل، وتصبح العلاقات أكثر تعاونًا واحترامًا.|تعريف الإيثار;أثره في الثقة;أثره في التعاون",
            "ناقش أهمية المثابرة في تحقيق الأهداف الدراسية.|تساعد المثابرة الطالب على مواصلة التعلم ومواجهة الصعوبات بدل الاستسلام لها. ومع التخطيط وطلب المساعدة عند الحاجة تتحول الأخطاء إلى فرص للتعلم ويتقدم الطالب خطوة بعد أخرى.|الاستمرار رغم الصعوبات;التخطيط;التعلم من الأخطاء",
            "وضح دور النزاهة في بناء الثقة داخل المجتمع.|تقوم الثقة على الصدق والعدل والابتعاد عن الغش واستغلال الآخرين. وعندما يلتزم الأفراد بالنزاهة تصبح المعاملات أكثر استقرارًا ويطمئن الناس إلى الحقوق والواجبات.|الصدق والعدل;رفض الغش;أثر النزاهة في الثقة",
            "اكتب موضوعًا قصيرًا عن أهمية التواضع في التعامل.|التواضع خلق يجعل الإنسان يحترم الآخرين ويستمع إلى آرائهم دون تكبر. وهو لا يعني التقليل من قيمة النفس، بل الاعتراف بفضل الآخرين والاستعداد للتعلم والتعاون.|احترام الآخرين;الاستماع;التمييز بين التواضع وضعف الثقة",
            "اشرح كيف يساعد التبصر على اتخاذ قرار سليم.|يمنح التبصر الإنسان فرصة لفهم الموقف وجمع المعلومات وموازنة النتائج قبل الاختيار. وبذلك يقل التسرع ويصبح القرار أقرب إلى الصواب، خاصة عندما يستند إلى أدلة ومشاورة مناسبة.|فهم الموقف;موازنة النتائج;الاستناد إلى الأدلة",
            "اكتب فقرة عن مسؤولية الفرد في حماية الموارد.|تبدأ حماية الموارد بترشيد الاستهلاك وتجنب الهدر والمحافظة على الممتلكات العامة. كما يسهم نشر الوعي وإعادة الاستخدام في دعم الاستدامة وضمان استفادة الأجيال القادمة.|ترشيد الاستهلاك;تجنب الهدر;الاستدامة",
            "قارن بين الموضوعية والتحيز عند مناقشة قضية.|تعتمد الموضوعية على الحقائق والأدلة والنظر إلى الآراء بإنصاف، أما التحيز فيميل إلى طرف مسبقًا وقد يتجاهل المعلومات المخالفة. لذلك يحتاج النقاش العادل إلى فحص الأدلة وتجنب الأحكام المتسرعة.|تعريف الموضوعية;تعريف التحيز;المقارنة والإنصاف",
            "اشرح الفرق بين الاستقراء والاستنباط بمثال مناسب.|ينتقل الاستقراء من ملاحظات متعددة إلى قاعدة عامة، بينما يبدأ الاستنباط بقاعدة عامة ويطبقها للوصول إلى نتيجة جزئية. ويكمل الأسلوبان بعضهما في التفكير والبحث.|تعريف الاستقراء;تعريف الاستنباط;مثال أو تطبيق",
            "اكتب فقرة توضح أهمية توثيق المصادر في البحث.|يحفظ التوثيق حقوق أصحاب الأفكار ويساعد القارئ على الرجوع إلى المعلومات والتحقق منها. كما يميز بين رأي الباحث وما نقله عن الآخرين، ويزيد مصداقية العمل العلمي.|حفظ الحقوق;إتاحة التحقق;تعزيز المصداقية",
            "ناقش أثر الحوار الهادئ في حل الخلافات.|يتيح الحوار الهادئ لكل طرف عرض رأيه والاستماع إلى الآخر، ويحول الخلاف من مواجهة شخصية إلى مناقشة للأفكار والأدلة. ويساعد احترام الاختلاف والبحث عن نقاط مشتركة على الوصول إلى حلول.|الاستماع;احترام الاختلاف;البحث عن حلول",
            "وضح كيف يسهم التلخيص في فهم النصوص الطويلة.|يدرب التلخيص القارئ على تمييز الفكرة الرئيسة من التفاصيل، وحذف التكرار مع الحفاظ على المعنى. ويساعد ذلك على المراجعة السريعة واسترجاع المعلومات وتنظيمها.|تحديد الفكرة الرئيسة;حذف التكرار;الحفاظ على المعنى",
            "اكتب فقرة تشرح وظيفة الصورة البيانية في النص الأدبي.|تقرب الصورة البيانية المعنى إلى ذهن القارئ وتثير خياله، وقد تمنح الفكرة قوة وتأثيرًا. ويتحدد جمالها بمدى ملاءمتها للسياق وقدرتها على توضيح التجربة أو الشعور.|تقريب المعنى;إثارة الخيال;صلة الصورة بالسياق",
            "ناقش أهمية الدليل في الحجاج والإقناع.|لا يكفي إعلان الرأي لإقناع القارئ؛ بل ينبغي دعمه بدليل موثوق مرتبط بالقضية. ويساعد تفسير الدليل والرد على الاعتراضات بإنصاف على بناء حجة واضحة ومتماسكة.|رأي واضح;دليل موثوق;تفسير الدليل",
            "اكتب فقرة عن قيمة التعاون في إنجاز الأعمال.|يساعد التعاون على توزيع المهام وتبادل الخبرات وتوفير الوقت، كما يمنح الأفراد فرصة لتعلم مهارات التواصل وتحمل المسؤولية. وينجح العمل الجماعي عندما تتضح الأدوار ويحترم كل فرد جهود الآخرين.|توزيع المهام;تبادل الخبرات;وضوح الأدوار",
            "اشرح كيف يمكن التمييز بين الخبر والرأي.|يعرض الخبر معلومة يمكن التحقق منها بالأدلة، أما الرأي فيعبر عن تقييم أو وجهة نظر. وقد يجتمعان في نص واحد، لذلك ينبغي فحص المصدر والبحث عن الشواهد قبل التعامل مع الادعاء بوصفه حقيقة.|تعريف الخبر;تعريف الرأي;التحقق من الأدلة",
            "اكتب موضوعًا عن أثر القراءة في تنمية الحصيلة اللغوية.|تزيد القراءة معرفة الإنسان بالمفردات والتراكيب وأساليب التعبير، وتعرضه لأفكار وتجارب متنوعة. ومع تدوين الكلمات الجديدة واستخدامها في الكتابة تتحسن قدرته على الفهم والتواصل.|زيادة المفردات;التعرض للتراكيب;تطبيق الكلمات",
            "وضح أثر التحيز في تفسير الأحداث.|قد يجعل التحيز الإنسان ينتقي المعلومات التي توافق رأيه ويتجاهل ما يخالفه، فيصدر حكمًا غير منصف. ويمكن الحد منه بمراجعة المصادر المتنوعة وفصل الوقائع عن الانطباعات الشخصية.|انتقاء المعلومات;تجاهل الأدلة المخالفة;حلول للحد منه",
            "اكتب فقرة عن أهمية الاعتدال في استخدام التقنية.|يساعد الاعتدال على الاستفادة من التقنية في التعلم والتواصل دون إهمال النوم أو الدراسة أو العلاقات المباشرة. ويتحقق ذلك بتحديد وقت الاستخدام واختيار المحتوى النافع وحماية الخصوصية.|فوائد التقنية;مخاطر الإفراط;تنظيم الاستخدام",
            "اشرح كيف يحقق الكاتب ترابط الفقرة.|يبدأ الكاتب بفكرة محورية، ثم يرتب الجمل لتفسيرها أو دعمها، ويستخدم روابط مناسبة ويحذف التفاصيل الخارجة عن الموضوع. وتساعد مراجعة الضمائر وتسلسل الأفكار على جعل الفقرة واضحة.|فكرة محورية;تسلسل الجمل;روابط ومراجعة",
            "اكتب خاتمة لمقال يدعو إلى النزاهة في الحياة اليومية.|إن النزاهة ليست شعارًا، بل ممارسة تظهر في الصدق واحترام الحقوق والابتعاد عن الغش. وكلما التزم بها الأفراد زادت الثقة واستقام التعامل، وأصبح المجتمع أكثر عدلًا واستقرارًا.|تلخيص الفكرة;ذكر سلوكيات النزاهة;أثرها المجتمعي"
        ).mapIndexed { index, row ->
            val parts = row.split("|", limit = 3)
            val rubric = parts[2].split(";")
            BankQuestion(
                id = "ar_vocab_essay_${(index + 1).toString().padStart(2, '0')}",
                grade = "الثالث الثانوي", system = "التعليم العام", track = "عام", subject = "اللغة العربية",
                type = BankQuestionType.ESSAY, prompt = parts[0], modelAnswer = parts[1],
                acceptedMethods = listOf("إجابة مترابطة تدعم الفكرة بأسباب أو أمثلة مناسبة"),
                rubric = rubric, sourceLabel = "تدريب مقالي أصلي من إعداد التطبيق", sourceYear = "2026/2027"
            )
        }
        val reverse = reverseConceptQuestions(vocabulary, "اللغة العربية", "عام", "ar")
        val short = shortConceptEssays(vocabulary, "اللغة العربية", "عام", "ar", count = 11)
        return mcq.take(49) + reverse + essays.take(19) + short
    }

    private fun englishVocabularyAndWritingExpansion(): List<BankQuestion> {
        val vocabulary = listOf(
            "present perfect|a tense used for past actions connected to the present",
            "past perfect|a tense describing an action completed before another past action",
            "past continuous|a tense describing an action in progress at a particular past time",
            "future perfect|a tense describing an action that will be completed before a future time",
            "passive voice|a structure in which the subject receives the action",
            "reported speech|the expression of someone's words without quoting them directly",
            "first conditional|a structure for a real or likely future condition and its result",
            "second conditional|a structure for an unreal or unlikely present or future situation",
            "third conditional|a structure for an unreal past condition and its imagined result",
            "relative clause|a clause that gives information about a noun",
            "defining relative clause|a clause essential to identify the noun it describes",
            "non-defining relative clause|a clause that adds extra information and is separated by commas",
            "modal verb|an auxiliary verb expressing ability, possibility, permission, or obligation",
            "gerund|the -ing form of a verb used as a noun",
            "infinitive|the base form of a verb, often preceded by to",
            "phrasal verb|a verb combined with an adverb or preposition to form a meaning",
            "collocation|a natural combination of words commonly used together",
            "prefix|a group of letters added to the beginning of a word to change its meaning",
            "suffix|a group of letters added to the end of a word to change its form or meaning",
            "synonym|a word with the same or nearly the same meaning as another",
            "antonym|a word with the opposite meaning of another",
            "context clue|information around an unfamiliar word that helps reveal its meaning",
            "main idea|the central point or message of a text",
            "supporting detail|a fact or example that explains or supports the main idea",
            "inference|a conclusion reached from clues and evidence in a text",
            "reference word|a word that points back or forward to another word or idea",
            "cohesive device|a word or phrase that links ideas and sentences",
            "topic sentence|a sentence that introduces the main idea of a paragraph",
            "thesis statement|a sentence that presents the central argument of an essay",
            "formal register|language suitable for official or academic situations",
            "informal register|language suitable for familiar and casual communication",
            "paraphrase|to express the same idea using different words",
            "summary|a short account of the main points of a text",
            "argument|a reasoned claim supported by evidence",
            "counterargument|an opposing point of view that responds to a claim",
            "persuasive language|language intended to influence the reader's opinion or action",
            "transition|a word or phrase that connects ideas smoothly",
            "compound sentence|a sentence containing two independent clauses joined appropriately",
            "complex sentence|a sentence containing an independent clause and at least one dependent clause",
            "subject-verb agreement|the rule that the verb form matches its subject",
            "countable noun|a noun that can be counted and has singular and plural forms",
            "uncountable noun|a noun not normally used with a plural form or a number",
            "article|a, an, or the used before a noun",
            "quantifier|a word or phrase expressing amount or number",
            "linking word|a word that shows a relationship between ideas",
            "word formation|the process of creating words using affixes or other changes",
            "word family|a group of words formed from the same root",
            "idiom|an expression whose meaning is not predictable from its individual words",
            "connotation|an additional feeling or association connected with a word",
            "tone|the writer's attitude expressed through language"
        ).map { it.split("|", limit = 2) }
        val mcq = vocabulary.mapIndexed { index, pair ->
            val correct = pair[1]
            val distractors = listOf(1, 2, 3).map { offset ->
                vocabulary[(index + offset * 13) % vocabulary.size][1]
            }
            val answerIndex = index % 4
            val options = distractors.toMutableList().apply { add(answerIndex, correct) }
            BankQuestion(
                id = "en_vocab_${(index + 1).toString().padStart(2, '0')}",
                grade = "الثالث الثانوي", system = "التعليم العام", track = "عام", subject = "اللغة الإنجليزية",
                type = BankQuestionType.MCQ, prompt = "Choose the closest meaning of “${pair[0]}”.",
                options = options, correctIndex = answerIndex,
                explanation = "“${pair[0]}” means: ${correct}.",
                sourceLabel = "Original vocabulary practice prepared by the app", sourceYear = "2026/2027"
            )
        }
        val essays = listOf(
            "Write a paragraph about the value of reading.|Reading is a useful habit because it develops knowledge, vocabulary, and critical thinking. It also helps people understand different experiences and express their ideas clearly. A regular reading routine can support learning throughout life.|clear main idea;two benefits;coherent organization;accurate language",
            "Write an email to a friend describing a useful school activity.|Hi Sam, Our school recently organized a science day. Students worked in teams, presented simple experiments, and discussed how science is used in daily life. I enjoyed learning from my classmates, and I hope you can join us next time. Best wishes.|appropriate greeting and closing;relevant details;clear sequence;appropriate tone",
            "Discuss how students can protect the environment.|Students can protect the environment by saving water and electricity, reducing waste, and reusing materials. They can also use public transport when possible and keep shared places clean. Small daily actions become more effective when many people take part.|practical actions;clear explanation;logical linking;grammar",
            "Write about the advantages and disadvantages of technology.|Technology makes communication faster and gives learners access to useful information. However, excessive use can waste time and expose users to unreliable content. People should choose reliable sources, protect their privacy, and balance screen time with other activities.|advantages;disadvantages;balanced view;conclusion",
            "Describe a person who has positively influenced you.|A person who has influenced me is a teacher who encourages students to ask questions and learn from mistakes. This teacher explains difficult ideas patiently and treats everyone fairly. The example has taught me that effort and kindness can make a real difference.|identify the person;supporting details;personal impact;cohesion",
            "Write a short report about a school event.|The school held a reading event to encourage students to explore books. Classes visited the library, shared short reviews, and recommended titles to one another. The event increased interest in reading, and students suggested holding it every term.|purpose;events in sequence;outcome;formal style",
            "Explain why teamwork is important.|Teamwork allows people to share responsibilities and combine different skills. It can save time and lead to better ideas, provided that everyone listens and completes their tasks. Clear roles and mutual respect help a team reach its goal.|two benefits;conditions for success;logical organization",
            "Write an opinion paragraph about learning a second language.|Learning a second language is valuable because it helps people communicate with more communities and understand different cultures. It can also improve study and career opportunities. Regular practice and patience are important for making progress.|clear opinion;supporting reasons;example or detail;conclusion",
            "Describe a problem in your community and suggest solutions.|One problem in my community is litter in public spaces. The problem can be reduced by providing bins, organizing regular clean-up activities, and explaining the effects of pollution. Residents and local organizations should work together to keep the area clean.|define problem;realistic solutions;shared responsibility;clarity",
            "Write an email asking for information about a course.|Dear Sir or Madam, I am interested in your English course and would like to know its start date, weekly schedule, and required materials. Please also tell me whether students receive a certificate after completing the course. Thank you for your help. Yours faithfully.|formal greeting;clear questions;polite closing;correct register",
            "Explain how to check whether online information is reliable.|First, check who published the information and when it was written. Then compare the claim with other trustworthy sources and look for evidence. It is also important to distinguish facts from opinions and avoid sharing information that has not been checked.|source and date;compare sources;check evidence;responsible sharing",
            "Write about the importance of managing time.|Managing time helps students divide large tasks into smaller steps and meet deadlines. A realistic plan should include study, rest, and other responsibilities. Reviewing progress regularly makes it easier to adjust the plan and avoid unnecessary stress.|planning;priorities;balance;coherence",
            "Discuss the benefits of volunteering.|Volunteering supports people and organizations that need help. It also allows volunteers to develop communication, teamwork, and problem-solving skills. A successful activity should be planned carefully and respect the needs and dignity of the people it serves.|community benefit;personal skills;responsible planning",
            "Write a short story about solving a difficult problem.|When our class project lost its original data, we stopped and discussed what could be recovered. Each student checked a different source, and we rebuilt the missing sections together. The experience taught us to keep backups and communicate calmly when problems occur.|clear beginning;problem;solution;lesson",
            "Describe a place you would recommend visiting.|I would recommend visiting a local museum because it helps visitors learn about history through objects and displays. The visit is more meaningful when people read the information carefully and ask questions. It is also a good activity for families and school groups.|identify place;reasons;details;coherent description",
            "Write a paragraph about healthy study habits.|Healthy study habits include setting clear goals, taking short breaks, and reviewing information regularly. Students can use practice questions to check understanding and ask for help when a topic is difficult. A balanced routine is more useful than studying without a plan.|specific habits;explanation;balanced approach;language",
            "Explain why public transport can benefit cities.|Public transport can reduce the number of private cars on busy roads and make travel more accessible. When services are reliable and well planned, they can save space and reduce pollution. Cities should maintain safe routes and provide clear travel information.|two benefits;conditions;logical links",
            "Write an opinion paragraph about protecting personal data.|People should protect personal data because careless sharing can lead to privacy and security problems. They should use strong passwords, check privacy settings, and avoid sending sensitive details to unknown people. Digital safety is a shared responsibility.|clear opinion;practical advice;reasoning;conclusion",
            "Describe how a student can prepare for an important exam.|A student can prepare by checking the syllabus, dividing topics across available days, and practicing different question types. Reviewing mistakes helps identify weak areas. Enough sleep and short breaks can also support concentration during revision.|plan;practice;review errors;well-being",
            "Write a conclusion for an article about responsible use of artificial intelligence.|In conclusion, artificial intelligence can support learning and problem-solving when people use it carefully. Users should check important information, respect privacy, and keep human judgment involved. Responsible use helps society benefit from new tools while reducing risks.|summarize benefits;mention safeguards;clear final statement"
        ).mapIndexed { index, row ->
            val parts = row.split("|", limit = 3)
            BankQuestion(
                id = "en_vocab_essay_${(index + 1).toString().padStart(2, '0')}",
                grade = "الثالث الثانوي", system = "التعليم العام", track = "عام", subject = "اللغة الإنجليزية",
                type = BankQuestionType.ESSAY, prompt = parts[0], modelAnswer = parts[1],
                acceptedMethods = listOf("A clear, relevant answer with supporting details"),
                rubric = parts[2].split(";"),
                sourceLabel = "Original writing practice prepared by the app", sourceYear = "2026/2027"
            )
        }
        val reverse = reverseConceptQuestions(vocabulary, "اللغة الإنجليزية", "عام", "en")
        val short = shortConceptEssays(vocabulary, "اللغة الإنجليزية", "عام", "en", count = 11, english = true)
        return mcq.take(49) + reverse + essays.take(19) + short
    }

    private fun chemistryConceptExpansion(): List<BankQuestion> {
        val concepts = listOf(
            "العناصر الانتقالية|عناصر يكون فيها المستوى الفرعي d غير مكتمل في الذرة أو أحد أيوناتها الشائعة",
            "المستوى الفرعي d|مستوى فرعي إلكتروني يرتبط بالخواص المميزة للعناصر الانتقالية",
            "تعدد حالات التأكسد|قدرة العنصر على تكوين أيونات أو مركبات بأكثر من عدد تأكسد",
            "المركبات الملونة|مركبات تظهر ألوانًا نتيجة انتقالات إلكترونية بين مستويات d متقاربة في الطاقة",
            "العامل الحفاز|مادة تغير سرعة التفاعل بتوفير مسار بديل دون أن تستهلك كليًا",
            "خام الهيماتيت|أكسيد الحديد الثلاثي Fe2O3 ويعد من الخامات المهمة لاستخلاص الحديد",
            "فحم الكوك|مصدر للكربون ويسهم في تكوين أول أكسيد الكربون المختزل في الفرن العالي",
            "الحجر الجيري|مادة تضاف في الفرن العالي لتكوين مادة تساعد على إزالة الشوائب",
            "الخبث|مادة تتكون من اتحاد الشوائب مع أكسيد الكالسيوم وتنفصل عن الحديد المنصهر",
            "اختزال أكاسيد الحديد|إزالة الأكسجين من أكاسيد الحديد باستخدام عامل مختزل مثل أول أكسيد الكربون",
            "السبيكة|مخلوط صلب من فلز وعنصر آخر أو أكثر لتحسين بعض الخواص",
            "التحليل النوعي|تحليل يحدد نوع المكونات أو الأيونات الموجودة في العينة",
            "التحليل الكمي|تحليل يحدد مقدار أو تركيز مكون معين في العينة",
            "التحليل الحجمي|طريقة تحليل كمي تعتمد على قياس حجم محلول معلوم التركيز يتفاعل مع العينة",
            "المعايرة|إضافة محلول معلوم التركيز تدريجيًا إلى محلول آخر لتحديد تركيزه",
            "المحلول القياسي|محلول معلوم التركيز بدقة يستخدم في التحليل الكمي",
            "نقطة التكافؤ|النقطة التي تتكافأ عندها كميات المواد المتفاعلة وفق المعادلة الكيميائية",
            "الدليل|مادة يتغير لونها في مدى معين من الأس الهيدروجيني لتحديد نهاية المعايرة",
            "الاتزان الديناميكي|حالة تتساوى فيها سرعتا التفاعل الأمامي والعكسي مع استمرار حدوثهما",
            "ثابت الاتزان Kc|نسبة تراكيز النواتج إلى المتفاعلات عند الاتزان بعد رفع كل تركيز لأس معامله",
            "قاعدة لوشاتيليه|ينزاح النظام المتزن في الاتجاه الذي يقلل أثر التغير المفروض عليه",
            "الحمض وفق برونستد|مادة تمنح بروتونًا في تفاعل حمض-قاعدة",
            "القاعدة وفق برونستد|مادة تستقبل بروتونًا في تفاعل حمض-قاعدة",
            "الأس الهيدروجيني pH|مقياس يرتبط سلبًا باللوغاريتم العشري لتركيز أيون الهيدرونيوم",
            "حاصل الإذابة Ksp|ثابت اتزان يصف ذوبان مركب أيوني شحيح الذوبان في محلول مشبع",
            "تأثير الأيون المشترك|انخفاض ذوبانية إلكتروليت ضعيف الذوبان عند إضافة إلكتروليت يحتوي أيونًا مشتركًا",
            "الخلية الجلفانية|خلية تحول الطاقة الكيميائية الناتجة من تفاعل تلقائي إلى طاقة كهربية",
            "المصعد في الخلية الجلفانية|قطب تحدث عنده عملية الأكسدة ويكون سالبًا في الخلية الجلفانية",
            "المهبط في الخلية الجلفانية|قطب تحدث عنده عملية الاختزال ويكون موجبًا في الخلية الجلفانية",
            "القنطرة الملحية|تسمح بانتقال الأيونات للمحافظة على التعادل الكهربي وإكمال الدائرة",
            "جهد الاختزال القياسي|مقياس لميل نصف خلية إلى اكتساب الإلكترونات في الظروف القياسية",
            "التحليل الكهربي|استخدام تيار كهربي لإحداث تفاعل أكسدة واختزال غير تلقائي",
            "قانون فاراداي الأول|كتلة المادة المتكونة عند القطب تتناسب طرديًا مع كمية الكهرباء المارة",
            "التآكل|تلف الفلز تدريجيًا نتيجة تفاعلات كيميائية أو كهروكيميائية مع الوسط",
            "الألكانات|هيدروكربونات مشبعة تحتوي روابط أحادية بين ذرات الكربون",
            "الألكينات|هيدروكربونات غير مشبعة تحتوي رابطة ثنائية واحدة على الأقل بين ذرتي كربون",
            "الألكاينات|هيدروكربونات غير مشبعة تحتوي رابطة ثلاثية واحدة على الأقل بين ذرتي كربون",
            "البنزين|هيدروكربون عطري صيغته C6H6 وله حلقة ذات إلكترونات pi غير متمركزة",
            "الكحول|مركب عضوي يحتوي مجموعة هيدروكسيل مرتبطة بذرة كربون مشبعة",
            "الفينول|مركب ترتبط فيه مجموعة الهيدروكسيل مباشرة بحلقة عطرية",
            "الألدهيد|مركب عضوي يحتوي مجموعة كربونيل طرفية مرتبطة بذرة هيدروجين",
            "الكيتون|مركب يحتوي مجموعة كربونيل بين مجموعتين كربونيتين",
            "الحمض الكربوكسيلي|مركب عضوي يحتوي مجموعة الكربوكسيل COOH",
            "الإستر|مركب ينتج غالبًا من تفاعل حمض كربوكسيلي مع كحول مع خروج ماء",
            "المجموعة الوظيفية|ذرة أو مجموعة ذرات تحدد خواصًا وتفاعلات مميزة للمركب العضوي",
            "تفاعل الأسترة|تفاعل حمض كربوكسيلي مع كحول لتكوين إستر وماء",
            "البلمرة|اتحاد عدد كبير من الجزيئات الصغيرة لتكوين جزيء كبير ذي وحدات متكررة",
            "الأكسدة|فقد الإلكترونات أو زيادة عدد التأكسد",
            "الاختزال|اكتساب الإلكترونات أو انخفاض عدد التأكسد"
        ).map { it.split("|", limit = 2) }
        val mcq = concepts.mapIndexed { index, pair ->
            val distractors = listOf(1, 2, 3).map { offset ->
                concepts[(index + offset * 13) % concepts.size][1]
            }
            val answerIndex = index % 4
            val options = distractors.toMutableList().apply { add(answerIndex, pair[1]) }
            BankQuestion(
                id = "chem_concept_${(index + 1).toString().padStart(2, '0')}",
                grade = "الثالث الثانوي", system = "التعليم العام", track = "عام", subject = "الكيمياء",
                type = BankQuestionType.MCQ, prompt = "ما التعريف الأدق لمفهوم «${pair[0]}»؟",
                options = options, correctIndex = answerIndex, explanation = "${pair[0]}: ${pair[1]}.",
                sourceLabel = "تدريب مفاهيم كيميائية أصلي من إعداد التطبيق", sourceYear = "2026/2027"
            )
        }
        val essays = listOf(
            "اشرح المراحل الأساسية لاستخلاص الحديد من خام الهيماتيت في الفرن العالي.|يسخن الخام مع فحم الكوك والحجر الجيري. ينتج أول أكسيد الكربون الذي يختزل أكاسيد الحديد، ويتفاعل الحجر الجيري مع الشوائب مكونًا الخبث الذي ينفصل عن الحديد المنصهر.|دور فحم الكوك;اختزال أكسيد الحديد;دور الحجر الجيري والخبث",
            "فسر تعدد حالات التأكسد وتكوين المركبات الملونة في العناصر الانتقالية.|يرتبط تعدد حالات التأكسد بتقارب طاقات إلكترونات ns و(n−1)d، وترتبط ألوان كثير من مركباتها بانتقالات إلكترونية بين مستويات d مختلفة الطاقة.|تقارب الطاقات;تعدد حالات التأكسد;الانتقالات الإلكترونية",
            "صف خطوات تعيين تركيز حمض باستخدام محلول قاعدة معلوم التركيز.|تقاس كمية مناسبة من الحمض في دورق، ويضاف دليل مناسب، ثم تضاف القاعدة القياسية من السحاحة تدريجيًا حتى نقطة النهاية، وتسجل القراءة وتحسب كمية المادة من المعادلة الموزونة.|حجم معلوم;محلول قياسي ودليل;تحديد النهاية والحساب",
            "وضح الفرق بين التحليل النوعي والتحليل الكمي مع مثال لكل منهما.|النوعي يحدد هوية المادة أو الأيون مثل الكشف عن أيون الكلوريد، أما الكمي فيحدد مقدارها أو تركيزها مثل حساب تركيز محلول بالمعايرة.|تعريف النوعي;تعريف الكمي;مثال مناسب لكل منهما",
            "توقع أثر زيادة تركيز أحد المتفاعلات على موضع الاتزان وفق قاعدة لوشاتيليه.|ينزاح الاتزان في الاتجاه الذي يستهلك جزءًا من المتفاعل المضاف، إذا ثبتت بقية الظروف.|اتجاه الانزياح;استهلاك المادة المضافة;ربط الإجابة بالقاعدة",
            "قارن بين الحمض القوي والحمض الضعيف من حيث التأين في الماء.|الحمض القوي يتأين بدرجة كبيرة أو شبه تامة في الماء، بينما يتأين الحمض الضعيف جزئيًا وينشأ اتزان بين الجزيئات والأيونات.|درجة التأين;الاتزان في الضعيف;عدم الخلط بين القوة والتركيز",
            "اشرح وظيفة القنطرة الملحية في الخلية الجلفانية.|تكمل الدائرة الكهربية وتسمح بانتقال الأيونات للمحافظة على التعادل الكهربي في نصفي الخلية، مع الحد من اختلاط المحلولين مباشرة.|إكمال الدائرة;انتقال الأيونات;المحافظة على التعادل",
            "وضح الفرق بين الخلية الجلفانية وخلية التحليل الكهربي.|الخلية الجلفانية تحول تفاعلًا تلقائيًا إلى طاقة كهربية، أما خلية التحليل فتستخدم مصدرًا خارجيًا للتيار لإحداث تفاعل غير تلقائي.|تلقائية التفاعل;اتجاه تحويل الطاقة;مصدر التيار",
            "قارن بين الألكانات والألكينات والألكاينات من حيث نوع الروابط ودرجة التشبع.|الألكانات مشبعة بروابط أحادية، والألكينات تحتوي رابطة ثنائية، والألكاينات تحتوي رابطة ثلاثية؛ لذلك فالأخيران غير مشبعين.|الرابطة في الألكانات;الرابطة في الألكينات;الرابطة في الألكاينات",
            "ميز بين الألدهيد والكيتون والحمض الكربوكسيلي من خلال المجموعة الوظيفية.|الألدهيد يحتوي مجموعة كربونيل طرفية مرتبطة بهيدروجين، والكيتون يحتوي كربونيلًا بين مجموعتين كربونيتين، والحمض الكربوكسيلي يحتوي مجموعة COOH.|مجموعة الألدهيد;موضع كربونيل الكيتون;مجموعة الكربوكسيل"
        ).mapIndexed { index, row ->
            val parts = row.split("|", limit = 3)
            BankQuestion(
                id = "chem_concept_essay_${(index + 1).toString().padStart(2, '0')}",
                grade = "الثالث الثانوي", system = "التعليم العام", track = "عام", subject = "الكيمياء",
                type = BankQuestionType.ESSAY, prompt = parts[0], modelAnswer = parts[1],
                acceptedMethods = listOf("استخدام التعريف العلمي مع توضيح العلاقة أو المثال المناسب"),
                rubric = parts[2].split(";"),
                sourceLabel = "تدريب مقالي كيميائي أصلي من إعداد التطبيق", sourceYear = "2026/2027"
            )
        }
        val reverse = reverseConceptQuestions(concepts, "الكيمياء", "عام", "chem")
        val short = shortConceptEssays(concepts, "الكيمياء", "عام", "chem")
        return mcq.take(49) + reverse + essays.take(10) + short
    }

    private fun physicsConceptExpansion(): List<BankQuestion> {
        val concepts = listOf(
            "شدة التيار|معدل مرور الشحنة الكهربية خلال مقطع من موصل في وحدة الزمن",
            "فرق الجهد|الشغل المبذول لنقل وحدة الشحنة بين نقطتين",
            "المقاومة الكهربية|ممانعة الموصل لمرور التيار الكهربي",
            "قانون أوم|عند ثبوت درجة الحرارة تتناسب شدة التيار طرديًا مع فرق الجهد بين طرفي الموصل",
            "المقاومة النوعية|خاصية للمادة تحدد مقاومة موصل مصنوع منها مع مراعاة أبعاده",
            "التوصيل على التوالي|توصيل يمر فيه التيار نفسه في جميع المقاومات وتتوزع فيه فروق الجهد",
            "التوصيل على التوازي|توصيل يكون فيه فرق الجهد متساويًا على الفروع وتتوزع فيه شدة التيار",
            "القوة الدافعة الكهربية|الشغل الذي يبذله المصدر لنقل وحدة الشحنة خلاله",
            "المقاومة الداخلية|مقاومة داخل المصدر تؤثر في فرق الجهد الطرفي عند مرور التيار",
            "قانون كيرشوف الأول|مجموع التيارات الداخلة إلى نقطة تفرع يساوي مجموع التيارات الخارجة منها",
            "قانون كيرشوف الثاني|المجموع الجبري لفروق الجهد حول مسار مغلق يساوي صفرًا",
            "القدرة الكهربية|معدل تحويل أو استهلاك الطاقة الكهربية",
            "المجال المغناطيسي للتيار|المجال الذي ينشأ حول موصل يمر به تيار كهربي",
            "قاعدة قبضة اليد اليمنى|قاعدة لتحديد اتجاه المجال المغناطيسي حول سلك مستقيم يمر به تيار",
            "القوة المغناطيسية على سلك|قوة تؤثر في سلك يمر به تيار داخل مجال مغناطيسي",
            "القوة على شحنة متحركة|قوة مغناطيسية تؤثر في شحنة متحركة داخل مجال مغناطيسي",
            "عزم الازدواج على ملف|تأثير المجال المغناطيسي في ملف يمر به تيار فيسبب دورانًا",
            "الجلفانومتر|جهاز حساس للكشف عن التيارات الكهربية الصغيرة وقياسها",
            "الأميتر|جهاز يقيس شدة التيار ويوصل على التوالي ومقاومته صغيرة",
            "الفولتميتر|جهاز يقيس فرق الجهد ويوصل على التوازي ومقاومته كبيرة",
            "مجزئ التيار|مقاومة صغيرة توصل على التوازي مع الجلفانومتر لتحويله إلى أميتر",
            "مضاعف الجهد|مقاومة كبيرة توصل على التوالي مع الجلفانومتر لتحويله إلى فولتميتر",
            "الفيض المغناطيسي|مقياس لعدد خطوط المجال المغناطيسي التي تخترق سطحًا",
            "قانون فاراداي|القوة الدافعة المستحثة تتناسب مع المعدل الزمني لتغير الفيض المغناطيسي",
            "قاعدة لنز|اتجاه التيار المستحث يعارض التغير في الفيض الذي أدى إلى نشأته",
            "الحث الذاتي|نشأة قوة دافعة مستحثة في الملف نفسه عند تغير التيار المار به",
            "الحث المتبادل|نشأة قوة دافعة مستحثة في ملف بسبب تغير التيار في ملف مجاور",
            "المولد الكهربي|آلة تحول الطاقة الميكانيكية إلى طاقة كهربية بالحث الكهرومغناطيسي",
            "المحول الكهربي|جهاز يرفع أو يخفض جهد التيار المتردد بالحث المتبادل",
            "القيمة الفعالة للتيار|قيمة تيار متردد تعطي الأثر الحراري نفسه الذي يعطيه تيار مستمر مساوٍ لها",
            "المفاعلة الحثية|ممانعة الملف للتيار المتردد وتزداد بزيادة التردد",
            "المفاعلة السعوية|ممانعة المكثف للتيار المتردد وتقل بزيادة التردد",
            "الممانعة|الممانعة الكلية لدائرة تيار متردد وتجمع أثر المقاومة والمفاعلتين",
            "الرنين الكهربي|حالة تتساوى فيها المفاعلة الحثية والسعوية في دائرة RLC على التوالي",
            "عامل القدرة|نسبة القدرة الحقيقية إلى القدرة الظاهرية في دائرة التيار المتردد",
            "الفوتون|كمية منفصلة من الطاقة الكهرومغناطيسية ترتبط بتردد الإشعاع",
            "التأثير الكهروضوئي|انبعاث إلكترونات من سطح فلز عند سقوط ضوء ذي تردد مناسب",
            "دالة الشغل|أقل طاقة لازمة لتحرير إلكترون من سطح فلز",
            "التردد الحرج|أقل تردد للضوء يستطيع إحداث التأثير الكهروضوئي لفلز معين",
            "جهد الإيقاف|فرق الجهد اللازم لإيقاف أسرع الإلكترونات المنبعثة في التأثير الكهروضوئي",
            "طول موجة دي برولي|طول موجي مصاحب لجسيم متحرك ويتناسب عكسيًا مع كمية حركته",
            "الطيف الخطي|مجموعة خطوط منفصلة تنتج عن انتقالات إلكترونات الذرة بين مستويات طاقة محددة",
            "مستويات الطاقة الذرية|قيم محددة مسموح بها لطاقة الإلكترون في الذرة",
            "الانبعاث المستحث|إصدار فوتون نتيجة تحفيز ذرة مثارة بفوتون وارد مماثل",
            "التوزيع المعكوس للإشغال|حالة يزيد فيها عدد الذرات في مستوى طاقة أعلى على عددها في مستوى أدنى",
            "شبه الموصل المطعّم|شبه موصل أضيفت إليه شوائب محسوبة لتغيير تركيز حوامل الشحنة",
            "شبه الموصل من النوع n|شبه موصل مطعّم بشوائب مانحة وتكون الإلكترونات حوامل الأغلبية فيه",
            "شبه الموصل من النوع p|شبه موصل مطعّم بشوائب مستقبلة وتكون الفجوات حوامل الأغلبية فيه",
            "الدايود|عنصر شبه موصل يسمح بمرور التيار بسهولة أكبر في اتجاه التوصيل الأمامي",
            "بوابة AND|بوابة منطقية يكون خرجها واحدًا فقط عندما تكون جميع مداخلها واحدًا"
        ).map { it.split("|", limit = 2) }
        val mcq = concepts.mapIndexed { index, pair ->
            val distractors = listOf(1, 2, 3).map { offset ->
                concepts[(index + offset * 13) % concepts.size][1]
            }
            val answerIndex = index % 4
            val options = distractors.toMutableList().apply { add(answerIndex, pair[1]) }
            BankQuestion(
                id = "phy_concept_${(index + 1).toString().padStart(2, '0')}",
                grade = "الثالث الثانوي", system = "التعليم العام", track = "عام", subject = "الفيزياء",
                type = BankQuestionType.MCQ, prompt = "ما التعريف الأدق لمفهوم «${pair[0]}»؟",
                options = options, correctIndex = answerIndex, explanation = "${pair[0]}: ${pair[1]}.",
                sourceLabel = "تدريب مفاهيم فيزيائية أصلي من إعداد التطبيق", sourceYear = "2026/2027"
            )
        }
        val essays = listOf(
            "قارن بين توصيل المقاومات على التوالي والتوازي من حيث التيار وفرق الجهد والمقاومة المكافئة.|في التوالي يمر التيار نفسه وتتوزع فروق الجهد وتساوي المقاومة المكافئة مجموع المقاومات. في التوازي يتساوى فرق الجهد على الفروع وتتوزع التيارات وتكون مقلوبات المقاومة المكافئة مجموع مقلوبات المقاومات.|التيار في التوالي;الجهد في التوازي;العلاقة الصحيحة للمقاومة المكافئة",
            "اشرح تطبيق قانوني كيرشوف على دائرة متعددة الفروع.|يطبق القانون الأول عند نقاط التفرع بحفظ الشحنة، ويطبق القانون الثاني على المسارات المغلقة بحفظ الطاقة، مع اختيار اتجاهات التيارات والهبوط والارتفاع في الجهد بإشارات متسقة.|قانون العقدة;قانون الحلقة;الإشارات والتطبيق",
            "وضح العوامل التي تتوقف عليها القوة المؤثرة في سلك يمر به تيار داخل مجال مغناطيسي.|تتناسب القوة مع شدة التيار وطول الجزء الموجود في المجال وشدة المجال وجيب الزاوية بين اتجاه التيار والمجال.|العوامل المؤثرة;العلاقة الرياضية;حالة التوازي والتعامد",
            "اشرح كيف يحول الجلفانومتر إلى أميتر ثم إلى فولتميتر.|يحول إلى أميتر بتوصيل مقاومة صغيرة على التوازي معه، ويحول إلى فولتميتر بتوصيل مقاومة كبيرة على التوالي معه.|مجزئ تيار صغير;مضاعف جهد كبير;طريقة التوصيل",
            "فسر اتجاه التيار المستحث باستخدام قاعدة لنز وعلاقته بحفظ الطاقة.|يتخذ التيار المستحث اتجاهًا يجعل المجال الناتج عنه يعارض التغير في الفيض المسبب له؛ وبذلك لا تنشأ طاقة من العدم ويلزم بذل شغل عند زيادة الفيض.|اتجاه المعارضة;تغير الفيض;حفظ الطاقة",
            "قارن بين المحول الرافع والمحول الخافض للجهد.|في المحول الرافع يكون عدد لفات الثانوي أكبر من الابتدائي فيرتفع الجهد ويقل التيار تقريبًا، وفي الخافض يكون عدد لفات الثانوي أقل فينخفض الجهد ويزداد التيار تقريبًا مع إهمال الفقد.|نسبة اللفات;تغير الجهد;تغير التيار",
            "اشرح معنى الرنين في دائرة RLC على التوالي وأثره في الممانعة والتيار.|يحدث الرنين عندما تتساوى المفاعلتان الحثية والسعوية فتتلاشيان في المحصلة، وتصبح الممانعة مساوية للمقاومة وتبلغ شدة التيار قيمة عظمى.|تساوي المفاعلتين;الممانعة عند الرنين;التيار الأعظم",
            "كيف يفسر نموذج الفوتون وجود تردد حرج للتأثير الكهروضوئي؟|طاقة الفوتون تساوي ثابت بلانك مضروبًا في التردد. إذا كانت طاقته أقل من دالة الشغل لا يتحرر إلكترون مهما زادت شدة الضوء، ويبدأ الانبعاث عند التردد الحرج.|طاقة الفوتون;دالة الشغل;التردد الحرج",
            "وضح الشروط الأساسية للحصول على تضخيم ضوئي في الليزر.|يلزم وجود وسط فعال ومستويات طاقة مناسبة وتحقيق التوزيع المعكوس للإشغال، ثم حدوث انبعاث مستحث داخل تجويف بصري يعزز الفوتونات المتوافقة.|الوسط الفعال;الإشغال المعكوس;الانبعاث المستحث",
            "قارن بين شبه الموصل من النوع n والنوع p.|ينتج النوع n من تطعيم شبه الموصل بشائبة مانحة فتكون الإلكترونات حوامل الأغلبية، وينتج النوع p من شائبة مستقبلة فتكون الفجوات حوامل الأغلبية.|الشائبة المانحة;الشائبة المستقبلة;حوامل الأغلبية"
        ).mapIndexed { index, row ->
            val parts = row.split("|", limit = 3)
            BankQuestion(
                id = "phy_concept_essay_${(index + 1).toString().padStart(2, '0')}",
                grade = "الثالث الثانوي", system = "التعليم العام", track = "عام", subject = "الفيزياء",
                type = BankQuestionType.ESSAY, prompt = parts[0], modelAnswer = parts[1],
                acceptedMethods = listOf("استخدام المفهوم أو القانون مع تفسير فيزيائي واضح"),
                rubric = parts[2].split(";"),
                sourceLabel = "تدريب مقالي فيزيائي أصلي من إعداد التطبيق", sourceYear = "2026/2027"
            )
        }
        val reverse = reverseConceptQuestions(concepts, "الفيزياء", "عام", "phy")
        val short = shortConceptEssays(concepts, "الفيزياء", "عام", "phy")
        return mcq.take(49) + reverse + essays.take(10) + short
    }

    private fun biologyConceptExpansion(): List<BankQuestion> {
        val concepts = listOf(
            "الدعامة في النبات|وسائل تركيبية وفسيولوجية تساعد النبات على حفظ شكله ومقاومة الانحناء",
            "ضغط الامتلاء|ضغط محتويات الخلية على جدارها نتيجة دخول الماء أسموزيًا",
            "الهيكل العظمي|مجموعة العظام التي تدعم الجسم وتحمي أعضاءه وتساعد على الحركة",
            "الغضروف|نسيج ضام مرن يقلل الاحتكاك ويمتص الصدمات عند بعض المفاصل",
            "المفصل|موضع اتصال عظمتين أو أكثر ويسمح بدرجات مختلفة من الحركة",
            "العضلة الهيكلية|نسيج عضلي إرادي يرتبط غالبًا بالعظام ويسهم في الحركة",
            "الليفة العضلية|خلية عضلية طويلة تحتوي لييفات عضلية مسؤولة عن الانقباض",
            "الساركومير|الوحدة التركيبية والوظيفية المتكررة للانقباض في العضلة المخططة",
            "الأكتين|خيوط بروتينية رفيعة تنزلق بالنسبة إلى خيوط الميوسين أثناء الانقباض",
            "الميوسين|بروتين يكون خيوطًا سميكة وتتحرك رؤوسه لتوليد قوة الانقباض",
            "التنسيق الهرموني|تنظيم وظائف الجسم بواسطة هرمونات تنتقل إلى خلايا مستهدفة",
            "الغدة الصماء|غدة تفرز هرموناتها مباشرة إلى الدم دون قناة",
            "الغدة النخامية|غدة صماء تؤثر هرموناتها في نشاط عدد من الغدد والوظائف الأخرى",
            "الغدة الدرقية|غدة تفرز هرمونات تسهم في تنظيم معدل الأيض والنمو",
            "الغدة الكظرية|غدة تفرز هرمونات تشارك في الاستجابة للضغط وتنظيم الأملاح والأيض",
            "البنكرياس|عضو يحتوي جزءًا صماء يفرز الإنسولين والجلوكاجون لتنظيم سكر الدم",
            "الإنسولين|هرمون يخفض تركيز الجلوكوز في الدم بتعزيز دخوله إلى خلايا معينة وتخزينه",
            "الجلوكاجون|هرمون يرفع تركيز الجلوكوز في الدم بتحفيز تحريره من مخازنه",
            "التغذية الراجعة السالبة|آلية تنظيم تقلل الانحراف عن القيمة المرجعية وتعيد المتغير نحو الاتزان",
            "التكاثر في النباتات الزهرية|عملية تكوين أفراد جديدة عبر تكوين الأمشاج والتلقيح والإخصاب وتكوين البذور",
            "السداة|عضو التذكير في الزهرة ويتكون عادة من خيط ومتـك",
            "المتاع|عضو التأنيث في الزهرة ويشمل الميسم والقلم والمبيض",
            "التلقيح|انتقال حبوب اللقاح من المتك إلى الميسم",
            "الإخصاب في النبات الزهري|اتحاد الجاميت الذكري مع الخلية البيضية داخل البويضة",
            "البويضة النباتية|تركيب داخل المبيض يحتوي الكيس الجنيني ويتحول بعد الإخصاب إلى بذرة",
            "البذرة|تركيب يحتوي جنين النبات ومخزونًا غذائيًا وغلافًا واقيًا",
            "تكوين الحيوانات المنوية|عملية إنتاج الأمشاج الذكرية داخل الأنابيب المنوية",
            "تكوين البويضات|عملية تكوين الأمشاج الأنثوية في المبيض عبر مراحل نمو وانقسام",
            "الدورة الشهرية|تغيرات دورية في المبيض وبطانة الرحم تنظم الاستعداد لاحتمال الحمل",
            "المناعة الفطرية|دفاع غير نوعي يمثل خط الحماية الأول ضد مسببات المرض",
            "المناعة المكتسبة|استجابة مناعية نوعية تتكون بعد التعرض لمستضد وتمتاز بالذاكرة",
            "المستضد|مادة يتعرف إليها الجهاز المناعي وقد تحفز استجابة مناعية",
            "الجسم المضاد|بروتين مناعي يرتبط بمستضد محدد ويساعد على التعامل معه",
            "الخلايا الليمفاوية B|خلايا مناعية يمكن أن تتمايز إلى خلايا بلازمية منتجة للأجسام المضادة",
            "الخلايا الليمفاوية T|خلايا مناعية تشارك في تنظيم الاستجابة المناعية أو مهاجمة خلايا مصابة",
            "الخلية البلازمية|خلية متخصصة في إنتاج وإفراز كميات كبيرة من الأجسام المضادة",
            "الذاكرة المناعية|قدرة الجهاز المناعي على الاستجابة بسرعة أكبر عند التعرض اللاحق للمستضد",
            "اللقاح|مستحضر يهيئ الجهاز المناعي للتعرف على مستضد وتكوين ذاكرة مناعية",
            "DNA|حمض نووي يحمل معظم المعلومات الوراثية في الكائنات الحية",
            "النيوكليوتيدة|وحدة بناء الأحماض النووية وتتكون من سكر وفوسفات وقاعدة نيتروجينية",
            "التضاعف شبه المحافظ|تضاعف ينتج جزيئي DNA يحتوي كل منهما شريطًا قديمًا وآخر جديدًا",
            "RNA الرسول|نوع من RNA ينقل الشفرة من DNA إلى الريبوسوم",
            "RNA الناقل|نوع من RNA يحمل حمضًا أمينيًا إلى الريبوسوم ويطابق مضاد الشفرة مع كودون",
            "RNA الريبوسومي|نوع من RNA يدخل في تركيب الريبوسومات ويسهم في تخليق البروتين",
            "الشفرة الوراثية|نظام يحدد العلاقة بين كودونات mRNA والأحماض الأمينية",
            "النسخ|تكوين جزيء RNA اعتمادًا على أحد شريطي DNA قالبًا",
            "الترجمة|قراءة كودونات mRNA على الريبوسوم لتجميع الأحماض الأمينية في سلسلة بروتينية",
            "الطفرة|تغير في تسلسل المادة الوراثية قد يؤثر في ناتج الجين أو لا يؤثر",
            "الجينوم|المجموع الكامل للمادة الوراثية في الكائن الحي"
        ).map { it.split("|", limit = 2) }
        val mcq = concepts.mapIndexed { index, pair ->
            val distractors = listOf(1, 2, 3).map { offset ->
                concepts[(index + offset * 13) % concepts.size][1]
            }
            val answerIndex = index % 4
            val options = distractors.toMutableList().apply { add(answerIndex, pair[1]) }
            BankQuestion(
                id = "bio_concept_${(index + 1).toString().padStart(2, '0')}",
                grade = "الثالث الثانوي", system = "التعليم العام", track = "عام", subject = "الأحياء",
                type = BankQuestionType.MCQ, prompt = "ما التعريف الأدق لمفهوم «${pair[0]}»؟",
                options = options, correctIndex = answerIndex, explanation = "${pair[0]}: ${pair[1]}.",
                sourceLabel = "تدريب مفاهيم أحياء أصلي من إعداد التطبيق", sourceYear = "2026/2027"
            )
        }
        val essays = listOf(
            "قارن بين الدعامة التركيبية والدعامة الفسيولوجية في النبات.|تعتمد الدعامة التركيبية على تراكيب مثل الجدر السميكة والأنسجة الدعامية، بينما تنتج الدعامة الفسيولوجية من ضغط الامتلاء الناتج عن دخول الماء إلى الخلايا.|ذكر النوعين;مثال لكل نوع;توضيح آلية الدعم",
            "اشرح آلية انقباض العضلة الهيكلية وفق نظرية الخيوط المنزلقة.|ترتبط رؤوس الميوسين بالأكتين وتستخدم طاقة ATP لتسحب الخيوط الرفيعة نحو مركز الساركومير؛ فيقصر الساركومير دون أن تقصر خيوط الأكتين أو الميوسين نفسها.|تفاعل الأكتين والميوسين;دور ATP;قصر الساركومير",
            "وضح كيف يسهم الإنسولين والجلوكاجون في تنظيم سكر الدم.|يساعد الإنسولين على خفض سكر الدم بتعزيز دخول الجلوكوز إلى خلايا وتخزينه، بينما يرفع الجلوكاجون سكر الدم بتحفيز تحرير الجلوكوز من المخازن، ويعمل الهرمونان بتغذية راجعة.|أثر الإنسولين;أثر الجلوكاجون;التنظيم الراجع",
            "اشرح دور الغدة النخامية في التنسيق الهرموني مع ذكر مثال.|تفرز النخامية هرمونات تؤثر في غدد أو أنسجة مستهدفة؛ فبعض هرموناتها ينظم نشاط الدرقية أو الكظرية، وتخضع إفرازاتها لآليات تغذية راجعة.|هرمون نخامي;عضو مستهدف;مثال صحيح",
            "صف خطوات التكاثر الجنسي في النباتات الزهرية من التلقيح حتى تكوين البذرة.|تنتقل حبوب اللقاح إلى الميسم، وتنبت مكونة أنبوبة لقاح تصل إلى البويضة، ثم يحدث الإخصاب وتتطور البويضة إلى بذرة والمبيض غالبًا إلى ثمرة.|التلقيح;أنبوبة اللقاح والإخصاب;تكون البذرة",
            "قارن بين تكوين الحيوانات المنوية وتكوين البويضات.|كلاهما يتضمن انقسامًا اختزاليًا لتكوين خلايا أحادية المجموعة الكروموسومية، لكن تكوين الحيوانات المنوية ينتج عادة أربع خلايا وظيفية، بينما ينتج تكوين البويضات بويضة كبيرة وأجسامًا قطبية.|الانقسام الاختزالي;عدد النواتج;اختلاف توزيع السيتوبلازم",
            "قارن بين المناعة الفطرية والمناعة المكتسبة.|المناعة الفطرية سريعة وغير نوعية وتشمل الحواجز والخلايا البلعمية، أما المكتسبة فنوعية لمستضد معين وتشمل الخلايا B وT وتمتاز بتكوين ذاكرة مناعية.|السرعة والنوعية;مكونات كل نوع;الذاكرة",
            "اشرح كيف تعمل الأجسام المضادة في الاستجابة المناعية.|ترتبط الأجسام المضادة بمستضدات محددة، وقد تعادل السموم أو تمنع ارتباط الممرض بالخلايا أو تسهل التعرف عليه وابتلاعه بواسطة خلايا مناعية.|الارتباط النوعي;التعادل أو التكتل;تسهيل التخلص من الممرض",
            "وضح خطوات انتقال المعلومات الوراثية من DNA إلى بروتين.|ينسخ جزء من DNA إلى RNA رسول، ثم يرتبط mRNA بالريبوسوم وتقرأ كودوناته، ويحضر tRNA الأحماض الأمينية لتجميع سلسلة عديد الببتيد.|النسخ;دور mRNA والريبوسوم;دور tRNA والترجمة",
            "ناقش كيف يمكن أن تؤثر الطفرة في الصفة الوراثية.|قد تغير الطفرة كودونًا أو تنظيم التعبير الجيني، فتغير تركيب البروتين أو كميته، وقد تكون محايدة أو ضارة أو نافعة وفق موضعها وأثرها.|تغير DNA;الأثر في البروتين أو التعبير;اختلاف أثر الطفرات"
        ).mapIndexed { index, row ->
            val parts = row.split("|", limit = 3)
            BankQuestion(
                id = "bio_concept_essay_${(index + 1).toString().padStart(2, '0')}",
                grade = "الثالث الثانوي", system = "التعليم العام", track = "عام", subject = "الأحياء",
                type = BankQuestionType.ESSAY, prompt = parts[0], modelAnswer = parts[1],
                acceptedMethods = listOf("استخدام المصطلحات العلمية وربط الخطوات أو الوظائف"),
                rubric = parts[2].split(";"),
                sourceLabel = "تدريب مقالي أحياء أصلي من إعداد التطبيق", sourceYear = "2026/2027"
            )
        }
        val reverse = reverseConceptQuestions(concepts, "الأحياء", "عام", "bio")
        val short = shortConceptEssays(concepts, "الأحياء", "عام", "bio")
        return mcq.take(49) + reverse + essays.take(10) + short
    }

    private fun historyConceptExpansion(): List<BankQuestion> {
        val concepts = listOf(
            "الحملة الفرنسية على مصر|حملة عسكرية قادها نابليون بونابرت إلى مصر سنة 1798",
            "أهداف الحملة الفرنسية|سعت فرنسا إلى إضعاف النفوذ البريطاني وقطع طريقه إلى الهند وتعزيز نفوذها في الشرق",
            "المجمع العلمي المصري|مؤسسة أنشأها علماء الحملة لدراسة أحوال مصر ونشر المعارف والبحوث",
            "الديوان|مجلس استشاري ظهر في عهد الحملة وضم بعض الأعيان والعلماء المصريين",
            "ثورة القاهرة الأولى|مقاومة شعبية اندلعت ضد الوجود الفرنسي في القاهرة سنة 1798",
            "جلاء الحملة الفرنسية|انتهى الوجود العسكري الفرنسي في مصر بخروج القوات سنة 1801",
            "تولي محمد علي الحكم|تولى محمد علي حكم مصر سنة 1805 بعد صراع سياسي وشعبي",
            "مذبحة القلعة|حدثت سنة 1811 للتخلص من نفوذ المماليك العسكري والسياسي",
            "بناء الجيش الحديث|أنشأ محمد علي جيشًا نظاميًا حديثًا اعتمد على التجنيد والتدريب والتنظيم",
            "البعثات التعليمية|أرسل محمد علي بعثات إلى أوروبا لنقل العلوم والخبرات الحديثة",
            "مدارس محمد علي|أنشأ مدارس متخصصة لتوفير الكوادر اللازمة للجيش والإدارة والصناعة",
            "احتكار التجارة والزراعة|سياسة سيطر بها محمد علي على جانب كبير من الإنتاج والتجارة لتمويل مشروعات الدولة",
            "معاهدة لندن 1840|اتفاق دولي فرض قيودًا على قوة محمد علي وأعاد تنظيم وضع مصر داخل الدولة العثمانية",
            "عهد عباس الأول|اتسم بتقليص بعض مشروعات التحديث والبعثات مقارنة بعهد محمد علي",
            "عهد سعيد باشا|شهد إصدار امتياز حفر قناة السويس لفرديناند دي لسبس سنة 1854",
            "حفر قناة السويس|مشروع ربط البحر المتوسط بالبحر الأحمر وافتتحت القناة للملاحة سنة 1869",
            "الخديوي إسماعيل|ارتبط عهده بتوسيع مشروعات التحديث والعمران وزيادة الاقتراض الخارجي",
            "الرقابة الثنائية|نظام تدخلت بموجبه بريطانيا وفرنسا في الشؤون المالية المصرية",
            "الثورة العرابية|حركة عسكرية ووطنية في عهد الخديوي توفيق طالبت بإصلاحات ومشاركة أوسع للمصريين",
            "الاحتلال البريطاني لمصر|بدأ سنة 1882 بعد التدخل العسكري البريطاني وهزيمة القوات المصرية في التل الكبير",
            "حادثة دنشواي|واقعة سنة 1906 أثارت غضبًا واسعًا ضد سلطات الاحتلال البريطاني",
            "الحزب الوطني|حركة سياسية ارتبطت بمصطفى كامل ومناهضة الاحتلال والمطالبة بالجلاء",
            "ثورة 1919|حركة وطنية شعبية واسعة اندلعت عقب نفي سعد زغلول ورفاقه",
            "تصريح 28 فبراير 1922|أعلنت بريطانيا بموجبه إنهاء الحماية والاعتراف بمصر دولة مستقلة مع تحفظات",
            "دستور 1923|دستور أقر نظامًا نيابيًا وحدد مؤسسات الحكم والحقوق العامة",
            "معاهدة 1936|اتفاق نظم الوجود العسكري البريطاني في مصر في سياق العلاقات المصرية البريطانية",
            "ثورة 23 يوليو 1952|حركة قادها ضباط من الجيش أنهت النظام الملكي وأعلنت الجمهورية لاحقًا",
            "اتفاقية الجلاء|اتفاق أدى إلى إنهاء الوجود العسكري البريطاني في منطقة قناة السويس سنة 1954",
            "تأميم قناة السويس|قرار صدر سنة 1956 بنقل ملكية شركة قناة السويس إلى الدولة المصرية",
            "حركة التحرر العربي|جهود سياسية وشعبية في البلاد العربية لمقاومة السيطرة الأجنبية وتحقيق الاستقلال",
            "الخديوي توفيق|تولى حكم مصر سنة 1879 وارتبط عهده بتزايد التدخل الأوروبي ثم الثورة العرابية",
            "أحمد عرابي|قائد الحركة العرابية التي طالبت بإصلاحات عسكرية وسياسية في عهد الخديوي توفيق",
            "معركة التل الكبير|معركة سنة 1882 انتهت بهزيمة القوات المصرية ومهدت لفرض الاحتلال البريطاني",
            "مصطفى كامل|زعيم وطني وصحفي دعا إلى جلاء الاحتلال البريطاني عن مصر",
            "سعد زغلول|زعيم الحركة الوطنية ورئيس الوفد الذي ارتبط بثورة 1919",
            "الوفد المصري|حركة سياسية قادت جانبًا مهمًا من المطالبة بالاستقلال والدستور بعد الحرب العالمية الأولى",
            "الجامعة العربية|منظمة إقليمية تأسست سنة 1945 لتعزيز التعاون بين الدول العربية",
            "حرب فلسطين 1948|حرب ارتبطت بانتهاء الانتداب البريطاني وإعلان قيام إسرائيل ومشاركة جيوش عربية",
            "إعلان الجمهورية في مصر|أعلن النظام الجمهوري في مصر سنة 1953 بعد إنهاء الملكية",
            "اتفاقية الجلاء 1954|اتفاق نظم انسحاب القوات البريطانية من منطقة قناة السويس",
            "العدوان الثلاثي 1956|عدوان شنته بريطانيا وفرنسا وإسرائيل على مصر عقب تأميم قناة السويس",
            "حرب يونيو 1967|حرب أدت إلى احتلال إسرائيل أراضي عربية منها سيناء والضفة الغربية وقطاع غزة والجولان",
            "حرب أكتوبر 1973|حرب خاضتها مصر وسوريا ضد إسرائيل لاستعادة الأراضي العربية المحتلة",
            "معاهدة السلام المصرية الإسرائيلية 1979|معاهدة أنهت حالة الحرب بين مصر وإسرائيل ونظمت الانسحاب الإسرائيلي من سيناء",
            "ثورة 25 يناير 2011|حركة احتجاجية شعبية واسعة أدت إلى تنحي الرئيس حسني مبارك",
            "ثورة 30 يونيو 2013|احتجاجات شعبية واسعة أعقبها تغير سياسي في مصر",
            "الاستقلال في البلاد العربية|مسار سياسي تخلصت خلاله دول عربية من أشكال السيطرة الأجنبية",
            "القضية الفلسطينية|قضية سياسية وتاريخية تتعلق بحقوق الشعب الفلسطيني وأرضه وتقرير مصيره",
            "حركات التحرر الوطني|حركات سياسية وشعبية هدفت إلى إنهاء الاستعمار وتحقيق الاستقلال",
            "الخديوي توفيق|تولى حكم مصر سنة 1879 وارتبط عهده بتزايد التدخل الأوروبي ثم الثورة العرابية",
            "أحمد عرابي|قائد الحركة العرابية التي طالبت بإصلاحات عسكرية وسياسية في عهد الخديوي توفيق",
            "معركة التل الكبير|معركة سنة 1882 انتهت بهزيمة القوات المصرية ومهدت لفرض الاحتلال البريطاني",
            "مصطفى كامل|زعيم وطني وصحفي دعا إلى جلاء الاحتلال البريطاني عن مصر",
            "سعد زغلول|زعيم الحركة الوطنية ورئيس الوفد الذي ارتبط بثورة 1919",
            "الوفد المصري|حركة سياسية قادت جانبًا مهمًا من المطالبة بالاستقلال والدستور بعد الحرب العالمية الأولى",
            "الجامعة العربية|منظمة إقليمية تأسست سنة 1945 لتعزيز التعاون بين الدول العربية",
            "حرب فلسطين 1948|حرب ارتبطت بانتهاء الانتداب البريطاني وإعلان قيام إسرائيل ومشاركة جيوش عربية",
            "إعلان الجمهورية في مصر|أعلن النظام الجمهوري في مصر سنة 1953 بعد إنهاء الملكية",
            "اتفاقية الجلاء 1954|اتفاق نظم انسحاب القوات البريطانية من منطقة قناة السويس",
            "العدوان الثلاثي 1956|عدوان شنته بريطانيا وفرنسا وإسرائيل على مصر عقب تأميم قناة السويس",
            "حرب يونيو 1967|حرب أدت إلى احتلال إسرائيل أراضي عربية منها سيناء والضفة الغربية وقطاع غزة والجولان",
            "حرب أكتوبر 1973|حرب خاضتها مصر وسوريا ضد إسرائيل لاستعادة الأراضي العربية المحتلة",
            "معاهدة السلام المصرية الإسرائيلية 1979|معاهدة أنهت حالة الحرب بين مصر وإسرائيل ونظمت الانسحاب الإسرائيلي من سيناء",
            "ثورة 25 يناير 2011|حركة احتجاجية شعبية واسعة أدت إلى تنحي الرئيس حسني مبارك",
            "ثورة 30 يونيو 2013|احتجاجات شعبية واسعة أعقبها تغير سياسي في مصر",
            "الاستقلال في البلاد العربية|مسار سياسي تخلصت خلاله دول عربية من أشكال السيطرة الأجنبية",
            "القضية الفلسطينية|قضية سياسية وتاريخية تتعلق بحقوق الشعب الفلسطيني وأرضه وتقرير مصيره",
            "حركات التحرر الوطني|حركات سياسية وشعبية هدفت إلى إنهاء الاستعمار وتحقيق الاستقلال"
        ).map { it.split("|", limit = 2) }
        val mcq = concepts.mapIndexed { index, pair ->
            val distractors = listOf(1, 2, 3).map { offset ->
                concepts[(index + offset * 13) % concepts.size][1]
            }
            val answerIndex = index % 4
            val options = distractors.toMutableList().apply { add(answerIndex, pair[1]) }
            BankQuestion(
                id = "history_concept_${(index + 1).toString().padStart(2, '0')}",
                grade = "الثالث الثانوي", system = "التعليم العام", track = "أدبي", subject = "التاريخ",
                type = BankQuestionType.MCQ, prompt = "ما التعريف الأدق لمفهوم «${pair[0]}»؟",
                options = options, correctIndex = answerIndex, explanation = "${pair[0]}: ${pair[1]}.",
                sourceLabel = "تدريب مفاهيم تاريخية أصلي من إعداد التطبيق", sourceYear = "2026/2027"
            )
        }
        val essays = listOf(
            "حلل أهم أهداف الحملة الفرنسية على مصر ونتائجها.|استهدفت الحملة إضعاف المصالح البريطانية في الشرق وتوسيع النفوذ الفرنسي. وأسهمت في إثارة مقاومة المصريين، كما صاحبتها دراسات علمية، لكنها انتهت بخروج القوات الفرنسية سنة 1801.|هدف استراتيجي;المقاومة المصرية;النتائج والنهاية",
            "وضح مظاهر بناء الدولة الحديثة في عهد محمد علي.|اهتم محمد علي ببناء جيش نظامي، وإنشاء المدارس والبعثات، وتطوير بعض الصناعات والزراعة والإدارة، واستخدم موارد الدولة لتمويل هذه المشروعات.|الجيش;التعليم والبعثات;الإدارة والاقتصاد",
            "اشرح أثر الامتيازات الأجنبية والديون في زيادة التدخل الأوروبي في مصر.|أدت الديون وتزايد الالتزامات المالية إلى فرض رقابة أوروبية على مالية مصر، ثم اتسع التدخل في شؤونها السياسية، بما أضعف استقلال القرار المصري ومهد للاحتلال.|تراكم الديون;الرقابة المالية;التدخل السياسي",
            "ناقش أسباب الثورة العرابية وأبرز مطالبها.|ارتبطت الثورة بالتذمر من التمييز داخل الجيش والتدخل الأجنبي والأزمة السياسية، وطالبت بإصلاح الجيش وتوسيع المشاركة النيابية وتحقيق العدالة.|الأسباب العسكرية;التدخل الأجنبي;المطالب السياسية",
            "وضح أثر الاحتلال البريطاني في الحياة السياسية المصرية.|فرض الاحتلال سيطرة فعلية على القرار، وواجه الحركة الوطنية، لكنه أسهم أيضًا في تنامي المقاومة السياسية والصحفية والشعبية المطالبة بالجلاء.|السيطرة على القرار;مقاومة الاحتلال;المطالبة بالجلاء",
            "اشرح أهمية ثورة 1919 في تطور الحركة الوطنية.|اتسعت المشاركة الشعبية من فئات متعددة، وبرزت قيادة الوفد، وأصبحت المطالبة بالاستقلال والدستور والحياة النيابية محورًا للحركة الوطنية.|اتساع المشاركة;دور الوفد;مطالب الاستقلال والدستور",
            "قارن بين تصريح 28 فبراير 1922 ودستور 1923.|أنهى التصريح الحماية البريطانية مع بقاء تحفظات بريطانية، بينما نظم دستور 1923 مؤسسات الحكم والعلاقة بين السلطات والحقوق في إطار نظام نيابي.|مضمون التصريح;وظيفة الدستور;التمييز بينهما",
            "وضح دوافع وأهمية معاهدة 1936 في تاريخ مصر الحديث.|جاءت في سياق التفاوض على تنظيم الوجود البريطاني والعلاقات بين البلدين، وأثرت في وضع القوات البريطانية وفي مسار الحركة الوطنية نحو الجلاء.|السياق;تنظيم الوجود العسكري;الأثر السياسي",
            "اشرح أبرز التحولات السياسية التي أعقبت ثورة 23 يوليو 1952.|انتهى النظام الملكي وأعلنت الجمهورية، وبدأت تغييرات في بنية الحكم والإصلاح الاجتماعي والاقتصادي، وتغيرت توجهات السياسة الخارجية.|نهاية الملكية;إعلان الجمهورية;التحولات الداخلية والخارجية",
            "ناقش أثر تأميم قناة السويس في السياسة المصرية والعلاقات الدولية.|أكد القرار سيادة مصر على القناة ومواردها، وأثار أزمة دولية سنة 1956، وأصبح رمزًا للاستقلال الوطني والتحكم في مورد استراتيجي.|السيادة الوطنية;الأهمية الاقتصادية;الأزمة الدولية"
        ).mapIndexed { index, row ->
            val parts = row.split("|", limit = 3)
            BankQuestion(
                id = "history_concept_essay_${(index + 1).toString().padStart(2, '0')}",
                grade = "الثالث الثانوي", system = "التعليم العام", track = "أدبي", subject = "التاريخ",
                type = BankQuestionType.ESSAY, prompt = parts[0], modelAnswer = parts[1],
                acceptedMethods = listOf("الاستدلال بالمفهوم التاريخي وربط الأسباب بالنتائج"),
                rubric = parts[2].split(";"),
                sourceLabel = "تدريب مقالي تاريخي أصلي من إعداد التطبيق", sourceYear = "2026/2027"
            )
        }
        val reverse = reverseConceptQuestions(concepts, "التاريخ", "أدبي", "history")
        val short = shortConceptEssays(concepts, "التاريخ", "أدبي", "history")
        return mcq.take(49) + reverse + essays.take(10) + short
    }

    private fun geographyConceptExpansion(): List<BankQuestion> {
        val concepts = listOf(
            "الجغرافيا السياسية|فرع يدرس أثر المكان والموارد والسكان في قوة الدولة وعلاقاتها",
            "الدولة|وحدة سياسية ذات شعب وإقليم وسلطة حاكمة وسيادة",
            "الإقليم|المساحة التي تمارس الدولة سلطتها عليها بما يشمل اليابس والمياه والمجال الجوي وفق القانون",
            "السيادة|السلطة العليا للدولة على إقليمها واستقلال قرارها الداخلي والخارجي",
            "الحدود السياسية|خطوط تفصل بين أقاليم الدول وتحدد نطاق السيادة",
            "الموقع الفلكي|تحديد موقع الدولة بالنسبة إلى دوائر العرض وخطوط الطول",
            "الموقع الجغرافي|موضع الدولة بالنسبة إلى البحار والدول والممرات والأقاليم المحيطة",
            "الموقع الاستراتيجي|موقع يمنح الدولة أهمية بسبب إشرافه على طرق أو ممرات أو مناطق مؤثرة",
            "المياه الإقليمية|حزام بحري ملاصق لساحل الدولة تمارس عليه سيادتها وفق القانون الدولي",
            "المجال الجوي|الحيز الجوي الواقع فوق إقليم الدولة ومياهها الإقليمية",
            "المقومات الطبيعية|عناصر مثل الموقع والمساحة والتضاريس والمناخ والموارد",
            "المقومات البشرية|عناصر مثل السكان والعمالة والتعليم والمهارات والتنظيم",
            "القوة الاقتصادية للدولة|قدرتها على الإنتاج والتجارة وتوفير الموارد والتأثير الاقتصادي",
            "القوة العسكرية|قدرة الدولة على حماية أمنها ومصالحها باستخدام مؤسساتها الدفاعية",
            "القوة السياسية|قدرة الدولة على اتخاذ القرار والتأثير في العلاقات الداخلية والدولية",
            "شكل الدولة|الهيئة المكانية لإقليم الدولة وما قد تسببه من آثار في الاتصال والإدارة",
            "المساحة|امتداد إقليم الدولة وقد يؤثر في الموارد والدفاع والإدارة",
            "الكثافة السكانية|عدد السكان بالنسبة إلى وحدة المساحة",
            "التوزيع السكاني|كيفية انتشار السكان وتباين كثافتهم بين أجزاء الدولة",
            "العاصمة|مدينة تضم عادة مؤسسات الحكم والإدارة المركزية للدولة",
            "النظام السياسي|مجموعة المؤسسات والقواعد التي تنظم ممارسة السلطة في الدولة",
            "النظام البرلماني|نظام تكون فيه الحكومة مسؤولة سياسيًا أمام البرلمان وفق قواعد دستورية",
            "النظام الرئاسي|نظام يجمع فيه الرئيس صفة رئيس الدولة ورئيس السلطة التنفيذية وفق الدستور",
            "النظام الانتخابي|القواعد التي تنظم اختيار ممثلي الشعب أو شاغلي المناصب العامة",
            "الحدود الطبيعية|حدود تتبع معالم طبيعية مثل الأنهار والجبال والبحار",
            "الحدود الهندسية|حدود ترسم غالبًا وفق خطوط مستقيمة أو إحداثيات",
            "النزاع الحدودي|خلاف بين دولتين أو أكثر حول مسار الحدود أو السيادة على منطقة",
            "التكتل الاقتصادي|اتفاق بين دول لتعزيز التعاون التجاري والاقتصادي وتقليل بعض القيود",
            "الحلف العسكري|اتفاق بين دول للتعاون في شؤون الدفاع والأمن",
            "العلاقات الدولية|التفاعلات السياسية والاقتصادية والثقافية بين الدول والجهات الدولية",
            "المنظمة الدولية|كيان تنشئه دول أو جهات باتفاق لتحقيق أهداف مشتركة",
            "الأمم المتحدة|منظمة دولية تأسست سنة 1945 لتعزيز السلم والتعاون الدوليين",
            "الاستعمار|سيطرة دولة على شعب أو إقليم آخر واستغلال موارده أو توجيه شؤونه",
            "الاستقلال الوطني|تحرر الدولة من السيطرة الأجنبية وممارسة حقها في تقرير شؤونها",
            "الأمن القومي|قدرة الدولة على حماية كيانها ومصالحها ومجتمعها من التهديدات",
            "الممرات البحرية|مسارات مائية ذات أهمية لحركة التجارة والنقل البحري",
            "الموارد الطبيعية|مواد ومصادر موجودة في البيئة ويمكن أن تسهم في النشاط الاقتصادي",
            "التنمية البشرية|توسيع قدرات الإنسان وفرصه في التعليم والصحة ومستوى المعيشة",
            "التنمية المستدامة|تنمية تلبي احتياجات الحاضر دون الإضرار بقدرة الأجيال القادمة",
            "العولمة|تزايد الترابط والتبادل بين المجتمعات والاقتصادات عبر العالم",
            "التوازن الدولي|حالة توزيع نسبي للقوة بين أطراف دولية بما يحد من هيمنة طرف واحد",
            "الدبلوماسية|إدارة العلاقات الدولية والتفاوض بالوسائل السياسية",
            "المعاهدة الدولية|اتفاق مكتوب بين أشخاص القانون الدولي تحكمه قواعد القانون الدولي",
            "المنطقة الاقتصادية الخالصة|منطقة بحرية للدولة الساحلية حقوق سيادية محددة في مواردها وفق القانون الدولي",
            "المياه الداخلية|مياه تقع إلى جهة البر من خط الأساس البحري وتخضع لسيادة الدولة",
            "التكامل الاقتصادي|عملية توثيق التعاون بين اقتصادات الدول وإزالة بعض الحواجز فيما بينها",
            "الحرب الباردة|تنافس سياسي واستراتيجي طويل بين قوتين عظميين دون مواجهة عسكرية شاملة مباشرة",
            "النظام العالمي|مجموعة القواعد والمؤسسات وتوزيع القوى التي تنظم العلاقات الدولية",
            "تقرير المصير|حق الشعوب في اختيار وضعها السياسي وتقرير مسارها"
        ).map { it.split("|", limit = 2) }
        val mcq = concepts.mapIndexed { index, pair ->
            val distractors = listOf(1, 2, 3).map { offset ->
                concepts[(index + offset * 13) % concepts.size][1]
            }
            val answerIndex = index % 4
            val options = distractors.toMutableList().apply { add(answerIndex, pair[1]) }
            BankQuestion(
                id = "geo_concept_${(index + 1).toString().padStart(2, '0')}",
                grade = "الثالث الثانوي", system = "التعليم العام", track = "أدبي", subject = "الجغرافيا",
                type = BankQuestionType.MCQ, prompt = "ما التعريف الأدق لمفهوم «${pair[0]}»؟",
                options = options, correctIndex = answerIndex, explanation = "${pair[0]}: ${pair[1]}.",
                sourceLabel = "تدريب مفاهيم جغرافية أصلي من إعداد التطبيق", sourceYear = "2026/2027"
            )
        }
        val essays = listOf(
            "اشرح المقومات الأساسية التي تقوم عليها الدولة في الجغرافيا السياسية.|تقوم الدولة على شعب مستقر وإقليم محدد وسلطة حاكمة تمارس السيادة. وتؤثر المقومات الطبيعية والبشرية والاقتصادية في قوتها وقدرتها على أداء وظائفها.|الشعب;الإقليم;السلطة والسيادة",
            "حلل أثر الموقع الجغرافي والاستراتيجي في قوة الدولة.|قد يمنح الموقع الدولة اتصالًا بطرق التجارة والممرات البحرية أو يجعلها قريبة من مراكز النشاط، لكنه قد يعرضها أيضًا لضغوط أو تنافس؛ ويتوقف الأثر على الإدارة والبنية الأساسية والعلاقات.|فرص الموقع;المخاطر;دور الإدارة والعلاقات",
            "قارن بين الحدود الطبيعية والحدود الهندسية مع مثال توضيحي.|تتبع الحدود الطبيعية معالم مثل الأنهار والجبال، بينما ترسم الحدود الهندسية وفق خطوط أو إحداثيات. ولكل نوع مزايا وصعوبات في التحديد والإدارة.|تعريف الطبيعي;تعريف الهندسي;مثال أو أثر",
            "وضح كيف تؤثر المقومات البشرية في قوة الدولة.|يسهم حجم السكان وتوزيعهم ومستوى التعليم والمهارات والصحة والتنظيم في توفير العمالة والقدرة الإنتاجية والدفاعية، وقد تتحول الزيادة السكانية إلى تحد إذا غابت الخدمات والفرص.|السكان;التعليم والمهارات;الفرص والتحديات",
            "ناقش أهمية التكتلات الاقتصادية للدول الأعضاء.|توسع الأسواق وتزيد فرص التجارة والاستثمار والتفاوض الجماعي، لكنها تتطلب تنسيق السياسات وقد تفرض على الأعضاء التزامات مشتركة.|توسيع الأسواق;التجارة والاستثمار;التنسيق والالتزامات",
            "قارن بين التكتل الاقتصادي والحلف العسكري.|يستهدف التكتل الاقتصادي تنسيق المصالح التجارية والتنموية، بينما يركز الحلف العسكري على التعاون الدفاعي والأمني. ويختلف مجال الالتزامات والآليات بينهما.|الهدف الاقتصادي;الهدف الدفاعي;اختلاف الالتزامات",
            "اشرح دور الحدود السياسية في تنظيم العلاقات بين الدول.|تحدد الحدود نطاق السيادة والاختصاص القانوني، وتنظم الحركة والتجارة والأمن، وقد تصبح موضع خلاف إذا لم تكن واضحة أو متفقًا عليها.|تحديد السيادة;تنظيم الحركة;إمكان نشوء النزاعات",
            "وضح دور المنظمات الدولية في العلاقات الدولية.|توفر المنظمات الدولية أطرًا للتفاوض والتعاون ووضع قواعد مشتركة وتنسيق الجهود في قضايا مثل السلم والصحة والتنمية، مع اعتماد فاعليتها على تعاون الدول.|التفاوض;القواعد والتنسيق;اعتماد الفاعلية على الدول",
            "ناقش العلاقة بين الأمن القومي والتنمية المستدامة.|يساعد الأمن والاستقرار على تنفيذ خطط التنمية، بينما تعزز التنمية المستدامة قدرة المجتمع على مواجهة المخاطر بتوفير الموارد والفرص وتقليل أوجه الضعف.|الاستقرار;الموارد والفرص;العلاقة المتبادلة",
            "اشرح مفهوم النظام العالمي وأثر توزيع القوة في العلاقات الدولية.|يتشكل النظام العالمي من المؤسسات والقواعد وتوزيع القوة بين الأطراف الدولية. ويؤثر توزيع القوة في التحالفات والتفاوض وفرص التعاون أو التنافس.|المؤسسات والقواعد;توزيع القوة;التعاون والتنافس"
        ).mapIndexed { index, row ->
            val parts = row.split("|", limit = 3)
            BankQuestion(
                id = "geo_concept_essay_${(index + 1).toString().padStart(2, '0')}",
                grade = "الثالث الثانوي", system = "التعليم العام", track = "أدبي", subject = "الجغرافيا",
                type = BankQuestionType.ESSAY, prompt = parts[0], modelAnswer = parts[1],
                acceptedMethods = listOf("استخدام المصطلح الجغرافي وربطه بمثال أو أثر"),
                rubric = parts[2].split(";"),
                sourceLabel = "تدريب مقالي جغرافي أصلي من إعداد التطبيق", sourceYear = "2026/2027"
            )
        }
        val reverse = reverseConceptQuestions(concepts, "الجغرافيا", "أدبي", "geo")
        val short = shortConceptEssays(concepts, "الجغرافيا", "أدبي", "geo")
        return mcq.take(49) + reverse + essays.take(10) + short
    }

    private fun statisticsConceptExpansion(): List<BankQuestion> {
        val concepts = listOf(
            "الارتباط|مقياس يصف اتجاه وقوة العلاقة بين متغيرين",
            "معامل الارتباط|قيمة عددية تلخص قوة واتجاه الارتباط الخطي وتتراوح عادة بين -1 و+1",
            "الارتباط الموجب|علاقة يميل فيها المتغيران إلى الزيادة أو النقصان معًا",
            "الارتباط السالب|علاقة يميل فيها أحد المتغيرين إلى الزيادة عندما ينقص الآخر",
            "الارتباط الصفري|عدم وجود ارتباط خطي بين المتغيرين ولا يعني بالضرورة انعدام كل علاقة",
            "الانحدار|أسلوب إحصائي لبناء علاقة تقديرية بين متغير تابع ومتغير أو أكثر",
            "خط الانحدار|خط يمثل أفضل تقدير خطي للعلاقة بين المتغيرين وفق معيار المربعات الصغرى",
            "المتغير المستقل|متغير يستخدم في نموذج الانحدار لتفسير أو تقدير تغير متغير آخر",
            "المتغير التابع|متغير يراد تفسيره أو التنبؤ بقيمه في نموذج الانحدار",
            "الاستقراء الإحصائي|استخدام بيانات عينة لاستخلاص نتائج عن مجتمع إحصائي",
            "مخطط الساق والأوراق|تمثيل يحافظ على القيم الأصلية ويعرضها في مجموعات بحسب أرقامها",
            "الساق|الجزء الأول من القيمة في مخطط الساق والأوراق ويمثل عادة الأرقام الأعلى مرتبة",
            "الورقة|الرقم الأخير الذي يكمل القيمة في مخطط الساق والأوراق",
            "الربيع الأول|القيمة التي يقع أسفلها نحو ربع البيانات بعد ترتيبها",
            "الربيع الثاني|الوسيط الذي يقسم البيانات المرتبة إلى نصفين",
            "الربيع الثالث|القيمة التي يقع أسفلها نحو ثلاثة أرباع البيانات بعد ترتيبها",
            "المدى الربيعي|الفرق بين الربيع الثالث والربيع الأول ويقيس انتشار النصف الأوسط من البيانات",
            "نصف المدى الربيعي|نصف الفرق بين الربيعين الثالث والأول",
            "القيمة المتطرفة|قيمة بعيدة بصورة ملحوظة عن معظم القيم في مجموعة البيانات",
            "فضاء العينة|مجموعة جميع النواتج الممكنة لتجربة عشوائية",
            "الحدث|مجموعة جزئية من فضاء العينة",
            "الاحتمال|عدد بين صفر وواحد يصف مدى إمكانية وقوع حدث وفق نموذج احتمالي",
            "الاحتمال الشرطي|احتمال وقوع حدث مع العلم بوقوع حدث آخر",
            "الأحداث المستقلة|أحداث لا يغير وقوع أحدها احتمال وقوع الآخر",
            "الأحداث المتنافية|أحداث لا يمكن أن تقع معًا في التجربة نفسها",
            "المتغير العشوائي|دالة تربط كل ناتج في تجربة عشوائية بقيمة عددية",
            "المتغير العشوائي المتقطع|متغير عشوائي يأخذ عددًا منتهيًا أو قابلًا للعد من القيم",
            "التوزيع الاحتمالي|جدول أو قاعدة تحدد احتمالات القيم الممكنة لمتغير عشوائي",
            "القيمة المتوقعة|المتوسط النظري لقيم المتغير العشوائي موزونة باحتمالاتها",
            "تباين المتغير العشوائي|مقياس يصف متوسط مربع ابتعاد القيم عن القيمة المتوقعة",
            "التوزيع الطبيعي|توزيع احتمالي مستمر متماثل جرسي الشكل تحدده قيمتا المتوسط والانحراف المعياري",
            "التوزيع المعياري الطبيعي|توزيع طبيعي متوسطه صفر وانحرافه المعياري واحد",
            "الدرجة المعيارية|عدد الانحرافات المعيارية التي تبعد بها قيمة عن المتوسط",
            "التقدير النقطي|استخدام قيمة واحدة من العينة لتقدير معلمة المجتمع",
            "فترة الثقة|مدى محسوب من بيانات العينة بطريقة ترتبط بمستوى ثقة محدد لمعلمة المجتمع",
            "مستوى الثقة|نسبة التغطية طويلة الأجل لطريقة بناء فترات الثقة عند تكرار أخذ العينات",
            "المعلمة|قيمة عددية تصف خاصية في المجتمع الإحصائي",
            "الإحصاء العيني|قيمة محسوبة من بيانات العينة وتستخدم لتقدير معلمة المجتمع",
            "الاحتمال المكمل|احتمال عدم وقوع الحدث ويساوي واحدًا ناقص احتمال وقوعه",
            "قاعدة الجمع|قاعدة لحساب احتمال اتحاد حدثين مع مراعاة احتمال تقاطعهما",
            "قاعدة الضرب|قاعدة لحساب احتمال وقوع حدثين معًا باستخدام الاحتمال الشرطي",
            "التكرار النسبي|نسبة تكرار فئة إلى مجموع التكرارات",
            "التكرار التراكمي|مجموع التكرارات حتى فئة معينة بعد ترتيب الفئات",
            "الوسيط|القيمة التي تقع في منتصف البيانات بعد ترتيبها",
            "المنوال|القيمة الأكثر تكرارًا في مجموعة البيانات",
            "المتوسط الحسابي|مجموع القيم مقسومًا على عددها",
            "الانحراف المعياري|الجذر التربيعي للتباين ويقيس التشتت بوحدة البيانات",
            "التنبؤ الإحصائي|تقدير قيمة مستقبلية أو غير معروفة باستخدام نموذج مبني على بيانات",
            "الخطأ المعياري|مقياس لتشتت توزيع إحصاء العينة من عينة إلى أخرى",
            "العينة العشوائية|عينة تختار وفق آلية عشوائية تقلل تحيز الاختيار"
        ).map { it.split("|", limit = 2) }
        val mcq = concepts.mapIndexed { index, pair ->
            val distractors = listOf(1, 2, 3).map { offset ->
                concepts[(index + offset * 13) % concepts.size][1]
            }
            val answerIndex = index % 4
            val options = distractors.toMutableList().apply { add(answerIndex, pair[1]) }
            BankQuestion(
                id = "stats_concept_${(index + 1).toString().padStart(2, '0')}",
                grade = "الثالث الثانوي", system = "التعليم العام", track = "أدبي", subject = "الإحصاء",
                type = BankQuestionType.MCQ, prompt = "ما التعريف الأدق لمفهوم «${pair[0]}»؟",
                options = options, correctIndex = answerIndex, explanation = "${pair[0]}: ${pair[1]}.",
                sourceLabel = "تدريب مفاهيم إحصائية أصلي من إعداد التطبيق", sourceYear = "2026/2027"
            )
        }
        val essays = listOf(
            "اشرح الفرق بين الارتباط والانحدار ولماذا لا يثبت الارتباط السببية.|يقيس الارتباط اتجاه وقوة العلاقة بين متغيرين، بينما يبني الانحدار نموذجًا لتقدير متغير من آخر. ولا يثبت الارتباط السببية لاحتمال وجود عوامل ثالثة أو اتجاه عكسي.|تعريف الارتباط;وظيفة الانحدار;عدم استنتاج السببية",
            "وضح كيفية تفسير إشارة وقيمة معامل الارتباط.|الإشارة الموجبة تعني علاقة طردية والسالبة علاقة عكسية، وكلما اقتربت القيمة المطلقة من واحد كان الارتباط الخطي أقوى، أما القرب من الصفر فيشير إلى ضعف الارتباط الخطي.|تفسير الإشارة;القيمة المطلقة;حدود التفسير",
            "اشرح كيفية قراءة مخطط الساق والأوراق.|تقرأ كل قيمة بضم الساق إلى الورقة وفق المفتاح المحدد، وتساعد الصورة على معرفة ترتيب البيانات وتكراراتها ومدى انتشارها مع الاحتفاظ بالقيم الأصلية.|قراءة المفتاح;تركيب القيمة;استخلاص التوزيع",
            "وضح كيفية إيجاد الربيعات والمدى الربيعي لمجموعة بيانات.|ترتب البيانات تصاعديًا، ويحدد الوسيط ثم وسيط النصف الأدنى والنصف الأعلى وفق طريقة المنهج، وبعدها يحسب المدى الربيعي بطرح الربيع الأول من الثالث.|ترتيب البيانات;تحديد الربيعين;حساب الفرق",
            "قارن بين المدى والمدى الربيعي في قياس التشتت.|المدى يساوي الفرق بين أكبر وأصغر قيمة ويتأثر بالقيمتين الطرفيتين، أما المدى الربيعي فيقيس انتشار النصف الأوسط من البيانات ويكون أقل تأثرًا بالقيم المتطرفة.|تعريف المدى;تعريف المدى الربيعي;أثر القيم المتطرفة",
            "اشرح قاعدة الاحتمال الشرطي مع بيان معناها.|احتمال A بشرط وقوع B يساوي احتمال تقاطع A وB مقسومًا على احتمال B متى كان احتمال B غير صفر. وهو يعيد حساب الاحتمال بعد توافر معلومة جديدة.|صيغة القاعدة;شرط المقام;التفسير",
            "كيف تختبر استقلال حدثين باستخدام الاحتمالات؟|يكون الحدثان مستقلين إذا كان احتمال تقاطعهما يساوي حاصل ضرب احتماليهما، أو إذا لم يتغير احتمال أحدهما عند العلم بوقوع الآخر.|شرط الاستقلال;العلاقة الرياضية;التفسير",
            "اشرح كيفية حساب القيمة المتوقعة والتباين لمتغير عشوائي متقطع.|تحسب القيمة المتوقعة بجمع حاصل ضرب كل قيمة في احتمالها، ثم يحسب التباين بجمع مربعات انحراف القيم عن المتوسط موزونة باحتمالاتها.|حاصل الضرب بالقيم والاحتمالات;المتوسط;التباين",
            "وضح خصائص التوزيع الطبيعي ودور الدرجة المعيارية.|التوزيع الطبيعي متماثل حول المتوسط وتحدد درجة انتشاره قيمة الانحراف المعياري. وتحول الدرجة المعيارية القيمة إلى عدد انحرافات معيارية عن المتوسط.|التماثل;المتوسط والانحراف;تفسير الدرجة المعيارية",
            "اشرح معنى فترة الثقة ومستوى الثقة دون الخلط بينهما.|فترة الثقة مدى يحسب من عينة لتقدير معلمة المجتمع، أما مستوى الثقة فيصف أداء طريقة بناء الفترات على المدى الطويل عند تكرار أخذ عينات بالطريقة نفسها.|تعريف الفترة;تعريف المستوى;التفسير طويل الأجل"
        ).mapIndexed { index, row ->
            val parts = row.split("|", limit = 3)
            BankQuestion(
                id = "stats_concept_essay_${(index + 1).toString().padStart(2, '0')}",
                grade = "الثالث الثانوي", system = "التعليم العام", track = "أدبي", subject = "الإحصاء",
                type = BankQuestionType.ESSAY, prompt = parts[0], modelAnswer = parts[1],
                acceptedMethods = listOf("تعريف المصطلح وتوضيح استخدامه أو تفسيره"),
                rubric = parts[2].split(";"),
                sourceLabel = "تدريب مقالي إحصائي أصلي من إعداد التطبيق", sourceYear = "2026/2027"
            )
        }
        val reverse = reverseConceptQuestions(concepts, "الإحصاء", "أدبي", "stats")
        val short = shortConceptEssays(concepts, "الإحصاء", "أدبي", "stats")
        return mcq.take(49) + reverse + essays.take(10) + short
    }

    private fun mathematicsExpansion(): List<BankQuestion> {
        fun mc(id: String, prompt: String, options: List<String>, answer: Int, why: String) =
            BankQuestion(id,"الثالث الثانوي","التعليم العام","علمي رياضة","الرياضيات",BankQuestionType.MCQ,
                prompt,options,answer,why,sourceLabel="تدريب أصلي وفق موضوعات المنهج 2026/2027",sourceYear="2026/2027")
        fun essay(id: String, prompt: String, answer: String, methods: List<String>, rubric: List<String>) =
            BankQuestion(id,"الثالث الثانوي","التعليم العام","علمي رياضة","الرياضيات",BankQuestionType.ESSAY,
                prompt,modelAnswer=answer,acceptedMethods=methods,rubric=rubric,
                sourceLabel="تدريب مقالي أصلي وفق موضوعات المنهج 2026/2027",sourceYear="2026/2027")
        return listOf(
            mc("math_m03","ما معامل س² في مفكوك (١ + ٢س)⁴؟",listOf("٨","١٢","٢٤","٣٢"),2,"الحد المطلوب معاملُه هو C(4,2)×2² = 6×4 = 24."),
            mc("math_m04","ما معامل س³ في مفكوك (٢ + س)⁵؟",listOf("٤٠","٦٠","٨٠","١٢٠"),2,"الحد العام C(5,3)×2²×س³، فيكون المعامل 10×8 = 80."),
            mc("math_m05","كم عدد حدود مفكوك (س + ٢)⁶ بعد التبسيط؟",listOf("٦","٧","٨","١٢"),1,"مفكوك القوة الصحيحة الموجبة n يحتوي n+1 حدًا؛ أي 7 حدود."),
            mc("math_m06","في مفكوك (س + ١/س)⁶، ما معامل الحد الأوسط؟",listOf("٦","١٥","٢٠","٣٠"),2,"الحد الأوسط هو الحد الرابع، ومعامله C(6,3)=20."),
            mc("math_m07","إذا كان الحد العام T(r+1)=C(n,r)a^(n-r)b^r، فما قيمة r للحد الخامس؟",listOf("٣","٤","٥","٦"),1,"ترقيم الحد يبدأ من r=0؛ لذلك الحد الخامس يقابله r=4."),
            mc("math_m08","ما قيمة |٣ + ٤ت|؟",listOf("٣","٤","٥","٧"),2,"مقياس العدد المركب يساوي √(3²+4²)=5."),
            mc("math_m09","إذا كان z=−1+ت، ففي أي ربع تقع صورته في مستوى أرجاند؟",listOf("الأول","الثاني","الثالث","الرابع"),1,"الجزء الحقيقي سالب والتخيلي موجب، إذن يقع في الربع الثاني."),
            mc("math_m10","ما السعة الموجبة الرئيسية للعدد ١ + ت؟",listOf("π/6","π/4","π/3","π/2"),1,"الجزءان متساويان وموجبان، لذا السعة π/4."),
            mc("math_m11","ما الصورة المثلثية للعدد ٢( cos θ + ت sin θ ) مرفوعًا للقوة الثالثة؟",listOf("٢(cos 3θ + ت sin 3θ)","٦(cos 3θ + ت sin 3θ)","٨(cos 3θ + ت sin 3θ)","٨(cos θ + ت sin θ)"),2,"بنظرية ديموافر تُرفع قيمة المقياس للقوة: 2³=8، وتُضرب السعة في 3."),
            mc("math_m12","ما الجذور التكعيبية للواحد الصحيح من حيث عددها؟",listOf("جذر واحد","جذران","ثلاثة جذور","أربعة جذور"),2,"للمعادلة z³=1 ثلاثة جذور مركبة متميزة."),
            mc("math_m13","إذا كان z₁=٢+ت و z₂=١−٣ت، فما z₁+z₂؟",listOf("٣−٢ت","١+٤ت","٣+٤ت","١−٢ت"),0,"نجمع الجزأين الحقيقيين والتخيليين: (2+1)+(1−3)ت=3−2ت."),
            mc("math_m14","ما قيمة (١+ت)(١−ت)؟",listOf("٠","١","٢","٢ت"),2,"باستخدام فرق المربعين: 1−ت²=1−(−1)=2."),
            mc("math_m15","إذا كان z عددًا مركبًا، فإن z×مرافق(z) يساوي:",listOf("عددًا تخيليًا صرفًا","مربع المقياس","سعة العدد","سالب المقياس"),1,"حاصل ضرب العدد في مرافقه يساوي |z|²."),
            mc("math_m16","المسافة بين النقطتين (١،٢،٢) و(٤،٦،٢) في الفراغ تساوي:",listOf("٣","٤","٥","٦"),2,"المسافة √((4−1)²+(6−2)²+(2−2)²)=√25=5."),
            mc("math_m17","إذا كان أ=(١،٢،٣) وب=(٢،٠،−١)، فما أ·ب؟",listOf("−١","٠","١","٥"),0,"الضرب القياسي =1×2+2×0+3×(−1)=−1."),
            mc("math_m18","إذا كان متجهان غير صفريين حاصل ضربهما القياسي صفرًا، فهما:",listOf("متوازيان","متعامدان","متساويان","متعاكسا الاتجاه بالضرورة"),1,"انعدام الضرب القياسي يعني أن جيب تمام الزاوية صفر؛ فالزاوية 90°."),
            mc("math_m19","ما طول المتجه (٢،−٣،٦)؟",listOf("٥","٦","٧","√٤٩"),2,"الطول √(4+9+36)=√49=7."),
            mc("math_m20","إذا كان أ×ب=متجه الصفر لمتجهين غير صفريين، فهذا يعني أنهما:",listOf("متعامدان","متوازيان","متساويا الطول","متعامدان ومتساويا الطول"),1,"انعدام الضرب الاتجاهي يعني أن المتجهين متوازيان أو متعاكسا الاتجاه."),
            mc("math_m21","أي مما يأتي يمثل متجه وحدة في اتجاه (٣،٠،٤)؟",listOf("(٣/٥،٠،٤/٥)","(٣،٠،٤)","(٤/٥،٠،٣/٥)","(١/٣،٠،١/٤)"),0,"طول المتجه 5؛ نقسم مركباته على 5."),
            mc("math_m22","إذا كانت أ=(١،٠،٠) وب=(٠،١،٠)، فإن أ×ب يساوي:",listOf("(٠،٠،١)","(٠،٠،−١)","(١،١،٠)","(١،٠،٠)"),0,"بحسب قاعدة اليد اليمنى، متجه الوحدة الأول × الثاني = الثالث."),
            mc("math_m23","المعادلة x=1+2t, y=3−t, z=4+t تمثل:",listOf("مستوى","مستقيمًا في الفراغ","دائرة","قطعًا مخروطيًا"),1,"المعادلات البارامترية الخطية في متغير واحد تمثل مستقيمًا."),
            mc("math_m24","متجه اتجاه المستقيم x=2+3t, y=1−t, z=5+4t هو:",listOf("(٢،١،٥)","(٣،−١،٤)","(٣،١،٤)","(٢،−١،٤)"),1,"متجه الاتجاه هو معاملات t في المعادلات البارامترية."),
            mc("math_m25","المستوى 2x−y+3z=7 متجه عموده على المستوى هو:",listOf("(٢،−١،٣)","(٢،١،٣)","(٧،٠،٠)","(١،٢،٣)"),0,"معاملات x وy وz تكوّن متجهًا عموديًا على المستوى."),
            mc("math_m26","إذا كان مستقيمان في الفراغ متوازيين، فإن متجهي اتجاههما:",listOf("متعامدان","متناسبان","متساويان دائمًا في نقطة البداية","متعامدان على كل مستوى"),1,"توازي المستقيمين يعني تناسب متجهي الاتجاه."),
            mc("math_m27","المسافة بين النقطة (٠،٠،٠) والمستوى 3x+4y=10 تساوي:",listOf("١","٢","٥","١٠"),1,"المسافة = |−10|/√(3²+4²)=10/5=2."),
            mc("math_m28","إذا كان x²+y²+z²=25، فإن السطح يمثل:",listOf("مستوى","كرة مركزها الأصل ونصف قطرها ٥","مستقيمًا","أسطوانة نصف قطرها ٥"),1,"هذه معادلة كرة مركزها (0,0,0) ونصف قطرها √25=5."),
            mc("math_m29","إذا كانت y=x² و x=t، فإن dy/dx تساوي:",listOf("t","٢t","t²","٢"),1,"بالتفاضل البارامتري: dy/dt=2t و dx/dt=1، إذن dy/dx=2t."),
            mc("math_m30","إذا كان x²+y²=25، فإن dy/dx يساوي:",listOf("x/y","−x/y","−y/x","y/x"),1,"بالتفاضل الضمني: 2x+2y y′=0، ومنه y′=−x/y."),
            mc("math_m31","المشتقة الثانية للدالة f(x)=x⁴ هي:",listOf("٤x³","١٢x²","٢٤x","٢٤x²"),1,"المشتقة الأولى 4x³ والثانية 12x²."),
            mc("math_m32","مشتقة e^(3x) تساوي:",listOf("e^(3x)","3e^(3x)","3x e^(3x)","e^x"),1,"باستخدام قاعدة السلسلة، مشتقة الأس 3x تساوي 3."),
            mc("math_m33","مشتقة ln(5x) بالنسبة إلى x (عندما x>0) تساوي:",listOf("٥","١/x","٥/x","ln 5"),1,"مشتقة ln(5x)=5/(5x)=1/x."),
            mc("math_m34","إذا كانت s=t²+3t، فإن السرعة ds/dt عند t=2 تساوي:",listOf("٥","٦","٧","٨"),2,"ds/dt=2t+3؛ وعند t=2 تساوي 7."),
            mc("math_m35","إذا كانت f′(x)>0 على فترة، فإن f تكون على هذه الفترة:",listOf("متناقصة","متزايدة","ثابتة","غير معرفة"),1,"إيجابية المشتقة تعني أن الدالة متزايدة على الفترة."),
            mc("math_m36","النقاط الحرجة للدالة قد تتحقق عندما:",listOf("f(x)=0 فقط","f′(x)=0 أو المشتقة غير موجودة مع وجود الدالة","f′(x)=1 فقط","x=0 فقط"),1,"النقطة الحرجة تقع في مجال الدالة حيث المشتقة صفر أو غير موجودة."),
            mc("math_m37","إذا تغيرت إشارة f′ من موجبة إلى سالبة عند x=a، فإن f لها عند a:",listOf("قيمة صغرى محلية","قيمة عظمى محلية","نقطة عدم اتصال","لا شيء بالضرورة"),1,"الانتقال من التزايد إلى التناقص يدل على عظمى محلية."),
            mc("math_m38","ميل المماس لمنحنى y=f(x) عند x=a يساوي:",listOf("f(a)","f′(a)","f″(a)","a"),1,"المشتقة الأولى عند النقطة تمثل ميل المماس."),
            mc("math_m39","إذا كان f″(x)>0 على فترة، فالمنحنى يكون مقعرًا لأعلى على تلك الفترة.",listOf("صحيح","خطأ","يتوقف على f(0)","يتوقف على قيمة التكامل"),0,"إيجابية المشتقة الثانية تعني تقعر المنحنى لأعلى."),
            mc("math_m40","ما قيمة ∫ 3x² dx؟",listOf("x³ + C","6x + C","3x³ + C","x² + C"),0,"عكس قاعدة القوة: ∫3x² dx=x³+C."),
            mc("math_m41","ما قيمة ∫ e^x dx؟",listOf("e^x + C","xe^x + C","ln|x| + C","e^(x+1) + C"),0,"مشتقة e^x هي e^x، لذلك تكامله e^x+C."),
            mc("math_m42","ما قيمة ∫ من 0 إلى 2 لـ x dx؟",listOf("١","٢","٣","٤"),1,"[x²/2] من 0 إلى 2 =2."),
            mc("math_m43","إذا كانت F′(x)=f(x)، فإن ∫ من a إلى b f(x)dx تساوي:",listOf("F(a)+F(b)","F(b)−F(a)","f(b)−f(a)","F(a)−F(b) دائمًا"),1,"هذه هي النظرية الأساسية للتكامل المحدد."),
            mc("math_m44","تكامل ∫ 1/x dx (على مجال لا يمر بالصفر) يساوي:",listOf("x²/2 + C","ln|x| + C","1/x² + C","e^x + C"),1,"مشتقة ln|x| تساوي 1/x."),
            mc("math_m45","إذا كانت المساحة المحصورة أسفل محور x وفوق المنحنى سالبة بالتكامل المحدد، فإن المساحة الهندسية تساوي:",listOf("التكامل السالب كما هو","القيمة المطلقة للتكامل","صفرًا دائمًا","ضعف التكامل"),1,"المساحة الهندسية موجبة، لذلك نأخذ القيمة المطلقة أو نقسم عند نقاط التقاطع."),
            mc("math_m46","ما مشتقة sin x؟",listOf("cos x","−cos x","sin x","−sin x"),0,"مشتقة جا س هي جتا س."),
            mc("math_m47","ما مشتقة cos x؟",listOf("sin x","−sin x","cos x","−cos x"),1,"مشتقة جتا س هي −جا س."),
            mc("math_m48","ما قيمة ∫ 2x( x²+1 )⁴ dx؟",listOf("(x²+1)⁵/5 + C","(x²+1)⁴/4 + C","2(x²+1)⁵ + C","x²(x²+1)⁴ + C"),0,"بالتعويض u=x²+1 وdu=2x dx، فيكون التكامل u⁴ du=u⁵/5+C."),
            mc("math_m49","إذا كانت f′(x)=0 لكل x في فترة متصلة، فإن f على هذه الفترة:",listOf("ثابتة","متزايدة دائمًا","متناقصة دائمًا","تساوي صفرًا بالضرورة"),0,"انعدام المشتقة على فترة يعني أن الدالة ثابتة عليها."),
            mc("math_m50","إذا كانت y=ln(x²+1)، فإن y′ تساوي:",listOf("1/(x²+1)","2x/(x²+1)","2/(x²+1)","ln(2x)"),1,"قاعدة السلسلة: مشتقة ln(u)=u′/u، حيث u=x²+1."),
            mc("math_m51","ما قيمة ∫ cos x dx؟",listOf("sin x + C","−sin x + C","cos x + C","−cos x + C"),0,"لأن مشتقة sin x هي cos x، فإن تكامل cos x هو sin x + C."),
            essay("math_e03","أوجد الحد الذي يحتوي على س³ في مفكوك (٢ + س)⁵ موضحًا استخدام الحد العام.","الحد العام T(r+1)=C(5,r)2^(5-r)س^r. بوضع r=3 نحصل على 80س³.",listOf("استخدام صيغة الحد العام","تحديد r=3","حساب C(5,3)×2²=80"),listOf("صيغة الحد العام صحيحة","اختيار رتبة الحد الصحيحة","حساب المعامل النهائي")),
            essay("math_e04","أوجد الحد الأوسط في مفكوك (س + ١/س)⁶.","عدد الحدود سبعة، فالحد الأوسط الرابع، ومعامله C(6,3)=20، والأس يساوي صفرًا؛ إذن الحد الأوسط 20.",listOf("تحديد عدد الحدود","تحديد الحد الرابع","استخدام معاملات ذات الحدين"),listOf("تحديد موضع الحد الأوسط","حساب المعامل","تحديد أس س")),
            essay("math_e05","اكتب العدد المركب ١ + ت في الصورة المثلثية.","المقياس √2 والسعة π/4؛ إذن z=√2(cos(π/4)+ت sin(π/4)).",listOf("حساب المقياس","تحديد السعة من الربع الأول","كتابة الصورة المثلثية"),listOf("المقياس صحيح","السعة والربع صحيحان","الصورة المثلثية مكتملة")),
            essay("math_e06","باستخدام نظرية ديموافر، أوجد (cos θ + ت sin θ)⁴.","حسب نظرية ديموافر يساوي cos(4θ)+ت sin(4θ).",listOf("ذكر نظرية ديموافر","رفع المقياس للقوة الرابعة","ضرب السعة في أربعة"),listOf("تطبيق النظرية","معالجة المقياس","معالجة السعة")),
            essay("math_e07","تحقق من أن جذور المعادلة z³=1 ثلاثة، واذكر صيغتها العامة.","الجذور هي cos(2kπ/3)+ت sin(2kπ/3)، حيث k=0,1,2؛ وهي ثلاثة جذور متميزة.",listOf("تحويل الواحد إلى صورة مثلثية","استخدام صيغة الجذور النونية","اختيار k=0,1,2"),listOf("الصيغة العامة صحيحة","عدد الجذور ثلاثة","الجذور متميزة")),
            essay("math_e08","أوجد المسافة بين النقطتين أ(١،٢،٢)، ب(٤،٦،٢) في الفراغ.","المسافة=√((4−1)²+(6−2)²+(2−2)²)=√25=5 وحدات.",listOf("كتابة قانون المسافة ثلاثي الأبعاد","التعويض الصحيح","تبسيط الجذر"),listOf("القانون صحيح","التعويض صحيح","الناتج والوحدة صحيحان")),
            essay("math_e09","احسب الضرب القياسي للمتجهين أ=(١،٢،٣)، ب=(٢،٠،−١)، واستنتج نوع الزاوية.","أ·ب=2+0−3=−1؛ ولأن الناتج سالب فالزاوية بين المتجهين منفرجة.",listOf("ضرب المركبات المناظرة","جمع النواتج","استنتاج نوع الزاوية من الإشارة"),listOf("حساب الضرب القياسي","الناتج −1","الاستنتاج أن الزاوية منفرجة")),
            essay("math_e10","أوجد متجه الوحدة في اتجاه المتجه (٣،٠،٤).","طول المتجه 5؛ متجه الوحدة=(3/5،0،4/5).",listOf("حساب طول المتجه","قسمة كل مركبة على الطول"),listOf("حساب الطول","قسمة المركبات","كتابة متجه الوحدة")),
            essay("math_e11","اكتب معادلة المستوى المار بالنقطة (١،٠،٢) ومتجه عموده (٢،−١،٣).","2(x−1)−(y−0)+3(z−2)=0، وبالتبسيط 2x−y+3z−8=0.",listOf("استخدام معادلة المستوى بنقطة ومتجه عمودي","التعويض بالنقطة","تبسيط المعادلة"),listOf("الصيغة صحيحة","التعويض صحيح","المعادلة المبسطة صحيحة")),
            essay("math_e12","أوجد dy/dx ضمنيًا إذا كان x²+y²=25.","بالتفاضل: 2x+2y(dy/dx)=0؛ إذن dy/dx=−x/y، حيث y لا يساوي صفرًا.",listOf("تفاضل الطرفين","استخدام قاعدة السلسلة مع y","عزل dy/dx"),listOf("تفاضل x² صحيح","تفاضل y² صحيح","الناتج النهائي صحيح")),
            essay("math_e13","إذا كان x=t²+1 و y=t³، فأوجد dy/dx بدلالة t.","dy/dt=3t² و dx/dt=2t؛ لذلك dy/dx=3t/2 عندما t لا يساوي صفرًا.",listOf("اشتقاق x بالنسبة إلى t","اشتقاق y بالنسبة إلى t","قسمة dy/dt على dx/dt"),listOf("المشتقتان صحيحتان","استخدام النسبة البارامترية","الناتج مع شرط المجال")),
            essay("math_e14","أوجد المشتقة الثانية للدالة f(x)=x⁴−3x²+2.","f′(x)=4x³−6x، ثم f″(x)=12x²−6.",listOf("إيجاد المشتقة الأولى","اشتقاق الناتج مرة ثانية"),listOf("المشتقة الأولى صحيحة","المشتقة الثانية صحيحة")),
            essay("math_e15","أوجد مشتقة الدالة y=e^(2x)+ln x.","y′=2e^(2x)+1/x، مع x>0.",listOf("استخدام قاعدة السلسلة للأسية","استخدام مشتقة اللوغاريتم الطبيعي","جمع الناتجين"),listOf("مشتقة الحد الأسي","مشتقة ln x","الناتج وشروط المجال")),
            essay("math_e16","جسم يتحرك بحيث s=t²+4t. أوجد سرعته اللحظية عند t=3.","v=ds/dt=2t+4؛ وعند t=3 تكون السرعة 10 وحدات طول لكل وحدة زمن.",listOf("اشتقاق الإزاحة بالنسبة للزمن","التعويض عن t=3","ذكر وحدة السرعة المناسبة"),listOf("اشتقاق صحيح","تعويض صحيح","قيمة ووحدة صحيحتان")),
            essay("math_e17","حدد فترات التزايد والتناقص للدالة f(x)=x²−4x+1.","f′=2x−4؛ سالبة عندما x<2 وموجبة عندما x>2؛ إذن تتناقص على (−∞,2) وتتزايد على (2,∞).",listOf("إيجاد المشتقة","حل المتباينة f′<0","حل المتباينة f′>0"),listOf("المشتقة صحيحة","فترة التناقص صحيحة","فترة التزايد صحيحة")),
            essay("math_e18","أوجد القيمة الصغرى المحلية للدالة f(x)=x²−6x+8.","f′=2x−6=0 عند x=3، وf″=2>0؛ إذن صغرى محلية وقيمتها f(3)=−1.",listOf("إيجاد النقطة الحرجة","اختبار المشتقة الثانية","حساب قيمة الدالة"),listOf("النقطة الحرجة x=3","اختبار الصغرى صحيح","القيمة −1 صحيحة")),
            essay("math_e19","أوجد ∫(3x²−4x+2)dx.","التكامل = x³−2x²+2x+C.",listOf("تكامل كل حد على حدة","إضافة ثابت التكامل"),listOf("تكامل الحد الأول","تكامل الحد الثاني والثالث","إضافة C")),
            essay("math_e20","احسب ∫ من 0 إلى 2 لـ (2x+1) dx.","المكامل x²+x؛ بالتعويض من 0 إلى 2 نحصل على (4+2)−0=6.",listOf("إيجاد المكامل","التعويض بالحد الأعلى","طرح قيمة الحد الأدنى"),listOf("المكامل صحيح","التعويض العلوي صحيح","الناتج النهائي 6")),
            essay("math_e21","احسب المساحة المحصورة تحت المنحنى y=x بين x=0 وx=3 ومحور x.","المساحة=∫₀³ x dx=[x²/2]₀³=9/2 وحدة مربعة.",listOf("تحديد التكامل المحدد للمساحة","إيجاد المكامل","التعويض بالحدود"),listOf("حدود التكامل صحيحة","المكامل صحيح","المساحة موجبة والناتج صحيح"))
,
            mc("math_m52","ما معامل س⁴ في مفكوك (١+س)⁸؟",listOf("٥٦","٧٠","٨٤","١١٢"),1,"المعامل يساوي C(8,4)=70."),
            mc("math_m53","ما قيمة مرافق العدد المركب ٣−٤ت؟",listOf("٣+٤ت","−٣+٤ت","−٣−٤ت","٤+٣ت"),0,"المرافق يغير إشارة الجزء التخيلي فقط."),
            mc("math_m54","ما مقياس العدد المركب −√3+ت؟",listOf("١","٢","√3","٤"),1,"المقياس = √((−√3)²+1²)=√4=2."),
            mc("math_m55","ما السعة الموجبة الرئيسية للعدد −√3+ت؟",listOf("π/6","π/3","5π/6","7π/6"),2,"العدد في الربع الثاني وزاوية المرجع π/6؛ إذن السعة 5π/6."),
            mc("math_m56","كم عدد الجذور الرابعة المتميزة للعدد ١؟",listOf("٢","٣","٤","٥"),2,"للمعادلة z⁴=1 أربعة جذور مركبة متميزة."),
            mc("math_m57","إذا كان أ=(٢،−١،٣)، ب=(١،٤،−٢)، فإن أ·ب يساوي:",listOf("−٨","−٤","٤","٨"),0,"أ·ب=2×1+(−1)×4+3×(−2)=−8."),
            mc("math_m58","إذا كان المتجهان غير الصفريين أ وب متعامدين، فإن:",listOf("أ·ب=0","أ×ب=0","|أ|=|ب|","أ=ب"),0,"شرط التعامد هو انعدام الضرب القياسي."),
            mc("math_m59","طول المتجه (٢،−٣،٦) يساوي:",listOf("٥","٦","٧","٨"),2,"الطول = √(4+9+36)=√49=7."),
            mc("math_m60","معادلة مستقيم يمر بالنقطة (١،٢،٣) وموازٍ للمتجه (٢،−١،٤) يمكن كتابتها:",listOf("س=١+٢ل، ص=٢−ل، ع=٣+٤ل","س=٢+ل، ص=١−٢ل، ع=٤+٣ل","س=١−٢ل، ص=٢+ل، ع=٣−٤ل","س=٢ل، ص=−ل، ع=٤ل"),0,"نضيف مضاعفًا للمتجه الاتجاهي إلى متجه موضع النقطة."),
            mc("math_m61","إذا كان المستوى عموده (٢،−١،٣) ويمر بالنقطة (١،٠،٢)، فمعادلته:",listOf("٢س−ص+٣ع−٨=٠","٢س+ص+٣ع−٨=٠","س−٢ص+٣ع−٨=٠","٢س−ص−٣ع+٨=٠"),0,"نستخدم 2(x−1)−(y−0)+3(z−2)=0 ثم نبسط."),
            mc("math_m62","إذا كان x²+xy+y²=7، فإن dy/dx يساوي:",listOf("−(2x+y)/(x+2y)","(2x+y)/(x+2y)","−(x+2y)/(2x+y)","−2x−y"),0,"بالتفاضل الضمني: 2x+y+x y′+2y y′=0."),
            mc("math_m63","مشتقة ln(3x²+1) تساوي:",listOf("6x/(3x²+1)","1/(3x²+1)","6x ln(3x²+1)","3/(3x²+1)"),0,"نطبق قاعدة السلسلة: مشتقة ln(u)=u′/u."),
            mc("math_m64","إذا كان x=t³ و y=t²+1، فإن dy/dx يساوي:",listOf("2/(3t)","3t/2","2t/3","3t²/2"),0,"dy/dt=2t وdx/dt=3t²؛ النسبة تساوي 2/(3t)."),
            mc("math_m65","إذا كانت f′(x)=3x²−12x، فإن النقاط الحرجة تتحقق عند:",listOf("x=0 أو x=4","x=−4 أو x=0","x=2 فقط","x=3 فقط"),0,"نحل 3x(x−4)=0 فنحصل على 0 و4."),
            mc("math_m66","إذا كانت f″(a)<0 وكانت f′(a)=0، فإن النقطة a تمثل غالبًا:",listOf("قيمة عظمى محلية","قيمة صغرى محلية","نقطة انعطاف بالضرورة","نقطة عدم اتصال"),0,"سلبية المشتقة الثانية عند نقطة حرجة تدل على عظمى محلية."),
            mc("math_m67","ما قيمة ∫(4x³−2x)dx؟",listOf("x⁴−x²+C","12x²−2+C","x⁴−2x²+C","4x⁴−x²+C"),0,"نكامل كل حد باستخدام قاعدة القوة."),
            mc("math_m68","ما قيمة ∫ sin(2x) dx؟",listOf("−cos(2x)/2+C","cos(2x)/2+C","−2cos(2x)+C","sin(2x)/2+C"),0,"بالتعويض u=2x يكون التكامل −cos(2x)/2+C."),
            mc("math_m69","قيمة ∫ من 1 إلى 3 لـ 2x dx تساوي:",listOf("٤","٦","٨","٩"),2,"المكامل x²؛ إذن 9−1=8."),
            mc("math_m70","إذا كانت السرعة v(t)=6t−2، فإن الإزاحة من t=0 إلى t=2 تساوي:",listOf("٨","١٠","١٢","١٤"),0,"الإزاحة = ∫₀²(6t−2)dt=[3t²−2t]₀²=8، لذلك الخيار الصحيح ٨."),
            mc("math_m71","إذا كانت f′(x)=0 عند x=a وتغيرت إشارة f′ من سالبة إلى موجبة، فإن f لها عند a:",listOf("قيمة صغرى محلية","قيمة عظمى محلية","لا توجد قيمة قصوى","نقطة عدم اتصال"),0,"الانتقال من التناقص إلى التزايد يدل على صغرى محلية."),
            essay("math_e22","أوجد الحد الذي يحتوي على س⁴ في مفكوك (١+٢س)⁷.","الحد العام C(7,r)(1)^(7−r)(2س)^r. عند r=4 يكون المعامل C(7,4)×16=35×16=560؛ فالحد 560س⁴.",listOf("كتابة الحد العام","تحديد r=4","حساب المعامل 560"),listOf("صيغة الحد العام صحيحة","اختيار الحد الصحيح","الناتج النهائي صحيح")),
            essay("math_e23","اكتب العدد المركب −√3+ت في الصورة المثلثية.","المقياس 2 والسعة 5π/6 لأنه يقع في الربع الثاني؛ إذن z=2(cos(5π/6)+ت sin(5π/6)).",listOf("حساب المقياس","تحديد الربع والسعة","كتابة الصورة المثلثية"),listOf("المقياس صحيح","السعة صحيحة","الصورة مكتملة")),
            essay("math_e24","أوجد الجذور الرابعة للعدد 16.","نكتب 16=16(cos 0+ت sin 0). الجذور هي 2(cos(kπ/2)+ت sin(kπ/2)) حيث k=0,1,2,3.",listOf("الصورة المثلثية للعدد","قانون الجذور النونية","تحديد الجذور الأربعة"),listOf("المقياس 2","السعات صحيحة","ذكر أربعة جذور متميزة")),
            essay("math_e25","أوجد الضرب الاتجاهي للمتجهين أ=(١،٠،٠)، ب=(٠،١،٠).","أ×ب=(٠،٠،١)، وفق قاعدة اليد اليمنى أو المحدد.",listOf("كتابة قاعدة الضرب الاتجاهي","حساب المركبات","تحديد الاتجاه"),listOf("القاعدة صحيحة","الناتج صحيح","الاتجاه صحيح")),
            essay("math_e26","أوجد معادلة المستوى المار بالنقطة (٢،١،−١) وعموده (١،٢،−٢).","(x−2)+2(y−1)−2(z+1)=0، وبالتبسيط x+2y−2z−6=0.",listOf("استخدام معادلة المستوى","التعويض بالنقطة والعمود","تبسيط المعادلة"),listOf("الصيغة صحيحة","التعويض صحيح","المعادلة النهائية صحيحة")),
            essay("math_e27","أوجد مشتقة y=ln(x²+4x+5).","y′=(2x+4)/(x²+4x+5)، باستخدام قاعدة السلسلة.",listOf("تحديد الدالة الداخلية","اشتقاقها","تطبيق مشتقة اللوغاريتم"),listOf("البسط صحيح","المقام صحيح","الناتج صحيح")),
            essay("math_e28","إذا كان x=t²−1 و y=t³+2t، فأوجد dy/dx.","dx/dt=2t وdy/dt=3t²+2؛ لذلك dy/dx=(3t²+2)/(2t) عندما t لا يساوي صفرًا.",listOf("اشتقاق x بالنسبة إلى t","اشتقاق y بالنسبة إلى t","قسمة المشتقتين"),listOf("المشتقتان صحيحتان","النسبة صحيحة","شرط المجال مذكور")),
            essay("math_e29","حدد فترات التزايد والتناقص للدالة f(x)=x³−3x².","f′=3x(x−2). تكون موجبة عندما x<0 أو x>2، وسالبة عندما 0<x<2؛ لذا تتزايد على (−∞,0) و(2,∞) وتتناقص على (0,2).",listOf("إيجاد المشتقة","تحديد إشارتها","ذكر فترات التزايد والتناقص"),listOf("المشتقة صحيحة","تحليل الإشارة صحيح","الفترات صحيحة")),
            essay("math_e30","احسب ∫ من 0 إلى 1 لـ (3x²+2x+1) dx.","المكامل x³+x²+x؛ بالتعويض من 0 إلى 1 تكون القيمة 3.",listOf("إيجاد المكامل","التعويض بالحد الأعلى","طرح قيمة الحد الأدنى"),listOf("المكامل صحيح","التعويض صحيح","الناتج 3")),
            essay("math_e31","جسم يتحرك بسرعة v(t)=4t+3. أوجد الإزاحة خلال الفترة من t=1 إلى t=3.","الإزاحة=∫₁³(4t+3)dt=[2t²+3t]₁³=(18+9)−(2+3)=22 وحدة طول.",listOf("كتابة التكامل المحدد","إيجاد المكامل","التعويض بالحدين"),listOf("التكامل صحيح","التعويض صحيح","الناتج والوحدة صحيحان"))
        )
    }

    private fun reverseConceptQuestions(
        concepts: List<List<String>>, subject: String, track: String, prefix: String, limit: Int = 21
    ): List<BankQuestion> {
        if (concepts.isEmpty()) return emptyList()
        return concepts.take(limit).mapIndexed { index, pair ->
            val correct = pair[0]
            val distractors = listOf(1, 2, 3).map { offset ->
                concepts[(index + offset * 7) % concepts.size][0]
            }.filter { it != correct }.distinct().take(3)
            val answerIndex = index % 4
            val options = distractors.toMutableList().apply { add(answerIndex.coerceAtMost(size), correct) }
            BankQuestion(
                id = "${prefix}_reverse_${(index + 1).toString().padStart(2, '0')}",
                grade = "الثالث الثانوي", system = "التعليم العام", track = track, subject = subject,
                type = BankQuestionType.MCQ,
                prompt = "أي مصطلح يطابق التعريف الآتي: «${pair[1]}»؟",
                options = options, correctIndex = options.indexOf(correct),
                explanation = "${correct}: ${pair[1]}",
                sourceLabel = "تدريب استرجاع مفاهيم أصلي وفق موضوعات كتاب 2026/2027",
                sourceYear = "2026/2027"
            )
        }
    }

    private fun shortConceptEssays(
        concepts: List<List<String>>, subject: String, track: String, prefix: String,
        count: Int = 20, english: Boolean = false
    ): List<BankQuestion> {
        return concepts.take(count).mapIndexed { index, pair ->
            val prompt = if (english) "Explain the meaning of “${pair[0]}” and describe its role in the course."
                else "اشرح المقصود بـ «${pair[0]}»، وبيّن أهميته أو دوره في موضوع المادة."
            val answer = "${pair[0]}: ${pair[1]}."
            BankQuestion(
                id = "${prefix}_short_${(index + 1).toString().padStart(2, '0')}",
                grade = "الثالث الثانوي", system = "التعليم العام", track = track, subject = subject,
                type = BankQuestionType.ESSAY, prompt = prompt, modelAnswer = answer,
                acceptedMethods = listOf(if (english) "A scientifically or grammatically accurate definition" else "تعريف صحيح للمفهوم واستخدام المصطلح بدقة"),
                rubric = if (english) listOf("Accurate definition", "Correct terminology", "Relevant explanation")
                    else listOf("التعريف الصحيح", "استخدام المصطلح بدقة", "توضيح علاقته بموضوع المادة"),
                sourceLabel = if (english) "Original short-answer practice based on course skills" else "تدريب إجابة قصيرة أصلي مرتبط بموضوعات المنهج",
                sourceYear = "2026/2027"
            )
        }
    }

    fun forSubject(grade:String,system:String,track:String,subject:String):List<BankQuestion> {
        // Original practice questions are shown as app-authored practice, never as official past papers.
        // Keep the user's saved question bank visible; sourceLabel distinguishes practice from official sources.
        val subjectAliases = when (subject) {
            "اللغة الأجنبية الأولى" -> setOf("اللغة الأجنبية الأولى", "اللغة الإنجليزية")
            "اللغة الإنجليزية" -> setOf("اللغة الإنجليزية", "اللغة الأجنبية الأولى")
            else -> setOf(subject)
        }
        // These early generic samples were replaced by the curriculum-aligned subject sets below.
        val replacedSampleIds = setOf("bio1","bio2","chem1","chem2","phy1","phy2","ar1","ar2","en1","en2")
        return data.filter {
            it.id !in replacedSampleIds &&
                it.grade==grade && it.system==system && it.subject in subjectAliases &&
                (it.track==track || it.track=="عام")
        }
    }
}

@Composable
fun SmartStudyScreen(panel:Color,fg:Color,click:()->Unit,grade:String,system:String,track:String,onAcademicChange:(String,String,String)->Unit) {
    var subject by remember(grade,system,track) { mutableStateOf("") }
    var selectedSection by remember { mutableStateOf("") }
    var selectedChapter by remember { mutableStateOf("") }
    var selectedLesson by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("الكل") }
    var active by remember { mutableStateOf<BankQuestion?>(null) }
    var activeIndex by remember { mutableIntStateOf(0) }
    var selected by remember { mutableIntStateOf(-1) }
    var answerConfirmed by remember { mutableStateOf(false) }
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
    val outline=remember(grade,system,subject){CurriculumNavigation.sections(grade,system,subject)}
    // Keep untagged legacy practice visible while lesson-level tagging is being completed.
    // Tagged questions are filtered precisely; untagged questions remain in the subject-wide bank.
    val locationBank=bank.filter { q ->
        (selectedSection.isBlank() || q.section.isBlank() || q.section==selectedSection) &&
            (selectedChapter.isBlank() || q.chapter.isBlank() || q.chapter==selectedChapter) &&
            (selectedLesson.isBlank() || q.lesson.isBlank() || q.lesson==selectedLesson)
    }
    val progressPrefs = remember { context.getSharedPreferences("study_bank_progress", 0) }
    val progressKey = remember(grade, system, track, subject) {
        "progress_" + listOf(grade, system, track, subject).joinToString("_") { it.replace(Regex("[^\\p{L}\\p{N}]"), "_") }
    }
    var answeredCount by remember(progressKey) { mutableIntStateOf(progressPrefs.getInt(progressKey + "_answered", 0)) }
    var correctCount by remember(progressKey) { mutableIntStateOf(progressPrefs.getInt(progressKey + "_correct", 0)) }
    var essayAnsweredCount by remember(progressKey) { mutableIntStateOf(progressPrefs.getInt(progressKey + "_essay_answered", 0)) }
    var essayDone by remember(progressKey, active?.id) { mutableStateOf(active?.let { progressPrefs.getBoolean(progressKey + "_essay_done_" + it.id, false) } ?: false) }
    val shown=when(filter){"اختيار من متعدد"->locationBank.filter{it.type==BankQuestionType.MCQ};"مقالي"->locationBank.filter{it.type==BankQuestionType.ESSAY};else->locationBank}
    fun openQuestionAt(index:Int) {
        val target=shown.getOrNull(index) ?: return
        activeIndex=index
        active=target
        val saved=progressPrefs.getInt(progressKey + "_answer_" + target.id,-1)
        val draft=progressPrefs.getInt(progressKey + "_draft_" + target.id,-1)
        selected=if(target.type==BankQuestionType.MCQ) { if(draft>=0) draft else saved } else -1
        answerConfirmed=target.type==BankQuestionType.MCQ && saved>=0 && draft<0
        answer=progressPrefs.getString(progressKey + "_essay_" + target.id,"") ?: ""
        answerPhoto=null
        photoMessage=null
    }
    Card(colors=CardDefaults.cardColors(containerColor=panel),shape=RoundedCornerShape(26.dp),elevation=CardDefaults.cardElevation(defaultElevation=4.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Box(
                modifier=Modifier.fillMaxWidth()
                    .background(Brush.linearGradient(listOf(Color(0xFF102A43),Color(0xFF087F78),Color(0xFF8A5A18))),RoundedCornerShape(22.dp))
                    .padding(horizontal=18.dp, vertical=21.dp)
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
            Card(colors=CardDefaults.cardColors(containerColor=Color(0xFF102A43)),shape=RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(13.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                    Text("خطة التدريب الدراسية",color=Color(0xFFFFD27D),fontWeight=FontWeight.Bold,fontSize=15.sp)
                    Text("الصف: $grade  •  الشعبة: $track",color=Color.White,fontSize=12.sp)
                    Text("اختر مادة واحدة للانتقال إلى فهرسها ومصادرها، ثم حدد الفصل أو الدرس.",color=Color.White.copy(alpha=.85f),fontSize=12.sp)
                }
            }
            if(subject.isBlank()) {
                Text("اختر المادة",color=fg,fontWeight=FontWeight.Bold,fontSize=17.sp)
                subjects.chunked(2).forEach { pair ->
                    Row(horizontalArrangement=Arrangement.spacedBy(9.dp),modifier=Modifier.fillMaxWidth()) {
                        pair.forEach { name ->
                            Card(
                                onClick={click();subject=name;active=null;answer="";selected=-1;selectedSection="";selectedChapter="";selectedLesson=""},
                                modifier=Modifier.weight(1f),
                                colors=CardDefaults.cardColors(containerColor=Color(0xFF173B4A)),
                                shape=RoundedCornerShape(16.dp),
                                elevation=CardDefaults.cardElevation(defaultElevation=3.dp)
                            ) {
                                Column(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=16.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                                    Text(name,color=Color.White,fontWeight=FontWeight.Bold,fontSize=14.sp)
                                    Text("فتح المادة  ›",color=Color(0xFFFFD27D),fontSize=11.sp)
                                }
                            }
                        }
                        if(pair.size==1) Spacer(Modifier.weight(1f))
                    }
                }
            } else {
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween,modifier=Modifier.fillMaxWidth()) {
                    Column(verticalArrangement=Arrangement.spacedBy(2.dp)) {
                        Text("المادة المختارة",color=fg.copy(alpha=.65f),fontSize=10.sp)
                        Text(subject,color=Color(0xFFFFC76A),fontWeight=FontWeight.Bold,fontSize=19.sp)
                    }
                    TextButton(onClick={click();subject="";active=null;selectedSection="";selectedChapter="";selectedLesson=""}) { Text("كل المواد") }
                }
            }
            if(subject.isNotBlank()) {
                Text(
                    subject+" • المتاح حاليًا: "+bank.count { it.type==BankQuestionType.MCQ }+"/"+StarterQuestionBank.TARGET_MCQ+
                        " اختيار من متعدد، "+bank.count { it.type==BankQuestionType.ESSAY }+"/"+StarterQuestionBank.TARGET_ESSAY+" مقالي",
                    color=Color(0xFFFFC76A),fontWeight=FontWeight.Bold
                )
                if (grade == "الثالث الثانوي" && system == "التعليم العام" && subject == "الأحياء") {
                    Card(colors=CardDefaults.cardColors(containerColor=Color(0xFF174B43)),shape=RoundedCornerShape(14.dp)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement=Arrangement.spacedBy(4.dp)) {
                            Text("الأحياء وعلوم الأرض",color=Color(0xFFFFD27D),fontWeight=FontWeight.Bold)
                            Text("يتم التعامل مع الجيولوجيا كجزء من مادة الأحياء، وليس كمادة مستقلة. لن نحدد فصلًا أو موضوعات تفصيلية إلا بعد مطابقة فهرس كتاب الدفعة الحالية.",color=Color.White,fontSize=12.sp)
                        }
                    }
                }
                if(outline.isNotEmpty()) {
                    Text("مسار المادة",color=fg,fontWeight=FontWeight.Bold,fontSize=16.sp)
                    Row(horizontalArrangement=Arrangement.spacedBy(6.dp),modifier=Modifier.fillMaxWidth()) {
                        listOf("الأقسام","الفصول","الدروس").forEachIndexed { index,label ->
                            Surface(color=if((index==0&&selectedSection.isBlank())||(index==1&&selectedSection.isNotBlank()&&selectedChapter.isBlank())||(index==2&&selectedChapter.isNotBlank())) Color(0xFF087F78) else Color(0xFF173B4A).copy(alpha=.55f),shape=RoundedCornerShape(30.dp)) {
                                Text("${index+1}. $label",color=Color.White,fontSize=10.sp,modifier=Modifier.padding(horizontal=10.dp,vertical=7.dp))
                            }
                        }
                    }
                    if(selectedSection.isBlank()) {
                        Text("اختر القسم",color=fg.copy(alpha=.8f),fontSize=12.sp)
                        outline.forEach { section ->
                            Card(onClick={click();selectedSection=section.title;selectedChapter="";selectedLesson=""},colors=CardDefaults.cardColors(containerColor=Color(0xFF173B4A)),shape=RoundedCornerShape(15.dp),modifier=Modifier.fillMaxWidth()) {
                                Row(Modifier.fillMaxWidth().padding(14.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                                    Text(section.title,color=Color.White,fontWeight=FontWeight.SemiBold,fontSize=13.sp,modifier=Modifier.weight(1f))
                                    Text("›",color=Color(0xFFFFD27D),fontSize=22.sp)
                                }
                            }
                        }
                    } else {
                        Row(horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically,modifier=Modifier.fillMaxWidth()) {
                            Text(selectedSection,color=Color(0xFFFFD27D),fontWeight=FontWeight.Bold,fontSize=14.sp,modifier=Modifier.weight(1f))
                            TextButton(onClick={click();selectedSection="";selectedChapter="";selectedLesson=""}) { Text("رجوع") }
                        }
                        val section=outline.firstOrNull { it.title==selectedSection }
                        if(section!=null&&section.chapters.isEmpty()) {
                            Text("لم نعتمد فهرس الفصول والدروس لهذا القسم من كتاب الوزارة الخاص بدفعة 2026/2027 بعد. لن نضع أسماء أو أسئلة غير موثقة.",color=Color(0xFFFFC76A),fontSize=12.sp)
                        } else if(section!=null&&selectedChapter.isBlank()) {
                            Text("اختر فصلًا",color=fg.copy(alpha=.8f),fontSize=12.sp)
                            section.chapters.forEach { ch ->
                                Card(onClick={click();selectedChapter=ch.title;selectedLesson=""},colors=CardDefaults.cardColors(containerColor=Color(0xFF173B4A)),shape=RoundedCornerShape(14.dp),modifier=Modifier.fillMaxWidth()) {
                                    Text(ch.title,color=Color.White,fontWeight=FontWeight.SemiBold,fontSize=13.sp,modifier=Modifier.fillMaxWidth().padding(13.dp))
                                }
                            }
                        } else if(section!=null) {
                            Row(horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically,modifier=Modifier.fillMaxWidth()) {
                                Text(selectedChapter,color=Color(0xFFFFD27D),fontWeight=FontWeight.Bold,fontSize=13.sp,modifier=Modifier.weight(1f))
                                TextButton(onClick={click();selectedChapter="";selectedLesson=""}) { Text("الفصول") }
                            }
                            Card(colors=CardDefaults.cardColors(containerColor=Color(0xFF174B43)),shape=RoundedCornerShape(14.dp)) {
                                Column(Modifier.fillMaxWidth().padding(12.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                                    Text("نطاق التدريب",color=Color(0xFFFFD27D),fontWeight=FontWeight.Bold,fontSize=12.sp)
                                    Text(if(selectedLesson.isBlank()) "الفصل كامل" else selectedLesson,color=Color.White,fontSize=13.sp)
                                    Button(onClick={click();selectedLesson=""},modifier=Modifier.fillMaxWidth()) { Text("اختيار أسئلة الفصل كامل") }
                                }
                            }
                            val chapter=section.chapters.firstOrNull { it.title==selectedChapter }
                            chapter?.lessons?.forEach { lesson ->
                                OutlinedButton(onClick={click();selectedLesson=lesson.title},modifier=Modifier.fillMaxWidth()) { Text(lesson.title,maxLines=2) }
                            }
                            if(chapter?.lessons.isNullOrEmpty()) Text("لا توجد أسماء دروس موثقة لهذا الفصل حتى الآن.",color=fg.copy(alpha=.75f),fontSize=12.sp)
                        }
                    }
                    if(subject=="الأحياء") Text("الجيولوجيا جزء داخل مادة الأحياء. سيُعرض فهرسها وأسئلتها الفرعية بعد مطابقة مواضعها من كتاب دفعة 2026/2027.",color=Color(0xFFFFC76A),fontSize=11.sp)
                } else {
                    Text("فهرس هذه المادة لم يُعتمد بعد من كتاب 2026/2027. لن نخترع أسماء فصول أو دروس.",color=Color(0xFFFFC76A),fontSize=12.sp)
                }
                if(selectedChapter.isNotBlank()) Text("نطاق التدريب: "+selectedChapter+(if(selectedLesson.isBlank()) " — الفصل كامل" else " — "+selectedLesson),color=Color(0xFFFFD27D),fontWeight=FontWeight.Bold,fontSize=12.sp)
                if(bank.any { it.section.isBlank() || it.chapter.isBlank() || it.lesson.isBlank() }) {
                    Text("بعض التدريبات الحالية مصنفة على مستوى المادة فقط، ولم تُربط بدرس بعينه بعد؛ لذلك تظل ظاهرة حتى لا تختفي الأسئلة عند اختيار فصل أو درس.",color=fg.copy(alpha=.72f),fontSize=11.sp)
                }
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
                    if(shown.isEmpty()) {
                        Text(
                            "لا توجد أسئلة متاحة لهذا الاختيار حاليًا. اختر مادة أو فرعًا آخر، وسيظهر هنا فقط ما أُضيف بالفعل مع بيان مصدره.",
                            color=Color(0xFFFFC76A),fontSize=13.sp
                        )
                        if (grade == "الثالث الثانوي" && system == "التعليم العام") {
                            Card(colors=CardDefaults.cardColors(containerColor=Color(0xFF173B4A).copy(alpha=.82f)),shape=RoundedCornerShape(16.dp)) {
                                Column(Modifier.fillMaxWidth().padding(13.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                                    Text("مصادر الامتحانات الأصلية",color=Color(0xFFFFD27D),fontWeight=FontWeight.Bold,fontSize=16.sp)
                                    Text("دفعة 2026/2027: لا نخلط نماذج 2026 القديمة بنماذج دفعتك. سنضيف السؤال مع مفتاح إجابته أو حله المرجعي بعد نشر نموذج 2027 والتحقق منه رسميًا. لن نؤلف أسئلة أو حلولًا من عندنا.",color=Color.White,fontSize=12.sp)
                                    Button(onClick={click();runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://ellibrary.moe.gov.eg/sec3guideforms/"))) }},modifier=Modifier.fillMaxWidth()) {
                                        Text("فتح المكتبة الإلكترونية الرسمية — تحقق من سنة النموذج")
                                    }
                                    OutlinedButton(onClick={click();runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://studentbooks.moe.gov.eg/Books"))) }},modifier=Modifier.fillMaxWidth()) {
                                        Text("فتح كتب الوزارة ومراجعة المنهج")
                                    }
                                    Text("مفاتيح الإجابة والحلول البديلة ستُربط بكل سؤال من مصدرها. إذا لم يتوفر حل موثق، سيظهر ذلك بوضوح بدل إصدار حكم تخميني. عدد ونسبة الأسئلة سيتبعان مواصفة دفعة 2027 عند اعتمادها.",color=Color.White.copy(alpha=.82f),fontSize=11.sp)
                                }
                            }
                        }
                    }
                    shown.forEachIndexed { index,q -> OutlinedButton(onClick={click();openQuestionAt(index)},modifier=Modifier.fillMaxWidth()) { Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.Start) { Text("السؤال ${index+1}  •  "+(if(q.type==BankQuestionType.MCQ)"اختيار من متعدد" else "مقالي"),fontWeight=FontWeight.Bold);Text(q.prompt,maxLines=2) } } }
                } else {
                    val q=active!!
                    Row(horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically,modifier=Modifier.fillMaxWidth()) {
                        Surface(color=Color(0xFF087F78),shape=RoundedCornerShape(30.dp)) {
                            Text("السؤال ${activeIndex+1} / ${shown.size}",color=Color.White,fontWeight=FontWeight.ExtraBold,fontSize=13.sp,modifier=Modifier.padding(horizontal=14.dp,vertical=8.dp))
                        }
                        TextButton(onClick={click();active=null;selected=-1;answerConfirmed=false;answer=""}) { Text("كل الأسئلة") }
                    }
                    LinearProgressIndicator(progress={if(shown.isEmpty()) 0f else (activeIndex+1).toFloat()/shown.size},modifier=Modifier.fillMaxWidth(),color=Color(0xFFFFC76A))
                    Card(
                        colors=CardDefaults.cardColors(containerColor=Color(0xFF102A43)),
                        shape=RoundedCornerShape(20.dp),
                        elevation=CardDefaults.cardElevation(defaultElevation=3.dp),
                        modifier=Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.fillMaxWidth().padding(18.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                            Text("نص السؤال",color=Color(0xFFFFD27D),fontSize=11.sp,fontWeight=FontWeight.Bold)
                            Text(q.prompt,color=Color.White,fontSize=18.sp,fontWeight=FontWeight.Bold,lineHeight=27.sp)
                            if(q.section.isNotBlank() || q.chapter.isNotBlank() || q.lesson.isNotBlank()) {
                                Text(listOf(q.section,q.chapter,q.lesson).filter{it.isNotBlank()}.joinToString("  •  "),color=Color.White.copy(alpha=.72f),fontSize=10.sp)
                            }
                        }
                    }
                    if(q.diagramResourceName.isNotBlank()) {
                        val diagramId=context.resources.getIdentifier(q.diagramResourceName,"drawable",context.packageName)
                        if(diagramId!=0) {
                            Image(painter=painterResource(diagramId),contentDescription="رسم توضيحي مرتبط بالسؤال",modifier=Modifier.fillMaxWidth().heightIn(max=260.dp),contentScale=ContentScale.Fit)
                        } else {
                            Text("الرسم المرتبط بالسؤال غير مرفق في موارد هذا الإصدار.",color=Color(0xFFFFC76A),fontSize=11.sp)
                        }
                    }
                    if(q.type==BankQuestionType.MCQ) {
                        q.options.forEachIndexed { i,opt ->
                            Card(
                                onClick={
                                    selected=i
                                    answerConfirmed=false
                                    progressPrefs.edit().putInt(progressKey + "_draft_" + q.id,i).apply()
                                },
                                colors=CardDefaults.cardColors(containerColor=if(selected==i) Color(0xFF174B43) else Color(0xFF173B4A).copy(alpha=.62f)),
                                shape=RoundedCornerShape(15.dp),
                                elevation=CardDefaults.cardElevation(defaultElevation=if(selected==i) 3.dp else 1.dp),
                                modifier=Modifier.fillMaxWidth()
                            ) {
                                Row(Modifier.fillMaxWidth().padding(horizontal=10.dp,vertical=7.dp),verticalAlignment=Alignment.CenterVertically) {
                                    RadioButton(selected==i,onClick={
                                        selected=i
                                        answerConfirmed=false
                                        progressPrefs.edit().putInt(progressKey + "_draft_" + q.id,i).apply()
                                    })
                                    Text(('أ'.code+i).toChar().toString(),color=Color(0xFFFFD27D),fontWeight=FontWeight.ExtraBold,modifier=Modifier.padding(horizontal=7.dp))
                                    Text(opt,color=Color.White,fontWeight=if(selected==i) FontWeight.Bold else FontWeight.Normal,fontSize=14.sp,modifier=Modifier.weight(1f))
                                }
                            }
                        }
                        Button(onClick={
                            if(selected>=0) {
                                val storedAnswer=progressPrefs.getInt(progressKey + "_answer_" + q.id,-1)
                                val legacyFlagKey=progressKey + "_legacy_unknown_" + q.id
                                val isLegacyUnknown=progressPrefs.getBoolean(legacyFlagKey,false) || (storedAnswer<0 && progressPrefs.getBoolean(progressKey + "_q_" + q.id,false))
                                if(isLegacyUnknown) progressPrefs.edit().putBoolean(legacyFlagKey,true).apply()
                                val previous=when { isLegacyUnknown -> -2; storedAnswer>=0 -> storedAnswer; else -> null }
                                val updated=McqProgressTracker.record(McqProgress(answeredCount,correctCount),previous,selected,q.correctIndex)
                                answeredCount=updated.answeredCount
                                correctCount=updated.correctCount
                                progressPrefs.edit().putInt(progressKey + "_answer_" + q.id,selected)
                                    .remove(progressKey + "_draft_" + q.id)
                                    .putInt(progressKey+"_answered",answeredCount).putInt(progressKey+"_correct",correctCount).apply()
                                answerConfirmed=true
                            }
                        },enabled=selected>=0,modifier=Modifier.fillMaxWidth()) { Text(if(answerConfirmed) "تأكيد الإجابة مرة أخرى" else "تأكيد الإجابة") }
                        if(answerConfirmed) {
                            Card(colors=CardDefaults.cardColors(containerColor=if(selected==q.correctIndex) Color(0xFF164A40) else Color(0xFF542F36)),shape=RoundedCornerShape(14.dp)) {
                                Column(Modifier.fillMaxWidth().padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                                    Text(if(selected==q.correctIndex) "✓ إجابة صحيحة" else "✕ إجابة غير صحيحة",color=Color.White,fontWeight=FontWeight.Bold,fontSize=16.sp)
                                    Text("الإجابة الصحيحة: "+q.options.getOrNull(q.correctIndex).orEmpty(),color=Color(0xFFFFD27D),fontWeight=FontWeight.SemiBold)
                                    Text(if(q.explanation.isNotBlank()) "ليه؟ "+q.explanation else "لا يتوفر تفسير موثق لهذا السؤال بعد.",color=Color.White,fontSize=13.sp)
                                }
                            }
                        }
                    } else {
                        OutlinedTextField(value=answer,onValueChange={answer=it;answerConfirmed=false;progressPrefs.edit().putString(progressKey + "_essay_" + q.id,it).apply()},modifier=Modifier.fillMaxWidth().heightIn(min=120.dp),label={Text("اكتب إجابتك")})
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
                        Button(onClick={answerConfirmed=true},enabled=answer.isNotBlank(),modifier=Modifier.fillMaxWidth()) { Text("تأكيد الإجابة ومراجعتها") }
                        if(answerConfirmed && answer.isNotBlank()){val result=EssayAnswerEvaluator.evaluate(q.modelAnswer,q.acceptedMethods,q.rubric,answer);Text(result.assessmentLabel,color=Color(0xFFFFC76A),fontWeight=FontWeight.Bold,fontSize=12.sp);Text("أقرب إجابة مرجعية: "+(if(result.bestReferenceIndex==0) "النموذج الأساسي" else "الحل البديل رقم "+result.bestReferenceIndex),color=fg,fontSize=12.sp);Text("مؤشر تشابه لغوي مبدئي: "+result.coveragePercent+"% — ليس درجة امتحان أو حكمًا نهائيًا على المعنى.",color=fg.copy(alpha=.78f),fontSize=11.sp);Text("عدد الكلمات المقروءة: "+result.answerWordCount,color=fg,fontSize=11.sp);if(result.structureFeedback.isNotEmpty()){Text("ملاحظات لتحسين بناء الإجابة:",color=Color(0xFFFFC76A),fontWeight=FontWeight.Bold,fontSize=12.sp);result.structureFeedback.forEach { note -> Text("• "+note,color=fg,fontSize=12.sp) }};if(result.totalCriteria>0){Text("عناصر المراجعة التي ظهرت في إجابتك: "+result.matchedCriteria+" من "+result.totalCriteria,color=Color(0xFFFFC76A),fontSize=12.sp);if(result.missingCriteria.isNotEmpty())Text("راجع هذه العناصر: "+result.missingCriteria.joinToString(" • "),color=fg,fontSize=12.sp)};Text("نموذج الإجابة: "+q.modelAnswer,color=fg,fontSize=13.sp);Text("حلول بديلة مقبولة عند توثيقها: "+q.acceptedMethods.joinToString(" • ").ifBlank { "لا توجد حلول بديلة موثقة لهذا السؤال" },color=fg,fontSize=12.sp);Text("عناصر التقييم: "+q.rubric.joinToString(" • "),color=fg,fontSize=12.sp)}
                    }
                    if(q.type==BankQuestionType.ESSAY) {
                        OutlinedButton(onClick={
                            val doneKey = progressKey + "_essay_done_" + q.id
                            if(!progressPrefs.getBoolean(doneKey,false)) {
                                essayAnsweredCount += 1
                                progressPrefs.edit().putBoolean(doneKey,true).putInt(progressKey + "_essay_answered",essayAnsweredCount).apply()
                                essayDone = true
                            }
                        },enabled=answer.isNotBlank() && answerConfirmed && !essayDone,modifier=Modifier.fillMaxWidth()) {
                            Text(if(essayDone) "تم حفظ الإجابة كمكتملة" else "حفظ الإجابة كمكتملة")
                        }
                    }
                    Text("المصدر: "+q.sourceLabel+" • "+q.sourceYear,color=fg.copy(alpha=.65f),fontSize=11.sp)
                    Row(horizontalArrangement=Arrangement.spacedBy(8.dp),modifier=Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick={click();if(activeIndex>0) openQuestionAt(activeIndex-1) else {active=null;selected=-1;answerConfirmed=false}},enabled=activeIndex>0,modifier=Modifier.weight(1f)){Text("السابق")}
                        Button(onClick={click();if(activeIndex<shown.lastIndex) openQuestionAt(activeIndex+1) else {active=null;selected=-1;answerConfirmed=false}},modifier=Modifier.weight(1f)){Text(if(activeIndex<shown.lastIndex) "التالي" else "إنهاء")}
                    }
                }
                Text("نظام الأسئلة: شرائح متتابعة مع السابق والتالي، والعودة للسؤال، وتأكيد الإجابة قبل عرض التصحيح. العدد المعروض هو ما أُضيف ورُوجع فعليًا.",color=fg.copy(alpha=.65f),fontSize=11.sp)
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
