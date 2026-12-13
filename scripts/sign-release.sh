#!/usr/bin/env bash
# Run after Gradle exits. Never give the build process signing credentials.
set -euo pipefail
umask 077
: "${MEMETIC_KEYSTORE_BASE64:?Set the encrypted PKCS12 keystore secret}"
: "${MEMETIC_STORE_PASSWORD:?Set the keystore password secret}"
: "${ANDROID_HOME:?Set ANDROID_HOME}"
tools="$ANDROID_HOME/build-tools/36.0.0"
input=${1:-app/build/outputs/apk/release/app-release-unsigned.apk}
output=${2:-app/build/outputs/apk/release/Memetic.apk}
expected=5778d456a72d8bfd8531067f9efafbebf961a1620507b07808a0d56f74d9594a
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
printf '%s' "$MEMETIC_KEYSTORE_BASE64" | tr -d '[:space:]' | base64 -d >"$tmp/key.p12"
unset MEMETIC_KEYSTORE_BASE64
"$tools/apksigner" sign --ks "$tmp/key.p12" --ks-key-alias memetic \
    --ks-pass env:MEMETIC_STORE_PASSWORD --v4-signing-enabled false \
    --out "$tmp/signed.apk" "$input"
unset MEMETIC_STORE_PASSWORD
certs=$("$tools/apksigner" verify --print-certs "$tmp/signed.apk")
actual=$(awk '/^Signer #[0-9]+ certificate SHA-256 digest:/{print $NF}' <<<"$certs")
if [[ "$actual" != "$expected" ]]; then
    echo "Signing certificate mismatch. Do not publish." >&2
    exit 1
fi
badging=$("$tools/aapt" dump badging "$tmp/signed.apk")
if ! grep -Fq "package: name='com.cthulhudancing.memetic'" <<<"$badging" ||
   grep -q '^application-debuggable' <<<"$badging"; then
    echo "Expected a non-debuggable Memetic release build." >&2
    exit 1
fi
"$tools/zipalign" -c -P 16 4 "$tmp/signed.apk"
mv "$tmp/signed.apk" "$output"
echo "Verified Memetic signing certificate $actual"
sha256sum "$output"
