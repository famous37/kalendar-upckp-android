"""Compact offline artwork policy; source originals remain in the editorial cache."""
import io
from PIL import Image

MAX_IMAGES = 249
TOTAL_BYTES = 32 * 1024 * 1024


def profile(item):
    return (1280, 640, 96 * 1024) if item.get("paschaOffsets") else (960, 480, 48 * 1024)


def encode_webp(image, item):
    maximum, minimum, limit = profile(item)
    size = min(maximum, max(image.size))
    floor = min(minimum, size)
    while True:
        candidate = image.copy()
        candidate.thumbnail((size, size), Image.Resampling.LANCZOS)
        for quality in (84, 78, 72, 68):
            output = io.BytesIO()
            candidate.save(output, "WEBP", quality=quality, method=6)
            data = output.getvalue()
            if len(data) <= limit:
                return candidate, data, quality
        if size <= floor:
            raise ValueError(f"Artwork cannot fit quality/size floor: {item['id']}")
        size = max(floor, int(size * 0.85))


def require_budget(image_count, byte_count):
    if image_count > MAX_IMAGES or byte_count > TOTAL_BYTES:
        raise ValueError(f"Artwork budget exceeded: {image_count} images, {byte_count} bytes")


def require_quality_dimensions(size, artwork_id):
    if min(size) < 240 or max(size) < 400:
        raise ValueError(f"Insufficient actual artwork resolution: {artwork_id} {size}")
