from yt_dlp.extractor.instagram import InstagramIE
from yt_dlp.extractor.twitter import TwitterIE


# These hooks expose photo metadata that the pinned yt-dlp extractors already fetch.
class InstagramPhotosIE(InstagramIE):
    def _extract_product_media(self, product_media):
        info = super()._extract_product_media(product_media)
        is_photo = product_media.get('media_type') in (1, '1') or product_media.get('is_video') is False
        if is_photo and not info['formats']:
            # yt-dlp reverses Instagram's preferred-first order for thumbnails.
            # Restore it so photos without dimensions keep Instagram's preference.
            info['photos'] = list(reversed(info['thumbnails']))
        return info


class TwitterPhotosIE(TwitterIE):
    def _extract_status(self, twid):
        status = super()._extract_status(twid)
        # Syndication flattens quoted attachments into extended_entities. Use
        # its original mediaDetails when present to keep the post's own photos.
        if 'mediaDetails' in status or 'quoted_tweet' in status:
            self._attachments = status.get('mediaDetails') or []
        else:
            self._attachments = (status.get('extended_entities') or {}).get('media') or []
        return status

    def _real_extract(self, url):
        post_id, index = self._match_valid_url(url).group('id', 'index')
        if '/photo/' in url:
            self._extract_status(post_id)
            position = int(index) - 1
            attachments = self._attachments[position:position + 1] if position >= 0 else []
            return {'id': post_id, 'photos': self._photos(attachments)}

        info = super()._real_extract(url)
        if not index:
            info['photos'] = self._photos(self._attachments)
        return info

    @staticmethod
    def _photos(attachments):
        return [{'url': item['media_url_https']} for item in attachments
                if isinstance(item, dict) and item.get('type') == 'photo'
                and isinstance(item.get('media_url_https'), str)]
