import importlib

from fastapi.testclient import TestClient


def make_client(tmp_path, monkeypatch):
    monkeypatch.setenv("WARDROBE_DATA_DIR", str(tmp_path / "data"))
    import app.config
    import app.main

    importlib.reload(app.config)
    importlib.reload(app.main)
    return TestClient(app.main.create_app())


def test_healthz_creates_storage_and_schema(tmp_path, monkeypatch):
    client = make_client(tmp_path, monkeypatch)
    with client:
        response = client.get("/healthz")
    assert response.status_code == 200
    assert response.json() == {"status": "ok", "db": "ok"}

    data_dir = tmp_path / "data"
    assert (data_dir / "originals").is_dir()
    assert (data_dir / "textures").is_dir()
    assert (data_dir / "wardrobe.sqlite3").is_file()


def test_unknown_route_uses_error_envelope(tmp_path, monkeypatch):
    client = make_client(tmp_path, monkeypatch)
    with client:
        response = client.get("/nope")
    assert response.status_code == 404
    assert response.json()["error"]["code"] == "http_error"
