# Memetic APK signing

Version 0.4.1 (version code 6) starts the stable signing identity. Android requires a one-time uninstall of builds signed with the previous temporary debug keys. For future sideloaded updates, keep the application ID and signing key unchanged and increase the version code.

The SHA-256 fingerprint of the **signing certificate** is
`5778d456a72d8bfd8531067f9efafbebf961a1620507b07808a0d56f74d9594a`.
The APK file hash changes with each build.

## Release process

1. Set the version name and code in `app/build.gradle.kts`. Update the version and source tag in `app/src/main/assets/licenses/NOTICE.txt`.
2. Check the target commit and workflow before signing. Run **Signed Android prerelease** from the Actions tab once the workflow is on the default branch. For the first release, a push to `codex/release-signing` with `[sign-release]` in the head commit message triggers it.
3. The workflow builds a non-debuggable APK, runs tests and lint, signs on a fresh runner, checks the certificate, verifies the packaged engine and publishes a prerelease. It never replaces an existing tag. Confirm the public download matches the release checksum before updating the README.

The regular Android APK workflow produces temporary debug builds. Never offer them as updates to signed releases.

## Key custody

Only trusted maintainers should have repository write access. Review workflow changes carefully because repository secrets are available to workflows running on trusted branches. Keep the following two values in an independent encrypted backup. GitHub cannot display them after upload.

- `MEMETIC_KEYSTORE_BASE64` contains the encrypted PKCS12 keystore encoded as a single Base64 string. The key alias is `memetic`.
- `MEMETIC_STORE_PASSWORD` unlocks the keystore and private key.

Restore the original values in [Actions secrets](https://github.com/CthulhuDancing/Memetic/settings/secrets/actions) if needed. Never regenerate the key to fix a failed workflow. Never include either value in Git, chat, logs or build artifacts.

## Cloud fallback

Build without credentials using `gradle :app:testDebugUnitTest :app:lintRelease :app:assembleRelease`. In a separate trusted shell with the two variables supplied from private storage, run `./scripts/sign-release.sh`. Unset both variables before running `./scripts/verify-apk.sh app/build/outputs/apk/release/Memetic.apk`. The signing script requires Android Build Tools 36.0.0. Keep signing credentials out of Gradle and third-party tools.
