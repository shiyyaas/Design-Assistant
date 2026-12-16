import pytest
from fastapi.testclient import TestClient

from app.main import create_app


@pytest.fixture(autouse=True)
def clear_api_token(monkeypatch):
    monkeypatch.delenv("FASHYY_API_TOKEN", raising=False)


@pytest.fixture
def client(tmp_path, monkeypatch):
    monkeypatch.setenv("WARDROBE_DATA_DIR", str(tmp_path / "data"))
    app = create_app()
    with TestClient(app) as test_client:
        yield test_client
