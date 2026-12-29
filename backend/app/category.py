import os
import urllib.request
from functools import lru_cache
from pathlib import Path

import numpy as np
from PIL import Image

from .models import Category



def cache_dir() -> Path:
    return Path(os.environ.get("WARDROBE_MODEL_CACHE", Path.home() / ".cache" / "wardrobe"))

MODEL_URL = (
    "https://github.com/onnx/models/raw/main/validated/vision/classification/"
    "mobilenet/model/mobilenetv2-7.onnx"
)
LABELS_URL = "https://raw.githubusercontent.com/pytorch/hub/master/imagenet_classes.txt"

MEAN = np.array([0.485, 0.456, 0.406], dtype=np.float32)
STD = np.array([0.229, 0.224, 0.225], dtype=np.float32)
TOP_K = 5
MIN_CONFIDENCE = 0.25

# ImageNet does not have a garment taxonomy, so this is a keyword map over the
# classes it does have. Coverage is thin by design: an unmatched result
# abstains rather than guessing.
_EXCLUDE = {"book jacket", "jersey knit fabric"}
_RULES: list[tuple[tuple[str, ...], Category]] = [
    (("jersey", "sweatshirt", "cardigan", "sweater", "tank top", "polo"), Category.TOPS),
    (("jean", "miniskirt", "overskirt", "hoopskirt", "sarong", "swimming trunks"), Category.BOTTOMS),
    (("cloak", "fur coat", "lab coat", "trench coat", "poncho", "suit", "parka"), Category.OUTERWEAR),
    (("gown", "kimono", "dress"), Category.DRESSES),
]


def _ensure(filename: str, url: str) -> Path:
    cache = cache_dir()
    cache.mkdir(parents=True, exist_ok=True)
    target = cache / filename
    if not target.exists():
        partial = target.with_suffix(target.suffix + ".part")
        urllib.request.urlretrieve(url, partial)
        partial.replace(target)
    return target


@lru_cache(maxsize=1)
def _session():
    import onnxruntime as ort

    return ort.InferenceSession(
        str(_ensure("mobilenetv2-7.onnx", MODEL_URL)),
        providers=["CPUExecutionProvider"],
    )


@lru_cache(maxsize=1)
def _labels() -> list[str]:
    text = _ensure("imagenet_classes.txt", LABELS_URL).read_text()
    return [line.strip() for line in text.splitlines() if line.strip()]


def _preprocess(image: Image.Image) -> np.ndarray:
    rgb = image.convert("RGB")
    width, height = rgb.size
    scale = 256 / min(width, height)
    resized = rgb.resize((max(1, round(width * scale)), max(1, round(height * scale))))
    left = (resized.width - 224) // 2
    top = (resized.height - 224) // 2
    crop = resized.crop((left, top, left + 224, top + 224))

    array = np.asarray(crop, dtype=np.float32) / 255.0
    array = (array - MEAN) / STD
    return array.transpose(2, 0, 1)[None, ...]


def suggest_category(image: Image.Image) -> tuple[Category, float] | None:
    """Return a category and its confidence, or None when the model abstains."""
    session = _session()
    logits = session.run(None, {session.get_inputs()[0].name: _preprocess(image)})[0][0]
    top = np.argsort(logits)[-TOP_K:][::-1]
    shifted = logits - logits.max()
    probabilities = np.exp(shifted) / np.exp(shifted).sum()
    labels = _labels()

    for index in top:
        label = labels[index].lower()
        if label in _EXCLUDE:
            continue
        for patterns, category in _RULES:
            if any(pattern in label for pattern in patterns):
                confidence = float(probabilities[index])
                return (category, confidence) if confidence >= MIN_CONFIDENCE else None
    return None
