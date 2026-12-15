import pytest
from fastapi.testclient import TestClient

from app.main import create_app


@pytest.fixture
def client(tmp_path, monkeypatch):
    monkeypatch.setenv("WARDROBE_DATA_DIR", str(tmp_path / "data"))
    app = create_app()
    with TestClient(app) as test_client:
        yield test_client
