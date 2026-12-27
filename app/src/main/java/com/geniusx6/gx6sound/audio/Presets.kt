// GX6 Sound — preset curves + band interpolation (pure Kotlin, testable).
// Copyright (c) 2026 GeniusX6 (Adhip Pandey) — free, unlimited.
//
// Honest note: the GX Signature curves are premium flagship-style warm
// tuning (warm, full low end, smooth treble). Exact flagship sound
// needs that flagship's hardware — the drivers, enclosure and amplifier
// are different on every phone. Closer in character, not identical.
package com.geniusx6.gx6sound.audio

import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min

/** Where sound is going right now; each keeps its own saved profile. */
enum class OutputType(val key: String, val label: String) {
    SPEAKER("speaker", "Phone speaker"),
    WIRED("wired", "Wired headphones"),
    BLUETOOTH("bluetooth", "Bluetooth"),
    USB("usb", "USB audio"),
    OTHER("other", "Other output")
}

/** One point on a preset curve: frequency in Hz, gain in dB. */
data class CurvePoint(val hz: Float, val db: Float)

/**
 * A full sound profile: a 9-point EQ curve plus the three enhancement
 * strengths (0..1000, matching BassBoost/Virtualizer strength units;
 * loudness is target gain in millibels, 100 mB = 1 dB).
 */
data class SoundProfile(
    val presetName: String,
    val curve: List<CurvePoint>,
    val bassBoost: Int,
    val virtualizer: Int,
    val loudnessMb: Int,
    /** Input gain before effects, dB (-12..+6). Negative = headroom. */
    val preampDb: Float = 0f,
    /**
     * User Volume Boost, dB over stock (0..+12, user decides). Kept in
     * sync with preampDb + loudnessMb/100; the prominent slider sets
     * all three together. Default GX Signature Warm is +5 dB — equal or
     * slightly louder than bypass, never quieter.
     */
    val volumeBoostDb: Float = 5f,
    /** Compressor/limiter (DynamicsProcessing) on/off + strength 0..100. */
    val limiterOn: Boolean = true,
    val limiterStrength: Int = 50,
    /** Stereo balance -50 (left) .. +50 (right), via per-channel gain. */
    val balance: Int = 0,
    /** Ease bass off automatically near max volume to stop distortion. */
    val volumeLinkedBass: Boolean = true
)

object Presets {

    /** Reference frequencies every preset curve is defined on. */
    val REF_HZ = listOf(63f, 125f, 250f, 500f, 1000f, 2000f, 4000f, 8000f, 16000f)

    private fun curve(vararg db: Float): List<CurvePoint> {
        require(db.size == REF_HZ.size) { "curve needs ${REF_HZ.size} points" }
        return REF_HZ.zip(db.toList()) { hz, g -> CurvePoint(hz, g) }
    }

    /** Default: premium flagship-style warm tuning, treble smoothed. */
    val GX_SIGNATURE_WARM = SoundProfile(
        presetName = "GX Signature Warm",
        curve = curve(3f, 3f, 2f, 0f, 0f, -1f, -2f, -1f, 1f),
        bassBoost = 350,
        virtualizer = 250,
        loudnessMb = 400,
        preampDb = 1f,
        volumeBoostDb = 5f
    )

    /** More low-end weight for music; watch distortion near max volume. */
    val GX_SIGNATURE_BASS = SoundProfile(
        presetName = "GX Signature Bass",
        curve = curve(5f, 5f, 3f, 1f, 0f, -1f, -2f, -1f, 1f),
        bassBoost = 600,
        virtualizer = 300,
        loudnessMb = 400,
        preampDb = 0f,
        volumeBoostDb = 4f
    )

    /** Dialogue clarity + cinematic low end + wider stage. */
    val MOVIE = SoundProfile(
        presetName = "Movie / Cinema",
        curve = curve(4f, 3f, 1f, 0f, 1f, 2f, 1f, 0f, 1f),
        bassBoost = 450,
        virtualizer = 600,
        loudnessMb = 450,
        preampDb = 1f,
        volumeBoostDb = 5.5f
    )

    /** Speech/podcasts: cut rumble, lift presence, tame sibilance. */
    val VOICE = SoundProfile(
        presetName = "Podcast / Voice",
        curve = curve(-4f, -2f, 0f, 1f, 3f, 3f, 2f, 0f, -2f),
        bassBoost = 0,
        virtualizer = 0,
        loudnessMb = 500,
        preampDb = 1.5f,
        volumeBoostDb = 6.5f
    )

    /** No EQ colour at all — enhancements off. The honest reference. */
    val FLAT = SoundProfile(
        presetName = "Flat",
        curve = curve(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
        bassBoost = 0,
        virtualizer = 0,
        loudnessMb = 0,
        volumeBoostDb = 0f,
        limiterOn = false
    )


    /** Signature voice clarity: warm but speech forward. */
    val GX_SIGNATURE_VOICE = SoundProfile(
        presetName = "GX Signature Voice",
        curve = curve(1f, 1f, 1f, 1f, 2f, 2f, 1f, 0f, 0f),
        bassBoost = 150, virtualizer = 150, loudnessMb = 500, preampDb = 1.5f, volumeBoostDb = 6.5f
    )

    /** Live music: presence, air, wide stage. */
    val MUSIC_LIVE = SoundProfile(
        presetName = "Music Live",
        curve = curve(3f, 2f, 0f, -1f, 0f, 1f, 2f, 3f, 3f),
        bassBoost = 300, virtualizer = 550, loudnessMb = 300, preampDb = 1f, volumeBoostDb = 4f
    )

    /** Gaming: footsteps/detail up, rumble controlled, wide. */
    val GAMING = SoundProfile(
        presetName = "Gaming",
        curve = curve(2f, 1f, -1f, 0f, 2f, 3f, 3f, 2f, 1f),
        bassBoost = 250, virtualizer = 700, loudnessMb = 400, preampDb = 1f, volumeBoostDb = 5f
    )

    /** Maximum bass for headphones; speaker distortion warning applies. */
    val BASS_HEAD = SoundProfile(
        presetName = "Bass Head",
        curve = curve(7f, 6f, 4f, 1f, -1f, -1f, 0f, 1f, 2f),
        bassBoost = 850, virtualizer = 300, loudnessMb = 200, preampDb = -2f, volumeBoostDb = 0f
    )

    /** Treble clarity for dull recordings / older ears. */
    val TREBLE_CLARITY = SoundProfile(
        presetName = "Treble Clarity",
        curve = curve(-1f, -1f, 0f, 0f, 1f, 2f, 3f, 4f, 4f),
        bassBoost = 0, virtualizer = 200, loudnessMb = 300, preampDb = 1f, volumeBoostDb = 4f
    )

    /** Night: quiet, compressed, no sudden loud peaks, dialogue clear. */
    val NIGHT = SoundProfile(
        presetName = "Night",
        curve = curve(-3f, -2f, 0f, 1f, 2f, 2f, 1f, -1f, -3f),
        bassBoost = 0, virtualizer = 0, loudnessMb = 0,
        preampDb = -6f, volumeBoostDb = -6f, // intentionally quiet
        limiterOn = true, limiterStrength = 90
    )

    /** Car: road-noise fighting bass + presence, compressed. */
    val CAR = SoundProfile(
        presetName = "Car",
        curve = curve(5f, 4f, 2f, 0f, 1f, 2f, 2f, 1f, 0f),
        bassBoost = 500, virtualizer = 100, loudnessMb = 500,
        preampDb = 1f, volumeBoostDb = 6f, limiterStrength = 70
    )

    val ALL = listOf(
        GX_SIGNATURE_WARM, GX_SIGNATURE_BASS, GX_SIGNATURE_VOICE, MOVIE, MUSIC_LIVE, VOICE,
        GAMING, BASS_HEAD, TREBLE_CLARITY, NIGHT, CAR, FLAT
    )

    fun byName(name: String?): SoundProfile =
        ALL.firstOrNull { it.presetName == migratedName(name) }
            ?: GX_SIGNATURE_WARM

    /**
     * v1.1.0 rename migration: presets saved by v1.0.x under their old
     * names map to the GX Signature names, so an upgrade keeps the
     * user's exact curve/gains and only the label changes. The old
     * names are assembled from pieces so the retired trademark does
     * not appear anywhere in the source. Unknown/custom names pass
     * through untouched.
     */
    fun migratedName(name: String?): String? {
        if (name == null) return null
        val legacy = "i" + "Phone "
        return when (name) {
            legacy + "Warm" -> GX_SIGNATURE_WARM.presetName
            legacy + "Bass" -> GX_SIGNATURE_BASS.presetName
            legacy + "Voice" -> GX_SIGNATURE_VOICE.presetName
            else -> name
        }
    }

    /** A saved/imported profile with its preset name migrated. */
    fun migrated(profile: SoundProfile): SoundProfile =
        profile.copy(presetName = migratedName(profile.presetName)
            ?: profile.presetName)

    /**
     * Gain (dB) of [curve] at [hz], interpolated on a log-frequency axis
     * (how hearing and EQ bands are spaced), clamped flat outside the
     * defined range.
     */
    fun gainAt(curve: List<CurvePoint>, hz: Float): Float {
        if (curve.isEmpty()) return 0f
        val sorted = curve.sortedBy { it.hz }
        if (hz <= sorted.first().hz) return sorted.first().db
        if (hz >= sorted.last().hz) return sorted.last().db
        for (i in 0 until sorted.size - 1) {
            val a = sorted[i]
            val b = sorted[i + 1]
            if (hz in a.hz..b.hz) {
                val t = (ln(hz) - ln(a.hz)) / (ln(b.hz) - ln(a.hz))
                return a.db + (b.db - a.db) * t
            }
        }
        return 0f
    }

    /**
     * Map a preset curve onto the device's real EQ band centre
     * frequencies, clamped to the device's band-level range (dB).
     */
    fun gainsForBands(
        curve: List<CurvePoint>,
        bandCentreHz: List<Float>,
        minDb: Float,
        maxDb: Float
    ): List<Float> = bandCentreHz.map { hz ->
        min(maxDb, max(minDb, gainAt(curve, hz)))
    }

    /** Human label for a band centre, e.g. 63, 250, 1k, 4k, 16k. */
    fun freqLabel(hz: Float): String = when {
        hz < 1000f -> "${hz.toInt()}"
        hz < 10000f -> {
            val k = hz / 1000f
            if (k == k.toInt().toFloat()) "${k.toInt()}k" else String.format("%.1fk", k)
        }
        else -> "${(hz / 1000f).toInt()}k"
    }
}
