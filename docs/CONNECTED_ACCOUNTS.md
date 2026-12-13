# Connected accounts and private videos

**Memetic 0.4.3 downloads anonymously.** A user may be able to watch a private Instagram Reel or a protected X post because the platform recognizes their account. Sharing that post gives Memetic a link. It does not give Memetic the viewer’s session or permission to download the video.

## What we verified

The Android [share handler](../app/src/main/java/com/cthulhudancing/memetic/MainActivity.kt) reads shared text. The [download engine](../app/src/main/python/engine.py) resolves the URL without account credentials. The [Android application sandbox](https://source.android.com/docs/security/app-sandbox) isolates the private data of the installed Instagram and X apps. An existing phone login could simplify an official authorization prompt if the platform supports it, but Memetic cannot silently inherit that login.

We reviewed the extractor code in [yt-dlp 2026.12.12](../app/requirements.txt), the version bundled in this release.

| Platform | What the extractor does | What remains unverified |
| --- | --- | --- |
| [Instagram](https://github.com/yt-dlp/yt-dlp/blob/2026.12.12/yt_dlp/extractor/instagram.py#L422-L452) | Recognizes an authenticated session and uses a separate media lookup. It also handles expired sessions and follower-only restrictions. | Whether a permitted session can reliably retrieve a private Reel for an approved follower. |
| [X](https://github.com/yt-dlp/yt-dlp/blob/2026.12.12/yt_dlp/extractor/twitter.py#L1177-L1194) | Uses an authenticated request path and [handles protected-post denials](https://github.com/yt-dlp/yt-dlp/blob/2026.12.12/yt_dlp/extractor/twitter.py#L1080-L1086). | Whether an authorized viewer can obtain a downloadable video from a protected post. |

These are source-code findings. We did not test either platform with a signed-in account. A private video failed during anonymous device testing. A separate failure could not be reproduced, so its cause is unknown. Even a successful authenticated lookup would still need a compatible direct MP4.

## Options and trade-offs

**Official authorization first.** Check [Meta’s Instagram Platform](https://developers.facebook.com/docs/instagram-platform/) for account eligibility and whether access extends beyond a professional account’s own media to posts from accounts it follows. Check [X’s developer platform](https://docs.x.com/) for user-authorized protected-post lookup, media access and cost. We could not verify current scopes, pricing or policy terms during the review. An OAuth token for an official API cannot be assumed to work as a web session for yt-dlp. A separate API integration may be needed.

**Separate browser session.** Both extractors recognize authenticated web sessions. A platform-approved sign-in flow would still need to establish a session usable by the extractor. Opening a browser alone does not grant access to its cookies. Investigate platform restrictions, two-factor challenges, expiry, account lockouts and maintenance before considering this approach.

**Manual cookies or direct passwords.** Avoid both for Memetic. Session cookies can grant account access, and transferring them creates a risk of exposure. Collecting passwords would put Memetic in charge of credentials and login challenges.

## What would justify a prototype?

First establish that the platform permits the intended access and that the user has permission to save the content. Viewing access alone does not establish download rights. Stop if the platform denies access.

If a suitable path exists, test with a consenting creator and controlled accounts. Compare an authorized viewer with a viewer who lacks access, then revoke access and repeat. Check that session expiry and disconnection work and that public downloads still work anonymously.

Keep authentication optional and on-device. Explain when identity would be used, protect any retained session with Android Keystore-backed encryption, exclude credentials from logs and backups, and provide a way to disconnect and erase local session data. Make clear that a file saved to Gallery can outlive account access.

[Back to the exploratory roadmap](ROADMAP.md)
