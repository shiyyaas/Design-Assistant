import shutil
import uuid
from pathlib import Path

from fastapi import APIRouter, File, Request, UploadFile
from fastapi.responses import FileResponse

from ..config import Settings
from ..errors import ApiError
from ..runway.analyze import analyze

router = APIRouter(prefix="/runway", tags=["runway"])

MAX_UPLOAD_BYTES = 200 * 1024 * 1024


def _runs_dir(settings: Settings) -> Path:
    return settings.data_dir / "runway"


def _save(upload: UploadFile, target: Path) -> None:
    target.parent.mkdir(parents=True, exist_ok=True)
    size = 0
    with target.open("wb") as handle:
        while chunk := upload.file.read(1024 * 1024):
            size += len(chunk)
            if size > MAX_UPLOAD_BYTES:
                handle.close()
                target.unlink(missing_ok=True)
                raise ApiError("file_too_large", "That clip is larger than 200 MB.", 413)
            handle.write(chunk)


@router.post("/analyze")
def analyse(
    request: Request,
    file: UploadFile = File(...),
    reference: UploadFile | None = File(None),
) -> dict:
    settings: Settings = request.app.state.settings
    run_id = uuid.uuid4().hex
    directory = _runs_dir(settings) / run_id
    directory.mkdir(parents=True, exist_ok=True)

    query_path = directory / "query"
    _save(file, query_path)

    reference_path = None
    if reference is not None:
        reference_path = directory / "reference"
        _save(reference, reference_path)

    try:
        payload = analyze(query_path, reference_path)
    except ApiError:
        raise
    except Exception as error:
        shutil.rmtree(directory, ignore_errors=True)
        raise ApiError("analysis_failed", f"The clip could not be analysed: {error}", 422)

    payload["id"] = run_id
    payload["video_url"] = f"/runway/{run_id}/video"
    return payload


@router.get("/{run_id}/video")
def video(request: Request, run_id: str) -> FileResponse:
    settings: Settings = request.app.state.settings
    path = _runs_dir(settings) / run_id / "query"
    if not path.exists():
        raise ApiError("run_not_found", "That analysis is no longer available.", 404)
    return FileResponse(path, media_type="video/mp4")
