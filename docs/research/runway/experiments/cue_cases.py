"""Illustrative endpoint policy. Inputs are reviewed labels, never raw model output."""
from math import isfinite


def cue(brief, held, visible, evidence, target=None):
    if not visible or not evidence or held is None:
        return "unseen"
    if brief not in ("continuous", "hold"):
        return "ask"
    if brief == "hold" and target is None:
        return "ask"
    lo, hi = held
    if not (isfinite(lo) and isfinite(hi) and 0 <= lo <= hi):
        raise ValueError("invalid observed hold interval")
    a, b = (0, 0) if brief == "continuous" else target
    if not (isfinite(a) and isfinite(b) and 0 <= a <= b):
        raise ValueError("invalid agreed interval")
    if hi < a:
        return "extend"
    if lo > b:
        return "release"
    if a <= lo and hi <= b:
        return "keep"
    return "uncertain"


if __name__ == "__main__":
    for args, expected in [
        (("hold", (2, 2), True, "take1", (2, 2)), "keep"),
        (("continuous", (2, 2), True, "take1"), "release"),
        ((None, (2, 2), True, "take1"), "ask"),
        (("hold", (1, 1), True, "take2", (2, 2)), "extend"),
        (("hold", (1, 2), True, "take2", (2, 2)), "uncertain"),
        (("continuous", (0, 0), True, "take3"), "keep"),
        (("continuous", (2, 2), False, "take4"), "unseen"),
        (("continuous", (2, 2), True, None), "unseen"),
    ]:
        assert cue(*args) == expected
    print("8 endpoint cases passed")
