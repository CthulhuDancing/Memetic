# Memetic

A native Android app for saving videos you have permission to download from public Instagram and X posts. All media processing will run on the phone.

[**Download Memetic 0.4.1 · Signed APK**](https://github.com/CthulhuDancing/Memetic/releases/download/v0.4.1/Memetic-0.4.1.apk) · [Release page](https://github.com/CthulhuDancing/Memetic/releases/tag/v0.4.1)

1. If you have 0.4.0 or earlier, uninstall that debug build once. Keep 0.4.1 installed for future signed updates. Install **Memetic-0.4.1.apk** from **Assets** on an ARM64 phone running Android 10 or newer.
2. Share a permitted Instagram or X post with Memetic or paste its HTTPS link. Shared posts appear under **Ready** until you choose **Save** or **Queue**.
3. Confirm more links while one downloads. They run one at a time in confirmation order. Cancel a waiting item to skip it or cancel the current download to advance.
4. Check **History** for saved, failed and cancelled items. **Retry** puts a failed or cancelled item at the end of the queue. **Clear** removes only finished entries.

The list stays in memory while you switch apps or rotate the screen. Removing Memetic from Recents or losing the app process ends the session. Keep Memetic open until the queue finishes. Saved videos stay in **Movies/Memetic**.

This prerelease selects the first compatible direct MP4. It does not sign in or merge separate audio and video streams. Processing stays on the phone. Saving contacts the platform and its media servers and temporarily uses space for a second copy. Cancellation may wait for a network request to finish.

[Source and build instructions for 0.4.1](https://github.com/CthulhuDancing/Memetic/tree/v0.4.1)

[Signing and certificate verification](https://github.com/CthulhuDancing/Memetic/blob/v0.4.1/SIGNING.md)

## Build without GitHub Actions

Use Python 3.12, JDK 17, Android SDK 36, Build Tools 36.0.0 and the Gradle 8.14.3 wrapper. The minimum device version is Android 10 (API 29).

```sh
./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
./scripts/verify-apk.sh
```

In the dedicated Cloud workspace, run `source /workspace/.memetic-tools/activate.sh` and use the preinstalled `gradle` in place of `./gradlew`. The APK is at `app/build/outputs/apk/debug/app-debug.apk`. The script checks signing, ZIP alignment, package name and launcher, then prints the SHA-256 digest. Keep debug keys and binaries outside version control.

The optional [Actions workflow](.github/workflows/build-android.yml) runs on pushes to codex branches only when the head commit message includes `[verify-apk]`. Manual dispatch is also available. The zipped APK artifact expires after three days.

## Device checks

- **0.1.0 passed.** The owner installed the GitHub prerelease and confirmed the launch screen on December 12, 2026.
- **0.2.0 passed.** The owner confirmed that yt-dlp 2026.12.12 started on Android and recognized both sample URLs offline. Live downloads remain untested.
- **0.3.0 downloads passed.** The owner confirmed Instagram and X downloads by paste and Android sharing. Repeated shares opened new instances. A private video was inaccessible and one other failure could not be reproduced. Device cancellation remains unconfirmed.
- **0.3.1 and 0.4.0 pending.** Confirm repeated shares reuse one window, multiple downloads advance in order and closing the window clears history.

## Engine and licensing

Memetic uses [AGPLv3](LICENSE). This build embeds [Chaquopy 17.2.0](https://github.com/chaquo/chaquopy/tree/17.2.0) and CPython 3.12.15. The [yt-dlp wheel](https://pypi.org/project/yt-dlp/2026.12.12/) is pinned by version and SHA-256 in [requirements.txt](app/requirements.txt). Ship updates with the APK. No runtime updates or remote code downloads are enabled.

The APK includes [license texts and notices](app/src/main/assets/licenses). The earlier youtubedl-android experiment is excluded, along with its Readline and GDBM binaries. FFmpeg is not included.
