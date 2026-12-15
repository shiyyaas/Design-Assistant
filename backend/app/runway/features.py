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

FEATURE_NAMES = [
    "lean",
    "sway",
    "stride",
    "crossing",
    "arm_swing",
    "counter_rotation",
    "head_roll",
]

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
    """Turn per-frame landmarks into the feature series the analyzer compares.

    Everything is normalised so that one number means the same thing on a tall
    model filmed close and a short model filmed far away:

    - horizontal offsets divide by torso length (shoulder midpoint to hip
      midpoint), so `lean` and `sway` are roughly the tangent of a body angle
    - vertical and lateral distances divide by shoulder width

    The camera is assumed to be in front of the model. In a side view the
    lateral and depth components swap roles, and `crossing` stops meaning what
    it means here.
    """
    values = np.full((len(frames), len(FEATURE_NAMES)), np.nan)
    column = {name: index for index, name in enumerate(FEATURE_NAMES)}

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
            values[row, column["lean"]] = (shoulders[0] - hips[0]) / torso
        if hips and torso and torso > 1e-6 and ankle_l and ankle_r:
            ankles = _mid(ankle_l, ankle_r)
            values[row, column["sway"]] = (shoulders[0] - ankles[0]) / torso
        if ankle_l and ankle_r:
            values[row, column["stride"]] = _distance(ankle_l, ankle_r) / shoulder_width
            values[row, column["crossing"]] = abs(ankle_l[0] - ankle_r[0]) / shoulder_width
        if wrist_l and wrist_r and torso and torso > 1e-6:
            values[row, column["arm_swing"]] = (wrist_l[1] - wrist_r[1]) / torso

        # Shoulder tilt alone is normal gait: the shoulder girdle and pelvis
        # rotate in opposite directions, so a tilted shoulder line is the
        # mechanism, not a fault. Only the relationship between the two carries
        # information, which is why the pelvis is required here.
        shoulder_tilt = (shoulder_l[1] - shoulder_r[1]) / shoulder_width
        if hip_l and hip_r:
            pelvis_tilt = (hip_l[1] - hip_r[1]) / shoulder_width
            values[row, column["counter_rotation"]] = shoulder_tilt - pelvis_tilt
        if ear_l and ear_r:
            head_tilt = (ear_l[1] - ear_r[1]) / shoulder_width
            values[row, column["head_roll"]] = head_tilt - shoulder_tilt

    return FeatureSeries(values=values, timestamps=np.asarray(timestamps, dtype=float))
