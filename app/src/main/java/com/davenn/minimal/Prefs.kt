package com.davenn.minimal

import android.content.Context

/** Everything the app remembers. One SharedPreferences file, shared by the
 *  launcher, the control screen and the guard (they all run in one process). */
class Prefs(ctx: Context) {
    private val sp = ctx.applicationContext.getSharedPreferences("minimal", Context.MODE_PRIVATE)

    /** Packages shown on the home screen, in order. */
    var homeApps: List<String>
        get() = sp.getString("home", null)?.split(',')?.filter { it.isNotBlank() } ?: DEFAULT_HOME
        set(v) = sp.edit().putString("home", v.joinToString(",")).apply()

    /** Apps that stay off the home screen but may open when another app asks
     *  (a camera from Messages, say). */
    var allowedExtra: Set<String>
        get() = sp.getStringSet("allowed", emptySet())!!.toSet()
        set(v) = sp.edit().putStringSet("allowed", v).apply()

    /** The davenn.com glucose read token (X-BG-Token). Never hardcoded: the site's repo is public. */
    var bgToken: String
        get() = sp.getString("bg_token", "") ?: ""
        set(v) = sp.edit().putString("bg_token", v.trim()).apply()

    var unlockedUntil: Long
        get() = sp.getLong("unlocked_until", 0)
        set(v) = sp.edit().putLong("unlocked_until", v).apply()

    /** When the current unlock request was started, or 0 for none. */
    var unlockRequestedAt: Long
        get() = sp.getLong("unlock_requested_at", 0)
        set(v) = sp.edit().putLong("unlock_requested_at", v).apply()

    fun isUnlocked() = System.currentTimeMillis() < unlockedUntil

    companion object {
        /** Wait before the unlock phrase can be typed. Long enough to let an urge pass. */
        const val WAIT_MS = 10 * 60_000L
        /** After the wait, how long the phrase box stays open before the request lapses. */
        const val TYPE_WINDOW_MS = 5 * 60_000L
        /** How long everything stays open once unlocked. */
        const val UNLOCK_MS = 15 * 60_000L

        const val PHRASE = "i am choosing to open the rest of my phone"

        val DEFAULT_HOME = listOf(
            "com.google.android.apps.messaging", // Messages
            "com.google.android.dialer",         // Phone
            "com.google.android.gm",             // Gmail
            "com.anthropic.claude",              // Claude
        )

        /** Plain names for the defaults; anything else uses the app's own label. */
        val LABELS = mapOf(
            "com.google.android.apps.messaging" to "Texts",
            "com.google.android.dialer" to "Phone",
            "com.google.android.gm" to "Email",
            "com.anthropic.claude" to "Claude",
        )
    }
}
