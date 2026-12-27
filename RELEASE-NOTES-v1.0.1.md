# GX6 Sound v1.0.1 — volume fix

Created by GeniusX6 (Adhip Pandey) — free, unlimited. No account, no ads, no tiers.

**Fixed: volume super low.** v1.0.0's compressor was staged far too
strong (threshold -21 dB, limiter at -5 dB), crushing music many dB
below bypass at the same phone volume. Sorry about that — this
release re-stages the gain properly.

## What's new

- **Volume Boost — you decide.** Prominent slider, 0 to +12 dB over
  stock with plain labels (Normal / Loud / Very loud / Max). Default
  +5 dB, so GX6 Sound is equal or slightly louder than bypass, never
  quieter. Saved separately for speaker, headphones and Bluetooth.
  The loudness/preamp sliders remain as advanced controls, synced.
- **Speaker protection.** Scales smoothly with both your phone volume
  and your chosen boost: full bass and full boost at low/mid volume;
  as combined level rises it eases bass, tightens the limiter and
  caps effective gain so the speaker doesn't distort. The app shows
  the live state in plain words (Light / Medium / Strong).
  Headphones/Bluetooth get a gentler curve.
- **Gentle compression, peak-catcher limiter** instead of the v1.0.0
  crush, with makeup gain paid back.
- **Automatic upgrade fix:** your saved v1.0.0 settings get the new
  gain defaults on first launch — preset, EQ curve and custom
  presets are kept. Just install over the top.

Everything from v1.0.0 is still here: phone scan + smart
recommendation, 12 free presets (GX Signature Warm default), unlimited
custom presets with export/import, per-band EQ + live curve, bass,
width, balance, A/B bypass, test sound, per-output profiles.

## Install / upgrade

Download `GX6-Sound-v1.0.1.apk` below and install over v1.0.0 (same
signing key — no uninstall needed). Verify with `SHA256SUMS.txt`.
For best results turn off Samsung Dolby Atmos and Samsung's own
equaliser so they don't double-process.

## Honest limits

- Exact flagship sound needs that flagship's hardware — different
  speakers, amplifier and private tuning. This is the closest
  tuning Android allows.
- Speaker protection greatly reduces distortion risk, but cannot
  guarantee zero distortion on every phone and song at max boost +
  max volume.
- System-wide effects can be bypassed by some apps or overridden by
  some phone makers' audio processing. The app shows honestly which
  effects actually attached on your phone.
