def check_engine():
    """Exercise both platform extractors without making a network request."""
    from yt_dlp import YoutubeDL
    from yt_dlp.version import __version__

    with YoutubeDL({"quiet": True, "cachedir": False}) as ydl:
        for name, url in (
            ("Instagram", "https://www.instagram.com/reel/ABC123def45/"),
            ("Twitter", "https://x.com/example/status/1234567890"),
        ):
            if not ydl.get_info_extractor(name).suitable(url):
                raise RuntimeError(f"{name} URL check failed")
    return __version__
