import re
from urllib.parse import urlsplit

from yt_dlp import YoutubeDL
from yt_dlp.version import __version__


def post(text):
    """Discard tracking parameters and never pass arbitrary shared text to yt-dlp."""
    for url in re.findall(r'https://[^\s<>"]+', text[:8192], flags=re.I):
        path = re.split(r'[?#]', url.rstrip(".,!)"), 1)[0]
        ig = re.fullmatch(r'https://(?:www\.|m\.)?instagram\.com/(?:[\w.]+/)?(reels?|p|tv)/([\w-]+)/?', path, re.I | re.ASCII)
        if ig:
            kind = ig[1].lower().removesuffix('s')
            return 'Instagram', f'https://www.instagram.com/{kind}/{ig[2]}/'
        x = re.fullmatch(r'https://(?:(?:www|mobile|m)\.)?(?:x|twitter)\.com/(?:\w+|i/web)/status(?:es)?/(\d+)(?:/video/(\d+))?/?', path, re.I | re.ASCII)
        if x:
            suffix = f'/video/{x[2]}' if x[2] else ''
            return 'Twitter', f'https://x.com/i/status/{x[1]}{suffix}'
    raise ValueError('unsupported URL')


def check_engine():
    with YoutubeDL({'quiet': True, 'cachedir': False}) as ydl:
        for sample in ('https://www.instagram.com/reel/ABC123def45/', 'https://x.com/example/status/1234567890'):
            name, url = post(sample)
            if not ydl.get_info_extractor(name).suitable(url):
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


def transfer(response, output, stop, progress):
    total = int(response.headers.get('Content-Length') or 0)
    size = 0
    with open(output, 'wb') as dest:
        while not stop.get():
            chunk = response.read(131072)
            if not chunk:
                break
            if not size and chunk[4:8] != b'ftyp':
                return 'format'
            dest.write(chunk)
            size += len(chunk)
            progress.set(min(99, size * 100 // total) if total else -2)
    if stop.get():
        return 'cancel'
    return 'ok' if size and (not total or size == total) else 'incomplete'


def download(text, output, stop, progress):
    try:
        platform, url = post(text)
    except ValueError:
        return 'invalid'
    stage = 'lookup'
    try:
        with YoutubeDL({'quiet': True, 'no_warnings': True, 'cachedir': False,
                        'socket_timeout': 15, 'extractor_retries': 1, 'proxy': ''}) as ydl:
            info = ydl.extract_info(url, download=False, process=False, ie_key=platform)
            if stop.get():
                return 'cancel'
            video = select_video(info, platform)
            if not video:
                return 'format'
            stage = 'transfer'
            with ydl.urlopen(video['url']) as response:
                return transfer(response, output, stop, progress)
    except Exception as exc:
        message = str(exc).lower()
        if '429' in message or 'rate-limit' in message:
            return 'limit'
        if any(word in message for word in ('login', 'log in', 'sign in', 'private', '403', 'cookies')):
            return 'restricted'
        if 'no video' in message or 'no formats' in message:
            return 'format'
        if 'no space' in message:
            return 'space'
        if 'timed out' in message or 'timeout' in message:
            return 'timeout'
        return stage
