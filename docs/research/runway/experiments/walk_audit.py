"""Run with PYTHONPATH=backend from the repo root. Synthetic examples only."""
import numpy as np
from app.runway.features import build_series, FEATURE_NAMES
from app.runway.phases import segment
from app.runway.analyze import _events_from_deltas, _drop_turn_events

points = {11: (-50, 0), 12: (50, 0), 23: (-50, 100), 24: (30, 100),
          27: (-10, 300), 28: (10, 300), 15: (-60, 150), 16: (60, 150)}


def frame(width=1, height=1, x=0, lean=0, feet=True):
    return {i: ((a+x+(lean if i in (11, 12) else 0))/width, b/height, 1.)
            for i, (a, b) in points.items() if feet or i not in (27, 28)}


def series(seq):
    return build_series(seq, np.arange(len(seq))/15)


for w, h in [(1, 1), (1280, 720), (720, 1280)]:
    f = series([frame(w, h)])
    print(w, h, "lean", round(float(f.values[0, 0]), 4))
    assert np.isclose(f.values[0, 0], (10/w)/np.hypot(10/w, 100/h))

translated = series([frame(x=min(i, 120-i)) for i in range(120)])
tilted = series([frame(lean=12*(i >= 60)) for i in range(120)])
for f in (translated, tilted):
    print(segment(f))
assert len(segment(translated)) == 1 and len(segment(tilted)) == 3
missing = series([frame(feet=False)]*120)
print("no feet core/stride", missing.valid_fraction(), missing.valid_fraction(["stride"]))
assert missing.valid_fraction() == 1 and missing.valid_fraction(["stride"]) == 0


def event(values, query):
    deltas = np.zeros((len(values), len(FEATURE_NAMES)))
    deltas[:, 0] = values
    return _events_from_deltas(deltas, list(zip(query, range(len(values)))))[0]


repeat = event([0.14]*8, [0]*8)
reverse = event([0.14, -0.14]*4, range(8))
overlap = event([0.14]*60, range(60))
print(repeat, reverse)
assert repeat["start"] == repeat["end"] and repeat["confidence"] == 1
assert reverse["magnitude"] == 0 and reverse["direction"] == "below"
assert not _drop_turn_events([overlap], segment(tilted))
print("removed on partial overlap", overlap)
