# Tune GX6 — releasing a new version

Created by GeniusX6 (Adhip Pandey). Free and unlimited.

This is the exact, repeatable release process. The in-app updater
(v1.2.0+) reads GitHub Releases, so the tag and asset names below are
not decoration — get them exactly right or installed apps will not
see (or will not pick) the update. The updater only accepts an asset
named exactly `GX6-Sound-vX.Y.Z.apk` whose version matches the tag.
That asset name, the repo slug (`gx6-sound`) and the package
(`com.geniusx6.gx6sound`) were deliberately kept through the
v1.3.0 rename to Tune GX6 — do not "fix" them to match the new
display name, or installed apps stop seeing updates.

**Signing key rule, first and always:** the release keystore lives
only in `release-keystore/` on the owner's machine (gitignored).
Never commit it, never upload it, never put it or its password in
GitHub Secrets, chat, issues or logs. Back the whole folder up in
two offline places (see `SIGNING.md`). If the key is lost, Android
refuses updates signed with a new key and every user must
uninstall/reinstall (and lose saved settings/presets unless they
backed them up).

Replace `X.Y.Z` with the new version (e.g. `1.3.0`) in every step.

## 1. Bump the version

Version name and code must match in both build files, and the code
must increase by 1 every release (Android refuses a lower/equal code
as an update):

- `build-apk.sh`: `VERSION_NAME="X.Y.Z"` and `VERSION_CODE=<old + 1>`
- `app/build.gradle.kts`: `versionName = "X.Y.Z"` and
  `versionCode = <old + 1>`
- `MainActivity.kt`: `FALLBACK_VERSION = "X.Y.Z"` (only used if
  PackageManager fails, but keep it in step). The version shown in
  Settings → Updates is read from the installed package, so there is
  no other in-app string to change.

## 2. Changelog (three places, keep them consistent)

- Add a `## vX.Y.Z — <date>` entry at the top of `CHANGELOG.md`,
  newest first.
- Add the same version at the top of `ChangelogInfo.ENTRIES` in
  `app/src/main/java/com/geniusx6/gx6sound/update/UpdateLogic.kt`
  (the in-app What's new / Changelog).
- Write `RELEASE-NOTES-vX.Y.Z.md`. Its first lines are the plain
  summary users see in the in-app update prompt, so start with a
  short plain-language summary, then detail.

## 3. Test, then build

```bash
./tests/run-tests.sh   # must end with 0 failures
./build-apk.sh
```

This produces the debug APK and, because the private release
keystore is present locally, the release-signed APK:

```
app/build/outputs/apk/release/gx6-sound-vX.Y.Z-release.apk
```

If it says "release keystore not present", stop — a debug-signed APK
must never be released; users could not update over it.

## 4. Verify the APK before it goes anywhere

Using `aapt2`/`apksigner` from the Android SDK build-tools (the same
ones `build-apk.sh` used):

```bash
aapt2 dump badging app/build/outputs/apk/release/gx6-sound-vX.Y.Z-release.apk | head -3
# package: name='com.geniusx6.gx6sound' versionCode='<new code>' versionName='X.Y.Z'
aapt2 dump permissions app/build/outputs/apk/release/gx6-sound-vX.Y.Z-release.apk
```

```bash
apksigner verify --verbose --print-certs \
  app/build/outputs/apk/release/gx6-sound-vX.Y.Z-release.apk
```

Check all of these:

- Verification succeeds (v2/v3 scheme true).
- The signer certificate SHA-256 digest is **identical** to the
  previous release APK and to the digest recorded in `SIGNING.md`.
  Same signer = Android accepts it as an update keeping user data
  (settings/presets survive). Different signer = stop, you signed
  with the wrong key.
- The permission list is exactly the seven in the README/privacy
  card (`INTERNET`, `REQUEST_INSTALL_PACKAGES`,
  `MODIFY_AUDIO_SETTINGS`, `FOREGROUND_SERVICE`,
  `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `POST_NOTIFICATIONS`,
  `RECEIVE_BOOT_COMPLETED`) — nothing extra crept in.

## 5. Name the release asset and checksum it

The updater accepts only an asset named exactly
`GX6-Sound-vX.Y.Z.apk`:

```bash
cp app/build/outputs/apk/release/gx6-sound-vX.Y.Z-release.apk GX6-Sound-vX.Y.Z.apk
sha256sum GX6-Sound-vX.Y.Z.apk
```

Append that line to `SHA256SUMS.txt` (keep the previous lines; the
filename on the new line must be the asset name
`GX6-Sound-vX.Y.Z.apk` so users can verify the file they actually
downloaded):

```bash
sha256sum GX6-Sound-vX.Y.Z.apk >> SHA256SUMS.txt
```

## 6. Push the source

Commit and push the source changes (version bump, changelog,
release notes, `SHA256SUMS.txt`, code, docs) to
`Geniusx6techtips/gx6-sound`. Confirm `release-keystore/` is still
gitignored and nothing secret is in the commit:

```bash
git status
git check-ignore release-keystore/gx6-sound-release.keystore
```

Note: binary files (launcher PNGs, `demo/icon-sheet.png`) cannot go
through a text snapshot push — if they changed, upload them
separately and say so; never silently drop them.

## 7. Create the GitHub release

Tag must be `vX.Y.Z` (the updater parses the version from the tag),
title `Tune GX6 vX.Y.Z`, and attach exactly these two files:
`GX6-Sound-vX.Y.Z.apk` and `SHA256SUMS.txt`. The release-notes body
(from `RELEASE-NOTES-vX.Y.Z.md`) is what users see summarised in the
update prompt.

With the GitHub CLI:

```bash
gh release create vX.Y.Z GX6-Sound-vX.Y.Z.apk SHA256SUMS.txt \
  --title "Tune GX6 vX.Y.Z" \
  --notes-file RELEASE-NOTES-vX.Y.Z.md
```

(Or use the GitHub web UI: Releases → Draft a new release → tag
`vX.Y.Z` → attach the same two files → Publish.) Never attach the
keystore or `keystore.properties`, and never add them to GitHub
Secrets — releases are built and signed locally, on purpose.

## 8. Verify what users and the updater will see

```bash
curl -s https://api.github.com/repos/Geniusx6techtips/gx6-sound/releases/latest \
  | grep -E '"tag_name"|"name": "GX6-Sound|"browser_download_url"'
```

- `tag_name` is `vX.Y.Z`.
- The assets include `GX6-Sound-vX.Y.Z.apk` and `SHA256SUMS.txt` with
  `browser_download_url`s under `releases/download/vX.Y.Z/`.

Then download the published asset the way a user would and verify
its checksum against the published sums:

```bash
curl -L -O https://github.com/Geniusx6techtips/gx6-sound/releases/download/vX.Y.Z/GX6-Sound-vX.Y.Z.apk
curl -L -O https://github.com/Geniusx6techtips/gx6-sound/releases/download/vX.Y.Z/SHA256SUMS.txt
sha256sum -c SHA256SUMS.txt --ignore-missing
# GX6-Sound-vX.Y.Z.apk: OK
```

Finally, on a phone with the previous version installed:
Settings → Updates → Check for updates should offer X.Y.Z, download
it, and Android's installer should accept it as an update (saved
settings and presets kept). That one-tap Install prompt is expected
— sideloaded apps cannot install silently.

Done. The download page users are sent to is always:
https://github.com/Geniusx6techtips/gx6-sound/releases/latest
