package com.davenn.minimal

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent

/**
 * The part that makes hidden apps hard to reach. Whenever a new window comes
 * to the front, it checks the app it belongs to; anything not allowed is sent
 * straight back to the home screen. That covers every back door at once:
 * notifications, recents, links, the share sheet, Settings, the Play Store.
 *
 * It reads only the package name of the front window. Nothing on screen is
 * read, stored or sent.
 */
class GuardService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var prefs: Prefs

    /** Runs when an unlock ends, so an app left open does not stay open. */
    private val relock = Runnable {
        rootInActiveWindow?.packageName?.toString()?.let { check(it) }
    }

    override fun onServiceConnected() {
        prefs = Prefs(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        check(pkg)
    }

    private fun check(pkg: String) {
        if (prefs.isUnlocked()) {
            handler.removeCallbacks(relock)
            handler.postDelayed(relock, prefs.unlockedUntil - System.currentTimeMillis() + 1_000)
            return
        }
        if (Allow.isAllowed(this, prefs, pkg)) return

        performGlobalAction(GLOBAL_ACTION_HOME)
        // Belt and braces: if Home was swallowed, open the launcher directly.
        handler.postDelayed({
            val front = rootInActiveWindow?.packageName?.toString()
            if (front != null && !Allow.isAllowed(this, prefs, front) && !prefs.isUnlocked()) {
                startActivity(
                    Intent(this, HomeActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                )
            }
        }, 400)
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
