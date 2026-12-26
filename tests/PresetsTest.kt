// GX6 Sound — pure-JVM tests for preset curves/interpolation.
// Copyright (c) 2026 GeniusX6 (Adhip Pandey) — MIT licence.
package com.geniusx6.gx6sound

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

    println("PresetsTest: $checks checks, $failures failures")
    if (failures > 0) kotlin.system.exitProcess(1)
}
