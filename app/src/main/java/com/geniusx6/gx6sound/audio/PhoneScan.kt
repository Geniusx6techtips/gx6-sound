// GX6 Sound — privacy-minimal phone/speaker scan for the Scan tab.
// Reads ONLY: model, Android version, audio outputs/speakers, EQ
// bands, effect support. Never messages/contacts/photos/location.
// Copyright (c) 2026 GeniusX6 (Adhip Pandey) — free, unlimited.
package com.geniusx6.gx6sound.audio

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build

data class ScanReport(
    val summary: ScanSummary,
    val lines: List<String>
)

object PhoneScan {

    fun scan(context: Context): ScanReport {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val devices = runCatching {
            am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).toList()
        }.getOrDefault(emptyList())
        val status = SoundEngine.status
        val speaker = devices.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
        }
        val speakerChannels = speaker?.channelCounts?.maxOrNull() ?: 1
        val nativeRate = runCatching {
            AudioTrack.getNativeOutputSampleRate(AudioManager.STREAM_MUSIC)
        }.getOrDefault(0)

        val lines = mutableListOf<String>()
        lines += "Phone: ${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})"
        lines += "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
        lines += "Speaker: " + when {
            speaker == null -> "not reported by the system"
            speakerChannels >= 2 -> "stereo ($speakerChannels channels)"
            else -> "mono / single speaker"
        }
        if (nativeRate > 0) lines += "Native sample rate: $nativeRate Hz"
        val outputs = devices.map { describeDevice(it) }.distinct()
        if (outputs.isNotEmpty()) {
            lines += "Outputs found:"
            outputs.forEach { lines += "  • $it" }
        }
        if (status.bandCentreHz.isNotEmpty()) {
            val bands = status.bandCentreHz.joinToString(", ") {
                "${Presets.freqLabel(it)}Hz"
            }
            lines += "Equalizer: ${status.bandCentreHz.size} bands ($bands), " +
                "${status.minDb.toInt()} to +${status.maxDb.toInt()} dB"
        } else {
            lines += "Equalizer: not available (system refused global EQ)"
        }
        fun mark(ok: Boolean) = if (ok) "yes" else "no"
        lines += "Effects: bass boost ${mark(status.bassBoost)}, " +
            "width/virtualizer ${mark(status.virtualizer)}, " +
            "loudness ${mark(status.loudness)}, " +
            "compressor/limiter ${mark(status.limiter)}"
        lines += "Current output: ${SoundEngine.output.label}"

        return ScanReport(
            summary = ScanSummary(
                manufacturer = Build.MANUFACTURER ?: "",
                model = Build.MODEL ?: "",
                output = SoundEngine.output,
                speakerChannels = speakerChannels,
                eqBandCount = status.bandCentreHz.size,
                hasDynamics = status.limiter
            ),
            lines = lines
        )
    }

    private fun describeDevice(d: AudioDeviceInfo): String {
        val type = when (d.type) {
            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Built-in speaker"
            AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> "Earpiece"
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> "Wired headphones"
            AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Wired headset"
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Bluetooth audio"
            AudioDeviceInfo.TYPE_BLE_HEADSET -> "Bluetooth LE headset"
            AudioDeviceInfo.TYPE_BLE_SPEAKER -> "Bluetooth LE speaker"
            AudioDeviceInfo.TYPE_USB_HEADSET -> "USB headset"
            AudioDeviceInfo.TYPE_USB_DEVICE -> "USB audio device"
            AudioDeviceInfo.TYPE_HDMI -> "HDMI"
            AudioDeviceInfo.TYPE_HEARING_AID -> "Hearing aid"
            else -> "Output type ${d.type}"
        }
        val channels = d.channelCounts.maxOrNull()
        val rates = d.sampleRates.filter { it > 0 }
        val extra = listOfNotNull(
            channels?.let { "$it ch" },
            rates.takeIf { it.isNotEmpty() }
                ?.let { "up to ${it.max()} Hz" }
        ).joinToString(", ")
        // Privacy: device product names are never read or shown —
        // a Bluetooth name can be personal. Type/channels/rates only.
        return type + (if (extra.isNotEmpty()) " — $extra" else "")
    }
}
