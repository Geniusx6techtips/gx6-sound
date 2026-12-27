// GX6 Sound — pure-JVM tests for preset curves/interpolation.
// Copyright (c) 2026 GeniusX6 (Adhip Pandey) — MIT licence.
package com.geniusx6.gx6sound

import com.geniusx6.gx6sound.audio.GainStaging
import com.geniusx6.gx6sound.audio.OutputType
import com.geniusx6.gx6sound.audio.PresetShare
import com.geniusx6.gx6sound.audio.Presets
import com.geniusx6.gx6sound.audio.Recommend
import com.geniusx6.gx6sound.audio.ScanSummary
import kotlin.math.abs

private var checks = 0
private var failures = 0

private fun expect(name: String, cond: Boolean) {
    checks++
    if (!cond) { failures++; println("FAIL: $name") }
}

private fun near(name: String, actual: Float, expected: Float, tol: Float = 0.01f) {
    expect("$name (got $actual, want $expected)", abs(actual - expected) <= tol)
}

fun main() {
    // iPhone Warm is the exact curve promised in the UI/README.
    val warm = Presets.IPHONE_WARM.curve
    near("warm 63Hz", Presets.gainAt(warm, 63f), 3f)
    near("warm 125Hz", Presets.gainAt(warm, 125f), 3f)
    near("warm 250Hz", Presets.gainAt(warm, 250f), 2f)
    near("warm 500Hz", Presets.gainAt(warm, 500f), 0f)
    near("warm 1kHz", Presets.gainAt(warm, 1000f), 0f)
    near("warm 2kHz", Presets.gainAt(warm, 2000f), -1f)
    near("warm 4kHz", Presets.gainAt(warm, 4000f), -2f)
    near("warm 8kHz", Presets.gainAt(warm, 8000f), -1f)
    near("warm 16kHz", Presets.gainAt(warm, 16000f), 1f)

    // Log interpolation: halfway (log) between 250 (+2) and 500 (0) is +1.
    near("interp 353Hz", Presets.gainAt(warm, 353.55f), 1f, 0.05f)
    // Outside range clamps flat.
    near("clamp low", Presets.gainAt(warm, 20f), 3f)
    near("clamp high", Presets.gainAt(warm, 20000f), 1f)

    // Mapping onto a typical 5-band Samsung layout, clamped to range.
    val fiveBand = listOf(60f, 230f, 910f, 3600f, 14000f)
    val gains = Presets.gainsForBands(warm, fiveBand, -12f, 12f)
    expect("5 gains", gains.size == 5)
    near("60Hz band warm", gains[0], 3f, 0.1f)
    expect("910Hz near flat", abs(gains[2]) < 0.5f)
    expect("3.6kHz dipped", gains[3] < -1f)

    // Clamping to a narrow device range.
    val clamped = Presets.gainsForBands(Presets.IPHONE_BASS.curve, fiveBand, -2f, 2f)
    expect("clamped max", clamped.all { it <= 2f })
    expect("clamped min", clamped.all { it >= -2f })

    // Flat is truly flat; Voice cuts bass and lifts presence.
    expect("flat zero", Presets.FLAT.curve.all { it.db == 0f })
    expect("voice bass cut", Presets.gainAt(Presets.VOICE.curve, 63f) < 0f)
    expect("voice presence lift", Presets.gainAt(Presets.VOICE.curve, 2000f) > 0f)

    // Every preset is complete and strengths are in hardware range.
    Presets.ALL.forEach { p ->
        expect("${p.presetName} 9 points", p.curve.size == 9)
        expect("${p.presetName} bass range", p.bassBoost in 0..1000)
        expect("${p.presetName} virt range", p.virtualizer in 0..1000)
        expect("${p.presetName} loud range", p.loudnessMb in 0..600)
    }
    expect("byName fallback", Presets.byName("nope") == Presets.IPHONE_WARM)
    expect("byName movie", Presets.byName("Movie / Cinema") == Presets.MOVIE)

    // Frequency labels.
    expect("label 63", Presets.freqLabel(63f) == "63")
    expect("label 1k", Presets.freqLabel(1000f) == "1k")
    expect("label 16k", Presets.freqLabel(16000f) == "16k")

    // 12 built-in presets, all free.
    expect("12 presets", Presets.ALL.size == 12)
    expect("night compressed", Presets.NIGHT.limiterStrength >= 80)
    expect("bass head preamp headroom", Presets.BASS_HEAD.preampDb < 0f)

    // Recommendations from scan.
    val s26 = Recommend.forScan(ScanSummary(
        "samsung", "SM-S948B", OutputType.SPEAKER, 2, 9, true))
    expect("flagship stereo warm", s26.headline.contains("iPhone Warm"))
    expect("flagship reason plain", s26.reason.contains("stereo"))
    val mono = Recommend.forScan(ScanSummary(
        "unknown", "X1", OutputType.SPEAKER, 1, 5, false))
    expect("mono gentle bass", mono.profile.bassBoost <= 200)
    val bt = Recommend.forScan(ScanSummary(
        "samsung", "SM-S948B", OutputType.BLUETOOTH, 2, 9, true))
    expect("bluetooth fuller", bt.profile.bassBoost >= 500)
    expect("bluetooth wider", bt.profile.virtualizer >= 400)

    // Export/import round-trip.
    val exported = PresetShare.export(Presets.IPHONE_WARM)
    val imported = PresetShare.import(exported)
    expect("import ok", imported != null)
    near("import curve 63Hz",
        Presets.gainAt(imported!!.curve, 63f), 3f, 0.05f)
    expect("import bass", imported.bassBoost == Presets.IPHONE_WARM.bassBoost)
    expect("import junk rejected", PresetShare.import("hello") == null)

    // ---- v1.0.1 gain staging: never quieter than bypass ----
    // Default strength 50 is gentle glue, not the v1.0.0 crush
    // (threshold -21 dB, ratio 2.5, makeup +1; limiter -5 dB).
    val mbc50 = GainStaging.mbc(50)
    near("mbc50 threshold", mbc50.thresholdDb, -11.5f)
    near("mbc50 ratio", mbc50.ratio, 1.7f)
    near("mbc50 makeup", mbc50.makeupDb, 1.25f)
    val lim50 = GainStaging.limiter(50)
    near("lim50 threshold", lim50.thresholdDb, -1.5f)
    near("lim50 ratio", lim50.ratio, 12f)
    near("lim50 post gain", lim50.postGainDb, 0.5f)
    expect("mbc gentler than v1.0.0", mbc50.thresholdDb > -21f && mbc50.ratio < 2.5f)
    expect("limiter peak-catcher", lim50.thresholdDb > -5f)
    // Every non-Night/Flat preset stages at or above bypass level.
    Presets.ALL.filter { it.presetName != "Night" }.forEach { p ->
        expect("${p.presetName} not quieter than bypass",
            GainStaging.nominalBoostDb(p) >= 0f)
    }
    expect("warm clearly healthy boost",
        GainStaging.nominalBoostDb(Presets.IPHONE_WARM) >= 4f)
    near("warm boost +5dB", Presets.IPHONE_WARM.volumeBoostDb, 5f)
    expect("warm loudness 400", Presets.IPHONE_WARM.loudnessMb == 400)
    near("warm preamp +1", Presets.IPHONE_WARM.preampDb, 1f)
    // Preset boost field always matches preamp + loudness (synced).
    Presets.ALL.forEach { p ->
        near("${p.presetName} boost synced",
            GainStaging.boostOf(p), p.volumeBoostDb, 0.01f)
    }

    // ---- Volume Boost control: user decides 0..+12 dB ----
    val (pre5, loud5) = GainStaging.boostToGain(5f)
    near("boost +5 preamp", pre5, 1f); expect("boost +5 loud 400", loud5 == 400)
    val (pre12, loud12) = GainStaging.boostToGain(12f)
    near("boost +12 preamp", pre12, 6f); expect("boost +12 loud 600", loud12 == 600)
    val (pre0, loud0) = GainStaging.boostToGain(0f)
    near("boost 0 preamp", pre0, 0f); expect("boost 0 loud 0", loud0 == 0)
    expect("boost clamped high",
        GainStaging.boostToGain(99f) == GainStaging.boostToGain(12f))
    expect("boost label normal", GainStaging.boostLabel(0f) == "Normal")
    expect("boost label loud", GainStaging.boostLabel(5f) == "Loud")
    expect("boost label max", GainStaging.boostLabel(12f) == "Max")
    // Boost mapping is monotonic: more boost, more gain.
    var lastTotal = -1f
    for (b in 0..12) {
        val (pre, loud) = GainStaging.boostToGain(b.toFloat())
        val total = pre + loud / 100f
        expect("boost monotonic $b", total > lastTotal)
        near("boost total = chosen $b", total, b.toFloat(), 0.05f)
        lastTotal = total
    }

    // ---- Speaker protection scales with volume AND boost ----
    fun prot(vol: Float, boost: Float, speaker: Boolean = true) =
        GainStaging.protection(speaker, vol, boost, 50)
    // Low volume + default boost: full bass, full boost allowed.
    val calm = prot(0.4f, 5f)
    near("calm bass full", calm.bassScale, 1f, 0.05f)
    expect("calm cap allows boost", calm.gainCapDb >= 11f)
    expect("calm label light", calm.levelLabel == "Light")
    // Max volume + max boost on speaker: strong protection.
    val maxed = prot(1f, 12f)
    expect("maxed label strong", maxed.levelLabel == "Strong")
    near("maxed bass eased", maxed.bassScale, 0.35f, 0.01f)
    near("maxed low eq eased", maxed.lowEqScale, 0.45f, 0.01f)
    near("maxed gain cap +6", maxed.gainCapDb, 6f, 0.01f)
    expect("maxed limiter tightened",
        maxed.limiterThresholdDb < lim50.thresholdDb)
    expect("maxed limiter ratio up", maxed.limiterRatio > lim50.ratio)
    // Monotonic in phone volume (fixed boost).
    var lastRisk = -1f
    for (v in 0..10) {
        val r = prot(v / 10f, 8f).strength
        expect("protection monotonic volume $v", r >= lastRisk)
        lastRisk = r
    }
    // Monotonic in chosen boost (fixed volume).
    lastRisk = -1f
    for (b in 0..12) {
        val r = prot(0.9f, b.toFloat()).strength
        expect("protection monotonic boost $b", r >= lastRisk)
        lastRisk = r
    }
    // Smooth: small volume steps make small protection steps (no pumping).
    var prev = prot(0.5f, 8f).bassScale
    for (v in 51..100) {
        val cur = prot(v / 100f, 8f).bassScale
        expect("protection smooth $v", abs(cur - prev) < 0.02f)
        prev = cur
    }
    // Headphones: gentler curve, boost mostly the user's.
    val phones = prot(1f, 12f, speaker = false)
    expect("headphones gentler", phones.strength < maxed.strength)
    expect("headphones bass kept", phones.bassScale > maxed.bassScale)
    expect("headphones cap higher", phones.gainCapDb > maxed.gainCapDb)
    // Gain cap actually caps effective gain; under cap passes through.
    val hotProfile = Presets.IPHONE_WARM.copy(
        volumeBoostDb = 12f, preampDb = 6f, loudnessMb = 600)
    val (capPre, capLoud) = GainStaging.effectiveGain(hotProfile, maxed)
    near("effective gain capped", capPre + capLoud / 100f, 6f, 0.05f)
    val (calmPre, calmLoud) = GainStaging.effectiveGain(
        Presets.IPHONE_WARM, calm)
    near("under cap preamp untouched", calmPre, 1f)
    expect("under cap loud untouched", calmLoud == 400)

    // ---- Migration: v1.0.0 saved profile gets new staging ----
    val oldSaved = Presets.IPHONE_WARM.copy(
        curve = Presets.gainsForBands(
            Presets.IPHONE_WARM.curve, Presets.REF_HZ, -12f, 12f)
            .let { gains ->
                Presets.REF_HZ.zip(gains) { hz, db ->
                    com.geniusx6.gx6sound.audio.CurvePoint(hz, db + 1f)
                }
            },
        bassBoost = 777, virtualizer = 111, balance = 20,
        loudnessMb = 200, preampDb = 0f, volumeBoostDb = 2f,
        limiterOn = true, limiterStrength = 50)
    val migrated = GainStaging.migrate(oldSaved)
    expect("migration loudness reset", migrated.loudnessMb == 400)
    near("migration preamp reset", migrated.preampDb, 1f)
    near("migration boost reset", migrated.volumeBoostDb, 5f)
    expect("migration keeps bass", migrated.bassBoost == 777)
    expect("migration keeps width", migrated.virtualizer == 111)
    expect("migration keeps balance", migrated.balance == 20)
    expect("migration keeps curve", migrated.curve == oldSaved.curve)
    expect("migration keeps name", migrated.presetName == "iPhone Warm")
    // Custom/Recommended names take Warm gain defaults, curve kept.
    val migratedCustom = GainStaging.migrate(
        oldSaved.copy(presetName = "My Tune"))
    near("migration custom boost warm default",
        migratedCustom.volumeBoostDb, 5f)
    expect("migration custom keeps curve",
        migratedCustom.curve == oldSaved.curve)

    println("PresetsTest: $checks checks, $failures failures")
    if (failures > 0) kotlin.system.exitProcess(1)
}
