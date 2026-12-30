// Tune GX6 — GX design-system tokens + tiny view factories
// (native Views, no third-party libraries).
// Copyright (c) 2026 GeniusX6 (Adhip Pandey) — free, unlimited.
//
// v1.3.0: tokens follow the shared GX Design System (gx-design-system/
// DESIGN.md) — blue-black surfaces, GX red for identity/action, GX
// green for "alive / healthy / go", plain English, 48dp+ targets.
// Dark is the default; the light palette is the same tokens remapped
// (DESIGN.md §12) and follows the system or the user's Appearance
// choice in Settings. res/values/colors.xml mirrors the tokens the
// XML theme needs before Kotlin runs; keep the two in sync.
package com.geniusx6.gx6sound.ui

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.TextView

object Gx {

    /** True when the dark palette is active. Set once per launch. */
    var dark: Boolean = true
        private set

    /**
     * Colour tokens. `var` because the palette is remapped for
     * light/dark at launch (before any view is built); views read
     * the current values when they are created or refreshed.
     */
    object Color {
        // Surfaces (DESIGN.md §2.2 / §12)
        var bg = 0xFF070A12.toInt()              // surface-0
        var bgDeep = 0xFF070A12.toInt()
        var surface = 0xFF11161F.toInt()         // surface-2 (cards)
        var surfaceBar = 0xFF0D1219.toInt()      // surface-1 (bars)
        var surfaceElevated = 0xFF1A2230.toInt() // surface-3
        var surfacePressed = 0xFF1A2230.toInt()
        var glass = 0xCC070A12.toInt()
        var glassPanel = 0xF211161F.toInt()
        var chip = 0xFF1A2230.toInt()
        var chipActive = 0xFF15803D.toInt()      // gx-green-strong fill
        var border = 0xFF232D3D.toInt()          // stroke
        var borderStrong = 0xFF334155.toInt()    // stroke-strong

        // Brand + semantic (DESIGN.md §2.1 / §2.4)
        var brandRed = 0xFFE8262D.toInt()        // gx-red (identity)
        var brandRedStrong = 0xFFD81F26.toInt()  // primary button fill
        var brandRedDark = 0xFFD81F26.toInt()
        var brandRedBright = 0xFFFF3B30.toInt()  // red text on dark
        var brandGreen = 0xFF22C55E.toInt()      // healthy / go
        var brandGreenBright = 0xFF22C55E.toInt()
        var brandGreenDark = 0xFF15803D.toInt()  // approve button fill
        var warning = 0xFFFACC15.toInt()
        var info = 0xFF38BDF8.toInt()
        var onAccent = 0xFFFFFFFF.toInt()        // text on red/green fills

        // Text (DESIGN.md §2.3)
        var textPrimary = 0xFFF2F5F9.toInt()
        var textSecondary = 0xFFA8B3C2.toInt()
        var textMuted = 0xFF7C8798.toInt()       // text-tertiary, hints only
    }

    /** Radius tokens (DESIGN.md §5). */
    object Radius {
        const val sm = 8
        const val md = 12
        const val lg = 16
        const val xl = 24
        const val pill = 999
    }

    /** Spacing tokens, 4dp grid (DESIGN.md §4). */
    object Space {
        const val xs = 4
        const val sm = 8
        const val md = 12
        const val lg = 16
        const val xl = 20      // screen edge padding
        const val section = 24 // gap between sections
    }

    /** Type scale, sp (DESIGN.md §3). Never below 12sp. */
    object Type {
        const val display = 34f
        const val headline = 24f
        const val title = 20f
        const val bodyLarge = 17f
        const val body = 15f
        const val bodySmall = 13f
        const val label = 13f
        const val caption = 12f
    }

    /** Motion durations, ms (DESIGN.md §10). */
    object Motion {
        const val press = 120L
        const val tab = 200L
        const val screen = 320L
    }

    /** Minimum touch target, dp (DESIGN.md §11). */
    const val MIN_TOUCH_DP = 48

    /**
     * Remap every token for [dark]. Call before building views.
     * Light values are DESIGN.md §12, with semantic text colours
     * darkened so they still pass WCAG AA on white.
     */
    fun applyTheme(dark: Boolean) {
        this.dark = dark
        with(Color) {
            if (dark) {
                bg = 0xFF070A12.toInt(); bgDeep = 0xFF070A12.toInt()
                surface = 0xFF11161F.toInt(); surfaceBar = 0xFF0D1219.toInt()
                surfaceElevated = 0xFF1A2230.toInt()
                surfacePressed = 0xFF232D3D.toInt()
                glass = 0xCC070A12.toInt(); glassPanel = 0xF211161F.toInt()
                chip = 0xFF1A2230.toInt(); chipActive = 0xFF15803D.toInt()
                border = 0xFF232D3D.toInt(); borderStrong = 0xFF334155.toInt()
                brandRed = 0xFFE8262D.toInt()
                brandRedStrong = 0xFFD81F26.toInt()
                brandRedDark = 0xFFD81F26.toInt()
                brandRedBright = 0xFFFF3B30.toInt()
                brandGreen = 0xFF22C55E.toInt()
                brandGreenBright = 0xFF22C55E.toInt()
                brandGreenDark = 0xFF15803D.toInt()
                warning = 0xFFFACC15.toInt(); info = 0xFF38BDF8.toInt()
                onAccent = 0xFFFFFFFF.toInt()
                textPrimary = 0xFFF2F5F9.toInt()
                textSecondary = 0xFFA8B3C2.toInt()
                textMuted = 0xFF7C8798.toInt()
            } else {
                bg = 0xFFF7F8FA.toInt(); bgDeep = 0xFFF7F8FA.toInt()
                surface = 0xFFFFFFFF.toInt(); surfaceBar = 0xFFFFFFFF.toInt()
                surfaceElevated = 0xFFEEF1F5.toInt()
                surfacePressed = 0xFFDDE3EC.toInt()
                glass = 0xCCF7F8FA.toInt(); glassPanel = 0xF2FFFFFF.toInt()
                chip = 0xFFEEF1F5.toInt(); chipActive = 0xFF166534.toInt()
                border = 0xFFD9DEE7.toInt(); borderStrong = 0xFFB6C0D1.toInt()
                brandRed = 0xFFD81F26.toInt()
                brandRedStrong = 0xFFB91C1C.toInt()
                brandRedDark = 0xFFB91C1C.toInt()
                brandRedBright = 0xFFB91C1C.toInt()
                brandGreen = 0xFF15803D.toInt()
                brandGreenBright = 0xFF15803D.toInt()
                brandGreenDark = 0xFF166534.toInt()
                warning = 0xFFB45309.toInt(); info = 0xFF0369A1.toInt()
                onAccent = 0xFFFFFFFF.toInt()
                textPrimary = 0xFF111827.toInt()
                textSecondary = 0xFF475569.toInt()
                textMuted = 0xFF64748B.toInt()
            }
        }
    }
}

fun Context.dp(v: Int): Int =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics).toInt()

fun Context.dpF(v: Float): Float =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, resources.displayMetrics)

/** True when the user turned system animations off (reduce motion). */
fun Context.reduceMotion(): Boolean = try {
    Settings.Global.getFloat(
        contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f
    ) == 0f
} catch (e: Exception) {
    false
}

/** Rounded-rect background with optional hairline stroke. */
fun Context.rounded(fill: Int, radiusDp: Int, stroke: Int? = null, strokeDp: Int = 1): GradientDrawable =
    GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dpF(radiusDp.toFloat())
        setColor(fill)
        if (stroke != null) setStroke(dp(strokeDp), stroke)
    }

/** Pill/chip background that visibly presses and shows keyboard focus. */
fun Context.chipBackground(active: Boolean): StateListDrawable {
    val normal = rounded(
        if (active) Gx.Color.chipActive else Gx.Color.chip,
        Gx.Radius.pill,
        if (active) Gx.Color.brandGreen else Gx.Color.border
    )
    val pressed = rounded(Gx.Color.surfacePressed, Gx.Radius.pill, Gx.Color.borderStrong)
    val focused = rounded(
        if (active) Gx.Color.chipActive else Gx.Color.chip,
        Gx.Radius.pill, Gx.Color.brandRed, strokeDp = 2
    )
    return StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_pressed), pressed)
        addState(intArrayOf(android.R.attr.state_focused), focused)
        addState(intArrayOf(), normal)
    }
}

fun Context.label(
    text: String,
    sizeSp: Float = Gx.Type.body,
    color: Int = Gx.Color.textPrimary,
    bold: Boolean = false,
    gravity: Int = Gravity.CENTER
): TextView = TextView(this).apply {
    this.text = text
    setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp.coerceAtLeast(Gx.Type.caption))
    setTextColor(color)
    this.gravity = gravity
    typeface = if (bold) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else Typeface.DEFAULT
    includeFontPadding = false
}

/**
 * Small tappable pill. Always a full 48dp touch target
 * (DESIGN.md §11), even though the pill itself looks compact.
 */
fun Context.chip(text: String, active: Boolean = false, onClick: () -> Unit): TextView =
    label(
        text, Gx.Type.bodySmall,
        if (active) Gx.Color.onAccent else Gx.Color.textSecondary,
        bold = active
    ).apply {
        background = chipBackground(active)
        setPadding(dp(14), dp(10), dp(14), dp(10))
        minHeight = dp(Gx.MIN_TOUCH_DP)
        minWidth = dp(Gx.MIN_TOUCH_DP)
        gravity = Gravity.CENTER
        isClickable = true
        isFocusable = true
        setOnClickListener { onClick() }
        pressFeedback()
    }

/** Restyle an existing chip in place (avoids rebuilding the screen). */
fun TextView.setChipState(active: Boolean) {
    background = context.chipBackground(active)
    setTextColor(if (active) Gx.Color.onAccent else Gx.Color.textSecondary)
    typeface = if (active) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else Typeface.DEFAULT
    isSelected = active
}

/**
 * Selectable-card background (preset grid): surface-2 + stroke,
 * selected = surface-3 + green stroke (DESIGN.md §8.3). Colour is
 * never the only signal — callers also mark the card selected for
 * screen readers and bold its title.
 */
fun Context.cardBackground(active: Boolean): StateListDrawable {
    val normal = rounded(
        if (active) Gx.Color.surfaceElevated else Gx.Color.surface,
        Gx.Radius.lg,
        if (active) Gx.Color.brandGreen else Gx.Color.border,
        strokeDp = if (active) 2 else 1
    )
    val pressed = rounded(
        Gx.Color.surfacePressed, Gx.Radius.lg, Gx.Color.borderStrong
    )
    val focused = rounded(
        if (active) Gx.Color.surfaceElevated else Gx.Color.surface,
        Gx.Radius.lg, Gx.Color.brandRed, strokeDp = 2
    )
    return StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_pressed), pressed)
        addState(intArrayOf(android.R.attr.state_focused), focused)
        addState(intArrayOf(), normal)
    }
}

/** Restyle a selectable card in place. */
fun TextView.setCardState(active: Boolean) {
    background = context.cardBackground(active)
    setTextColor(if (active) Gx.Color.textPrimary else Gx.Color.textSecondary)
    isSelected = active
}

/**
 * Subtle press feedback: scale to 0.98 while touched (DESIGN.md
 * §8.1/§10). Never consumes the touch, so clicks keep working.
 * Skipped entirely when the user reduced motion.
 */
fun View.pressFeedback() {
    if (context.reduceMotion()) return
    setOnTouchListener { v, event ->
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN ->
                v.animate().scaleX(0.98f).scaleY(0.98f)
                    .setDuration(Gx.Motion.press).start()
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                v.animate().scaleX(1f).scaleY(1f)
                    .setDuration(Gx.Motion.press).start()
        }
        false
    }
}

/** Fade + 8dp rise entry (DESIGN.md §10); instant if reduce-motion. */
fun View.fadeRiseIn() {
    if (context.reduceMotion()) {
        alpha = 1f; translationY = 0f; return
    }
    alpha = 0f
    translationY = context.dpF(8f)
    animate().alpha(1f).translationY(0f)
        .setDuration(Gx.Motion.tab).start()
}

/** Fade out, then run [then] (e.g. hide a dismissed tip card). */
fun View.fadeOut(then: () -> Unit) {
    if (context.reduceMotion()) {
        then(); return
    }
    animate().alpha(0f).setDuration(Gx.Motion.tab)
        .withEndAction { then(); alpha = 1f }.start()
}
