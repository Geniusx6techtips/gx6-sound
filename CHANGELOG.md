# GX6 Sound — changelog

Created by GeniusX6 (Adhip Pandey) — free, unlimited.

## v1.0.1 — 2026-12-27

Volume fix: "It's perfect but the volume is super low" (real S26
Ultra, v1.0.0). The compressor was staged far too hot — threshold
-21 dB, ratio 2.5, +1 dB makeup, limiter at -5 dB — crushing music
many dB below bypass.

- **Volume Boost slider (you decide):** prominent 0..+12 dB over
  stock with plain labels (Normal/Loud/Very loud/Max), default
  +5 dB on iPhone Warm. Persisted per output; loudness/preamp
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
- 12 free presets: iPhone Warm (default), iPhone Bass, iPhone Voice,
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
- Honest limits in app and README: exact iPhone sound needs iPhone
  hardware; some apps/OEMs bypass global effects.
