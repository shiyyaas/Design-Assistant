from contextlib import asynccontextmanager
from pathlib import Path

from fastapi import FastAPI
from fastapi.exceptions import RequestValidationError
from fastapi.middleware.cors import CORSMiddleware
from fastapi.staticfiles import StaticFiles
from PIL import Image
from starlette.exceptions import HTTPException as StarletteHTTPException

from .anchors import suggest_anchors
from .auth import BearerAuthMiddleware
from .config import load_settings
from .db import connect, init_db
from .errors import (
    ApiError,
    api_error_handler,
    http_error_handler,
    validation_error_handler,
)
from .models import Category, Garment
from .readiness import start_install, status as model_status
from .routes.garments import router as garments_router
from .routes.looks import router as looks_router
from .routes.runway import router as runway_router
from .runway.store import expire_runs
from .storage import process_cleanup

FIXTURES = Path(__file__).resolve().parent.parent / "fixtures"


def create_app() -> FastAPI:
    settings = load_settings()

    @asynccontextmanager
    async def lifespan(app: FastAPI):
        for directory in (settings.originals_dir, settings.textures_dir):
            directory.mkdir(parents=True, exist_ok=True)
        init_db(settings.db_path)
        conn = connect(settings.db_path)
        try:
            expire_runs(conn)
            process_cleanup(conn)
        finally:
            conn.close()
        yield

    app = FastAPI(title="Wardrobe", version="0.1.0", lifespan=lifespan)
    app.state.settings = settings
    app.add_exception_handler(ApiError, api_error_handler)
    app.add_exception_handler(StarletteHTTPException, http_error_handler)
    app.add_exception_handler(RequestValidationError, validation_error_handler)
    app.add_middleware(BearerAuthMiddleware, token=settings.api_token)
    app.add_middleware(
        CORSMiddleware,
        allow_origins=list(settings.allowed_origins),
        allow_methods=["*"],
        allow_headers=["*"],
    )
    app.mount("/fixtures", StaticFiles(directory=FIXTURES), name="fixtures")
    app.include_router(garments_router)
    app.include_router(looks_router)
    app.include_router(runway_router)

    @app.get("/healthz")
    @app.get("/health", include_in_schema=False)
    def healthz() -> dict[str, str]:
        conn = connect(settings.db_path)
        try:
            conn.execute("SELECT 1").fetchone()
        finally:
            conn.close()
        return {"status": "ok", "db": "ok"}

    @app.get("/models")
    def models() -> dict:
        """Report whether the processing models are installed for this server."""
        return model_status()

    @app.post("/models/install", status_code=202)
    def install_models() -> dict:
        """Start downloading missing models once; the app polls GET /models."""
        return {"started": start_install(), **model_status()}

    @app.get("/fixture", response_model=Garment)
    def fixture() -> Garment:
        """A known-good garment so the compositor can be built before the wardrobe."""
        image = Image.open(FIXTURES / "garment.png").convert("RGBA")
        return Garment(
            id="fixture",
            category=Category.TOPS,
            texture_path="/fixtures/garment.png",
            anchors=suggest_anchors(image),
            anchors_verified=True,
        )

    return app


app = create_app()
