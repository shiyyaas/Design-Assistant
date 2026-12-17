import io
from datetime import datetime, timedelta, timezone
from pathlib import Path

from PIL import Image

from app.db import connect
from app.extraction import ExtractionResult
from app.routes import garments as garment_routes
from app.routes import runway as runway_routes
from app.storage import process_cleanup


def upload_bytes(size=(300, 400), colour=(180, 30, 40)) -> bytes:
    buffer = io.BytesIO()
    Image.new("RGB", size, colour).save(buffer, format="JPEG")
    return buffer.getvalue()


def stub_extraction(monkeypatch, texture=None):
    texture = texture or Image.new("RGBA", (120, 180), (180, 30, 40, 255))

    def fake(image, mode):
        return ExtractionResult(texture=texture, flags=["skin_removed"], removed_skin_fraction=0.1)

    monkeypatch.setattr(garment_routes, "extract_garment", fake)


def make_garment(client, monkeypatch, category="tops") -> dict:
    stub_extraction(monkeypatch)
    response = client.post(
        "/garments",
        files={"file": ("x.jpg", upload_bytes(), "image/jpeg")},
        data={"mode": "flat", "category": category},
    )
    assert response.status_code == 201, response.text
    return response.json()["garment"]


def test_garment_pagination_is_stable_and_validated(client, monkeypatch):
    ids = {make_garment(client, monkeypatch)["id"] for _ in range(3)}

    first = client.get("/garments", params={"limit": 2, "offset": 0})
    second = client.get("/garments", params={"limit": 2, "offset": 2})
    assert first.status_code == 200
    assert second.status_code == 200
    assert len(first.json()) == 2
    assert len(second.json()) == 1
    assert {garment["id"] for garment in first.json() + second.json()} == ids

    repeat = client.get("/garments", params={"limit": 2, "offset": 0})
    assert repeat.json() == first.json()

    invalid = client.get("/garments", params={"limit": 0})
    assert invalid.status_code == 422
    assert invalid.json()["error"]["code"] == "validation_error"


def test_upload_errors_use_contract_status_and_envelope(client):
    unreadable = client.post(
        "/garments",
        files={"file": ("x.jpg", b"not an image", "image/jpeg")},
        data={"mode": "flat"},
    )
    assert unreadable.status_code == 422
    assert unreadable.json()["error"]["code"] == "unreadable_image"

    buffer = io.BytesIO()
    Image.new("RGB", (64, 64), (10, 20, 30)).save(buffer, format="GIF")
    unsupported = client.post(
        "/garments",
        files={"file": ("x.gif", buffer.getvalue(), "image/gif")},
        data={"mode": "flat"},
    )
    assert unsupported.status_code == 415
    assert unsupported.json()["error"]["code"] == "unsupported_format"


def test_missing_media_uses_404(client, monkeypatch):
    garment = make_garment(client, monkeypatch)
    settings = client.app.state.settings
    (settings.textures_dir / f"{garment['id']}.png").unlink()
    (settings.originals_dir / f"{garment['id']}.png").unlink()

    texture = client.get(f"/garments/{garment['id']}/texture")
    original = client.get(f"/garments/{garment['id']}/original")
    assert texture.status_code == 404
    assert texture.json()["error"]["code"] == "texture_missing"
    assert original.status_code == 404
    assert original.json()["error"]["code"] == "original_missing"


def test_garment_delete_is_tombstoned_before_file_cleanup(client, monkeypatch):
    garment = make_garment(client, monkeypatch)
    settings = client.app.state.settings
    texture = settings.textures_dir / f"{garment['id']}.png"
    original = settings.originals_dir / f"{garment['id']}.png"

    original_unlink = Path.unlink

    def failing_unlink(self, missing_ok=False):
        raise PermissionError("file is locked")

    monkeypatch.setattr(Path, "unlink", failing_unlink)
    assert client.delete(f"/garments/{garment['id']}").status_code == 204
    assert client.get(f"/garments/{garment['id']}").status_code == 404
    assert texture.exists() and original.exists()

    conn = connect(settings.db_path)
    try:
        jobs = conn.execute("SELECT * FROM cleanup_jobs").fetchall()
        assert len(jobs) == 2
    finally:
        conn.close()

    monkeypatch.setattr(Path, "unlink", original_unlink)
    conn = connect(settings.db_path)
    try:
        process_cleanup(conn)
        assert conn.execute("SELECT COUNT(*) FROM cleanup_jobs").fetchone()[0] == 0
    finally:
        conn.close()
    assert not texture.exists() and not original.exists()
    assert client.delete(f"/garments/{garment['id']}").status_code == 404


def test_looks_crud_and_deleted_garment_stays_as_a_missing_piece(client, monkeypatch):
    garment = make_garment(client, monkeypatch)
    created = client.post(
        "/looks",
        json={
            "name": "Date night",
            "brief": "Warm but sharp",
            "items": [
                {
                    "garment_id": garment["id"],
                    "slot": "top",
                    "pinned": True,
                    "position": {"x": 0.5, "y": 0.2, "scale": 1.0},
                }
            ],
        },
    )
    assert created.status_code == 201, created.text
    look = created.json()
    assert look["items"][0]["pinned"] is True
    assert look["items"][0]["position"] == {"x": 0.5, "y": 0.2, "scale": 1.0}

    assert client.get(f"/looks/{look['id']}").json() == look
    assert client.get("/looks").json() == [look]

    assert client.delete(f"/garments/{garment['id']}").status_code == 204
    after_delete = client.get(f"/looks/{look['id']}")
    assert after_delete.status_code == 200
    assert after_delete.json()["items"][0]["garment_id"] == garment["id"]

    updated = client.patch(f"/looks/{look['id']}", json={"name": "Dinner", "items": []})
    assert updated.status_code == 200
    assert updated.json()["name"] == "Dinner"
    assert updated.json()["items"] == []

    assert client.delete(f"/looks/{look['id']}").status_code == 204
    assert client.get(f"/looks/{look['id']}").status_code == 404
    assert client.delete(f"/looks/{look['id']}").status_code == 404


def test_look_validation(client, monkeypatch):
    garment = make_garment(client, monkeypatch)

    missing = client.post(
        "/looks",
        json={"name": "Missing", "items": [{"garment_id": "nope", "slot": "top"}]},
    )
    assert missing.status_code == 404
    assert missing.json()["error"]["code"] == "garment_not_found"

    duplicate = client.post(
        "/looks",
        json={
            "name": "Duplicate",
            "items": [
                {"garment_id": garment["id"], "slot": "top"},
                {"garment_id": garment["id"], "slot": "bottom"},
            ],
        },
    )
    assert duplicate.status_code == 422
    assert duplicate.json()["error"]["code"] == "look_invalid"

    invalid_slot = client.post(
        "/looks",
        json={"name": "Bad slot", "items": [{"garment_id": garment["id"], "slot": "hat"}]},
    )
    assert invalid_slot.status_code == 422
    assert invalid_slot.json()["error"]["code"] == "validation_error"


def test_runway_status_delete_and_retention(client, monkeypatch):
    def fake_analyze(query_path, reference_path=None):
        return {
            "status": "ok",
            "mode": "self",
            "duration": 1.0,
            "frames": 30,
            "valid_fraction": 0.99,
            "phases": [],
            "summary": {},
            "events": [],
        }

    monkeypatch.setattr(runway_routes, "analyze", fake_analyze)
    response = client.post(
        "/runway/analyze",
        files={"file": ("clip.mp4", b"fake video", "video/mp4")},
    )
    assert response.status_code == 200, response.text
    run = response.json()
    run_id = run["id"]
    assert run["video_url"] == f"/runway/{run_id}/video"
    assert client.get(f"/runway/{run_id}").json() == run
    assert client.get(f"/runway/{run_id}/video").content == b"fake video"

    settings = client.app.state.settings
    query = settings.data_dir / "runway" / run_id / "query"
    conn = connect(settings.db_path)
    try:
        expired = (datetime.now(timezone.utc) - timedelta(days=1)).isoformat()
        conn.execute("UPDATE runway_runs SET expires_at = ? WHERE id = ?", (expired, run_id))
        conn.commit()
    finally:
        conn.close()

    assert client.get(f"/runway/{run_id}").status_code == 404
    assert client.get(f"/runway/{run_id}/video").status_code == 404
    assert not query.exists()

    second = client.post(
        "/runway/analyze",
        files={"file": ("clip.mp4", b"second clip", "video/mp4")},
    ).json()
    second_id = second["id"]
    assert client.delete(f"/runway/{second_id}").status_code == 204
    assert client.get(f"/runway/{second_id}").status_code == 404
    assert client.delete(f"/runway/{second_id}").status_code == 404
