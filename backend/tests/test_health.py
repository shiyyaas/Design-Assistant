def test_healthz_creates_storage_and_schema(client, tmp_path):
    response = client.get("/healthz")
    assert response.status_code == 200
    assert response.json() == {"status": "ok", "db": "ok"}

    data_dir = tmp_path / "data"
    assert (data_dir / "originals").is_dir()
    assert (data_dir / "textures").is_dir()
    assert (data_dir / "wardrobe.sqlite3").is_file()


def test_unknown_route_uses_error_envelope(client):
    response = client.get("/nope")
    assert response.status_code == 404
    assert response.json()["error"]["code"] == "http_error"
