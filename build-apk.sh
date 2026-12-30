#!/usr/bin/env bash
# Tune GX6 — Android APK build without Gradle/Android Studio.
# Copyright (c) 2026 GeniusX6 (Adhip Pandey) — free, unlimited
# Needs: JDK 17, Kotlin compiler, Android SDK platform 34 + build-tools 34.
# Env: JAVA_HOME, KOTLINC_HOME (or kotlinc on PATH), ANDROID_SDK_ROOT.
#
# Always builds a debug-signed APK. If the private release keystore is
# present (release-keystore/, gitignored, never commit — see SIGNING.md)
# it also produces the release-signed APK users should install.
set -euo pipefail
cd "$(dirname "$0")"
# Default to the shared workspace toolchains when env is not set, so a
# plain ./build-apk.sh works in this workspace; env always wins.
TOOLCHAINS="$(cd .. 2>/dev/null && pwd)/.toolchains"
: "${ANDROID_SDK_ROOT:=$TOOLCHAINS/android-sdk}"
: "${JAVA_HOME:=$TOOLCHAINS/jdk-17.0.21.1+2}"
: "${KOTLINC:=$TOOLCHAINS/kotlinc/bin/kotlinc}"
export ANDROID_SDK_ROOT JAVA_HOME KOTLINC
# d8/apksigner/keytool need java on PATH; honour JAVA_HOME when given.
if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/java" ]; then
  PATH="$JAVA_HOME/bin:$PATH"; export PATH
fi
VERSION_CODE=6
VERSION_NAME="1.3.1"
BT="$ANDROID_SDK_ROOT/build-tools/34.0.0"
ANDROID_JAR="$ANDROID_SDK_ROOT/platforms/android-34/android.jar"
KOTLINC="${KOTLINC:-kotlinc}"
OUT="app/build/outputs/apk/debug"
OUT_RELEASE="app/build/outputs/apk/release"
WORK="app/build/manual"
mkdir -p "$OUT" "$OUT_RELEASE" "$WORK/res" "$WORK/classes" "$WORK/dex"

echo "== resources =="
"$BT/aapt2" compile --dir app/src/main/res -o "$WORK/res.zip"
sed 's|<manifest |<manifest package="com.geniusx6.gx6sound" |' \
  app/src/main/AndroidManifest.xml > "$WORK/AndroidManifest.xml"
"$BT/aapt2" link -o "$WORK/unsigned.apk" -I "$ANDROID_JAR" \
  --manifest "$WORK/AndroidManifest.xml" \
  --java "$WORK/gen" --min-sdk-version 26 --target-sdk-version 34 \
  --version-code "$VERSION_CODE" --version-name "$VERSION_NAME" "$WORK/res.zip"

echo "== kotlin =="
# Manual build is the "github" flavour (updater on). Generate the
# BuildConfig the Gradle build would generate, and compile the
# github-flavour updater sources alongside main.
mkdir -p "$WORK/gen/com/geniusx6/gx6sound"
cat > "$WORK/gen/com/geniusx6/gx6sound/BuildConfig.java" <<EOF
package com.geniusx6.gx6sound;
public final class BuildConfig {
    public static final boolean DEBUG = false;
    public static final String APPLICATION_ID = "com.geniusx6.gx6sound";
    public static final String BUILD_TYPE = "release";
    public static final String FLAVOR = "github";
    public static final int VERSION_CODE = $VERSION_CODE;
    public static final String VERSION_NAME = "$VERSION_NAME";
    public static final boolean SELF_UPDATE_ENABLED = true;
}
EOF
find app/src/main/java app/src/github/java "$WORK/gen" -name '*.kt' -o -name '*.java' > "$WORK/sources.txt"
"$KOTLINC" @"$WORK/sources.txt" -cp "$ANDROID_JAR" -d "$WORK/classes.jar"

echo "== dex =="
"$BT/d8" --lib "$ANDROID_JAR" --min-api 26 --output "$WORK/dex" "$WORK/classes.jar" \
  "$(dirname "$(dirname "$(readlink -f "$(command -v "$KOTLINC" || echo "$KOTLINC")")")")/lib/kotlin-stdlib.jar" 2>/dev/null \
  || "$BT/d8" --lib "$ANDROID_JAR" --min-api 26 --output "$WORK/dex" "$WORK/classes.jar" \
       "${KOTLIN_STDLIB:?set KOTLIN_STDLIB to kotlin-stdlib.jar}"

echo "== package =="
cp "$WORK/unsigned.apk" "$WORK/packaged.apk"
(cd "$WORK/dex" && zip -q ../packaged.apk classes.dex)
"$BT/zipalign" -f 4 "$WORK/packaged.apk" "$WORK/aligned.apk"

echo "== sign (debug key) =="
KS="$WORK/debug.keystore"
if [ ! -f "$KS" ]; then
  keytool -genkeypair -keystore "$KS" -storepass android -keypass android \
    -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=GeniusX6 (Adhip Pandey), O=Tune GX6, C=AU" >/dev/null 2>&1
fi
"$BT/apksigner" sign --ks "$KS" --ks-pass pass:android --key-pass pass:android \
  --out "$OUT/app-debug.apk" "$WORK/aligned.apk"
"$BT/apksigner" verify --verbose "$OUT/app-debug.apk" | head -5 || true
"$BT/aapt2" dump badging "$OUT/app-debug.apk" | head -8 || true
ls -lh "$OUT/app-debug.apk"; sha256sum "$OUT/app-debug.apk"

# Release signing: only when the owner's private keystore is present.
# The password is read from keystore.properties and never printed.
REL_KS="release-keystore/gx6-sound-release.keystore"
REL_PROPS="release-keystore/keystore.properties"
if [ -f "$REL_KS" ] && [ -f "$REL_PROPS" ]; then
  echo "== sign (RELEASE key) =="
  prop() { sed -n "s/^$1=//p" "$REL_PROPS" | head -1 | tr -d '\r'; }
  PASS="$(prop keystore_password)"
  [ -n "$PASS" ] || PASS="$(prop storePassword)"
  [ -n "$PASS" ] || PASS="$(prop password)"
  ALIAS="$(prop key_alias)"
  [ -n "$ALIAS" ] || ALIAS="$(prop keyAlias)"
  [ -n "$ALIAS" ] || ALIAS="gx6sound"
  KEY_PASS="$(prop key_password)"
  [ -n "$KEY_PASS" ] || KEY_PASS="$PASS"
  if [ -z "$PASS" ]; then
    echo "release keystore present but no password found in $REL_PROPS" >&2
    exit 1
  fi
  REL_APK="$OUT_RELEASE/gx6-sound-v$VERSION_NAME-release.apk"
  "$BT/apksigner" sign --ks "$REL_KS" --ks-pass "pass:$PASS" \
    --key-pass "pass:$KEY_PASS" --ks-key-alias "$ALIAS" \
    --out "$REL_APK" "$WORK/aligned.apk"
  unset PASS KEY_PASS
  "$BT/apksigner" verify --verbose --print-certs "$REL_APK" | head -12
  "$BT/aapt2" dump badging "$REL_APK" | head -8 || true
  ls -lh "$REL_APK"; sha256sum "$REL_APK"
else
  echo "== release keystore not present; debug-signed APK only =="
  echo "   (see SIGNING.md — release key is private and never committed)"
fi
