package com.davenn.minimal

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextClock
import android.widget.TextView
import android.window.OnBackInvokedDispatcher

/**
 * The home screen: time, date, glucose, and the few allowed apps as plain
 * words. Long-press the time to reach the control screen.
 */
class HomeActivity : Activity() {
    private lateinit var prefs: Prefs
    private lateinit var apps: LinearLayout
    private lateinit var bg: TextView
    private lateinit var notice: TextView
    private val handler = Handler(Looper.getMainLooper())

    private val tick = object : Runnable {
        override fun run() {
            refreshGlucose()
            handler.postDelayed(this, 60_000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
        }
        padForBars(root, dp(32))

        val clock = TextClock(this).apply {
            format12Hour = "h:mm"
            format24Hour = "H:mm"
            textSize = 72f
            setTextColor(WHITE)
            typeface = MONO
            setPadding(0, dp(48), 0, 0)
            setOnLongClickListener {
                startActivity(Intent(this@HomeActivity, ControlActivity::class.java))
                true
            }
        }
        val date = TextClock(this).apply {
            format12Hour = "EEEE, MMMM d"
            format24Hour = "EEEE, d MMMM"
            textSize = 18f
            setTextColor(GRAY)
            typeface = MONO
        }
        bg = text("", 24f).apply {
            setPadding(0, dp(28), 0, 0)
            setOnClickListener { refreshGlucose() }
        }

        apps = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        notice = text("", 14f, Color.parseColor("#E0B040")).apply {
            setPadding(0, dp(24), 0, 0)
            setOnClickListener { startActivity(Intent(this@HomeActivity, ControlActivity::class.java)) }
        }

        root.addView(clock)
        root.addView(date)
        root.addView(bg)
        root.addView(View(this), LinearLayout.LayoutParams(0, 0, 1f)) // pushes apps down, within thumb reach
        root.addView(apps)
        root.addView(notice)
        setContentView(root)

        // Back does nothing on the home screen.
        if (Build.VERSION.SDK_INT >= 33) {
            onBackInvokedDispatcher.registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT
            ) { }
        }
    }

    @Deprecated("Pre-Android 13 back handling")
    override fun onBackPressed() { /* stay home */ }

    override fun onResume() {
        super.onResume()
        renderApps()
        renderNotice()
        handler.removeCallbacks(tick)
        handler.post(tick)
    }

    override fun onPause() {
        handler.removeCallbacks(tick)
        super.onPause()
    }

    private fun renderApps() {
        apps.removeAllViews()
        for (pkg in prefs.homeApps) {
            val launch = packageManager.getLaunchIntentForPackage(pkg)
            val label = Prefs.LABELS[pkg] ?: try {
                packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
            } catch (e: Exception) { pkg }
            val row = text(label.lowercase(), 34f, if (launch != null) WHITE else DIM).apply {
                setPadding(0, dp(10), 0, dp(10))
                gravity = Gravity.START
                if (launch != null) setOnClickListener { startActivity(launch) }
            }
            apps.addView(row)
        }
    }

    private fun renderNotice() {
        val msg = when {
            !Allow.guardEnabled(this) -> "guard is off: hidden apps can still open. tap to set up"
            !isDefaultHome() -> "not your home screen yet. tap to set up"
            prefs.isUnlocked() -> "unlocked until ${timeText(prefs.unlockedUntil)}"
            else -> ""
        }
        notice.text = msg
        notice.visibility = if (msg.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun isDefaultHome(): Boolean {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val res = packageManager.resolveActivity(home, 0)
        return res?.activityInfo?.packageName == packageName
    }

    private fun timeText(ms: Long): String =
        android.text.format.DateFormat.getTimeFormat(this).format(java.util.Date(ms))

    private fun refreshGlucose() {
        val token = prefs.bgToken
        if (token.isBlank()) { bg.visibility = View.GONE; return }
        bg.visibility = View.VISIBLE
        Thread {
            val r = Glucose.fetch(token)
            runOnUiThread {
                if (r == null) {
                    bg.text = "glucose: no reading"
                    bg.setTextColor(DIM)
                } else {
                    bg.text = Glucose.format(r)
                    bg.setTextColor(if (r.minutesAgo >= Glucose.STALE_MIN) DIM else WHITE)
                }
            }
        }.start()
    }
}
