import json
import sqlite3
from datetime import datetime, timedelta, timezone
from pathlib import Path

from ..storage import enqueue_cleanup

RETENTION_DAYS = 7


def _now() -> datetime:
    return datetime.now(timezone.utc)


def _timestamp(value: datetime) -> str:
    return value.isoformat(timespec="seconds")


def create_run(
    conn: sqlite3.Connection,
    *,
    run_id: str,
    query_path: Path,
    reference_path: Path | None,
    payload: dict,
    retention_days: int = RETENTION_DAYS,
) -> None:
    created = _now()
    conn.execute(
        "INSERT INTO runway_runs (id, status, mode, query_path, reference_path,"
        " result_json, created_at, expires_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
        (
            run_id,
            payload.get("status", "failed"),
            payload.get("mode"),
            str(query_path),
            str(reference_path) if reference_path is not None else None,
            json.dumps(payload),
            _timestamp(created),
            _timestamp(created + timedelta(days=retention_days)),
        ),
    )
    conn.commit()


def get_run(conn: sqlite3.Connection, run_id: str) -> dict | None:
    row = conn.execute(
        "SELECT result_json FROM runway_runs"
        " WHERE id = ? AND deleted_at IS NULL AND expires_at > ?",
        (run_id, _timestamp(_now())),
    ).fetchone()
    return json.loads(row["result_json"]) if row else None


def delete_run(conn: sqlite3.Connection, run_id: str) -> bool:
    row = conn.execute(
        "SELECT query_path, reference_path FROM runway_runs"
        " WHERE id = ? AND deleted_at IS NULL",
        (run_id,),
    ).fetchone()
    if row is None:
        return False

    with conn:
        conn.execute(
            "UPDATE runway_runs SET deleted_at = ? WHERE id = ?",
            (_timestamp(_now()), run_id),
        )
        enqueue_cleanup(conn, Path(row["query_path"]), "run")
        if row["reference_path"]:
            enqueue_cleanup(conn, Path(row["reference_path"]), "run")
    return True


def expire_runs(conn: sqlite3.Connection) -> int:
    rows = conn.execute(
        "SELECT id, query_path, reference_path FROM runway_runs"
        " WHERE deleted_at IS NULL AND expires_at <= ?",
        (_timestamp(_now()),),
    ).fetchall()
    if not rows:
        return 0

    now = _timestamp(_now())
    with conn:
        for row in rows:
            conn.execute(
                "UPDATE runway_runs SET deleted_at = ? WHERE id = ?",
                (now, row["id"]),
            )
            enqueue_cleanup(conn, Path(row["query_path"]), "run")
            if row["reference_path"]:
                enqueue_cleanup(conn, Path(row["reference_path"]), "run")
    return len(rows)
