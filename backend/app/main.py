from contextlib import asynccontextmanager

from fastapi import FastAPI
from starlette.exceptions import HTTPException as StarletteHTTPException

from .config import load_settings
from .db import connect, init_db
from .errors import ApiError, api_error_handler, http_error_handler


def create_app() -> FastAPI:
    settings = load_settings()

    @asynccontextmanager
    async def lifespan(app: FastAPI):
        for directory in (settings.originals_dir, settings.textures_dir):
            directory.mkdir(parents=True, exist_ok=True)
        init_db(settings.db_path)
        yield

    app = FastAPI(title="Wardrobe", version="0.1.0", lifespan=lifespan)
    app.state.settings = settings
    app.add_exception_handler(ApiError, api_error_handler)
    app.add_exception_handler(StarletteHTTPException, http_error_handler)

    @app.get("/healthz")
    def healthz() -> dict[str, str]:
        conn = connect(settings.db_path)
        try:
            conn.execute("SELECT 1").fetchone()
        finally:
            conn.close()
        return {"status": "ok", "db": "ok"}

    return app


app = create_app()
