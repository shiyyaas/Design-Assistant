import json
import sqlite3
import uuid
from datetime import datetime, timezone
from enum import Enum

from pydantic import BaseModel, Field

from .errors import ApiError
from .storage import get as get_garment


class LookSlot(str, Enum):
    TOP = "top"
    BOTTOM = "bottom"
    SHOES = "shoes"
    OUTERWEAR = "outerwear"


class LookItemInput(BaseModel):
    garment_id: str = Field(min_length=1)
    slot: LookSlot
    pinned: bool = False
    position: dict[str, float] | None = None


class LookItem(LookItemInput):
    pass


class Look(BaseModel):
    id: str
    name: str
    brief: str | None = None
    items: list[LookItem]


class LookCreate(BaseModel):
    name: str = Field(min_length=1, max_length=120)
    brief: str | None = None
    items: list[LookItemInput] = Field(default_factory=list)


class LookPatch(BaseModel):
    name: str | None = Field(default=None, min_length=1, max_length=120)
    brief: str | None = None
    items: list[LookItemInput] | None = None


def _now() -> str:
    return datetime.now(timezone.utc).isoformat(timespec="seconds")


def _items(conn: sqlite3.Connection, look_id: str) -> list[LookItem]:
    rows = conn.execute(
        "SELECT * FROM look_items WHERE look_id = ? ORDER BY rowid",
        (look_id,),
    ).fetchall()
    return [
        LookItem(
            garment_id=row["garment_id"],
            slot=LookSlot(row["slot"]),
            pinned=bool(row["pinned"]),
            position=json.loads(row["position"]) if row["position"] else None,
        )
        for row in rows
    ]


def _to_look(conn: sqlite3.Connection, row: sqlite3.Row) -> Look:
    return Look(
        id=row["id"],
        name=row["name"],
        brief=row["brief"],
        items=_items(conn, row["id"]),
    )


def get_look(conn: sqlite3.Connection, look_id: str) -> Look | None:
    row = conn.execute("SELECT * FROM looks WHERE id = ?", (look_id,)).fetchone()
    return _to_look(conn, row) if row else None


def list_looks(
    conn: sqlite3.Connection,
    *,
    limit: int = 50,
    offset: int = 0,
) -> list[Look]:
    rows = conn.execute(
        "SELECT * FROM looks ORDER BY created_at DESC, id DESC LIMIT ? OFFSET ?",
        (limit, offset),
    ).fetchall()
    return [_to_look(conn, row) for row in rows]


def _validate_items(conn: sqlite3.Connection, items: list[LookItemInput]) -> None:
    seen: set[str] = set()
    for item in items:
        if item.garment_id in seen:
            raise ApiError("look_invalid", "A garment can appear only once in a look.", 422)
        seen.add(item.garment_id)
        if get_garment(conn, item.garment_id) is None:
            raise ApiError(
                "garment_not_found",
                f"No garment with id {item.garment_id}.",
                404,
            )


def _insert_items(conn: sqlite3.Connection, look_id: str, items: list[LookItemInput]) -> None:
    for item in items:
        conn.execute(
            "INSERT INTO look_items (look_id, garment_id, slot, pinned, position)"
            " VALUES (?, ?, ?, ?, ?)",
            (
                look_id,
                item.garment_id,
                item.slot.value,
                int(item.pinned),
                json.dumps(item.position) if item.position is not None else None,
            ),
        )


def create_look(conn: sqlite3.Connection, body: LookCreate) -> Look:
    _validate_items(conn, body.items)
    look_id = uuid.uuid4().hex
    now = _now()
    with conn:
        conn.execute(
            "INSERT INTO looks (id, name, brief, created_at, updated_at)"
            " VALUES (?, ?, ?, ?, ?)",
            (look_id, body.name, body.brief, now, now),
        )
        _insert_items(conn, look_id, body.items)
    return get_look(conn, look_id)  # type: ignore[return-value]


def update_look(
    conn: sqlite3.Connection,
    look_id: str,
    *,
    name: str | None = None,
    brief: str | None = None,
    brief_provided: bool = False,
    items: list[LookItemInput] | None = None,
) -> Look | None:
    if get_look(conn, look_id) is None:
        return None
    if items is not None:
        _validate_items(conn, items)

    assignments = ["updated_at = ?"]
    params: list[object] = [_now()]
    if name is not None:
        assignments.append("name = ?")
        params.append(name)
    if brief_provided:
        assignments.append("brief = ?")
        params.append(brief)
    params.append(look_id)

    with conn:
        conn.execute(
            f"UPDATE looks SET {', '.join(assignments)} WHERE id = ?",
            params,
        )
        if items is not None:
            conn.execute("DELETE FROM look_items WHERE look_id = ?", (look_id,))
            _insert_items(conn, look_id, items)
    return get_look(conn, look_id)


def delete_look(conn: sqlite3.Connection, look_id: str) -> bool:
    cursor = conn.execute("DELETE FROM looks WHERE id = ?", (look_id,))
    conn.commit()
    return cursor.rowcount > 0
