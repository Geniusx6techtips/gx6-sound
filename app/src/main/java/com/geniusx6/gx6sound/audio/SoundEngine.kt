// GX6 Sound — global audio-effects engine (session 0).
// Copyright (c) 2026 GeniusX6 (Adhip Pandey) — free, unlimited.
//
// Effects attach to audio session 0, the global output mix, so they shape
// sound from other apps too. Honest limits, shown in the app as well:
//  - Some OEMs (Samsung included on some builds) refuse or ignore global
//    effects, or another app's own effects take priority. We report which
//    effects actually attached instead of pretending.
//  - Apps that use their own audio session with exclusive effects, or
//    offloaded/Direct playback, can bypass the global mix entirely.
//  - Premium flagship-style warm tuning; it cannot change the
//    physical speaker. Exact flagship sound needs that flagship's
//    hardware.
package com.geniusx6.gx6sound.audio

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioPlaybackConfiguration
import android.media.AudioManager
import android.media.audiofx.BassBoost
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import android.os.Build
import android.database.ContentObserver
import android.os.Handler
import android.provider.Settings
import android.os.Looper
import com.geniusx6.gx6sound.data.Prefs

/** What actually attached on this phone — reported honestly in the UI. */
data class EffectStatus(
    val equalizer: Boolean = false,
    val bassBoost: Boolean = false,
    val virtualizer: Boolean = false,
    val loudness: Boolean = false,
    val limiter: Boolean = false,
    val bandCentreHz: List<Float> = emptyList(),
    val minDb: Float = -12f,
    val maxDb: Float = 12f,
    val error: String? = null
) {
    val anyAttached: Boolean
        get() = equalizer || bassBoost || virtualizer || loudness || limiter
}

object SoundEngine {

    private const val PRIORITY = 100
    private const val GLOBAL_SESSION = 0
    private const val WATCHDOG_MS = 60_000L

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudness: LoudnessEnhancer? = null
    private var dynamics: DynamicsProcessing? = null

    var status: EffectStatus = EffectStatus()
        private set
    var output: OutputType = OutputType.SPEAKER
        private set
    /**
     * Per-device profile key: output type + Android device id only
     * (e.g. "device:bluetooth-42"). No Bluetooth name/address is read,
     * so no Bluetooth permission is needed. Speaker uses its type key.
     */
    var profileKey: String = OutputType.SPEAKER.key
        private set
    var profile: SoundProfile = Presets.GX_SIGNATURE_WARM
        private set
    var masterOn: Boolean = true
        private set
    /** Live speaker-protection state for the UI (plain-words label). */
    var protection: Protection = GainStaging.protection(true, 0f, 5f, 50)
        private set
    /** Phone media volume 0..1, for the protection display. */
    var volumeFraction: Float = 0f
        private set

    private var prefs: Prefs? = null
    private var audioManager: AudioManager? = null
    private var deviceCallback: AudioDeviceCallback? = null
    private val listeners = mutableSetOf<() -> Unit>()
    private val main = Handler(Looper.getMainLooper())

    fun addListener(l: () -> Unit) { listeners += l }
    fun removeListener(l: () -> Unit) { listeners -= l }
    private fun notifyListeners() {
        main.post { listeners.toList().forEach { runCatching { it() } } }
    }

    /** Attach effects (idempotent) and apply the saved profile. */
    @Synchronized
    fun start(context: Context) {
        val app = context.applicationContext
        if (prefs == null) prefs = Prefs(app)
        if (audioManager == null) {
            audioManager = app.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        }
        masterOn = prefs!!.masterOn
        val (detectedOutput, detectedKey) = detectOutputAndKey()
        output = detectedOutput
        profileKey = detectedKey
        profile = loadCurrentProfile()
        attachEffects()
        applyProfile()
        registerDeviceCallback()
        registerVolumeObserver(app)
        registerPlaybackCallback()
        startWatchdog()
        notifyListeners()
    }

    @Synchronized
    fun setMasterOn(on: Boolean) {
        masterOn = on
        prefs?.masterOn = on
        applyEnabled()
        notifyListeners()
    }

    /** Apply + persist a profile for the current output/device. */
    @Synchronized
    fun setProfile(newProfile: SoundProfile) {
        profile = Presets.migrated(newProfile)
        prefs?.saveProfile(output, profile)
        if (profileKey != output.key) {
            prefs?.saveProfileForKey(profileKey, profile)
        }
        applyProfile()
        notifyListeners()
    }

    /** This device's own profile, falling back to the output-type one. */
    private fun loadCurrentProfile(): SoundProfile {
        val p = prefs ?: return Presets.GX_SIGNATURE_WARM
        return if (profileKey != output.key) {
            p.loadProfileForKey(profileKey) ?: p.loadProfile(output)
        } else p.loadProfile(output)
    }

    /**
     * Re-read everything from prefs and re-apply (after backup restore
     * or a Settings change like the boost cap / gaming option).
     */
    @Synchronized
    fun reloadFromPrefs() {
        val p = prefs ?: return
        masterOn = p.masterOn
        profile = loadCurrentProfile()
        applyProfile()
        notifyListeners()
    }

    private fun attachEffects() {
        if (status.anyAttached) return
        var eqOk = false
        var bassOk = false
        var virtOk = false
        var loudOk = false
        var limiterOk = false
        var bands: List<Float> = emptyList()
        var minDb = -12f
        var maxDb = 12f
        val errors = mutableListOf<String>()

        try {
            val eq = Equalizer(PRIORITY, GLOBAL_SESSION)
            val n = eq.numberOfBands.toInt()
            bands = (0 until n).map { eq.getCenterFreq(it.toShort()) / 1000f }
            val range = eq.bandLevelRange // millibels
            minDb = range[0] / 100f
            maxDb = range[1] / 100f
            equalizer = eq
            eqOk = true
        } catch (e: Exception) {
            errors += "Equalizer refused (${e.javaClass.simpleName})"
        }
        try {
            val bb = BassBoost(PRIORITY, GLOBAL_SESSION)
            if (bb.strengthSupported) { bassBoost = bb; bassOk = true } else bb.release()
        } catch (e: Exception) {
            errors += "Bass boost refused (${e.javaClass.simpleName})"
        }
        try {
            val v = Virtualizer(PRIORITY, GLOBAL_SESSION)
            if (v.strengthSupported) { virtualizer = v; virtOk = true } else v.release()
        } catch (e: Exception) {
            errors += "Virtualizer refused (${e.javaClass.simpleName})"
        }
        try {
            loudness = LoudnessEnhancer(GLOBAL_SESSION)
            loudOk = true
        } catch (e: Exception) {
            errors += "Loudness refused (${e.javaClass.simpleName})"
        }
        // Gentle compressor + peak-catcher limiter (API 28+), staged by
        // GainStaging so GX6 is never quieter than bypass; speaker
        // protection tightens it smoothly at high volume + boost.
        if (Build.VERSION.SDK_INT >= 28) {
            try {
                val config = DynamicsProcessing.Config.Builder(
                    DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                    2,          // channels
                    false, 0,   // pre-EQ off (Equalizer above does EQ)
                    true, 3,    // 3-band compressor
                    false, 0,   // post-EQ off
                    true        // limiter on
                ).setMbcAllChannelsTo(mbcFor(profile.limiterStrength))
                    .setLimiterAllChannelsTo(limiterFor(profile.limiterStrength))
                    .build()
                dynamics = DynamicsProcessing(PRIORITY, GLOBAL_SESSION, config)
                limiterOk = true
            } catch (e: Exception) {
                errors += "Limiter unavailable (${e.javaClass.simpleName})"
            }
        }
        status = EffectStatus(
            equalizer = eqOk, bassBoost = bassOk, virtualizer = virtOk,
            loudness = loudOk, limiter = limiterOk,
            bandCentreHz = bands, minDb = minDb, maxDb = maxDb,
            error = errors.takeIf { it.isNotEmpty() }?.joinToString("; ")
        )
    }

    /** Phone media volume as 0..1 (0 if unknown). */
    private fun readVolumeFraction(): Float {
        val am = audioManager ?: return 0f
        val max = runCatching { am.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }
            .getOrDefault(0)
        if (max <= 0) return 0f
        return (runCatching { am.getStreamVolume(AudioManager.STREAM_MUSIC) }
            .getOrDefault(0).toFloat() / max).coerceIn(0f, 1f)
    }

    /**
     * Recompute speaker protection from phone volume + chosen boost.
     * Smooth by construction (see GainStaging.protection): riding the
     * volume buttons eases bass/limiter/cap gradually, no pumping.
     */
    /** Boost after the user's optional hearing-safety cap. */
    fun effectiveBoostDb(): Float = SafetyRules.cappedBoost(
        profile.volumeBoostDb, prefs?.maxBoostCapDb ?: 12f
    )

    /** Profile as actually played: boost capped, gain re-derived. */
    private fun effectiveProfile(): SoundProfile {
        val capped = effectiveBoostDb()
        if (capped >= profile.volumeBoostDb) return profile
        val (preampDb, loudnessMb) = GainStaging.boostToGain(capped)
        return profile.copy(
            volumeBoostDb = capped, preampDb = preampDb,
            loudnessMb = loudnessMb
        )
    }

    private fun refreshProtection() {
        volumeFraction = readVolumeFraction()
        protection = GainStaging.protection(
            speakerOutput = output == OutputType.SPEAKER,
            volumeFraction = volumeFraction,
            boostDb = effectiveBoostDb(),
            limiterStrength = profile.limiterStrength
        )
    }

    private fun applyProfile() {
        val s = status
        refreshProtection()
        // The bass-easing toggle controls bass/low-EQ easing only;
        // limiter tightening + gain cap (speaker protection) stay on.
        val bassScale = if (profile.volumeLinkedBass) protection.bassScale else 1f
        val lowEqScale = if (profile.volumeLinkedBass) protection.lowEqScale else 1f
        try {
            equalizer?.let { eq ->
                val gains = Presets.gainsForBands(
                    profile.curve, s.bandCentreHz, s.minDb, s.maxDb
                )
                gains.forEachIndexed { i, db ->
                    // Low bands ease off near max volume (distortion guard).
                    val adjusted = if (s.bandCentreHz[i] < 300f && db > 0) {
                        db * lowEqScale
                    } else db
                    eq.setBandLevel(i.toShort(), (adjusted * 100).toInt().toShort())
                }
            }
        } catch (_: Exception) { /* OEM dropped the effect; status stays honest */ }
        runCatching {
            bassBoost?.setStrength(
                (profile.bassBoost * bassScale).toInt().coerceIn(0, 1000).toShort()
            )
        }
        runCatching {
            virtualizer?.setStrength(
                SafetyRules.effectiveVirtualizer(
                    profile, prefs?.gamingVirtualizerOff ?: true
                ).toShort()
            )
        }
        val (_, effectiveLoudnessMb) =
            GainStaging.effectiveGain(effectiveProfile(), protection)
        runCatching { loudness?.setTargetGain(effectiveLoudnessMb.coerceIn(0, 600)) }
        applyDynamics()
        applyEnabled()
    }

    private fun limiterFor(strength: Int): DynamicsProcessing.Limiter {
        val enabled = profile.limiterOn
        val base = GainStaging.limiter(strength)
        // Protection tightens threshold/ratio as combined level rises.
        return DynamicsProcessing.Limiter(
            true, enabled, 0,
            1f,                             // attack ms
            60f,                            // release ms
            protection.limiterRatio,
            protection.limiterThresholdDb,
            base.postGainDb
        )
    }

    private fun mbcFor(strength: Int): DynamicsProcessing.Mbc {
        val enabled = profile.limiterOn
        val settings = GainStaging.mbc(strength)
        fun band(cutoff: Float) = DynamicsProcessing.MbcBand(
            true, cutoff,
            5f,          // attack ms
            80f,         // release ms
            settings.ratio, settings.thresholdDb,
            6f,          // knee width dB
            -60f,        // noise gate threshold
            1f,          // expander ratio (off)
            0f,          // pre gain
            settings.makeupDb
        )
        return DynamicsProcessing.Mbc(true, enabled, 3).apply {
            setBand(0, band(250f))
            setBand(1, band(2000f))
            setBand(2, band(20000f))
        }
    }

    /** Preamp + balance + compressor/limiter via DynamicsProcessing. */
    private fun applyDynamics() {
        val dp = dynamics ?: return
        if (Build.VERSION.SDK_INT < 28) return
        runCatching {
            dp.setMbcAllChannelsTo(mbcFor(profile.limiterStrength))
            dp.setLimiterAllChannelsTo(limiterFor(profile.limiterStrength))
            // Balance: attenuate the opposite channel (never boost past 0).
            val bal = profile.balance.coerceIn(-50, 50) / 50f // -1..1
            val (effectivePreampDb, _) =
                GainStaging.effectiveGain(effectiveProfile(), protection)
            val leftDb = effectivePreampDb + if (bal > 0) -12f * bal else 0f
            val rightDb = effectivePreampDb + if (bal < 0) 12f * bal else 0f
            dp.setInputGainbyChannel(0, leftDb)
            dp.setInputGainbyChannel(1, rightDb)
        }
    }

    private fun applyEnabled() {
        val on = masterOn
        runCatching { equalizer?.enabled = on }
        runCatching { bassBoost?.enabled = on && profile.bassBoost > 0 }
        runCatching {
            virtualizer?.enabled = on && SafetyRules.effectiveVirtualizer(
                profile, prefs?.gamingVirtualizerOff ?: true
            ) > 0
        }
        runCatching {
            loudness?.enabled = on &&
                GainStaging.effectiveGain(effectiveProfile(), protection).second > 0
        }
        runCatching { dynamics?.enabled = on }
    }

    /** Current output, preferring external devices over the speaker. */
    fun detectOutput(): OutputType = detectOutputAndKey().first

    /**
     * Current output + per-device profile key. External devices key by
     * type + Android device id only — never a Bluetooth name/address,
     * so auto-switching needs no Bluetooth permission.
     */
    fun detectOutputAndKey(): Pair<OutputType, String> {
        val am = audioManager
            ?: return OutputType.SPEAKER to OutputType.SPEAKER.key
        val devices = runCatching {
            am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).toList()
        }.getOrDefault(emptyList())
        fun firstOf(vararg types: Int): AudioDeviceInfo? =
            devices.firstOrNull { it.type in types }
        fun deviceKey(output: OutputType, device: AudioDeviceInfo) =
            "device:${output.key}-${device.id}"
        firstOf(
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_BLE_HEADSET,
            AudioDeviceInfo.TYPE_BLE_SPEAKER,
            AudioDeviceInfo.TYPE_HEARING_AID
        )?.let { return OutputType.BLUETOOTH to deviceKey(OutputType.BLUETOOTH, it) }
        firstOf(
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_WIRED_HEADSET
        )?.let { return OutputType.WIRED to deviceKey(OutputType.WIRED, it) }
        firstOf(
            AudioDeviceInfo.TYPE_USB_HEADSET,
            AudioDeviceInfo.TYPE_USB_DEVICE,
            AudioDeviceInfo.TYPE_USB_ACCESSORY
        )?.let { return OutputType.USB to deviceKey(OutputType.USB, it) }
        return if (firstOf(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER) != null) {
            OutputType.SPEAKER to OutputType.SPEAKER.key
        } else {
            OutputType.OTHER to OutputType.OTHER.key
        }
    }

    private fun registerDeviceCallback() {
        val am = audioManager ?: return
        if (deviceCallback != null) return
        val cb = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(added: Array<out AudioDeviceInfo>?) =
                onOutputMaybeChanged()
            override fun onAudioDevicesRemoved(removed: Array<out AudioDeviceInfo>?) =
                onOutputMaybeChanged()
        }
        deviceCallback = cb
        runCatching { am.registerAudioDeviceCallback(cb, main) }
    }

    @Synchronized
    private fun onOutputMaybeChanged() {
        val (newOutput, newKey) = detectOutputAndKey()
        if (newOutput != output || newKey != profileKey) {
            output = newOutput
            profileKey = newKey
            // Per-output/per-device memory: each recalls its own profile
            // automatically (Bluetooth headphones vs speaker vs wired).
            profile = loadCurrentProfile()
            applyProfile()
            notifyListeners()
        }
    }

    // ---- Watchdog: effects dying is the #1 equaliser-app complaint ----
    // Some OEMs drop global effects when sessions change or after an
    // update. A slow 60-second check (not busy polling) plus a playback
    // callback re-attach anything that lost control. Battery cost is
    // one tiny check a minute while the service runs; volume/routing
    // are event-driven (observers/callbacks), never polled.

    private var watchdog: Runnable? = null
    private var playbackCallback: AudioManager.AudioPlaybackCallback? = null

    private fun startWatchdog() {
        if (watchdog != null) return
        val runnable = object : Runnable {
            override fun run() {
                synchronized(this@SoundEngine) { reattachIfDropped() }
                main.postDelayed(this, WATCHDOG_MS)
            }
        }
        watchdog = runnable
        main.postDelayed(runnable, WATCHDOG_MS)
    }

    private fun registerPlaybackCallback() {
        val am = audioManager ?: return
        if (playbackCallback != null) return
        val cb = object : AudioManager.AudioPlaybackCallback() {
            override fun onPlaybackConfigChanged(
                configs: MutableList<AudioPlaybackConfiguration>?
            ) {
                // New playback started: make sure effects still hold.
                synchronized(this@SoundEngine) {
                    reattachIfDropped()
                    applyProfile()
                }
                notifyListeners()
            }
        }
        playbackCallback = cb
        runCatching { am.registerAudioPlaybackCallback(cb, main) }
    }

    /**
     * If an effect that attached earlier lost control (or vanished),
     * release everything and attach fresh. No-op when all is healthy
     * or when this phone never accepted global effects at all.
     */
    @Synchronized
    fun reattachIfDropped() {
        if (!status.anyAttached) return
        val dropped = listOf(equalizer, bassBoost, virtualizer, loudness, dynamics)
            .any { effect ->
                effect != null && !runCatching { effect.hasControl() }
                    .getOrDefault(false)
            }
        if (!dropped) return
        listOf(equalizer, bassBoost, virtualizer, loudness, dynamics)
            .forEach { runCatching { it?.release() } }
        equalizer = null; bassBoost = null; virtualizer = null
        loudness = null; dynamics = null
        status = EffectStatus()
        attachEffects()
        applyProfile()
        notifyListeners()
    }

    private var volumeObserver: ContentObserver? = null
    private var appContext: Context? = null

    private fun registerVolumeObserver(context: Context) {
        appContext = context
        if (volumeObserver != null) return
        val observer = object : ContentObserver(main) {
            override fun onChange(selfChange: Boolean) {
                synchronized(this@SoundEngine) { applyProfile() }
                notifyListeners()
            }
        }
        volumeObserver = observer
        runCatching {
            context.contentResolver.registerContentObserver(
                Settings.System.CONTENT_URI, true, observer
            )
        }
    }

    /** Release everything (service stopping for good). */
    @Synchronized
    fun stop() {
        watchdog?.let { main.removeCallbacks(it) }
        watchdog = null
        runCatching {
            playbackCallback?.let {
                audioManager?.unregisterAudioPlaybackCallback(it)
            }
        }
        playbackCallback = null
        runCatching { deviceCallback?.let { audioManager?.unregisterAudioDeviceCallback(it) } }
        deviceCallback = null
        runCatching {
            volumeObserver?.let { appContext?.contentResolver?.unregisterContentObserver(it) }
        }
        volumeObserver = null
        listOf(equalizer, bassBoost, virtualizer, loudness, dynamics)
            .forEach { runCatching { it?.release() } }
        equalizer = null; bassBoost = null; virtualizer = null
        loudness = null; dynamics = null
        status = EffectStatus()
        notifyListeners()
    }
}
