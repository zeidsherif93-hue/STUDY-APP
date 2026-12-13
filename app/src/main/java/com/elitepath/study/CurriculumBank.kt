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
    ) + mathematicsExpansion()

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
            val curriculumMap = remember(grade, system, track) { CurriculumCatalog.mapFor(grade, system, track) }
            Card(colors=CardDefaults.cardColors(containerColor=Color(0xFF173B4A).copy(alpha=.48f)),shape=RoundedCornerShape(16.dp)) {
                Column(Modifier.fillMaxWidth().padding(12.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                    Text("خريطة المسار الدراسي",color=Color(0xFFFFD27D),fontWeight=FontWeight.Bold)
                    Text("المشتركة بين المسارات: ${curriculumMap.commonSubjects.joinToString(" • ").ifBlank { "لا توجد مواد مشتركة محددة" }}",color=Color.White,fontSize=12.sp)
                    Text("مواد المسار: ${curriculumMap.pathwaySubjects.joinToString(" • ").ifBlank { "لا توجد مواد تخصصية منفصلة" }}",color=Color.White,fontSize=12.sp)
                    if(curriculumMap.nonExamSubjects.isNotEmpty()) Text("أنشطة أو مواد موضحة بأنها غير مضافة: ${curriculumMap.nonExamSubjects.joinToString(" • ")}",color=Color(0xFFFFD27D),fontSize=12.sp)
                    Text("القائمة المعروضة إرشادية وتحتاج مطابقة دورية مع آخر نشرة رسمية للوزارة أو القطاع الأزهري.",color=Color.White.copy(alpha=.78f),fontSize=10.sp)
                }
            }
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
                        if(answer.isNotBlank()){val result=EssayAnswerEvaluator.evaluate(q.modelAnswer,q.acceptedMethods,q.rubric,answer);Text("مؤشر تطابق الكلمات: "+result.coveragePercent+"% — مؤشر آلي مبدئي وليس درجة امتحان.",color=Color(0xFFFFC76A),fontSize=12.sp);Text("عدد الكلمات المقروءة: "+result.answerWordCount,color=fg,fontSize=11.sp);if(result.structureFeedback.isNotEmpty()){Text("ملاحظات لتحسين بناء الإجابة:",color=Color(0xFFFFC76A),fontWeight=FontWeight.Bold,fontSize=12.sp);result.structureFeedback.forEach { note -> Text("• "+note,color=fg,fontSize=12.sp) }};if(result.totalCriteria>0){Text("عناصر المراجعة التي ظهرت في إجابتك: "+result.matchedCriteria+" من "+result.totalCriteria,color=Color(0xFFFFC76A),fontSize=12.sp);if(result.missingCriteria.isNotEmpty())Text("راجع هذه العناصر: "+result.missingCriteria.joinToString(" • "),color=fg,fontSize=12.sp)};Text("نموذج الإجابة: "+q.modelAnswer,color=fg,fontSize=13.sp);Text("طرق وأفكار بديلة: "+q.acceptedMethods.joinToString(" • "),color=fg,fontSize=12.sp);Text("عناصر التقييم: "+q.rubric.joinToString(" • "),color=fg,fontSize=12.sp)}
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
