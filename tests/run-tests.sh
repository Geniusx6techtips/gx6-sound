#!/usr/bin/env bash
# GX6 Sound — run the pure-JVM preset/privacy/updater tests.
# Copyright (c) 2026 GeniusX6 (Adhip Pandey) — MIT licence
#
# Uses the workspace toolchains when present; override with
# JAVA_HOME / KOTLINC environment variables on other machines.
set -euo pipefail
cd "$(dirname "$0")/.."

JAVA_HOME="${JAVA_HOME:-$HOME/workspace/.toolchains/jdk-17.0.21.1+2}"
KOTLINC="${KOTLINC:-$HOME/workspace/.toolchains/kotlinc/bin/kotlinc}"
export JAVA_HOME
export PATH="$JAVA_HOME/bin:$PATH"

OUT="$(mktemp -d)"
trap 'rm -rf "$OUT"' EXIT

"$KOTLINC" \
  app/src/main/java/com/geniusx6/gx6sound/audio/Presets.kt \
  app/src/main/java/com/geniusx6/gx6sound/audio/GainStaging.kt \
  app/src/main/java/com/geniusx6/gx6sound/audio/Recommend.kt \
  app/src/main/java/com/geniusx6/gx6sound/audio/PresetShare.kt \
  app/src/main/java/com/geniusx6/gx6sound/audio/AppLogic.kt \
  app/src/main/java/com/geniusx6/gx6sound/audio/Backup.kt \
  app/src/main/java/com/geniusx6/gx6sound/update/UpdateLogic.kt \
  tests/PresetsTest.kt \
  -include-runtime -d "$OUT/tests.jar"

"$JAVA_HOME/bin/java" -jar "$OUT/tests.jar"
