"""Measure the pipeline and print a markdown table for the report.

Usage:
    python scripts/measure.py --images path/to/photos --video path/to/clip.mp4
    python scripts/measure.py            # runs on the bundled fixture only
"""

import argparse
import statistics
import sys
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "backend"))

from PIL import Image  # noqa: E402

from app.anchors import suggest_anchors  # noqa: E402
from app.extraction import ExtractionMode, extract_garment  # noqa: E402
from app.validation import load_upload  # noqa: E402

SUFFIXES = {".jpg", ".jpeg", ".png", ".webp"}


def timed(function, *args, **kwargs):
    start = time.perf_counter()
    value = function(*args, **kwargs)
    return value, (time.perf_counter() - start) * 1000


def measure_images(directory: Path, mode: ExtractionMode) -> None:
    images = sorted(p for p in directory.iterdir() if p.suffix.lower() in SUFFIXES)
    if not images:
        print(f"No images found in {directory}.")
        return

    print(f"\n### Extraction, {mode.value} ({len(images)} image(s))\n")
    print("| Image | Size | Extract (ms) | Anchors (ms) | Flags |")
    print("| --- | --- | --- | --- | --- |")

    timings = []
    for path in images:
        raw = path.read_bytes()
        image = load_upload(raw, max_bytes=20_000_000, max_pixels=40_000_000)
        result, extract_ms = timed(extract_garment, image, mode)
        if "empty_mask" in result.flags:
            print(f"| {path.name} | {image.width}x{image.height} | {extract_ms:.0f} | — | empty mask |")
            continue
        _, anchor_ms = timed(suggest_anchors, result.texture)
        timings.append(extract_ms)
        flags = ", ".join(result.flags) or "—"
        print(
            f"| {path.name} | {image.width}x{image.height} | {extract_ms:.0f} | "
            f"{anchor_ms:.0f} | {flags} |"
        )

    if timings:
        print(
            f"\nExtraction: median {statistics.median(timings):.0f} ms, "
            f"min {min(timings):.0f} ms, max {max(timings):.0f} ms over {len(timings)} image(s)."
        )


def measure_video(path: Path) -> None:
    try:
        from app.runway.analyze import analyze
    except Exception as error:  # mediapipe or its libraries may be absent
        print(f"\nRunway analysis unavailable: {error}")
        return

    print(f"\n### Runway analysis, {path.name}\n")
    result, elapsed = timed(analyze, path)
    status = result.get("status")
    print(f"- Analysis time: {elapsed / 1000:.1f} s")
    print(f"- Frames sampled: {result.get('frames')}")
    print(f"- Clip length: {result.get('duration')} s")
    print(f"- Usable fraction: {result.get('valid_fraction')}")
    if status == "ok":
        print(f"- Mode: {result.get('mode')}")
        print(f"- Events reported: {len(result.get('events', []))}")
    else:
        print(f"- Abstained: {result.get('reason')} — {result.get('message')}")


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--images", type=Path, default=ROOT / "backend" / "fixtures")
    parser.add_argument("--mode", default="flat", choices=[m.value for m in ExtractionMode])
    parser.add_argument("--video", type=Path, default=None)
    args = parser.parse_args()

    measure_images(args.images, ExtractionMode(args.mode))
    if args.video:
        measure_video(args.video)


if __name__ == "__main__":
    main()
