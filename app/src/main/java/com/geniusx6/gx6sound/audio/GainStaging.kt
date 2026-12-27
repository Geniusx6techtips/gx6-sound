// GX6 Sound — gain staging + speaker protection (pure Kotlin, testable).
// Copyright (c) 2026 GeniusX6 (Adhip Pandey) — free, unlimited.
//
// v1.0.1 volume fix, Adhip's direction: "Let user decide the volume
// level, based on the volume, don't let speakers distort."
//
// v1.0.0 staged the compressor far too hot: at the default strength 50
// the 3-band compressor threshold was -21 dB, ratio 2.5, makeup only
// +1 dB, and the limiter sat at -5 dB with no post gain — music was
// many dB below bypass ("perfect but super low" on a real S26 Ultra).
//
// Now: the user picks Volume Boost (0..+12 dB, default ~+5 dB), the
// compressor is gentle glue with makeup gain paid back, the limiter is
// a peak-catcher near 0 dB, and speaker protection scales smoothly
// with BOTH phone media volume and chosen boost — easing bass and
// tightening the limiter/cap as combined level rises, so full boost
// is allowed at low/mid volume and the speaker is guarded at max.
// Honest limit: protection greatly reduces distortion risk; it cannot
// guarantee zero distortion on every phone/song at max boost + max
// volume.
package com.geniusx6.gx6sound.audio

import kotlin.math.roundToInt

/** Multiband compressor settings derived from the 0..100 strength. */
data class MbcSettings(
    val thresholdDb: Float,
    val ratio: Float,
    val makeupDb: Float
)

/** Limiter settings derived from the 0..100 strength. */
data class LimiterSettings(
    val thresholdDb: Float,
    val ratio: Float,
    val postGainDb: Float
)

/**
 * Live speaker-protection state for the current phone volume + boost.
 * All scales are smooth functions of combined level — no steps, no
 * pumping when the user rides the volume buttons.
 */
data class Protection(
    /** 0 = no risk, 1 = max combined level. */
    val strength: Float,
    /** Multiplier for bass-boost strength (1 = full bass). */
    val bassScale: Float,
    /** Multiplier for positive low-EQ-band gains (1 = full). */
    val lowEqScale: Float,
    /** Limiter threshold after protection tightening, dB. */
    val limiterThresholdDb: Float,
    /** Limiter ratio after protection tightening. */
    val limiterRatio: Float,
    /** Cap on effective boost (preamp + loudness), dB. */
    val gainCapDb: Float,
    /** Plain-words level for the UI: Light / Medium / Strong. */
    val levelLabel: String
)

object GainStaging {

    /**
     * Gain-staging schema version. v1 = v1.0.0 (too quiet). Profiles
     * saved under an older version are migrated once on upgrade: their
     * boost/loudness/preamp/limiter fields reset to the new defaults
     * while preset choice, EQ curve, bass/width, balance and custom
     * presets are kept.
     */
    const val VERSION = 2

    /** User Volume Boost range, dB over stock. */
    const val BOOST_MIN_DB = 0f
    const val BOOST_MAX_DB = 12f

    /**
     * Gentle glue compression. Strength 50 (default): threshold
     * -11.5 dB, ratio 1.7, makeup +1.25 dB. Strength 0 barely touches
     * anything (-7 dB, ratio 1.0, no makeup); strength 100 is real
     * compression for Night/Car (-16 dB, ratio 2.4, makeup +2.5 dB) —
     * still nowhere near the v1.0.0 crush (-21 dB / 2.5 at strength 50).
     */
    fun mbc(strength: Int): MbcSettings {
        val t = strength.coerceIn(0, 100) / 100f
        return MbcSettings(
            thresholdDb = -7f - 9f * t,
            ratio = 1f + 1.4f * t,
            makeupDb = 2.5f * t
        )
    }

    /**
     * Peak-catcher only. Strength 50: threshold -1.5 dB, ratio 12,
     * post gain +0.5 dB. It catches bass-boost peaks just below
     * clipping instead of sitting at -5 dB eating the whole signal.
     */
    fun limiter(strength: Int): LimiterSettings {
        val t = strength.coerceIn(0, 100) / 100f
        return LimiterSettings(
            thresholdDb = -1f - 1f * t,
            ratio = 8f + 8f * t,
            postGainDb = 1f * t
        )
    }

    /**
     * Volume Boost (dB over stock, user decides 0..+12) mapped onto
     * preamp + loudness so their sum equals the chosen boost:
     * +5 dB = +1 dB preamp + 400 mB loudness (healthy default),
     * +12 dB = +6 dB preamp + 600 mB loudness (clearly louder than
     * stock; speaker protection + limiter guard the peaks).
     */
    fun boostToGain(boostDb: Float): Pair<Float, Int> {
        val b = boostDb.coerceIn(BOOST_MIN_DB, BOOST_MAX_DB)
        val loudnessMb = minOf(600f, b * 80f).roundToInt()
        val preampDb = b - loudnessMb / 100f
        return preampDb to loudnessMb
    }

    /** Boost a profile's preamp + loudness add up to, dB. */
    fun boostOf(profile: SoundProfile): Float =
        profile.preampDb + profile.loudnessMb / 100f

    /** Plain label for a boost level, shown next to the dB value. */
    fun boostLabel(boostDb: Float): String = when {
        boostDb <= 0.05f -> "Normal"
        boostDb < 3f -> "Slightly louder"
        boostDb < 6.5f -> "Loud"
        boostDb < 9.5f -> "Very loud"
        else -> "Max"
    }

    /**
     * Speaker protection for the current combined level.
     *
     * Risk rises smoothly with phone media volume (from 50% up) and
     * with chosen boost (from +4 dB up). On the phone speaker at max
     * volume + max boost, risk is 1: bass eased to 35%, low-EQ boost
     * eased to 45%, limiter tightened 2 dB with a higher ratio, and
     * effective boost capped at +6 dB. At low/mid volume risk is near
     * 0: full bass, full user boost. Headphones/Bluetooth use a much
     * gentler curve (they handle level far better than a phone
     * speaker) — the user's boost is still theirs and the limiter
     * still catches clipping.
     */
    fun protection(
        speakerOutput: Boolean,
        volumeFraction: Float,
        boostDb: Float,
        limiterStrength: Int
    ): Protection {
        val vol = volumeFraction.coerceIn(0f, 1f)
        val boost = boostDb.coerceIn(-6f, BOOST_MAX_DB)
        val volRisk = ((vol - 0.5f) / 0.5f).coerceIn(0f, 1f)
        val boostRisk = ((boost - 4f) / 8f).coerceIn(0f, 1f)
        var risk = (0.65f * volRisk + 0.55f * boostRisk).coerceIn(0f, 1f)
        if (!speakerOutput) risk *= 0.35f
        val base = limiter(limiterStrength)
        return Protection(
            strength = risk,
            bassScale = 1f - 0.65f * risk,
            lowEqScale = 1f - 0.55f * risk,
            limiterThresholdDb = base.thresholdDb - 2f * risk,
            limiterRatio = base.ratio + 8f * risk,
            gainCapDb = BOOST_MAX_DB - 6f * risk,
            levelLabel = when {
                risk < 0.35f -> "Light"
                risk < 0.7f -> "Medium"
                else -> "Strong"
            }
        )
    }

    /**
     * Effective preamp + loudness after the protection gain cap. When
     * the user's boost is under the cap their exact advanced settings
     * pass through untouched; over the cap, gain is re-derived from
     * the capped boost so the speaker is never driven past it.
     */
    fun effectiveGain(profile: SoundProfile, protection: Protection): Pair<Float, Int> {
        val boost = boostOf(profile)
        return if (boost <= protection.gainCapDb) {
            profile.preampDb to profile.loudnessMb
        } else {
            boostToGain(protection.gainCapDb)
        }
    }

    /**
     * Nominal boost before compression, dB: preamp + loudness +
     * compressor makeup + limiter post gain. Tests use it to prove a
     * default profile is not staged quieter than bypass.
     */
    fun nominalBoostDb(profile: SoundProfile): Float {
        if (!profile.limiterOn) return boostOf(profile)
        return boostOf(profile) +
            mbc(profile.limiterStrength).makeupDb +
            limiter(profile.limiterStrength).postGainDb
    }

    /**
     * One-time upgrade migration for a saved profile: reset only the
     * gain-staging fields (volume boost, loudness, preamp, limiter
     * on/strength) to the current defaults for its preset, keeping
     * the user's preset choice, EQ curve, bass/width, balance and
     * volume-linked bass. Unknown names ("Recommended", custom
     * presets) take the GX Signature Warm gain defaults.
     */
    fun migrate(profile: SoundProfile): SoundProfile {
        val base = Presets.byName(profile.presetName)
        return profile.copy(
            volumeBoostDb = base.volumeBoostDb,
            loudnessMb = base.loudnessMb,
            preampDb = base.preampDb,
            limiterOn = base.limiterOn,
            limiterStrength = base.limiterStrength
        )
    }
}
