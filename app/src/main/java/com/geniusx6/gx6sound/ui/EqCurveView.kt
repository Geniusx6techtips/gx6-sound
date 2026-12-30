// Tune GX6 — EQ curve graph (log-frequency, dB grid).
// Copyright (c) 2026 GeniusX6 (Adhip Pandey) — free, unlimited.
package com.geniusx6.gx6sound.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import com.geniusx6.gx6sound.audio.CurvePoint
import com.geniusx6.gx6sound.audio.Presets
import kotlin.math.ln

class EqCurveView(context: Context) : View(context) {

    private var curve: List<CurvePoint> = Presets.GX_SIGNATURE_WARM.curve
    private var maxDb = 9f

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Gx.Color.border; strokeWidth = 1f; style = Paint.Style.STROKE
    }
    private val zeroPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Gx.Color.borderStrong; strokeWidth = 2f; style = Paint.Style.STROKE
    }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Gx.Color.brandGreenBright; strokeWidth = 5f
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x3322C55E; style = Paint.Style.FILL
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Gx.Color.brandRedBright; style = Paint.Style.FILL
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Gx.Color.textMuted; textSize = 30f
    }

    fun setCurve(newCurve: List<CurvePoint>) {
        curve = newCurve
        // Screen-reader summary: the shape in words, not just "graph".
        val bass = Presets.gainAt(newCurve, 125f)
        val mid = Presets.gainAt(newCurve, 1000f)
        val treble = Presets.gainAt(newCurve, 8000f)
        fun word(db: Float) = when {
            db >= 1.5f -> "boosted"
            db <= -1.5f -> "cut"
            else -> "flat"
        }
        contentDescription = "Equaliser curve graph. Bass ${word(bass)}, " +
            "midrange ${word(mid)}, treble ${word(treble)}. " +
            "Use the band sliders below to change it."
        invalidate()
    }

    /** Re-read palette tokens each draw so light/dark always matches. */
    private fun applyPalette() {
        gridPaint.color = Gx.Color.border
        zeroPaint.color = Gx.Color.borderStrong
        linePaint.color = Gx.Color.brandGreenBright
        fillPaint.color = (Gx.Color.brandGreenBright and 0x00FFFFFF) or 0x33000000
        dotPaint.color = Gx.Color.brandRedBright
        textPaint.color = Gx.Color.textMuted
        textPaint.textSize = context.dpF(11f)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        applyPalette()
        val w = width.toFloat()
        val h = height.toFloat()
        val padL = 14f; val padR = 14f; val padT = 18f; val padB = 44f
        val plotW = w - padL - padR
        val plotH = h - padT - padB
        fun x(hz: Float): Float =
            padL + ((ln(hz) - ln(40f)) / (ln(18000f) - ln(40f))).toFloat() * plotW
        fun y(db: Float): Float =
            padT + (1f - (db + maxDb) / (2 * maxDb)) * plotH

        // Horizontal grid at -6, 0, +6 dB.
        listOf(-6f, 6f).forEach { db ->
            canvas.drawLine(padL, y(db), w - padR, y(db), gridPaint)
        }
        canvas.drawLine(padL, y(0f), w - padR, y(0f), zeroPaint)
        // Vertical grid + labels at reference frequencies.
        Presets.REF_HZ.forEach { hz ->
            canvas.drawLine(x(hz), padT, x(hz), padT + plotH, gridPaint)
            val label = Presets.freqLabel(hz)
            canvas.drawText(label, x(hz) - textPaint.measureText(label) / 2, h - 10f, textPaint)
        }
        // Curve sampled smoothly across the log axis.
        val path = Path()
        var first = true
        var hz = 40f
        while (hz <= 18000f) {
            val db = Presets.gainAt(curve, hz).coerceIn(-maxDb, maxDb)
            if (first) { path.moveTo(x(hz), y(db)); first = false }
            else path.lineTo(x(hz), y(db))
            hz *= 1.08f
        }
        val fill = Path(path).apply {
            lineTo(x(18000f), y(0f)); lineTo(x(40f), y(0f)); close()
        }
        canvas.drawPath(fill, fillPaint)
        canvas.drawPath(path, linePaint)
        curve.forEach { point ->
            canvas.drawCircle(
                x(point.hz), y(point.db.coerceIn(-maxDb, maxDb)), 8f, dotPaint
            )
        }
    }
}
