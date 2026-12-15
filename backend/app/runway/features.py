from dataclasses import dataclass

import numpy as np

from .landmarks import (
    LEFT_ANKLE,
    LEFT_EAR,
    LEFT_HIP,
    LEFT_SHOULDER,
    LEFT_WRIST,
    MIN_VISIBILITY,
    RIGHT_ANKLE,
    RIGHT_EAR,
    RIGHT_HIP,
    RIGHT_SHOULDER,
    RIGHT_WRIST,
)

FEATURE_NAMES = ["lean", "sway", "stride", "arm_swing", "shoulder_roll", "head_roll"]

# The features without which a clip cannot be judged at all.
CORE_FEATURES = ["lean", "stride"]


@dataclass
class FeatureSeries:
    values: np.ndarray  # (T, F) float, NaN where a feature is unavailable
    timestamps: np.ndarray  # (T,)

    def valid_fraction(self, names: list[str] | None = None) -> float:
        columns = [FEATURE_NAMES.index(n) for n in (names or CORE_FEATURES)]
        usable = ~np.isnan(self.values[:, columns]).all(axis=1)
        return float(usable.mean()) if len(usable) else 0.0


def _point(frame: dict, index: int) -> tuple[float, float] | None:
    value = frame.get(index)
    if value is None or value[2] < MIN_VISIBILITY:
        return None
    return value[0], value[1]


def _mid(a: tuple[float, float], b: tuple[float, float]) -> tuple[float, float]:
    return (a[0] + b[0]) / 2, (a[1] + b[1]) / 2


def _distance(a: tuple[float, float], b: tuple[float, float]) -> float:
    return float(np.hypot(a[0] - b[0], a[1] - b[1]))


def build_series(frames: list[dict | None], timestamps: list[float]) -> FeatureSeries:
    values = np.full((len(frames), len(FEATURE_NAMES)), np.nan)

    for row, frame in enumerate(frames):
        if frame is None:
            continue

        shoulder_l = _point(frame, LEFT_SHOULDER)
        shoulder_r = _point(frame, RIGHT_SHOULDER)
        hip_l = _point(frame, LEFT_HIP)
        hip_r = _point(frame, RIGHT_HIP)
        ankle_l = _point(frame, LEFT_ANKLE)
        ankle_r = _point(frame, RIGHT_ANKLE)
        wrist_l = _point(frame, LEFT_WRIST)
        wrist_r = _point(frame, RIGHT_WRIST)
        ear_l = _point(frame, LEFT_EAR)
        ear_r = _point(frame, RIGHT_EAR)

        shoulder_width = _distance(shoulder_l, shoulder_r) if shoulder_l and shoulder_r else None
        if not shoulder_width or shoulder_width < 1e-6:
            continue
        shoulders = _mid(shoulder_l, shoulder_r)

        hips = _mid(hip_l, hip_r) if hip_l and hip_r else None
        torso = _distance(shoulders, hips) if hips else None

        if hips and torso and torso > 1e-6:
            values[row, 0] = (shoulders[0] - hips[0]) / torso
        if hips and torso and torso > 1e-6 and ankle_l and ankle_r:
            ankles = _mid(ankle_l, ankle_r)
            values[row, 1] = (shoulders[0] - ankles[0]) / torso
        if ankle_l and ankle_r:
            values[row, 2] = _distance(ankle_l, ankle_r) / shoulder_width
        if wrist_l and wrist_r and torso and torso > 1e-6:
            values[row, 3] = (wrist_l[1] - wrist_r[1]) / torso
        values[row, 4] = (shoulder_l[1] - shoulder_r[1]) / shoulder_width
        if ear_l and ear_r:
            values[row, 5] = (ear_l[1] - ear_r[1]) / shoulder_width

    return FeatureSeries(values=values, timestamps=np.asarray(timestamps, dtype=float))
