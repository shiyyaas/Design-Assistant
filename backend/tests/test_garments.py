import io

from PIL import Image

from app.extraction import ExtractionResult
from app.routes import garments as routes


def upload_bytes(size=(300, 400), colour=(180, 30, 40)) -> bytes:
    buffer = io.BytesIO()
    Image.new("RGB", size, colour).save(buffer, format="JPEG")
    return buffer.getvalue()


def stub_extraction(monkeypatch, texture=None):
    texture = texture or Image.new("RGBA", (120, 180), (180, 30, 40, 255))

    def fake(image, mode):
        return ExtractionResult(texture=texture, flags=["skin_removed"], removed_skin_fraction=0.1)

    monkeypatch.setattr(routes, "extract_garment", fake)


def test_fixture_returns_a_usable_garment(client):
    response = client.get("/fixture")
    assert response.status_code == 200
    body = response.json()
    assert body["category"] == "tops"
    assert body["anchors_verified"] is True
    assert set(body["anchors"]) == {
        "shoulder_left", "shoulder_right",
        "waist_left", "waist_right",
        "hem_left", "hem_right",
    }


def test_upload_stores_texture_and_original(client, monkeypatch):
    stub_extraction(monkeypatch)
    response = client.post(
        "/garments",
        files={"file": ("tee.jpg", upload_bytes(), "image/jpeg")},
        data={"mode": "flat", "category": "tops"},
    )
    assert response.status_code == 201, response.text
    body = response.json()
    assert body["flags"] == ["skin_removed"]
    garment = body["garment"]
    assert garment["category"] == "tops"
    assert garment["anchors_verified"] is False

    texture = client.get(garment["texture_path"])
    assert texture.status_code == 200
    assert texture.headers["content-type"] == "image/png"
    assert client.get(f"/garments/{garment['id']}").status_code == 200


def test_list_filters_by_category_and_needs_anchors(client, monkeypatch):
    stub_extraction(monkeypatch)
    for category in ("tops", "bottoms"):
        client.post(
            "/garments",
            files={"file": ("x.jpg", upload_bytes(), "image/jpeg")},
            data={"mode": "flat", "category": category},
        )

    assert len(client.get("/garments").json()) == 2
    tops = client.get("/garments", params={"category": "tops"}).json()
    assert len(tops) == 1 and tops[0]["category"] == "tops"
    assert len(client.get("/garments", params={"needs_anchors": True}).json()) == 2


def test_patch_verifies_anchors(client, monkeypatch):
    stub_extraction(monkeypatch)
    garment = client.post(
        "/garments",
        files={"file": ("x.jpg", upload_bytes(), "image/jpeg")},
        data={"mode": "flat"},
    ).json()["garment"]

    response = client.patch(
        f"/garments/{garment['id']}",
        json={"anchors_verified": True, "category": "outerwear"},
    )
    assert response.status_code == 200
    assert response.json()["anchors_verified"] is True
    assert response.json()["category"] == "outerwear"


def test_delete_removes_record_and_files(client, monkeypatch):
    stub_extraction(monkeypatch)
    garment = client.post(
        "/garments",
        files={"file": ("x.jpg", upload_bytes(), "image/jpeg")},
        data={"mode": "flat"},
    ).json()["garment"]

    assert client.delete(f"/garments/{garment['id']}").status_code == 204
    assert client.get(f"/garments/{garment['id']}").status_code == 404
    assert client.get(garment["texture_path"]).status_code == 404
    assert client.get(f"/garments/{garment['id']}/original").status_code == 404


def test_erase_clears_a_region_and_reopens_anchors(client, monkeypatch):
    texture = Image.new("RGBA", (200, 200), (0, 0, 0, 0))
    texture.paste((200, 40, 40, 255), (20, 20, 180, 180))
    stub_extraction(monkeypatch, texture=texture)

    garment = client.post(
        "/garments",
        files={"file": ("x.jpg", upload_bytes(), "image/jpeg")},
        data={"mode": "flat"},
    ).json()["garment"]
    client.patch(f"/garments/{garment['id']}", json={"anchors_verified": True})

    response = client.post(
        f"/garments/{garment['id']}/erase",
        json={"rects": [{"x": 0.0, "y": 0.0, "width": 0.5, "height": 0.5}]},
    )
    assert response.status_code == 200, response.text
    assert response.json()["anchors_verified"] is False
