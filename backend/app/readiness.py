"""Model files the wardrobe pipeline needs before it can process any media.

The local worker runs offline, so the models are downloaded once during setup
and then only checked for presence. Every entry records a minimum size so a
truncated download is treated as missing instead of crashing the first import.
"""

import os
import shutil
import threading
import urllib.request
from dataclasses import dataclass
from pathlib import Path

from .category import LABELS_URL, MODEL_URL as CATEGORY_URL, cache_dir
from .runway.landmarks import MODEL_NAME as POSE_NAME, MODEL_URL as POSE_URL

U2NET_BASE = "https://github.com/danielgatis/rembg/releases/download/v0.0.0"


@dataclass(frozen=True)
class Model:
    key: str
    path: Path
    url: str
    minimum: int


def u2net_dir() -> Path:
    return Path(os.environ.get("U2NET_HOME", Path.home() / ".u2net"))


def models() -> list[Model]:
    cutouts = u2net_dir()
    cache = cache_dir()
    return [
        Model("cutout", cutouts / "u2net.onnx", f"{U2NET_BASE}/u2net.onnx", 150_000_000),
        Model("cutout_worn", cutouts / "u2net_cloth_seg.onnx", f"{U2NET_BASE}/u2net_cloth_seg.onnx", 150_000_000),
        Model("category", cache / "mobilenetv2-7.onnx", CATEGORY_URL, 10_000_000),
        Model("labels", cache / "imagenet_classes.txt", LABELS_URL, 10_000),
        Model("pose", cache / POSE_NAME, POSE_URL, 1_000_000),
    ]


def _present(model: Model) -> bool:
    try:
        return model.path.stat().st_size >= model.minimum
    except OSError:
        return False


def entry(model: Model) -> dict:
    size = model.path.stat().st_size if model.path.exists() else 0
    return {
        "key": model.key,
        "path": str(model.path),
        "ready": size >= model.minimum,
        "bytes": size,
        "minimum": model.minimum,
    }


def status() -> dict:
    items = [entry(model) for model in models()]
    return {
        "ready": all(item["ready"] for item in items),
        "install": install_state(),
        "models": items,
        "tools": {"ffmpeg": bool(shutil.which("ffmpeg")), "ffprobe": bool(shutil.which("ffprobe"))},
    }


def missing() -> list[Model]:
    return [model for model in models() if not _present(model)]


def _fetch(model: Model) -> None:
    model.path.parent.mkdir(parents=True, exist_ok=True)
    partial = model.path.with_suffix(model.path.suffix + ".part")
    urllib.request.urlretrieve(model.url, partial)
    if partial.stat().st_size < model.minimum:
        partial.unlink(missing_ok=True)
        raise RuntimeError(f"{model.key} download was incomplete")
    partial.replace(model.path)


def install(progress=None) -> list[Model]:
    """Download every missing model once. Returns the models that were fetched."""
    fetched: list[Model] = []
    for model in missing():
        if progress:
            progress(model.key, "downloading")
        _fetch(model)
        fetched.append(model)
        if progress:
            progress(model.key, "ready")
    return fetched


_lock = threading.Lock()
_install: dict = {"state": "idle", "key": None, "error": None}


def install_state() -> dict:
    with _lock:
        return dict(_install)


def start_install() -> bool:
    """Download missing models in the background. False when a run is active."""
    with _lock:
        if _install["state"] == "running":
            return False
        _install.update(state="running", key=None, error=None)

    def run() -> None:
        def progress(key: str, state: str) -> None:
            with _lock:
                _install["key"] = key if state == "downloading" else None
        try:
            install(progress)
            with _lock:
                _install.update(state="ready", key=None, error=None)
        except Exception as error:  # noqa: BLE001 - surfaced to the app
            with _lock:
                _install.update(state="failed", key=None, error=str(error))

    threading.Thread(target=run, daemon=True).start()
    return True
