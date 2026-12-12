package com.elitepath.study

import android.content.Context
import android.graphics.Bitmap
import com.googlecode.tesseract.android.TessBaseAPI
import java.io.File

data class LocalOcrResult(val text: String, val confidence: Int)

object EssayPhotoOcr {
    /**
     * Runs fully on-device. The Arabic language model is bundled in app assets by CI.
     * No image or extracted text is uploaded.
     */
    fun recognizeArabic(context: Context, bitmap: Bitmap): LocalOcrResult {
        val root = File(context.filesDir, "study_ocr")
        val tessdata = File(root, "tessdata")
        if (!tessdata.exists() && !tessdata.mkdirs()) {
            throw IllegalStateException("تعذر تجهيز ملفات قراءة الصورة على الجهاز.")
        }
        val model = File(tessdata, "ara.traineddata")
        if (!model.exists() || model.length() < 1_000_000L) {
            context.assets.open("tessdata/ara.traineddata").use { input ->
                model.outputStream().use { output -> input.copyTo(output) }
            }
        }
        val api = TessBaseAPI()
        try {
            if (!api.init(root.absolutePath, "ara")) {
                throw IllegalStateException("تعذر تشغيل نموذج قراءة اللغة العربية.")
            }
            api.setImage(bitmap)
            val text = api.getUTF8Text().orEmpty().trim()
            val confidence = api.getMeanConfidence()
            return LocalOcrResult(text, confidence)
        } finally {
            api.recycle()
        }
    }
}
