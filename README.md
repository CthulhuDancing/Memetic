# Memetic

A native Android app for saving videos you have permission to download from public Instagram and X posts. All media processing will run on the phone.

[**Download Memetic 0.1.0 for Android (.apk)**](https://github.com/CthulhuDancing/Memetic/releases/download/v0.1.0-launch-test/Memetic-0.1.0-debug.apk) · [Release page](https://github.com/CthulhuDancing/Memetic/releases/tag/v0.1.0-launch-test)

This debug build tests installation and startup on Android 10 or newer. Video downloads are not available yet.

If the GitHub app doesn't start the download, open the release page and tap **Memetic-0.1.0-debug.apk** under **Assets**. Open the file from Downloads, install it and launch Memetic. Look for **Launch test passed**.

Different cloud machines may use different debug certificates, so Android may reject an in-place update. A stable private signing key is required before release.

## Build without GitHub Actions

Use JDK 17, Android SDK 36, Build Tools 36.0.0 and the Gradle 8.14.3 wrapper. The minimum device version is Android 10 (API 29).

```sh
./gradlew :app:assembleDebug :app:lintDebug
./scripts/verify-apk.sh
```

In the dedicated Cloud workspace, run `source /workspace/.memetic-tools/activate.sh` and use the preinstalled `gradle` in place of `./gradlew`. The APK is at `app/build/outputs/apk/debug/app-debug.apk`. The script checks signing, ZIP alignment, package name and launcher, then prints the SHA-256 digest. Keep debug keys and binaries outside version control.

The optional [Actions workflow](.github/workflows/build-android.yml) runs on pushes to the scaffold branch only when the head commit message includes `[verify-apk]`. Manual dispatch becomes available once the workflow is on the default branch. The zipped APK artifact expires after three days.

## Device checks

- **0.1.0 passed.** The owner installed the GitHub prerelease and confirmed the launch screen on December 12, 2026.
- **0.2.0 pending.** This branch targets ARM64 only. On first launch the app unpacks Python and runs yt-dlp offline. Expect **Engine test passed** and version **2025.11.12** only if both Instagram and Twitter extractors are registered. This does not establish access to live posts.

## Next milestones

1. Confirm the offline engine check on the phone.
2. Test a pinned [youtubedl-android](https://github.com/yausername/youtubedl-android) runtime on arm64. Verify 16 KB page compatibility, package size and anonymous extraction on permitted samples from each service. [Instagram](https://github.com/yt-dlp/yt-dlp/blob/master/yt_dlp/extractor/instagram.py) rate limits and [X](https://github.com/yt-dlp/yt-dlp/blob/master/yt_dlp/extractor/twitter.py) login requirements can prevent access even for public links. Explain failures without requesting credentials.
3. Route shared text and manual input through one URL validator. Pass supported links to a cancellable download job, report progress to Compose and publish completed MP4 files via MediaStore. Clean up partial files on cancellation or failure.
4. Prefer compatible MP4 streams with audio. Evaluate FFmpeg only if merging is necessary. Start with engine updates bundled in signed APKs.

## Licensing

Memetic uses [AGPLv3](LICENSE). The [0.18.1 wrapper metadata](https://repo.maven.apache.org/maven2/io/github/junkfood02/youtubedl-android/library/0.18.1/library-0.18.1.pom) declares GPLv3. Before distribution, verify the exact bundled Python, yt-dlp and native binaries, their licenses, notices and corresponding source obligations. The engine test includes the wrapper and its embedded runtime. The public 0.1.0 launch APK contains neither.

The 0.18.1 ARM64 Python archive includes native libraries such as GNU Readline and GDBM. No license files were found by filename in that archive. Before publishing an engine APK, match the binaries to their source, build instructions and required notices. See the [upstream build notes](https://github.com/yausername/youtubedl-android/blob/master/BUILD_PYTHON.md). The wrapper copies yt-dlp only when absent, so a future engine upgrade also needs an on-device migration test.
