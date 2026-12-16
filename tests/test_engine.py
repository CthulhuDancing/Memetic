import io
import json
import tempfile
import unittest
from pathlib import Path
from types import SimpleNamespace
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
        self.assertEqual(engine.post("https://x.com/user/status/123/photo/2?s=20"),
                         ("Twitter", "https://x.com/i/status/123/photo/2"))
        self.assertEqual(
            engine.post("https://x.com/peteyburn/status/2131923531143274628/mediaViewer"
                        "?currentTweet=2131923531143274628&currentTweetUser=peteyburn"),
            ("Twitter", "https://x.com/i/status/2131923531143274628"),
        )
        for url in ("file:///tmp/a", "https://x.com.bad.org/i/status/1",
                    "https://x.com@bad.org/i/status/1", "https://instagram.com/user/",
                    "https://x.com/user/status/123/mediaViewer/other"):
            with self.assertRaises(ValueError):
                engine.post(url)

    def test_audience_restriction(self):
        with patch.object(engine.YoutubeDL, "extract_info") as extract, \
                patch.object(engine.YoutubeDL, "urlopen") as transfer:
            extract.side_effect = Exception("This content isn't available to everyone: "
                                            "It can't be seen by certain audiences.")
            link = "Try https://instagram.com/reels/sample_123/?hvrq=tracking"
            self.assertEqual(engine.download(link, None, Flag(False), Flag(-1)),
                             "audience:https://www.instagram.com/reel/sample_123/")
            self.assertEqual(engine.download("https://x.com/example/status/123", None,
                                             Flag(False), Flag(-1)), "lookup")
            extract.side_effect = Exception("Unknown error")
            self.assertEqual(engine.download(link, None, Flag(False), Flag(-1)), "lookup")
            transfer.assert_not_called()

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
                                ("https://x.com/user/status/123/mediaViewer?currentTweet=123", "video.twimg.com")]:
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

    def test_instagram_photo_through_logged_out_extractor(self):
        small = 'https://scontent.cdninstagram.com/small.jpg'
        large = 'https://scontent.cdninstagram.com/large.jpg?token=123'
        product = {
            'media_type': 1,
            'image_versions2': {'candidates': [
                {'url': small, 'width': 320, 'height': 320},
                {'url': large, 'width': 1080, 'height': 1080},
            ]},
        }
        post_url = 'https://www.instagram.com/p/abc123/'
        response = {'data': {'xig_polaris_media': {'if_not_gated_logged_out': product}}}
        prefetch = ['RelayPrefetchedStreamCache', [], [{'__bbox': {'result': response}}]]
        script = {'require': [['ScheduledServerJS', 'handle', [], [
            {'__bbox': {'require': [prefetch]}},
        ]]]}
        webpage = f'<script type="application/json" data-sjs>{json.dumps(script)}</script>'
        image = b'\xff\xd8\xff' + b'x' * 8
        extractor = engine.InstagramPhotosIE
        with tempfile.TemporaryDirectory() as tmp, patch.object(extractor, '_real_initialize'), \
                patch.object(extractor, '_download_json', return_value=None), \
                patch.object(extractor, '_download_webpage_handle', return_value=(webpage, SimpleNamespace(url=post_url))), \
                patch.object(engine.YoutubeDL, 'urlopen') as urlopen:
            urlopen.return_value = self.response(image)
            output = Path(tmp) / 'photo'
            self.assertEqual(engine.download(post_url, output, Flag(False), Flag(-1)), 'image/jpeg')
            urlopen.assert_called_once_with(large)
            self.assertEqual(output.read_bytes(), image)

            product['media_type'] = 2
            video_page = f'<script type="application/json" data-sjs>{json.dumps(script)}</script>'
            with patch.object(extractor, '_download_webpage_handle', return_value=(video_page, SimpleNamespace(url=post_url))):
                self.assertEqual(engine.download(post_url, output, Flag(False), Flag(-1)), 'format')
            urlopen.assert_called_once_with(large)

    def test_instagram_photos_without_dimensions_keep_platform_order(self):
        base = 'https://scontent.cdninstagram.com/photo.jpg'
        original = base + '?stp=dst-jpg_e35_tt6'
        preview = base + '?stp=dst-jpg_e35_s150x150_tt6'
        info = engine.InstagramPhotosIE()._extract_product_media({
            'media_type': 1,
            'image_versions2': {'candidates': [{'url': original}, {'url': preview}]},
        })
        self.assertEqual(engine.select_photo(info, 'Instagram'), original)

    def test_x_photo_through_graphql_extractor_and_explicit_index(self):
        first = 'https://pbs.twimg.com/media/first.jpg'
        second = 'https://pbs.twimg.com/media/second.png'
        attachments = [{'type': 'photo', 'media_url_https': url} for url in (first, second)]
        status = {'full_text': 'Photos', 'extended_entities': {'media': attachments}}
        graphql = {'tweetResult': {'result': {'__typename': 'Tweet', 'legacy': status}}}
        jpeg = b'\xff\xd8\xff' + b'x' * 8
        png = b'\x89PNG\r\n\x1a\n' + b'x' * 8
        base_url = 'https://x.com/user/status/123'
        with tempfile.TemporaryDirectory() as tmp, \
                patch.object(engine.TwitterPhotosIE, '_call_graphql_api', return_value=graphql), \
                patch.object(engine.YoutubeDL, 'urlopen') as urlopen:
            output = Path(tmp) / 'photo'
            for suffix, media, content, mime in [
                ('', first, jpeg, 'image/jpeg'),
                ('/photo/2', second, png, 'image/png'),
            ]:
                urlopen.return_value = self.response(content)
                self.assertEqual(engine.download(base_url + suffix, output, Flag(False), Flag(-1)), mime)
                self.assertEqual(output.read_bytes(), content)
                urlopen.assert_called_with(media)
            urlopen.reset_mock()
            self.assertEqual(engine.download(base_url + '/photo/3', output, Flag(False), Flag(-1)), 'format')
            urlopen.assert_not_called()

    def test_photo_selection_rejects_unrelated_hosts(self):
        for platform, url in [
            ('Instagram', 'https://scontent.cdninstagram.com.example.org/photo.jpg'),
            ('Twitter', 'https://pbs.twimg.com/profile_images/avatar.jpg'),
        ]:
            self.assertIsNone(engine.select_photo({'photos': [{'url': url}]}, platform))

    def test_mixed_post_keeps_video_precedence(self):
        media_url = 'https://scontent.cdninstagram.com/video.mp4'
        info = {'entries': [
            {'photos': [{'url': 'https://scontent.cdninstagram.com/photo.jpg'}]},
            {'formats': [{'url': media_url}]},
        ]}
        with tempfile.TemporaryDirectory() as tmp, \
                patch.object(engine.YoutubeDL, 'extract_info', return_value=info), \
                patch.object(engine.YoutubeDL, 'urlopen', return_value=self.response(b'1234ftyp')) as urlopen:
            self.assertEqual(engine.download('https://instagram.com/p/abc123/', Path(tmp) / 'video',
                                             Flag(False), Flag(-1)), 'ok')
            urlopen.assert_called_once_with(media_url)

    def test_photo_transfer_rejects_non_images_and_partial_downloads(self):
        with tempfile.TemporaryDirectory() as tmp:
            output = Path(tmp) / 'photo'
            webp = b'RIFF1234WEBP' + b'x' * 8
            for payload, length, cancelled, expected in [
                (webp, len(webp), False, 'image/webp'),
                (webp, len(webp) + 1, False, 'incomplete'),
                (webp, len(webp), True, 'cancel'),
                (b'<html>', 6, False, 'format'),
            ]:
                response = self.response(payload, length)
                self.assertEqual(engine.transfer(response, output, Flag(cancelled), Flag(-1), photo=True), expected)

    @staticmethod
    def response(data, length=None):
        response = io.BytesIO(data)
        response.headers = {'Content-Length': str(len(data) if length is None else length)}
        return response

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
