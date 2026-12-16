"""Compare two independent event reviews. No arguments runs an illustrative fixture."""
import csv
from collections import Counter
from math import isfinite
from statistics import median
import sys

FIELDS = "walker,session,take,split,anchor,reviewer,seconds,visibility,decision".split(",")


def audit(rows):
    splits, pairs, reviewers = {}, {}, set()
    for row in rows:
        if len(row) != len(FIELDS):
            raise ValueError("wrong column count")
        walker, session, take, split, anchor, reviewer, seconds, view, decision = row
        if not all(row[:6]) or split not in {"train", "dev", "test"}:
            raise ValueError("missing identifier or invalid split")
        if splits.setdefault(walker, split) != split:
            raise ValueError("walker appears in multiple splits")
        if view not in {"clear", "partial", "hidden"} or decision not in {"keep", "cue", "unclear"}:
            raise ValueError("invalid review label")
        if view != "clear" and decision != "unclear":
            raise ValueError("unsupported decision")
        time = float(seconds) if seconds else None
        if time is not None and (not isfinite(time) or time < 0):
            raise ValueError("invalid timestamp")
        if view == "clear" and time is None:
            raise ValueError("missing timestamp")
        pair = pairs.setdefault((walker, session, take, anchor), {})
        if reviewer in pair:
            raise ValueError("duplicate review")
        reviewers.add(reviewer)
        pair[reviewer] = time, view, decision
    if len(reviewers) != 2 or any(len(p) != 2 for p in pairs.values()):
        raise ValueError("expected the same two reviewers on every anchor")
    counts, offsets = Counter(), []
    for pair in pairs.values():
        (ta, va, a), (tb, vb, b) = (pair[r] for r in sorted(reviewers))
        if va != vb:
            counts["visibility disagreement"] += 1
        if va == vb == "clear":
            offsets.append(abs(ta - tb))
            counts[a + "/" + b] += 1
        else:
            counts["limited visibility"] += 1
    return len(pairs), len(offsets), round(median(offsets), 4) if offsets else None, dict(counts)


if __name__ == "__main__":
    if len(sys.argv) == 2:
        with open(sys.argv[1], newline="") as source:
            rows = csv.reader(source)
            if next(rows) != FIELDS:
                raise ValueError("unexpected header")
            print(audit(rows))
    else:
        sample = [line.split(",") for line in (
            "w1,s1,t1,dev,arrival,A,2.00,clear,keep",
            "w1,s1,t1,dev,arrival,B,2.04,clear,cue",
            "w1,s1,t1,dev,exit,A,,hidden,unclear",
            "w1,s1,t1,dev,exit,B,3.20,clear,keep",
        )]
        result = audit(sample)
        assert result == (2, 1, .04, {"keep/cue": 1, "limited visibility": 1,
                                      "visibility disagreement": 1})
        for invalid in (sample[:-1], sample + sample[:1],
                        sample[:3] + [sample[3][:3] + ["test"] + sample[3][4:]]):
            try:
                audit(invalid)
            except ValueError:
                continue
            raise AssertionError("invalid fixture accepted")
        print(result)
