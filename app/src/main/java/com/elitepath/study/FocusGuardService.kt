package com.elitepath.study

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.content.pm.PackageManager
import android.view.accessibility.AccessibilityEvent
import android.os.SystemClock

class FocusGuardService : AccessibilityService() {
    private var lastBlockedPackage: String? = null
    private var lastBlockedAt: Long = 0L
    private var homePackageName: String? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        homePackageName = packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo?.packageName
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val prefs = getSharedPreferences("study_focus", MODE_PRIVATE)
        if (!prefs.getBoolean("focus_active", false)) return

        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName || pkg == "com.android.systemui" || pkg == "com.android.settings") return

        if (pkg == homePackageName) return

        val allowed = prefs.getStringSet("allowed_apps", emptySet()) ?: emptySet()
        if (pkg in allowed) return

        val now = SystemClock.elapsedRealtime()
        if (pkg == lastBlockedPackage && now - lastBlockedAt < 900L) return
        lastBlockedPackage = pkg
        lastBlockedAt = now

        val block = Intent(this, BlockedActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            .putExtra("blocked_package", pkg)
        startActivity(block)
    }

    override fun onInterrupt() = Unit
}
