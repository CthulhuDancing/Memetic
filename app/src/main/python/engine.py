import re
from urllib.parse import urlsplit

from yt_dlp import YoutubeDL
from yt_dlp.version import __version__

from photos import InstagramPhotosIE, TwitterPhotosIE


EXTRACTORS = {'Instagram': InstagramPhotosIE, 'Twitter': TwitterPhotosIE}


def post(text):
    """Discard tracking parameters and never pass arbitrary shared text to yt-dlp."""
    for url in re.findall(r'https://[^\s<>"]+', text[:8192], flags=re.I):
        path = re.split(r'[?#]', url.rstrip(".,!)"), 1)[0]
        ig = re.fullmatch(r'https://(?:www\.|m\.)?instagram\.com/(?:[\w.]+/)?(reels?|p|tv)/([\w-]+)/?', path, re.I | re.ASCII)
        if ig:
            kind = ig[1].lower().removesuffix('s')
            return 'Instagram', f'https://www.instagram.com/{kind}/{ig[2]}/'
        x = re.fullmatch(
            r'https://(?:(?:www|mobile|m)\.)?(?:x|twitter)\.com/(?:\w+|i/web)/status(?:es)?/'
            r'(\d+)(?:/mediaViewer|/(video|photo)/(\d+))?/?', path, re.I | re.ASCII)
        if x:
            suffix = f'/{x[2].lower()}/{x[3]}' if x[2] else ''
            return 'Twitter', f'https://x.com/i/status/{x[1]}{suffix}'
    raise ValueError('unsupported URL')


def check_engine():
    for sample in ('https://www.instagram.com/reel/ABC123def45/',
                   'https://www.instagram.com/p/ABC123def45/',
                   'https://x.com/example/status/1234567890',
                   'https://x.com/example/status/1234567890/mediaViewer?currentTweet=1234567890',
                   'https://x.com/example/status/1234567890/photo/1'):
        name, url = post(sample)
        if not EXTRACTORS[name].suitable(url):
            raise RuntimeError(f'{name} URL check failed')
    return __version__


def select_video(info, platform):
    domains = ('cdninstagram.com', 'fbcdn.net', 'instagram.com') if platform == 'Instagram' else ('twimg.com',)
    for entry in info.get('entries', [info]):
        if not entry or entry.get('_type', 'video') != 'video':
            continue
        candidates = []
        for fmt in entry.get('formats') or [entry]:
            uri = urlsplit(fmt.get('url') or '')
            if uri.scheme != 'https' or not any((uri.hostname or '').endswith('.' + d) for d in domains):
                continue
            if not uri.path.lower().endswith('.mp4') or fmt.get('fragments') or fmt.get('has_drm'):
                continue
            if fmt.get('vcodec') == 'none' or fmt.get('protocol') not in (None, 'https'):
                continue
            if str(fmt.get('format_id', '')).startswith('dash'):
                continue
            candidates.append(fmt)
        if candidates:
            return max(candidates, key=lambda f: (f.get('acodec') != 'none', f.get('height') or 0, f.get('tbr') or 0))
    return None


def select_photo(info, platform):
    for entry in (info.get('entries') or [info]):
        if not entry:
            continue
        candidates = []
        for photo in entry.get('photos', []):
            uri = urlsplit(photo['url'])
            if uri.scheme != 'https' or uri.netloc != uri.hostname:
                continue
            host = uri.hostname or ''
            if platform == 'Twitter':
                if host != 'pbs.twimg.com' or not uri.path.startswith('/media/'):
                    continue
            elif not host.endswith(('.cdninstagram.com', '.fbcdn.net')):
                continue
            candidates.append(photo)
        if candidates:
            return max(candidates, key=lambda p: (p.get('width') or 0) * (p.get('height') or 0))['url']
    return None


def media_type(chunk, photo):
    if not photo:
        return 'ok' if chunk[4:8] == b'ftyp' else 'format'
    if chunk.startswith(b'\xff\xd8\xff'):
        return 'image/jpeg'
    if chunk.startswith(b'\x89PNG\r\n\x1a\n'):
        return 'image/png'
    if chunk.startswith(b'RIFF') and chunk[8:12] == b'WEBP':
        return 'image/webp'
    return 'format'


def transfer(response, output, stop, progress, *, photo=False):
    total = int(response.headers.get('Content-Length') or 0)
    size = 0
    result = 'incomplete'
    with open(output, 'wb') as dest:
        while not stop.get():
            chunk = response.read(131072)
            if not chunk:
                break
            if not size:
                result = media_type(chunk, photo)
                if result == 'format':
                    return result
            dest.write(chunk)
            size += len(chunk)
            progress.set(min(99, size * 100 // total) if total else -2)
    if stop.get():
        return 'cancel'
    return result if not total or size == total else 'incomplete'


def download(text, output, stop, progress):
    try:
        platform, url = post(text)
    except ValueError:
        return 'invalid'
    stage = 'lookup'
    try:
        with YoutubeDL({'quiet': True, 'no_warnings': True, 'cachedir': False,
                        'ignore_no_formats_error': True,
                        'socket_timeout': 15, 'extractor_retries': 1, 'proxy': ''}) as ydl:
            extractor = EXTRACTORS[platform]()
            ydl.add_info_extractor(extractor)
            info = ydl.extract_info(url, download=False, process=False, ie_key=extractor.ie_key()) or {}
            if stop.get():
                return 'cancel'
            video = select_video(info, platform)
            media_url = video['url'] if video else select_photo(info, platform)
            if not media_url:
                return 'format'
            stage = 'transfer'
            with ydl.urlopen(media_url) as response:
                return transfer(response, output, stop, progress, photo=video is None)
    except Exception as exc:
        message = str(exc).lower()
        if platform == 'Instagram' and stage == 'lookup' and (
                "isn't available to everyone" in message or "can't be seen by certain audiences" in message):
            return 'audience:' + url
        if '429' in message or 'rate-limit' in message:
            return 'limit'
        if any(word in message for word in ('login', 'log in', 'sign in', 'private', 'protected', 'not authorized', '403', 'cookies')):
            return 'restricted'
        if 'no video' in message or 'no formats' in message:
            return 'format'
        if 'no space' in message:
            return 'space'
        if 'timed out' in message or 'timeout' in message:
            return 'timeout'
        return stage
