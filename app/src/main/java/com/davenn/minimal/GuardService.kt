package com.davenn.minimal

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo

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
        frontAppPackage()?.let { check(it) }
    }

    override fun onServiceConnected() {
        prefs = Prefs(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        // Only ever act on a full app window. Keyboards, the notification
        // shade, pop-ups and overlays are never blocked: blocking the keyboard
        // made the unlock sentence impossible to type.
        val window = windows.firstOrNull { it.id == event.windowId }
        if (window != null && window.type != AccessibilityWindowInfo.TYPE_APPLICATION) return
        if (Allow.isKeyboard(this, pkg)) return
        check(pkg)
    }

    /** Package of the app window in front, ignoring keyboards and system windows. */
    private fun frontAppPackage(): String? =
        windows.firstOrNull { it.type == AccessibilityWindowInfo.TYPE_APPLICATION && it.isActive }
            ?.root?.packageName?.toString()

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
            val front = frontAppPackage()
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
