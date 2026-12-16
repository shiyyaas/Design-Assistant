# Wardrobe research 07 — Offline storage, sync and deletion

16 December 2026 · [Wardrobe guide](README.md) · [Outfit requirements](OUTFITS.md)

**Recommendation to test.** Give each device a local SQLite catalogue and private media directory. Make browsing, manual entry, outfit editing and wear logging work in airplane mode. Start with one device and a tested backup and restore path. Add account-based sync when the phone-to-desktop workflow justifies the extra privacy and conflict handling.

**Decision for the first release.** Does someone need to prepare a look on desktop and see it on their phone before leaving for a casting? If this is essential, test two-device sync before promising it. Otherwise, a local wardrobe with an explicit transfer option is the smaller first experiment.

## What users would see

| Situation | Expected experience |
|---|---|
| Offline at a fitting | Browse downloaded items and save changes immediately. Show **Saved on this device**. |
| New photo without network | Save the photo and manual tags. If processing needs a server, offer **Process when online** with explicit permission. |
| Phone edited a look while desktop was offline | Keep both versions when edits conflict. Show which pieces changed and let the wearer choose. |
| A borrowed jacket has gone back | Archive it from current suggestions. Preserve the record of past wears. |
| Delete a private photo | Hide it immediately. Report outstanding cleanup or remote deletion until acknowledged. |

Use the [item and outfit screens](../../design.md) and [SimpleCloset references](WARDROBE-APPS.md#design-references) to review how sync status, location and history fit without crowding the grid.

## Architecture options

| Option | Benefit | Cost |
|---|---|---|
| Existing server catalogue | One store and one processing service | Phone depends on connectivity to that service |
| Local catalogue and explicit export | Offline control and simpler recovery testing | Devices can diverge after export |
| Local catalogue plus optional sync | Phone and desktop can both edit offline | Requires owner checks, conflict resolution, deletion propagation and recovery |

[Android's offline-first guide](https://developer.android.com/topic/architecture/data-layer/offline-first) describes local reads and queued network work. In this proposal, Android can use Room over SQLite and desktop can use SQLite directly. Each owns its own file. Exchange versioned changes through an API. Never copy a live database between active writers.

## Proposed relationships

The [current schema](../../../backend/app/db.py) holds a single garments table with image paths and anchors. The following diagram proposes extensions. One owner can have multiple wardrobes. Scope every record and lookup to an authorised wardrobe.

```mermaid
erDiagram
    WARDROBE ||--o{ GARMENT : contains
    GARMENT ||--o{ GARMENT_PHOTO : appears_in
    PHOTO ||--o{ GARMENT_PHOTO : depicts
    GARMENT_PHOTO ||--o{ CUTOUT : produces
    GARMENT ||--o{ AVAILABILITY : schedules
    OUTFIT ||--|{ OUTFIT_VERSION : preserves
    OUTFIT_VERSION ||--|{ PIECE : includes
    GARMENT ||--o{ PIECE : supplies
    OUTFIT_VERSION ||--o{ PLAN : schedules
    OUTFIT_VERSION ||--o{ WEAR : records
```

- **Garment** identifies one physical item. Keep user-confirmed tags separate from predictions. Store loan and laundry periods as availability intervals.
- **Photo and garment photo** allow one picture to contain several pieces and one piece to have several views. Store the selected region on the link. Keep media in private files and use stable IDs instead of device paths in messages.
- **Cutout** owns a specific mask revision, anchors and verification state. A replaced mask needs a fresh anchor check. Derived thumbnails and embeddings inherit the source's deletion policy.
- **Outfit version and piece** preserve membership, pins and optional board positions. Editing tomorrow's plan creates a new version. Yesterday's wear continues to reference the old one.
- **Plan and wear** remain separate. Cancelling a plan adds no wear. Give each confirmed wear a stable event ID so a network retry cannot increase counts twice.

Use composite foreign keys including wardrobe ID to prevent cross-wardrobe links. [SQLite foreign keys](https://sqlite.org/foreignkeys.html) need explicit verification on each connection. Index the garment-to-photo and garment-to-outfit links in both lookup directions.

## Finding 1 — a failed deletion can leave files behind

At [the tested revision](https://github.com/shiyyaas/Design-Assistant/blob/4fe528afa949c695c4a4081882206053e3d56584/backend/app/routes/garments.py#L159-L168), the [storage helper](../../../backend/app/storage.py) commits the row deletion before the route removes the two files. I simulated a permission failure on the first file operation using a temporary database and two placeholders.

| First request | Retry after clearing the fault | Rows left | Files left |
|---|---|---:|---:|
| HTTP 500 | HTTP 404 | 0 | 2 |

The retry cannot find the garment, so it never reaches file cleanup. This demonstrates a recovery gap under an injected failure. It does not establish that anyone's photos were exposed.

**Proposed remedy.** In the same database transaction, hide the record and enqueue cleanup for each unreferenced asset. A worker checks remaining references, removes each file and acknowledges its job. Treat an already absent file as success. Retry permission failures and display pending status. Prevent new links to assets marked for deletion.

Deleting a jacket from a group photo may leave it visible in another item's original. Explain this before deletion and offer to remove the source everywhere or retain only separately reviewed crops. Distinguish archival from permanent erasure. Redact permanently erased pieces from past looks and purge associated previews, embeddings and queued uploads.

<details>
<summary>Reproduce the API failure with backend dependencies installed</summary>

Run from the repository root. Only temporary placeholder files are used.

```sh
cd backend
python - <<'PY'
from pathlib import Path
from tempfile import TemporaryDirectory
from unittest.mock import patch
import os, sqlite3
from fastapi.testclient import TestClient
from app.main import create_app

with TemporaryDirectory() as d, patch.dict(os.environ, WARDROBE_DATA_DIR=d):
    app = create_app()
    with TestClient(app, raise_server_exceptions=False) as client:
        s = app.state.settings
        paths = [p / 'test.png' for p in (s.originals_dir, s.textures_dir)]
        for p in paths:
            p.write_bytes(b'placeholder')
        db = sqlite3.connect(s.db_path)
        db.execute("INSERT INTO garments(id,category,texture_path,original_path,anchors) VALUES('test','tops','t','o','{}')")
        db.commit()
        with patch.object(Path, 'unlink', side_effect=PermissionError):
            first = client.delete('/garments/test').status_code
        retry = client.delete('/garments/test').status_code
        rows = db.execute("SELECT count(*) FROM garments").fetchone()[0]
        print(first, retry, rows, sum(p.exists() for p in paths))
        db.close()
PY
```

</details>

## Finding 2 — stale edits and cleanup retries

For opt-in sync, commit the local edit and an outgoing operation together. Give each operation a unique ID, record the revision it started from and retain it until acknowledged. The server must check ownership, deduplicate operations and apply an edit only against its expected revision. Use server-issued change cursors for incremental downloads.

The following small SQLite experiment models the receiving side. I tested two edits starting at revision 1, deletion at revision 2, a stale edit after deletion and an interrupted file cleanup. The first edit succeeded, the competing edit changed zero rows, and the deleted item stayed deleted. One pending job survived a database reopen. Retrying after the file disappeared cleared the job.

```python
import sqlite3
from pathlib import Path
from tempfile import TemporaryDirectory

with TemporaryDirectory() as folder:
    db = Path(folder) / 'test.db'
    photo = Path(folder) / 'sample'
    photo.write_bytes(b'test')
    c = sqlite3.connect(db)
    c.executescript("""
        CREATE TABLE item(id TEXT PRIMARY KEY, rev INTEGER, name TEXT, deleted INTEGER);
        CREATE TABLE cleanup(path TEXT PRIMARY KEY);
        INSERT INTO item VALUES('a',1,'coat',0);
    """)
    edit = "UPDATE item SET name=?, rev=rev+1 WHERE id='a' AND rev=? AND deleted=0"
    with c:
        first = c.execute(edit, ('jacket', 1)).rowcount
        second = c.execute(edit, ('blazer', 1)).rowcount
    with c:
        removed = c.execute("UPDATE item SET deleted=1,rev=3 WHERE id='a' AND rev=2").rowcount
        if removed:
            c.execute("INSERT INTO cleanup VALUES(?)", (str(photo),))
    c.close()
    c = sqlite3.connect(db)
    stale = c.execute(edit, ('coat', 2)).rowcount
    jobs = c.execute("SELECT path FROM cleanup").fetchall()
    assert (first, second, removed, stale, len(jobs)) == (1, 0, 1, 0, 1)
    photo.unlink()  # Simulate interruption after unlink but before acknowledgement.
    for (path,) in jobs:
        Path(path).unlink(missing_ok=True)
        c.execute("DELETE FROM cleanup WHERE path=?", (path,))
    c.commit()
    assert c.execute("SELECT count(*) FROM cleanup").fetchone()[0] == 0
    c.close()
```

This tests sequential revision checks and durable cleanup bookkeeping. It does not exercise real devices, simultaneous network requests, shared assets or backup restoration. Retain deletion markers until known clients acknowledge them. Require a fresh snapshot from clients older than the retained change history.

## Privacy and release checks

[Android Auto Backup](https://developer.android.com/identity/data/autobackup) includes many private files and databases by default. Explicitly configure cloud and device-transfer rules before advertising device-only storage. Test those settings after reinstall. Protect local keys with platform key storage. Keep personal photos, tokens and raw image vectors out of logs.

1. **Offline test.** Save an outfit, close the app, restart offline and confirm the same pieces and pins appear. Show missing files honestly.
2. **Recovery test.** Restore an encrypted, versioned export into a clean profile. Verify media checksums and relationships before replacing existing data. Explain that previously exported copies remain under the user's control.
3. **Sync test.** Replay a wear twice, edit the same look on two devices and reconnect a device after a deletion. Expect one wear, a visible conflict and no resurrected item.
4. **Privacy test.** Verify that deleting shared originals, disconnecting an account and changing wardrobes remove access to the correct media. Document backup retention and the limits of deletion on offline devices.

These are proposed acceptance checks. The application has not been migrated.
