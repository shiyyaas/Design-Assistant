#!/usr/bin/env python3
"""Summarise a Fashyy M0 trace CSV.

The app writes one row per presented frame. This script turns that trace into
the numbers the M0 gate asks for: median frame rate, p50/p95 overlay age,
longest hold, and pose/mask coverage.
"""

from __future__ import annotations

import argparse
import csv
import json
import statistics
from collections import Counter
from pathlib import Path


def percentile(values: list[float], fraction: float) -> float:
    if not values:
        return 0.0
    ordered = sorted(values)
    position = (len(ordered) - 1) * fraction
    lower = int(position)
    upper = min(lower + 1, len(ordered) - 1)
    weight = position - lower
    return ordered[lower] + (ordered[upper] - ordered[lower]) * weight


def median_window_fps(present_ns: list[int]) -> float:
    if len(present_ns) < 2:
        return 0.0
    start = present_ns[0]
    end = present_ns[-1]
    if end <= start:
        return 0.0
    window_ns = 1_000_000_000
    counts: list[int] = []
    cursor = start
    while cursor < end:
        stop = min(cursor + window_ns, end)
        counts.append(sum(1 for value in present_ns if cursor <= value < stop))
        cursor = stop
    if not counts:
        return 0.0
    return float(statistics.median(counts))


def load_rows(path: Path) -> list[dict[str, str]]:
    with path.open(newline="", encoding="utf-8") as handle:
        reader = csv.DictReader(handle)
        required = {"present_t_ns", "age_ms", "pose_ok", "mask_ok", "delegate", "garment"}
        missing = required - set(reader.fieldnames or ())
        if missing:
            raise SystemExit(f"{path}: missing columns: {', '.join(sorted(missing))}")
        return list(reader)


def summarise(path: Path, hold_threshold_ms: int) -> dict[str, object]:
    rows = load_rows(path)
    if not rows:
        raise SystemExit(f"{path}: no frames")

    present = [int(row["present_t_ns"]) for row in rows]
    ages = [float(row["age_ms"]) for row in rows]
    holds = [
        (later - earlier) / 1_000_000.0
        for earlier, later in zip(present, present[1:])
    ]
    duration_s = (present[-1] - present[0]) / 1_000_000_000.0 if len(present) > 1 else 0.0

    return {
        "trace": str(path),
        "frames": len(rows),
        "duration_s": round(duration_s, 3),
        "fps_median_window": round(median_window_fps(present), 2),
        "fps_overall": round((len(present) - 1) / duration_s, 2) if duration_s > 0 else 0.0,
        "age_p50_ms": round(percentile(ages, 0.50), 1),
        "age_p95_ms": round(percentile(ages, 0.95), 1),
        "age_max_ms": round(max(ages), 1),
        "hold_max_ms": round(max(holds), 1) if holds else 0.0,
        "holds_over_threshold": sum(1 for value in holds if value > hold_threshold_ms),
        "hold_threshold_ms": hold_threshold_ms,
        "pose_ok_fraction": round(
            sum(1 for row in rows if row["pose_ok"].lower() == "true") / len(rows), 3
        ),
        "mask_ok_fraction": round(
            sum(1 for row in rows if row["mask_ok"].lower() == "true") / len(rows), 3
        ),
        "delegates": dict(Counter(row["delegate"] for row in rows)),
        "garments": dict(Counter(row["garment"] for row in rows)),
    }


def print_summary(summary: dict[str, object]) -> None:
    print(f"trace: {summary['trace']}")
    print(f"frames: {summary['frames']} over {summary['duration_s']} s")
    print(
        f"fps: median window {summary['fps_median_window']} / "
        f"overall {summary['fps_overall']}"
    )
    print(
        f"overlay age: p50 {summary['age_p50_ms']} ms / "
        f"p95 {summary['age_p95_ms']} ms / max {summary['age_max_ms']} ms"
    )
    print(
        f"hold: max {summary['hold_max_ms']} ms / "
        f"{summary['holds_over_threshold']} over {summary['hold_threshold_ms']} ms"
    )
    print(
        f"pose ok: {summary['pose_ok_fraction']:.1%} / "
        f"mask ok: {summary['mask_ok_fraction']:.1%}"
    )
    print(f"delegate: {summary['delegates']}")
    print(f"garment: {summary['garments']}")


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("trace", type=Path, help="CSV written by the M0 app")
    parser.add_argument(
        "--hold-threshold-ms",
        type=int,
        default=150,
        help="count holds longer than this (default: 150)",
    )
    parser.add_argument("--json", type=Path, help="also write the summary as JSON")
    args = parser.parse_args()

    summary = summarise(args.trace, args.hold_threshold_ms)
    print_summary(summary)
    if args.json:
        args.json.write_text(json.dumps(summary, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
