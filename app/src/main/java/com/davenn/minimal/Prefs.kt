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

    /** Wait before the unlock sentence can be typed. 0 by default: the sentence alone. */
    var waitMinutes: Int
        get() = sp.getInt("wait_min", 0)
        set(v) = sp.edit().putInt("wait_min", v).apply()

    /** How long everything stays open once unlocked. */
    var unlockMinutes: Int
        get() = sp.getInt("unlock_min", 15)
        set(v) = sp.edit().putInt("unlock_min", v).apply()

    val waitMs get() = waitMinutes * 60_000L
    val unlockMs get() = unlockMinutes * 60_000L

    fun isUnlocked() = System.currentTimeMillis() < unlockedUntil

    companion object {
        /** After a wait, how long the sentence box stays open before the request lapses. */
        const val TYPE_WINDOW_MS = 5 * 60_000L

        /** Choices offered on the settings screen. */
        val WAIT_CHOICES = listOf(0, 1, 5, 10)
        val UNLOCK_CHOICES = listOf(5, 15, 30, 60)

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
