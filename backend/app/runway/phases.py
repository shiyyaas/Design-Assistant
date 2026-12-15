import numpy as np

from .features import FeatureSeries
from .ingest import TARGET_FPS

MIN_PHASE_S = 1.0
SMOOTH_WINDOW = 9


def _hip_track(series: FeatureSeries) -> np.ndarray:
    """Lateral position of the body, recovered from the lean feature.

    Lean is the shoulder offset from the hips over torso length, so its running
    mean moves with the body across the frame rather than with the gait.
    """
    values = series.values[:, 0].copy()
    filled = np.where(np.isnan(values), 0.0, values)
    if SMOOTH_WINDOW > 1:
        kernel = np.ones(SMOOTH_WINDOW) / SMOOTH_WINDOW
        padded = np.pad(filled, (SMOOTH_WINDOW // 2,), mode="edge")
        filled = np.convolve(padded, kernel, mode="valid")[: len(values)]
    return filled


def segment(series: FeatureSeries) -> list[dict]:
    """Split a walk into approach, turn and return using the strongest reversal.

    This is a trajectory heuristic, not a trained classifier: it finds the point
    where the body stops travelling one way and starts travelling the other. A
    clip with no clear reversal is reported as one phase rather than forced into
    three.
    """
    track = _hip_track(series)
    total = len(track)
    if total < int(MIN_PHASE_S * TARGET_FPS) * 2:
        return [{"name": "whole", "start": 0.0, "end": round(total / TARGET_FPS, 2)}]

    window = max(3, int(0.4 * TARGET_FPS))
    best_index, best_score = None, 0.0
    for index in range(window, total - window):
        before = track[index - window : index]
        after = track[index : index + window]
        score = float(np.mean(after) - np.mean(before))
        if abs(score) > abs(best_score):
            best_index, best_score = index, score

    minimum = int(MIN_PHASE_S * TARGET_FPS)
    if best_index is None or abs(best_score) < 0.02:
        return [{"name": "whole", "start": 0.0, "end": round(total / TARGET_FPS, 2)}]
    if best_index < minimum or total - best_index < minimum:
        return [{"name": "whole", "start": 0.0, "end": round(total / TARGET_FPS, 2)}]

    return [
        {"name": "approach", "start": 0.0, "end": round(best_index / TARGET_FPS, 2)},
        {"name": "turn", "start": round(best_index / TARGET_FPS, 2),
         "end": round((best_index + window) / TARGET_FPS, 2)},
        {"name": "return", "start": round((best_index + window) / TARGET_FPS, 2),
         "end": round(total / TARGET_FPS, 2)},
    ]
