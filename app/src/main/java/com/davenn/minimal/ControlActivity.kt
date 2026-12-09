package com.davenn.minimal

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.app.role.RoleManager
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.InputType
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/**
 * Behind a long-press on the clock. While locked it offers only the way out:
 * type a sentence (after an optional wait), and everything opens for a set
 * time, 15 minutes by default. While unlocked (or before the guard is on) it is
 * the settings screen.
 */
class ControlActivity : Activity() {
    private lateinit var prefs: Prefs
    private lateinit var body: LinearLayout
    private val handler = Handler(Looper.getMainLooper())
    /** While waiting to unlock: redraw each second (that screen has no input to lose). */
    private val countdown = object : Runnable {
        override fun run() { render(); handler.postDelayed(this, 1_000) }
    }

    /** While unlocked: update only the time left, so typing in the settings is not wiped. */
    private var lockLine: TextView? = null
    private val unlockTicker = object : Runnable {
        override fun run() {
            val left = (prefs.unlockedUntil - System.currentTimeMillis()) / 1000
            if (left <= 0) { render(); return }
            lockLine?.text = "Locks again in %d:%02d.".format(left / 60, left % 60)
            handler.postDelayed(this, 1_000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.BLACK)
            addView(body)
        }
        padForBars(scroll, dp(24))
        setContentView(scroll)
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    override fun onPause() {
        handler.removeCallbacks(countdown)
        handler.removeCallbacks(unlockTicker)
        super.onPause()
    }

    private fun render() {
        handler.removeCallbacks(countdown)
        handler.removeCallbacks(unlockTicker)
        body.removeAllViews()
        if (Allow.locked(this, prefs)) renderLocked() else renderSettings()
    }

    // ---- Locked: the way out ------------------------------------------

    private fun renderLocked() {
        val now = System.currentTimeMillis()
        val started = prefs.unlockRequestedAt
        val wait = prefs.waitMs
        val readyAt = started + wait
        val lapsesAt = readyAt + Prefs.TYPE_WINDOW_MS

        heading("locked")

        when {
            // No wait set: straight to the sentence.
            wait == 0L -> sentenceBox()
            started == 0L || now > lapsesAt -> {
                prefs.unlockRequestedAt = 0
                para("Everything except your home apps is hidden. To open the rest of the phone, start an unlock. " +
                    "After a ${prefs.waitMinutes} minute wait you type a sentence, and everything stays open for " +
                    "${prefs.unlockMinutes} minutes.")
                button("start unlock") {
                    prefs.unlockRequestedAt = System.currentTimeMillis()
                    render()
                }
            }
            now < readyAt -> {
                val left = (readyAt - now) / 1000
                para("Unlock ready in %d:%02d. You can leave this screen; the wait keeps running.".format(left / 60, left % 60))
                button("cancel") { prefs.unlockRequestedAt = 0; render() }
                handler.postDelayed(countdown, 1_000)
            }
            else -> sentenceBox()
        }
    }

    private fun sentenceBox() {
        para("To open the rest of the phone for ${prefs.unlockMinutes} minutes, type this:")
        body.addView(text(Prefs.PHRASE, 18f).apply { setPadding(0, dp(8), 0, dp(8)) })
        val input = field("", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS)
        button("unlock") {
            if (input.text.toString().trim().lowercase() == Prefs.PHRASE) {
                unlockNow()
            } else {
                input.error = "not quite"
            }
        }
        para("Or, without typing, press and hold this for ${HOLD_MS / 1000} seconds:")
        holdButton()
        button("cancel") { prefs.unlockRequestedAt = 0; finish() }
    }

    private fun unlockNow() {
        prefs.unlockRequestedAt = 0
        prefs.unlockedUntil = System.currentTimeMillis() + prefs.unlockMs
        render()
    }

    /** An unlock that needs no keyboard, so a keyboard problem can never lock anyone out. */
    @SuppressLint("ClickableViewAccessibility")
    private fun holdButton() {
        val b = Button(this).apply {
            text = "hold to unlock"
            isAllCaps = false
            typeface = MONO
        }
        val done = Runnable { unlockNow() }
        b.setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    (v as Button).text = "keep holding…"
                    handler.postDelayed(done, HOLD_MS)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    handler.removeCallbacks(done)
                    (v as Button).text = "hold to unlock"
                }
            }
            true
        }
        body.addView(b)
    }

    // ---- Unlocked or guard off: settings ------------------------------------

    private fun renderSettings() {
        val guardOn = Allow.guardEnabled(this)
        heading(if (guardOn) "unlocked" else "setup")

        if (prefs.isUnlocked()) {
            lockLine = para("")
            button("lock now") { prefs.unlockedUntil = 0; finish() }
            unlockTicker.run()
        }

        section("1. home screen")
        val role = getSystemService(RoleManager::class.java)
        if (role.isRoleHeld(RoleManager.ROLE_HOME)) {
            para("Minimal is your home screen.")
        } else {
            para("Make Minimal the app that opens when you press Home.")
            button("make home screen") {
                @Suppress("DEPRECATION")
                startActivityForResult(role.createRequestRoleIntent(RoleManager.ROLE_HOME), 1)
            }
            button("choose in settings instead") { startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) }
        }

        section("2. guard")
        if (guardOn) {
            para("The guard is on. Hidden apps close as soon as they open.")
        } else {
            para("The guard is what keeps hidden apps closed. Turn on \"Minimal guard\" in Accessibility.\n\n" +
                "If Android says it is a restricted setting: go to Settings > Apps > Minimal, tap the three dots " +
                "at the top right, choose \"Allow restricted settings\", then come back and try again.")
            button("open accessibility") { disclose() }
            button("open app info") {
                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                    .setData(android.net.Uri.parse("package:$packageName")))
            }
        }

        section("3. glucose")
        para("Read token for davenn.com. Leave empty to hide the reading.")
        val token = field(prefs.bgToken, InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD)
        button("save token") {
            prefs.bgToken = token.text.toString()
            Toast.makeText(this, "saved", Toast.LENGTH_SHORT).show()
        }

        section("4. apps")
        para("home = on the home screen. allowed = hidden, but may open when another app asks (a camera from Messages, a link).")
        renderAppPicker()

        section("5. unlocking")
        para("Wait before you can type the unlock sentence. Only changeable while unlocked.")
        choices(Prefs.WAIT_CHOICES, prefs.waitMinutes, { if (it == 0) "none" else "$it min" }) {
            prefs.waitMinutes = it
        }
        para("How long the phone stays open after unlocking.")
        choices(Prefs.UNLOCK_CHOICES, prefs.unlockMinutes, { "$it min" }) {
            prefs.unlockMinutes = it
        }

        section("the rest of the phone")
        button("android settings") { startActivity(Intent(Settings.ACTION_SETTINGS)) }
        para("All apps:")
        for (app in launchableApps()) {
            body.addView(text(app.label, 18f, GRAY).apply {
                setPadding(0, dp(8), 0, dp(8))
                setOnClickListener { packageManager.getLaunchIntentForPackage(app.pkg)?.let { startActivity(it) } }
            })
        }
    }

    private fun renderAppPicker() {
        val home = prefs.homeApps.toMutableList()
        val allowed = prefs.allowedExtra.toMutableSet()
        for (app in launchableApps()) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, dp(4), 0, dp(4))
            }
            row.addView(text(app.label, 16f), LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(check("home", app.pkg in home) { on ->
                if (on) { if (app.pkg !in home) home += app.pkg } else home -= app.pkg
                prefs.homeApps = home
            })
            row.addView(check("allowed", app.pkg in allowed) { on ->
                if (on) allowed += app.pkg else allowed -= app.pkg
                prefs.allowedExtra = allowed
            })
            body.addView(row)
        }
    }

    private data class App(val pkg: String, val label: String)

    private fun launchableApps(): List<App> {
        val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(main, 0)
            .map { App(it.activityInfo.packageName, it.loadLabel(packageManager).toString()) }
            .filter { it.pkg != packageName }
            .distinctBy { it.pkg }
            .sortedBy { it.label.lowercase() }
    }

    /**
     * Google Play requires a prominent disclosure, and the person's consent,
     * before an app that is not an accessibility tool sends them to turn on
     * its accessibility service. Keep this text in step with the Play
     * Console's accessibility declaration.
     */
    companion object {
        const val HOLD_MS = 5_000L
    }

    private fun disclose() {
        AlertDialog.Builder(this)
            .setTitle("Minimal uses the Accessibility service")
            .setMessage(
                "Minimal's guard uses Android's Accessibility service to see which app has just " +
                "opened. If it is not one of the apps you allowed, Minimal returns you to the home " +
                "screen. That is the only thing it is used for.\n\n" +
                "The guard reads only the name of the app in front. It does not read what is on " +
                "your screen or what you type, and it collects, stores and shares no data.\n\n" +
                "You can turn it off in Accessibility settings while Minimal is unlocked."
            )
            .setPositiveButton("agree and open settings") { _, _ ->
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
            .setNegativeButton("not now", null)
            .show()
    }

    // ---- Tiny view builders --------------------------------------------------

    private fun heading(s: String) =
        body.addView(text(s, 34f).apply { setPadding(0, dp(24), 0, dp(12)) })

    private fun section(s: String) =
        body.addView(text(s, 20f).apply { setPadding(0, dp(28), 0, dp(6)) })

    private fun para(s: String): TextView =
        text(s, 15f, GRAY).apply { setPadding(0, dp(4), 0, dp(8)) }.also { body.addView(it) }

    private fun button(label: String, onClick: () -> Unit) =
        body.addView(Button(this).apply {
            text = label
            isAllCaps = false
            typeface = MONO
            setOnClickListener { onClick() }
        })

    private fun field(value: String, type: Int): EditText = EditText(this).apply {
        setText(value)
        inputType = type
        setTextColor(WHITE)
        typeface = MONO
    }.also { body.addView(it) }

    /** A row of radio buttons, one per value. */
    private fun choices(values: List<Int>, current: Int, label: (Int) -> String, onPick: (Int) -> Unit) {
        val group = RadioGroup(this).apply { orientation = RadioGroup.HORIZONTAL }
        for (v in values) {
            group.addView(RadioButton(this).apply {
                id = View.generateViewId()
                text = label(v)
                setTextColor(GRAY)
                typeface = MONO
                isChecked = v == current
                setOnCheckedChangeListener { _, on -> if (on) onPick(v) }
            })
        }
        body.addView(group)
    }

    private fun check(label: String, on: Boolean, onChange: (Boolean) -> Unit): View =
        CheckBox(this).apply {
            text = label
            isChecked = on
            setTextColor(GRAY)
            typeface = MONO
            setOnCheckedChangeListener { _, c -> onChange(c) }
        }

}
