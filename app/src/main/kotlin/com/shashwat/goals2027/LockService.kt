package com.shashwat.goals2027

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.content.pm.PackageManager
import android.view.accessibility.AccessibilityEvent
import java.time.LocalDateTime

/**
 * When the weekly check-in is overdue and strict mode is on, opening any app that is not on
 * the allow list brings the check-in screen to the front first. It never reads screen content.
 */
class LockService : AccessibilityService() {
    private var lastLaunch = 0L

    private val allowKeywords = listOf(
        "systemui", "launcher", ".home", "inputmethod", "keyboard", "gboard",
        "dialer", "telecom", "incallui", "phone", "contacts", "emergency",
        "settings", "permissioncontroller", "packageinstaller",
        "zerodha", "kite", "groww", "upstox", "angel", "dhan", "fyers", "icici", "5paisa",
        "hdfc", "sbi", "axis", "kotak", "paytm", "paisa", "bhim", "bank", "pay",
        "maps"
    )

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        Store.init(applicationContext)
        if (!Store.strict) return
        if (pkg == packageName || isAllowed(pkg)) return
        if (!Logic.lockDue(LocalDateTime.now())) return
        val now = System.currentTimeMillis()
        if (now - lastLaunch < 2500) return
        lastLaunch = now
        val i = Intent(this, MainActivity::class.java)
            .addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
            .putExtra("lock", true)
        startActivity(i)
    }

    override fun onInterrupt() {}

    private fun isAllowed(pkg: String): Boolean {
        val p = pkg.lowercase()
        if (allowKeywords.any { p.contains(it) }) return true
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val homePkg = packageManager
            .resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
        return homePkg != null && homePkg == pkg
    }
}
