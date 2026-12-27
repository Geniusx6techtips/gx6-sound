# GX6 Sound v1.1.0 — modern tabs, privacy-minimal scan

Created by GeniusX6 (Adhip Pandey) — free, unlimited. No account,
no ads, no tiers, every feature unlocked.

Premium flagship-style warm tuning for Android, now in a modern
tabbed app — and a round of fixes for the complaints that plague
equaliser apps.

## What's new

- **Bottom-nav tabs:** Home (power/A-B, Volume Boost, live speaker
  protection, current output, recommendation), Presets (grid,
  custom save, import/export), Equaliser (curve graph, band sliders,
  bass/width/balance/compressor advanced), Scan (phone/speaker
  report, recommendation, rescan, privacy card), Settings (privacy,
  backup/restore, hearing safety, about). State preserved across
  tabs, accessibility labels, large-text safe, first-run 3-step
  guide.
- **Presets renamed:** GX Signature Warm / Bass / Voice — same
  curves and gains as before. Your saved settings and custom presets
  migrate automatically; install over v1.0.x and everything is kept.
- **Privacy-minimal scan:** only model, Android version, audio
  outputs/speakers, EQ bands and effect support. Never messages,
  contacts, photos or location. Five permissions total, no internet
  permission at all — nothing leaves your phone. Privacy card in
  Scan and Settings.
- **Effects stay alive:** restart on boot and after app update, plus
  a watchdog that re-attaches effects your phone dropped (no busy
  polling — battery stays tiny).
- **Per-device profiles:** each Bluetooth/wired/USB device recalls
  its own tuning automatically.
- **Backup/restore:** every setting and preset in one shareable text
  block — survive updates and new phones.
- **Hearing safety:** warning at high boost + optional max-boost
  cap in Settings.
- **Quick Settings tile + home-screen widget** toggles; notification
  controls kept. Gaming low-latency option (width off on Gaming).
  Double-processing guidance with a button to Android sound settings.

Everything from before is still here: Volume Boost 0..+12 dB (you
decide, default +5), speaker protection scaling with phone volume
and boost, 12 free presets, unlimited custom presets, per-band EQ +
live curve, bass, width, balance, A/B bypass, test sound.

## Install / upgrade

Download `GX6-Sound-v1.1.0.apk` below and install over v1.0.x (same
signing key — no uninstall needed). Verify with `SHA256SUMS.txt`.
For best results turn off your phone maker's own sound effects
(e.g. Dolby Atmos and the built-in equaliser) so they don't
double-process — Home has a button straight to sound settings.

## Honest limits

- Exact flagship sound needs that flagship's hardware — different
  speakers, amplifier and private tuning. This tunes the character
  toward premium flagship-style warmth; it cannot change physics.
- Speaker protection greatly reduces distortion risk, but cannot
  guarantee zero distortion at max boost + max volume on every
  phone and song.
- System-wide effects can be bypassed by some apps or overridden by
  some phone makers' audio processing. The app shows honestly which
  effects actually attached. An advanced per-app mode via ADB is on
  the roadmap — not in this version, and we won't pretend otherwise.
