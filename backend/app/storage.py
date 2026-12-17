import json
import sqlite3
from datetime import datetime, timezone
from pathlib import Path

from .models import Category, Garment, GarmentAnchors


def _now() -> str:
    return datetime.now(timezone.utc).isoformat(timespec="seconds")


def _to_garment(row: sqlite3.Row) -> Garment:
    return Garment(
        id=row["id"],
        category=Category(row["category"]),
        texture_path=row["texture_path"],
        anchors=GarmentAnchors.model_validate(json.loads(row["anchors"])),
        anchors_verified=bool(row["anchors_verified"]),
    )


def create(
    conn: sqlite3.Connection,
    *,
    garment_id: str,
    category: Category,
    texture_path: str,
    original_path: str,
    anchors: GarmentAnchors,
    anchors_verified: bool = False,
) -> Garment:
    conn.execute(
        "INSERT INTO garments (id, category, texture_path, original_path, anchors,"
        " anchors_verified, created_at) VALUES (?, ?, ?, ?, ?, ?, ?)",
        (
            garment_id,
            category.value,
            texture_path,
            original_path,
            anchors.model_dump_json(),
            int(anchors_verified),
            _now(),
        ),
    )
    conn.commit()
    return get(conn, garment_id)  # type: ignore[return-value]


def get(conn: sqlite3.Connection, garment_id: str) -> Garment | None:
    row = conn.execute(
        "SELECT * FROM garments WHERE id = ? AND deleted_at IS NULL",
        (garment_id,),
    ).fetchone()
    return _to_garment(row) if row else None


def list_garments(
    conn: sqlite3.Connection,
    *,
    category: Category | None = None,
    needs_anchors: bool = False,
    limit: int = 50,
    offset: int = 0,
) -> list[Garment]:
    sql = "SELECT * FROM garments WHERE deleted_at IS NULL"
    params: list[object] = []
    if category is not None:
        sql += " AND category = ?"
        params.append(category.value)
    if needs_anchors:
        sql += " AND anchors_verified = 0"
    sql += " ORDER BY created_at DESC, id DESC LIMIT ? OFFSET ?"
    params.extend((limit, offset))
    return [_to_garment(row) for row in conn.execute(sql, params)]


def update(
    conn: sqlite3.Connection,
    garment_id: str,
    *,
    category: Category | None = None,
    anchors: GarmentAnchors | None = None,
    anchors_verified: bool | None = None,
) -> Garment | None:
    assignments: list[str] = []
    params: list[object] = []
    if category is not None:
        assignments.append("category = ?")
        params.append(category.value)
    if anchors is not None:
        assignments.append("anchors = ?")
        params.append(anchors.model_dump_json())
    if anchors_verified is not None:
        assignments.append("anchors_verified = ?")
        params.append(int(anchors_verified))
    if not assignments:
        return get(conn, garment_id)

    params.append(garment_id)
    conn.execute(
        f"UPDATE garments SET {', '.join(assignments)}"
        " WHERE id = ? AND deleted_at IS NULL",
        params,
    )
    conn.commit()
    return get(conn, garment_id)


def delete(
    conn: sqlite3.Connection,
    garment_id: str,
    *,
    cleanup_paths: tuple[Path, ...] = (),
) -> bool:
    row = conn.execute(
        "SELECT id FROM garments WHERE id = ? AND deleted_at IS NULL",
        (garment_id,),
    ).fetchone()
    if row is None:
        return False

    with conn:
        conn.execute(
            "UPDATE garments SET deleted_at = ? WHERE id = ?",
            (_now(), garment_id),
        )
        for path in cleanup_paths:
            enqueue_cleanup(conn, path, "garment")
    return True


def enqueue_cleanup(conn: sqlite3.Connection, path: Path, kind: str) -> None:
    conn.execute(
        "INSERT INTO cleanup_jobs (path, kind, created_at) VALUES (?, ?, ?)",
        (str(path), kind, _now()),
    )


def process_cleanup(conn: sqlite3.Connection) -> None:
    jobs = conn.execute("SELECT * FROM cleanup_jobs ORDER BY id").fetchall()
    for job in jobs:
        try:
            Path(job["path"]).unlink(missing_ok=True)
        except OSError as error:
            conn.execute(
                "UPDATE cleanup_jobs SET attempts = attempts + 1, last_error = ? WHERE id = ?",
                (str(error), job["id"]),
            )
        else:
            conn.execute("DELETE FROM cleanup_jobs WHERE id = ?", (job["id"],))
    conn.commit()
