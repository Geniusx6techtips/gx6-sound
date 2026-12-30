// Tune GX6 — pure-JVM tests for preset curves/interpolation.
// Copyright (c) 2026 GeniusX6 (Adhip Pandey) — MIT licence.
package com.geniusx6.gx6sound

import com.geniusx6.gx6sound.audio.Appearance
import com.geniusx6.gx6sound.audio.Backup
import com.geniusx6.gx6sound.audio.BackupData
import com.geniusx6.gx6sound.audio.GainStaging
import com.geniusx6.gx6sound.audio.GxTab
import com.geniusx6.gx6sound.audio.PrivacyInfo
import com.geniusx6.gx6sound.audio.SafetyRules
import com.geniusx6.gx6sound.audio.TabState
import com.geniusx6.gx6sound.audio.TipsLogic
import com.geniusx6.gx6sound.audio.OutputType
import com.geniusx6.gx6sound.audio.PresetShare
import com.geniusx6.gx6sound.audio.Presets
import com.geniusx6.gx6sound.audio.Recommend
import com.geniusx6.gx6sound.audio.ScanSummary
import com.geniusx6.gx6sound.update.ChangelogInfo
import com.geniusx6.gx6sound.update.ReleaseAsset
import com.geniusx6.gx6sound.update.UpdateLogic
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
    // GX Signature Warm is the exact curve promised in the UI/README.
    val warm = Presets.GX_SIGNATURE_WARM.curve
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
    val clamped = Presets.gainsForBands(Presets.GX_SIGNATURE_BASS.curve, fiveBand, -2f, 2f)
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
    expect("byName fallback", Presets.byName("nope") == Presets.GX_SIGNATURE_WARM)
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
    expect("flagship stereo warm", s26.headline.contains("GX Signature Warm"))
    expect("flagship reason plain", s26.reason.contains("stereo"))
    val mono = Recommend.forScan(ScanSummary(
        "unknown", "X1", OutputType.SPEAKER, 1, 5, false))
    expect("mono gentle bass", mono.profile.bassBoost <= 200)
    val bt = Recommend.forScan(ScanSummary(
        "samsung", "SM-S948B", OutputType.BLUETOOTH, 2, 9, true))
    expect("bluetooth fuller", bt.profile.bassBoost >= 500)
    expect("bluetooth wider", bt.profile.virtualizer >= 400)

    // Export/import round-trip.
    val exported = PresetShare.export(Presets.GX_SIGNATURE_WARM)
    val imported = PresetShare.import(exported)
    expect("import ok", imported != null)
    near("import curve 63Hz",
        Presets.gainAt(imported!!.curve, 63f), 3f, 0.05f)
    expect("import bass", imported.bassBoost == Presets.GX_SIGNATURE_WARM.bassBoost)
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
        GainStaging.nominalBoostDb(Presets.GX_SIGNATURE_WARM) >= 4f)
    near("warm boost +5dB", Presets.GX_SIGNATURE_WARM.volumeBoostDb, 5f)
    expect("warm loudness 400", Presets.GX_SIGNATURE_WARM.loudnessMb == 400)
    near("warm preamp +1", Presets.GX_SIGNATURE_WARM.preampDb, 1f)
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
    val hotProfile = Presets.GX_SIGNATURE_WARM.copy(
        volumeBoostDb = 12f, preampDb = 6f, loudnessMb = 600)
    val (capPre, capLoud) = GainStaging.effectiveGain(hotProfile, maxed)
    near("effective gain capped", capPre + capLoud / 100f, 6f, 0.05f)
    val (calmPre, calmLoud) = GainStaging.effectiveGain(
        Presets.GX_SIGNATURE_WARM, calm)
    near("under cap preamp untouched", calmPre, 1f)
    expect("under cap loud untouched", calmLoud == 400)

    // ---- Migration: v1.0.0 saved profile gets new staging ----
    val oldSaved = Presets.GX_SIGNATURE_WARM.copy(
        curve = Presets.gainsForBands(
            Presets.GX_SIGNATURE_WARM.curve, Presets.REF_HZ, -12f, 12f)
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
    expect("migration keeps name", migrated.presetName == "GX Signature Warm")
    // Custom/Recommended names take Warm gain defaults, curve kept.
    val migratedCustom = GainStaging.migrate(
        oldSaved.copy(presetName = "My Tune"))
    near("migration custom boost warm default",
        migratedCustom.volumeBoostDb, 5f)
    expect("migration custom keeps curve",
        migratedCustom.curve == oldSaved.curve)

    // ---- v1.1.0 rename migration (old names assembled from pieces) ----
    val legacy = "i" + "Phone "
    expect("legacy warm renamed",
        Presets.migratedName(legacy + "Warm") == "GX Signature Warm")
    expect("legacy bass renamed",
        Presets.migratedName(legacy + "Bass") == "GX Signature Bass")
    expect("legacy voice renamed",
        Presets.migratedName(legacy + "Voice") == "GX Signature Voice")
    expect("custom name untouched",
        Presets.migratedName("My Tune") == "My Tune")
    expect("null name untouched", Presets.migratedName(null) == null)
    expect("byName legacy resolves",
        Presets.byName(legacy + "Bass") == Presets.GX_SIGNATURE_BASS)
    // Renamed presets keep the exact v1.0.x curves/gains.
    near("signature bass 63Hz",
        Presets.gainAt(Presets.GX_SIGNATURE_BASS.curve, 63f), 5f)
    expect("signature bass boost", Presets.GX_SIGNATURE_BASS.bassBoost == 600)
    near("signature voice 2kHz",
        Presets.gainAt(Presets.GX_SIGNATURE_VOICE.curve, 2000f), 2f)
    near("signature voice boost",
        Presets.GX_SIGNATURE_VOICE.volumeBoostDb, 6.5f)
    // A saved legacy profile migrates name only, settings survive.
    val legacySaved = Presets.GX_SIGNATURE_WARM.copy(
        presetName = legacy + "Warm", bassBoost = 777, balance = 20)
    val renamed = Presets.migrated(legacySaved)
    expect("renamed profile name", renamed.presetName == "GX Signature Warm")
    expect("renamed keeps bass", renamed.bassBoost == 777)
    expect("renamed keeps balance", renamed.balance == 20)
    expect("renamed keeps curve", renamed.curve == legacySaved.curve)
    // A preset shared from v1.0.x imports under the new name.
    val legacyShared = PresetShare.export(legacySaved)
    expect("legacy share imports renamed",
        PresetShare.import(legacyShared)?.presetName == "GX Signature Warm")
    // No built-in preset carries the retired name.
    expect("no legacy preset names",
        Presets.ALL.none { it.presetName.startsWith(legacy.trim()) })

    // ---- v1.1.0 backup/restore round-trip + validation ----
    val backupData = BackupData(
        masterOn = true, startOnBoot = false,
        maxBoostCapDb = 6.5f, gamingVirtualizerOff = true,
        profiles = mapOf(
            "speaker" to Presets.GX_SIGNATURE_WARM.copy(bassBoost = 401),
            "bluetooth" to Presets.GX_SIGNATURE_BASS,
            "device:bluetooth-42" to Presets.MOVIE.copy(balance = -15)
        ),
        customPresets = listOf(
            Presets.GAMING.copy(presetName = "My Game"),
            Presets.NIGHT.copy(presetName = "Sleep")
        )
    )
    val backupText = Backup.export(backupData)
    val restored = Backup.import(backupText)
    expect("backup imports", restored != null)
    expect("backup master", restored!!.masterOn)
    expect("backup boot", !restored.startOnBoot)
    near("backup cap", restored.maxBoostCapDb, 6.5f)
    expect("backup gaming option", restored.gamingVirtualizerOff)
    expect("backup profile count", restored.profiles.size == 3)
    expect("backup speaker bass kept",
        restored.profiles["speaker"]?.bassBoost == 401)
    expect("backup device profile kept",
        restored.profiles["device:bluetooth-42"]?.balance == -15)
    expect("backup custom count", restored.customPresets.size == 2)
    expect("backup custom names",
        restored.customPresets.map { it.presetName } ==
            listOf("My Game", "Sleep"))
    // Export is deterministic: re-exporting the restore is identical.
    expect("backup round-trip identical",
        Backup.export(restored) == backupText)
    // Tampered / truncated / junk backups restore nothing.
    expect("backup junk rejected", Backup.import("hello") == null)
    expect("backup truncated rejected",
        Backup.import(backupText.lines().dropLast(1)
            .joinToString("\n")) == null)
    expect("backup bad count rejected",
        Backup.import(backupText.replace("end|3|2", "end|3|9")) == null)
    expect("backup unknown line rejected",
        Backup.import(backupText.replace("end|", "evil|1\nend|")) == null)
    expect("backup bad cap rejected",
        Backup.import(backupText.replace("cap=6.5", "cap=99")) == null)
    // Legacy names inside an old backup migrate on restore.
    val legacyBackup = backupText.replace(
        "GX Signature Warm", legacy + "Warm")
    expect("backup legacy name migrated",
        Backup.import(legacyBackup)?.profiles?.get("speaker")
            ?.presetName == "GX Signature Warm")

    // ---- v1.2.0 privacy: minimal set + updater-only internet ----
    expect("permission count", PrivacyInfo.PERMISSIONS.size == 7)
    expect("internet permission for updater only",
        PrivacyInfo.PERMISSIONS.count { it.endsWith(".INTERNET") } == 1)
    expect("install-packages permission for updater",
        PrivacyInfo.PERMISSIONS.any {
            it.endsWith(".REQUEST_INSTALL_PACKAGES")
        })
    expect("no contacts permission",
        PrivacyInfo.PERMISSIONS.none { it.contains("CONTACTS") })
    expect("no sms permission",
        PrivacyInfo.PERMISSIONS.none { it.contains("SMS") })
    expect("no location permission",
        PrivacyInfo.PERMISSIONS.none { it.contains("LOCATION") })
    expect("no bluetooth permission",
        PrivacyInfo.PERMISSIONS.none { it.contains("BLUETOOTH") })
    expect("no vibrate permission",
        PrivacyInfo.PERMISSIONS.none { it.contains("VIBRATE") })
    expect("scan reads only tuning facts",
        PrivacyInfo.SCAN_READS.size == 4)
    expect("privacy card says internet only for updates",
        PrivacyInfo.CARD_TEXT.contains(
            "Internet is used only to check GitHub for Tune GX6 updates"))
    expect("privacy card says no tracking or analytics",
        PrivacyInfo.CARD_TEXT.contains("no tracking or analytics"))
    expect("privacy card says audio never scanned",
        PrivacyInfo.CARD_TEXT.contains("your audio is never scanned"))
    expect("privacy card says no ads",
        PrivacyInfo.CARD_TEXT.contains("no ads"))

    // ---- v1.1.0 tabs: order, selection, state preserved ----
    expect("five tabs", GxTab.values().size == 5)
    expect("tab order", GxTab.values().map { it.label } ==
        listOf("Home", "Presets", "Equaliser", "Scan", "Settings"))
    var tabs = TabState()
    expect("starts on home", tabs.selected == GxTab.HOME)
    tabs = tabs.select(GxTab.EQUALISER)
    expect("equaliser visible", tabs.isVisible(GxTab.EQUALISER))
    expect("home hidden", !tabs.isVisible(GxTab.HOME))
    tabs = tabs.select(GxTab.SETTINGS).select(GxTab.EQUALISER)
    expect("returning to tab keeps selection",
        tabs.selected == GxTab.EQUALISER)
    expect("tab key round-trip",
        GxTab.fromKey(GxTab.SCAN.key) == GxTab.SCAN)
    expect("unknown tab key falls back home",
        GxTab.fromKey("nope") == GxTab.HOME)
    expect("null tab key falls back home", GxTab.fromKey(null) == GxTab.HOME)

    // ---- v1.1.0 hearing safety + gaming low-latency ----
    expect("hearing warning at +8", SafetyRules.hearingWarning(8f))
    expect("hearing warning at max", SafetyRules.hearingWarning(12f))
    expect("no hearing warning at default",
        !SafetyRules.hearingWarning(5f))
    near("cap enforces", SafetyRules.cappedBoost(12f, 6f), 6f)
    near("cap passes under", SafetyRules.cappedBoost(5f, 6f), 5f)
    near("no cap at 12", SafetyRules.cappedBoost(12f, 12f), 12f)
    near("cap clamped to range", SafetyRules.cappedBoost(12f, 99f), 12f)
    near("boost floor kept", SafetyRules.cappedBoost(-3f, 6f), 0f)
    expect("gaming width forced off",
        SafetyRules.effectiveVirtualizer(Presets.GAMING, true) == 0)
    expect("gaming width kept when option off",
        SafetyRules.effectiveVirtualizer(Presets.GAMING, false) ==
            Presets.GAMING.virtualizer)
    expect("other presets keep width",
        SafetyRules.effectiveVirtualizer(Presets.MOVIE, true) ==
            Presets.MOVIE.virtualizer)


    // ---- v1.2.0 updater: version compare ----
    expect("1.2.0 newer than 1.1.0", UpdateLogic.isNewer("1.2.0", "1.1.0"))
    expect("v-prefix newer", UpdateLogic.isNewer("v1.2.0", "1.1.0"))
    expect("same version not newer", !UpdateLogic.isNewer("1.2.0", "1.2.0"))
    expect("older not newer", !UpdateLogic.isNewer("1.1.0", "1.2.0"))
    expect("1.10 newer than 1.9", UpdateLogic.isNewer("1.10.0", "1.9.0"))
    expect("patch newer", UpdateLogic.isNewer("1.2.1", "1.2.0"))
    expect("1.2 equals 1.2.0", !UpdateLogic.isNewer("1.2", "1.2.0"))
    expect("junk version not newer", !UpdateLogic.isNewer("banana", "1.2.0"))
    expect("clean version", UpdateLogic.cleanVersion("v1.2.0") == "1.2.0")

    // ---- v1.2.0 updater: only the exact GX6-Sound asset (name unchanged by the Tune GX6 rename) ----
    val good = ReleaseAsset(
        "GX6-Sound-v1.2.0.apk",
        "https://github.com/Geniusx6techtips/gx6-sound/releases/" +
            "download/v1.2.0/GX6-Sound-v1.2.0.apk", 1234567)
    val sums = ReleaseAsset("SHA256SUMS.txt",
        "https://example.com/SHA256SUMS.txt", 100)
    val otherApp = ReleaseAsset("GX6-Find-v1.3.apk",
        "https://example.com/GX6-Find-v1.3.apk", 999999)
    val stale = ReleaseAsset("GX6-Sound-v1.1.0.apk",
        "https://example.com/GX6-Sound-v1.1.0.apk", 999999)
    val insecure = ReleaseAsset("GX6-Sound-v1.2.0.apk",
        "http://example.com/GX6-Sound-v1.2.0.apk", 999999)
    expect("exact asset picked",
        UpdateLogic.selectApkAsset(
            listOf(sums, otherApp, stale, good), "1.2.0") == good)
    expect("other app apk never picked",
        UpdateLogic.selectApkAsset(listOf(sums, otherApp), "1.2.0") == null)
    expect("stale-version asset rejected for new release",
        UpdateLogic.selectApkAsset(listOf(stale), "1.2.0") == null)
    expect("http asset rejected",
        UpdateLogic.selectApkAsset(listOf(insecure), "1.2.0") == null)
    expect("no assets, no apk",
        UpdateLogic.selectApkAsset(emptyList(), "1.2.0") == null)

    // ---- v1.2.0 updater: GitHub latest-release parsing ----
    val releaseJson = """
        {"tag_name":"v1.2.0","name":"GX6 Sound 1.2.0",
         "body":"## What's new\n- **In-app updates** are here.\n- Fixes.",
         "assets":[
           {"name":"SHA256SUMS.txt","size":100,
            "browser_download_url":"https://example.com/SHA256SUMS.txt"},
           {"name":"GX6-Sound-v1.2.0.apk","size":1234567,
            "browser_download_url":"https://example.com/GX6-Sound-v1.2.0.apk"}
         ]}
    """.trimIndent()
    val parsed = UpdateLogic.parseRelease(releaseJson)
    expect("release parsed", parsed != null)
    expect("release version", parsed?.version == "1.2.0")
    expect("release apk is exact asset",
        parsed?.apk?.name == "GX6-Sound-v1.2.0.apk")
    expect("release apk size", parsed?.apk?.sizeBytes == 1234567L)
    expect("malformed json rejected",
        UpdateLogic.parseRelease("{not json") == null)
    expect("missing tag rejected",
        UpdateLogic.parseRelease("{\"name\":\"x\"}") == null)
    expect("non-version tag rejected",
        UpdateLogic.parseRelease("{\"tag_name\":\"latest\"}") == null)
    val noApk = UpdateLogic.parseRelease(
        "{\"tag_name\":\"v1.3.0\",\"assets\":[]}")
    expect("release without apk parses, apk null",
        noApk != null && noApk.apk == null)

    // ---- v1.2.0 updater: notes summary + in-app changelog ----
    val summary = UpdateLogic.notesSummary(
        parsed?.notes ?: "")
    expect("summary strips markdown", !summary.contains("**") &&
        !summary.contains("##"))
    expect("summary keeps bullet text",
        summary.contains("In-app updates"))
    expect("empty notes, empty summary",
        UpdateLogic.notesSummary("") == "")
    expect("changelog newest first",
        ChangelogInfo.ENTRIES.first().first == "v1.3.1")
    expect("changelog v1.3.0 polish",
        ChangelogInfo.text().contains("light and dark"))
    expect("changelog keeps v1.2.0 updater entry",
        ChangelogInfo.ENTRIES.any { it.first == "v1.2.0" })

    // ---- v1.3.0 tips: Got it forever, Show next time per-launch ----
    expect("tip shows first run", TipsLogic.shouldShow(false, false))
    expect("tip Got it hides forever", !TipsLogic.shouldShow(true, false))
    expect("tip Show next time hides this launch",
        !TipsLogic.shouldShow(false, true))
    expect("tip dismissed+hidden stays hidden",
        !TipsLogic.shouldShow(true, true))
    expect("tip buttons labelled",
        TipsLogic.GOT_IT == "Got it" &&
            TipsLogic.SHOW_NEXT_TIME == "Show next time")
    expect("tip bullets present", TipsLogic.BULLETS.size == 3)

    // ---- v1.3.0 appearance: system/light/dark ----
    expect("appearance system follows night",
        Appearance.SYSTEM.isDark(true) && !Appearance.SYSTEM.isDark(false))
    expect("appearance light pinned", !Appearance.LIGHT.isDark(true))
    expect("appearance dark pinned", Appearance.DARK.isDark(false))
    expect("appearance key round-trip",
        Appearance.fromKey("light") == Appearance.LIGHT &&
            Appearance.fromKey("dark") == Appearance.DARK &&
            Appearance.fromKey("system") == Appearance.SYSTEM)
    expect("appearance unknown falls back system",
        Appearance.fromKey("banana") == Appearance.SYSTEM &&
            Appearance.fromKey(null) == Appearance.SYSTEM)

    // ---- v1.3.0 updater still exact for the new version ----
    expect("1.3.0 newer than 1.2.0", UpdateLogic.isNewer("1.3.0", "1.2.0"))
    val v130 = ReleaseAsset("GX6-Sound-v1.3.0.apk",
        "https://example.com/GX6-Sound-v1.3.0.apk", 1234567)
    expect("v1.3.0 exact asset picked",
        UpdateLogic.selectApkAsset(listOf(good, v130), "1.3.0") == v130)
    expect("changelog mentions in-app updates",
        ChangelogInfo.text().contains("In-app updates"))
    expect("changelog keeps history",
        ChangelogInfo.ENTRIES.any { it.first == "v1.1.0" })

    println("PresetsTest: $checks checks, $failures failures")
    if (failures > 0) kotlin.system.exitProcess(1)
}
