# GX6 Sound

![GX6 Sound icon](demo/icon-sheet.png)

Warm, full, iPhone-style tuning for Android speakers — built to be the
best free equaliser app, with every feature unlocked for everyone.

**Created by GeniusX6 (Adhip Pandey) — free, unlimited.** No account,
no ads, no subscriptions, no feature locks, nothing leaves your phone.

## Honest promise

GX6 Sound tunes your Samsung toward the *character* of iPhone sound —
warm, full bass, smooth treble. It cannot sound **exactly** like an
iPhone: the speaker drivers, enclosure and amplifier are different
hardware, and no app can change physics. Closer, honestly — not
identical, and we will never claim otherwise.

## What it does

- **Phone scan first.** On first launch (and any time with Rescan) GX6
  Sound scans your phone: model, Android version, speaker type
  (stereo/mono), output devices with channel counts and sample rates,
  native sample rate, EQ band layout, and which audio effects your
  phone actually supports. The "Your phone" card shows the report.
- **Smart recommendation.** From the scan it recommends a tuning and
  explains why in plain words — e.g. a Samsung flagship with stereo
  speakers gets the full iPhone Warm curve; a mono speaker gets
  clarity with gentle bass; headphones/Bluetooth get the fuller,
  wider curve. One tap on **Apply Recommended**.
- **12 free presets:** iPhone Warm, iPhone Bass, iPhone Voice,
  Movie / Cinema, Music Live, Podcast / Voice, Gaming, Bass Head,
  Treble Clarity, Night, Car, Flat.
- **Unlimited custom presets** with your own names, plus
  **export/import as shareable JSON text** — send a preset to a friend,
  they paste it into Import.
- **Volume Boost — you decide:** a prominent slider, 0 to +12 dB
  over stock with plain labels (Normal / Loud / Very loud / Max),
  default +5 dB so GX6 Sound is equal or slightly louder than
  bypass, never quieter. Saved per output. Loudness/preamp sliders
  remain as the advanced view, synced both ways.
- **Speaker protection:** scales smoothly with BOTH phone media
  volume and your chosen boost. At low/mid volume you get full bass
  and full boost; as combined level rises it eases bass boost and
  the lowest EQ bands, tightens the limiter and caps effective gain
  so the speaker doesn't distort. The app shows the live state in
  plain words (Light / Medium / Strong). Headphones/Bluetooth get a
  gentler curve — your boost stays yours, the limiter only catches
  clipping peaks.
- **Deep control:** per-band EQ sliders with dB readouts and a live
  curve graph, bass boost, width/virtualizer, loudness, preamp,
  stereo balance L/R, compressor/limiter toggle + strength
  (DynamicsProcessing).
- **Per-output profiles:** speaker, wired, Bluetooth and USB each
  remember their own tuning and recall it automatically.
- **Big A/B bypass** to hear before/after instantly, a built-in warm
  test-sound loop for comparing without another app, a foreground
  service with notification on/off, and restart on boot.

## How it works

Effects attach to Android's global audio session (session 0) using
`android.media.audiofx`: Equalizer, BassBoost, Virtualizer,
LoudnessEnhancer and DynamicsProcessing (3-band compressor + limiter,
preamp and per-channel balance gains). Preset curves are defined on
nine reference frequencies (63 Hz – 16 kHz) and interpolated on a
log-frequency axis onto your phone's real EQ bands.

The default **iPhone Warm** curve: 63 Hz +3, 125 +3, 250 +2, 500 0,
1 kHz 0, 2 kHz −1, 4 kHz −2, 8 kHz −1, 16 kHz +1 dB — full low end,
warm mids, treble smoothed instead of harsh.

## Honest limits

- **Exact iPhone sound is impossible** on Samsung hardware (above).
- Some phones/OEM builds refuse or ignore global audio effects, and
  some apps use their own audio path that bypasses the global mix.
  GX6 Sound shows in Status which effects actually attached on your
  phone instead of pretending.
- Turn **off** Samsung Dolby Atmos and Samsung's own equalizer
  (Settings → Sounds and vibration → Sound quality and effects) —
  two tunings stacked fight each other.
- Bass boost on a small speaker can distort near max volume.
  Speaker protection greatly reduces that risk, but cannot guarantee
  zero distortion on every phone and song at max boost + max volume
  — physics still wins at the extreme.

## Install

1. Download `GX6-Sound-v1.0.1.apk` (or newer).
2. Tap it and allow "install unknown apps" for your browser/files app
   if Android asks. Sideloaded apps can show a Play Protect warning —
   that is normal for direct APKs; choose *More details → Install
   anyway* only if you got the file from GeniusX6.
3. Open GX6 Sound, allow notifications (for the on/off control), read
   your phone scan, tap **Apply Recommended**.
4. Turn off Samsung Dolby Atmos + Samsung EQ (above), play music,
   and flip the big A/B switch to hear the difference.

Android 8.0+ (API 26+). Package `com.geniusx6.gx6sound`.

## Build

Native Kotlin, zero dependencies. `./build-apk.sh` builds a
debug-signed APK and, when the owner's private release keystore is
present in `release-keystore/` (gitignored, never commit — see
SIGNING.md), the release-signed APK. `./tests/run-tests.sh` runs the
pure-JVM preset/recommendation/share tests.

## Licence

MIT — see LICENSE. Copyright (c) 2026 GeniusX6 (Adhip Pandey).
