# API contract

> **Target contract.** The v1 contract, including the M1 status-code changes and the Looks and runway endpoints, is in [docs/blueprint/ARCHITECTURE.md §5.8](blueprint/ARCHITECTURE.md#58-api-contract). This page describes the running service as of 16 December 2026.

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

## Endpoints

### Health

| Method | Path | Returns |
| --- | --- | --- |
| GET | `/healthz` | `{"status":"ok","db":"ok"}` |
| GET | `/health` | Alias for `/healthz`; hidden from OpenAPI |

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
| GET | `/garments` | query: `category`, `needs_anchors` | `Garment[]` |
| POST | `/garments` | multipart: `file`, `mode`, `category` | `UploadResult`, 201 |
| GET | `/garments/{id}` | — | `Garment` |
| PATCH | `/garments/{id}` | `{category?, anchors?, anchors_verified?}` | `Garment` |
| DELETE | `/garments/{id}` | — | 204 |
| GET | `/garments/{id}/texture` | — | PNG |
| GET | `/garments/{id}/original` | — | PNG, the upload before extraction |
| POST | `/garments/{id}/erase` | `{rects: [{x, y, width, height}]}` | `Garment` |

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

### Runway

| Method | Path | Body | Returns |
| --- | --- | --- | --- |
| POST | `/runway/analyze` | multipart: `file`, `reference` (optional) | analysis object |
| GET | `/runway/{run_id}/video` | — | the uploaded clip |

The analysis response is a dictionary that gains `id` and `video_url`. When the
clip cannot support an assessment, the response reports the reason rather than
guessing; `insufficient_visibility` is the common one. Clients must render that
as a result, not as an error.

## Error codes

| Code | Status | Meaning |
| --- | --- | --- |
| `empty_upload` | 400 | zero-byte file |
| `file_too_large` | 413 | over the 20 MB limit |
| `image_too_small` | 422 | below the minimum dimensions |
| `unreadable_image` | 422 | not a decodable image |
| `unreadable_video` | 422 | not a decodable video |
| `no_video_stream` | 422 | container with no video track |
| `extraction_failed` | 422 | no garment found |
| `erase_emptied_cutout` | 422 | erase rects removed everything |
| `garment_not_found` | 404 | unknown id |
| `run_not_found` | 404 | unknown run id |
| `texture_missing` | 404 | record exists, file does not |
| `original_missing` | 404 | record exists, file does not |
| `analysis_failed` | 422 | analyzer raised |

Clients should show `message` verbatim. It is written for a person.

## CORS

Allowed origins come from `WARDROBE_ALLOWED_ORIGINS`, defaulting to
`http://localhost:5173`. A desktop shell loading bundled files and calling
`127.0.0.1` is cross-origin and needs its own entry. Native Android requests are
not subject to CORS.
