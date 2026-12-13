# Exploratory roadmap

[Memetic](../README.md) already serves people who want to share a public Instagram or X link and save a local MP4. Keeping that flow simple, private and reliable is a worthwhile outcome on its own.

These ideas are optional. There is no priority order, delivery schedule or commitment to implement them. Each can be evaluated independently.

## YouTube as a source

Could the same share action work for an authorized YouTube video or Short? Check platform rules and test with creator-owned material. Compare a direct MP4 with a video whose best quality requires merging separate audio and video streams. Measure the effect on APK size, battery use and storage before considering a media processing dependency.

## Greater independence from upstream repositories

Explore replacing third-party components with original, project-maintained code over time. Start by inventorying which parts of the [current engine](../app/src/main/python/engine.py) rely on yt-dlp, CPython and Chaquopy. Prototype one narrow extraction path in Kotlin and compare it against the current engine on the same permitted posts.

Measure reliability, APK size and how much work a platform change creates. Mirroring packages can improve build availability, but maintaining our own implementation also transfers responsibility for compatibility, licensing and security fixes to Memetic.

## Connected accounts for private videos

Could someone save a video they are authorized to view and download without giving Memetic their password? The [account research](CONNECTED_ACCOUNTS.md) separates the capabilities of our current extractors from the permissions offered by official APIs. Start by checking whether either platform offers a suitable authorization path. Keep public downloads usable without signing in.

## An original app icon

Sketch an adaptive Android launcher icon that makes Memetic easy to find in the share sheet. Compare a few silhouettes at actual share-target size, including circular and rounded-square masks, light and dark backgrounds, and Android’s monochrome themed icons.

## Google Play or F-Droid distribution

Evaluate each channel separately while keeping signed GitHub APKs available.

- **Google Play.** Review the [developer policies](https://play.google.com/about/developer-content-policy/) on intellectual property and downloading media. Check the requirements for app bundles, signing and privacy disclosures before investing in a listing.
- **F-Droid.** Compare the [inclusion policy](https://f-droid.org/docs/Inclusion_Policy/) with our licenses, native binaries and Python dependencies. Determine whether the app can be built from source in F-Droid’s environment.

For either channel, check whether users can move between installations without uninstalling or losing the [existing signing identity](../SIGNING.md). Store eligibility and update compatibility are open questions.
