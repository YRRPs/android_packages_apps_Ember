#!/usr/bin/env bash
# SPDX-FileCopyrightText: Yim's Riced ROM Project
# SPDX-License-Identifier: Apache-2.0
#
# Builds the release APK and stages it where Android.bp imports it from.
# Needs JDK 17+ on PATH or JAVA_HOME, and ANDROID_HOME (or local.properties).
set -euo pipefail
cd "$(dirname "$0")/.."
./gradlew --no-daemon :app:testDebugUnitTest :app:lintDebug :app:assembleRelease
cp app/build/outputs/apk/release/app-release-unsigned.apk prebuilt/Ember.apk
echo "staged prebuilt/Ember.apk ($(stat -c %s prebuilt/Ember.apk) bytes)"
