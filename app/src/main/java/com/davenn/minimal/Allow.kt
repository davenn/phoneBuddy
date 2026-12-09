package com.davenn.minimal

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.provider.Telephony
import android.telecom.TelecomManager
import android.view.inputmethod.InputMethodManager

/** Decides which apps may be in front while the phone is locked down. */
object Allow {
    /** Always allowed: the system itself, calls (including emergency calls),
     *  permission and share dialogs, and the photo picker. Settings and the
     *  Play Store are deliberately absent: they are the ways out. */
    private val ALWAYS = setOf(
        "android",
        "com.android.systemui",
        "com.android.phone",
        "com.android.server.telecom",
        "com.google.android.dialer",
        "com.android.emergency",
        "com.google.android.apps.safetyhub",
        "com.android.permissioncontroller",
        "com.google.android.permissioncontroller",
        "com.android.intentresolver",
        "com.android.providers.media.module",
        "com.google.android.providers.media.module",
        "com.google.android.gms",                 // Google sign-in and account dialogs
        "com.google.android.apps.nexuslauncher",  // Pixel's recents screen; apps opened from it are still checked
    )

    fun isAllowed(ctx: Context, prefs: Prefs, pkg: String): Boolean {
        if (pkg == ctx.packageName) return true
        if (pkg in ALWAYS) return true
        if (pkg in prefs.homeApps || pkg in prefs.allowedExtra) return true
        if (isKeyboard(ctx, pkg)) return true
        if (pkg == defaultDialer(ctx) || pkg == defaultSms(ctx)) return true
        return false
    }

    /** Any installed keyboard, not just the default one: a keyboard must never be blocked. */
    fun isKeyboard(ctx: Context, pkg: String): Boolean {
        val default = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
            ?.substringBefore('/')
        if (pkg == default) return true
        val imm = ctx.getSystemService(InputMethodManager::class.java) ?: return false
        return imm.inputMethodList.any { it.packageName == pkg }
    }

    private fun defaultDialer(ctx: Context): String? =
        (ctx.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager)?.defaultDialerPackage

    private fun defaultSms(ctx: Context): String? =
        Telephony.Sms.getDefaultSmsPackage(ctx)

    /** Whether the guard is switched on in Accessibility settings. */
    fun guardEnabled(ctx: Context): Boolean {
        val me = ComponentName(ctx, GuardService::class.java)
        val list = Settings.Secure.getString(
            ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return list.split(':').any { ComponentName.unflattenFromString(it) == me }
    }

    /** Locked means the guard is on and no unlock is running. With the guard
     *  off nothing is enforced anyway, so the control screen opens freely. */
    fun locked(ctx: Context, prefs: Prefs) = guardEnabled(ctx) && !prefs.isUnlocked()
}
