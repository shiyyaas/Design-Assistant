#!/usr/bin/env python3
"""How much memory does the runway step need when it keeps every frame?

`analyze._series_for` materialises the sampled frames into a list before pose
extraction, so peak memory grows with clip length. This runs the same clip
twice in separate processes, once with the list and once with a generator, and
reports the peak resident set of each.

    python experiments/size/runway_memory.py --backend backend \
        --clip clip.mp4 --models ~/.cache/wardrobe --json runway-memory.json
"""

import argparse
import json
import os
import resource
import subprocess
import sys
import time
from pathlib import Path


def child(mode: str, backend: Path, clip: Path, models: Path) -> int:
    sys.path.insert(0, str(backend))
    os.environ.setdefault("WARDROBE_MODEL_CACHE", str(models))
    os.environ.setdefault("WARDROBE_POSE_MODEL", str(models / "pose_landmarker_lite.task"))

    from app.runway.ingest import probe, sample_frames
    from app.runway.landmarks import extract

    info = probe(clip)
    start = time.perf_counter()
    if mode == "list":
        frames = list(sample_frames(clip, info))
        landmarks = extract(frames)
        del frames
    else:
        timestamps: list[float] = []

        def stream():
            for timestamp, frame in sample_frames(clip, info):
                timestamps.append(timestamp)
                yield timestamp, frame

        landmarks = extract(stream())
    elapsed = time.perf_counter() - start
    peak = resource.getrusage(resource.RUSAGE_SELF).ru_maxrss * 1024
    print(
        json.dumps(
            {
                "mode": mode,
                "seconds": round(elapsed, 2),
                "frames": len(landmarks),
                "peak_bytes": peak,
                "frame_bytes": info.width * info.height * 3,
            }
        ),
        flush=True,
    )
    return 0


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--backend", type=Path, default=Path("backend"))
    parser.add_argument("--clip", type=Path, required=True)
    parser.add_argument("--models", type=Path, required=True)
    parser.add_argument("--json", type=Path, default=None)
    parser.add_argument("--mode", default=None, help="internal: run one measurement in this process")
    args = parser.parse_args()

    if args.mode:
        return child(args.mode, args.backend.resolve(), args.clip.resolve(), args.models.resolve())

    results = {}
    for mode in ("list", "stream"):
        completed = subprocess.run(
            [
                sys.executable, __file__, "--mode", mode,
                "--backend", str(args.backend), "--clip", str(args.clip), "--models", str(args.models),
            ],
            capture_output=True,
            text=True,
        )
        if completed.returncode != 0:
            results[mode] = {"error": completed.stderr.strip().splitlines()[-1] if completed.stderr else "failed"}
            continue
        results[mode] = json.loads(completed.stdout.strip().splitlines()[-1])

    report = {"clip": str(args.clip), "results": results}
    listed = results.get("list", {})
    streamed = results.get("stream", {})
    if "peak_bytes" in listed and "peak_bytes" in streamed:
        report["saved_bytes"] = listed["peak_bytes"] - streamed["peak_bytes"]
        report["per_frame_bytes"] = listed.get("frame_bytes")
        report["arithmetic_120s_bytes"] = int(120 * 15 * listed.get("frame_bytes", 0))

    print(json.dumps(report, indent=2))
    if args.json:
        args.json.write_text(json.dumps(report, indent=2))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
