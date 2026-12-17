from fastapi import APIRouter, Query, Request

from ..config import Settings
from ..db import connect
from ..errors import ApiError
from ..looks import (
    Look,
    LookCreate,
    LookPatch,
    create_look,
    delete_look,
    get_look,
    list_looks,
    update_look,
)

router = APIRouter(prefix="/looks", tags=["looks"])


def _settings(request: Request) -> Settings:
    return request.app.state.settings


@router.get("", response_model=list[Look])
def index(
    request: Request,
    limit: int = Query(50, ge=1, le=200),
    offset: int = Query(0, ge=0),
) -> list[Look]:
    conn = connect(_settings(request).db_path)
    try:
        return list_looks(conn, limit=limit, offset=offset)
    finally:
        conn.close()


@router.post("", response_model=Look, status_code=201)
def create(request: Request, body: LookCreate) -> Look:
    conn = connect(_settings(request).db_path)
    try:
        return create_look(conn, body)
    finally:
        conn.close()


@router.get("/{look_id}", response_model=Look)
def show(request: Request, look_id: str) -> Look:
    conn = connect(_settings(request).db_path)
    try:
        look = get_look(conn, look_id)
    finally:
        conn.close()
    if look is None:
        raise ApiError("look_not_found", "No look with that id.", 404)
    return look


@router.patch("/{look_id}", response_model=Look)
def patch(request: Request, look_id: str, body: LookPatch) -> Look:
    conn = connect(_settings(request).db_path)
    try:
        look = update_look(
            conn,
            look_id,
            name=body.name,
            brief=body.brief,
            brief_provided="brief" in body.model_fields_set,
            items=body.items,
        )
    finally:
        conn.close()
    if look is None:
        raise ApiError("look_not_found", "No look with that id.", 404)
    return look


@router.delete("/{look_id}", status_code=204)
def destroy(request: Request, look_id: str) -> None:
    conn = connect(_settings(request).db_path)
    try:
        if not delete_look(conn, look_id):
            raise ApiError("look_not_found", "No look with that id.", 404)
    finally:
        conn.close()
