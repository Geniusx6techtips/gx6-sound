# GX6 Sound — changelog

Created by GeniusX6 (Adhip Pandey) — free, unlimited.

## v1.1.0 — 2026-12-27

Modern tabs, privacy-minimal scan, and fixes for the complaints that
plague equaliser apps. Presets renamed: GX Signature Warm / Bass /
Voice (same curves and gains; saved settings migrate automatically).

- **Bottom-nav tabs:** Home (power/A-B, Volume Boost, live speaker
  protection, current output, recommendation), Presets (grid, custom
  save, import/export), Equaliser (curve graph, band sliders,
  bass/width/balance/compressor advanced), Scan (phone/speaker
  report, recommendation, rescan, privacy card), Settings (privacy,
  backup/restore, hearing safety, about). Modern GX dark design,
  state preserved across tabs, accessibility labels, large-text
  safe, first-run 3-step guide.
- **Privacy-minimal scan:** only model, Android version, audio
  outputs/speakers, EQ bands and effect support. Permissions cut to
  five (vibrate dropped — it was never used); no internet, contacts,
  messages, location, photos or Bluetooth permission. Privacy card
  in Scan and Settings says exactly what is scanned.
- **Effects dying:** restart on boot and after app update, plus a
  watchdog (60-second check + playback callback, no busy polling)
  that re-attaches effects an OEM dropped.
- **Per-device profiles:** Bluetooth/wired/USB devices each recall
  their own tuning automatically, keyed by type + device id only.
- **Backup/restore:** every setting and custom preset as one
  shareable text block, strictly validated on restore — presets
  survive updates and new phones.
- **Hearing safety:** warning at high boost + optional max-boost
  cap in Settings, enforced on every output.
- **Quick Settings tile + home-screen widget** toggles; notification
  controls kept. Gaming low-latency option forces width/virtualizer
  off on the Gaming preset. Double-processing guidance card with a
  deep link to Android sound settings.
- Honest limits kept: exact flagship sound needs that flagship's
  hardware; some apps bypass global effects (advanced ADB per-app
  mode is roadmap, not in this version).

## v1.0.1 — 2026-12-27

Volume fix: "It's perfect but the volume is super low" (real S26
Ultra, v1.0.0). The compressor was staged far too hot — threshold
-21 dB, ratio 2.5, +1 dB makeup, limiter at -5 dB — crushing music
many dB below bypass.

- **Volume Boost slider (you decide):** prominent 0..+12 dB over
  stock with plain labels (Normal/Loud/Very loud/Max), default
  +5 dB on GX Signature Warm. Persisted per output; loudness/preamp
  advanced sliders synced both ways.
- **Re-staged gain:** gentle glue compression (strength 50:
  threshold -11.5 dB, ratio 1.7, makeup +1.25 dB) and a
  peak-catcher limiter (-1.5 dB, ratio 12, +0.5 dB post gain), so
  GX6 on is equal or slightly louder than bypass, clean.
- **Speaker protection:** scales smoothly with phone media volume
  AND chosen boost — eases bass boost + lowest EQ bands, tightens
  limiter threshold/ratio and caps effective gain as combined level
  rises; full bass/boost at low/mid volume. Live plain-words state
  in the UI (Light/Medium/Strong); gentler curve for
  headphones/Bluetooth. Honest limit: greatly reduces distortion
  risk, cannot guarantee zero distortion at max boost + max volume
  on every phone/song.
- **Upgrade migration:** saved v1.0.0 profiles (per-output and
  custom) automatically get the new gain defaults on first launch,
  keeping preset choice, EQ curve, bass/width and balance.
- 256 pure-JVM checks (gain staging, protection monotonicity/
  smoothness/caps, migration), all passing.

## v1.0.0 — 2026-12-27

First release.

- Phone scan on first launch + Rescan: model, Android version,
  speaker stereo/mono, outputs with channels/sample rates, native
  sample rate, EQ band layout, supported effects — "Your phone" card.
- Smart recommendation from the scan with a plain-English reason and
  one-tap Apply Recommended (Samsung flagship stereo, mono speaker,
  headphones/Bluetooth and unknown-output tunings).
- 12 free presets: GX Signature Warm (default), GX Signature Bass, GX Signature Voice,
  Movie / Cinema, Music Live, Podcast / Voice, Gaming, Bass Head,
  Treble Clarity, Night, Car, Flat.
- Unlimited named custom presets; export/import as shareable JSON text.
- Deep control: per-band EQ sliders + live curve graph, bass boost,
  width/virtualizer, loudness, preamp, balance L/R, compressor/limiter
  toggle + strength, volume-linked bass easing near max volume.
- Global-session audio effects (Equalizer, BassBoost, Virtualizer,
  LoudnessEnhancer, DynamicsProcessing) with honest attached-status.
- Per-output profiles (speaker/wired/Bluetooth/USB), big A/B bypass,
  built-in test-sound loop, foreground service with notification
  controls, restart on boot.
- Honest limits in app and README: exact flagship sound needs that
  flagship's hardware; some apps/OEMs bypass global effects.
