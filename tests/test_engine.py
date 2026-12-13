import io
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

import engine


class Flag:
    def __init__(self, value):
        self.value = value

    def get(self):
        return self.value

    def set(self, value):
        self.value = value


class EngineTest(unittest.TestCase):
    def test_post(self):
        self.assertEqual(engine.post("Try https://www.instagram.com/reels/abc-D_1/?igsh=secret"),
                         ("Instagram", "https://www.instagram.com/reel/abc-D_1/"))
        self.assertEqual(engine.post("https://twitter.com/user/status/123/video/2?s=20"),
                         ("Twitter", "https://x.com/i/status/123/video/2"))
        for url in ("file:///tmp/a", "https://x.com.bad.org/i/status/1",
                    "https://x.com@bad.org/i/status/1", "https://instagram.com/user/"):
            with self.assertRaises(ValueError):
                engine.post(url)

    def test_selection(self):
        def fmt(domain, height, **options):
            return dict(url=f'https://{domain}/video.mp4', height=height, **options)
        best = fmt("video.twimg.com", 720)
        info = {"entries": [{"_type": "url", "url": "https://example.org/"},
                            {"formats": [fmt("video.twimg.com", 360), best,
                                         fmt("video.twimg.com", 1080, acodec="none"),
                                         fmt("video.twimg.com.evil.org", 2160),
                                         fmt("video.twimg.com", 2160, protocol="m3u8_native")]}]}
        self.assertEqual(engine.select_video(info, "Twitter"), best)
        self.assertIsNone(engine.select_video(info, "Instagram"))

    def test_download(self):
        with tempfile.TemporaryDirectory() as tmp, patch.object(engine.YoutubeDL, "extract_info") as extract, \
                patch.object(engine.YoutubeDL, "urlopen") as urlopen:
            output = Path(tmp) / "test.mp4"
            progress = Flag(-1)
            for url, domain in [("https://instagram.com/p/abc123/", "cdn.cdninstagram.com"),
                                ("https://x.com/user/status/123", "video.twimg.com")]:
                media = f"https://{domain}/video.mp4?token=123"
                extract.return_value = {"formats": [{"url": media}]}
                data = b"0000ftyp" + b"x" * 200000
                response = io.BytesIO(data)
                response.headers = {"Content-Length": str(len(data))}
                urlopen.return_value = response
                self.assertEqual(engine.download(url, output, Flag(False), progress), "ok")
                urlopen.assert_called_with(media)
                self.assertEqual(output.read_bytes(), data)
                self.assertEqual(progress.get(), 99)

    def test_incomplete_invalid_and_cancelled(self):
        with tempfile.TemporaryDirectory() as tmp:
            for payload, cancelled, expected in [(b'1234ftyp', False, 'incomplete'),
                                                  (b'<html>', False, 'format'),
                                                  (b'1234ftyp', True, 'cancel')]:
                response = io.BytesIO(payload)
                response.headers = {"Content-Length": "4096"}
                self.assertEqual(engine.transfer(response, Path(tmp) / 'test', Flag(cancelled), Flag(-1)), expected)

    def test_media_failure_is_distinct_from_lookup(self):
        with patch.object(engine.YoutubeDL, 'extract_info', return_value={'url': 'https://video.twimg.com/a.mp4'}), \
                patch.object(engine.YoutubeDL, 'urlopen', side_effect=RuntimeError('connection lost')):
            self.assertEqual(engine.download('https://x.com/user/status/123', None, Flag(False), Flag(-1)), 'transfer')

    def test_access_errors(self):
        with patch.object(engine.YoutubeDL, 'extract_info') as extract:
            for message, result in [('login required', 'restricted'), ('HTTP 429', 'limit'),
                                    ('no video found', 'format'), ('connection lost', 'lookup'), ('timed out', 'timeout')]:
                extract.side_effect = RuntimeError(message)
                self.assertEqual(engine.download("https://x.com/user/status/123", None, Flag(False), Flag(-1)), result)
