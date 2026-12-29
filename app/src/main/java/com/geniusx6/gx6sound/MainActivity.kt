// GX6 Sound — main screen: bottom-nav tabs (Home, Presets, Equaliser,
// Scan, Settings) over the global-effects engine. v1.2.0 adds an
// in-app updater that checks GitHub Releases in the background
// (throttled, never blocking EQ/audio) and can download + hand an
// update to Android's installer.
// Copyright (c) 2026 GeniusX6 (Adhip Pandey) — free, unlimited.
//
// Premium flagship-style warm tuning. Honest promise, said plainly in
// the app: exact flagship sound needs that flagship's hardware —
// different drivers, enclosure and amplifier. Closer in character,
// never claimed identical.
package com.geniusx6.gx6sound

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Bundle
import android.provider.Settings
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import com.geniusx6.gx6sound.audio.CurvePoint
import com.geniusx6.gx6sound.audio.GainStaging
import com.geniusx6.gx6sound.audio.GxTab
import com.geniusx6.gx6sound.audio.GxTileService
import com.geniusx6.gx6sound.audio.GxWidgetProvider
import com.geniusx6.gx6sound.audio.OutputType
import com.geniusx6.gx6sound.audio.PhoneScan
import com.geniusx6.gx6sound.audio.PresetShare
import com.geniusx6.gx6sound.audio.Presets
import com.geniusx6.gx6sound.audio.PrivacyInfo
import com.geniusx6.gx6sound.audio.Recommend
import com.geniusx6.gx6sound.audio.Recommendation
import com.geniusx6.gx6sound.audio.SafetyRules
import com.geniusx6.gx6sound.audio.SoundEngine
import com.geniusx6.gx6sound.audio.SoundProfile
import com.geniusx6.gx6sound.audio.SoundService
import com.geniusx6.gx6sound.audio.TabState
import com.geniusx6.gx6sound.audio.TestTone
import com.geniusx6.gx6sound.data.Prefs
import com.geniusx6.gx6sound.update.ApkProvider
import com.geniusx6.gx6sound.update.ChangelogInfo
import com.geniusx6.gx6sound.update.ReleaseInfo
import com.geniusx6.gx6sound.update.UpdateCheck
import com.geniusx6.gx6sound.update.UpdateLogic
import com.geniusx6.gx6sound.update.Updater
import java.io.File
import java.util.concurrent.Executors
import com.geniusx6.gx6sound.ui.EqCurveView
import com.geniusx6.gx6sound.ui.Gx
import com.geniusx6.gx6sound.ui.chip
import com.geniusx6.gx6sound.ui.dp
import com.geniusx6.gx6sound.ui.label
import com.geniusx6.gx6sound.ui.rounded
import com.geniusx6.gx6sound.ui.setChipState

class MainActivity : Activity() {

    private lateinit var prefs: Prefs
    private var tabState = TabState()
    private val tabPages = mutableMapOf<GxTab, ScrollView>()
    private val navItems = mutableMapOf<GxTab, LinearLayout>()

    private lateinit var statusText: TextView
    private lateinit var abButton: Button
    private val presetCards = mutableMapOf<String, TextView>()
    private lateinit var eqContainer: LinearLayout
    private lateinit var testButton: Button
    private var bassSlider: SeekBar? = null
    private var virtSlider: SeekBar? = null
    private var loudSlider: SeekBar? = null
    private lateinit var scanText: TextView
    private lateinit var recommendText: TextView
    private lateinit var homeRecommendText: TextView
    private lateinit var curveView: EqCurveView
    private lateinit var customContainer: LinearLayout
    private var recommendation: Recommendation? = null
    private var preampSlider: SeekBar? = null
    private var balanceSlider: SeekBar? = null
    private var limiterSlider: SeekBar? = null
    private var limiterSwitch: Switch? = null
    private var volBassSwitch: Switch? = null
    private var gamingSwitch: Switch? = null
    private var boostSlider: SeekBar? = null
    private lateinit var boostLabel: TextView
    private lateinit var protectionLabel: TextView
    private lateinit var hearingLabel: TextView
    private var capSlider: SeekBar? = null
    private lateinit var capLabel: TextView
    private var suppressSliderEvents = false
    private var eqBandCount = -1

    private val engineListener: () -> Unit = { refresh(rebuildEq = true) }

    // v1.2.0 updater state. Separate thread so a slow check/download
    // never blocks EQ, audio or the UI.
    private val main = Handler(Looper.getMainLooper())
    private val updateIo = Executors.newSingleThreadExecutor()
    private var updateBusy = false
    private var updateDialogShowing = false
    private var guideShowing = false
    private var pendingUpdatePrompt: ReleaseInfo? = null
    @Volatile private var downloadCancelled = false
    private var pendingInstallFile: File? = null
    private var awaitingInstallPermission = false
    private var updateStatusText = ""
    private var updateStatusView: TextView? = null
    private var updateCheckButton: Button? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        tabState = TabState(
            GxTab.fromKey(
                savedInstanceState?.getString("tab") ?: prefs.selectedTabKey
            )
        )
        setContentView(buildUi())
        selectTab(tabState.selected)
        requestNotificationPermission()
        statusText.text = "Attaching audio effects…"
        SoundEngine.start(this)
        if (SoundEngine.masterOn) runCatching { SoundService.start(this) }
        runScan()
        refresh(rebuildEq = true)
        if (!prefs.firstRunGuideSeen) showFirstRunGuide()
        // Background update check a moment after launch: throttled to
        // once per 6 hours, silent unless a newer version is found,
        // and never in the way of tuning.
        main.postDelayed({ backgroundUpdateCheck() }, 2_500)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("tab", tabState.selected.key)
    }

    override fun onResume() {
        super.onResume()
        SoundEngine.addListener(engineListener)
        refresh(rebuildEq = false)
        // Back from Android's "install unknown apps" screen: if the
        // update APK is already downloaded, go straight to the
        // installer — no second download.
        if (awaitingInstallPermission) {
            awaitingInstallPermission = false
            val file = pendingInstallFile
            if (file != null && file.isFile && canInstallPackages()) {
                pendingInstallFile = null
                setUpdateStatus(
                    "Android's installer is open — tap Install to finish " +
                        "updating. Your settings and presets are kept."
                )
                launchInstaller(file)
            } else if (file != null) {
                setUpdateStatus(
                    "Update downloaded, but Android still needs your OK " +
                        "to let GX6 Sound install it. Tap \u201cCheck for " +
                        "updates\u201d and try again when you're ready."
                )
                Toast.makeText(this,
                    "Install not allowed yet, so the update was not installed.",
                    Toast.LENGTH_LONG).show()
            }
        } else if (pendingUpdatePrompt != null && !guideShowing) {
            val release = pendingUpdatePrompt
            pendingUpdatePrompt = null
            if (release != null) {
                main.postDelayed({ showUpdatePrompt(release) }, 600)
            }
        }
    }

    override fun onPause() {
        SoundEngine.removeListener(engineListener)
        super.onPause()
    }

    override fun onDestroy() {
        TestTone.stop()
        updateIo.shutdownNow()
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

    // ------------------------------------------------------------- shell

    private fun buildUi(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Gx.Color.bg)
        }
        root.addView(header())
        val content = FrameLayout(this)
        // Every tab page is built once and kept alive: switching tabs
        // only changes visibility, so scroll/slider/scan state is
        // preserved exactly where the user left it.
        tabPages[GxTab.HOME] = page(homePage())
        tabPages[GxTab.PRESETS] = page(presetsPage())
        tabPages[GxTab.EQUALISER] = page(equaliserPage())
        tabPages[GxTab.SCAN] = page(scanPage())
        tabPages[GxTab.SETTINGS] = page(settingsPage())
        tabPages.values.forEach { content.addView(it) }
        root.addView(
            content,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            )
        )
        root.addView(bottomNav())
        return root
    }

    private fun page(body: LinearLayout): ScrollView = ScrollView(this).apply {
        setBackgroundColor(Gx.Color.bg)
        isFillViewport = true
        addView(body)
    }

    private fun pageBody(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(16), dp(20), dp(28))
    }

    private fun header(): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(4))
            setBackgroundColor(Gx.Color.bg)
        }
        val title = label("", 30f, Gx.Color.textPrimary, bold = true,
            gravity = Gravity.START)
        title.text = SpannableString("GX6 Sound").apply {
            setSpan(ForegroundColorSpan(Gx.Color.brandRedBright), 0, 1,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(ForegroundColorSpan(Gx.Color.brandGreenBright), 1, 2,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        box.addView(title)
        box.addView(label(
            "Premium flagship-style warm tuning — free, unlimited, no ads.",
            14f, Gx.Color.textSecondary, gravity = Gravity.START))
        return box
    }

    private fun bottomNav(): View {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Gx.Color.surface)
            setPadding(dp(6), dp(6), dp(6), dp(10))
        }
        GxTab.values().forEach { tab ->
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                isClickable = true
                isFocusable = true
                contentDescription = "${tab.label} tab"
                setPadding(dp(4), dp(6), dp(4), dp(6))
                setOnClickListener { selectTab(tab) }
            }
            item.addView(label(tab.symbol, 20f, Gx.Color.textMuted))
            item.addView(label(tab.label, 12f, Gx.Color.textMuted, bold = true))
            navItems[tab] = item
            bar.addView(
                item,
                LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            )
        }
        return bar
    }

    private fun selectTab(tab: GxTab) {
        tabState = tabState.select(tab)
        prefs.selectedTabKey = tab.key
        tabPages.forEach { (t, page) ->
            page.visibility = if (tabState.isVisible(t)) View.VISIBLE else View.GONE
        }
        navItems.forEach { (t, item) ->
            val active = t == tab
            item.background = if (active) {
                rounded(Gx.Color.surfaceElevated, Gx.Radius.lg, Gx.Color.border)
            } else null
            for (i in 0 until item.childCount) {
                (item.getChildAt(i) as? TextView)?.setTextColor(
                    if (active) Gx.Color.brandGreenBright else Gx.Color.textMuted
                )
            }
            item.isSelected = active
        }
    }

    // ------------------------------------------------------------- Home

    private fun homePage(): LinearLayout {
        val body = pageBody()
        body.addView(abToggle())
        body.addView(spacer(14))
        body.addView(statusCard())
        body.addView(spacer(18))
        body.addView(sectionTitle("VOLUME — YOU DECIDE"))
        body.addView(volumeCard())
        body.addView(spacer(18))
        body.addView(sectionTitle("RECOMMENDED FOR THIS PHONE"))
        body.addView(homeRecommendCard())
        body.addView(spacer(18))
        body.addView(testCard())
        body.addView(spacer(18))
        body.addView(doubleProcessingCard())
        return body
    }

    private fun abToggle(): View {
        abButton = Button(this).apply {
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            minHeight = dp(76)
            isAllCaps = false
            contentDescription =
                "Power and A B bypass toggle. Tap to switch between GX6 tuning and original sound."
            setOnClickListener {
                setMaster(!SoundEngine.masterOn)
            }
        }
        return abButton
    }

    private fun setMaster(on: Boolean) {
        SoundEngine.setMasterOn(on)
        if (on) runCatching { SoundService.start(this) }
        GxWidgetProvider.refresh(this)
        GxTileService.requestRefresh(this)
        refresh(rebuildEq = false)
    }

    private fun statusCard(): View {
        val card = card()
        card.addView(label("NOW PLAYING THROUGH", 11f, Gx.Color.textMuted,
            bold = true, gravity = Gravity.START))
        card.addView(spacer(6))
        statusText = label("Loading…", 14f, Gx.Color.textPrimary,
            gravity = Gravity.START)
        statusText.setLineSpacing(0f, 1.3f)
        card.addView(statusText)
        return card
    }

    private fun homeRecommendCard(): View {
        val card = card()
        homeRecommendText = label("Working out the best tuning…", 14f,
            Gx.Color.textPrimary, gravity = Gravity.START)
        homeRecommendText.setLineSpacing(0f, 1.3f)
        card.addView(homeRecommendText)
        card.addView(spacer(12))
        card.addView(primaryButton("Apply Recommended",
            "Apply the recommended tuning for this phone") {
            applyRecommended()
        })
        return card
    }

    private fun applyRecommended() {
        recommendation?.let { rec ->
            SoundEngine.setProfile(rec.profile)
            if (!SoundEngine.masterOn) setMaster(true)
            Toast.makeText(this, "Recommended tuning applied",
                Toast.LENGTH_SHORT).show()
            refresh(rebuildEq = true)
        }
    }

    /**
     * Prominent user Volume Boost: 0..+12 dB over stock, user decides
     * (subject only to their own optional cap in Settings). Speaker
     * protection underneath scales with phone volume + boost and is
     * shown in plain words, updating live.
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
                override fun onProgressChanged(sb: SeekBar?, progress: Int,
                                               fromUser: Boolean) {
                    if (fromUser && !suppressSliderEvents) {
                        val boostDb = SafetyRules.cappedBoost(
                            progress / 10f, prefs.maxBoostCapDb)
                        val (preampDb, loudnessMb) =
                            GainStaging.boostToGain(boostDb)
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
        hearingLabel = label(SafetyRules.HEARING_WARNING_TEXT, 13f,
            Gx.Color.warning, gravity = Gravity.START).apply {
            setLineSpacing(0f, 1.3f)
            visibility = View.GONE
        }
        card.addView(spacer(6))
        card.addView(hearingLabel)
        card.addView(spacer(8))
        protectionLabel = label("", 13f, Gx.Color.textSecondary,
            gravity = Gravity.START)
        protectionLabel.setLineSpacing(0f, 1.3f)
        card.addView(protectionLabel)
        return card
    }

    private fun testCard(): View {
        val card = card()
        card.addView(label("Hear the difference", 16f, Gx.Color.textPrimary,
            bold = true, gravity = Gravity.START))
        card.addView(spacer(4))
        card.addView(label(
            "Play the built-in warm chord loop, then flip the big A/B " +
                "switch on Home. GX6 on should sound fuller and smoother; " +
                "bypass is your original sound.",
            13f, Gx.Color.textSecondary, gravity = Gravity.START))
        card.addView(spacer(12))
        testButton = Button(this).apply {
            text = "▶  Play test sound"
            textSize = 16f
            isAllCaps = false
            minHeight = dp(56)
            setTextColor(Gx.Color.textPrimary)
            background = rounded(Gx.Color.surfaceElevated, Gx.Radius.md,
                Gx.Color.borderStrong)
            contentDescription = "Play or stop the built-in test sound"
            setOnClickListener {
                val playing = TestTone.toggle()
                text = if (playing) "■  Stop test sound"
                       else "▶  Play test sound"
            }
        }
        card.addView(testButton)
        return card
    }

    private fun doubleProcessingCard(): View {
        val card = card()
        card.addView(label("Avoid double-processing", 16f,
            Gx.Color.textPrimary, bold = true, gravity = Gravity.START))
        card.addView(spacer(6))
        card.addView(label(
            "Turn OFF your phone maker's own sound effects (for example " +
                "Dolby Atmos and the built-in equaliser in Sound quality " +
                "and effects). Two tunings stacked fight each other and " +
                "sound worse — GX6 Sound should be the only one running.",
            13f, Gx.Color.textSecondary, gravity = Gravity.START).apply {
            setLineSpacing(0f, 1.3f)
        })
        card.addView(spacer(12))
        card.addView(primaryButton("Open Android sound settings",
            "Open Android sound settings to turn off other sound effects") {
            openSoundSettings()
        })
        return card
    }

    private fun openSoundSettings() {
        val opened = runCatching {
            startActivity(Intent(Settings.ACTION_SOUND_SETTINGS))
        }.isSuccess
        if (!opened) runCatching {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }

    // ---------------------------------------------------------- Presets

    private val presetDescriptions = mapOf(
        "GX Signature Warm" to "Warm, full, smooth treble — the default",
        "GX Signature Bass" to "More low-end weight for music",
        "GX Signature Voice" to "Warm but speech-forward",
        "Movie / Cinema" to "Dialogue clarity + cinematic low end",
        "Music Live" to "Presence, air, wide stage",
        "Podcast / Voice" to "Cut rumble, lift speech",
        "Gaming" to "Footsteps and detail, controlled rumble",
        "Bass Head" to "Maximum bass — headphones recommended",
        "Treble Clarity" to "Brighten dull recordings",
        "Night" to "Quiet, compressed, no loud peaks",
        "Car" to "Fights road noise, compressed",
        "Flat" to "No colour — the honest reference"
    )

    private fun presetsPage(): LinearLayout {
        val body = pageBody()
        body.addView(sectionTitle("ALL PRESETS — FREE, UNLIMITED"))
        body.addView(presetGrid())
        body.addView(spacer(18))
        body.addView(sectionTitle("YOUR PRESETS"))
        body.addView(customCard())
        return body
    }

    private fun presetGrid(): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        Presets.ALL.chunked(2).forEach { rowPresets ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
            }
            rowPresets.forEach { preset ->
                val desc = presetDescriptions[preset.presetName] ?: ""
                val cardView = label(
                    "${preset.presetName}\n$desc", 14f,
                    Gx.Color.textSecondary, gravity = Gravity.START
                ).apply {
                    setLineSpacing(0f, 1.25f)
                    setPadding(dp(14), dp(12), dp(14), dp(12))
                    minHeight = dp(72)
                    isClickable = true
                    isFocusable = true
                    contentDescription = "Preset ${preset.presetName}. $desc"
                    setOnClickListener {
                        SoundEngine.setProfile(preset)
                        if (!SoundEngine.masterOn) setMaster(true)
                        refresh(rebuildEq = true)
                    }
                }
                presetCards[preset.presetName] = cardView
                row.addView(cardView, LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
                ).apply { marginEnd = dp(10) })
            }
            if (rowPresets.size == 1) {
                row.addView(View(this), LinearLayout.LayoutParams(0, dp(72), 1f))
            }
            box.addView(row)
            box.addView(spacer(10))
        }
        return box
    }

    private fun customCard(): View {
        val card = card()
        card.addView(label(
            "Save unlimited presets. Share any preset as text — friends " +
                "paste it into Import. Your presets also ride along in " +
                "Settings → Backup, so they survive a new phone.",
            13f, Gx.Color.textSecondary, gravity = Gravity.START))
        card.addView(spacer(12))
        val nameInput = EditText(this).apply {
            hint = "Preset name, e.g. My Warm Tune"
            setTextColor(Gx.Color.textPrimary)
            setHintTextColor(Gx.Color.textMuted)
            background = rounded(Gx.Color.surfaceElevated, Gx.Radius.md,
                Gx.Color.border)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            minHeight = dp(52)
            contentDescription = "Custom preset name"
        }
        card.addView(nameInput)
        card.addView(spacer(10))
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        row.addView(chip("Save current") {
            val name = nameInput.text.toString().trim()
            if (name.isEmpty()) {
                Toast.makeText(this, "Give the preset a name first",
                    Toast.LENGTH_SHORT).show()
            } else {
                prefs.saveCustomPreset(
                    SoundEngine.profile.copy(presetName = name))
                nameInput.text.clear()
                Toast.makeText(this, "Saved '$name'", Toast.LENGTH_SHORT).show()
                refresh(rebuildEq = false)
            }
        }, LinearLayout.LayoutParams(0, dp(48), 1f).apply { marginEnd = dp(8) })
        row.addView(chip("Export current") {
            shareText(
                "GX6 Sound preset: " + SoundEngine.profile.presetName,
                PresetShare.export(SoundEngine.profile),
                "Share GX6 Sound preset"
            )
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

    private fun shareText(subject: String, text: String, chooser: String) {
        startActivity(Intent.createChooser(
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, text)
            }, chooser))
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
                shareText("GX6 Sound preset: " + preset.presetName,
                    PresetShare.export(preset), "Share GX6 Sound preset")
            }.apply { contentDescription = "Share preset " + preset.presetName })
            row.addView(View(this).apply {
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

    // -------------------------------------------------------- Equaliser

    private fun equaliserPage(): LinearLayout {
        val body = pageBody()
        body.addView(sectionTitle("EQUALISER"))
        body.addView(eqCard())
        body.addView(spacer(18))
        body.addView(sectionTitle("ADVANCED"))
        body.addView(enhancementCard())
        return body
    }

    private fun eqCard(): View {
        val card = card()
        curveView = EqCurveView(this)
        curveView.contentDescription = "Equaliser curve graph"
        card.addView(curveView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(170)))
        card.addView(spacer(8))
        eqContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        card.addView(eqContainer)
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
        balanceSlider = enhancementRow(card, "Balance L ↔ R", 100) { v ->
            tweak { it.copy(balance = v - 50) }
        }
        limiterSlider = enhancementRow(card, "Compressor strength", 100) { v ->
            tweak { it.copy(limiterStrength = v) }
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
        limiterSwitch = switchRow(card, "Compressor / limiter") { checked ->
            tweak { it.copy(limiterOn = checked) }
        }
        volBassSwitch = switchRow(card, "Ease bass near max volume") { checked ->
            tweak { it.copy(volumeLinkedBass = checked) }
        }
        gamingSwitch = switchRow(
            card, "Gaming low-latency (width off on Gaming)"
        ) { checked ->
            prefs.gamingVirtualizerOff = checked
            SoundEngine.reloadFromPrefs()
            refresh(rebuildEq = false)
        }
        card.addView(spacer(4))
        card.addView(label(
            "Loudness and Preamp are the advanced view of the Volume " +
                "Boost slider on Home — moving any of them moves the " +
                "others. The width/virtualizer stage can add a little " +
                "delay, so Gaming low-latency forces it off while the " +
                "Gaming preset is active. Speaker protection eases bass " +
                "and tightens the limiter as phone volume + boost rise, " +
                "which greatly reduces distortion — but no app can " +
                "guarantee zero distortion on every phone and song at " +
                "max boost + max volume.",
            12f, Gx.Color.textMuted, gravity = Gravity.START).apply {
            setLineSpacing(0f, 1.3f)
        })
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
            LinearLayout.LayoutParams(dp(150), LinearLayout.LayoutParams.WRAP_CONTENT)
        )
        val slider = SeekBar(this).apply {
            this.max = max
            contentDescription = name
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, progress: Int,
                                               fromUser: Boolean) {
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
            setPadding(0, dp(4), 0, dp(4))
        }
        row.addView(
            label(name, 14f, Gx.Color.textPrimary, gravity = Gravity.START),
            LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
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

    // ------------------------------------------------------------- Scan

    private fun scanPage(): LinearLayout {
        val body = pageBody()
        body.addView(sectionTitle("YOUR PHONE"))
        body.addView(scanCard())
        body.addView(spacer(18))
        body.addView(sectionTitle("RECOMMENDATION"))
        body.addView(recommendCard())
        body.addView(spacer(18))
        body.addView(sectionTitle("PRIVACY"))
        body.addView(privacyCard())
        return body
    }

    private fun scanCard(): View {
        val card = card()
        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        titleRow.addView(
            label("Phone & speaker scan", 16f, Gx.Color.textPrimary,
                bold = true, gravity = Gravity.START),
            LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )
        titleRow.addView(chip("Rescan") { runScan(); refresh(rebuildEq = false) }
            .apply { contentDescription = "Rescan phone and speakers" })
        card.addView(titleRow)
        card.addView(spacer(6))
        scanText = label("Scanning your phone and speakers…", 13f,
            Gx.Color.textSecondary, gravity = Gravity.START)
        scanText.setLineSpacing(0f, 1.35f)
        card.addView(scanText)
        return card
    }

    private fun recommendCard(): View {
        val card = card()
        recommendText = label("Working out the best tuning for this phone…",
            14f, Gx.Color.textPrimary, gravity = Gravity.START)
        recommendText.setLineSpacing(0f, 1.3f)
        card.addView(recommendText)
        card.addView(spacer(12))
        card.addView(primaryButton("Apply Recommended",
            "Apply the recommended tuning for this phone") {
            applyRecommended()
        })
        return card
    }

    private fun privacyCard(): View {
        val card = card()
        card.addView(label("What GX6 Sound scans — and never scans", 16f,
            Gx.Color.textPrimary, bold = true, gravity = Gravity.START))
        card.addView(spacer(8))
        card.addView(label(PrivacyInfo.CARD_TEXT, 13f,
            Gx.Color.textSecondary, gravity = Gravity.START).apply {
            setLineSpacing(0f, 1.35f)
        })
        card.addView(spacer(8))
        card.addView(label(
            "Scanned: " + PrivacyInfo.SCAN_READS.joinToString("; ") + ".\n" +
                "Never scanned: " +
                PrivacyInfo.NEVER_READS.joinToString(", ") + ".",
            12f, Gx.Color.textMuted, gravity = Gravity.START).apply {
            setLineSpacing(0f, 1.35f)
        })
        return card
    }

    private fun runScan() {
        val report = PhoneScan.scan(this)
        prefs.hasScanned = true
        if (::scanText.isInitialized) {
            scanText.text = report.lines.joinToString("\n")
        }
        recommendation = Recommend.forScan(report.summary)
        val text = recommendation!!.headline + "\n" + recommendation!!.reason
        if (::recommendText.isInitialized) recommendText.text = text
        if (::homeRecommendText.isInitialized) homeRecommendText.text = text
    }

    // --------------------------------------------------------- Settings

    private fun settingsPage(): LinearLayout {
        val body = pageBody()
        body.addView(sectionTitle("PRIVACY"))
        body.addView(privacyCard())
        body.addView(spacer(18))
        body.addView(sectionTitle("BACKUP & RESTORE"))
        body.addView(backupCard())
        body.addView(spacer(18))
        body.addView(sectionTitle("HEARING SAFETY"))
        body.addView(hearingCard())
        body.addView(spacer(18))
        body.addView(sectionTitle("GENERAL"))
        body.addView(generalCard())
        body.addView(spacer(18))
        body.addView(sectionTitle("UPDATES"))
        body.addView(updatesCard())
        body.addView(spacer(18))
        body.addView(sectionTitle("ABOUT"))
        body.addView(aboutCard())
        return body
    }

    private fun backupCard(): View {
        val card = card()
        card.addView(label(
            "One text block with EVERY setting: master switch, boost " +
                "cap, every output/device profile and every custom " +
                "preset. Save it anywhere; paste it into Restore on " +
                "this phone or a new one. Nothing is uploaded — you " +
                "choose where the text goes.",
            13f, Gx.Color.textSecondary, gravity = Gravity.START).apply {
            setLineSpacing(0f, 1.3f)
        })
        card.addView(spacer(12))
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        row.addView(chip("Backup (share text)") {
            shareText("GX6 Sound backup", prefs.exportBackup(),
                "Share GX6 Sound backup")
        }.apply {
            contentDescription = "Back up all GX6 Sound settings as text"
        }, LinearLayout.LayoutParams(0, dp(52), 1f).apply { marginEnd = dp(8) })
        row.addView(chip("Restore") { showRestoreDialog() }.apply {
            contentDescription = "Restore GX6 Sound settings from backup text"
        }, LinearLayout.LayoutParams(0, dp(52), 1f))
        card.addView(row)
        return card
    }

    private fun showRestoreDialog() {
        val input = EditText(this).apply {
            hint = "Paste your GX6 Sound backup here"
            minLines = 5
        }
        AlertDialog.Builder(this)
            .setTitle("Restore backup")
            .setMessage(
                "This replaces all GX6 Sound settings and presets " +
                    "with the backup. A backup that doesn't check out " +
                    "changes nothing.")
            .setView(input)
            .setPositiveButton("Restore") { _, _ ->
                if (prefs.importBackup(input.text.toString())) {
                    SoundEngine.reloadFromPrefs()
                    if (SoundEngine.masterOn) {
                        runCatching { SoundService.start(this) }
                    }
                    GxWidgetProvider.refresh(this)
                    GxTileService.requestRefresh(this)
                    Toast.makeText(this, "Backup restored",
                        Toast.LENGTH_SHORT).show()
                    runScan()
                    refresh(rebuildEq = true)
                } else {
                    Toast.makeText(this,
                        "That backup text is not valid — nothing changed",
                        Toast.LENGTH_LONG).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun hearingCard(): View {
        val card = card()
        capLabel = label("", 16f, Gx.Color.textPrimary, bold = true,
            gravity = Gravity.START)
        card.addView(capLabel)
        card.addView(spacer(4))
        card.addView(label(
            "Optional maximum Volume Boost. The boost slider can never " +
                "go past your cap, on any output. +12 dB means no cap. " +
                "Very loud boost can damage hearing, especially on " +
                "headphones — a cap around +6 dB is a sensible guard.",
            13f, Gx.Color.textSecondary, gravity = Gravity.START).apply {
            setLineSpacing(0f, 1.3f)
        })
        card.addView(spacer(8))
        capSlider = SeekBar(this).apply {
            max = 120 // 0..+12.0 dB in 0.1 dB steps
            contentDescription = "Maximum volume boost cap, decibels"
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, progress: Int,
                                               fromUser: Boolean) {
                    if (fromUser && !suppressSliderEvents) {
                        prefs.maxBoostCapDb = progress / 10f
                        SoundEngine.reloadFromPrefs()
                        refresh(rebuildEq = false)
                    }
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        card.addView(capSlider, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(56)))
        return card
    }

    private fun generalCard(): View {
        val card = card()
        val bootSwitch = switchRow(card, "Start on boot / after update") {
            checked -> prefs.startOnBoot = checked
        }
        bootSwitch.isChecked = prefs.startOnBoot
        card.addView(spacer(4))
        card.addView(label(
            "Also: add the GX6 Sound Quick Settings tile (edit your " +
                "shade tiles) or the home-screen widget for one-tap " +
                "on/bypass without opening the app. The notification " +
                "has the same controls while tuning is active.",
            12f, Gx.Color.textMuted, gravity = Gravity.START).apply {
            setLineSpacing(0f, 1.3f)
        })
        card.addView(spacer(12))
        card.addView(primaryButton("Replay the 3-step guide",
            "Replay the first-run guide") { showFirstRunGuide() })
        return card
    }

    private fun aboutCard(): View {
        val card = card()
        card.addView(label("GX6 Sound v${currentVersion()}", 16f, Gx.Color.textPrimary,
            bold = true, gravity = Gravity.START))
        card.addView(spacer(6))
        card.addView(label(
            "Created by GeniusX6 (Adhip Pandey) — free, unlimited. " +
                "Every preset and feature unlocked for everyone: no " +
                "account, no ads, no subscriptions, no tracking.\n\n" +
                "Honest limits: exact flagship sound needs that " +
                "flagship's hardware — GX6 Sound tunes the character " +
                "toward premium flagship-style warmth, it cannot change " +
                "your speaker. Some apps use their own audio path and " +
                "bypass global tuning, and some phone makers override " +
                "global effects; the Home status shows honestly which " +
                "effects actually attached. An advanced per-app mode " +
                "via ADB is on the roadmap — it is not in this version, " +
                "and we won't pretend otherwise.",
            13f, Gx.Color.textSecondary, gravity = Gravity.START).apply {
            setLineSpacing(0f, 1.35f)
        })
        card.addView(spacer(12))
        card.addView(label(
            "GX6 Sound by GeniusX6 (Adhip Pandey) is an independent, " +
                "unofficial app. It is not affiliated with, endorsed " +
                "by, or sponsored by Apple, Google, Samsung, or Dolby " +
                "Laboratories. All product and company names are " +
                "trademarks of their respective owners and are used " +
                "only to describe compatibility. Android is a " +
                "trademark of Google LLC. Samsung and Galaxy are " +
                "trademarks of Samsung Electronics. Dolby and Dolby " +
                "Atmos are trademarks of Dolby Laboratories. Apple " +
                "and iPhone are trademarks of Apple Inc.\n\n" +
                "Name protection is separate from the code licence: " +
                "MIT grants rights to the code, not to the name. " +
                "\"GX6 Sound\" and the GeniusX6 name identify this " +
                "project and its official releases; forks must not " +
                "present themselves as GX6 Sound or imply endorsement " +
                "by GeniusX6 (Adhip Pandey).",
            12f, Gx.Color.textMuted, gravity = Gravity.START).apply {
            setLineSpacing(0f, 1.35f)
        })
        card.addView(spacer(12))
        card.addView(primaryButton("Open-source licences",
            "Show open-source licences") { showLicences() })
        card.addView(spacer(10))
        card.addView(primaryButton("What's new / Changelog",
            "Show the GX6 Sound changelog") { showChangelog() })
        return card
    }

    private fun showLicences() {
        AlertDialog.Builder(this)
            .setTitle("Open-source licences")
            .setMessage(
                "GX6 Sound — Copyright (c) 2026 GeniusX6 (Adhip " +
                    "Pandey). MIT licence (see LICENSE in the repo).\n\n" +
                    "Kotlin standard library — Copyright 2010-2024 " +
                    "JetBrains s.r.o and respective authors and " +
                    "developers. Licensed under the Apache License, " +
                    "Version 2.0. You may obtain a copy at " +
                    "http://www.apache.org/licenses/LICENSE-2.0 . " +
                    "Unless required by applicable law or agreed to " +
                    "in writing, software distributed under that " +
                    "licence is distributed on an \"AS IS\" BASIS, " +
                    "WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND. " +
                    "The full licence text and notices are in " +
                    "THIRD-PARTY-LICENSES.md in the GX6 Sound repo.\n\n" +
                    "No other third-party libraries are bundled. The " +
                    "GX6 family icon is original procedural artwork " +
                    "by GeniusX6 (Adhip Pandey) with no fonts in the " +
                    "artwork; the pre-v1.2.0 icon used DejaVu / " +
                    "Liberation glyphs (permissive licences, noted " +
                    "in THIRD-PARTY-LICENSES.md). No fonts, sounds " +
                    "or stock art are bundled in the app.")
            .setPositiveButton("Close", null)
            .show()
    }

    private fun updatesCard(): View {
        val card = card()
        card.addView(label("GX6 Sound v${currentVersion()}", 16f,
            Gx.Color.textPrimary, bold = true, gravity = Gravity.START))
        card.addView(spacer(6))
        card.addView(label(
            "GX6 Sound checks GitHub Releases for a newer version in " +
                "the background (at most once every 6 hours) and tells " +
                "you here if one is found. Updates download inside the " +
                "app; Android then asks you to tap Install once. Your " +
                "saved settings and presets are kept.\n\n" +
                "Internet is used only to check GitHub for updates — " +
                "no tracking, analytics or account, and no audio, " +
                "messages or contacts are ever scanned.",
            13f, Gx.Color.textSecondary, gravity = Gravity.START).apply {
            setLineSpacing(0f, 1.35f)
        })
        val status = label(updateStatusText, 13f, Gx.Color.textPrimary,
            gravity = Gravity.START).apply {
            setPadding(0, dp(10), 0, 0)
            setLineSpacing(0f, 1.3f)
            visibility = if (updateStatusText.isBlank()) View.GONE
                else View.VISIBLE
        }
        updateStatusView = status
        card.addView(status)
        card.addView(spacer(12))
        val checkButton = primaryButton("Check for updates",
            "Check GitHub for a newer GX6 Sound") { manualUpdateCheck() }
        checkButton.isEnabled = !updateBusy
        updateCheckButton = checkButton
        card.addView(checkButton)
        card.addView(spacer(10))
        card.addView(primaryButton("What's new / Changelog",
            "Show the GX6 Sound changelog") { showChangelog() })
        return card
    }

    private fun showChangelog() {
        AlertDialog.Builder(this)
            .setTitle("What's new — GX6 Sound")
            .setMessage(ChangelogInfo.text())
            .setPositiveButton("Close", null)
            .show()
    }

    // ------------------------------------------------- in-app updater

    private fun currentVersion(): String = try {
        @Suppress("DEPRECATION")
        packageManager.getPackageInfo(packageName, 0).versionName
            ?.takeIf { it.isNotBlank() } ?: FALLBACK_VERSION
    } catch (e: Exception) {
        FALLBACK_VERSION
    }

    private fun setUpdateStatus(text: String) {
        updateStatusText = text
        updateStatusView?.apply {
            this.text = text
            visibility = if (text.isBlank()) View.GONE else View.VISIBLE
        }
    }

    // Background check on launch: throttled, completely silent
    // unless a newer version is found. Never delays EQ/audio.
    private fun backgroundUpdateCheck() {
        if (updateBusy || updateDialogShowing) return
        val now = System.currentTimeMillis()
        if (now - prefs.lastUpdateCheckMs < UPDATE_CHECK_INTERVAL_MS) return
        updateBusy = true
        updateIo.execute {
            val result = Updater.checkLatest(currentVersion())
            main.post {
                updateBusy = false
                if (isFinishing || isDestroyed) return@post
                when (result) {
                    is UpdateCheck.Ok -> {
                        prefs.lastUpdateCheckMs = System.currentTimeMillis()
                        val release = result.release
                        if (UpdateLogic.isNewer(release.version, currentVersion()) &&
                            release.apk != null &&
                            release.version != prefs.dismissedUpdateVersion
                        ) {
                            if (guideShowing) pendingUpdatePrompt = release
                            else showUpdatePrompt(release)
                        }
                    }
                    is UpdateCheck.Err -> {
                        // Silent in the background. Rate-limiting still
                        // stamps the throttle so we back off properly.
                        if (result.rateLimited) {
                            prefs.lastUpdateCheckMs = System.currentTimeMillis()
                        }
                    }
                }
            }
        }
    }

    // Manual check from Settings: bypasses the throttle and the
    // "Later" dismissal, and always reports a result.
    private fun manualUpdateCheck() {
        if (updateBusy) return
        updateBusy = true
        updateCheckButton?.isEnabled = false
        setUpdateStatus("Checking for updates\u2026")
        updateIo.execute {
            val result = Updater.checkLatest(currentVersion())
            main.post {
                updateBusy = false
                updateCheckButton?.isEnabled = true
                if (isFinishing || isDestroyed) return@post
                when (result) {
                    is UpdateCheck.Ok -> {
                        prefs.lastUpdateCheckMs = System.currentTimeMillis()
                        val release = result.release
                        when {
                            !UpdateLogic.isNewer(release.version, currentVersion()) ->
                                setUpdateStatus(
                                    "You're up to date — GX6 Sound " +
                                        "${currentVersion()} is the latest version."
                                )
                            release.apk == null -> setUpdateStatus(
                                "GX6 Sound ${release.version} is out, but no " +
                                    "GX6-Sound-v${release.version}.apk was " +
                                    "attached to the release yet. Try again later."
                            )
                            else -> {
                                setUpdateStatus(
                                    "Update available: GX6 Sound " +
                                        "${release.version} (you have " +
                                        "${currentVersion()})."
                                )
                                showUpdatePrompt(release)
                            }
                        }
                    }
                    is UpdateCheck.Err -> {
                        if (result.rateLimited) {
                            prefs.lastUpdateCheckMs = System.currentTimeMillis()
                        }
                        setUpdateStatus(result.message)
                    }
                }
            }
        }
    }

    private fun showUpdatePrompt(release: ReleaseInfo) {
        if (isFinishing || isDestroyed || updateDialogShowing || updateBusy) return
        val notes = UpdateLogic.notesSummary(release.notes)
        val message = buildString {
            append("You have GX6 Sound ${currentVersion()}. ")
            append("Version ${release.version} is available.")
            if (notes.isNotBlank()) append("\n\n").append(notes)
            append(
                "\n\nThe update downloads inside the app, then Android " +
                    "asks you to tap Install once — sideloaded apps can't " +
                    "install silently. Your saved settings and presets " +
                    "are kept."
            )
        }
        updateDialogShowing = true
        AlertDialog.Builder(this)
            .setTitle("Update available — GX6 Sound ${release.version}")
            .setMessage(message)
            .setPositiveButton("Download & install") { _, _ ->
                downloadAndInstall(release)
            }
            .setNegativeButton("Later") { _, _ ->
                prefs.dismissedUpdateVersion = release.version
                setUpdateStatus(
                    "GX6 Sound ${release.version} is available whenever " +
                        "you're ready — tap \u201cCheck for updates\u201d to get it."
                )
            }
            .setOnDismissListener { updateDialogShowing = false }
            .show()
    }

    private fun downloadAndInstall(release: ReleaseInfo) {
        val asset = release.apk ?: return
        if (updateBusy) return
        updateBusy = true
        downloadCancelled = false
        updateCheckButton?.isEnabled = false

        val bar = ProgressBar(this, null,
            android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
            layoutParams = LinearLayout.LayoutParams(-1, dp(8))
        }
        val pctLabel = label("Starting download\u2026", 14f,
            Gx.Color.textSecondary, gravity = Gravity.START).apply {
            setPadding(0, dp(10), 0, 0)
        }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(16), dp(24), dp(4))
            addView(bar)
            addView(pctLabel)
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle("Downloading GX6 Sound ${release.version}")
            .setView(box)
            .setCancelable(false)
            .setNegativeButton("Cancel") { _, _ -> downloadCancelled = true }
            .create()
        dialog.show()
        setUpdateStatus("Downloading GX6 Sound ${release.version}\u2026")

        // Basename only, whatever the release asset is called.
        val safeName = asset.name.substringAfterLast('/')
            .substringAfterLast('\\')
            .ifBlank { "GX6-Sound-v${release.version}.apk" }
        val dest = File(File(cacheDir, "updates"), safeName)
        updateIo.execute {
            val file = Updater.downloadApk(
                asset, dest,
                isCancelled = { downloadCancelled },
                onProgress = { pct ->
                    main.post {
                        if (pct < 0) {
                            bar.isIndeterminate = true
                            pctLabel.text = "Downloading\u2026"
                        } else {
                            bar.isIndeterminate = false
                            bar.progress = pct
                            pctLabel.text = "Downloading\u2026 $pct%"
                        }
                    }
                }
            )
            main.post {
                try { dialog.dismiss() } catch (e: Exception) { }
                updateBusy = false
                updateCheckButton?.isEnabled = true
                if (isFinishing || isDestroyed) return@post
                when {
                    downloadCancelled -> setUpdateStatus(
                        "Download cancelled. You're still on GX6 Sound " +
                            "${currentVersion()} — tap \u201cCheck for " +
                            "updates\u201d any time to try again."
                    )
                    file == null -> {
                        setUpdateStatus(
                            "The update download didn't finish. Check your " +
                                "internet connection and tap \u201cCheck for " +
                                "updates\u201d to try again."
                        )
                        Toast.makeText(this,
                            "Update download failed. Nothing was installed.",
                            Toast.LENGTH_LONG).show()
                    }
                    canInstallPackages() -> {
                        setUpdateStatus(
                            "Downloaded GX6 Sound ${release.version}. " +
                                "Android's installer is open — tap Install " +
                                "to finish updating."
                        )
                        launchInstaller(file)
                    }
                    else -> {
                        pendingInstallFile = file
                        setUpdateStatus(
                            "Downloaded GX6 Sound ${release.version}. " +
                                "Android needs your OK before GX6 Sound " +
                                "can install it."
                        )
                        showInstallPermissionDialog(release)
                    }
                }
            }
        }
    }

    private fun canInstallPackages(): Boolean =
        if (Build.VERSION.SDK_INT >= 26) packageManager.canRequestPackageInstalls()
        else true

    private fun showInstallPermissionDialog(release: ReleaseInfo) {
        if (isFinishing || isDestroyed) return
        AlertDialog.Builder(this)
            .setTitle("One Android OK needed")
            .setMessage(
                "GX6 Sound ${release.version} is downloaded and ready. " +
                    "Android doesn't let apps installed outside Google " +
                    "Play update themselves until you allow it once:\n\n" +
                    "On the next screen, turn on \u201cAllow from this " +
                    "source\u201d for GX6 Sound, then come back — the " +
                    "install will continue where it left off. You can " +
                    "turn it off again any time in Android Settings."
            )
            .setPositiveButton("Open Settings") { _, _ ->
                awaitingInstallPermission = true
                try {
                    startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                            Uri.parse("package:$packageName")
                        )
                    )
                } catch (e: Exception) {
                    awaitingInstallPermission = false
                    setUpdateStatus(
                        "Couldn't open Android Settings from here. Open " +
                            "Settings \u2192 Apps \u2192 GX6 Sound \u2192 " +
                            "Install unknown apps, allow it, then tap " +
                            "\u201cCheck for updates\u201d again."
                    )
                }
            }
            .setNegativeButton("Not now") { _, _ ->
                setUpdateStatus(
                    "GX6 Sound ${release.version} is downloaded but not " +
                        "installed. Tap \u201cCheck for updates\u201d when " +
                        "you're ready."
                )
            }
            .show()
    }

    private fun launchInstaller(file: File) {
        try {
            val uri = ApkProvider.uriFor(file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                clipData = ClipData.newRawUri("GX6 Sound update", uri)
            }
            startActivity(intent)
        } catch (e: Exception) {
            setUpdateStatus(
                "Couldn't open Android's installer. You can download " +
                    "the update yourself from GitHub Releases instead."
            )
            Toast.makeText(this, "Couldn't open Android's installer.",
                Toast.LENGTH_LONG).show()
        }
    }

    private companion object {
        // Keep in step with versionName in build-apk.sh and
        // app/build.gradle.kts (only used if PackageManager fails).
        const val FALLBACK_VERSION = "1.2.0"
        const val UPDATE_CHECK_INTERVAL_MS = 6L * 60 * 60 * 1000 // 6 hours
    }

    private fun showFirstRunGuide() {
        prefs.firstRunGuideSeen = true
        guideShowing = true
        AlertDialog.Builder(this)
            .setTitle("Welcome to GX6 Sound")
            .setMessage(
                "1. Scan — GX6 Sound reads only your model, Android " +
                    "version, speakers/outputs, EQ bands and effect " +
                    "support. Internet is used only to check GitHub " +
                    "for updates.\n\n" +
                    "2. Apply Recommended on Home, then set Volume " +
                    "Boost your way (default +5 dB).\n\n" +
                    "3. Flip the big A/B switch to hear before/after. " +
                    "Turn off your phone maker's own sound effects so " +
                    "only GX6 Sound is tuning.\n\n" +
                    "Free and unlimited — no account, no ads.")
            .setPositiveButton("Start tuning", null)
            .setOnDismissListener {
                guideShowing = false
                val release = pendingUpdatePrompt
                pendingUpdatePrompt = null
                if (release != null) {
                    main.postDelayed({ showUpdatePrompt(release) }, 600)
                }
            }
            .show()
    }

    // --------------------------------------------------------------- refresh

    private fun refresh(rebuildEq: Boolean) {
        if (!::statusText.isInitialized) return
        val s = SoundEngine.status
        val on = SoundEngine.masterOn
        fun mark(ok: Boolean) = if (ok) "●" else "○"
        statusText.text = buildString {
            append("Output: ${SoundEngine.output.label}  ·  " +
                "Preset: ${SoundEngine.profile.presetName}\n")
            append("${mark(s.equalizer)} Equaliser   ${mark(s.bassBoost)} Bass   ")
            append("${mark(s.virtualizer)} Width   ${mark(s.loudness)} Loudness   ")
            append("${mark(s.limiter)} Limiter")
            if (!s.anyAttached) {
                append("\n\n⚠ This phone refused global audio effects. " +
                    "GX6 Sound cannot tune other apps here — try " +
                    "restarting the phone, and turn off the phone " +
                    "maker's own sound effects, which can block others.")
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
        presetCards.forEach { (name, cardView) ->
            cardView.setChipState(name == SoundEngine.profile.presetName)
        }
        suppressSliderEvents = true
        val boostDb = SoundEngine.profile.volumeBoostDb
        val effectiveBoost = SoundEngine.effectiveBoostDb()
        boostSlider?.max = (prefs.maxBoostCapDb * 10).toInt().coerceAtLeast(0)
        boostSlider?.progress =
            (effectiveBoost.coerceIn(0f, 12f) * 10).toInt()
        if (::boostLabel.isInitialized) {
            boostLabel.text = "Volume boost  " +
                String.format("+%.1f dB", effectiveBoost.coerceAtLeast(0f)) +
                "  ·  " + GainStaging.boostLabel(effectiveBoost) +
                if (prefs.maxBoostCapDb < 12f) {
                    "  (cap +" +
                        String.format("%.1f", prefs.maxBoostCapDb) + " dB)"
                } else ""
        }
        if (::hearingLabel.isInitialized) {
            hearingLabel.visibility =
                if (SafetyRules.hearingWarning(effectiveBoost)) View.VISIBLE
                else View.GONE
        }
        if (::protectionLabel.isInitialized) {
            val prot = SoundEngine.protection
            val volPct = (SoundEngine.volumeFraction * 100).toInt()
            protectionLabel.text =
                if (SoundEngine.output == OutputType.SPEAKER) {
                    "Speaker protection: ${prot.levelLabel} — phone volume " +
                        "$volPct%, boost " +
                        String.format("+%.1f dB",
                            effectiveBoost.coerceAtLeast(0f)) + ". " +
                        when (prot.levelLabel) {
                            "Strong" -> "Bass eased and gain capped so " +
                                "the speaker doesn't distort at this volume."
                            "Medium" -> "Bass easing in gently to stay " +
                                "clean as volume rises."
                            else -> "Full bass and full boost allowed at " +
                                "this volume."
                        }
                } else {
                    "Headphone protection: ${prot.levelLabel} — your " +
                        "boost stays yours; the limiter only catches " +
                        "clipping peaks. This output remembers its own " +
                        "profile and recalls it automatically."
                }
        }
        capSlider?.progress = (prefs.maxBoostCapDb * 10).toInt()
        if (::capLabel.isInitialized) {
            capLabel.text = "Max boost cap  +" +
                String.format("%.1f dB", prefs.maxBoostCapDb) +
                if (prefs.maxBoostCapDb >= 12f) "  (no cap)" else ""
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
        gamingSwitch?.isChecked = prefs.gamingVirtualizerOff
        suppressSliderEvents = false
        if (::curveView.isInitialized) {
            curveView.setCurve(SoundEngine.profile.curve)
        }
        refreshCustomList()
        if (rebuildEq || eqBandCount != s.bandCentreHz.size) buildEqSliders()
    }

    private fun buildEqSliders() {
        val s = SoundEngine.status
        eqBandCount = s.bandCentreHz.size
        eqContainer.removeAllViews()
        if (s.bandCentreHz.isEmpty()) {
            eqContainer.addView(label(
                "Equaliser unavailable on this phone — the system " +
                    "refused the global EQ. Bass/width/loudness in " +
                    "Advanced may still work.",
                13f, Gx.Color.warning, gravity = Gravity.START))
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
                label(Presets.freqLabel(hz), 13f, Gx.Color.textSecondary,
                    gravity = Gravity.END),
                LinearLayout.LayoutParams(dp(44), dp(48))
            )
            val valueLabel = label(
                formatDb(gains[index]), 13f, Gx.Color.textPrimary,
                gravity = Gravity.END
            )
            val slider = SeekBar(this).apply {
                max = steps
                progress = ((gains[index] - s.minDb) * 2).toInt()
                contentDescription = "Equaliser ${Presets.freqLabel(hz)} hertz"
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(sb: SeekBar?, progress: Int,
                                                   fromUser: Boolean) {
                        val db = s.minDb + progress / 2f
                        valueLabel.text = formatDb(db)
                        if (fromUser && !suppressSliderEvents) {
                            onEqSliderChanged()
                        }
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
        eqContainer.addView(label(
            "Saved automatically for ${SoundEngine.output.label.lowercase()}.",
            12f, Gx.Color.textMuted, gravity = Gravity.START))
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

    private fun primaryButton(
        text: String,
        description: String,
        onClick: () -> Unit
    ): Button = Button(this).apply {
        this.text = text
        textSize = 16f
        isAllCaps = false
        minHeight = dp(56)
        setTextColor(Gx.Color.textPrimary)
        background = rounded(Gx.Color.brandGreenDark, Gx.Radius.md,
            Gx.Color.brandGreenBright)
        contentDescription = description
        setOnClickListener { onClick() }
    }

    private fun sectionTitle(text: String): TextView =
        label(text, 13f, Gx.Color.textMuted, bold = true,
            gravity = Gravity.START).apply {
            letterSpacing = 0.08f
            setPadding(0, 0, 0, dp(8))
        }

    private fun spacer(heightDp: Int): View = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(heightDp)
        )
    }
}
