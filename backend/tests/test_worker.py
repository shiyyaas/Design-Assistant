import json
import os
import subprocess
import sys
import threading
import time
import urllib.error
import urllib.request
from pathlib import Path

import pytest

from app import readiness, worker

ROOT = Path(__file__).resolve().parent.parent


def spawn(tmp_path: Path, *extra: str) -> subprocess.Popen:
    return subprocess.Popen(
        [sys.executable, "-m", "app.worker", "--data-dir", str(tmp_path), "--port", "0", *extra],
        cwd=ROOT,
        stdout=subprocess.PIPE,
        stderr=subprocess.PIPE,
        text=True,
    )


def handshake(process: subprocess.Popen) -> dict:
    line = process.stdout.readline()
    assert line, process.stderr.read()
    payload = json.loads(line)
    assert payload["event"] == "ready"
    assert payload["host"] == "127.0.0.1"
    assert payload["port"] > 0
    return payload


def request(ready: dict, path: str, token: str | None = None) -> urllib.request.Request:
    item = urllib.request.Request(f"http://127.0.0.1:{ready['port']}{path}")
    if token is not None:
        item.add_header("Authorization", f"Bearer {token}")
    return item


def code(item: urllib.request.Request) -> int:
    try:
        with urllib.request.urlopen(item, timeout=30) as response:
            return response.status
    except urllib.error.HTTPError as error:
        return error.code


def test_worker_serves_loopback_with_its_own_token(tmp_path):
    process = spawn(tmp_path)
    try:
        ready = handshake(process)
        assert code(request(ready, "/healthz")) == 200
        assert code(request(ready, "/garments")) == 401
        assert code(request(ready, "/garments", ready["token"])) == 200
        assert (tmp_path / "data").is_dir()
        with urllib.request.urlopen(request(ready, "/models", ready["token"]), timeout=30) as response:
            payload = json.loads(response.read())
        assert [model["key"] for model in payload["models"]] == [
            "cutout", "cutout_worn", "category", "labels", "pose",
        ]
    finally:
        process.terminate()
        assert process.wait(timeout=30) == 0 or os.name == "nt"


def test_worker_exits_when_the_process_it_belongs_to_exits(tmp_path):
    parent = subprocess.Popen([sys.executable, "-c", "import time; time.sleep(2)"])
    process = spawn(tmp_path, "--parent-pid", str(parent.pid))
    ready = handshake(process)
    parent.wait(timeout=30)
    assert process.wait(timeout=30) in (0, 1)
    with pytest.raises(OSError):
        urllib.request.urlopen(request(ready, "/healthz"), timeout=5)


def test_data_directory_and_model_cache_stay_inside_the_worker_root(tmp_path, monkeypatch):
    for key in ("WARDROBE_DATA_DIR", "FASHYY_API_TOKEN", "WARDROBE_MODEL_CACHE", "U2NET_HOME"):
        monkeypatch.delenv(key, raising=False)
    worker.configure(tmp_path, "token-value")
    assert os.environ["WARDROBE_DATA_DIR"] == str(tmp_path / "data")
    assert os.environ["WARDROBE_MODEL_CACHE"] == str(tmp_path / "models")
    assert os.environ["U2NET_HOME"] == str(tmp_path / "models" / "u2net")
    origins = os.environ["WARDROBE_ALLOWED_ORIGINS"].split(",")
    assert {"tauri://localhost", "http://127.0.0.1:1420"} <= set(origins)
    assert os.environ["PATH"].split(os.pathsep)[0] == str(Path(sys.executable).resolve().parent)


def test_model_status_lists_every_required_file(tmp_path, monkeypatch):
    monkeypatch.setenv("WARDROBE_MODEL_CACHE", str(tmp_path))
    monkeypatch.setenv("U2NET_HOME", str(tmp_path / "u2net"))
    payload = readiness.status()
    assert payload["ready"] is False
    assert {item["key"] for item in payload["models"]} == {
        "cutout", "cutout_worn", "category", "labels", "pose",
    }
    assert all(item["bytes"] == 0 for item in payload["models"])


def test_install_fetches_only_missing_models_and_rejects_short_files(tmp_path, monkeypatch):
    monkeypatch.setenv("WARDROBE_MODEL_CACHE", str(tmp_path))
    monkeypatch.setenv("U2NET_HOME", str(tmp_path / "u2net"))
    calls = []

    def fake_retrieve(url: str, target) -> None:
        calls.append(url)
        Path(target).parent.mkdir(parents=True, exist_ok=True)
        Path(target).write_bytes(b"x" * next(m.minimum for m in readiness.models() if m.url == url))

    monkeypatch.setattr(urllib.request, "urlretrieve", fake_retrieve)
    fetched = readiness.install()
    assert len(fetched) == len(calls) == 5
    assert readiness.status()["ready"] is True
    assert readiness.install() == []

    cutout = readiness.models()[0].path
    cutout.unlink()
    monkeypatch.setattr(urllib.request, "urlretrieve", lambda url, target: Path(target).write_bytes(b"x"))
    with pytest.raises(RuntimeError):
        readiness.install()
    assert not cutout.exists()


def test_models_endpoint_reports_readiness(client):
    payload = client.get("/models").json()
    assert set(payload) == {"ready", "install", "models", "tools"}
    assert payload["install"]["state"] in {"idle", "running", "ready", "failed"}
    assert isinstance(payload["ready"], bool)


def test_start_install_runs_one_download_and_reports_when_done(monkeypatch):
    seen = []
    release = threading.Event()

    def fake_install(progress=None):
        seen.append("started")
        progress("cutout", "downloading")
        release.wait(10)
        return []

    monkeypatch.setattr(readiness, "install", fake_install)
    readiness._install.update(state="idle", key=None, error=None)
    assert readiness.start_install() is True
    assert readiness.start_install() is False
    release.set()

    for _ in range(100):
        if readiness.install_state()["state"] != "running":
            break
        time.sleep(0.05)
    assert readiness.install_state()["state"] == "ready"
    assert seen == ["started"]
