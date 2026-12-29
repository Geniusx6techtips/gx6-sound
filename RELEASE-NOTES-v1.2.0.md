# GX6 Sound v1.2.0 — in-app updates

Created by GeniusX6 (Adhip Pandey) — free, unlimited. No account,
no ads, no tiers, every feature unlocked.

> GX6 Sound by GeniusX6 (Adhip Pandey) is an independent, unofficial app. It is not affiliated with, endorsed by, or sponsored by Apple, Google, Samsung, or Dolby Laboratories. All product and company names are trademarks of their respective owners and are used only to describe compatibility.

- **In-app updates:** GX6 Sound checks GitHub in the background and
  can download and install updates inside the app.
- **Settings → Updates:** manual Check for updates + What's new /
  Changelog, with your current version shown.
- **Your settings and presets are kept** across the update.
- Internet is used only to check GitHub for updates — no tracking,
  no analytics, no account.
- **New GX6 family icon.** Same app, same settings — updates keep
  working.

## What's new

- **Background update check:** on launch, at most once every 6
  hours, GX6 Sound asks GitHub Releases for the latest version.
  Silent unless a newer version is out, and it never blocks your
  music or the equaliser. Offline and rate-limited checks back off
  quietly.
- **Update prompt:** shows the new version and a changelog summary
  from the release notes, with **Download & install** or **Later**
  (Later is remembered for that version; a manual check always
  re-offers it). The download shows progress, can be cancelled, and
  only the exact `GX6-Sound-vX.Y.Z.apk` for that release is ever
  picked. Android then asks you to tap Install once — sideloaded
  apps can't install silently — including the one-time "allow from
  this source" OK, after which the install resumes without
  re-downloading.
- **Settings → Updates:** your current version, manual **Check for
  updates** with plain-language results (up to date / offline /
  rate-limited / no APK attached yet), and **What's new /
  Changelog** (also in About).
- **Honest privacy change:** two permissions added — `INTERNET`
  (only to check GitHub for updates and download one you asked for)
  and `REQUEST_INSTALL_PACKAGES` (Android's install prompt). Seven
  permissions total. Still no tracking, analytics or account, and no
  audio, messages or contacts are ever scanned.
- No new third-party libraries; the updater is framework-only with
  its logic unit-tested. The Kotlin standard library (Apache-2.0) is
  bundled in the APK — see `THIRD-PARTY-LICENSES.md` in the repo and
  Settings → About → Open-source licences in the app.

Everything from before is still here: modern tabs, Volume Boost
0..+12 dB (you decide, default +5), speaker protection, 12 free
presets, unlimited custom presets, per-band EQ + live curve,
per-device profiles, backup/restore, hearing-safety cap, Quick
Settings tile and widget.

## Install / upgrade

Download `GX6-Sound-v1.2.0.apk` below and install over v1.0.x /
v1.1.0 (same signing key — no uninstall needed, saved settings and
presets kept). Verify with `SHA256SUMS.txt`. From this version on,
future updates can arrive in-app: Settings → Updates → Check for
updates. For best results turn off your phone maker's own sound
effects (e.g. Dolby Atmos and the built-in equaliser) so they don't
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
- Updates need internet to check GitHub, and Android always asks
  you to tap Install once — no app installed outside Google Play
  can update silently.

## Trademarks / disclaimer

GX6 Sound by GeniusX6 (Adhip Pandey) is an independent, unofficial app. It is not affiliated with, endorsed by, or sponsored by Apple, Google, Samsung, or Dolby Laboratories. All product and company names are trademarks of their respective owners and are used only to describe compatibility.

Apple and iPhone are trademarks of Apple Inc., registered in the U.S. and other countries and regions. Android is a trademark of Google LLC. Samsung and Galaxy are trademarks of Samsung Electronics. Dolby and Dolby Atmos are trademarks of Dolby Laboratories. References to other products (for example, guidance to turn off a phone maker's own sound effects) are descriptive only and do not imply affiliation or endorsement.

Name protection is separate from the code licence: MIT grants rights to the *code*, not to the *name*. "GX6 Sound" and the GeniusX6 name identify this project and its official releases; forks and commercial redistributions must not present themselves as GX6 Sound or imply endorsement by GeniusX6 (Adhip Pandey).
