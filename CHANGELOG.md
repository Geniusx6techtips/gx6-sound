# Tune GX6 — changelog

Created by GeniusX6 (Adhip Pandey) — free, unlimited.

## v1.3.1 — 2026-12-30

F-Droid-ready build, same sound. One codebase, two distribution
flavours: `github` (this download — in-app updater unchanged) and
`fdroid` (updater compiled out, `INTERNET` and
`REQUEST_INSTALL_PACKAGES` removed, updates come from F-Droid).
Full code check for the main F-Droid submission: MIT, zero
third-party libraries, no tracking/ads/Google services, network
code only in the GitHub flavour's updater. Gradle wrapper added so
the Gradle build is the real, reproducible build. Settings and
presets are kept (same package, same signing key).

## v1.3.0 — 2026-12-30

Same app, new name: **Tune GX6** (was GX6 Sound). Same package
(`com.geniusx6.gx6sound`), same signing key, same repo and same
`GX6-Sound-vX.Y.Z.apk` updater asset, so updates install over
the top and saved settings/presets are kept.

Professional polish, same sound. Tune GX6 now follows the shared GX
design system on every screen — the equaliser, all 12 presets, your
custom presets, per-device profiles and the in-app updater work
exactly as before, and your saved settings are kept (same package,
same signing key).

- **GX design system throughout:** consistent top bar with a live
  GX6 ON / Bypassed status pill, bottom navigation, cards, buttons
  (one red primary action, quiet secondary actions, green means
  tuning is on), type scale and 4dp spacing grid. Status first,
  plain English, honest states.
- **Light + dark:** Settings → Appearance — System (follows your
  phone, the default), Light or Dark. Dialogs and system bars match
  the chosen palette; contrast follows the design system's WCAG AA
  token pairs in both themes.
- **Accessibility:** every touch target at least 48dp, section
  headings and selected states announced to screen readers, live
  status announcements, the EQ curve described in words (bass /
  midrange / treble), colour never the only signal, text never
  below 12sp.
- **Loading / empty / error states:** scanning shows a spinner with
  plain words and disables Rescan until the report lands; checking
  for updates shows "Checking…"; no custom presets yet is a proper
  empty state; a refused EQ and a bad import/backup explain what
  broke and what to do, and change nothing.
- **One-time tips:** a short tip card on Home — **Got it** dismisses
  it for good, **Show next time** hides it for this launch only.
  Settings → General → Show tips again brings it back.
- **Settings / About / licences tidy:** Appearance at the top,
  quieter secondary buttons for the guide, tips, licences and
  changelog; the same honest limits, disclaimer and open-source
  licences, easier to scan.
- **Subtle motion:** 120ms press feedback, 200ms tab fade-and-rise,
  tip card fades away — all switched off when the phone's
  reduce-motion / animator setting is off.
- No new permissions, no new third-party libraries, no audio-path
  changes. Internet is still used only to check GitHub for updates.

## v1.2.0 — 2026-12-29

In-app updates, the same way as the other GX6 apps: publish a GitHub
release and installed apps can find it, read the changelog and
install it without hunting for a download link. Your saved settings
and presets are kept across the update (same package, same signing
key).

- **Background update check:** on launch, at most once every 6 hours,
  GX6 Sound asks GitHub Releases for the latest version. Silent
  unless a newer version is out; never blocks EQ/audio. Offline and
  rate-limited checks back off quietly.
- **Update prompt:** new version + changelog summary from the
  release notes, **Download & install** or **Later** (Later is
  remembered for that version; a manual check always re-offers it).
  The download shows progress, can be cancelled, and only the exact
  `GX6-Sound-vX.Y.Z.apk` asset for that release is ever picked.
  Android then asks you to tap Install once — sideloaded apps can't
  install silently — including the one-time "allow from this source"
  OK, after which the install resumes without re-downloading.
- **Settings → Updates:** current version, manual **Check for
  updates** with plain-language results (up to date / offline /
  rate-limited / no APK attached yet), and **What's new / Changelog**
  (also in About).
- **Honest privacy change:** two permissions added — `INTERNET`
  (only to check GitHub for updates and download one you asked for)
  and `REQUEST_INSTALL_PACKAGES` (Android's install prompt). Seven
  permissions total. Still no tracking, analytics or account, and no
  audio, messages or contacts are ever scanned. README and the
  in-app privacy card say exactly this.
- No new third-party libraries (framework `HttpURLConnection` + a
  tiny built-in JSON parser; the Kotlin standard library, Apache-2.0,
  is bundled in the APK — see `THIRD-PARTY-LICENSES.md`); updater
  logic is pure Kotlin with JVM tests (version compare, exact-asset
  selection, release parsing, notes summary, changelog).
- **New GX6 family icon.** Same app, same settings — updates keep
  working.
- Independent/unofficial disclaimer and open-source licences added
  to the README and in-app Settings → About.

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
