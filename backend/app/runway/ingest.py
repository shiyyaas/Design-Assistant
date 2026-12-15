import json
import subprocess
from dataclasses import dataclass
from pathlib import Path
from typing import Iterator

import numpy as np

from ..errors import ApiError

MAX_DURATION_S = 120.0
MAX_WIDTH = 960
TARGET_FPS = 15.0


@dataclass(frozen=True)
class VideoInfo:
    duration: float
    width: int
    height: int
    fps: float


def probe(path: Path) -> VideoInfo:
    result = subprocess.run(
        [
            "ffprobe", "-v", "error", "-select_streams", "v:0",
            "-show_entries", "stream=width,height,avg_frame_rate",
            "-show_entries", "format=duration", "-of", "json", str(path),
        ],
        capture_output=True,
        text=True,
    )
    if result.returncode != 0:
        raise ApiError("unreadable_video", "That file is not a readable video.", 415)

    payload = json.loads(result.stdout)
    streams = payload.get("streams") or []
    if not streams:
        raise ApiError("no_video_stream", "That file has no video track.", 415)

    stream = streams[0]
    numerator, _, denominator = stream.get("avg_frame_rate", "0/1").partition("/")
    fps = float(numerator) / float(denominator or 1) if float(denominator or 1) else 0.0
    duration = float(payload.get("format", {}).get("duration", 0.0))

    if duration <= 0 or duration > MAX_DURATION_S:
        raise ApiError(
            "duration_out_of_range",
            f"Clips must be between 0 and {int(MAX_DURATION_S)} seconds.",
            422,
        )
    return VideoInfo(duration=duration, width=stream["width"], height=stream["height"], fps=fps)


def sample_frames(path: Path, info: VideoInfo) -> Iterator[tuple[float, np.ndarray]]:
    """Yield (timestamp, rgb frame) at a constant rate, with a verified time map."""
    scale = min(1.0, MAX_WIDTH / max(info.width, 1))
    width = max(2, int(round(info.width * scale)) // 2 * 2)
    height = max(2, int(round(info.height * scale)) // 2 * 2)
    frame_bytes = width * height * 3

    process = subprocess.Popen(
        [
            "ffmpeg", "-v", "error", "-i", str(path),
            "-vf", f"fps={TARGET_FPS},scale={width}:{height}",
            "-f", "rawvideo", "-pix_fmt", "rgb24", "-",
        ],
        stdout=subprocess.PIPE,
    )
    assert process.stdout is not None
    index = 0
    try:
        while True:
            buffer = process.stdout.read(frame_bytes)
            if len(buffer) < frame_bytes:
                break
            frame = np.frombuffer(buffer, dtype=np.uint8).reshape(height, width, 3)
            yield index / TARGET_FPS, frame
            index += 1
    finally:
        process.stdout.close()
        process.wait()
