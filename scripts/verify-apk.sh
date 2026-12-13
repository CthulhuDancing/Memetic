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

# The offline milestone must work without network permissions.
if grep -Fq 'android.permission.INTERNET' <<<"$badging"; then
    echo 'Unexpected Internet permission in the offline test' >&2
    exit 1
fi
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
unzip -q "$apk" 'assets/chaquopy/app.imy' 'assets/chaquopy/requirements-common.imy' 'assets/licenses/*' -d "$tmp"
diff -r app/src/main/assets/licenses "$tmp/assets/licenses"
# Run the actual packaged Python code with no other installed packages.
PYTHONPATH="$tmp/assets/chaquopy/app.imy:$tmp/assets/chaquopy/requirements-common.imy" \
    python3.12 -P -S -B -c '
import engine
version = engine.check_engine()
if version != "2026.12.12":
    raise SystemExit(f"Unexpected yt-dlp version {version}")
print(f"Offline Instagram and X URL checks passed on yt-dlp {version}")
'
