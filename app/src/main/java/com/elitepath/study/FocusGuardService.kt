package com.elitepath.study

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent

class FocusGuardService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val prefs = getSharedPreferences("study_focus", MODE_PRIVATE)
        if (!prefs.getBoolean("focus_active", false)) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName || pkg == "com.android.systemui" || pkg == "com.android.launcher3") return
        val allowed = prefs.getStringSet("allowed_apps", emptySet()) ?: emptySet()
        if (pkg !in allowed) {
            val block = Intent(this, BlockedActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra("blocked_package", pkg)
            startActivity(block)
        }
    }
    override fun onInterrupt() = Unit
}