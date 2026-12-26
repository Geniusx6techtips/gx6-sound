// GX6 Sound — built-in A/B test sound (generated, no audio files).
// Copyright (c) 2026 GeniusX6 (Adhip Pandey) — free, unlimited.
//
// A short warm chord loop (Am – F – C – G) with bass notes and harmonics,
// so bass warmth, voice-range clarity and treble smoothness can all be
// heard while flipping the A/B bypass. It plays through the normal media
// mix, so the global GX6 effects shape it like any other app's sound.
package com.geniusx6.gx6sound.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.sin

object TestTone {

    private var track: AudioTrack? = null
    var isPlaying: Boolean = false
        private set

    private const val SAMPLE_RATE = 44100
    private const val SECONDS_PER_CHORD = 2

    // Chord roots + triads (Hz): Am, F, C, G.
    private val CHORDS = listOf(
        listOf(110.00, 220.00, 261.63, 329.63), // Am: A2 A3 C4 E4
        listOf(87.31, 174.61, 220.00, 261.63),  // F:  F2 F3 A3 C4
        listOf(130.81, 261.63, 329.63, 392.00), // C:  C3 C4 E4 G4
        listOf(98.00, 196.00, 246.94, 293.66)   // G:  G2 G3 B3 D4
    )

    fun toggle(): Boolean {
        if (isPlaying) stop() else start()
        return isPlaying
    }

    fun start() {
        if (isPlaying) return
        val pcm = renderLoop()
        val t = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .build()
            )
            .setBufferSizeInBytes(pcm.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        t.write(pcm, 0, pcm.size)
        t.setLoopPoints(0, pcm.size / 2, -1) // loop forever, stereo frames
        t.setVolume(0.55f) // moderate: A/B at a safe level, not max
        t.play()
        track = t
        isPlaying = true
    }

    fun stop() {
        runCatching { track?.pause() }
        runCatching { track?.flush() }
        runCatching { track?.release() }
        track = null
        isPlaying = false
    }

    /** Stereo 16-bit PCM, one pass through the four chords. */
    private fun renderLoop(): ShortArray {
        val framesPerChord = SAMPLE_RATE * SECONDS_PER_CHORD
        val totalFrames = framesPerChord * CHORDS.size
        val out = ShortArray(totalFrames * 2)
        for (frame in 0 until totalFrames) {
            val chordIndex = frame / framesPerChord
            val tInChord = (frame % framesPerChord).toDouble() / SAMPLE_RATE
            // Gentle attack/release per chord so the loop breathes.
            val env = when {
                tInChord < 0.08 -> tInChord / 0.08
                tInChord > SECONDS_PER_CHORD - 0.25 ->
                    (SECONDS_PER_CHORD - tInChord) / 0.25
                else -> 1.0
            }
            var left = 0.0
            var right = 0.0
            CHORDS[chordIndex].forEachIndexed { i, hz ->
                val amp = if (i == 0) 0.34 else 0.16 // bass note carries weight
                val t = frame.toDouble() / SAMPLE_RATE
                // Fundamental + soft harmonics = warm, not buzzy.
                val wave = sin(2 * PI * hz * t) +
                    0.35 * sin(2 * PI * hz * 2 * t) +
                    0.12 * sin(2 * PI * hz * 3 * t)
                // Slight stereo spread across the chord tones.
                val pan = when (i) { 0 -> 0.5; 1 -> 0.35; 2 -> 0.65; else -> 0.5 }
                left += wave * amp * (1.0 - pan * 0.4)
                right += wave * amp * (0.6 + pan * 0.4)
            }
            val l = (left * env).coerceIn(-0.92, 0.92)
            val r = (right * env).coerceIn(-0.92, 0.92)
            out[frame * 2] = (l * Short.MAX_VALUE).toInt().toShort()
            out[frame * 2 + 1] = (r * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }
}
