package com.elitepath.study

import android.content.Context
import android.net.Uri
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class StudyQuestion(
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

object PdfStudyEngine {
    suspend fun extractText(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        PDFBoxResourceLoader.init(context.applicationContext)
        context.contentResolver.openInputStream(uri)?.use { stream ->
            PDDocument.load(stream).use { document ->
                PDFTextStripper().getText(document).trim()
            }
        } ?: throw IllegalStateException("تعذر فتح ملف PDF")
    }

    fun makePracticeQuestions(text: String, limit: Int): List<StudyQuestion> {
        val sentences = text.replace('\n', ' ')
            .split(Regex("(?<=[.!؟])\\s+|(?<=؛)\\s+"))
            .map { it.trim() }
            .filter { it.length in 45..260 && it.split(Regex("\\s+")).size >= 8 }
            .distinct()
        val candidates = sentences.mapNotNull { sentence ->
            val words = Regex("[\\p{L}\\p{N}]{4,}").findAll(sentence).map { it.value }.toList()
            val answer = words.firstOrNull { it.length >= 5 } ?: return@mapNotNull null
            val masked = sentence.replaceFirst(answer, "ــــــــــــ")
            val distractors = sentences.asSequence()
                .flatMap { Regex("[\\p{L}\\p{N}]{4,}").findAll(it).map { m -> m.value } }
                .filter { it != answer && it.length >= 4 }
                .distinct()
                .take(30)
                .toList()
                .shuffled()
                .take(3)
            if (distractors.size < 3) null else {
                val choices = (distractors + answer).shuffled()
                StudyQuestion(
                    prompt = "اختر الكلمة التي تكمل العبارة من الكتاب:\n$masked",
                    options = choices,
                    correctIndex = choices.indexOf(answer),
                    explanation = "الإجابة موجودة في النص المستخرج من الملف: $sentence"
                )
            }
        }
        return candidates.shuffled().take(limit.coerceAtLeast(0))
    }

    fun splitIntoLessons(text: String): List<String> = text
        .split(Regex("\\n\\s*\\n+"))
        .map { it.trim() }
        .filter { it.length >= 80 }
}
