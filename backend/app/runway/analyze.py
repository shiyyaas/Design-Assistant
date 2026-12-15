import os
from pathlib import Path

import numpy as np

from .align import align
from .features import CORE_FEATURES, FEATURE_NAMES, FeatureSeries, build_series
from .ingest import TARGET_FPS, probe, sample_frames
from .landmarks import extract
from .phases import segment as segment_phases

# Thresholds apply to the difference between the clip and its reference, not to
# an absolute value. Two of them are scaled from published variation in normal
# walking, so they mean something rather than being invented:
#
#   lean   trunk obliquity in normal gait is 3.3 +/- 1.4 degrees (Chung et al.
#          2010); tan(1.4) = 0.024, and three standard deviations is 0.073
#   sway   lateral head sway is 6.0 +/- 1.7 cm (Murray et al. 1964); over a
#          47 cm torso that is 0.036, and three standard deviations is 0.108
#
# The rest are the smallest difference a reviewer would call visible. They stay
# provisional until annotated clips exist to calibrate against.
THRESHOLDS = {
    "lean": 0.07,
    "sway": 0.10,
    "stride": 0.18,
    "crossing": 0.15,
    "arm_swing": 0.15,
    "counter_rotation": 0.12,
    "head_roll": 0.10,
}
MIN_VALID_FRACTION = float(os.environ.get("WARDROBE_RUNWAY_MIN_VALID", 0.60))
MIN_FRAMES = int(os.environ.get("WARDROBE_RUNWAY_MIN_FRAMES", 30))
MIN_EVENT_FRAMES = 8


def _series_for(path: Path) -> tuple[FeatureSeries, int]:
    info = probe(path)
    frames = list(sample_frames(path, info))
    landmarks = extract(frames)
    series = build_series(landmarks, [timestamp for timestamp, _ in frames])
    return series, len(frames)


def _runs(mask: np.ndarray, minimum: int) -> list[tuple[int, int]]:
    spans: list[tuple[int, int]] = []
    start = None
    for index, flag in enumerate(mask):
        if flag and start is None:
            start = index
        elif not flag and start is not None:
            if index - start >= minimum:
                spans.append((start, index - 1))
            start = None
    if start is not None and len(mask) - start >= minimum:
        spans.append((start, len(mask) - 1))
    return spans


def _events_from_deltas(deltas: np.ndarray, path: list[tuple[int, int]]) -> list[dict]:
    events: list[dict] = []
    for column, name in enumerate(FEATURE_NAMES):
        column_values = deltas[:, column]
        threshold = THRESHOLDS[name]
        for start, end in _runs(np.abs(column_values) > threshold, MIN_EVENT_FRAMES):
            segment = column_values[start : end + 1]
            magnitude = float(np.nanmean(segment))
            first_frame = path[start][0]
            last_frame = path[end][0]
            events.append(
                {
                    "metric": name,
                    "start": round(first_frame / TARGET_FPS, 2),
                    "end": round(last_frame / TARGET_FPS, 2),
                    "direction": "above" if magnitude > 0 else "below",
                    "magnitude": round(abs(magnitude), 3),
                    "confidence": round(min(1.0, abs(magnitude) / (2 * threshold)), 2),
                }
            )
    events.sort(key=lambda event: event["start"])
    return events


def _events_from_self(series: FeatureSeries) -> list[dict]:
    """Without a reference, flag the parts of the walk that depart from its own median."""
    events: list[dict] = []
    for column, name in enumerate(FEATURE_NAMES):
        column_values = series.values[:, column]
        if np.isnan(column_values).all():
            continue
        median = float(np.nanmedian(column_values))
        spread = float(np.nanstd(column_values))
        if spread < 1e-6:
            continue
        departure = np.abs(column_values - median) / spread
        for start, end in _runs(departure > 2.0, MIN_EVENT_FRAMES):
            segment = column_values[start : end + 1]
            magnitude = float(np.nanmean(segment) - median)
            events.append(
                {
                    "metric": name,
                    "start": round(start / TARGET_FPS, 2),
                    "end": round(end / TARGET_FPS, 2),
                    "direction": "above" if magnitude > 0 else "below",
                    "magnitude": round(abs(magnitude), 3),
                    "confidence": round(min(1.0, abs(magnitude) / (2 * spread)), 2),
                }
            )
    events.sort(key=lambda event: event["start"])
    return events


# One gait cycle, about 1.03 s in normal adult walking (Murray et al. 1964).
# After a turn the body is still unwinding for roughly that long, so the window
# extends past the turn itself rather than stopping at its end.
SETTLE_SECONDS = 1.0


def _drop_turn_events(events: list[dict], phases: list[dict], margin: float = SETTLE_SECONDS) -> list[dict]:
    """Discard events inside the turn and while the body settles after it.

    Turning rotates the shoulders and head by construction, so a shoulder tilt
    reported during a turn is the turn, not a fault. Measured on a real runway
    clip, every event fired inside the turn window before this filter existed.
    """
    turn = next((phase for phase in phases if phase["name"] == "turn"), None)
    if turn is None:
        return events
    low = turn["start"] - margin
    high = turn["end"] + margin
    return [event for event in events if event["end"] < low or event["start"] > high]


def _summary(series: FeatureSeries) -> dict:
    summary = {}
    for column, name in enumerate(FEATURE_NAMES):
        column_values = series.values[:, column]
        if np.isnan(column_values).all():
            summary[name] = None
            continue
        summary[name] = {
            "mean": round(float(np.nanmean(column_values)), 3),
            "spread": round(float(np.nanstd(column_values)), 3),
        }
        if name == "crossing":
            # The tightest lateral ankle separation in the clip. A walk that
            # crosses the centre line spends part of each step close to zero.
            summary[name]["tightest"] = round(float(np.nanpercentile(column_values, 5)), 3)
    return summary


def analyze(query_path: Path, reference_path: Path | None = None) -> dict:
    series, frame_count = _series_for(query_path)
    valid_fraction = series.valid_fraction()
    duration = frame_count / TARGET_FPS

    if frame_count < MIN_FRAMES:
        return {
            "status": "abstained",
            "reason": "too_short",
            "message": "The clip is too short to judge. Record at least three seconds.",
            "frames": frame_count,
            "duration": round(duration, 2),
            "valid_fraction": round(valid_fraction, 3),
        }
    if valid_fraction < MIN_VALID_FRACTION:
        return {
            "status": "abstained",
            "reason": "insufficient_visibility",
            "message": (
                "The hips and shoulders are not visible for enough of the clip. "
                "Record the whole body, from head to feet, against a plain background."
            ),
            "frames": frame_count,
            "duration": round(duration, 2),
            "valid_fraction": round(valid_fraction, 3),
        }

    phases = segment_phases(series)

    if reference_path is None:
        return {
            "status": "ok",
            "mode": "self",
            "frames": frame_count,
            "duration": round(duration, 2),
            "valid_fraction": round(valid_fraction, 3),
            "summary": _summary(series),
            "phases": phases,
            "events": _drop_turn_events(_events_from_self(series), phases),
        }

    reference_series, reference_frames = _series_for(reference_path)
    reference_valid = reference_series.valid_fraction()
    if reference_frames < MIN_FRAMES or reference_valid < MIN_VALID_FRACTION:
        return {
            "status": "abstained",
            "reason": "reference_insufficient_visibility",
            "message": "The reference clip could not be read well enough to compare against.",
            "frames": frame_count,
            "duration": round(duration, 2),
            "valid_fraction": round(valid_fraction, 3),
        }

    alignment = align(series.values, reference_series.values)
    if alignment is None:
        return {
            "status": "abstained",
            "reason": "no_alignment",
            "message": "The two clips could not be lined up. They may not show the same movement.",
            "frames": frame_count,
            "duration": round(duration, 2),
            "valid_fraction": round(valid_fraction, 3),
        }

    return {
        "status": "ok",
        "mode": "reference",
        "frames": frame_count,
        "duration": round(duration, 2),
        "valid_fraction": round(valid_fraction, 3),
        "alignment_cost": round(alignment.cost, 4),
        "summary": _summary(series),
        "phases": phases,
        "events": _drop_turn_events(_events_from_deltas(alignment.deltas, alignment.path), phases),
    }
