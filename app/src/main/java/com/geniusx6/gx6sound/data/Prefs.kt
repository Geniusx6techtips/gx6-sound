// Tune GX6 — persisted settings, one profile per output type.
// Copyright (c) 2026 GeniusX6 (Adhip Pandey) — free, unlimited.
package com.geniusx6.gx6sound.data

import android.content.Context
import android.content.SharedPreferences
import com.geniusx6.gx6sound.audio.Appearance
import com.geniusx6.gx6sound.audio.Backup
import com.geniusx6.gx6sound.audio.BackupData
import com.geniusx6.gx6sound.audio.CurvePoint
import com.geniusx6.gx6sound.audio.GainStaging
import com.geniusx6.gx6sound.audio.OutputType
import com.geniusx6.gx6sound.audio.Presets
import com.geniusx6.gx6sound.audio.SoundProfile

class Prefs(context: Context) {
    private val sp: SharedPreferences =
        context.applicationContext.getSharedPreferences("gx6sound", Context.MODE_PRIVATE)

    init {
        migrateGainStagingIfNeeded()
        migratePresetNamesIfNeeded()
    }

    /**
     * One-time v1.1.0 upgrade: profiles/custom presets saved under the
     * old preset names are renamed to the GX Signature names in place.
     * Curves, gains and every other setting survive untouched.
     */
    private fun migratePresetNamesIfNeeded() {
        if (sp.getInt("preset_names_version", 1) >= 2) return
        OutputType.values().forEach { output ->
            if (sp.contains("${output.key}_preset")) {
                saveProfile(output, Presets.migrated(loadProfile(output)))
            }
        }
        deviceProfileKeys().forEach { key ->
            loadProfileForKey(key)?.let {
                saveProfileForKey(key, Presets.migrated(it))
            }
        }
        val customs = listCustomPresets()
        if (customs.isNotEmpty()) {
            sp.edit().putString(
                "custom_presets",
                customs.map { Presets.migrated(it) }
                    .joinToString("\n") { encodeProfile(it) }
            ).apply()
        }
        sp.edit().putInt("preset_names_version", 2).apply()
    }

    /**
     * One-time v1.0.1 upgrade: v1.0.0 profiles were staged far too
     * quiet (over-strong compression). Reset only the gain fields of
     * every saved per-output profile and custom preset to the new
     * defaults, keeping preset choice, EQ curve, bass/width, balance
     * and custom preset names/curves. Fresh installs just stamp the
     * version — their defaults are already the new staging.
     */
    private fun migrateGainStagingIfNeeded() {
        val version = sp.getInt("gain_staging_version", 1)
        if (version >= GainStaging.VERSION) return
        OutputType.values().forEach { output ->
            if (sp.contains("${output.key}_preset")) {
                saveProfile(output, GainStaging.migrate(loadProfile(output)))
            }
        }
        val customs = listCustomPresets()
        if (customs.isNotEmpty()) {
            sp.edit().putString(
                "custom_presets",
                customs.map { GainStaging.migrate(it) }
                    .joinToString("\n") { encodeProfile(it) }
            ).apply()
        }
        sp.edit().putInt("gain_staging_version", GainStaging.VERSION).apply()
    }

    /** Master switch: effects enabled (and service running) or bypassed. */
    var masterOn: Boolean
        get() = sp.getBoolean("master_on", true)
        set(v) = sp.edit().putBoolean("master_on", v).apply()

    /** Start the service again after reboot when the master switch is on. */
    var startOnBoot: Boolean
        get() = sp.getBoolean("start_on_boot", true)
        set(v) = sp.edit().putBoolean("start_on_boot", v).apply()

    var hasScanned: Boolean
        get() = sp.getBoolean("has_scanned", false)
        set(v) = sp.edit().putBoolean("has_scanned", v).apply()

    /** Hearing-safety max Volume Boost cap, dB. +12 = no cap. */
    var maxBoostCapDb: Float
        get() = sp.getFloat("max_boost_cap_db", 12f).coerceIn(0f, 12f)
        set(v) = sp.edit().putFloat("max_boost_cap_db", v.coerceIn(0f, 12f)).apply()

    /** Gaming low-latency: force width/virtualizer off on Gaming. */
    var gamingVirtualizerOff: Boolean
        get() = sp.getBoolean("gaming_virtualizer_off", true)
        set(v) = sp.edit().putBoolean("gaming_virtualizer_off", v).apply()

    /** First-run 3-step guide shown once; replayable from Settings. */
    var firstRunGuideSeen: Boolean
        get() = sp.getBoolean("first_run_guide_seen", false)
        set(v) = sp.edit().putBoolean("first_run_guide_seen", v).apply()

    /** Last in-app update check (epoch ms); throttles background checks. */
    var lastUpdateCheckMs: Long
        get() = sp.getLong("last_update_check_ms", 0L)
        set(v) = sp.edit().putLong("last_update_check_ms", v).apply()

    /** Update version the user tapped "Later" on; not re-prompted. */
    var dismissedUpdateVersion: String
        get() = sp.getString("dismissed_update_version", "") ?: ""
        set(v) = sp.edit().putString("dismissed_update_version", v).apply()

    /** v1.3.0 appearance: system / light / dark (Settings). */
    var appearanceKey: String
        get() = sp.getString("appearance", Appearance.SYSTEM.key)
            ?: Appearance.SYSTEM.key
        set(v) = sp.edit()
            .putString("appearance", Appearance.fromKey(v).key).apply()

    /** v1.3.0 Home tip card dismissed with "Got it" (forever). */
    var tipDismissed: Boolean
        get() = sp.getBoolean("tip_dismissed", false)
        set(v) = sp.edit().putBoolean("tip_dismissed", v).apply()

    /** Last bottom-nav tab, restored on next open. */
    var selectedTabKey: String
        get() = sp.getString("selected_tab", "home") ?: "home"
        set(v) = sp.edit().putString("selected_tab", v).apply()

    fun loadProfile(output: OutputType): SoundProfile =
        loadByPrefix(output.key) ?: Presets.GX_SIGNATURE_WARM

    /**
     * Per-device profile (e.g. one specific Bluetooth headset), keyed
     * by output type + Android device id only — no Bluetooth name or
     * address is read, so no Bluetooth permission is needed.
     * Null when this device has never been tuned.
     */
    fun loadProfileForKey(key: String): SoundProfile? =
        loadByPrefix(prefixForKey(key))

    fun saveProfileForKey(key: String, profile: SoundProfile) {
        saveByPrefix(prefixForKey(key), profile)
        val keys = deviceProfileKeys()
        if (key !in keys) {
            sp.edit().putString(
                "device_profile_keys", (keys + key).joinToString(",")
            ).apply()
        }
    }

    fun deviceProfileKeys(): List<String> =
        (sp.getString("device_profile_keys", "") ?: "")
            .split(",").filter { it.isNotBlank() }

    private fun prefixForKey(key: String): String =
        key.replace(":", "_").replace("-", "_")

    private fun loadByPrefix(p: String): SoundProfile? {
        val savedName = sp.getString("${p}_preset", null) ?: return null
        val name = Presets.migratedName(savedName) ?: savedName
        val gainsCsv = sp.getString("${p}_curve", null)
        val base = Presets.byName(name)
        val curve = if (gainsCsv.isNullOrBlank()) {
            base.curve
        } else {
            val gains = gainsCsv.split(",").mapNotNull { it.toFloatOrNull() }
            if (gains.size == Presets.REF_HZ.size) {
                Presets.REF_HZ.zip(gains) { hz, db -> CurvePoint(hz, db) }
            } else base.curve
        }
        return SoundProfile(
            presetName = name,
            curve = curve,
            bassBoost = sp.getInt("${p}_bass", base.bassBoost),
            virtualizer = sp.getInt("${p}_virt", base.virtualizer),
            loudnessMb = sp.getInt("${p}_loud", base.loudnessMb),
            preampDb = sp.getFloat("${p}_preamp", base.preampDb),
            volumeBoostDb = sp.getFloat("${p}_boost", base.volumeBoostDb),
            limiterOn = sp.getBoolean("${p}_limiter_on", base.limiterOn),
            limiterStrength = sp.getInt("${p}_limiter_strength", base.limiterStrength),
            balance = sp.getInt("${p}_balance", base.balance),
            volumeLinkedBass = sp.getBoolean("${p}_vol_bass", base.volumeLinkedBass)
        )
    }

    fun saveProfile(output: OutputType, profile: SoundProfile) =
        saveByPrefix(output.key, profile)

    private fun saveByPrefix(p: String, profile: SoundProfile) {
        // Store the curve sampled back onto the 9 reference frequencies so
        // it survives a change of EQ band layout (different phone/output).
        val sampled = Presets.REF_HZ.joinToString(",") { hz ->
            "%.2f".format(Presets.gainAt(profile.curve, hz))
        }
        sp.edit()
            .putString("${p}_preset", profile.presetName)
            .putString("${p}_curve", sampled)
            .putInt("${p}_bass", profile.bassBoost)
            .putInt("${p}_virt", profile.virtualizer)
            .putInt("${p}_loud", profile.loudnessMb)
            .putFloat("${p}_preamp", profile.preampDb)
            .putFloat("${p}_boost", profile.volumeBoostDb)
            .putBoolean("${p}_limiter_on", profile.limiterOn)
            .putInt("${p}_limiter_strength", profile.limiterStrength)
            .putInt("${p}_balance", profile.balance)
            .putBoolean("${p}_vol_bass", profile.volumeLinkedBass)
            .apply()
    }

    // ---- Unlimited custom presets, stored as one line each ----
    // name|curveCsv|bass|virt|loud|preamp|limiterOn|limiterStrength|balance|volBass|volumeBoostDb

    fun listCustomPresets(): List<SoundProfile> =
        (sp.getString("custom_presets", "") ?: "")
            .lines().filter { it.isNotBlank() }
            .mapNotNull { decodeProfile(it) }

    fun saveCustomPreset(profile: SoundProfile) {
        val kept = listCustomPresets().filter { it.presetName != profile.presetName }
        sp.edit().putString(
            "custom_presets",
            (kept + profile).joinToString("\n") { encodeProfile(it) }
        ).apply()
    }

    fun deleteCustomPreset(name: String) {
        sp.edit().putString(
            "custom_presets",
            listCustomPresets().filter { it.presetName != name }
                .joinToString("\n") { encodeProfile(it) }
        ).apply()
    }

    // ---- Full backup / restore (all settings + presets, as text) ----

    fun exportBackup(): String {
        val profiles = linkedMapOf<String, SoundProfile>()
        OutputType.values().forEach { output ->
            if (sp.contains("${output.key}_preset")) {
                profiles[output.key] = loadProfile(output)
            }
        }
        deviceProfileKeys().forEach { key ->
            loadProfileForKey(key)?.let { profiles[key] = it }
        }
        return Backup.export(
            BackupData(
                masterOn = masterOn,
                startOnBoot = startOnBoot,
                maxBoostCapDb = maxBoostCapDb,
                gamingVirtualizerOff = gamingVirtualizerOff,
                profiles = profiles,
                customPresets = listCustomPresets()
            )
        )
    }

    /**
     * Restore a backup block. Strictly validated first (see Backup):
     * a bad block changes nothing and returns false.
     */
    fun importBackup(text: String): Boolean {
        val data = Backup.import(text) ?: return false
        masterOn = data.masterOn
        startOnBoot = data.startOnBoot
        maxBoostCapDb = data.maxBoostCapDb
        gamingVirtualizerOff = data.gamingVirtualizerOff
        data.profiles.forEach { (key, profile) ->
            val output = OutputType.values().firstOrNull { it.key == key }
            if (output != null) saveProfile(output, profile)
            else saveProfileForKey(key, profile)
        }
        sp.edit().putString(
            "custom_presets",
            data.customPresets.joinToString("\n") { encodeProfile(it) }
        ).apply()
        return true
    }

    private fun encodeProfile(p: SoundProfile): String {
        val curve = Presets.REF_HZ.joinToString(",") { hz ->
            "%.2f".format(Presets.gainAt(p.curve, hz))
        }
        val safeName = (Presets.migratedName(p.presetName) ?: p.presetName).replace("|", "/").replace("\n", " ")
        return listOf(
            safeName, curve, p.bassBoost, p.virtualizer, p.loudnessMb,
            p.preampDb, p.limiterOn, p.limiterStrength, p.balance,
            p.volumeLinkedBass, p.volumeBoostDb
        ).joinToString("|")
    }

    private fun decodeProfile(line: String): SoundProfile? {
        val parts = line.split("|")
        if (parts.size < 5) return null
        val gains = parts[1].split(",").mapNotNull { it.toFloatOrNull() }
        if (gains.size != Presets.REF_HZ.size) return null
        return SoundProfile(
            presetName = Presets.migratedName(parts[0]) ?: parts[0],
            curve = Presets.REF_HZ.zip(gains) { hz, db -> CurvePoint(hz, db) },
            bassBoost = parts[2].toIntOrNull() ?: 0,
            virtualizer = parts[3].toIntOrNull() ?: 0,
            loudnessMb = parts[4].toIntOrNull() ?: 0,
            preampDb = parts.getOrNull(5)?.toFloatOrNull() ?: 0f,
            limiterOn = parts.getOrNull(6)?.toBoolean() ?: true,
            limiterStrength = parts.getOrNull(7)?.toIntOrNull() ?: 50,
            balance = parts.getOrNull(8)?.toIntOrNull() ?: 0,
            volumeLinkedBass = parts.getOrNull(9)?.toBoolean() ?: true,
            volumeBoostDb = parts.getOrNull(10)?.toFloatOrNull()
                ?: (parts.getOrNull(5)?.toFloatOrNull() ?: 0f) +
                    (parts[4].toIntOrNull() ?: 0) / 100f
        )
    }
}
