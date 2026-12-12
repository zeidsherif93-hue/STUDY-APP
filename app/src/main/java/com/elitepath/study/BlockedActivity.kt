package com.elitepath.study

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.view.Gravity
import android.graphics.Color

class BlockedActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(36, 36, 36, 36)
            setBackgroundColor(Color.rgb(16, 21, 34))
        }
        val message = TextView(this).apply {
            text = "التطبيق ده مش ضمن التطبيقات المسموح بها في جلسة التركيز. ارجع للمذاكرة أو أوقف الجلسة من التطبيق."
            textSize = 22f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        val button = Button(this).apply {
            text = "العودة للمذاكرة"
            setOnClickListener { returnToStudy() }
        }
        layout.addView(message)
        layout.addView(button)
        setContentView(layout)
    }
    private fun returnToStudy() {
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP))
        finish()
    }
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { returnToStudy() }
}