from dataclasses import dataclass
from enum import Enum
from functools import lru_cache

import numpy as np
from PIL import Image
from rembg import new_session, remove


class ExtractionMode(str, Enum):
    FLAT = "flat"
    WORN_UPPER = "worn_upper"
    WORN_LOWER = "worn_lower"
    WORN_FULL = "worn_full"


_MODELS: dict[ExtractionMode, tuple[str, dict]] = {
    ExtractionMode.FLAT: ("u2net", {}),
    ExtractionMode.WORN_UPPER: ("u2net_cloth_seg", {"cc": "upper"}),
    ExtractionMode.WORN_LOWER: ("u2net_cloth_seg", {"cc": "lower"}),
    ExtractionMode.WORN_FULL: ("u2net_cloth_seg", {"cc": "full"}),
}

# Above this share of the cutout, the skin test is assumed to be eating the
# garment itself rather than a stray forearm, and is skipped.
MAX_SKIN_FRACTION = 0.35


@dataclass
class ExtractionResult:
    texture: Image.Image
    flags: list[str]
    removed_skin_fraction: float


@lru_cache(maxsize=2)
def _session(model: str):
    return new_session(model)


def _alpha_bounds(alpha: np.ndarray) -> tuple[int, int, int, int] | None:
    ys, xs = np.nonzero(alpha > 10)
    if xs.size == 0:
        return None
    return int(xs.min()), int(ys.min()), int(xs.max()) + 1, int(ys.max()) + 1


def _strip_skin(rgba: Image.Image) -> tuple[Image.Image, float]:
    """Drop skin-toned pixels the clothing parser kept as garment.

    Colour alone cannot separate a forearm from a peach garment, so the result
    is refused when it would remove a large share of the mask.
    """
    arr = np.asarray(rgba).astype(np.float32)
    r, g, b = arr[..., 0], arr[..., 1], arr[..., 2]
    luma = 0.299 * r + 0.587 * g + 0.114 * b
    cb = 128 - 0.168736 * r - 0.331264 * g + 0.5 * b
    cr = 128 + 0.5 * r - 0.418688 * g - 0.081312 * b

    skin = (luma > 50) & (cb >= 77) & (cb <= 135) & (cr >= 133) & (cr <= 180)
    opaque = arr[..., 3] > 10
    total = int(opaque.sum())
    if total == 0:
        return rgba, 0.0

    hit = skin & opaque
    fraction = float(hit.sum()) / total
    if fraction == 0.0 or fraction > MAX_SKIN_FRACTION:
        return rgba, 0.0

    out = arr.copy()
    out[..., 3] = np.where(hit, 0, out[..., 3])
    return Image.fromarray(out.astype(np.uint8), "RGBA"), fraction


def extract_garment(image: Image.Image, mode: ExtractionMode) -> ExtractionResult:
    model, options = _MODELS[mode]
    cutout = remove(image, session=_session(model), **options).convert("RGBA")

    removed = 0.0
    if mode is not ExtractionMode.FLAT:
        cutout, removed = _strip_skin(cutout)

    alpha = np.asarray(cutout.split()[-1])
    bounds = _alpha_bounds(alpha)
    if bounds is None:
        return ExtractionResult(cutout, ["empty_mask"], removed)

    coverage = float((alpha > 10).sum()) / alpha.size
    flags: list[str] = []
    if coverage > 0.95:
        flags.append("mask_covers_frame")
    if coverage < 0.01:
        flags.append("subject_too_small")
    if removed > 0:
        flags.append("skin_removed")

    texture = cutout.crop(bounds)
    return ExtractionResult(texture, flags, removed)
