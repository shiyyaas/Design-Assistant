import pytest
from fastapi.testclient import TestClient

from app.main import create_app


@pytest.fixture
def make_client(tmp_path, monkeypatch):
    def build(token: str | None = None) -> TestClient:
        monkeypatch.setenv("WARDROBE_DATA_DIR", str(tmp_path / "data"))
        if token is None:
            monkeypatch.delenv("FASHYY_API_TOKEN", raising=False)
        else:
            monkeypatch.setenv("FASHYY_API_TOKEN", token)
        return TestClient(create_app())

    return build


def test_health_paths_are_public_when_token_is_configured(make_client):
    with make_client("secret") as client:
        assert client.get("/healthz").status_code == 200
        assert client.get("/health").status_code == 200
        assert client.get(
            "/healthz", headers={"Authorization": "Bearer wrong"}
        ).status_code == 200


def test_garments_require_the_configured_bearer_token(make_client):
    with make_client("secret") as client:
        missing = client.get("/garments")
        assert missing.status_code == 401
        assert missing.json()["error"]["code"] == "unauthorized"
        assert missing.headers["www-authenticate"] == "Bearer"

        assert client.get(
            "/garments", headers={"Authorization": "Bearer wrong"}
        ).status_code == 401
        assert client.get(
            "/garments", headers={"Authorization": "Bearer secret"}
        ).status_code == 200


def test_runway_requires_the_configured_bearer_token(make_client):
    with make_client("secret") as client:
        assert client.post("/runway/analyze").status_code == 401
        assert client.post(
            "/runway/analyze", headers={"Authorization": "Bearer secret"}
        ).status_code == 422


def test_other_api_routes_are_protected_too(make_client):
    with make_client("secret") as client:
        assert client.get("/fixture").status_code == 401
        assert client.get("/fixtures/garment.png").status_code == 401


def test_malformed_authorization_headers_are_rejected(make_client):
    with make_client("secret") as client:
        for value in ("Basic secret", "Bearer", "secret"):
            response = client.get("/garments", headers={"Authorization": value})
            assert response.status_code == 401, value


def test_bearer_scheme_is_case_insensitive(make_client):
    with make_client("secret") as client:
        response = client.get("/garments", headers={"Authorization": "bearer secret"})
        assert response.status_code == 200


def test_cors_preflight_is_not_blocked_by_auth(make_client):
    with make_client("secret") as client:
        response = client.options(
            "/garments",
            headers={
                "Origin": "http://localhost:5173",
                "Access-Control-Request-Method": "GET",
            },
        )
        assert response.status_code == 200


def test_auth_is_disabled_when_no_token_is_configured(make_client):
    with make_client(None) as client:
        assert client.get("/garments").status_code == 200
        assert client.get("/fixture").status_code == 200
