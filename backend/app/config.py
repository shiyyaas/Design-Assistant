import os
from dataclasses import dataclass
from pathlib import Path


@dataclass(frozen=True)
class Settings:
    data_dir: Path
    max_upload_bytes: int
    max_pixels: int
    allowed_origins: tuple[str, ...]
    api_token: str | None

    @property
    def originals_dir(self) -> Path:
        return self.data_dir / "originals"

    @property
    def textures_dir(self) -> Path:
        return self.data_dir / "textures"

    @property
    def db_path(self) -> Path:
        return self.data_dir / "wardrobe.sqlite3"


def load_settings() -> Settings:
    return Settings(
        data_dir=Path(os.environ.get("WARDROBE_DATA_DIR", "data")).resolve(),
        max_upload_bytes=int(os.environ.get("WARDROBE_MAX_UPLOAD_BYTES", 20 * 1024 * 1024)),
        max_pixels=int(os.environ.get("WARDROBE_MAX_PIXELS", 40_000_000)),
        allowed_origins=tuple(
            origin.strip()
            for origin in os.environ.get(
                "WARDROBE_ALLOWED_ORIGINS", "http://localhost:5173"
            ).split(",")
            if origin.strip()
        ),
        api_token=(os.environ.get("FASHYY_API_TOKEN") or "").strip() or None,
    )
