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
            "الإيثار|تقديم مصلحة الآخرين على المصلحة الشخصية عند الحاجة",
            "المثابرة|الاستمرار في العمل رغم الصعوبات",
            "النزاهة|الاستقامة والبعد عن الغش والفساد",
            "التواضع|عدم التكبر واحترام الآخرين",
            "التبصر|التفكير العميق قبل الحكم أو التصرف",
            "الاستدامة|استخدام الموارد بما يحفظها للأجيال القادمة",
            "التكاتف|تعاون الأفراد ومساندة بعضهم بعضًا",
            "المبادرة|البدء بالفعل دون انتظار توجيه",
            "العزيمة|قوة الإرادة والإصرار على الهدف",
            "الرصانة|الاتزان والوقار في القول والتصرف",
            "الإيجاز|التعبير عن المعنى بألفاظ قليلة واضحة",
            "الاستدلال|الوصول إلى نتيجة اعتمادًا على أدلة",
            "التوثيق|إثبات مصدر المعلومات والاقتباسات",
            "التحيز|الميل إلى طرف دون حكم منصف",
            "الموضوعية|الحكم اعتمادًا على الحقائق لا الأهواء",
            "التضامن|التعاون والتساند وقت الحاجة",
            "الاعتدال|تجنب الإفراط والتفريط",
            "المسؤولية|الالتزام بالواجب وتحمل نتائج التصرف",
            "الازدهار|النمو والتقدم والرخاء",
            "الانحسار|التراجع أو النقصان",
            "التباين|الاختلاف وعدم التشابه",
            "الانسجام|التوافق والتناسق بين العناصر",
            "الاستنتاج|استخلاص نتيجة من مقدمات أو أدلة",
            "الافتراض|قبول أمر مؤقتًا لاختباره أو بناء التفكير عليه",
            "البرهان|دليل واضح يثبت صحة دعوى",
            "المحاكاة|تقليد نموذج أو طريقة",
            "الاستقراء|الانتقال من ملاحظات جزئية إلى قاعدة عامة",
            "الاستنباط|استخراج نتيجة جزئية من قاعدة عامة",
            "الدلالة|المعنى الذي يشير إليه اللفظ أو الرمز",
            "السياق|ما يحيط بالكلمة أو العبارة ويوضح معناها",
            "الترادف|تقارب كلمتين أو أكثر في المعنى",
            "التضاد|تقابل كلمتين في المعنى",
            "المجاز|استعمال اللفظ في غير معناه الأصلي لعلاقة وقرينة",
            "الكناية|تعبير يقصد به معنى ملازم مع جواز إرادة المعنى الأصلي",
            "الاستعارة|تشبيه حذف أحد طرفيه",
            "التشبيه|إلحاق أمر بآخر في صفة مشتركة",
            "الطباق|الجمع بين لفظين متضادين",
            "السجع|توافق أواخر الجمل في النثر",
            "الإطناب|زيادة اللفظ لفائدة معنوية",
            "التورية|لفظ له معنيان قريب وبعيد ويراد البعيد",
            "الاقتباس|تضمين الكلام شيئًا من نص معروف دون التصريح غالبًا",
            "التناص|تفاعل نص مع نصوص أخرى",
            "الحوار|تبادل الحديث والآراء بين طرفين أو أكثر",
            "السرد|عرض الأحداث متتابعة",
            "الوصف|تصوير الصفات والهيئات بالكلمات",
            "الحجاج|عرض الأدلة لإقناع المتلقي برأي",
            "المصداقية|جدارة المصدر بالثقة والاعتماد",
            "الموضوع|القضية الأساسية التي يعالجها النص",
            "المغزى|العبرة أو المعنى الذي يرمي إليه النص",
            "التلخيص|عرض الأفكار الرئيسة بإيجاز دون إخلال",
            "التفنيد|إظهار ضعف حجة أو نقضها بالدليل"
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
        return mcq.take(49) + essays.take(19)
    }

    private fun englishVocabularyAndWritingExpansion(): List<BankQuestion> {
        val vocabulary = listOf(
            "sustainable|able to continue without exhausting resources",
            "reluctant|unwilling or hesitant to do something",
            "accurate|correct and free from errors",
            "beneficial|producing a good or helpful effect",
            "consequence|a result or effect of an action",
            "efficient|working well without wasting time or resources",
            "essential|completely necessary or extremely important",
            "flexible|able to change or adapt easily",
            "generous|willing to give or share",
            "hesitate|to pause before doing or saying something",
            "identify|to recognize or establish what something is",
            "maintain|to keep something at the same level or condition",
            "obstacle|something that makes progress difficult",
            "persuade|to convince someone to do or believe something",
            "reliable|able to be trusted or depended on",
            "significant|important or large enough to matter",
            "temporary|lasting for a limited period",
            "urban|related to a town or city",
            "voluntary|done by choice rather than force",
            "widespread|existing or happening over a large area",
            "analyze|to examine something carefully in detail",
            "approach|a way of dealing with a situation",
            "aware|having knowledge or understanding of something",
            "challenge|a difficult task that tests ability",
            "communicate|to share information or ideas",
            "decline|to become smaller, weaker, or less",
            "encourage|to give support or confidence",
            "evidence|facts or information that support a claim",
            "feature|an important or noticeable part",
            "impact|a strong effect or influence",
            "improve|to make or become better",
            "independent|not controlled or supported by others",
            "innovative|introducing new ideas or methods",
            "opportunity|a suitable chance to do something",
            "participate|to take part in an activity",
            "prevent|to stop something from happening",
            "priority|something considered more important than others",
            "protect|to keep someone or something safe",
            "require|to need something",
            "resource|a useful supply or source",
            "responsible|having a duty to deal with something",
            "solution|a way of solving a problem",
            "strategy|a plan designed to achieve a goal",
            "transfer|to move something from one place or person to another",
            "unique|being the only one of its kind",
            "valid|based on sound reasoning or acceptable evidence",
            "variety|a number of different types",
            "waste|to use carelessly or without need",
            "achievement|something successfully completed",
            "collaborate|to work together with others"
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
        return mcq.take(49) + essays.take(19)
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
            "اشرح الفرق بين العدد الذري والعدد الكتلي.|العدد الذري يساوي عدد البروتونات في النواة ويحدد هوية العنصر، أما العدد الكتلي فهو مجموع البروتونات والنيوترونات. لذلك قد تتفق نظائر العنصر في العدد الذري وتختلف في العدد الكتلي.|تعريف العدد الذري;تعريف العدد الكتلي;ربط الفرق بالنظائر",
            "وضح كيف تتكون الرابطة الأيونية.|تتكون الرابطة الأيونية عادة بانتقال إلكترون أو أكثر من ذرة إلى أخرى، فتتكون أيونات موجبة وسالبة تتجاذب كهربائيًا. ويعتمد وصف المركب على النسبة التي تحقق التعادل الكهربي.|انتقال الإلكترونات;تكون الأيونات;التجاذب والتعادل",
            "قارن بين الرابطة الأيونية والتساهمية.|في الرابطة الأيونية يحدث تجاذب بين أيونات مختلفة الشحنة بعد انتقال إلكترونات، بينما تقوم الرابطة التساهمية على مشاركة الذرات في أزواج إلكترونية. ويؤثر نوع الرابطة في خواص المادة.|آلية الأيونية;آلية التساهمية;المقارنة",
            "اشرح مفهوم المول وعلاقته بثابت أفوجادرو.|المول وحدة لكمية المادة، ويحتوي عددًا ثابتًا من الكيانات يساوي ثابت أفوجادرو، ويقارب 6.02×10^23. ويساعد ذلك على الربط بين عدد الجسيمات والكتلة والكمية الكيميائية.|تعريف المول;قيمة ثابت أفوجادرو;تطبيق المفهوم",
            "وضح الفرق بين الصيغة الأولية والصيغة الجزيئية.|تعبر الصيغة الأولية عن أبسط نسبة صحيحة بين أعداد ذرات العناصر، بينما توضح الصيغة الجزيئية العدد الفعلي للذرات في الجزيء. وقد تكون الصيغتان متماثلتين أو تكون الجزيئية مضاعفًا صحيحًا للأولية.|تعريف الأولى;تعريف الثانية;العلاقة بينهما",
            "اشرح طريقة تحديد المتفاعل المحدد في مسألة كيميائية.|توازن المعادلة أولًا، ثم تحول كميات المتفاعلات إلى مولات وتقارن النسب المتاحة بالنسب المولية في المعادلة. المتفاعل الذي يعطي أقل كمية ممكنة من الناتج هو المتفاعل المحدد.|موازنة المعادلة;حساب المولات;تحديد الأقل إنتاجًا",
            "ما المقصود بالمردود المئوي وكيف يحسب؟|المردود المئوي يقارن كمية الناتج الفعلية بالكمية النظرية القصوى. يحسب بقسمة المردود الفعلي على المردود النظري ثم ضرب الناتج في 100%.|تعريف الفعلي والنظري;العلاقة الحسابية;النسبة المئوية",
            "اشرح مكونات المحلول والفرق بين المذاب والمذيب.|المحلول مخلوط متجانس يتكون من مذاب ومذيب. المذاب هو المادة التي تتوزع في المذيب، أما المذيب فيقوم بعملية الإذابة ويكون غالبًا المكون الأكبر.|تعريف المحلول;تعريف المذاب;تعريف المذيب",
            "وضح معنى المولارية وكيفية حسابها.|المولارية هي عدد مولات المذاب مقسومًا على حجم المحلول باللتر. يجب تحويل الحجم إلى اللتر قبل التعويض، وتستخدم الوحدة مول لكل لتر.|عدد المولات;الحجم باللتر;الوحدة",
            "اشرح فكرة التخفيف والعلاقة المستخدمة فيه.|يحدث التخفيف عند إضافة مذيب إلى محلول فيقل تركيزه بينما تبقى كمية المذاب ثابتة. ويمكن استخدام العلاقة M1V1=M2V2 عندما لا يحدث تفاعل أو فقد للمذاب.|إضافة المذيب;ثبات مولات المذاب;العلاقة",
            "قارن بين الحمض والقاعدة وفق برونستد لوري.|الحمض مانح للبروتون، والقاعدة مستقبلة للبروتون. وقد تعمل المادة كحمض أو قاعدة بحسب المادة الأخرى الموجودة في التفاعل.|تعريف الحمض;تعريف القاعدة;تفسير التفاعل",
            "وضح معنى الرقم الهيدروجيني للمحاليل.|يعبر الرقم الهيدروجيني عن مدى حموضة أو قاعدية المحلول ويرتبط بتركيز أيونات الهيدروجين. ويستخدم للمقارنة بين المحاليل مع مراعاة درجة الحرارة وطبيعة القياس.|ارتباطه بأيونات الهيدروجين;دلالته;مراعاة الظروف",
            "اشرح كيف يعمل المحلول المنظم.|يحتوي المحلول المنظم عادة على زوج مترافق من حمض ضعيف وقاعدته أو قاعدة ضعيفة وحمضها المترافق. يتفاعل هذا الزوج مع كميات صغيرة من الحمض أو القاعدة المضافة فيحد من تغير pH.|مكونات مناسبة;التفاعل مع الحمض;التفاعل مع القاعدة",
            "فسر الفرق بين الأكسدة والاختزال.|الأكسدة هي فقد الإلكترونات ويصاحبها ارتفاع عدد التأكسد، أما الاختزال فهو اكتساب الإلكترونات وانخفاض عدد التأكسد. ويحدث العمليتان معًا في تفاعل الأكسدة والاختزال.|فقد الإلكترونات;اكتساب الإلكترونات;تغير عدد التأكسد",
            "وضح دور العامل الحفاز في التفاعل.|يوفر العامل الحفاز مسارًا بديلًا ذا طاقة تنشيط أقل، فيزيد سرعة التفاعل. ولا يستهلك نهائيًا في التفاعل ولا يغير موضع الاتزان النهائي، لكنه يساعد النظام على الوصول إليه أسرع.|مسار بديل;خفض طاقة التنشيط;عدم استهلاكه",
            "اشرح العوامل التي قد تؤثر في سرعة التفاعل.|تتأثر سرعة التفاعل بطبيعة المواد وتركيزها ودرجة الحرارة ومساحة السطح في المواد الصلبة، وقد يؤثر العامل الحفاز. تفسر هذه العوامل بتغير عدد التصادمات الفعالة أو طاقتها.|ذكر عوامل متعددة;تفسير التصادمات;أثر الحفاز",
            "اشرح معنى الاتزان الكيميائي الديناميكي.|في الاتزان الديناميكي يستمر التفاعلان الأمامي والعكسي، لكن سرعتيهما تتساويان فتثبت تراكيز المواد ظاهريًا ما دامت الظروف ثابتة.|استمرار الاتجاهين;تساوي السرعتين;ثبات التراكيز",
            "لخص مبدأ لوشاتيليه مع مثال عام.|ينص المبدأ على أن النظام المتزن يستجيب للتغير في التركيز أو الضغط أو الحرارة باتجاه يقلل أثر هذا التغير. ويحدد اتجاه الإزاحة بمقارنة نوع التغير بطبيعة التفاعل.|فكرة تقليل أثر التغير;أمثلة للتغيرات;تحديد اتجاه الإزاحة",
            "قارن بين التفاعلات الطاردة والماصة للحرارة.|التفاعل الطارد يطلق حرارة إلى الوسط وتكون قيمة تغير الإنثالبي سالبة وفق الاصطلاح الشائع، أما الماص فيمتص حرارة وتكون قيمة تغير الإنثالبي موجبة.|إطلاق الحرارة;امتصاص الحرارة;إشارة الإنثالبي",
            "اشرح كيف تساعد المجموعات الوظيفية في تصنيف المركبات العضوية.|المجموعة الوظيفية جزء محدد من الجزيء يشارك في تفاعلاته ويمنحه خواصًا مميزة. لذلك تصنف مركبات كثيرة بحسب مجموعاتها مثل الهيدروكسيل في الكحولات أو مجموعة الإستر.|تعريف المجموعة;أثرها في الخواص;مثالان صحيحان"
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
        return mcq.take(49) + essays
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
            "وضح الفرق بين المسافة والإزاحة.|المسافة كمية قياسية تمثل طول المسار الفعلي، أما الإزاحة فهي كمية متجهة تمثل التغير في موضع الجسم من البداية إلى النهاية. وقد تختلف قيمتهما إذا لم يكن المسار خطًا مستقيمًا.|تعريف المسافة;تعريف الإزاحة;توضيح الفرق",
            "اشرح العلاقة بين السرعة المتجهة والعجلة.|السرعة المتجهة تصف معدل تغير الإزاحة، بينما تصف العجلة معدل تغير السرعة المتجهة مع الزمن. وتظهر العجلة عند تغير مقدار السرعة أو اتجاهها أو كليهما.|تعريف السرعة;تعريف العجلة;توضيح تغير المقدار أو الاتجاه",
            "فسر قانون نيوتن الأول وعلاقته بالقصور الذاتي.|يبقى الجسم ساكنًا أو متحركًا بسرعة متجهة ثابتة في خط مستقيم ما لم تؤثر فيه قوة محصلة غير صفرية. ويعبر ذلك عن القصور الذاتي ومقاومة الجسم لتغير حالته الحركية.|حالة السكون أو الحركة المنتظمة;شرط القوة المحصلة;القصور الذاتي",
            "اشرح مبدأ حفظ كمية الحركة في نظام معزول.|إذا كانت محصلة القوى الخارجية المؤثرة في نظام تساوي صفرًا فإن كمية حركته الكلية تظل ثابتة. وتستخدم هذه القاعدة في تحليل التصادمات والانفجارات.|شرط انعدام المحصلة الخارجية;ثبات كمية الحركة الكلية;تطبيق مناسب",
            "وضح العلاقة بين الشغل والطاقة.|الشغل المبذول بواسطة قوة يساوي انتقال الطاقة المرتبط بتأثيرها. ويمكن أن يغير الشغل طاقة حركة الجسم أو طاقته الكامنة بحسب النظام والقوى المؤثرة.|تعريف الشغل;انتقال الطاقة;مثال",
            "قارن بين الطاقة الحركية وطاقة الوضع.|ترتبط الطاقة الحركية بحركة الجسم وتعتمد على كتلته ومربع سرعته، بينما ترتبط طاقة الوضع بموضع الجسم أو ترتيبه في مجال قوى. ويمكن تحول إحداهما إلى الأخرى مع حفظ الطاقة الكلية في نظام مناسب.|تعريف الطاقة الحركية;تعريف طاقة الوضع;التحول والحفظ",
            "اشرح شروط حدوث التسارع المركزي في الحركة الدائرية.|يتغير اتجاه السرعة المتجهة باستمرار في الحركة الدائرية، لذلك يوجد تسارع مركزي يتجه نحو مركز الدائرة. ويزداد مقداره بزيادة مربع السرعة ويقل بزيادة نصف القطر عند ثبوت السرعة.|تغير الاتجاه;اتجاه التسارع;العلاقة بالمقدار",
            "وضح العلاقة بين التردد والزمن الدوري.|التردد هو عدد الاهتزازات في الثانية، والزمن الدوري هو الزمن اللازم لاهتزازة واحدة. وهما كميتان متبادلتان بحيث f=1/T.|تعريف التردد;تعريف الزمن الدوري;العلاقة الرياضية",
            "قارن بين الموجات المستعرضة والطولية.|في الموجة المستعرضة يكون اهتزاز جزيئات الوسط عموديًا على اتجاه الانتشار، أما في الطولية فيكون موازيًا له. وتظهر القمم والقيعان في الأولى والتضاغطات والتخلخلات في الثانية.|اتجاه الاهتزاز في المستعرضة;اتجاه الاهتزاز في الطولية;مثال",
            "اشرح ظاهرة الانكسار.|يحدث الانكسار عندما تنتقل موجة من وسط إلى آخر فتتغير سرعتها، وقد يتغير اتجاه انتشارها إذا دخلت بزاوية. ويظل التردد ثابتًا عند عبور الحد الفاصل في الظروف المعتادة.|انتقال بين وسطين;تغير السرعة;تغير الاتجاه والتردد",
            "وضح الفرق بين الانعكاس والحيود.|الانعكاس هو ارتداد الموجة عن سطح أو حاجز، أما الحيود فهو انتشارها حول حافة أو عبر فتحة. ويتأثر وضوح الحيود بمقارنة أبعاد الفتحة بالطول الموجي.|تعريف الانعكاس;تعريف الحيود;عامل يؤثر في الحيود",
            "اشرح شروط التداخل البناء والهدام للموجات.|يحدث التداخل البناء عندما تصل الموجات متفقة في الطور فتزداد السعة، ويحدث الهدام عندما تصل متعاكسة في الطور فتقل السعة وقد تنعدم في الحالة المثالية.|اتفاق الطور;تعاكس الطور;أثر كل حالة",
            "عرف شدة التيار وفرق الجهد والمقاومة.|شدة التيار معدل مرور الشحنة، وفرق الجهد الشغل لكل وحدة شحنة بين نقطتين، والمقاومة ممانعة مرور التيار. وترتبط هذه الكميات بقانون أوم في الظروف المناسبة.|تعريف التيار;تعريف الجهد;تعريف المقاومة",
            "اشرح قانون أوم مع توضيح شروط تطبيقه.|ينص قانون أوم على أن فرق الجهد عبر موصل يتناسب طرديًا مع شدة التيار عند ثبوت درجة الحرارة والظروف الفيزيائية، وتكتب العلاقة V=IR.|العلاقة الرياضية;التناسب;ثبات الظروف",
            "قارن بين توصيل المقاومات على التوالي والتوازي.|في التوالي يمر التيار نفسه في كل مقاومة وتتوزع فروق الجهد، أما في التوازي فيتساوى فرق الجهد على الفروع وتتوزع شدة التيار. وتختلف المقاومة المكافئة في الحالتين.|التيار في التوالي;الجهد في التوازي;المقاومة المكافئة",
            "اشرح الحث الكهرومغناطيسي وقانون فاراداي.|ينشأ جهد مستحث عندما يتغير الفيض المغناطيسي خلال دائرة. ويتناسب مقدار القوة الدافعة المستحثة مع المعدل الزمني لتغير الفيض، ويعتمد اتجاهها على قاعدة لنز.|تغير الفيض;تولد الجهد;العلاقة الزمنية",
            "وضح معنى قاعدة لنز.|تحدد قاعدة لنز اتجاه التيار المستحث بحيث يكون المجال الناتج عنه معارضًا للتغير في الفيض المغناطيسي الذي سبب الحث. وتعبر عن حفظ الطاقة في عملية الحث.|اتجاه التيار المستحث;معارضة التغير;صلة حفظ الطاقة",
            "اشرح مبدأ عمل المحول الكهربائي.|يعتمد المحول على الحث المتبادل؛ فالتيار المتردد في الملف الابتدائي ينشئ فيضًا مغناطيسيًا متغيرًا في القلب، فيستحث جهدًا في الملف الثانوي. وتتحدد نسبة الجهد بعدد لفات الملفين في المحول المثالي.|التيار المتردد;الفيض المتغير;نسبة اللفات والجهد",
            "اشرح التأثير الكهروضوئي وما الذي يحدده تردد الضوء.|يحدث التأثير الكهروضوئي عندما يحرر الضوء إلكترونات من سطح مادة إذا تجاوز تردده التردد الحرج. وترتبط طاقة الفوتون بتردده، بينما تؤثر شدة الضوء في عدد الفوتونات الساقطة.|تحرير الإلكترونات;التردد الحرج;طاقة الفوتون",
            "وضح معنى عمر النصف في النشاط الإشعاعي.|عمر النصف هو الزمن اللازم لانخفاض عدد الأنوية غير المتحللة إلى نصف قيمته. وبعد كل فترة مماثلة يتبقى نصف العدد الذي كان موجودًا في بدايتها.|التعريف;التناقص إلى النصف;تتابع الفترات"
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
        return mcq.take(49) + essays
    }

    private fun biologyConceptExpansion(): List<BankQuestion> {
        val concepts = listOf(
            "الخلية|الوحدة التركيبية والوظيفية الأساسية للكائن الحي",
            "الغشاء البلازمي|حاجز شبه منفذ ينظم انتقال المواد من الخلية وإليها",
            "النواة|عضية تحتوي معظم المادة الوراثية في الخلايا حقيقية النواة",
            "الميتوكوندريا|عضية يحدث فيها معظم التنفس الهوائي وإنتاج ATP",
            "الريبوسوم|تركيب خلوي تتم عليه عملية بناء البروتين",
            "DNA|حمض نووي يحمل المعلومات الوراثية",
            "الجين|جزء من DNA يحمل معلومات لإنتاج RNA أو بروتين وظيفي",
            "الكروموسوم|تركيب من DNA وبروتينات يحمل الجينات",
            "الأليل|إحدى الصور البديلة للجين في موضع محدد",
            "الطراز الجيني|تركيب الأليلات الذي يحمله الفرد",
            "الطراز الظاهري|الصفات التي تظهر على الكائن نتيجة تفاعل الجينات والبيئة",
            "الطفرة|تغير في المادة الوراثية قد ينتقل إلى الأجيال بحسب نوع الخلية",
            "الانقسام المتساوي|انقسام ينتج خليتين متماثلتين وراثيًا غالبًا وتحملان العدد نفسه من الكروموسومات",
            "الانقسام الاختزالي|انقسام ينتج خلايا أحادية المجموعة الكروموسومية ويخفض العدد إلى النصف",
            "المشيج|خلية تناسلية أحادية المجموعة الكروموسومية",
            "الإخصاب|اتحاد المشيجين لتكوين اللاقحة",
            "اللاقحة|الخلية الناتجة عن اتحاد المشيجين",
            "الإنزيم|عامل حفاز حيوي يسرع التفاعلات دون أن يستهلك نهائيًا",
            "الركيزة|المادة التي يرتبط بها الإنزيم ويؤثر فيها",
            "الموقع النشط|منطقة في الإنزيم ترتبط بها الركيزة ويحدث عندها التفاعل",
            "الأيض|مجموع تفاعلات البناء والهدم داخل الكائن الحي",
            "التنفس الخلوي|عمليات تحرر الطاقة من المواد العضوية لتكوين ATP",
            "البناء الضوئي|عملية تحول فيها النباتات طاقة الضوء إلى طاقة كيميائية مخزنة",
            "ATP|جزيء ينقل الطاقة القابلة للاستخدام داخل الخلية",
            "الاتزان الداخلي|تنظيم الظروف الداخلية للكائن ضمن حدود مناسبة",
            "المناعة|قدرة الجسم على مقاومة مسببات المرض",
            "المستضد|مادة يتعرف إليها الجهاز المناعي وقد تحفز استجابة مناعية",
            "الجسم المضاد|بروتين مناعي يرتبط بمستضد محدد",
            "اللقاح|مستحضر يحفز الجهاز المناعي لتكوين حماية أو ذاكرة مناعية",
            "الهرمون|رسول كيميائي تنتجه خلايا أو غدد وينظم نشاط خلايا مستهدفة",
            "العصبون|خلية متخصصة في استقبال ونقل الإشارات العصبية",
            "المشبك العصبي|منطقة اتصال تنتقل عبرها الإشارة من خلية عصبية إلى أخرى أو إلى خلية مستهدفة",
            "الفعل المنعكس|استجابة سريعة لا إرادية لمنبه عبر قوس انعكاسية",
            "النظام البيئي|مجموعة الكائنات الحية والعوامل غير الحية وتفاعلاتها",
            "الجماعة الحيوية|أفراد النوع نفسه يعيشون في منطقة وزمن محددين",
            "المجتمع الحيوي|جماعات الأنواع المختلفة التي تعيش وتتفاعل في منطقة",
            "الموطن|المكان الذي يعيش فيه الكائن وتتوفر فيه احتياجاته",
            "السلسلة الغذائية|مسار يوضح انتقال الطاقة والغذاء بين كائنات متتابعة",
            "الشبكة الغذائية|مجموعة سلاسل غذائية متداخلة في نظام بيئي",
            "التنوع الحيوي|تنوع الجينات والأنواع والنظم البيئية",
            "الانتخاب الطبيعي|اختلاف نجاح الأفراد في البقاء والتكاثر تبعًا لصفات موروثة",
            "التكيف|صفة موروثة تساعد الكائن على البقاء والتكاثر في بيئته",
            "التطور|تغير الصفات الوراثية الموروثة في الجماعات عبر الأجيال",
            "النوع|مجموعة كائنات يمكنها التزاوج طبيعيًا وإنتاج نسل خصب وفق المفهوم الشائع",
            "المنتج|كائن يصنع مادته العضوية من مواد غير عضوية غالبًا باستخدام الطاقة",
            "المستهلك|كائن يحصل على الطاقة بتناول كائنات أخرى أو موادها",
            "المحلل|كائن يفكك بقايا الكائنات والمواد العضوية ويعيد عناصرها للبيئة",
            "المحافظة الحيوية|إجراءات حماية الأنواع والموائل والموارد الطبيعية",
            "التعبير الجيني|استخدام المعلومات الموجودة في الجين لإنتاج RNA أو ناتج وظيفي"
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
            "اشرح كيف يسهم تضاعف DNA في حفظ المعلومات الوراثية.|ينفصل شريطا DNA ويعمل كل منهما قالبًا لتكوين شريط مكمل، فتنتج جزيئتان تحمل كل منهما شريطًا قديمًا وآخر جديدًا. ويساعد ذلك على انتقال المعلومات الوراثية عند انقسام الخلية.|انفصال الشريطين;التكامل القاعدي;التضاعف شبه المحافظ",
            "قارن بين الانقسام المتساوي والانقسام الاختزالي.|ينتج الانقسام المتساوي غالبًا خليتين متماثلتين لهما عدد الكروموسومات نفسه، ويسهم في النمو والتجديد. أما الاختزالي فيتضمن انقسامين وينتج خلايا أحادية المجموعة، ويسهم في تكوين الأمشاج والتنوع الوراثي.|عدد الانقسامات والنواتج;عدد الكروموسومات;الوظيفة",
            "وضح العلاقة بين الجين والكروموسوم والطراز الجيني.|الجين جزء من DNA يقع في موضع على كروموسوم، وقد يوجد في صور أليلية مختلفة. ومجموعة الأليلات التي يحملها الفرد تمثل طرازه الجيني الذي يسهم مع البيئة في ظهور الصفات.|تعريف الجين;موقعه على الكروموسوم;علاقته بالطراز الجيني",
            "اشرح كيف تؤثر الطفرات في التنوع الوراثي.|تغير الطفرة تسلسل المادة الوراثية وقد تنشئ أليلًا جديدًا. وقد تكون محايدة أو ضارة أو نافعة بحسب أثرها والبيئة، وإذا حدثت في خلايا تناسلية فقد تنتقل إلى النسل.|تغير المادة الوراثية;اختلاف أثر الطفرة;إمكانية انتقالها",
            "وضح دور الإنزيمات في التفاعلات الحيوية.|تعمل الإنزيمات عوامل حفازة تخفض طاقة التنشيط وتسرع التفاعلات. وترتبط الركيزة بالموقع النشط، وتتأثر كفاءة الإنزيم بعوامل مثل الحرارة ودرجة الحموضة.|التحفيز;الموقع النشط والركيزة;العوامل المؤثرة",
            "قارن بين البناء الضوئي والتنفس الخلوي.|يخزن البناء الضوئي الطاقة في مركبات عضوية باستخدام الضوء، بينما يحرر التنفس الخلوي الطاقة من المركبات العضوية لتكوين ATP. وترتبط العمليتان بتبادل المواد والطاقة في الأنظمة الحية.|اتجاه تحويل الطاقة;المواد الداخلة والناتجة;دور ATP",
            "اشرح أهمية ATP للخلية.|يعمل ATP ناقلًا للطاقة؛ إذ يمكن لتحلله إلى ADP وفوسفات أن يمد التفاعلات التي تحتاج طاقة. ويعاد تكوينه خلال عمليات مثل التنفس الخلوي.|وظيفته كناقل طاقة;تحلله;إعادة تكوينه",
            "وضح كيف يحافظ الجسم على الاتزان الداخلي.|تستشعر آليات التنظيم التغيرات الداخلية، ثم تنشط استجابات تعيد المتغير نحو نطاق مناسب، وغالبًا تعمل بتغذية راجعة سالبة. ومن أمثلتها تنظيم درجة الحرارة وسكر الدم.|استشعار التغير;استجابة تنظيمية;التغذية الراجعة",
            "اشرح الفرق بين المستضد والجسم المضاد.|المستضد مادة يتعرف إليها الجهاز المناعي وقد تحفز استجابة، أما الجسم المضاد فهو بروتين تنتجه خلايا مناعية ويرتبط بمستضد محدد للمساعدة في التعامل معه.|تعريف المستضد;تعريف الجسم المضاد;العلاقة بينهما",
            "وضح كيف تسهم اللقاحات في الوقاية.|تعرض اللقاحات الجهاز المناعي لمستضد أو تعليمات آمنة مرتبطة به، فيتكون رد مناعي وذاكرة تساعد على الاستجابة بسرعة عند التعرض اللاحق للمسبب.|تحفيز الجهاز المناعي;تكوين الذاكرة;تقليل خطر المرض أو شدته",
            "اشرح طريقة انتقال الإشارة عبر المشبك الكيميائي.|عند وصول جهد الفعل إلى نهاية العصبون تفرز حويصلات ناقلًا عصبيًا في الشق المشبكي، فيرتبط بمستقبلات الخلية التالية وقد يغير نشاطها.|وصول جهد الفعل;إفراز الناقل;ارتباط المستقبلات",
            "وضح مكونات قوس الفعل المنعكس.|تتضمن القوس المنعكسة مستقبلًا حسيًا وعصبونًا حسيًا ومركزًا عصبيًا وعصبونًا حركيًا ومستجيبًا. وتسمح هذه البنية باستجابة سريعة لا إرادية لمنبه.|المستقبل;المسار الحسي والمركز;المسار الحركي والمستجيب",
            "قارن بين الجماعة الحيوية والمجتمع الحيوي والنظام البيئي.|الجماعة تضم أفراد النوع الواحد في منطقة، والمجتمع يضم جماعات أنواع مختلفة، أما النظام البيئي فيشمل المجتمع والعوامل غير الحية والتفاعلات بينها.|تعريف الجماعة;تعريف المجتمع;تعريف النظام البيئي",
            "اشرح انتقال الطاقة عبر السلسلة الغذائية.|تنتقل الطاقة من المنتجين إلى المستهلكين عبر التغذي، ويفقد جزء كبير منها في كل مستوى بسبب العمليات الحيوية والحرارة. لذلك تقل الطاقة المتاحة عادة كلما ارتفعنا في المستويات الغذائية.|دور المنتجين;انتقال الطاقة;فقد الطاقة",
            "وضح أهمية المحللات في النظام البيئي.|تفكك المحللات بقايا الكائنات والفضلات، وتعيد العناصر الغذائية إلى البيئة لتستخدمها المنتجات من جديد. وبذلك تسهم في دورات المادة واستمرار النظام البيئي.|تفكيك المواد العضوية;إعادة العناصر;صلة ذلك بالمنتجات",
            "اشرح كيف يعمل الانتخاب الطبيعي.|توجد اختلافات وراثية بين أفراد الجماعة، وقد تمنح بعض الصفات أصحابها فرصة أكبر للبقاء والتكاثر في بيئة معينة. ومع توارث هذه الصفات قد تتغير نسبها عبر الأجيال.|تنوع موروث;اختلاف النجاح التكاثري;تغير تردد الصفات",
            "ناقش أهمية التنوع الحيوي.|يدعم التنوع الحيوي استقرار النظم البيئية ويوفر موارد وخدمات مثل التلقيح وتنقية المياه والموارد الوراثية. ويساعد حفظ الموائل وتقليل التلوث والاستغلال المفرط على حمايته.|مفهوم التنوع;فوائده البيئية;وسائل الحماية",
            "وضح الفرق بين الطراز الجيني والطراز الظاهري.|الطراز الجيني هو تركيب الأليلات التي يحملها الفرد، أما الطراز الظاهري فهو الصفات الملحوظة الناتجة عن تفاعل التركيب الوراثي مع البيئة.|تعريف الطراز الجيني;تعريف الطراز الظاهري;أثر البيئة",
            "اشرح كيف يسهم التعبير الجيني في تكوين البروتين.|تنسخ المعلومات من DNA إلى RNA رسول، ثم تقرأ الريبوسومات شفراته وتجمع الأحماض الأمينية في ترتيب محدد لتكوين سلسلة عديد الببتيد التي قد تطوى لتصبح بروتينًا وظيفيًا.|النسخ;الترجمة;تكوين سلسلة الأحماض الأمينية"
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
        return mcq.take(49) + essays.take(19)
    }

    private fun historyConceptExpansion(): List<BankQuestion> {
        val concepts = listOf(
            "المصدر التاريخي الأولي|وثيقة أو أثر معاصر للحدث أو صادر عن شاهد عليه",
            "المصدر التاريخي الثانوي|عمل لاحق يفسر الأحداث اعتمادًا على مصادر ومعلومات سابقة",
            "التسلسل الزمني|ترتيب الأحداث وفق زمن وقوعها",
            "العصر التاريخي|فترة زمنية تتسم بخصائص أو تحولات مميزة",
            "الحضارة|منجزات المجتمع المادية والفكرية والتنظيمية عبر الزمن",
            "الدولة|كيان سياسي له سكان وإقليم وسلطة ونظام حكم",
            "السيادة|سلطة الدولة العليا واستقلال قرارها داخل حدودها وخارجها",
            "الدستور|القواعد الأساسية التي تنظم سلطات الدولة وحقوق الأفراد",
            "المواطنة|انتماء الفرد إلى الدولة وما يرتبط به من حقوق وواجبات",
            "الاحتلال|سيطرة قوة خارجية على إقليم أو دولة",
            "الاستعمار|سيطرة دولة على أخرى لاستغلال مواردها أو التحكم في شؤونها",
            "المقاومة|جهود منظمة أو شعبية لمواجهة السيطرة أو العدوان",
            "الثورة|تغير سياسي أو اجتماعي واسع يسعى إلى إعادة تشكيل النظام القائم",
            "الإصلاح|تعديل الأوضاع أو المؤسسات لمعالجة أوجه القصور",
            "النهضة|حركة تجدد وتقدم في مجالات الفكر أو الاقتصاد أو المجتمع",
            "الاستقلال|تحرر الدولة من السيطرة الخارجية وممارسة سيادتها",
            "القومية|شعور بالانتماء المشترك يرتبط باللغة أو التاريخ أو الثقافة أو المصالح",
            "الدبلوماسية|إدارة العلاقات الدولية بالتفاوض والتمثيل",
            "المعاهدة|اتفاق رسمي بين دولتين أو أكثر تحكمه قواعد القانون الدولي",
            "التحالف|اتفاق تعاون بين أطراف لتحقيق مصالح أو أهداف مشتركة",
            "التوازن الدولي|توزيع القوة بين الدول بما يمنع انفراد طرف بالهيمنة",
            "الحرب الباردة|تنافس وصراع سياسي واستراتيجي دون مواجهة عسكرية مباشرة شاملة بين القوتين الرئيسيتين",
            "تقرير المصير|حق الشعوب في اختيار وضعها السياسي ومستقبلها",
            "تصفية الاستعمار|إنهاء السيطرة الاستعمارية ونيل الشعوب استقلالها",
            "المشاركة السياسية|إسهام المواطنين في صنع القرار والشأن العام",
            "الرأي العام|اتجاهات ومواقف قطاع من المجتمع تجاه قضية عامة",
            "البرلمان|مؤسسة تمثيلية تتولى التشريع والرقابة وفق النظام الدستوري",
            "الحكومة|السلطة أو الجهاز التنفيذي الذي يدير شؤون الدولة",
            "الشرعية|قبول السلطة أو القرار استنادًا إلى أساس قانوني أو دستوري أو اجتماعي",
            "التمثيل النيابي|اختيار ممثلين يتحدثون باسم المواطنين داخل مؤسسة تشريعية",
            "التنمية الاقتصادية|تحسن مستدام في الإنتاج والدخل والفرص ومستوى المعيشة",
            "التصنيع|توسع الإنتاج باستخدام المنشآت والآلات والعمليات الصناعية",
            "التحديث|تطوير المؤسسات والأساليب لتواكب التغيرات والمعارف",
            "الهجرة|انتقال الأفراد من مكان إلى آخر للإقامة المؤقتة أو الدائمة",
            "التحضر|زيادة سكان المدن واتساع نمط الحياة الحضري",
            "البنية الأساسية|شبكات ومرافق مثل الطرق والطاقة والمياه والاتصالات",
            "التجارة|تبادل السلع والخدمات بين الأفراد أو المناطق أو الدول",
            "الضرائب|مبالغ إلزامية تحصلها الدولة لتمويل الخدمات والإنفاق العام",
            "التأميم|نقل ملكية أصول أو منشآت إلى الدولة",
            "الخصخصة|نقل ملكية أو إدارة بعض الأنشطة من القطاع العام إلى الخاص",
            "المنظمة الدولية|كيان تنشئه دول أو أطراف متعددة للتعاون في أهداف مشتركة",
            "الأمن الجماعي|مبدأ تعاون الأطراف لمواجهة تهديد السلام أو العدوان",
            "الوساطة|قيام طرف ثالث بتقريب وجهات النظر بين أطراف النزاع",
            "التسوية السلمية|حل النزاع بوسائل غير عسكرية مثل التفاوض أو التحكيم",
            "الهدنة|اتفاق مؤقت لوقف القتال",
            "الاستمرارية التاريخية|بقاء بعض المؤسسات أو الظواهر عبر فترات زمنية",
            "التغير التاريخي|تحول الأوضاع أو الأفكار أو المؤسسات مع مرور الزمن",
            "السبب التاريخي|عامل أسهم في وقوع حدث أو تطور",
            "النتيجة التاريخية|أثر ترتب على حدث أو قرار أو تحول",
            "المقارنة التاريخية|دراسة أوجه الشبه والاختلاف بين فترتين أو حدثين"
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
            "وضح أهمية التمييز بين المصدر التاريخي الأولي والثانوي.|يقدم المصدر الأولي مادة قريبة من الحدث أو صادرة عن شاهد عليه، بينما يفسر المصدر الثانوي الأحداث اعتمادًا على مصادر سابقة. ويساعد الجمع بينهما ونقدهما على بناء فهم تاريخي أكثر دقة.|تعريف المصدر الأولي;تعريف المصدر الثانوي;أهمية المقارنة والنقد",
            "اشرح كيف يساعد التسلسل الزمني على فهم الأحداث التاريخية.|يرتب التسلسل الزمني الأحداث وفق وقوعها، فيوضح ما سبق وما لحق، ويساعد على تتبع العلاقات بين الأسباب والنتائج وتجنب الخلط بين الفترات.|ترتيب الأحداث;تحديد السابق واللاحق;فهم العلاقة السببية",
            "ناقش العلاقة بين الاستقلال والسيادة.|يعني الاستقلال تحرر الدولة من السيطرة الخارجية، بينما تعبر السيادة عن سلطتها العليا واستقلال قرارها. ويتيح الاستقلال ممارسة السيادة، لكن ترسيخها يحتاج مؤسسات قادرة واعترافًا وعلاقات دولية مستقرة.|تعريف الاستقلال;تعريف السيادة;العلاقة بينهما",
            "اشرح أثر الدستور في تنظيم الدولة.|يحدد الدستور قواعد الحكم واختصاصات السلطات، وينظم العلاقة بينها، ويقرر الحقوق والواجبات الأساسية. ويساعد الالتزام به على ضبط السلطة وحماية الحقوق وتوفير إطار قانوني مستقر.|تنظيم السلطات;تحديد الحقوق والواجبات;سيادة القانون",
            "وضح الفرق بين الاحتلال والاستعمار.|يشير الاحتلال إلى سيطرة قوة خارجية على إقليم، أما الاستعمار فيتضمن غالبًا مشروعًا أوسع للسيطرة السياسية أو الاقتصادية واستغلال الموارد. وقد يرتبط الاحتلال بممارسات استعمارية لكنه ليس مرادفًا لكل أبعادها.|تعريف الاحتلال;تعريف الاستعمار;المقارنة",
            "ناقش دور المقاومة في حركات التحرر الوطني.|تسهم المقاومة في رفض السيطرة الخارجية وحشد المجتمع للمطالبة بالحقوق والاستقلال. وقد تتخذ أشكالًا سياسية أو شعبية أو ثقافية، وتتأثر نتائجها بالتنظيم والظروف الداخلية والدولية.|رفض السيطرة;تنوع الوسائل;أثر التنظيم والظروف",
            "اشرح كيف يمكن تحليل أسباب حدث تاريخي.|يبدأ التحليل بتحديد الحدث وسياقه الزمني والمكاني، ثم التمييز بين الأسباب المباشرة والعميقة، وفحص الأدلة ومقارنة التفسيرات، مع تجنب اختزال الحدث في سبب واحد دون دليل.|تحديد السياق;تمييز أنواع الأسباب;فحص الأدلة",
            "وضح الفرق بين السبب والنتيجة في دراسة التاريخ.|السبب عامل أسهم في وقوع الحدث، أما النتيجة فهي أثر ترتب عليه. وقد تكون للحدث أسباب متعددة ونتائج قصيرة وطويلة المدى، لذلك ينبغي ترتيبها وربطها بالأدلة.|تعريف السبب;تعريف النتيجة;تعدد الأسباب والنتائج",
            "ناقش أهمية المشاركة السياسية للمواطنين.|تتيح المشاركة السياسية للمواطنين التعبير عن آرائهم والتأثير في القرارات ومراقبة أداء المؤسسات. كما تعزز المسؤولية العامة عندما تتم بوسائل سلمية وقانونية قائمة على المعرفة واحترام حقوق الآخرين.|التعبير عن الرأي;المساءلة;الوسائل القانونية والسلمية",
            "اشرح دور الدبلوماسية في تسوية النزاعات.|توفر الدبلوماسية قنوات للتواصل والتفاوض وتبادل المقترحات، وقد تساعد الوساطة على تقريب المواقف. وتقلل التسوية السلمية تكاليف الصراع وتحافظ على فرص التعاون.|التواصل والتفاوض;الوساطة;فوائد التسوية",
            "وضح معنى التوازن الدولي وأهميته.|يعني التوازن الدولي توزيع القوة بحيث لا تنفرد دولة أو مجموعة بالهيمنة بسهولة. وقد يؤثر في التحالفات والسياسات، لكنه لا يضمن السلام وحده إذا غابت الثقة والقواعد المشتركة.|توزيع القوة;أثره في العلاقات;حدوده",
            "قارن بين التأميم والخصخصة.|التأميم ينقل ملكية منشآت أو أصول إلى الدولة، بينما الخصخصة تنقل الملكية أو الإدارة إلى القطاع الخاص. ويعتمد تقييم كل سياسة على أهدافها وكفاءتها وآثارها الاجتماعية والاقتصادية.|تعريف التأميم;تعريف الخصخصة;مقارنة الآثار",
            "اشرح كيف يؤثر التصنيع في المجتمع والاقتصاد.|يمكن للتصنيع أن يزيد الإنتاج ويوفر فرص عمل ويدعم الصادرات، لكنه يحتاج إلى مهارات وبنية أساسية وطاقة، وقد يسبب ضغوطًا بيئية إذا غابت الضوابط.|زيادة الإنتاج;فرص العمل;المتطلبات والآثار البيئية",
            "وضح العلاقة بين الهجرة والتحضر.|قد تؤدي الهجرة إلى المدن إلى زيادة سكانها واتساع العمران والطلب على الخدمات. ويمكن أن تدعم سوق العمل، لكنها تفرض تحديات في الإسكان والنقل والتخطيط إذا لم تواكبها البنية الأساسية.|انتقال السكان;زيادة سكان المدن;الفرص والتحديات",
            "ناقش أهمية المنظمات الدولية في التعاون بين الدول.|توفر المنظمات الدولية إطارًا للحوار والتنسيق ووضع قواعد مشتركة والتعامل مع قضايا عابرة للحدود. وتتوقف فاعليتها على تعاون الأعضاء والموارد واحترام الاتفاقات.|التنسيق;القواعد المشتركة;شروط الفاعلية",
            "اشرح مبدأ الأمن الجماعي.|يقوم الأمن الجماعي على اعتبار تهديد السلام أو العدوان قضية تهم الأطراف المشاركة، والتعاون لاتخاذ تدابير مشتركة لمواجهته. ويتطلب ذلك التزامًا سياسيًا وآليات فعالة للتنسيق.|تهديد مشترك;التعاون;الالتزام والآليات",
            "وضح كيف يميز المؤرخ بين الحقيقة والتفسير.|الحقيقة التاريخية ادعاء تدعمه وثائق أو شواهد قابلة للفحص، أما التفسير فيربط الوقائع ويشرح أسبابها ومعانيها. ويجب أن يعلن المؤرخ أدلته وحدودها وأن يراجع التفسيرات عند ظهور مصادر جديدة.|الوقائع والأدلة;التفسير;نقد المصادر",
            "ناقش أهمية المواطنة في بناء الدولة الحديثة.|تقوم المواطنة على الانتماء والحقوق والواجبات والمساواة أمام القانون. وتدعم مشاركة المواطنين واحترام التنوع والثقة في المؤسسات استقرار الدولة وتماسك المجتمع.|الحقوق والواجبات;المساواة;المشاركة والتماسك",
            "اشرح كيف تؤثر البنية الأساسية في التنمية.|تسهل الطرق والطاقة والمياه والاتصالات حركة الأفراد والسلع وتدعم الإنتاج والخدمات. ويؤدي التخطيط والصيانة العادلة إلى رفع كفاءة الاستثمار وتحسين جودة الحياة.|أمثلة للبنية الأساسية;دعم الإنتاج والخدمات;أثر التخطيط",
            "اكتب فقرة تشرح أهمية دراسة التاريخ في فهم الحاضر.|تساعد دراسة التاريخ على فهم جذور المؤسسات والقضايا الراهنة، وملاحظة أثر القرارات والتحولات عبر الزمن. كما تنمي القدرة على نقد المصادر ومقارنة التجارب، دون افتراض أن الماضي يتكرر بالطريقة نفسها.|فهم الجذور;نقد المصادر;التعلم من التجارب"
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
        return mcq + essays
    }

    private fun geographyConceptExpansion(): List<BankQuestion> {
        val concepts = listOf(
            "خط العرض|دائرة وهمية تقيس البعد الزاوي شمال خط الاستواء أو جنوبه",
            "خط الطول|نصف دائرة وهمي يقيس البعد الزاوي شرق خط جرينتش أو غربه",
            "خط الاستواء|دائرة العرض الرئيسية التي تقسم الأرض إلى نصفين شمالي وجنوبي",
            "خط جرينتش|خط الطول المرجعي الذي تقاس منه خطوط الطول",
            "مقياس الرسم|النسبة بين المسافة على الخريطة والمسافة المناظرة على الطبيعة",
            "الخريطة الطبوغرافية|خريطة تمثل مظاهر السطح والارتفاعات باستخدام خطوط الكنتور ورموز أخرى",
            "خط الكنتور|خط يصل بين نقاط متساوية الارتفاع عن مستوى مرجعي",
            "نظم المعلومات الجغرافية|أنظمة لجمع البيانات المكانية وتخزينها وتحليلها وعرضها",
            "الاستشعار عن بعد|جمع معلومات عن الأجسام دون تماس مباشر معها",
            "الصورة الفضائية|صورة لسطح الأرض تلتقطها أجهزة محمولة على الأقمار الصناعية",
            "الطقس|حالة الجو في مكان وزمن قصير",
            "المناخ|متوسط أحوال الطقس وأنماطها خلال فترة طويلة",
            "الضغط الجوي|القوة الناتجة عن وزن عمود الهواء على وحدة المساحة",
            "الرطوبة|كمية بخار الماء الموجودة في الهواء",
            "الرياح|حركة الهواء من مناطق الضغط المرتفع إلى المنخفض مع تأثير عوامل أخرى",
            "الكتلة الهوائية|كمية كبيرة من الهواء تتشابه خصائصها الحرارية والرطوبية نسبيًا",
            "الجبهة الهوائية|منطقة انتقال تفصل بين كتلتين هوائيتين مختلفتين",
            "التصحر|تدهور الأراضي في المناطق الجافة وشبه الجافة بما يقلل إنتاجيتها",
            "التعرية|نحت ونقل المواد الصخرية أو التربة بفعل الماء أو الرياح أو الجليد",
            "التجوية|تفكك الصخور أو تحللها في موضعها دون نقلها",
            "حوض النهر|مساحة الأرض التي تصرف مياهها إلى نهر رئيسي وروافده",
            "خط تقسيم المياه|حد مرتفع يفصل بين أحواض التصريف المتجاورة",
            "المورد المتجدد|مورد يتجدد طبيعيًا خلال فترة زمنية مناسبة إذا أحسن استخدامه",
            "المورد غير المتجدد|مورد محدود يتكون ببطء شديد مقارنة بمعدل استهلاكه",
            "الكثافة السكانية|عدد السكان بالنسبة إلى وحدة المساحة",
            "النمو السكاني|التغير في عدد السكان خلال فترة نتيجة المواليد والوفيات والهجرة",
            "الزيادة الطبيعية|الفرق بين عدد المواليد وعدد الوفيات خلال فترة",
            "التركيب العمري|توزيع السكان إلى فئات عمرية مختلفة",
            "الهرم السكاني|رسم يوضح توزيع السكان حسب العمر والنوع",
            "الهجرة الداخلية|انتقال السكان من مكان إلى آخر داخل الدولة",
            "الهجرة الدولية|انتقال السكان عبر الحدود الدولية",
            "التحضر|زيادة نسبة السكان المقيمين في المدن واتساع الظاهرة الحضرية",
            "المدينة المستدامة|مدينة تدير مواردها وخدماتها بما يوازن بين الأبعاد البيئية والاقتصادية والاجتماعية",
            "التنمية المستدامة|تنمية تلبي احتياجات الحاضر دون الإضرار بقدرة الأجيال القادمة",
            "التغير المناخي|تحول طويل الأمد في أنماط المناخ ومتوسطاته",
            "الاحتباس الحراري|ارتفاع متوسط حرارة الأرض نتيجة زيادة غازات الدفيئة",
            "التنوع الحيوي|تنوع الكائنات الحية والجينات والنظم البيئية",
            "الأمن المائي|توافر مياه كافية وآمنة وإمكانية الوصول إليها بصورة مستدامة",
            "الأمن الغذائي|توافر الغذاء الآمن والمغذي وإمكانية الحصول عليه بانتظام",
            "الموقع الفلكي|تحديد مكان باستخدام دوائر العرض وخطوط الطول",
            "الموقع النسبي|تحديد مكان بالنسبة إلى أماكن أو ظواهر أخرى",
            "الإقليم الطبيعي|منطقة تتشابه في خصائص طبيعية مثل المناخ أو التضاريس",
            "الإقليم الوظيفي|منطقة ترتبط أجزاؤها بعلاقات وتفاعلات حول مركز أو وظيفة",
            "التضاريس|الأشكال المختلفة لسطح الأرض مثل الجبال والسهول والهضاب",
            "السهل الفيضي|أرض منخفضة تتكون من رواسب النهر على جانبي مجراه",
            "الدلتا|أرض رسوبية تتكون عند مصب النهر نتيجة ترسيب الرواسب",
            "الميناء|منشأة ساحلية تستقبل السفن وتخدم حركة النقل والتجارة",
            "الممر الملاحي|مسار مائي تستخدمه السفن للانتقال بين مناطق",
            "العولمة|تزايد الترابط والتبادل بين المجتمعات والاقتصادات عبر العالم",
            "التخطيط الإقليمي|تنظيم استخدام الأرض والأنشطة والخدمات على مستوى إقليم"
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
            "اشرح الفرق بين الطقس والمناخ.|الطقس يصف حالة الجو في مكان وزمن قصير، أما المناخ فيصف متوسط أحوال الطقس وأنماطها خلال فترة طويلة. ولذلك لا يكفي يوم بارد للحكم على مناخ منطقة.|تعريف الطقس;تعريف المناخ;الفرق الزمني",
            "وضح أهمية خطوط الطول ودوائر العرض في تحديد المواقع.|تستخدم دوائر العرض لتحديد البعد شمال خط الاستواء أو جنوبه، وتحدد خطوط الطول البعد شرق خط جرينتش أو غربه. ويساعد تقاطعهما على تحديد الموقع الفلكي بدقة.|وظيفة دوائر العرض;وظيفة خطوط الطول;تحديد الموقع",
            "اشرح كيف يستخدم مقياس الرسم في قراءة الخريطة.|يمثل مقياس الرسم العلاقة بين المسافة على الخريطة والمسافة الحقيقية. وتضرب المسافة المقاسة على الخريطة في مقام المقياس عند كتابته كنسبة 1 إلى n للحصول على المسافة المناظرة على الطبيعة.|تعريف المقياس;قراءة النسبة;تطبيق حسابي",
            "وضح فائدة خطوط الكنتور في الخرائط الطبوغرافية.|تصل خطوط الكنتور بين نقاط متساوية الارتفاع، ويساعد تقاربها على استنتاج شدة الانحدار بينما يدل تباعدها على انحدار ألطف. كما توضح أشكالها طبيعة التضاريس.|تعريف الخط;تقارب الخطوط والانحدار;استخدامها في تفسير السطح",
            "ناقش استخدامات نظم المعلومات الجغرافية.|تساعد نظم المعلومات الجغرافية على دمج البيانات المكانية وتحليلها، مثل اختيار مواقع الخدمات وتتبع التوسع العمراني وإدارة الموارد ومخاطر الكوارث. وتعتمد جودة النتائج على دقة البيانات وتحديثها.|جمع ودمج البيانات;تحليل مكاني;أمثلة تطبيقية",
            "اشرح الفرق بين الاستشعار عن بعد والعمل الميداني.|يجمع الاستشعار عن بعد البيانات من مسافة باستخدام أجهزة مثل الأقمار الصناعية، بينما يعتمد العمل الميداني على القياس والملاحظة المباشرة في الموقع. ويكمل الأسلوبان بعضهما لزيادة دقة التفسير.|تعريف الاستشعار;تعريف العمل الميداني;التكامل",
            "وضح أسباب التصحر وبعض وسائل الحد منه.|قد ينتج التصحر عن الجفاف وتدهور الغطاء النباتي والرعي الجائر وسوء إدارة التربة والمياه. ويمكن الحد منه بإدارة الرعي والتشجير وحماية التربة وترشيد استخدام المياه.|أسباب طبيعية وبشرية;آثار التصحر;وسائل المكافحة",
            "قارن بين التجوية والتعرية.|التجوية تفكك الصخور أو تحللها في موضعها، أما التعرية فتشمل نحت المواد ونقلها بعوامل مثل الماء والرياح. وقد تسبق التجوية عملية التعرية وتوفر لها الفتات الصخري.|تعريف التجوية;تعريف التعرية;العلاقة بينهما",
            "اشرح كيف تتكون الدلتا عند مصب النهر.|عندما تقل سرعة النهر عند المصب يفقد جزءًا من قدرته على حمل الرواسب، فتترسب المواد وتتراكم تدريجيًا وقد تتكون أرض دلتاوية تتفرع فيها المجاري.|انخفاض السرعة;ترسيب الرواسب;تراكم وتفرع المجاري",
            "وضح الفرق بين الموارد المتجددة وغير المتجددة.|تتجدد الموارد المتجددة طبيعيًا خلال مدد مناسبة إذا أديرت بحكمة، مثل الطاقة الشمسية والمياه المتجددة. أما غير المتجددة فتتكون ببطء شديد مثل الوقود الأحفوري والمعادن.|تعريف النوعين;أمثلة;أهمية الإدارة",
            "ناقش العوامل التي تؤثر في توزيع السكان.|يتأثر توزيع السكان بعوامل طبيعية مثل المناخ والمياه والتضاريس، وعوامل بشرية مثل فرص العمل والخدمات والنقل والاستقرار. وينتج عن تفاعلها تركز السكان في مناطق دون أخرى.|عوامل طبيعية;عوامل بشرية;تفاعل العوامل",
            "اشرح كيف يقرأ الهرم السكاني.|يعرض الهرم السكاني السكان حسب العمر والنوع، ويظهر اتساع القاعدة حجم الفئات الصغيرة نسبيًا بينما توضح الأجزاء العليا كبار السن. ويساعد شكله على استنتاج اتجاهات النمو والاحتياجات الخدمية.|الفئات العمرية;النوع;دلالات الشكل",
            "وضح الفرق بين الزيادة الطبيعية والنمو السكاني.|الزيادة الطبيعية هي الفرق بين المواليد والوفيات، أما النمو السكاني فيشمل أثر الزيادة الطبيعية والهجرة الوافدة والمغادرة. لذلك قد يختلف معدل النمو عن الزيادة الطبيعية.|تعريف الزيادة الطبيعية;تعريف النمو;دور الهجرة",
            "ناقش بعض آثار التحضر السريع.|قد يوسع التحضر فرص العمل والخدمات، لكنه قد يضغط على الإسكان والنقل والمياه والمرافق إذا سبق نمو المدن التخطيط. وتساعد إدارة الأراضي والنقل العام والخدمات على الحد من الآثار السلبية.|فرص التحضر;ضغوط الخدمات;حلول تخطيطية",
            "اشرح مفهوم التنمية المستدامة وأبعادها.|تهدف التنمية المستدامة إلى تلبية احتياجات الحاضر دون الإضرار بقدرة الأجيال القادمة، وتوازن بين الأبعاد الاقتصادية والاجتماعية والبيئية. ويتطلب ذلك كفاءة استخدام الموارد وعدالة توزيع الفرص.|التعريف;الأبعاد الثلاثة;التوازن طويل الأمد",
            "وضح أسباب التغير المناخي وآثاره المحتملة.|يسهم ارتفاع تركيز غازات الدفيئة الناتج عن أنشطة بشرية مثل حرق الوقود وإزالة الغابات في ارتفاع حرارة الأرض. وقد يؤثر ذلك في الأمطار ومستويات البحار والأنظمة البيئية والزراعة.|غازات الدفيئة;مصادر بشرية;آثار محتملة",
            "ناقش أهمية الأمن المائي والغذائي.|يرتبط الأمن المائي بإتاحة مياه كافية وآمنة، بينما يرتبط الأمن الغذائي بتوافر الغذاء وإمكانية الحصول عليه. ويعتمد تحقيقهما على الإدارة الرشيدة والابتكار والتعاون وحماية الموارد.|تعريف الأمن المائي;تعريف الأمن الغذائي;إجراءات داعمة",
            "اشرح الفرق بين الموقع الفلكي والموقع النسبي.|يحدد الموقع الفلكي باستخدام خطوط الطول ودوائر العرض، بينما يصف الموقع النسبي مكان المنطقة بالنسبة إلى مناطق أو ظواهر أخرى. ويكمل الوصفان فهم أهمية الموقع.|تعريف الموقع الفلكي;تعريف الموقع النسبي;مثال",
            "وضح كيف تؤثر الممرات الملاحية في التجارة العالمية.|تختصر الممرات الملاحية مسافات الرحلات وتربط الموانئ والأسواق، وقد يؤدي تعطلها إلى تأخير الشحن وارتفاع التكاليف. لذلك تكتسب أهميتها من موقعها وحجم التجارة التي تمر بها.|ربط الأسواق;تقليل الزمن والتكلفة;أثر التعطل",
            "ناقش دور التخطيط الإقليمي في تحسين جودة الحياة.|يساعد التخطيط الإقليمي على توزيع الخدمات والأنشطة واستخدامات الأراضي بصورة متوازنة، ويربط النقل والإسكان والموارد بالاحتياجات المتوقعة. ويقلل ذلك التفاوت والضغط على المدن إذا استند إلى بيانات دقيقة ومشاركة مجتمعية.|توزيع الخدمات;تنسيق استخدام الأرض;البيانات والمشاركة"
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
        return mcq + essays
    }

    private fun statisticsConceptExpansion(): List<BankQuestion> {
        val concepts = listOf(
            "المجتمع الإحصائي|جميع المفردات أو العناصر التي تستهدفها الدراسة",
            "العينة|جزء من المجتمع يختار لجمع البيانات وتحليلها",
            "المتغير|صفة أو خاصية يمكن أن تختلف قيمتها بين المفردات",
            "المتغير الكمي|متغير تقاس قيمه بالأعداد",
            "المتغير النوعي|متغير يصنف المفردات في فئات أو صفات",
            "المتغير المتقطع|متغير كمي يأخذ قيمًا منفصلة قابلة للعد",
            "المتغير المستمر|متغير كمي يمكن أن يأخذ أي قيمة ضمن مدى",
            "التكرار|عدد مرات ظهور قيمة أو فئة",
            "التكرار النسبي|نسبة تكرار الفئة إلى إجمالي التكرارات",
            "التكرار التراكمي|مجموع التكرارات حتى فئة معينة",
            "المتوسط الحسابي|مجموع القيم مقسومًا على عددها",
            "الوسيط|القيمة التي تقع في منتصف البيانات بعد ترتيبها",
            "المنوال|القيمة الأكثر تكرارًا في مجموعة البيانات",
            "المدى|الفرق بين أكبر قيمة وأصغر قيمة",
            "التباين|مقياس لمتوسط مربعات انحراف القيم عن المتوسط",
            "الانحراف المعياري|الجذر التربيعي الموجب للتباين",
            "الربيعيات|قيم تقسم البيانات المرتبة إلى أربعة أجزاء متساوية تقريبًا",
            "المئين|قيمة يقع دونها مقدار محدد من النسب المئوية للبيانات",
            "القيمة المتطرفة|قيمة بعيدة بصورة ملحوظة عن معظم القيم",
            "التوزيع التكراري|تنظيم البيانات في فئات مع بيان تكرار كل فئة",
            "التوزيع الطبيعي|توزيع متماثل جرسي الشكل تتساوى فيه مقاييس المركز الأساسية",
            "الالتواء|مقياس لاتجاه وعدم تماثل شكل التوزيع",
            "الارتباط|مقياس لاتجاه وقوة العلاقة بين متغيرين",
            "الانحدار|أسلوب إحصائي لنمذجة العلاقة والتنبؤ بقيمة متغير من آخر",
            "معامل الارتباط|قيمة تلخص اتجاه وقوة العلاقة الخطية بين متغيرين",
            "الاحتمال|مقياس عددي لمدى إمكانية وقوع حدث",
            "فضاء العينة|مجموعة جميع النواتج الممكنة للتجربة العشوائية",
            "الحدث|مجموعة من النواتج في فضاء العينة",
            "الحدثان المستقلان|حدثان لا يؤثر وقوع أحدهما في احتمال وقوع الآخر",
            "الاحتمال الشرطي|احتمال وقوع حدث مع العلم بوقوع حدث آخر",
            "التباديل|ترتيبات يهم فيها ترتيب العناصر",
            "التوافيق|اختيارات لا يهم فيها ترتيب العناصر",
            "المتغير العشوائي|متغير عددي ترتبط قيمه بنواتج تجربة عشوائية",
            "القيمة المتوقعة|المتوسط النظري لقيم المتغير العشوائي مرجحًا باحتمالاتها",
            "التحيز في العينة|ميل طريقة الاختيار إلى تمثيل بعض الفئات دون غيرها",
            "العينة الطبقية|عينة تسحب من طبقات المجتمع لضمان تمثيلها",
            "العينة العنقودية|عينة تختار فيها مجموعات أو عناقيد من المجتمع",
            "العينة المنتظمة|عينة تختار وفق فاصل ثابت بعد بداية عشوائية",
            "الحصر الشامل|جمع البيانات من جميع مفردات المجتمع",
            "المعلمة|قيمة عددية تصف خاصية في المجتمع الإحصائي",
            "الإحصاءة|قيمة تحسب من بيانات العينة وتستخدم لتقدير معلمة",
            "فترة الثقة|مدى يقدر أن يحتوي معلمة المجتمع وفق مستوى ثقة محدد",
            "الفرض الصفري|افتراض إحصائي يمثل عدم وجود أثر أو فرق وفق صياغة الاختبار",
            "الفرض البديل|الادعاء الذي يناقض الفرض الصفري",
            "القيمة الاحتمالية|احتمال الحصول على نتيجة مساوية أو أشد تطرفًا بافتراض صحة الفرض الصفري",
            "مستوى الدلالة|حد يحدد مسبقًا لاتخاذ قرار إحصائي بشأن الفرض الصفري",
            "السببية|علاقة يكون فيها تغير عامل سببًا في تغير عامل آخر",
            "السلسلة الزمنية|بيانات تسجل متغيرًا عبر فترات زمنية متتابعة",
            "الرقم القياسي|مقياس يقارن مستوى ظاهرة بالنسبة إلى فترة أو قيمة أساس",
            "المتوسط المرجح|متوسط تحسب فيه مساهمة كل قيمة وفق وزن محدد"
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
            "قارن بين المجتمع الإحصائي والعينة.|المجتمع هو جميع المفردات المستهدفة بالدراسة، أما العينة فهي جزء منه تجمع منه البيانات. وتستخدم العينة لتوفير الوقت والتكلفة بشرط أن تكون طريقة اختيارها مناسبة وتمثيلية.|تعريف المجتمع;تعريف العينة;أهمية التمثيل",
            "وضح الفرق بين المتغير الكمي والنوعي.|المتغير الكمي يعبر عن قيم عددية يمكن إجراء عمليات حسابية مناسبة عليها، بينما المتغير النوعي يصف فئات أو صفات مثل نوع المهنة. ويحدد نوع المتغير طريقة تلخيص البيانات.|تعريف الكمي;تعريف النوعي;أمثلة",
            "اشرح الفرق بين المتوسط والوسيط والمنوال.|المتوسط مجموع القيم مقسومًا على عددها، والوسيط القيمة الوسطى بعد الترتيب، والمنوال الأكثر تكرارًا. وقد يختلف اختيار المقياس الأنسب بحسب شكل التوزيع ووجود قيم متطرفة.|تعريف المقاييس الثلاثة;أثر القيم المتطرفة;اختيار المقياس",
            "وضح كيف يؤثر وجود قيمة متطرفة في المتوسط الحسابي.|يتأثر المتوسط بكل قيمة لأنه يعتمد على مجموع البيانات، لذلك قد تسحبه قيمة متطرفة بعيدًا عن معظم القيم. أما الوسيط فعادة أقل تأثرًا لأنه يعتمد على ترتيب القيم.|اعتماد المتوسط على كل القيم;تأثير القيمة المتطرفة;مقارنة الوسيط",
            "اشرح العلاقة بين التباين والانحراف المعياري.|يقيس التباين متوسط مربعات انحراف القيم عن المتوسط، والانحراف المعياري هو الجذر التربيعي للتباين. ويعبر كلاهما عن تشتت البيانات، لكن وحدة الانحراف المعياري هي وحدة البيانات الأصلية.|تعريف التباين;تعريف الانحراف;الوحدة",
            "وضح فائدة التكرار النسبي والتكرار التراكمي.|يساعد التكرار النسبي على مقارنة الفئات كنسب من الإجمالي، بينما يوضح التكرار التراكمي عدد أو نسبة المشاهدات التي لا تتجاوز فئة معينة. ويستخدم كل منهما بحسب هدف التحليل.|تعريف النسبي;تعريف التراكمي;استخدام مناسب",
            "قارن بين التوزيع الطبيعي والتوزيع الملتوي.|التوزيع الطبيعي متماثل حول مركزه، بينما يكون التوزيع الملتوي غير متماثل ويمتد ذيله في أحد الاتجاهين. ويؤثر شكل التوزيع في تفسير مقاييس المركز والتشتت.|تماثل الطبيعي;عدم تماثل الملتوي;أثر الشكل",
            "اشرح معنى الارتباط ولماذا لا يثبت السببية.|يقيس الارتباط اتجاه وقوة العلاقة بين متغيرين، لكنه لا يثبت أن أحدهما سبب الآخر؛ فقد توجد عوامل ثالثة أو مصادفة أو اتجاه عكسي. ويتطلب إثبات السببية تصميمًا ودليلًا مناسبين.|تعريف الارتباط;عدم إثبات السببية;العوامل البديلة",
            "وضح الفرق بين الانحدار والارتباط.|يلخص الارتباط قوة واتجاه العلاقة بين متغيرين، أما الانحدار فيبني نموذجًا يصف العلاقة ويستخدم لتقدير أو التنبؤ بقيمة متغير اعتمادًا على آخر. ولا يعني نجاح التنبؤ إثبات السببية.|وظيفة الارتباط;وظيفة الانحدار;التحفظ بشأن السببية",
            "اشرح معنى الاحتمال الشرطي.|هو احتمال وقوع حدث بعد معرفة أن حدثًا آخر قد وقع، ويحسب بقسمة احتمال تقاطع الحدثين على احتمال الحدث المعطى إذا كان موجبًا.|التعريف;التقاطع;شرط المقام",
            "قارن بين الحدثين المستقلين وغير المستقلين.|يكون الحدثان مستقلين إذا لم يغير وقوع أحدهما احتمال الآخر، ويمكن التعبير عن ذلك بضرب احتماليهما للحصول على احتمال التقاطع. أما غير المستقلين فيتأثر أحدهما بمعلومة وقوع الآخر.|تعريف الاستقلال;العلاقة الرياضية;المقارنة",
            "وضح الفرق بين التباديل والتوافيق.|تستخدم التباديل عندما يكون ترتيب العناصر مهمًا، أما التوافيق فتستخدم عندما يكون المطلوب اختيار مجموعة دون اعتبار ترتيبها. لذلك تختلف الصيغ بحسب طبيعة المسألة.|أهمية الترتيب;عدم أهمية الترتيب;مثال",
            "اشرح لماذا يجب أن تكون العينة ممثلة للمجتمع.|تساعد العينة الممثلة على تقليل التحيز وجعل التقديرات أقرب إلى خصائص المجتمع. وإذا استبعدت فئات مهمة فقد تعكس النتائج آراء أو صفات جزء محدد فقط.|تقليل التحيز;تمثيل الفئات;أثر ضعف التمثيل",
            "قارن بين العينة الطبقية والعنقودية.|تقسم العينة الطبقية المجتمع إلى طبقات ثم تسحب مفردات من كل طبقة، بينما تختار العينة العنقودية مجموعات كاملة أو بعضها. ويعتمد الاختيار على بنية المجتمع وهدف الدراسة.|تقسيم الطبقات;اختيار العناقيد;الفرق في السحب",
            "وضح معنى فترة الثقة.|فترة الثقة مدى يحسب من بيانات العينة بطريقة ترتبط بمستوى ثقة محدد، ويستخدم لتقدير معلمة المجتمع. ولا تعني أن المعلمة تتغير عشوائيًا داخل الفترة بعد حسابها.|تعريف الفترة;دورها في التقدير;تفسير مستوى الثقة",
            "اشرح دور الفرض الصفري والفرض البديل في اختبار الفروض.|يمثل الفرض الصفري حالة مرجعية مثل عدم وجود فرق أو أثر، بينما يمثل الفرض البديل وجود فرق أو أثر وفق صياغة السؤال. وتستخدم بيانات العينة لتقييم مدى توافقها مع الفرض الصفري.|تعريف الفرض الصفري;تعريف البديل;استخدام بيانات العينة",
            "وضح معنى القيمة الاحتمالية في اختبار الفروض.|القيمة الاحتمالية هي احتمال الحصول على نتيجة مساوية أو أشد تطرفًا من المشاهدة إذا كان الفرض الصفري صحيحًا. ولا تمثل احتمال أن يكون الفرض الصفري نفسه صحيحًا.|التعريف;ارتباطها بالفرض الصفري;تجنب التفسير الخاطئ",
            "اشرح فائدة السلسلة الزمنية في دراسة الظواهر.|ترتب السلسلة الزمنية القيم حسب الزمن، مما يسمح بملاحظة الاتجاهات والتغيرات الموسمية والتقلبات. ويجب الانتباه إلى أثر الأحداث الاستثنائية وطريقة جمع البيانات عند التفسير.|ترتيب زمني;اكتشاف الاتجاهات;التحفظ عند التفسير",
            "وضح أهمية الرقم القياسي في المقارنات الاقتصادية.|يقارن الرقم القياسي مستوى ظاهرة في فترة بفترة أساس، مثل الأسعار أو الإنتاج. ويجب فهم سنة الأساس والأوزان وطريقة الحساب قبل تفسير التغير.|فترة الأساس;المقارنة;الأوزان والمنهج",
            "ناقش أهمية عرض النتائج الإحصائية بوضوح.|يساعد الجدول أو الرسم المناسب على توصيل النتائج بسرعة، لكن ينبغي كتابة عنوان ووحدات ومصدر واضح وتجنب المقياس المضلل. كما يجب تفسير النتائج دون تعميم يتجاوز العينة.|اختيار العرض;العناوين والوحدات;تفسير مسؤول"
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
        return mcq + essays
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
        )
    }

    fun forSubject(grade:String,system:String,track:String,subject:String):List<BankQuestion> {
        // Original practice questions are shown as app-authored practice, never as official past papers.
        // Keep the user's saved question bank visible; sourceLabel distinguishes practice from official sources.
        val subjectAliases = when (subject) {
            "اللغة الأجنبية الأولى" -> setOf("اللغة الأجنبية الأولى", "اللغة الإنجليزية")
            "اللغة الإنجليزية" -> setOf("اللغة الإنجليزية", "اللغة الأجنبية الأولى")
            else -> setOf(subject)
        }
        return data.filter {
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
