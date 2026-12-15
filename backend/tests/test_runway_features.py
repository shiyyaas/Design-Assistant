import numpy as np
import pytest

from app.runway.features import FEATURE_NAMES, build_series


def pose(overrides: dict | None = None) -> dict:
    """A front-on figure, 100 px shoulder width and 100 px torso."""
    points = {
        11: (100.0, 100.0),  # left shoulder
        12: (200.0, 100.0),  # right shoulder
        23: (110.0, 200.0),  # left hip
        24: (190.0, 200.0),  # right hip
        27: (120.0, 400.0),  # left ankle
        28: (180.0, 400.0),  # right ankle
        15: (90.0, 250.0),  # left wrist
        16: (210.0, 250.0),  # right wrist
        7: (130.0, 70.0),  # left ear
        8: (170.0, 70.0),  # right ear
    }
    for index, value in (overrides or {}).items():
        if value is None:
            points.pop(int(index), None)
        else:
            points[int(index)] = value
    return {index: (x, y, 0.9) for index, (x, y) in points.items()}


def feature(frame: dict, name: str) -> float:
    series = build_series([frame], [0.0])
    return float(series.values[0, FEATURE_NAMES.index(name)])


def test_level_shoulders_and_hips_give_no_counter_rotation():
    assert feature(pose(), "counter_rotation") == 0.0


def test_counter_rotation_adds_opposing_tilts():
    # Left shoulder up 10 px and left hip down 10 px: the two lines rotate
    # against each other, which is how normal gait works.
    frame = pose({11: (100.0, 90.0), 23: (110.0, 210.0)})
    assert feature(frame, "counter_rotation") == pytest.approx(-0.199, abs=1e-3)


def test_counter_rotation_needs_the_pelvis():
    # Without hips the measure is unavailable. Falling back to shoulder tilt
    # would report normal gait as a fault, which is the bug this replaced.
    frame = pose({23: None, 24: None})
    assert np.isnan(feature(frame, "counter_rotation"))


def test_head_roll_is_relative_to_the_shoulder_line():
    # Shoulders tilted, ears level: the head is tilted relative to the body.
    frame = pose({11: (100.0, 90.0)})
    assert feature(frame, "head_roll") == pytest.approx(0.0995, abs=1e-3)


def test_head_roll_is_zero_when_the_head_follows_the_shoulders():
    frame = pose({11: (100.0, 90.0), 7: (130.0, 60.0), 8: (170.0, 70.0)})
    assert feature(frame, "head_roll") == pytest.approx(0.0, abs=1e-9)


def test_crossing_measures_lateral_separation_only():
    assert feature(pose(), "crossing") == 0.6


def test_crossing_reaches_zero_when_the_ankles_align():
    frame = pose({28: (120.0, 400.0)})
    assert feature(frame, "crossing") == 0.0


def test_crossing_ignores_depth():
    # Same lateral separation, different depth: the lateral measure must not move.
    a = feature(pose(), "crossing")
    b = feature(pose({28: (180.0, 500.0)}), "crossing")
    assert a == b


def test_stride_does_include_depth():
    assert feature(pose({28: (180.0, 500.0)}), "stride") > feature(pose(), "stride")
