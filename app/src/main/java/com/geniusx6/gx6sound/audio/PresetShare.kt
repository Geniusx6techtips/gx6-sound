// GX6 Sound — preset export/import as shareable JSON text (pure Kotlin).
// Copyright (c) 2026 GeniusX6 (Adhip Pandey) — free, unlimited.
package com.geniusx6.gx6sound.audio

object PresetShare {

    fun export(profile: SoundProfile): String {
        val gains = Presets.REF_HZ.joinToString(",") { hz ->
            "%.1f".format(Presets.gainAt(profile.curve, hz))
        }
        val name = profile.presetName.replace("\"", "'")
        return """
            {"gx6sound":1,"name":"$name","curveDb":[$gains],"bassBoost":${profile.bassBoost},"virtualizer":${profile.virtualizer},"loudnessMb":${profile.loudnessMb},"preampDb":${profile.preampDb},"limiterOn":${profile.limiterOn},"limiterStrength":${profile.limiterStrength},"balance":${profile.balance},"volumeLinkedBass":${profile.volumeLinkedBass},"volumeBoostDb":${profile.volumeBoostDb}}
        """.trimIndent()
    }

    /** Parse an exported preset; null if the text is not a GX6 preset. */
    fun import(text: String): SoundProfile? {
        if (!text.contains("gx6sound")) return null
        val name = Regex("\"name\"\\s*:\\s*\"([^\"]+)\"")
            .find(text)?.groupValues?.get(1) ?: "Imported"
        val curveText = Regex("\"curveDb\"\\s*:\\s*\\[([^]]+)]")
            .find(text)?.groupValues?.get(1) ?: return null
        val gains = curveText.split(",").mapNotNull { it.trim().toFloatOrNull() }
        if (gains.size != Presets.REF_HZ.size) return null
        fun intField(key: String, default: Int): Int =
            Regex("\"$key\"\\s*:\\s*(-?\\d+)").find(text)
                ?.groupValues?.get(1)?.toIntOrNull() ?: default
        fun floatField(key: String, default: Float): Float =
            Regex("\"$key\"\\s*:\\s*(-?[\\d.]+)").find(text)
                ?.groupValues?.get(1)?.toFloatOrNull() ?: default
        fun boolField(key: String, default: Boolean): Boolean =
            Regex("\"$key\"\\s*:\\s*(true|false)").find(text)
                ?.groupValues?.get(1)?.toBoolean() ?: default
        return SoundProfile(
            // Pre-v1.1.0 shared presets carry the old names; migrate.
            presetName = Presets.migratedName(name) ?: name,
            curve = Presets.REF_HZ.zip(gains) { hz, db ->
                CurvePoint(hz, db.coerceIn(-12f, 12f))
            },
            bassBoost = intField("bassBoost", 0).coerceIn(0, 1000),
            virtualizer = intField("virtualizer", 0).coerceIn(0, 1000),
            loudnessMb = intField("loudnessMb", 0).coerceIn(0, 600),
            preampDb = floatField("preampDb", 0f).coerceIn(-12f, 6f),
            limiterOn = boolField("limiterOn", true),
            limiterStrength = intField("limiterStrength", 50).coerceIn(0, 100),
            balance = intField("balance", 0).coerceIn(-50, 50),
            volumeLinkedBass = boolField("volumeLinkedBass", true),
            volumeBoostDb = floatField(
                "volumeBoostDb",
                floatField("preampDb", 0f) + intField("loudnessMb", 0) / 100f
            ).coerceIn(-6f, 12f)
        )
    }
}
