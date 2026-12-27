// GX6 Sound — full backup/restore as shareable text (pure Kotlin).
// Copyright (c) 2026 GeniusX6 (Adhip Pandey) — free, unlimited.
//
// Fixes the classic equaliser-app complaint "my presets vanished after
// an update / new phone": one text block holds EVERY setting — master
// switch, boot start, boost cap, gaming option, every per-output and
// per-device profile, and every custom preset. Paste it back into
// Restore on any phone. Validation is strict: a malformed or tampered
// block restores nothing instead of half-applying.
package com.geniusx6.gx6sound.audio

data class BackupData(
    val masterOn: Boolean,
    val startOnBoot: Boolean,
    /** Optional hearing-safety max-boost cap, dB (12 = no cap). */
    val maxBoostCapDb: Float,
    val gamingVirtualizerOff: Boolean,
    /** Profile key (output key or "device:<type>-<id>") to profile. */
    val profiles: Map<String, SoundProfile>,
    val customPresets: List<SoundProfile>
)

object Backup {

    const val HEADER = "GX6SOUND-BACKUP-1"

    // Profile keys are app-generated: an output key, or device:<type>-<id>.
    private val KEY_OK = Regex("[a-z]+(:[a-z]+-\\d+)?")

    fun export(data: BackupData): String {
        val lines = mutableListOf(HEADER)
        lines += "settings|master=${data.masterOn}|boot=${data.startOnBoot}" +
            "|cap=${data.maxBoostCapDb}|gamingVirtOff=${data.gamingVirtualizerOff}"
        // Sorted keys: same settings always export byte-identical text.
        data.profiles.keys.sorted().forEach { key ->
            lines += "profile|$key|" + PresetShare.export(data.profiles.getValue(key))
        }
        data.customPresets.forEach { preset ->
            lines += "custom|" + PresetShare.export(preset)
        }
        lines += "end|${data.profiles.size}|${data.customPresets.size}"
        return lines.joinToString("\n")
    }

    /** Parse + validate a backup block; null if anything is wrong. */
    fun import(text: String): BackupData? {
        val lines = text.trim().lines().map { it.trim() }
            .filter { it.isNotEmpty() }
        if (lines.size < 3 || lines.first() != HEADER) return null

        var masterOn: Boolean? = null
        var startOnBoot: Boolean? = null
        var cap: Float? = null
        var gamingVirtOff: Boolean? = null
        val profiles = linkedMapOf<String, SoundProfile>()
        val customs = mutableListOf<SoundProfile>()
        var sawEnd = false

        for (line in lines.drop(1)) {
            when {
                line.startsWith("settings|") -> {
                    if (masterOn != null) return null // duplicate settings
                    val fields = line.removePrefix("settings|").split("|")
                        .mapNotNull {
                            val i = it.indexOf('=')
                            if (i <= 0) null else it.substring(0, i) to it.substring(i + 1)
                        }.toMap()
                    masterOn = fields["master"]?.toBooleanStrictOrNull() ?: return null
                    startOnBoot = fields["boot"]?.toBooleanStrictOrNull() ?: return null
                    cap = fields["cap"]?.toFloatOrNull()
                        ?.takeIf { it in 0f..12f } ?: return null
                    gamingVirtOff =
                        fields["gamingVirtOff"]?.toBooleanStrictOrNull() ?: return null
                }
                line.startsWith("profile|") -> {
                    val rest = line.removePrefix("profile|")
                    val sep = rest.indexOf('|')
                    if (sep <= 0) return null
                    val key = rest.substring(0, sep)
                    if (!KEY_OK.matches(key) || profiles.containsKey(key)) return null
                    // PresetShare.import range-clamps every field and
                    // migrates pre-v1.1.0 preset names to the new names.
                    profiles[key] = PresetShare.import(rest.substring(sep + 1))
                        ?: return null
                }
                line.startsWith("custom|") -> {
                    customs += PresetShare.import(line.removePrefix("custom|"))
                        ?: return null
                }
                line.startsWith("end|") -> {
                    val counts = line.removePrefix("end|").split("|")
                    if (counts.size != 2) return null
                    if (counts[0].toIntOrNull() != profiles.size) return null
                    if (counts[1].toIntOrNull() != customs.size) return null
                    sawEnd = true
                }
                else -> return null // unknown line: reject the whole block
            }
        }
        if (!sawEnd || masterOn == null || startOnBoot == null ||
            cap == null || gamingVirtOff == null
        ) return null
        return BackupData(
            masterOn = masterOn, startOnBoot = startOnBoot,
            maxBoostCapDb = cap, gamingVirtualizerOff = gamingVirtOff,
            profiles = profiles, customPresets = customs
        )
    }
}
