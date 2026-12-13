#!/usr/bin/env bash
set -euo pipefail

apk=${1:-app/build/outputs/apk/debug/app-debug.apk}
tools="${ANDROID_HOME:?Set ANDROID_HOME to the Android SDK}/build-tools/36.0.0"
"$tools/apksigner" verify --verbose "$apk"
"$tools/zipalign" -c -P 16 4 "$apk"

badging=$("$tools/aapt" dump badging "$apk")
for expected in "package: name='com.cthulhudancing.memetic'" \
                "launchable-activity: name='com.cthulhudancing.memetic.MainActivity'"; do
    if ! grep -Fq "$expected" <<<"$badging"; then
        echo "Missing APK metadata: $expected" >&2
        exit 1
    fi
done
sha256sum "$apk"
