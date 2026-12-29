#!/usr/bin/env python3
"""Start the worker the way the desktop app does and time it.

Measures the handshake, readiness, the first and second cutout, a runway
analysis, peak resident memory and the bytes left on disk.

    python experiments/size/worker_bench.py --backend backend --data-dir /tmp/w \
        --fixture backend/fixtures/garment.png --clip clip.mp4 --json worker.json
"""

import argparse
import json
import os
import statistics
import subprocess
import sys
import time
import urllib.request
import uuid
from pathlib import Path


def multipart(fields: dict[str, str], files: dict[str, tuple[str, bytes, str]]) -> tuple[bytes, str]:
    boundary = uuid.uuid4().hex
    body = bytearray()
    for name, value in fields.items():
        body += f"--{boundary}\r\nContent-Disposition: form-data; name=\"{name}\"\r\n\r\n{value}\r\n".encode()
    for name, (filename, content, content_type) in files.items():
        body += (
            f"--{boundary}\r\nContent-Disposition: form-data; name=\"{name}\"; filename=\"{filename}\"\r\n"
            f"Content-Type: {content_type}\r\n\r\n"
        ).encode()
        body += content + b"\r\n"
    body += f"--{boundary}--\r\n".encode()
    return bytes(body), f"multipart/form-data; boundary={boundary}"


def request(url: str, token: str, body: bytes | None = None, content_type: str | None = None) -> dict:
    headers = {"Authorization": f"Bearer {token}"}
    if content_type:
        headers["Content-Type"] = content_type
    req = urllib.request.Request(url, data=body, headers=headers, method="POST" if body else "GET")
    with urllib.request.urlopen(req, timeout=600) as response:
        payload = response.read()
        return json.loads(payload) if payload else {}


def peak_rss(pid: int) -> int | None:
    try:
        status = Path(f"/proc/{pid}/status").read_text()
    except OSError:
        return None
    for line in status.splitlines():
        if line.startswith("VmHWM:"):
            return int(line.split()[1]) * 1024
    return None


def tree_size(root: Path) -> int:
    return sum(entry.stat().st_size for entry in root.rglob("*") if entry.is_file())


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--backend", type=Path, default=Path("backend"))
    parser.add_argument("--data-dir", type=Path, required=True)
    parser.add_argument("--fixture", type=Path, required=True)
    parser.add_argument("--clip", type=Path, default=None)
    parser.add_argument("--repeats", type=int, default=3)
    parser.add_argument("--json", type=Path, default=None)
    args = parser.parse_args()

    backend = args.backend.resolve()
    data_dir = args.data_dir.resolve()
    data_dir.mkdir(parents=True, exist_ok=True)
    environment = dict(os.environ)

    start = time.perf_counter()
    process = subprocess.Popen(
        [sys.executable, "-m", "app.worker", "--data-dir", str(data_dir), "--port", "0"],
        cwd=backend,
        stdout=subprocess.PIPE,
        stderr=subprocess.PIPE,
        text=True,
        env=environment,
    )
    handshake = json.loads(process.stdout.readline())
    ready_seconds = time.perf_counter() - start
    base = f"http://{handshake['host']}:{handshake['port']}"
    token = handshake["token"]

    report: dict = {"handshake_seconds": round(ready_seconds, 3), "stages": {}}

    start = time.perf_counter()
    models = request(f"{base}/models", token)
    report["stages"]["models"] = round(time.perf_counter() - start, 3)
    report["models_ready"] = models.get("ready")
    report["rss_after_handshake"] = peak_rss(process.pid)

    fixture = args.fixture.read_bytes()
    cutout_times = []
    for index in range(args.repeats):
        body, content_type = multipart(
            {"mode": "flat"}, {"file": (args.fixture.name, fixture, "image/png")}
        )
        start = time.perf_counter()
        result = request(f"{base}/garments", token, body, content_type)
        cutout_times.append(time.perf_counter() - start)
        if index == 0:
            report["first_cutout"] = round(cutout_times[0], 3)
            report["cutout_garment"] = {"id": result.get("garment", {}).get("id"), "flags": result.get("garment", {}).get("flags")}
            report["rss_after_cutout"] = peak_rss(process.pid)
    report["cutout_warm_median"] = round(statistics.median(cutout_times[1:]), 3) if len(cutout_times) > 1 else None

    if args.clip:
        clip = args.clip.read_bytes()
        body, content_type = multipart({}, {"file": (args.clip.name, clip, "video/mp4")})
        start = time.perf_counter()
        analysis = request(f"{base}/runway/analyze", token, body, content_type)
        report["runway_seconds"] = round(time.perf_counter() - start, 3)
        report["runway"] = {
            "status": analysis.get("status"),
            "reason": analysis.get("reason"),
            "events": len(analysis.get("events") or []),
            "frames": analysis.get("frames"),
        }
        report["rss_after_runway"] = peak_rss(process.pid)

    report["data_dir_bytes"] = tree_size(data_dir)
    process.terminate()
    try:
        process.wait(timeout=20)
    except subprocess.TimeoutExpired:
        process.kill()
    report["rss_peak"] = peak_rss(process.pid) or report.get("rss_after_runway")

    print(json.dumps(report, indent=2))
    if args.json:
        args.json.write_text(json.dumps(report, indent=2))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
