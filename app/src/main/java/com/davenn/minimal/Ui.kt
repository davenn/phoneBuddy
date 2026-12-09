package com.davenn.minimal

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.util.TypedValue
import android.view.View
import android.widget.TextView

/** Small helpers for building views in code; there are no layout files. */
val MONO: Typeface = Typeface.MONOSPACE
const val WHITE = Color.WHITE
val GRAY = Color.parseColor("#8A8A8A")
val DIM = Color.parseColor("#4A4A4A")

fun Activity.dp(v: Int): Int =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics).toInt()

fun Activity.text(s: String, sp: Float, color: Int = WHITE): TextView = TextView(this).apply {
    text = s
    textSize = sp
    setTextColor(color)
    typeface = MONO
}

/** Pads a view by the system bars, since targetSdk 36 draws edge to edge. */
fun padForBars(v: View, extra: Int) {
    v.setOnApplyWindowInsetsListener { view, insets ->
        val bars = insets.getInsets(android.view.WindowInsets.Type.systemBars() or android.view.WindowInsets.Type.ime())
        view.setPadding(extra + bars.left, extra + bars.top, extra + bars.right, extra + bars.bottom)
        insets
    }
}
