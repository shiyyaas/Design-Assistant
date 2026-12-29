"""Loopback worker the desktop app starts for Local mode.

The worker owns a private data directory, a per-launch bearer token and the
model cache, prints one handshake line when it is ready, and stops when the
app that started it exits. Nothing is bound outside 127.0.0.1.
"""

import argparse
import ctypes
import json
import os
import secrets
import signal
import socket
import sys
import threading
import time
from pathlib import Path

HANDSHAKE = "FASHYY-WORKER"
DEFAULT_HOST = "127.0.0.1"
# Origins the desktop shell can present: the packaged Tauri origin and the dev server.
ALLOWED_ORIGINS = (
    "tauri://localhost",
    "https://tauri.localhost",
    "http://localhost:1420",
    "http://127.0.0.1:1420",
)


def default_data_dir() -> Path:
    if os.name == "nt":
        base = Path(os.environ.get("LOCALAPPDATA") or Path.home())
    elif sys.platform == "darwin":
        base = Path.home() / "Library" / "Application Support"
    else:
        base = Path(os.environ.get("XDG_DATA_HOME") or Path.home() / ".local" / "share")
    return base / "Fashyy" / "worker"


def configure(data: Path, token: str) -> None:
    """Point the app at the worker's private directories before it is imported."""
    models = data / "models"
    (models / "u2net").mkdir(parents=True, exist_ok=True)
    os.environ["WARDROBE_DATA_DIR"] = str(data / "data")
    os.environ["FASHYY_API_TOKEN"] = token
    os.environ["WARDROBE_MODEL_CACHE"] = str(models)
    os.environ["U2NET_HOME"] = str(models / "u2net")
    os.environ["WARDROBE_ALLOWED_ORIGINS"] = ",".join(ALLOWED_ORIGINS)
    # A bundled runtime keeps ffmpeg.exe beside python.exe, which is not on PATH.
    os.environ["PATH"] = str(Path(sys.executable).resolve().parent) + os.pathsep + os.environ.get("PATH", "")


def bind(host: str, port: int) -> tuple[socket.socket, int]:
    sock = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
    if os.name != "nt":
        sock.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
    sock.bind((host, port))
    sock.listen(128)
    return sock, sock.getsockname()[1]


def watch_parent(pid: int, stop: threading.Event) -> None:
    """Stop when the app that owns this worker exits, even on Windows."""

    def poll() -> None:
        if os.name == "nt":
            synchronize = 0x00100000
            handle = ctypes.windll.kernel32.OpenProcess(synchronize, False, pid)
            if not handle:
                stop.set()
                return
            try:
                ctypes.windll.kernel32.WaitForSingleObject(handle, 0xFFFFFFFF)
            finally:
                ctypes.windll.kernel32.CloseHandle(handle)
            stop.set()
            return
        while not stop.wait(0.5):
            try:
                os.kill(pid, 0)
            except OSError:
                stop.set()
                return

    threading.Thread(target=poll, daemon=True).start()


def serve(host: str, port: int, token: str, data: Path, parent: int | None = None) -> int:
    import uvicorn

    from .main import create_app

    sock, bound = bind(host, port)
    server = uvicorn.Server(
        uvicorn.Config(create_app(), log_level=os.environ.get("FASHYY_WORKER_LOG", "warning"), access_log=False)
    )
    thread = threading.Thread(target=server.run, kwargs={"sockets": [sock]}, daemon=True)
    thread.start()

    deadline = time.monotonic() + 60
    while not server.started:
        if not thread.is_alive() or time.monotonic() > deadline:
            return 1
        time.sleep(0.05)

    print(json.dumps({"event": "ready", "host": host, "port": bound, "token": token, "data": str(data)}),
          file=sys.stdout, flush=True)

    stop = threading.Event()
    for name in ("SIGTERM", "SIGINT"):
        if hasattr(signal, name):
            signal.signal(getattr(signal, name), lambda *_: stop.set())
    if parent:
        watch_parent(parent, stop)
    stop.wait()

    server.should_exit = True
    thread.join(timeout=15)
    return 0 if server.started else 1


def self_test(clip: Path | None = None) -> int:
    """Run the real pipeline on the bundled fixture. Used by the build smoke test."""
    from PIL import Image

    from .anchors import suggest_anchors
    from .category import suggest_category
    from .extraction import ExtractionMode, extract_garment

    fixture = Path(__file__).resolve().parent.parent / "fixtures" / "garment.png"
    image = Image.open(fixture).convert("RGBA")
    result = extract_garment(image, ExtractionMode.FLAT)
    suggestion = suggest_category(image)
    anchors = suggest_anchors(result.texture).model_dump()
    report = {
        "fixture": str(fixture),
        "texture": list(result.texture.size),
        "flags": result.flags,
        "anchors": len(anchors),
        "category": suggestion[0].value if suggestion else None,
        "confidence": round(suggestion[1], 4) if suggestion else None,
    }
    if clip:
        from .runway.analyze import analyze

        try:
            payload = analyze(clip, None)
            report["clip"] = {
                "events": len(payload.get("events") or []),
                "message": payload.get("message"),
            }
        except Exception as error:  # the pack must report, not crash, on a bad clip
            report["clip"] = {"error": str(error)}
    print(json.dumps(report), flush=True)
    return 0


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(prog="fashyy-worker")
    parser.add_argument("--data-dir", type=Path, default=None)
    parser.add_argument("--host", default=DEFAULT_HOST)
    parser.add_argument("--port", type=int, default=0)
    parser.add_argument("--token", default=None)
    parser.add_argument("--parent-pid", type=int, default=None)
    parser.add_argument("--print-models", action="store_true")
    parser.add_argument("--install-models", action="store_true")
    parser.add_argument("--self-test", action="store_true")
    parser.add_argument("--clip", type=Path, default=None)
    args = parser.parse_args(argv)

    if hasattr(sys.stdout, "reconfigure"):
        sys.stdout.reconfigure(encoding="utf-8", errors="replace")

    data = (args.data_dir or default_data_dir()).expanduser().resolve()
    token = args.token or secrets.token_urlsafe(32)
    configure(data, token)

    if args.print_models or args.install_models:
        from . import readiness

        fetched = readiness.install() if args.install_models else []
        print(json.dumps({"fetched": [model.key for model in fetched], **readiness.status()}), flush=True)
        return 0

    if args.self_test:
        return self_test(args.clip)

    return serve(args.host, args.port, token, data, args.parent_pid)


if __name__ == "__main__":
    sys.exit(main())
