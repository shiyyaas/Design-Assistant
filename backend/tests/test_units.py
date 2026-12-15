import io

import pytest
from PIL import Image

from app.anchors import suggest_anchors
from app.errors import ApiError
from app.extraction import ExtractionMode, extract_garment
from app.validation import load_upload


def png_bytes(size=(200, 300), colour=(120, 80, 40)) -> bytes:
    buffer = io.BytesIO()
    Image.new("RGB", size, colour).save(buffer, format="PNG")
    return buffer.getvalue()


def test_load_upload_rejects_undecodable_bytes():
    with pytest.raises(ApiError) as exc:
        load_upload(b"not an image", max_bytes=10_000, max_pixels=10_000)
    assert exc.value.code == "unreadable_image"


def test_load_upload_rejects_oversized_file():
    with pytest.raises(ApiError) as exc:
        load_upload(png_bytes(), max_bytes=100, max_pixels=10_000)
    assert exc.value.code == "file_too_large"


def test_load_upload_rejects_too_many_pixels():
    with pytest.raises(ApiError) as exc:
        load_upload(png_bytes(), max_bytes=10_000, max_pixels=100)
    assert exc.value.code == "image_too_large"


def test_load_upload_rejects_tiny_image():
    with pytest.raises(ApiError) as exc:
        load_upload(png_bytes(size=(32, 32)), max_bytes=10_000, max_pixels=10_000)
    assert exc.value.code == "image_too_small"


def test_load_upload_returns_rgb():
    image = load_upload(png_bytes(), max_bytes=10_000, max_pixels=100_000)
    assert image.mode == "RGB"
    assert image.size == (200, 300)


def test_anchors_are_inside_the_texture_and_ordered():
    image = Image.new("RGBA", (400, 600), (0, 0, 0, 0))
    image.paste((10, 20, 30, 255), (100, 50, 300, 550))
    anchors = suggest_anchors(image)

    for name in ("shoulder", "waist", "hem"):
        left = getattr(anchors, f"{name}_left")
        right = getattr(anchors, f"{name}_right")
        assert 0.0 <= left.x <= 1.0 and 0.0 <= left.y <= 1.0
        assert left.x < right.x

    assert anchors.shoulder_left.y < anchors.waist_left.y < anchors.hem_left.y


def test_anchors_reject_an_empty_texture():
    with pytest.raises(ValueError):
        suggest_anchors(Image.new("RGBA", (10, 10), (0, 0, 0, 0)))
