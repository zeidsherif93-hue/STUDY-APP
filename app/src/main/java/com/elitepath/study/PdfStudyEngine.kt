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

    fun makePracticeQuestions(text: String, limit: Int, optionCount: Int = 4): List<StudyQuestion> {
        val stopWords = setOf(
            "الذي", "التي", "الذين", "هذا", "هذه", "ذلك", "تلك", "هناك", "من", "إلى", "على", "عن",
            "في", "أن", "إن", "كان", "كانت", "يكون", "تكون", "هو", "هي", "هم", "هن", "مع", "ما",
            "كما", "قد", "كل", "بعد", "قبل", "بين", "عند", "حيث", "حتى", "ثم", "أو", "وهو", "وهي",
            "the", "this", "that", "with", "from", "have", "has", "were", "was", "are", "and", "for"
        )
        val sentences = text.replace('\n', ' ')
            .split(Regex("(?<=[.!؟])\\s+|(?<=؛)\\s+"))
            .map { it.trim() }
            .filter { it.length in 45..300 && it.split(Regex("\\s+")).size >= 8 }
            .distinct()
        val allWords = sentences.flatMap { sentence ->
            Regex("[\\p{L}\\p{N}]{4,}").findAll(sentence).map { it.value }.toList()
        }.filter { it.lowercase() !in stopWords }.distinct()
        if (sentences.isEmpty() || allWords.size < 4) return emptyList()

        val generated = mutableListOf<StudyQuestion>()
        val usedAnswers = mutableSetOf<String>()
        sentences.shuffled().forEach { sentence ->
            if (generated.size >= limit.coerceAtLeast(0)) return@forEach
            val matches = Regex("[\\p{L}\\p{N}]{4,}").findAll(sentence)
                .filter { it.value.lowercase() !in stopWords && it.value !in usedAnswers }
                .toList()
            val target = matches.shuffled().firstOrNull() ?: return@forEach
            val answer = target.value
            val distractors = allWords.asSequence()
                .filter { it != answer && it.lowercase() != answer.lowercase() }
                .filter { kotlin.math.abs(it.length - answer.length) <= 4 }
                .distinct()
                .shuffled()
                .take((optionCount - 1).coerceIn(2, 4))
                .toList()
            if (distractors.size < (optionCount - 1).coerceIn(2, 4)) return@forEach

            val masked = sentence.replaceRange(target.range, "ــــــــــــ")
            val choices = (distractors + answer).shuffled()
            usedAnswers += answer
            generated += StudyQuestion(
                prompt = "اختر المصطلح الذي يكمل العبارة من النص:",
                options = choices,
                correctIndex = choices.indexOf(answer),
                explanation = "موضع الكلمة في النص الأصلي: $sentence"
            ).let { question ->
                question.copy(prompt = question.prompt + "\n" + masked)
            }
        }
        return generated
    }

    fun splitIntoLessons(text: String): List<String> = text
        .split(Regex("\\n\\s*\\n+"))
        .map { it.trim() }
        .filter { it.length >= 80 }
}
