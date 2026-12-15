import json
import sqlite3
from datetime import datetime, timezone

from .models import Category, Garment, GarmentAnchors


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
            datetime.now(timezone.utc).isoformat(timespec="seconds"),
        ),
    )
    conn.commit()
    return get(conn, garment_id)  # type: ignore[return-value]


def get(conn: sqlite3.Connection, garment_id: str) -> Garment | None:
    row = conn.execute("SELECT * FROM garments WHERE id = ?", (garment_id,)).fetchone()
    return _to_garment(row) if row else None


def list_garments(
    conn: sqlite3.Connection,
    *,
    category: Category | None = None,
    needs_anchors: bool = False,
) -> list[Garment]:
    sql = "SELECT * FROM garments"
    clauses: list[str] = []
    params: list[object] = []
    if category is not None:
        clauses.append("category = ?")
        params.append(category.value)
    if needs_anchors:
        clauses.append("anchors_verified = 0")
    if clauses:
        sql += " WHERE " + " AND ".join(clauses)
    sql += " ORDER BY created_at DESC"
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
    conn.execute(f"UPDATE garments SET {', '.join(assignments)} WHERE id = ?", params)
    conn.commit()
    return get(conn, garment_id)


def delete(conn: sqlite3.Connection, garment_id: str) -> bool:
    cursor = conn.execute("DELETE FROM garments WHERE id = ?", (garment_id,))
    conn.commit()
    return cursor.rowcount > 0
