// GX6 Sound — design tokens + tiny view factories (native Views, no third-party libraries).
// Copyright (c) 2026 GeniusX6 (Adhip Pandey) — free, unlimited.
//
// Brand sampled from the GX avatar: red "G", green "X", near-black.
// res/values/colors.xml mirrors the tokens the theme needs before Kotlin
// runs; keep the two in sync.
package com.geniusx6.gx6sound.ui

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.util.TypedValue
import android.view.Gravity
import android.widget.TextView

object Gx {
    object Color {
        val bg = 0xFF0B0B0D.toInt()
        val bgDeep = 0xFF060607.toInt()
        val surface = 0xFF16181D.toInt()
        val surfaceElevated = 0xFF1E2128.toInt()
        val surfacePressed = 0xFF262B35.toInt()
        /** Translucent HUD glass over the preview. */
        val glass = 0xCC0B0B0D.toInt()
        val glassPanel = 0xF216181D.toInt()
        val chip = 0x9916181D.toInt()
        val chipActive = 0xE62FA97C.toInt()
        val border = 0xFF2A2E37.toInt()
        val borderStrong = 0xFF3A404D.toInt()

        val brandRed = 0xFFE31B23.toInt()
        val brandRedDark = 0xFFB30F18.toInt()
        val brandRedBright = 0xFFF04A52.toInt()
        val brandGreen = 0xFF2FA97C.toInt()
        val brandGreenBright = 0xFF3ECF97.toInt()
        val brandGreenDark = 0xFF1E7A55.toInt()

        val textPrimary = 0xFFF5F7FA.toInt()
        val textSecondary = 0xFFB8BEC9.toInt()
        val textMuted = 0xFF9AA3B2.toInt()
        val warning = 0xFFFFB224.toInt()
    }

    object Radius {
        const val sm = 8
        const val md = 12
        const val lg = 16
        const val xl = 20
        const val pill = 999
    }
}

fun Context.dp(v: Int): Int =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics).toInt()

fun Context.dpF(v: Float): Float =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, resources.displayMetrics)

/** Rounded-rect background with optional hairline stroke. */
fun Context.rounded(fill: Int, radiusDp: Int, stroke: Int? = null, strokeDp: Int = 1): GradientDrawable =
    GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dpF(radiusDp.toFloat())
        setColor(fill)
        if (stroke != null) setStroke(dp(strokeDp), stroke)
    }

/** Pill/chip background that visibly presses. */
fun Context.chipBackground(active: Boolean): StateListDrawable {
    val normal = rounded(
        if (active) Gx.Color.chipActive else Gx.Color.chip,
        Gx.Radius.pill,
        if (active) Gx.Color.brandGreenBright else Gx.Color.border
    )
    val pressed = rounded(Gx.Color.surfacePressed, Gx.Radius.pill, Gx.Color.borderStrong)
    return StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_pressed), pressed)
        addState(intArrayOf(), normal)
    }
}

fun Context.label(
    text: String,
    sizeSp: Float = 14f,
    color: Int = Gx.Color.textPrimary,
    bold: Boolean = false,
    gravity: Int = Gravity.CENTER
): TextView = TextView(this).apply {
    this.text = text
    setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
    setTextColor(color)
    this.gravity = gravity
    typeface = if (bold) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else Typeface.DEFAULT
    includeFontPadding = false
}

/** Small tappable pill used for flash / grid / WB / settings choices. */
fun Context.chip(text: String, active: Boolean = false, onClick: () -> Unit): TextView =
    label(text, 13f, if (active) Gx.Color.textPrimary else Gx.Color.textSecondary, bold = active).apply {
        background = chipBackground(active)
        setPadding(dp(12), dp(8), dp(12), dp(8))
        minHeight = dp(40)
        isClickable = true
        isFocusable = true
        setOnClickListener { onClick() }
    }

/** Restyle an existing chip in place (avoids rebuilding the HUD). */
fun TextView.setChipState(active: Boolean) {
    background = context.chipBackground(active)
    setTextColor(if (active) Gx.Color.textPrimary else Gx.Color.textSecondary)
    typeface = if (active) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else Typeface.DEFAULT
}
