import uuid
from pathlib import Path

from fastapi import APIRouter, File, Form, Query, Request, UploadFile
from fastapi.responses import FileResponse
from pydantic import BaseModel

from ..anchors import suggest_anchors
from ..category import suggest_category
from ..config import Settings
from ..db import connect
from ..errors import ApiError
from ..extraction import ExtractionMode, extract_garment
from ..models import Category, Garment, GarmentAnchors, Point
from ..storage import create, delete, get, list_garments, process_cleanup, update
from ..validation import encode_png, load_upload

router = APIRouter(prefix="/garments", tags=["garments"])


class UploadResult(BaseModel):
    garment: Garment
    flags: list[str]
    removed_skin_fraction: float
    suggested_category: Category | None = None
    suggested_confidence: float | None = None


class GarmentPatch(BaseModel):
    category: Category | None = None
    anchors: GarmentAnchors | None = None
    anchors_verified: bool | None = None


class EraseRect(BaseModel):
    x: float
    y: float
    width: float
    height: float


class EraseRequest(BaseModel):
    rects: list[EraseRect]


def _settings(request: Request) -> Settings:
    return request.app.state.settings


def _texture_file(settings: Settings, garment_id: str) -> Path:
    return settings.textures_dir / f"{garment_id}.png"


def _original_file(settings: Settings, garment_id: str) -> Path:
    return settings.originals_dir / f"{garment_id}.png"


def _require(conn, garment_id: str) -> Garment:
    garment = get(conn, garment_id)
    if garment is None:
        raise ApiError("garment_not_found", "No garment with that id.", 404)
    return garment


@router.get("", response_model=list[Garment])
def index(
    request: Request,
    category: Category | None = None,
    needs_anchors: bool = False,
    limit: int = Query(50, ge=1, le=200),
    offset: int = Query(0, ge=0),
) -> list[Garment]:
    settings = _settings(request)
    conn = connect(settings.db_path)
    try:
        return list_garments(
            conn,
            category=category,
            needs_anchors=needs_anchors,
            limit=limit,
            offset=offset,
        )
    finally:
        conn.close()


@router.post("", response_model=UploadResult, status_code=201)
def upload(
    request: Request,
    file: UploadFile = File(...),
    mode: ExtractionMode = Form(ExtractionMode.FLAT),
    category: Category | None = Form(None),
) -> UploadResult:
    settings = _settings(request)
    image = load_upload(
        file.file.read(),
        max_bytes=settings.max_upload_bytes,
        max_pixels=settings.max_pixels,
    )
    result = extract_garment(image, mode)
    if "empty_mask" in result.flags:
        raise ApiError(
            "extraction_failed",
            "No garment was found in that photograph. Try a plainer background.",
            422,
        )

    suggestion = suggest_category(image)
    resolved = category or (suggestion[0] if suggestion else Category.UNCATEGORIZED)

    garment_id = uuid.uuid4().hex
    _original_file(settings, garment_id).write_bytes(encode_png(image))
    _texture_file(settings, garment_id).write_bytes(encode_png(result.texture))

    conn = connect(settings.db_path)
    try:
        garment = create(
            conn,
            garment_id=garment_id,
            category=resolved,
            texture_path=f"/garments/{garment_id}/texture",
            original_path=f"/garments/{garment_id}/original",
            anchors=suggest_anchors(result.texture),
        )
    finally:
        conn.close()
    return UploadResult(
        garment=garment,
        flags=result.flags,
        removed_skin_fraction=result.removed_skin_fraction,
        suggested_category=suggestion[0] if suggestion else None,
        suggested_confidence=suggestion[1] if suggestion else None,
    )


@router.get("/{garment_id}", response_model=Garment)
def show(request: Request, garment_id: str) -> Garment:
    settings = _settings(request)
    conn = connect(settings.db_path)
    try:
        return _require(conn, garment_id)
    finally:
        conn.close()


@router.patch("/{garment_id}", response_model=Garment)
def patch(request: Request, garment_id: str, body: GarmentPatch) -> Garment:
    settings = _settings(request)
    conn = connect(settings.db_path)
    try:
        _require(conn, garment_id)
        updated = update(
            conn,
            garment_id,
            category=body.category,
            anchors=body.anchors,
            anchors_verified=body.anchors_verified,
        )
    finally:
        conn.close()
    if updated is None:
        raise ApiError("garment_not_found", "No garment with that id.", 404)
    return updated


@router.delete("/{garment_id}", status_code=204)
def destroy(request: Request, garment_id: str) -> None:
    settings = _settings(request)
    conn = connect(settings.db_path)
    try:
        deleted = delete(
            conn,
            garment_id,
            cleanup_paths=(
                _texture_file(settings, garment_id),
                _original_file(settings, garment_id),
            ),
        )
        if not deleted:
            raise ApiError("garment_not_found", "No garment with that id.", 404)
        process_cleanup(conn)
    finally:
        conn.close()


@router.get("/{garment_id}/texture")
def texture(request: Request, garment_id: str) -> FileResponse:
    settings = _settings(request)
    conn = connect(settings.db_path)
    try:
        _require(conn, garment_id)
    finally:
        conn.close()
    path = _texture_file(settings, garment_id)
    if not path.exists():
        raise ApiError("texture_missing", "The cutout for that garment is gone.", 404)
    return FileResponse(path, media_type="image/png")


@router.get("/{garment_id}/original")
def original(request: Request, garment_id: str) -> FileResponse:
    settings = _settings(request)
    conn = connect(settings.db_path)
    try:
        _require(conn, garment_id)
    finally:
        conn.close()
    path = _original_file(settings, garment_id)
    if not path.exists():
        raise ApiError("original_missing", "The original photo for that garment is gone.", 404)
    return FileResponse(path, media_type="image/png")


@router.post("/{garment_id}/erase", response_model=Garment)
def erase(request: Request, garment_id: str, body: EraseRequest) -> Garment:
    """Clear regions of the cutout by hand, then re-suggest anchors."""
    from PIL import Image, ImageDraw

    settings = _settings(request)
    conn = connect(settings.db_path)
    try:
        _require(conn, garment_id)
    finally:
        conn.close()

    path = _texture_file(settings, garment_id)
    if not path.exists():
        raise ApiError("texture_missing", "The cutout for that garment is gone.", 404)

    texture = Image.open(path).convert("RGBA")
    draw = ImageDraw.Draw(texture)
    for rect in body.rects:
        box = (
            int(rect.x * texture.width),
            int(rect.y * texture.height),
            int((rect.x + rect.width) * texture.width),
            int((rect.y + rect.height) * texture.height),
        )
        draw.rectangle(box, fill=(0, 0, 0, 0))

    bounds = texture.split()[-1].getbbox()
    if bounds is None:
        raise ApiError("erase_emptied_cutout", "That removed the whole garment.", 422)
    texture = texture.crop(bounds)
    path.write_bytes(encode_png(texture))

    conn = connect(settings.db_path)
    try:
        updated = update(
            conn,
            garment_id,
            anchors=suggest_anchors(texture),
            anchors_verified=False,
        )
    finally:
        conn.close()
    if updated is None:
        raise ApiError("garment_not_found", "No garment with that id.", 404)
    return updated
