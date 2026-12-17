import sqlite3
from pathlib import Path

SCHEMA = """
CREATE TABLE IF NOT EXISTS garments (
    id TEXT PRIMARY KEY,
    category TEXT NOT NULL,
    texture_path TEXT NOT NULL,
    original_path TEXT NOT NULL,
    anchors TEXT NOT NULL,
    anchors_verified INTEGER NOT NULL DEFAULT 0,
    created_at TEXT NOT NULL DEFAULT (datetime('now')),
    deleted_at TEXT
);
CREATE INDEX IF NOT EXISTS garments_category ON garments (category);

CREATE TABLE IF NOT EXISTS looks (
    id TEXT PRIMARY KEY,
    name TEXT NOT NULL,
    brief TEXT,
    created_at TEXT NOT NULL,
    updated_at TEXT NOT NULL
);
CREATE INDEX IF NOT EXISTS looks_created ON looks (created_at);

CREATE TABLE IF NOT EXISTS look_items (
    look_id TEXT NOT NULL REFERENCES looks (id) ON DELETE CASCADE,
    garment_id TEXT NOT NULL,
    slot TEXT NOT NULL,
    pinned INTEGER NOT NULL DEFAULT 0,
    position TEXT,
    PRIMARY KEY (look_id, garment_id)
);
CREATE INDEX IF NOT EXISTS look_items_look ON look_items (look_id);

CREATE TABLE IF NOT EXISTS runway_runs (
    id TEXT PRIMARY KEY,
    status TEXT NOT NULL,
    mode TEXT,
    query_path TEXT NOT NULL,
    reference_path TEXT,
    result_json TEXT NOT NULL,
    created_at TEXT NOT NULL,
    expires_at TEXT NOT NULL,
    deleted_at TEXT
);
CREATE INDEX IF NOT EXISTS runway_runs_expiry ON runway_runs (expires_at);

CREATE TABLE IF NOT EXISTS cleanup_jobs (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    path TEXT NOT NULL,
    kind TEXT NOT NULL,
    attempts INTEGER NOT NULL DEFAULT 0,
    last_error TEXT,
    created_at TEXT NOT NULL
);
"""

COLUMN_MIGRATIONS = {
    "garments": {
        "deleted_at": "TEXT",
    },
}


def connect(db_path: Path) -> sqlite3.Connection:
    conn = sqlite3.connect(db_path)
    conn.row_factory = sqlite3.Row
    conn.execute("PRAGMA foreign_keys = ON")
    return conn


def _ensure_columns(conn: sqlite3.Connection) -> None:
    for table, columns in COLUMN_MIGRATIONS.items():
        existing = {
            row["name"]
            for row in conn.execute(f"PRAGMA table_info({table})").fetchall()
        }
        for name, definition in columns.items():
            if name not in existing:
                conn.execute(f"ALTER TABLE {table} ADD COLUMN {name} {definition}")


def init_db(db_path: Path) -> None:
    db_path.parent.mkdir(parents=True, exist_ok=True)
    conn = connect(db_path)
    try:
        conn.executescript(SCHEMA)
        _ensure_columns(conn)
        conn.commit()
    finally:
        conn.close()
