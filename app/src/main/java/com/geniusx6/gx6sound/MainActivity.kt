// GX6 Sound — main screen: A/B bypass, presets, custom EQ, test sound.
// Copyright (c) 2026 GeniusX6 (Adhip Pandey) — free, unlimited.
//
// Honest promise: GX6 Sound tunes your Samsung toward the warm, full
// character of iPhone sound. It cannot sound *exactly* like an iPhone —
// different speaker hardware. The UI says so, plainly.
package com.geniusx6.gx6sound

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import com.geniusx6.gx6sound.audio.CurvePoint
import com.geniusx6.gx6sound.audio.GainStaging
import com.geniusx6.gx6sound.audio.OutputType
import com.geniusx6.gx6sound.audio.PhoneScan
import com.geniusx6.gx6sound.audio.PresetShare
import com.geniusx6.gx6sound.audio.Presets
import com.geniusx6.gx6sound.audio.Recommend
import com.geniusx6.gx6sound.audio.Recommendation
import com.geniusx6.gx6sound.audio.SoundEngine
import com.geniusx6.gx6sound.audio.SoundProfile
import com.geniusx6.gx6sound.audio.SoundService
import com.geniusx6.gx6sound.audio.TestTone
import com.geniusx6.gx6sound.data.Prefs
import com.geniusx6.gx6sound.ui.EqCurveView
import com.geniusx6.gx6sound.ui.Gx
import com.geniusx6.gx6sound.ui.chip
import com.geniusx6.gx6sound.ui.dp
import com.geniusx6.gx6sound.ui.label
import com.geniusx6.gx6sound.ui.rounded
import com.geniusx6.gx6sound.ui.setChipState

class MainActivity : Activity() {

    private lateinit var prefs: Prefs
    private lateinit var statusText: TextView
    private lateinit var abButton: Button
    private lateinit var presetChips: MutableMap<String, TextView>
    private lateinit var eqContainer: LinearLayout
    private lateinit var testButton: Button
    private var bassSlider: SeekBar? = null
    private var virtSlider: SeekBar? = null
    private var loudSlider: SeekBar? = null
    private lateinit var scanText: TextView
    private lateinit var recommendText: TextView
    private lateinit var curveView: EqCurveView
    private lateinit var customContainer: LinearLayout
    private var recommendation: Recommendation? = null
    private var preampSlider: SeekBar? = null
    private var balanceSlider: SeekBar? = null
    private var limiterSlider: SeekBar? = null
    private var limiterSwitch: Switch? = null
    private var volBassSwitch: Switch? = null
    private var boostSlider: SeekBar? = null
    private lateinit var boostLabel: TextView
    private lateinit var protectionLabel: TextView
    private var suppressSliderEvents = false
    private var eqBandCount = -1

    private val engineListener: () -> Unit = { refresh(rebuildEq = true) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        setContentView(buildUi())
        requestNotificationPermission()
        // Attach effects and, if left on, keep them alive in the service.
        statusText.text = "Attaching audio effects…"
        SoundEngine.start(this)
        if (SoundEngine.masterOn) runCatching { SoundService.start(this) }
        runScan() // first launch and every open: fresh scan + recommendation
        refresh(rebuildEq = true)
    }

    override fun onResume() {
        super.onResume()
        SoundEngine.addListener(engineListener)
        refresh(rebuildEq = false)
    }

    override fun onPause() {
        SoundEngine.removeListener(engineListener)
        super.onPause()
    }

    override fun onDestroy() {
        TestTone.stop()
        super.onDestroy()
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 6106)
        }
    }

    // ------------------------------------------------------------- UI build

    private fun buildUi(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(32))
            setBackgroundColor(Gx.Color.bg)
        }
        root.addView(header())
        root.addView(spacer(16))
        root.addView(scanCard())
        root.addView(spacer(14))
        root.addView(recommendCard())
        root.addView(spacer(14))
        root.addView(statusCard())
        root.addView(spacer(14))
        root.addView(abToggle())
        root.addView(spacer(18))
        root.addView(sectionTitle("Volume — you decide"))
        root.addView(volumeCard())
        root.addView(spacer(18))
        root.addView(sectionTitle("Presets"))
        root.addView(presetRow())
        root.addView(spacer(18))
        root.addView(sectionTitle("Equalizer"))
        root.addView(eqCard())
        root.addView(spacer(18))
        root.addView(sectionTitle("Enhancement"))
        root.addView(enhancementCard())
        root.addView(spacer(18))
        root.addView(sectionTitle("Your presets"))
        root.addView(customCard())
        root.addView(spacer(18))
        root.addView(testCard())
        root.addView(spacer(18))
        root.addView(guidanceCard())
        root.addView(spacer(18))
        root.addView(bootRow())
        root.addView(spacer(20))
        root.addView(
            label(
                "Created by GeniusX6 (Adhip Pandey) — free, unlimited.\n" +
                    "No account, no ads, nothing leaves your phone.",
                12f, Gx.Color.textMuted
            )
        )
        return ScrollView(this).apply {
            setBackgroundColor(Gx.Color.bg)
            isFillViewport = true
            addView(root)
        }
    }

    private fun header(): View {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val title = label("", 34f, Gx.Color.textPrimary, bold = true, gravity = Gravity.START)
        title.text = SpannableString("GX6 Sound").apply {
            setSpan(ForegroundColorSpan(Gx.Color.brandRedBright), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(ForegroundColorSpan(Gx.Color.brandGreenBright), 1, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        box.addView(title)
        box.addView(spacer(4))
        box.addView(
            label(
                "Warm, full, iPhone-style tuning for your Samsung speaker.",
                15f, Gx.Color.textSecondary, gravity = Gravity.START
            )
        )
        box.addView(spacer(2))
        box.addView(
            label(
                "Closer to iPhone character — exact iPhone sound needs iPhone hardware.",
                13f, Gx.Color.textMuted, gravity = Gravity.START
            )
        )
        return box
    }

    private fun statusCard(): View {
        val card = card()
        card.addView(label("STATUS", 11f, Gx.Color.textMuted, bold = true, gravity = Gravity.START))
        card.addView(spacer(6))
        statusText = label("Loading…", 14f, Gx.Color.textPrimary, gravity = Gravity.START)
        statusText.setLineSpacing(0f, 1.25f)
        card.addView(statusText)
        return card
    }

    private fun abToggle(): View {
        abButton = Button(this).apply {
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            minHeight = dp(72)
            isAllCaps = false
            contentDescription = "A B bypass toggle. Tap to switch between GX6 tuning and original sound."
            setOnClickListener {
                val nowOn = !SoundEngine.masterOn
                SoundEngine.setMasterOn(nowOn)
                if (nowOn) runCatching { SoundService.start(this@MainActivity) }
                refresh(rebuildEq = false)
            }
        }
        return abButton
    }

    private fun presetRow(): View {
        presetChips = mutableMapOf()
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val rows = Presets.ALL.chunked(3)
        rows.forEach { rowPresets ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            rowPresets.forEach { preset ->
                val c = chip(preset.presetName, active = false) {
                    SoundEngine.setProfile(preset)
                    if (!SoundEngine.masterOn) {
                        SoundEngine.setMasterOn(true)
                        runCatching { SoundService.start(this) }
                    }
                    refresh(rebuildEq = true)
                }
                c.contentDescription = "Preset ${preset.presetName}"
                presetChips[preset.presetName] = c
                row.addView(c, LinearLayout.LayoutParams(0, dp(48), 1f).apply {
                    marginEnd = dp(8)
                })
            }
            // Pad short rows so chips stay equal width.
            repeat(3 - rowPresets.size) {
                row.addView(View(this), LinearLayout.LayoutParams(0, dp(48), 1f))
            }
            box.addView(row)
            box.addView(spacer(8))
        }
        return box
    }

    private fun eqCard(): View {
        val card = card()
        curveView = EqCurveView(this)
        card.addView(curveView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(170)))
        card.addView(spacer(8))
        eqContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        card.addView(eqContainer)
        return card
    }

    private fun scanCard(): View {
        val card = card()
        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        titleRow.addView(
            label("Your phone", 16f, Gx.Color.textPrimary, bold = true, gravity = Gravity.START),
            LinearLayout.LayoutParams(0, dp(48), 1f)
        )
        titleRow.addView(chip("Rescan") { runScan() })
        card.addView(titleRow)
        scanText = label("Scanning your phone and speakers…", 13f,
            Gx.Color.textSecondary, gravity = Gravity.START)
        scanText.setLineSpacing(0f, 1.3f)
        card.addView(scanText)
        return card
    }

    private fun recommendCard(): View {
        val card = card()
        recommendText = label("Working out the best tuning for this phone…", 14f,
            Gx.Color.textPrimary, gravity = Gravity.START)
        recommendText.setLineSpacing(0f, 1.3f)
        card.addView(recommendText)
        card.addView(spacer(12))
        card.addView(Button(this).apply {
            text = "Apply Recommended"
            textSize = 16f
            isAllCaps = false
            minHeight = dp(56)
            setTextColor(Gx.Color.textPrimary)
            background = rounded(Gx.Color.brandGreenDark, Gx.Radius.md,
                Gx.Color.brandGreenBright)
            contentDescription = "Apply the recommended tuning for this phone"
            setOnClickListener {
                recommendation?.let { rec ->
                    SoundEngine.setProfile(rec.profile)
                    if (!SoundEngine.masterOn) {
                        SoundEngine.setMasterOn(true)
                        runCatching { SoundService.start(this@MainActivity) }
                    }
                    Toast.makeText(this@MainActivity,
                        "Recommended tuning applied", Toast.LENGTH_SHORT).show()
                    refresh(rebuildEq = true)
                }
            }
        })
        return card
    }

    private fun runScan() {
        val report = PhoneScan.scan(this)
        prefs.hasScanned = true
        scanText.text = report.lines.joinToString("\n")
        recommendation = Recommend.forScan(report.summary)
        recommendText.text = recommendation!!.headline + "\n" + recommendation!!.reason
    }

    private fun customCard(): View {
        val card = card()
        card.addView(label(
            "Save unlimited presets. Share any preset as text — friends paste it into Import.",
            13f, Gx.Color.textSecondary, gravity = Gravity.START))
        card.addView(spacer(12))
        val nameInput = EditText(this).apply {
            hint = "Preset name, e.g. My iPhone Warm"
            setTextColor(Gx.Color.textPrimary)
            setHintTextColor(Gx.Color.textMuted)
            background = rounded(Gx.Color.surfaceElevated, Gx.Radius.md, Gx.Color.border)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            minHeight = dp(52)
            contentDescription = "Custom preset name"
        }
        card.addView(nameInput)
        card.addView(spacer(10))
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(chip("Save current") {
            val name = nameInput.text.toString().trim()
            if (name.isEmpty()) {
                Toast.makeText(this, "Give the preset a name first", Toast.LENGTH_SHORT).show()
            } else {
                prefs.saveCustomPreset(
                    SoundEngine.profile.copy(presetName = name))
                nameInput.text.clear()
                Toast.makeText(this, "Saved '$name'", Toast.LENGTH_SHORT).show()
                refresh(rebuildEq = false)
            }
        }, LinearLayout.LayoutParams(0, dp(48), 1f).apply { marginEnd = dp(8) })
        row.addView(chip("Export current") {
            val text = PresetShare.export(SoundEngine.profile)
            startActivity(Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT,
                        "GX6 Sound preset: " + SoundEngine.profile.presetName)
                    putExtra(Intent.EXTRA_TEXT, text)
                }, "Share GX6 Sound preset"))
        }, LinearLayout.LayoutParams(0, dp(48), 1f).apply { marginEnd = dp(8) })
        row.addView(chip("Import") { showImportDialog() },
            LinearLayout.LayoutParams(0, dp(48), 1f))
        card.addView(row)
        card.addView(spacer(12))
        customContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        card.addView(customContainer)
        return card
    }

    private fun showImportDialog() {
        val input = EditText(this).apply {
            hint = "Paste a GX6 Sound preset here"
            minLines = 4
        }
        AlertDialog.Builder(this)
            .setTitle("Import preset")
            .setView(input)
            .setPositiveButton("Import") { _, _ ->
                val imported = PresetShare.import(input.text.toString())
                if (imported == null) {
                    Toast.makeText(this,
                        "That text is not a GX6 Sound preset",
                        Toast.LENGTH_LONG).show()
                } else {
                    prefs.saveCustomPreset(imported)
                    SoundEngine.setProfile(imported)
                    Toast.makeText(this,
                        "Imported '" + imported.presetName + "'",
                        Toast.LENGTH_SHORT).show()
                    refresh(rebuildEq = true)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun refreshCustomList() {
        if (!::customContainer.isInitialized) return
        customContainer.removeAllViews()
        val customs = prefs.listCustomPresets()
        if (customs.isEmpty()) {
            customContainer.addView(label(
                "No saved presets yet — tune, name it, tap Save current.",
                13f, Gx.Color.textMuted, gravity = Gravity.START))
            return
        }
        customs.forEach { preset ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            row.addView(chip(preset.presetName,
                active = preset.presetName == SoundEngine.profile.presetName) {
                SoundEngine.setProfile(preset)
                refresh(rebuildEq = true)
            }, LinearLayout.LayoutParams(0, dp(48), 1f).apply { marginEnd = dp(8) })
            row.addView(chip("Share") {
                startActivity(Intent.createChooser(
                    Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, PresetShare.export(preset))
                    }, "Share GX6 Sound preset"))
            }.apply { contentDescription = "Share preset " + preset.presetName })
            row.addView(spacer(8).apply {
                layoutParams = LinearLayout.LayoutParams(dp(8), dp(48))
            })
            row.addView(chip("Delete") {
                prefs.deleteCustomPreset(preset.presetName)
                refresh(rebuildEq = false)
            }.apply { contentDescription = "Delete preset " + preset.presetName })
            customContainer.addView(row)
            customContainer.addView(spacer(8))
        }
    }

    /**
     * Prominent user Volume Boost: 0..+12 dB over stock, user decides.
     * Speaker protection underneath scales with phone volume + boost
     * and is shown in plain words, updating live.
     */
    private fun volumeCard(): View {
        val card = card()
        boostLabel = label("", 20f, Gx.Color.textPrimary, bold = true,
            gravity = Gravity.START)
        card.addView(boostLabel)
        card.addView(spacer(4))
        card.addView(label(
            "How much louder than stock GX6 Sound plays. Default +5 dB — " +
                "equal or slightly louder than bypass, never quieter. " +
                "Saved separately for speaker, headphones and Bluetooth.",
            13f, Gx.Color.textSecondary, gravity = Gravity.START))
        card.addView(spacer(8))
        boostSlider = SeekBar(this).apply {
            max = 120 // 0..+12.0 dB in 0.1 dB steps
            contentDescription = "Volume boost, decibels over stock"
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser && !suppressSliderEvents) {
                        val boostDb = progress / 10f
                        val (preampDb, loudnessMb) =
                            GainStaging.boostToGain(boostDb)
                        // Volume is the user's call — keep their preset
                        // name/curve, only the gain staging changes.
                        SoundEngine.setProfile(SoundEngine.profile.copy(
                            volumeBoostDb = boostDb,
                            preampDb = preampDb,
                            loudnessMb = loudnessMb
                        ))
                        refresh(rebuildEq = false)
                    }
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        card.addView(boostSlider, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(56)))
        val scale = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        scale.addView(label("0 dB\nNormal", 12f, Gx.Color.textMuted,
            gravity = Gravity.START),
            LinearLayout.LayoutParams(0, dp(36), 1f))
        scale.addView(label("+6 dB\nLoud", 12f, Gx.Color.textMuted),
            LinearLayout.LayoutParams(0, dp(36), 1f))
        scale.addView(label("+12 dB\nMax", 12f, Gx.Color.textMuted,
            gravity = Gravity.END),
            LinearLayout.LayoutParams(0, dp(36), 1f))
        card.addView(scale)
        card.addView(spacer(8))
        protectionLabel = label("", 13f, Gx.Color.textSecondary,
            gravity = Gravity.START)
        protectionLabel.setLineSpacing(0f, 1.3f)
        card.addView(protectionLabel)
        return card
    }

    private fun enhancementCard(): View {
        val card = card()
        bassSlider = enhancementRow(card, "Bass boost", 1000) { v ->
            tweak { it.copy(bassBoost = v) }
        }
        virtSlider = enhancementRow(card, "Width (virtualizer)", 1000) { v ->
            tweak { it.copy(virtualizer = v) }
        }
        loudSlider = enhancementRow(card, "Loudness (advanced)", 600) { v ->
            tweak {
                it.copy(loudnessMb = v,
                    volumeBoostDb = it.preampDb + v / 100f)
            }
        }
        preampSlider = enhancementRow(card, "Preamp (advanced)", 36) { v ->
            tweak {
                val preampDb = -12f + v / 2f
                it.copy(preampDb = preampDb,
                    volumeBoostDb = preampDb + it.loudnessMb / 100f)
            }
        }
        balanceSlider = enhancementRow(card, "Balance L ↔ R", 100) { v ->
            tweak { it.copy(balance = v - 50) }
        }
        limiterSlider = enhancementRow(card, "Compressor strength", 100) { v ->
            tweak { it.copy(limiterStrength = v) }
        }
        limiterSwitch = switchRow(card, "Compressor / limiter") { checked ->
            tweak { it.copy(limiterOn = checked) }
        }
        volBassSwitch = switchRow(card, "Ease bass near max volume") { checked ->
            tweak { it.copy(volumeLinkedBass = checked) }
        }
        card.addView(spacer(4))
        card.addView(
            label(
                "Loudness and Preamp above are the advanced view of the Volume " +
                    "Boost slider — moving any of them moves the others. Balance runs " +
                    "through the compressor stage (DynamicsProcessing, shown in Status). " +
                    "Speaker protection eases bass and tightens the limiter as phone " +
                    "volume + boost rise, which greatly reduces distortion — but no " +
                    "app can guarantee zero distortion on every phone and song at " +
                    "max boost + max volume.",
                12f, Gx.Color.textMuted, gravity = Gravity.START
            )
        )
        return card
    }

    private fun enhancementRow(
        parent: LinearLayout,
        name: String,
        max: Int,
        onChange: (Int) -> Unit
    ): SeekBar {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        row.addView(
            label(name, 14f, Gx.Color.textPrimary, gravity = Gravity.START),
            LinearLayout.LayoutParams(dp(150), dp(48))
        )
        val slider = SeekBar(this).apply {
            this.max = max
            contentDescription = name
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser && !suppressSliderEvents) onChange(progress)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        row.addView(slider, LinearLayout.LayoutParams(0, dp(48), 1f))
        parent.addView(row)
        return slider
    }

    private fun switchRow(
        parent: LinearLayout,
        name: String,
        onChange: (Boolean) -> Unit
    ): Switch {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        row.addView(
            label(name, 14f, Gx.Color.textPrimary, gravity = Gravity.START),
            LinearLayout.LayoutParams(0, dp(48), 1f)
        )
        val sw = Switch(this).apply {
            contentDescription = name
            setOnCheckedChangeListener { _, checked ->
                if (!suppressSliderEvents) onChange(checked)
            }
        }
        row.addView(sw)
        parent.addView(row)
        return sw
    }

    private fun testCard(): View {
        val card = card()
        card.addView(
            label(
                "Hear the difference",
                16f, Gx.Color.textPrimary, bold = true, gravity = Gravity.START
            )
        )
        card.addView(spacer(4))
        card.addView(
            label(
                "Play the built-in warm chord loop, then flip the big A/B switch. " +
                    "GX6 on should sound fuller and smoother; bypass is your original Samsung sound.",
                13f, Gx.Color.textSecondary, gravity = Gravity.START
            )
        )
        card.addView(spacer(12))
        testButton = Button(this).apply {
            text = "▶  Play test sound"
            textSize = 16f
            isAllCaps = false
            minHeight = dp(56)
            setTextColor(Gx.Color.textPrimary)
            background = rounded(Gx.Color.surfaceElevated, Gx.Radius.md, Gx.Color.borderStrong)
            contentDescription = "Play or stop the built-in test sound"
            setOnClickListener {
                val playing = TestTone.toggle()
                text = if (playing) "■  Stop test sound" else "▶  Play test sound"
            }
        }
        card.addView(testButton)
        return card
    }

    private fun guidanceCard(): View {
        val card = card()
        card.addView(
            label("For the cleanest result", 16f, Gx.Color.textPrimary, bold = true, gravity = Gravity.START)
        )
        card.addView(spacer(8))
        val tips = listOf(
            "Turn OFF Samsung Dolby Atmos and Samsung's own equalizer " +
                "(Settings → Sounds and vibration → Sound quality and effects). " +
                "Two tunings stacked fight each other and sound worse.",
            "Some apps use their own audio path and can bypass global tuning. " +
                "If one app sounds unchanged, that app is the reason — most music, " +
                "video and social apps follow the global mix.",
            "Each output remembers its own profile: tune the speaker warm, " +
                "keep Bluetooth flatter, GX6 Sound recalls both automatically.",
            "Bass boost on a small speaker can distort near max volume. " +
                "iPhone Warm is tuned to stay clean; iPhone Bass pushes harder."
        )
        tips.forEach { tip ->
            val row = label("•  $tip", 13f, Gx.Color.textSecondary, gravity = Gravity.START)
            row.setLineSpacing(0f, 1.3f)
            card.addView(row)
            card.addView(spacer(8))
        }
        return card
    }

    private fun bootRow(): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(Gx.Color.surface, Gx.Radius.lg, Gx.Color.border)
            setPadding(dp(16), dp(8), dp(16), dp(8))
        }
        row.addView(
            label("Start on boot", 15f, Gx.Color.textPrimary, gravity = Gravity.START),
            LinearLayout.LayoutParams(0, dp(48), 1f)
        )
        row.addView(Switch(this).apply {
            isChecked = prefs.startOnBoot
            contentDescription = "Start GX6 Sound on boot"
            setOnCheckedChangeListener { _, checked -> prefs.startOnBoot = checked }
        })
        return row
    }

    // --------------------------------------------------------------- refresh

    private fun refresh(rebuildEq: Boolean) {
        if (!::statusText.isInitialized) return
        val s = SoundEngine.status
        val on = SoundEngine.masterOn
        fun mark(ok: Boolean) = if (ok) "●" else "○"
        statusText.text = buildString {
            append("Output: ${SoundEngine.output.label}  ·  Profile: ${SoundEngine.profile.presetName}\n")
            append("${mark(s.equalizer)} Equalizer   ${mark(s.bassBoost)} Bass   ")
            append("${mark(s.virtualizer)} Width   ${mark(s.loudness)} Loudness   ")
            append("${mark(s.limiter)} Limiter")
            if (!s.anyAttached) {
                append("\n\n⚠ This phone refused global audio effects. GX6 Sound cannot tune other apps here — try restarting the phone, and turn off Samsung Dolby Atmos/EQ which can block other effects.")
            } else if (s.error != null) {
                append("\n\nSome effects unavailable on this phone: ${s.error}")
            }
        }
        abButton.text = if (on) "GX6 ON — tap for original (A/B)"
                        else "BYPASSED — tap for GX6 tuning"
        abButton.setTextColor(Gx.Color.textPrimary)
        abButton.background = rounded(
            if (on) Gx.Color.brandGreenDark else Gx.Color.surfaceElevated,
            Gx.Radius.lg,
            if (on) Gx.Color.brandGreenBright else Gx.Color.borderStrong
        )
        presetChips.forEach { (name, chipView) ->
            chipView.setChipState(name == SoundEngine.profile.presetName)
        }
        suppressSliderEvents = true
        val boostDb = SoundEngine.profile.volumeBoostDb
        boostSlider?.progress =
            (boostDb.coerceIn(0f, 12f) * 10).toInt()
        if (::boostLabel.isInitialized) {
            boostLabel.text = "Volume boost  " +
                String.format("+%.1f dB", boostDb.coerceAtLeast(0f)) +
                "  ·  " + GainStaging.boostLabel(boostDb)
        }
        if (::protectionLabel.isInitialized) {
            val prot = SoundEngine.protection
            val volPct = (SoundEngine.volumeFraction * 100).toInt()
            protectionLabel.text = if (SoundEngine.output == OutputType.SPEAKER) {
                "Speaker protection: ${prot.levelLabel} — phone volume " +
                    "$volPct%, boost " +
                    String.format("+%.1f dB", boostDb.coerceAtLeast(0f)) +
                    ". " + when (prot.levelLabel) {
                        "Strong" -> "Bass eased and gain capped so the " +
                            "speaker doesn't distort at this volume."
                        "Medium" -> "Bass easing in gently to stay clean " +
                            "as volume rises."
                        else -> "Full bass and full boost allowed at " +
                            "this volume."
                    }
            } else {
                "Headphone protection: ${prot.levelLabel} — your boost " +
                    "stays yours; the limiter only catches clipping peaks."
            }
        }
        bassSlider?.progress = SoundEngine.profile.bassBoost
        virtSlider?.progress = SoundEngine.profile.virtualizer
        loudSlider?.progress = SoundEngine.profile.loudnessMb
        preampSlider?.progress =
            ((SoundEngine.profile.preampDb + 12f) * 2).toInt().coerceIn(0, 36)
        balanceSlider?.progress = SoundEngine.profile.balance + 50
        limiterSlider?.progress = SoundEngine.profile.limiterStrength
        limiterSwitch?.isChecked = SoundEngine.profile.limiterOn
        volBassSwitch?.isChecked = SoundEngine.profile.volumeLinkedBass
        suppressSliderEvents = false
        if (::curveView.isInitialized) curveView.setCurve(SoundEngine.profile.curve)
        refreshCustomList()
        if (rebuildEq || eqBandCount != s.bandCentreHz.size) buildEqSliders()
    }

    private fun buildEqSliders() {
        val s = SoundEngine.status
        eqBandCount = s.bandCentreHz.size
        eqContainer.removeAllViews()
        if (s.bandCentreHz.isEmpty()) {
            eqContainer.addView(
                label(
                    "Equalizer unavailable on this phone — the system refused the global EQ. " +
                        "Bass/width/loudness above may still work.",
                    13f, Gx.Color.warning, gravity = Gravity.START
                )
            )
            return
        }
        val gains = Presets.gainsForBands(
            SoundEngine.profile.curve, s.bandCentreHz, s.minDb, s.maxDb
        )
        val steps = ((s.maxDb - s.minDb) * 2).toInt().coerceAtLeast(1)
        s.bandCentreHz.forEachIndexed { index, hz ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            row.addView(
                label(Presets.freqLabel(hz), 13f, Gx.Color.textSecondary, gravity = Gravity.END),
                LinearLayout.LayoutParams(dp(44), dp(48))
            )
            val valueLabel = label(
                formatDb(gains[index]), 13f, Gx.Color.textPrimary, gravity = Gravity.END
            )
            val slider = SeekBar(this).apply {
                max = steps
                progress = ((gains[index] - s.minDb) * 2).toInt()
                contentDescription = "Equalizer ${Presets.freqLabel(hz)} hertz"
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                        val db = s.minDb + progress / 2f
                        valueLabel.text = formatDb(db)
                        if (fromUser && !suppressSliderEvents) onEqSliderChanged()
                    }
                    override fun onStartTrackingTouch(sb: SeekBar?) {}
                    override fun onStopTrackingTouch(sb: SeekBar?) {}
                })
            }
            slider.tag = hz
            row.addView(slider, LinearLayout.LayoutParams(0, dp(48), 1f))
            row.addView(valueLabel, LinearLayout.LayoutParams(dp(56), dp(48)))
            eqContainer.addView(row)
        }
        eqContainer.addView(spacer(4))
        eqContainer.addView(
            label(
                "Saved automatically for ${SoundEngine.output.label.lowercase()}.",
                12f, Gx.Color.textMuted, gravity = Gravity.START
            )
        )
    }

    private fun onEqSliderChanged() {
        val s = SoundEngine.status
        val curve = mutableListOf<CurvePoint>()
        for (i in 0 until eqContainer.childCount) {
            val row = eqContainer.getChildAt(i) as? LinearLayout ?: continue
            for (j in 0 until row.childCount) {
                val slider = row.getChildAt(j) as? SeekBar ?: continue
                val hz = slider.tag as? Float ?: continue
                curve += CurvePoint(hz, s.minDb + slider.progress / 2f)
            }
        }
        if (curve.isNotEmpty()) {
            SoundEngine.setProfile(
                SoundEngine.profile.copy(presetName = "Custom", curve = curve)
            )
            refresh(rebuildEq = false)
        }
    }

    private fun tweak(change: (SoundProfile) -> SoundProfile) {
        SoundEngine.setProfile(
            change(SoundEngine.profile).copy(presetName = "Custom")
        )
        refresh(rebuildEq = false)
    }

    private fun formatDb(db: Float): String =
        (if (db > 0) "+" else "") + String.format("%.1f dB", db)

    // ---------------------------------------------------------------- helpers

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(Gx.Color.surface, Gx.Radius.lg, Gx.Color.border)
        setPadding(dp(16), dp(16), dp(16), dp(16))
    }

    private fun sectionTitle(text: String): TextView =
        label(text, 13f, Gx.Color.textMuted, bold = true, gravity = Gravity.START).apply {
            letterSpacing = 0.08f
            setPadding(0, 0, 0, dp(8))
        }

    private fun spacer(heightDp: Int): View = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(heightDp)
        )
    }
}
