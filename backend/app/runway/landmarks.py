import os
import urllib.request
from pathlib import Path

import numpy as np

from ..errors import ApiError

MODEL_NAME = "pose_landmarker_lite.task"
MODEL_URL = (
    "https://storage.googleapis.com/mediapipe-models/pose_landmarker/"
    "pose_landmarker_lite/float16/1/pose_landmarker_lite.task"
)


def cache_dir() -> Path:
    return Path(os.environ.get("WARDROBE_MODEL_CACHE", Path.home() / ".cache" / "wardrobe"))


LEFT_SHOULDER, RIGHT_SHOULDER = 11, 12
LEFT_HIP, RIGHT_HIP = 23, 24
LEFT_ANKLE, RIGHT_ANKLE = 27, 28
LEFT_WRIST, RIGHT_WRIST = 15, 16
LEFT_EAR, RIGHT_EAR = 7, 8

MIN_VISIBILITY = 0.5


def _model_path() -> Path:
    explicit = os.environ.get("WARDROBE_POSE_MODEL")
    return Path(explicit) if explicit else cache_dir() / MODEL_NAME


def _ensure_model() -> Path:
    """Return the pose model, fetching it on first use.

    A deployed container starts with an empty cache, so requiring a manual
    download would leave the runway feature broken until someone noticed.
    """
    path = _model_path()
    if path.exists():
        return path
    try:
        path.parent.mkdir(parents=True, exist_ok=True)
        partial = path.with_suffix(path.suffix + ".part")
        urllib.request.urlretrieve(MODEL_URL, partial)
        partial.replace(path)
    except Exception as error:
        raise ApiError(
            "pose_model_missing",
            f"Could not fetch the pose model ({error}). Set WARDROBE_POSE_MODEL to a local copy.",
            503,
        ) from error
    return path


def _new_landmarker():
    import mediapipe as mp
    from mediapipe.tasks.python import BaseOptions
    from mediapipe.tasks.python.vision import (
        PoseLandmarker,
        PoseLandmarkerOptions,
        RunningMode,
    )

    model = _ensure_model()
    options = PoseLandmarkerOptions(
        base_options=BaseOptions(model_asset_path=str(model)),
        running_mode=RunningMode.VIDEO,
        num_poses=1,
        min_pose_detection_confidence=0.3,
        min_tracking_confidence=0.3,
    )
    return PoseLandmarker.create_from_options(options)


def extract(frames) -> list[dict | None]:
    """Return one landmark dict per frame, or None when no pose is found.

    A tracker is created per clip: MediaPipe requires increasing timestamps, so
    reusing one across two videos restarts the clock and is rejected.
    """
    import mediapipe as mp

    landmarker = _new_landmarker()
    out: list[dict | None] = []
    try:
        out = _run(landmarker, frames, mp)
    finally:
        landmarker.close()
    return out


def _run(landmarker, frames, mp) -> list[dict | None]:
    out: list[dict | None] = []
    for timestamp, frame in frames:
        image = mp.Image(image_format=mp.ImageFormat.SRGB, data=np.ascontiguousarray(frame))
        result = landmarker.detect_for_video(image, int(timestamp * 1000))
        if not result.pose_landmarks:
            out.append(None)
            continue
        points = result.pose_landmarks[0]
        out.append(
            {
                index: (
                    float(point.x),
                    float(point.y),
                    float(getattr(point, "visibility", 0.0)),
                )
                for index, point in enumerate(points)
            }
        )
    return out
