import io

from PIL import Image, ImageOps

from .errors import ApiError

ALLOWED_FORMATS = {"JPEG", "PNG", "WEBP"}


def load_upload(raw: bytes, *, max_bytes: int, max_pixels: int) -> Image.Image:
    """Decode an upload into an upright RGB image with metadata discarded."""
    if not raw:
        raise ApiError("empty_upload", "The file was empty.", 400)
    if len(raw) > max_bytes:
        raise ApiError(
            "file_too_large",
            f"The file is larger than {max_bytes // (1024 * 1024)} MB.",
            413,
        )

    try:
        image = Image.open(io.BytesIO(raw))
        image.load()
    except Exception:
        raise ApiError("unreadable_image", "That file is not a readable image.", 415)

    if image.format not in ALLOWED_FORMATS:
        raise ApiError(
            "unsupported_format",
            "Use a JPEG, PNG or WebP photograph.",
            415,
        )

    width, height = image.size
    if width * height > max_pixels:
        raise ApiError(
            "image_too_large",
            f"The image is {width}x{height}; the limit is {max_pixels} pixels.",
            413,
        )
    if min(width, height) < 64:
        raise ApiError("image_too_small", "That image is too small to work with.", 422)

    # Re-encoding from scratch drops EXIF, ICC and any embedded thumbnail.
    upright = ImageOps.exif_transpose(image).convert("RGB")
    return upright


def encode_png(image: Image.Image) -> bytes:
    buffer = io.BytesIO()
    image.save(buffer, format="PNG", optimize=True)
    return buffer.getvalue()
