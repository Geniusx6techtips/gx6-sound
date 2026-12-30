// Tune GX6 — tab state, privacy facts and safety rules (pure Kotlin).
// Copyright (c) 2026 GeniusX6 (Adhip Pandey) — free, unlimited.
package com.geniusx6.gx6sound.audio

/** Bottom-navigation tabs. Order here is the order on screen. */
enum class GxTab(val key: String, val label: String, val symbol: String) {
    HOME("home", "Home", "⌂"),
    PRESETS("presets", "Presets", "♪"),
    EQUALISER("equaliser", "Equaliser", "≋"),
    SCAN("scan", "Scan", "◎"),
    SETTINGS("settings", "Settings", "⚙");

    companion object {
        fun fromKey(key: String?): GxTab =
            values().firstOrNull { it.key == key } ?: HOME
    }
}

/**
 * Which tab is showing. Kept outside the views so switching tabs never
 * loses scroll positions, slider state or the scan report: every tab's
 * views stay alive, only visibility changes.
 */
data class TabState(val selected: GxTab = GxTab.HOME) {
    fun select(tab: GxTab): TabState = copy(selected = tab)
    fun isVisible(tab: GxTab): Boolean = tab == selected
}

/**
 * The exact privacy facts shown in the Scan and Settings privacy cards.
 * Single source of truth: the manifest permission list in the tests is
 * checked against [PERMISSIONS], so the card can never quietly drift
 * away from what the app actually asks Android for.
 */
object PrivacyInfo {

    /** Every permission Tune GX6 declares. Nothing else. */
    val PERMISSIONS = listOf(
        "android.permission.INTERNET",
        "android.permission.REQUEST_INSTALL_PACKAGES",
        "android.permission.MODIFY_AUDIO_SETTINGS",
        "android.permission.FOREGROUND_SERVICE",
        "android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK",
        "android.permission.POST_NOTIFICATIONS",
        "android.permission.RECEIVE_BOOT_COMPLETED"
    )

    /** The only things the phone scan reads. */
    val SCAN_READS = listOf(
        "Phone model and Android version",
        "Audio outputs and speakers (type, channels, sample rates)",
        "Equaliser bands your phone offers",
        "Which audio effects your phone supports"
    )

    /** Things Tune GX6 never reads, stated plainly in the app. */
    val NEVER_READS = listOf(
        "Messages", "Contacts", "Photos", "Location", "Files",
        "Call history", "Other apps' data"
    )

    const val CARD_TEXT =
        "Tune GX6 scans only what tuning needs: your phone model, " +
            "Android version, audio outputs/speakers, equaliser bands " +
            "and which audio effects your phone supports.\n\n" +
            "It never reads messages, contacts, photos, location or " +
            "files, and your audio is never scanned or sent anywhere. " +
            "Internet is used only to check GitHub for Tune GX6 " +
            "updates and download one if you tap Download & install. " +
            "No account, no ads, no tracking or analytics, free and " +
            "unlimited."
}

/** Hearing-safety + low-latency rules shared by UI and engine. */
object SafetyRules {

    /** Boost at/above this (dB) shows the hearing warning. */
    const val HEARING_WARNING_DB = 8f

    fun hearingWarning(boostDb: Float): Boolean =
        boostDb >= HEARING_WARNING_DB

    const val HEARING_WARNING_TEXT =
        "⚠ Very loud boost can damage hearing, especially on " +
            "headphones. Keep the phone volume moderate and take " +
            "breaks. You can set a maximum boost cap in Settings."

    /**
     * Enforce the user's optional max-boost cap (Settings). The cap is
     * clamped to the 0..+12 dB boost range; a cap of +12 means no cap.
     */
    fun cappedBoost(boostDb: Float, capDb: Float): Float =
        boostDb.coerceIn(
            GainStaging.BOOST_MIN_DB,
            capDb.coerceIn(GainStaging.BOOST_MIN_DB, GainStaging.BOOST_MAX_DB)
        )

    /**
     * Gaming low-latency: the virtualizer (width) stage can add delay,
     * so when the user enables this option it is forced off while the
     * Gaming preset is active. Every other preset is untouched.
     */
    fun effectiveVirtualizer(
        profile: SoundProfile,
        gamingVirtualizerOff: Boolean
    ): Int =
        if (gamingVirtualizerOff && profile.presetName == Presets.GAMING.presetName) 0
        else profile.virtualizer.coerceIn(0, 1000)
}

/**
 * v1.3.0 one-time tip card (Home). "Got it" (or the ✕) dismisses it
 * for good; "Show next time" hides it for this launch only, so it
 * comes back next open. Settings → General → Show tips again resets
 * the permanent dismissal. Pure logic so it is unit-tested.
 */
object TipsLogic {
    const val TITLE = "Quick tips"
    val BULLETS = listOf(
        "Flip the big A/B switch to hear GX6 tuning vs your original sound.",
        "Turn off your phone maker's own sound effects so only Tune GX6 is tuning.",
        "Volume Boost is yours to set — Settings has an optional safety cap."
    )
    const val GOT_IT = "Got it"
    const val SHOW_NEXT_TIME = "Show next time"

    fun shouldShow(dismissedForever: Boolean, hiddenThisLaunch: Boolean): Boolean =
        !dismissedForever && !hiddenThisLaunch
}

/**
 * v1.3.0 appearance choice (Settings → Appearance). Dark is the GX
 * default look; System follows the phone, Light/Dark pin it.
 */
enum class Appearance(val key: String, val label: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark");

    /** Resolve to dark-or-not given the phone's current night mode. */
    fun isDark(systemNight: Boolean): Boolean = when (this) {
        SYSTEM -> systemNight
        LIGHT -> false
        DARK -> true
    }

    companion object {
        fun fromKey(key: String?): Appearance =
            values().firstOrNull { it.key == key } ?: SYSTEM
    }
}
