// GX6 Sound — persisted settings, one profile per output type.
// Copyright (c) 2026 GeniusX6 (Adhip Pandey) — free, unlimited.
package com.geniusx6.gx6sound.data

import android.content.Context
import android.content.SharedPreferences
import com.geniusx6.gx6sound.audio.CurvePoint
import com.geniusx6.gx6sound.audio.GainStaging
import com.geniusx6.gx6sound.audio.OutputType
import com.geniusx6.gx6sound.audio.Presets
import com.geniusx6.gx6sound.audio.SoundProfile

/** Where sound is going right now; each keeps its own saved profile. */
enum class OutputType(val key: String, val label: String) {
    SPEAKER("speaker", "Phone speaker"),
    WIRED("wired", "Wired headphones"),
    BLUETOOTH("bluetooth", "Bluetooth"),
    USB("usb", "USB audio"),
    OTHER("other", "Other output")
}

class Prefs(context: Context) {
    private val sp: SharedPreferences =
        context.applicationContext.getSharedPreferences("gx6sound", Context.MODE_PRIVATE)

    init {
        migrateGainStagingIfNeeded()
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

    fun loadProfile(output: OutputType): SoundProfile {
        val p = output.key
        val name = sp.getString("${p}_preset", null) ?: return Presets.IPHONE_WARM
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

    fun saveProfile(output: OutputType, profile: SoundProfile) {
        val p = output.key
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

    private fun encodeProfile(p: SoundProfile): String {
        val curve = Presets.REF_HZ.joinToString(",") { hz ->
            "%.2f".format(Presets.gainAt(p.curve, hz))
        }
        val safeName = p.presetName.replace("|", "/").replace("\n", " ")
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
            presetName = parts[0],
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
