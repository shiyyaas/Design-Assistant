"""From repo root use PYTHONPATH=backend python docs/research/runway/experiments/compare_walks.py"""
import numpy as np
from app.runway.align import align
from app.runway.features import FEATURE_NAMES

# Synthetic distinct states, sampled at 15 Hz. No landmark detection or event filtering.
ref = np.tile(np.linspace(0, 1, 90)[:, None], (1, len(FEATURE_NAMES)))
arm = FEATURE_NAMES.index("arm_swing")
altered = ref.copy()
altered[30:45, arm] += 0.35
hidden = altered.copy()
hidden[30:45, arm] = np.nan
gap = ref.copy()
gap[35] = np.nan
for name, query, expected in [
    ("same", ref, 0),
    ("pause", np.repeat(ref, [1]*44 + [16] + [1]*45, axis=0), 0),
    ("half speed", np.repeat(ref, 2, axis=0), 0),
    ("changed arm", altered, 0.75),
    ("hidden arm", hidden, 0),
    ("missing row", gap, None),
]:
    result = align(query, ref)
    if result is None:
        assert expected is None
        print(name, "no path")
        continue
    assert np.isclose(result.cost, expected)
    print(name, "seconds added", (len(query)-len(ref))/15, "cost", round(result.cost, 4),
          "arm coverage", round(np.isfinite(query[:, arm]).mean(), 3))
