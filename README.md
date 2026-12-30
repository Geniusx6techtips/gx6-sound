# Tune GX6

![Tune GX6 icon](demo/icon-sheet.png)

Premium flagship-style warm tuning for Android speakers — built to be
the best free equaliser app, with every feature unlocked for everyone.

**Same app, new name: Tune GX6 was GX6 Sound.** Same package
(`com.geniusx6.gx6sound`), same signing key, same repo and same
`GX6-Sound-vX.Y.Z.apk` download asset — updating keeps your
settings and presets; nothing to reinstall.

**Created by GeniusX6 (Adhip Pandey) — free, unlimited.** No account,
no ads, no subscriptions, no feature locks, no tracking. Internet is
used only to check GitHub for updates (see Privacy below).

> Tune GX6 by GeniusX6 (Adhip Pandey) is an independent, unofficial app. It is not affiliated with, endorsed by, or sponsored by Apple, Google, Samsung, or Dolby Laboratories. All product and company names are trademarks of their respective owners and are used only to describe compatibility.

## Honest promise

Tune GX6 tunes your phone toward the *character* of premium flagship
sound — warm, full bass, smooth treble. Exact flagship sound needs
that flagship's hardware: the speaker drivers, enclosure and amplifier
are different on every phone, and no app can change physics. Closer
in character, honestly — not identical, and we will never claim
otherwise.

## Professional polish (v1.3.0)

The shared GX design system on every screen: consistent top bar with
live status, bottom navigation, cards, buttons, type and spacing;
**light + dark** appearance (Settings → Appearance — System, Light
or Dark); 48dp minimum touch targets and screen-reader headings,
selected states and live status; honest loading, empty and error
states; a one-time Home tip card (**Got it** / **Show next time**);
tidier Settings, About and licences; subtle animations that respect
reduce-motion. Same sound — the equaliser, presets and updater are
unchanged, and your settings are kept.

## Modern tabbed app + in-app updates (v1.2.0)

- **Home** — big power/A-B bypass, Volume Boost, live speaker
  protection state, current output, recommendation, test sound,
  double-processing guidance with a deep link to Android sound
  settings.
- **Presets** — grid of all 12 presets, unlimited custom presets,
  import/export as shareable text.
- **Equaliser** — live curve graph, per-band sliders, and advanced
  bass / width / balance / compressor controls.
- **Scan** — phone/speaker report, recommendation, rescan, and the
  privacy card.
- **Settings** — privacy, backup/restore, hearing safety, updates
  (Check for updates + What's new / Changelog), about.

**In-app updates (v1.2.0):** Tune GX6 checks GitHub Releases in the
background at most once every 6 hours (never blocking your music)
and prompts with the new version and changelog summary when one is
out — **Download & install** or **Later**. Settings → Updates has a
manual **Check for updates** (shows your current version) and the
in-app changelog. The update downloads inside the app, then Android
asks you to tap Install once (sideloaded apps can't install
silently). Same package and signing key, so your saved settings and
presets are kept. Offline or rate-limited checks fail quietly in the
background and say so plainly on a manual check.

State is preserved across tabs, labels are accessibility-friendly,
and a 3-step guide runs on first launch (replayable in Settings).

## Privacy-minimal scan

The scan reads **only** what tuning needs: phone model, Android
version, audio outputs/speakers, EQ bands, and which audio effects
your phone supports. It never reads messages, contacts, photos,
location or files, and your audio is never scanned or sent anywhere.
The app declares seven permissions (`INTERNET`,
`REQUEST_INSTALL_PACKAGES`, `MODIFY_AUDIO_SETTINGS`,
`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`,
`POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`). Internet is used
**only** to check GitHub Releases for a newer Tune GX6 release and download
it if you tap Download & install; `REQUEST_INSTALL_PACKAGES` lets
Android show its install prompt for that download (you still tap
Install once, and can revoke it in Android Settings). No account, no
ads, no tracking or analytics.

## What it does

- **Smart recommendation.** From the scan it recommends a tuning and
  explains why in plain words — a flagship with stereo speakers gets
  the full GX Signature Warm curve; a mono speaker gets clarity with
  gentle bass; headphones/Bluetooth get the fuller, wider curve. One
  tap on **Apply Recommended**.
- **12 free presets:** GX Signature Warm, GX Signature Bass,
  GX Signature Voice, Movie / Cinema, Music Live, Podcast / Voice,
  Gaming, Bass Head, Treble Clarity, Night, Car, Flat.
- **Unlimited custom presets** with your own names, plus
  **export/import as shareable JSON text**.
- **Backup/restore everything** — all settings, per-output and
  per-device profiles, and custom presets in one shareable text
  block, strictly validated on restore. Presets survive updates and
  new phones.
- **Volume Boost — you decide:** 0 to +12 dB over stock with plain
  labels (Normal / Loud / Very loud / Max), default +5 dB so GX6
  Sound is equal or slightly louder than bypass, never quieter.
  Saved per output/device. **Hearing safety:** warning at high boost
  plus an optional max-boost cap in Settings, enforced everywhere.
- **Speaker protection:** scales smoothly with BOTH phone media
  volume and your chosen boost. At low/mid volume you get full bass
  and full boost; as combined level rises it eases bass boost and
  the lowest EQ bands, tightens the limiter and caps effective gain
  so the speaker doesn't distort. Live plain-words state
  (Light / Medium / Strong). Headphones/Bluetooth get a gentler
  curve — your boost stays yours, the limiter only catches clipping.
- **Deep control:** per-band EQ sliders with dB readouts and a live
  curve graph, bass boost, width/virtualizer, loudness, preamp,
  stereo balance L/R, compressor/limiter toggle + strength
  (DynamicsProcessing), and a **Gaming low-latency** option that
  forces width/virtualizer off on the Gaming preset.
- **Per-device profiles:** speaker, wired, Bluetooth and USB each
  remember their own tuning, and individual Bluetooth/wired/USB
  devices recall theirs automatically (keyed by type + device id
  only — no Bluetooth permission, no device names read).
- **Effects that stay alive:** restart on boot and after app update,
  plus a watchdog (60-second check + playback callback, no busy
  polling) that re-attaches effects an OEM dropped. Volume and
  routing are event-driven, so battery cost stays tiny.
- **Quick Settings tile + home-screen widget** one-tap toggles, a
  foreground service with notification controls, and a built-in warm
  test-sound loop for A/B comparing without another app.

## How it works

Effects attach to Android's global audio session (session 0) using
`android.media.audiofx`: Equalizer, BassBoost, Virtualizer,
LoudnessEnhancer and DynamicsProcessing (3-band compressor + limiter,
preamp and per-channel balance gains). Preset curves are defined on
nine reference frequencies (63 Hz – 16 kHz) and interpolated on a
log-frequency axis onto your phone's real EQ bands.

The default **GX Signature Warm** curve: 63 Hz +3, 125 +3, 250 +2,
500 0, 1 kHz 0, 2 kHz −1, 4 kHz −2, 8 kHz −1, 16 kHz +1 dB — full
low end, warm mids, treble smoothed instead of harsh.

## Honest limits

- **Exact flagship sound is impossible** without that flagship's
  hardware (above).
- Some phones/OEM builds refuse or ignore global audio effects, and
  some apps use their own audio path that bypasses the global mix.
  Tune GX6 shows on Home which effects actually attached instead of
  pretending. An advanced per-app mode via ADB is on the roadmap —
  it is not in this version.
- Turn **off** your phone maker's own sound effects (e.g. Dolby
  Atmos and the built-in equaliser) — two tunings stacked fight each
  other. Home has a button straight to Android sound settings.
- Bass boost on a small speaker can distort near max volume.
  Speaker protection greatly reduces that risk, but cannot guarantee
  zero distortion on every phone and song at max boost + max volume
  — physics still wins at the extreme.

## Download / install / update

Latest release: https://github.com/Geniusx6techtips/gx6-sound/releases/latest

1. Download `GX6-Sound-v1.3.0.apk` (or newer) and verify it against
   `SHA256SUMS.txt` from the same release. Upgrading from v1.0.x /
   v1.1.0: install over the top — same signing key, and your saved
   settings/presets are kept. From v1.2.0 on, updates can also
   arrive in-app (above) — the manual download always works too.
2. Tap it and allow "install unknown apps" for your browser/files app
   if Android asks. Sideloaded apps can show a Play Protect warning —
   that is normal for direct APKs; choose *More details → Install
   anyway* only if you got the file from GeniusX6.
3. Open Tune GX6, allow notifications (for the on/off control), read
   your phone scan, tap **Apply Recommended**.
4. Turn off the phone maker's own sound effects (above), play music,
   and flip the big A/B switch to hear the difference.

Android 8.0+ (API 26+). Package `com.geniusx6.gx6sound`.

## Build

Native Kotlin with no third-party libraries; the Kotlin standard
library (Apache-2.0 — see `THIRD-PARTY-LICENSES.md`) is bundled in
the APK. `./build-apk.sh` builds a
debug-signed APK and, when the owner's private release keystore is
present in `release-keystore/` (gitignored, never commit — see
SIGNING.md), the release-signed APK. `./tests/run-tests.sh` runs the
pure-JVM preset/recommendation/share/backup/privacy/tab/updater
tests. Publishing a new version (so installed apps see it in-app):
see `RELEASING.md`.

## Licence

MIT — see LICENSE. Copyright (c) 2026 GeniusX6 (Adhip Pandey).
Third-party notices (Kotlin standard library, Apache-2.0; icon/font
notes) are in `THIRD-PARTY-LICENSES.md`, and in the app under
Settings → About → Open-source licences.

## Trademarks / disclaimer

Tune GX6 by GeniusX6 (Adhip Pandey) is an independent, unofficial app. It is not affiliated with, endorsed by, or sponsored by Apple, Google, Samsung, or Dolby Laboratories. All product and company names are trademarks of their respective owners and are used only to describe compatibility.

Apple and iPhone are trademarks of Apple Inc., registered in the U.S. and other countries and regions. Android is a trademark of Google LLC. Samsung and Galaxy are trademarks of Samsung Electronics. Dolby and Dolby Atmos are trademarks of Dolby Laboratories. References to other products (for example, guidance to turn off a phone maker's own sound effects) are descriptive only and do not imply affiliation or endorsement.

Name protection is separate from the code licence: MIT grants rights to the *code*, not to the *name*. "Tune GX6" (formerly "GX6 Sound") and the GeniusX6 name identify this project and its official releases; forks and commercial redistributions must not present themselves as Tune GX6 / GX6 Sound or imply endorsement by GeniusX6 (Adhip Pandey).

## F-Droid build (v1.3.1+)

Tune GX6 ships in two flavours from this one codebase:

- **github** — the APK on GitHub Releases / the GX6 F-Droid repo.
  In-app updater on (checks GitHub Releases, downloads the update).
- **fdroid** — for the main F-Droid repo. The self-updater is
  compiled out (`app/src/fdroid/` stubs contain no network code),
  and `INTERNET` + `REQUEST_INSTALL_PACKAGES` are removed in the
  fdroid manifest overlay. Updates come from F-Droid itself. The
  app works fully offline either way.

Build the F-Droid flavour with `./gradlew assembleFdroidRelease`.

**Signing split:** the GitHub APK is signed with the developer key
of GeniusX6 (Adhip Pandey); the main F-Droid repo builds from this
source and signs with an F-Droid-held key. Android treats the two
as different signers, so switching between the GitHub build and
the F-Droid build means uninstall + reinstall (export your presets
first with backup/restore). Within either channel, updates install
in place and keep your settings.
