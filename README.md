# Memetic

Memetic saves public Instagram and X photos and videos directly to your Android phone. It’s designed for people comfortable installing a signed APK from GitHub who want a simple way to save media they have permission to download. It runs on the device without a Memetic server, account, ads or analytics.

[**Download Memetic 0.4.8 · Signed APK**](https://github.com/CthulhuDancing/Memetic/releases/download/v0.4.8/Memetic-0.4.8.apk) · [Release page](https://github.com/CthulhuDancing/Memetic/releases/tag/v0.4.8)

1. Install **Memetic-0.4.8.apk** from **Assets** on an ARM64 phone running Android 10 or newer. If you have a signed release from 0.4.1 onward installed, choose **Update**. Older debug builds (0.4.0 and earlier) require a one-time uninstall.
2. Choose **Share → Memetic** on an Instagram or X post you have permission to save. The download starts immediately. Additional shares join the queue in arrival order.
3. For manual entry, paste the HTTPS link and tap **Save** or **Queue**. X links copied from the web media viewer work as post links. You can cancel a waiting or active download.
4. Tap a **Saved** card in **History** to open the file with an Android image viewer or video player. **Retry** puts a failed or cancelled item at the end of the queue. **Clear** removes only finished entries.
5. If Instagram limits the audience, tap **Open Instagram** to open the post in Instagram or your browser. Use Instagram’s **Download** option if available. Memetic cannot save that post directly.

The list stays in memory while you switch apps or rotate the screen. Removing Memetic from Recents or losing the app process ends the session. Keep Memetic open until the queue finishes. Saved photos stay in **Pictures/Memetic** as JPEG, PNG or WebP. Saved videos stay in **Movies/Memetic**.

Each download saves one file. For posts with multiple attachments, Memetic selects the first compatible direct MP4 when available, or the first supported photo. An X link ending in `/photo/2` can select a specific attachment. Processing stays on the phone without signing in or merging separate audio and video streams. Saving contacts the platform and its media servers and temporarily uses space for a second copy. Cancellation may wait for a network request to finish.

[Source and build instructions for 0.4.8](https://github.com/CthulhuDancing/Memetic/tree/v0.4.8)

[Signing and certificate verification](https://github.com/CthulhuDancing/Memetic/blob/v0.4.8/SIGNING.md)

## Project direction

The current focus is keeping the share, download and playback flow reliable. The [exploratory roadmap](docs/ROADMAP.md) collects optional ideas with no release commitments. The [connected accounts research](docs/CONNECTED_ACCOUNTS.md) explains why a post you can watch in another app may be unavailable to Memetic.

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
- **0.2.0 passed.** The owner confirmed that yt-dlp 2026.12.12 started on Android and recognized both sample URLs offline. That check covered URL recognition only.
- **0.3.0 downloads passed.** The owner confirmed Instagram and X downloads by paste and Android sharing. Repeated shares opened new instances. A private video was inaccessible and one other failure could not be reproduced. Device cancellation remains unconfirmed.
- **0.4.1 accepted.** The first signed queue build received positive device feedback. Shared links required an extra Save tap.
- **0.4.2 and 0.4.3 pending.** Verify immediate downloads from Share, no duplicates when returning from Recents and local playback from saved cards.
- **0.4.4 partially tested.** An Instagram photo saved as a 150 × 150 preview.
- **0.4.5 accepted.** The owner confirmed that downloading the affected Instagram post again produced a sharp photo on the Galaxy S25 Edge. X photo and video checks remain unconfirmed for this release.
- **0.4.6 accepted.** The owner accepted the circular M-arrow icon and sky-blue and navy palette milestone.
- **0.4.7 accepted.** The owner accepted the X web media-viewer link milestone.

## Engine and licensing

Memetic uses [AGPLv3](LICENSE). This build embeds [Chaquopy 17.2.0](https://github.com/chaquo/chaquopy/tree/17.2.0) and CPython 3.12.15. The [yt-dlp wheel](https://pypi.org/project/yt-dlp/2026.12.12/) is pinned by version and SHA-256 in [requirements.txt](app/requirements.txt). Ship updates with the APK. No runtime updates or remote code downloads are enabled.

The APK includes [license texts and notices](app/src/main/assets/licenses). The earlier youtubedl-android experiment is excluded, along with its Readline and GDBM binaries. FFmpeg is not included.
