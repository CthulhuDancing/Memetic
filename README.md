# Memetic

A native Android app for saving videos you have permission to download from public Instagram and X posts. All media processing will run on the phone.

[**Download Memetic 0.2.0 · Engine test APK**](https://github.com/CthulhuDancing/Memetic/releases/download/v0.2.0-engine-test/Memetic-0.2.0-debug.apk) · [Release page](https://github.com/CthulhuDancing/Memetic/releases/tag/v0.2.0-engine-test)

1. Uninstall the 0.1.0 launch test first. The new debug build uses a different signing key.
2. Install **Memetic-0.2.0-debug.apk** from **Assets** on the release page if the direct link does not work. Requires ARM64 and Android 10 or newer.
3. Open Memetic and wait for **Engine test passed** and **yt-dlp 2026.12.12**.

This prerelease checks sample Instagram and X URLs offline. It cannot download videos yet. [Source and build instructions for 0.2.0](https://github.com/CthulhuDancing/Memetic/tree/v0.2.0-engine-test).

## Build without GitHub Actions

Use JDK 17, Android SDK 36, Build Tools 36.0.0 and the Gradle 8.14.3 wrapper. The minimum device version is Android 10 (API 29).

```sh
./gradlew :app:assembleDebug :app:lintDebug
./scripts/verify-apk.sh
```

In the dedicated Cloud workspace, run `source /workspace/.memetic-tools/activate.sh` and use the preinstalled `gradle` in place of `./gradlew`. The APK is at `app/build/outputs/apk/debug/app-debug.apk`. The script checks signing, ZIP alignment, package name and launcher, then prints the SHA-256 digest. Keep debug keys and binaries outside version control.

The optional [Actions workflow](.github/workflows/build-android.yml) runs on pushes to the scaffold branch only when the head commit message includes `[verify-apk]`. Manual dispatch becomes available once the workflow is on the default branch. The zipped APK artifact expires after three days.

## Next milestones

1. **Passed.** The owner installed the 0.1.0 GitHub prerelease and confirmed the launch screen.
2. Test a pinned [youtubedl-android](https://github.com/yausername/youtubedl-android) runtime on arm64. Verify 16 KB page compatibility, package size and anonymous extraction on permitted samples from each service. [Instagram](https://github.com/yt-dlp/yt-dlp/blob/master/yt_dlp/extractor/instagram.py) rate limits and [X](https://github.com/yt-dlp/yt-dlp/blob/master/yt_dlp/extractor/twitter.py) login requirements can prevent access even for public links. Explain failures without requesting credentials.
3. Route shared text and manual input through one URL validator. Pass supported links to a cancellable download job, report progress to Compose and publish completed MP4 files via MediaStore. Clean up partial files on cancellation or failure.
4. Prefer compatible MP4 streams with audio. Evaluate FFmpeg only if merging is necessary. Start with engine updates bundled in signed APKs.

## Licensing

Memetic uses [AGPLv3](LICENSE). The [0.18.1 wrapper metadata](https://repo.maven.apache.org/maven2/io/github/junkfood02/youtubedl-android/library/0.18.1/library-0.18.1.pom) declares GPLv3. Before distribution, verify the exact bundled Python, yt-dlp and native binaries, their licenses, notices and corresponding source obligations. No extraction runtime is included yet.
