# GX6 Sound — signing

Created by GeniusX6 (Adhip Pandey). Free and unlimited. Same process
as the other GX6 apps; each app gets its **own** keystore and alias —
never reuse another GX6 app's key for GX6 Sound.

`./build-apk.sh` always produces a debug-signed APK. When the owner's
private release keystore is present at
`release-keystore/gx6-sound-release.keystore` with
`release-keystore/keystore.properties`, it also produces the
release-signed APK users should install. That folder is gitignored —
**never commit the keystore or its password**, and never paste either
into chat, issues or logs.

**Backup rule:** copy the whole `release-keystore/` folder to two
offline places. If this key is lost, Android refuses updates signed
with a new key; if it leaks, anyone can sign fake "updates".

Sideloaded APKs can show a Play Protect warning even when
release-signed; that only fully goes away via Google Play/F-Droid
distribution and reputation. Never tell users the warning is "gone"
for a direct APK download.

## Release certificate (v1.0.0, 2026-12-27)

SHA-256: `03:A6:0F:6C:F1:8C:D6:3B:59:74:B0:B7:02:7B:3C:62:D7:CA:08:4E:69:21:3B:3F:53:73:91:B8:CD:81:A0:94`
