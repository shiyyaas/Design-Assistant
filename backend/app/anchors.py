import numpy as np
from PIL import Image

from .models import GarmentAnchors, Point

SHOULDER = 0.18
WAIST = 0.55
HEM = 0.92


def _extent(mask: np.ndarray, y: int) -> tuple[int, int] | None:
    xs = np.nonzero(mask[y])[0]
    if xs.size == 0:
        return None
    return int(xs[0]), int(xs[-1])


def suggest_anchors(texture: Image.Image) -> GarmentAnchors:
    """Estimate six control points from the silhouette of a cropped cutout."""
    alpha = np.asarray(texture.split()[-1])
    mask = alpha > 10
    rows = np.nonzero(mask.any(axis=1))[0]
    if rows.size == 0:
        raise ValueError("texture has no opaque pixels")

    top, bottom = int(rows[0]), int(rows[-1])
    height = max(bottom - top, 1)
    width = texture.width

    def point_at(fraction: float, side: str) -> Point:
        y = top + int(round(fraction * height))
        y = min(max(y, top), bottom)
        span = _extent(mask, y)
        if span is None:
            span = _nearest_span(mask, y, top, bottom)
        x = span[0] if side == "left" else span[1]
        return Point(x=x / width, y=(y - top) / height)

    return GarmentAnchors(
        shoulder_left=point_at(SHOULDER, "left"),
        shoulder_right=point_at(SHOULDER, "right"),
        waist_left=point_at(WAIST, "left"),
        waist_right=point_at(WAIST, "right"),
        hem_left=point_at(HEM, "left"),
        hem_right=point_at(HEM, "right"),
    )


def _nearest_span(mask: np.ndarray, y: int, top: int, bottom: int) -> tuple[int, int]:
    """Walk outwards from an empty row until a filled one is found."""
    for offset in range(1, max(bottom - top, 1)):
        for candidate in (y - offset, y + offset):
            if top <= candidate <= bottom:
                span = _extent(mask, candidate)
                if span is not None:
                    return span
    xs = np.nonzero(mask.any(axis=0))[0]
    return int(xs[0]), int(xs[-1])
