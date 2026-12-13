# Memetic

A native Android app for saving videos you have permission to download from public Instagram and X posts. All media processing will run on the phone.

[**Download Memetic 0.2.0 · Engine test APK**](https://github.com/CthulhuDancing/Memetic/releases/download/v0.2.0-engine-test/Memetic-0.2.0-debug.apk) · [Release page](https://github.com/CthulhuDancing/Memetic/releases/tag/v0.2.0-engine-test)

1. Uninstall the 0.1.0 launch test first. The new debug build uses a different signing key.
2. Install **Memetic-0.2.0-debug.apk** from **Assets** on the release page if the direct link does not work. Requires ARM64 and Android 10 or newer.
3. Open Memetic and wait for **Engine test passed** and **yt-dlp 2026.12.12**.

This prerelease checks sample Instagram and X URLs offline. It cannot download videos yet. [Source and build instructions for 0.2.0](https://github.com/CthulhuDancing/Memetic/tree/v0.2.0-engine-test).

## Build without GitHub Actions

Use Python 3.12, JDK 17, Android SDK 36, Build Tools 36.0.0 and the Gradle 8.14.3 wrapper. The minimum device version is Android 10 (API 29).

```sh
./gradlew :app:assembleDebug :app:lintDebug
./scripts/verify-apk.sh
```

In the dedicated Cloud workspace, run `source /workspace/.memetic-tools/activate.sh` and use the preinstalled `gradle` in place of `./gradlew`. The APK is at `app/build/outputs/apk/debug/app-debug.apk`. The script checks signing, ZIP alignment, package name and launcher, then prints the SHA-256 digest. Keep debug keys and binaries outside version control.

The optional [Actions workflow](.github/workflows/build-android.yml) runs on pushes to codex branches only when the head commit message includes `[verify-apk]`. Manual dispatch is also available. The zipped APK artifact expires after three days.

## Device checks

- **0.1.0 passed.** The owner installed the GitHub prerelease and confirmed the launch screen on December 12, 2026.
- **0.2.0 pending.** The offline ARM64 check starts Python on the phone and asks yt-dlp to recognize an Instagram Reel URL and an X status URL. It requires no network or account. Expect **Engine test passed** and **yt-dlp 2026.12.12**. This does not test live posts.

## Next milestones

1. Confirm the offline engine check on the phone.
2. Test live extraction on permitted public posts. Handle login requirements and rate limits without asking for credentials.
3. Validate manual and shared links, report download progress, clean up cancelled jobs and publish completed MP4s through MediaStore.

## Engine and licensing

Memetic uses [AGPLv3](LICENSE). This build embeds [Chaquopy 17.2.0](https://github.com/chaquo/chaquopy/tree/17.2.0) and CPython 3.12.15. The [yt-dlp wheel](https://pypi.org/project/yt-dlp/2026.12.12/) is pinned by version and SHA-256 in [requirements.txt](app/requirements.txt). Ship updates with the APK. No runtime updates or remote code downloads are enabled.

The APK includes [license texts and notices](app/src/main/assets/licenses). The earlier youtubedl-android experiment is excluded, along with its Readline and GDBM binaries. FFmpeg is not included.
