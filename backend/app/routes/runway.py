import shutil
import uuid
from pathlib import Path

from fastapi import APIRouter, File, Request, UploadFile
from fastapi.responses import FileResponse

from ..config import Settings
from ..db import connect
from ..errors import ApiError
from ..runway.analyze import analyze
from ..runway.store import create_run, delete_run, expire_runs, get_run
from ..storage import process_cleanup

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


def _purge_expired(settings: Settings) -> None:
    conn = connect(settings.db_path)
    try:
        expire_runs(conn)
        process_cleanup(conn)
    finally:
        conn.close()


@router.post("/analyze")
def analyse(
    request: Request,
    file: UploadFile = File(...),
    reference: UploadFile | None = File(None),
) -> dict:
    settings: Settings = request.app.state.settings
    _purge_expired(settings)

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
        shutil.rmtree(directory, ignore_errors=True)
        raise
    except Exception as error:
        shutil.rmtree(directory, ignore_errors=True)
        raise ApiError("analysis_failed", f"The clip could not be analysed: {error}", 422)

    payload["id"] = run_id
    payload["video_url"] = f"/runway/{run_id}/video"

    conn = connect(settings.db_path)
    try:
        create_run(
            conn,
            run_id=run_id,
            query_path=query_path,
            reference_path=reference_path,
            payload=payload,
        )
    except Exception:
        shutil.rmtree(directory, ignore_errors=True)
        raise
    finally:
        conn.close()
    return payload


@router.get("/{run_id}")
def show(request: Request, run_id: str) -> dict:
    settings: Settings = request.app.state.settings
    _purge_expired(settings)
    conn = connect(settings.db_path)
    try:
        payload = get_run(conn, run_id)
    finally:
        conn.close()
    if payload is None:
        raise ApiError("run_not_found", "That analysis is no longer available.", 404)
    return payload


@router.get("/{run_id}/video")
def video(request: Request, run_id: str) -> FileResponse:
    settings: Settings = request.app.state.settings
    _purge_expired(settings)
    conn = connect(settings.db_path)
    try:
        if get_run(conn, run_id) is None:
            raise ApiError("run_not_found", "That analysis is no longer available.", 404)
    finally:
        conn.close()

    path = _runs_dir(settings) / run_id / "query"
    if not path.exists():
        raise ApiError("run_not_found", "That analysis is no longer available.", 404)
    return FileResponse(path, media_type="video/mp4")


@router.delete("/{run_id}", status_code=204)
def destroy(request: Request, run_id: str) -> None:
    settings: Settings = request.app.state.settings
    _purge_expired(settings)
    conn = connect(settings.db_path)
    try:
        if not delete_run(conn, run_id):
            raise ApiError("run_not_found", "That analysis is no longer available.", 404)
        process_cleanup(conn)
    finally:
        conn.close()
