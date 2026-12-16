"""PhysioNet gaitdb 1.0.0. See WALK-10.md for attribution and reproduction."""
import hashlib
from pathlib import Path
import sys
import numpy as np

root = Path(sys.argv[1])
checks = {name: sha for sha, name in
          (line.split() for line in (root / "SHA256SUMS.txt").read_text().splitlines())}
series = []
for name in ("y1-23", "y2-29", "y3-23", "y4-21", "y5-26"):
    path = root / (name + "-si.txt")
    if hashlib.sha256(path.read_bytes()).hexdigest() != checks[path.name]:
        raise ValueError(path.name)
    durations = np.loadtxt(path)[:, 1]
    assert np.all(np.isfinite(durations) & (durations > 0))
    series.append(durations)
print("strides", [len(s) for s in series], sum(map(len, series)))
for fps in (15, 30, 60):
    errors = []
    for durations in series:
        events = np.r_[0., durations.cumsum()]
        for phase in np.arange(20) / 20:
            sampled = np.diff(np.rint(events * fps + phase)) / fps
            errors.extend(abs(sampled - durations) * 1000)
    print(fps, "mean and p95 absolute error ms", round(float(np.mean(errors)), 2),
          round(float(np.percentile(errors, 95)), 2))
