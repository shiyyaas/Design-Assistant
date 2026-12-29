# API contract

> The target contract is in [docs/blueprint/ARCHITECTURE.md §5.8](blueprint/ARCHITECTURE.md#58-api-contract). This page describes the running service as of 17 December 2026.

New Stitch target features (3D, replacement, cancellation, library and bulk actions) may require API work; see [target requirements](blueprint/ARCHITECTURE.md#585-new-ui-driven-requirements-not-running-endpoints). This document does not claim those endpoints exist.

Both native clients talk to this service. The contract is generated from the
running code in `backend/app/`, not from intention; where a client needs
something the service does not return, the service changes first.

Base URL is whatever hosts it. The Windows client uses the hosted service.

## Conventions

- JSON in, JSON out, except uploads and image or video responses.
- Errors are always `{"error": {"code": "...", "message": "..."}}`.
- IDs are opaque hex strings. Clients must not parse them.
- Times are not returned; timestamps inside runway feedback are seconds into
  the clip.
- When `FASHYY_API_TOKEN` is set, every endpoint except `/healthz` and `/health`
  requires `Authorization: Bearer <token>`.

## Garment

```json
{
  "id": "34302ef44ab844e7aa25aad0a8e29ced",
  "category": "tops",
  "texture_path": "/garments/34302ef44ab844e7aa25aad0a8e29ced/texture",
  "anchors": {
    "shoulder_left":  {"x": 0.31, "y": 0.18},
    "shoulder_right": {"x": 0.69, "y": 0.18},
    "waist_left":     {"x": 0.34, "y": 0.55},
    "waist_right":    {"x": 0.66, "y": 0.55},
    "hem_left":       {"x": 0.30, "y": 0.92},
    "hem_right":      {"x": 0.70, "y": 0.92}
  },
  "anchors_verified": false
}
```

`category` is one of `tops`, `bottoms`, `outerwear`, `dresses`, `other`,
`uncategorized`.

Anchor coordinates are normalised to the **texture's own pixel bounds**, origin
top left. They are the six control points for the thin-plate spline, so a client
that resizes the texture must map them proportionally, not re-detect them.

## Look

```json
{
  "id": "9b0f5f6a4d3c4d7c8f7e6a5b4c3d2e1f",
  "name": "Date night",
  "brief": "Warm but sharp",
  "items": [
    {
      "garment_id": "34302ef44ab844e7aa25aad0a8e29ced",
      "slot": "top",
      "pinned": true,
      "position": {"x": 0.5, "y": 0.2, "scale": 1.0}
    }
  ]
}
```

`slot` is one of `top`, `bottom`, `shoes`, `outerwear`. `position` is optional
and is a client-owned object; the service stores it without interpreting it.
A look can contain an empty `items` list. A garment can appear only once in a
look. If a garment is deleted later, the look item remains as a missing piece.

## Endpoints

### Health

| Method | Path | Returns |
| --- | --- | --- |
| GET | `/healthz` | `{"status":"ok","db":"ok"}` |
| GET | `/health` | Alias for `/healthz`; hidden from OpenAPI |

### Models

Processing models are files, not rows: the worker downloads them once and the
client reports what is installed.

| Method | Path | Body | Returns |
| --- | --- | --- | --- |
| GET | `/models` | none | `{"ready": bool, "install": {"state": "idle\|running\|ready\|failed", "key": string?, "error": string?}, "models": [{"key","path","ready","bytes","minimum"}], "tools": {"ffmpeg": bool, "ffprobe": bool}}` |
| POST | `/models/install` | none | `202` with `{"started": bool, ...same body as GET}` |

`models[].key` is one of `cutout`, `cutout_worn`, `category`, `labels`,
`pose`. `install` reports the download that `POST /models/install` starts; a
second request while it runs returns `started: false`.

### Fixture

A known-good garment, so a client's renderer can be built before the wardrobe
works.

| Method | Path | Returns |
| --- | --- | --- |
| GET | `/fixture` | `Garment` with id `fixture` |
| GET | `/fixtures/garment.png` | image |

### Wardrobe

| Method | Path | Body | Returns |
| --- | --- | --- | --- |
| GET | `/garments` | query: `category`, `needs_anchors`, `limit`, `offset` | `Garment[]` |
| POST | `/garments` | multipart: `file`, `mode`, `category` | `UploadResult`, 201 |
| GET | `/garments/{id}` | — | `Garment` |
| PATCH | `/garments/{id}` | `{category?, anchors?, anchors_verified?}` | `Garment` |
| DELETE | `/garments/{id}` | — | 204 |
| GET | `/garments/{id}/texture` | — | PNG |
| GET | `/garments/{id}/original` | — | PNG, the upload before extraction |
| POST | `/garments/{id}/erase` | `{rects: [{x, y, width, height}]}` | `Garment` |

`limit` defaults to 50 and is capped at 200. `offset` defaults to 0. Results are
ordered by creation time, newest first, then by id so a page is stable when
records share a timestamp.

`mode` is one of `flat`, `worn_upper`, `worn_lower`, `worn_full`. It selects the
extraction model, so it is not optional in practice even though it defaults to
`flat`.

`erase` takes rectangles in normalised texture coordinates and removes whatever
lies inside them. It exists because the cutout is sometimes wrong in a way only
a person can see.

`UploadResult`:

```json
{
  "garment": { "...": "Garment" },
  "flags": ["touches_edge"],
  "removed_skin_fraction": 0.04,
  "suggested_category": "tops",
  "suggested_confidence": 0.72
}
```

`flags` are diagnostic strings, not errors. `suggested_category` is a
suggestion only; the stored `category` is what the client confirmed.

Deleting a garment tombstones the record and queues its texture and original for
file cleanup. The garment immediately stops appearing in the wardrobe, but the
cleanup queue is retried if a file cannot be removed.

### Looks

| Method | Path | Body | Returns |
| --- | --- | --- | --- |
| GET | `/looks` | query: `limit`, `offset` | `Look[]` |
| POST | `/looks` | `{name, brief?, items}` | `Look`, 201 |
| GET | `/looks/{id}` | — | `Look` |
| PATCH | `/looks/{id}` | `{name?, brief?, items?}` | `Look` |
| DELETE | `/looks/{id}` | — | 204 |

`items` on `POST` and `PATCH` replaces the complete item list. Omit `items` on
`PATCH` to leave it unchanged. Every `garment_id` must refer to a live garment
when the look is written.

### Runway

| Method | Path | Body | Returns |
| --- | --- | --- | --- |
| POST | `/runway/analyze` | multipart: `file`, `reference` (optional) | analysis object |
| GET | `/runway/{id}` | — | stored analysis object |
| GET | `/runway/{id}/video` | — | the uploaded clip |
| DELETE | `/runway/{id}` | — | 204 |

The analysis response is a dictionary that gains `id` and `video_url`. When the
clip cannot support an assessment, the response reports the reason rather than
guessing; `insufficient_visibility` is the common one. Clients must render that
as a result, not as an error.

Runs are retained for seven days. After that, `GET`, `GET /video`, and `DELETE`
return `run_not_found`, and the clip files are queued for cleanup. Deleting a run
tombstones it immediately.

## Error codes

| Code | Status | Meaning |
| --- | --- | --- |
| `empty_upload` | 400 | zero-byte file |
| `file_too_large` | 413 | over the upload limit |
| `image_too_large` | 413 | decoded pixels over the limit |
| `unsupported_format` | 415 | not JPEG/PNG/WebP |
| `unreadable_image` | 422 | not a decodable image |
| `image_too_small` | 422 | below the minimum dimensions |
| `unreadable_video` | 422 | not a decodable video |
| `no_video_stream` | 422 | container with no video track |
| `extraction_failed` | 422 | no garment found |
| `erase_emptied_cutout` | 422 | erase rects removed everything |
| `validation_error` | 422 | request body or query is invalid |
| `look_invalid` | 422 | duplicate garment or invalid look contents |
| `analysis_failed` | 422 | analyzer raised |
| `garment_not_found` | 404 | unknown id |
| `look_not_found` | 404 | unknown look id |
| `run_not_found` | 404 | unknown or expired run id |
| `texture_missing` | 404 | record exists, file does not |
| `original_missing` | 404 | record exists, file does not |
| `unauthorized` | 401 | missing or invalid token |

Clients should show `message` verbatim. It is written for a person.

## CORS

Allowed origins come from `WARDROBE_ALLOWED_ORIGINS`, defaulting to
`http://localhost:5173`. A desktop shell loading bundled files and calling
`127.0.0.1` is cross-origin and needs its own entry. Native Android requests are
not subject to CORS.
