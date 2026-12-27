// GX6 Sound — scan-based preset recommendations (pure Kotlin, testable).
// Copyright (c) 2026 GeniusX6 (Adhip Pandey) — free, unlimited.
package com.geniusx6.gx6sound.audio


/** What the scan learned about this phone, in plain terms. */
data class ScanSummary(
    val manufacturer: String,
    val model: String,
    val output: OutputType,
    /** Max channel count of the built-in speaker (1 = mono, 2 = stereo). */
    val speakerChannels: Int,
    val eqBandCount: Int,
    val hasDynamics: Boolean
)

data class Recommendation(
    val profile: SoundProfile,
    val headline: String,
    val reason: String
)

object Recommend {

    private fun isSamsungFlagship(manufacturer: String, model: String): Boolean {
        if (!manufacturer.equals("samsung", ignoreCase = true)) return false
        val m = model.uppercase()
        // Galaxy S / Note / Z Fold / Z Flip flagships (SM-S9xx, SM-F9xx, SM-N9xx).
        return Regex("SM-[SFN]9\\d\\d").containsMatchIn(m) ||
            m.contains("GALAXY S") || m.contains("GALAXY Z")
    }

    fun forScan(scan: ScanSummary): Recommendation {
        val flagship = isSamsungFlagship(scan.manufacturer, scan.model)
        val stereo = scan.speakerChannels >= 2
        return when (scan.output) {
            OutputType.BLUETOOTH, OutputType.WIRED, OutputType.USB -> Recommendation(
                profile = Presets.GX_SIGNATURE_BASS.copy(
                    presetName = "Recommended",
                    virtualizer = 450
                ),
                headline = "Recommended: GX Signature Bass, widened",
                reason = "Headphones can reproduce real bass and width that a phone " +
                    "speaker cannot, so this uses the fuller curve with extra stage width."
            )
            OutputType.SPEAKER -> when {
                flagship && stereo -> Recommendation(
                    profile = Presets.GX_SIGNATURE_WARM.copy(presetName = "Recommended"),
                    headline = "Recommended: GX Signature Warm",
                    reason = "Your ${scan.model} has stereo flagship speakers that can handle " +
                        "+3 dB bass warmth without distortion, so this is the full premium flagship-style warm curve."
                )
                stereo -> Recommendation(
                    profile = Presets.GX_SIGNATURE_WARM.copy(
                        presetName = "Recommended", bassBoost = 250, virtualizer = 200
                    ),
                    headline = "Recommended: GX Signature Warm, gentler bass",
                    reason = "Your stereo speakers get the GX Signature warm curve with bass eased " +
                        "back a little to stay clean at high volume."
                )
                else -> Recommendation(
                    profile = Presets.MOVIE.copy(
                        presetName = "Recommended", bassBoost = 150, virtualizer = 100
                    ),
                    headline = "Recommended: Movie clarity, gentle bass",
                    reason = "A single/mono speaker distorts easily with bass boost, so this " +
                        "focuses on clear dialogue and only gentle low-end weight."
                )
            }
            OutputType.OTHER -> Recommendation(
                profile = Presets.GX_SIGNATURE_WARM.copy(
                    presetName = "Recommended", bassBoost = 200
                ),
                headline = "Recommended: GX Signature Warm (safe)",
                reason = "This output is unknown, so this is the safe warm curve with " +
                    "conservative bass until you tune it by ear."
            )
        }
    }
}
