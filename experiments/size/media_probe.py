#!/usr/bin/env python3
"""Can the runway pipeline read clips without the bundled FFmpeg binaries?

The worker ships ffmpeg.exe and ffprobe.exe (about 210 MB). OpenCV already
carries its own FFmpeg build, so this compares metadata, sampled frames and
timing between the two paths on the same clip.

    python experiments/size/media_probe.py --clip clip.mp4 --json media.json
"""

import argparse
import json
import subprocess
import time
from pathlib import Path

import numpy as np

TARGET_FPS = 15.0
MAX_WIDTH = 960
MAX_FRAMES = 150


def ffprobe_info(path: Path) -> dict:
    result = subprocess.run(
        [
            "ffprobe", "-v", "error", "-select_streams", "v:0",
            "-show_entries", "stream=width,height,avg_frame_rate,codec_name,nb_frames",
            "-show_entries", "format=duration,format_name", "-of", "json", str(path),
        ],
        capture_output=True,
        text=True,
    )
    if result.returncode != 0:
        return {"error": result.stderr.strip()[-200:]}
    payload = json.loads(result.stdout)
    stream = (payload.get("streams") or [{}])[0]
    numerator, _, denominator = stream.get("avg_frame_rate", "0/1").partition("/")
    return {
        "codec": stream.get("codec_name"),
        "container": payload.get("format", {}).get("format_name"),
        "width": stream.get("width"),
        "height": stream.get("height"),
        "fps": round(float(numerator) / float(denominator or 1), 4) if float(denominator or 1) else 0.0,
        "frames": stream.get("nb_frames"),
        "duration": float(payload.get("format", {}).get("duration", 0.0)),
    }


def ffmpeg_frames(path: Path, info: dict) -> tuple[list[np.ndarray], float]:
    scale = min(1.0, MAX_WIDTH / max(info["width"], 1))
    width = max(2, int(round(info["width"] * scale)) // 2 * 2)
    height = max(2, int(round(info["height"] * scale)) // 2 * 2)
    frame_bytes = width * height * 3
    start = time.perf_counter()
    process = subprocess.Popen(
        [
            "ffmpeg", "-v", "error", "-i", str(path),
            "-vf", f"fps={TARGET_FPS},scale={width}:{height}",
            "-frames:v", str(MAX_FRAMES),
            "-f", "rawvideo", "-pix_fmt", "rgb24", "-",
        ],
        stdout=subprocess.PIPE,
    )
    frames = []
    assert process.stdout is not None
    while len(frames) < MAX_FRAMES:
        buffer = process.stdout.read(frame_bytes)
        if len(buffer) < frame_bytes:
            break
        frames.append(np.frombuffer(buffer, dtype=np.uint8).reshape(height, width, 3).copy())
    process.stdout.close()
    process.wait(timeout=60)
    return frames, time.perf_counter() - start


def opencv_frames(path: Path) -> tuple[list[np.ndarray], float, dict]:
    import cv2

    capture = cv2.VideoCapture(str(path))
    meta = {
        "fps": capture.get(cv2.CAP_PROP_FPS),
        "frames": int(capture.get(cv2.CAP_PROP_FRAME_COUNT)),
        "width": int(capture.get(cv2.CAP_PROP_FRAME_WIDTH)),
        "height": int(capture.get(cv2.CAP_PROP_FRAME_HEIGHT)),
        "fourcc": int(capture.get(cv2.CAP_PROP_FOURCC)),
    }
    step = max(1, round(meta["fps"] / TARGET_FPS)) if meta["fps"] else 1
    scale = min(1.0, MAX_WIDTH / max(meta["width"], 1))
    width = max(2, int(round(meta["width"] * scale)) // 2 * 2)
    height = max(2, int(round(meta["height"] * scale)) // 2 * 2)
    frames = []
    index = 0
    start = time.perf_counter()
    while len(frames) < MAX_FRAMES:
        ok, frame = capture.read()
        if not ok:
            break
        if index % step == 0:
            if (frame.shape[1], frame.shape[0]) != (width, height):
                frame = cv2.resize(frame, (width, height), interpolation=cv2.INTER_AREA)
            frames.append(cv2.cvtColor(frame, cv2.COLOR_BGR2RGB))
        index += 1
    elapsed = time.perf_counter() - start
    capture.release()
    meta["step"] = step
    return frames, elapsed, meta


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--clip", type=Path, required=True)
    parser.add_argument("--json", type=Path, default=None)
    args = parser.parse_args()

    info = ffprobe_info(args.clip)
    report: dict = {"clip": str(args.clip), "ffprobe": info}

    ffmpeg_list, ffmpeg_seconds = ffmpeg_frames(args.clip, info)
    report["ffmpeg"] = {"frames": len(ffmpeg_list), "seconds": round(ffmpeg_seconds, 2)}
    try:
        opencv_list, opencv_seconds, meta = opencv_frames(args.clip)
        report["opencv"] = {"frames": len(opencv_list), "seconds": round(opencv_seconds, 2), **meta}
        if ffmpeg_list and opencv_list:
            count = min(len(ffmpeg_list), len(opencv_list))
            diffs = [
                float(np.abs(ffmpeg_list[i].astype(np.int16) - opencv_list[i].astype(np.int16)).mean())
                for i in range(count)
            ]
            report["agreement"] = {
                "compared": count,
                "mean_abs_diff": round(float(np.mean(diffs)), 3),
                "max_abs_diff": round(float(np.max(diffs)), 3),
                "mean_abs_diff_last": round(diffs[-1], 3),
            }
    except Exception as error:
        report["opencv"] = {"error": f"{type(error).__name__}: {error}"}

    print(json.dumps(report, indent=2))
    if args.json:
        args.json.write_text(json.dumps(report, indent=2))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
