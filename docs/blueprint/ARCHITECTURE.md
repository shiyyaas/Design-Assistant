# Fashyy — Technical Architecture

**Status:** v1 scope updated · **Date:** 27 December 2026
**Companion documents:** [PRODUCT.md](PRODUCT.md) · [DESIGN.md](DESIGN.md) · [API contract](../API-CONTRACT.md) · [Research library](../research/README.md)

This document covers platforms, models, the mirror and runway pipelines, the backend, data, API contracts, performance budgets, privacy, and the GitHub Actions release pipeline. The technical decisions below are mine to make; the table is for your approval, not a menu.

---

# 5. Technical Architecture

## 5.0 Technical decisions

| # | Area | Decision | Evidence / reason |
|---|---|---|---|
| T1 | Platform order | **Android first; Windows desktop adaptation. Both are required release artifacts.** | Mirror has independent hardware gates on Android phones and Windows webcam. Both clients build and publish from the same tag. |
| T2 | Windows runtime | **Tauri 2, Rust, React, TypeScript, Vite, Tailwind CSS, Motion and Three.js** | Owner approved the Tauri frontend. WinUI remains the rollback implementation. |
| T3 | Mirror scope | **Tops and fitted outerwear only.** | The warp cannot supply hidden arms or loose silhouettes. |
| T4 | Mirror pipeline | **CameraX zero-copy → 500 px analysis → Pose Lite + Selfie Multiclass → six anchors → smoothing → TPS 20×28 → GLES 3 → one blend.** No second restoration pass. | `OCCLUSION.md` found the archived second pass painted the old shirt back; 500 px is the measured useful analysis width. |
| T5 | Mirror gate | **Step 7 across available Android test cohorts; Step 7W on Windows.** Enable full/reduced Mirror only by independently measured device capability. | No phone FPS target has been validated; a failed device does not gate others. |
| T6 | Data topology | **Local and Hosted on both clients; separate stores, single user, no sync.** | Accepted: Android native repository; Windows bundled loopback FastAPI; existing hosted service remains. |
| T7 | Auth | **Bearer token on the hosted demo; no accounts.** | Keeps a public demo from being an open wardrobe without building identity. |
| T8 | API contract | **Code is the source of truth.** Decode errors 422; unsupported format 415; missing assets 404; add runway status/delete and garment pagination. | `API-CONTRACT.md` says this, but it has drifted from `validation.py`, `ingest.py`, and `garments.py`. |
| T9 | Deletion | **Transactional tombstone + cleanup queue**, retried. | `STORAGE.md` finding 1 reproduced the orphan-file bug. |
| T10 | Runway retention | **7-day auto-delete + `DELETE /runway/{id}`.** | Current backend keeps clips forever; privacy evidence makes retention a trust requirement. |
| T11 | Runway claims | **Descriptive only; no score; no numeric confidence.** Rename `stride` → `ankle_gap`, `crossing` → `ankle_lateral_gap`. | `features.py` does not measure stride or signed crossing; `analyze.py` confidence is uncalibrated. |
| T12 | Phase detection | Keep the reversal heuristic; label **detected change of direction**; allow a manual mark. | `WALK-14.md` shows a torso shift can trigger it. |
| T13 | Category | **Suggest + confirm; hide confidence.** | The 0.25 softmax has no wardrobe-category meaning. |
| T14 | Anchors | **Mirror requires `anchors_verified = true`.** | Auto-anchors land on sleeve tips. |
| T15 | Generation | **Generative try-on out of v1; approximate 3D garment inspection in v1 target.** | 80 s/image, provider privacy, non-commercial licences. |
| T16 | Looks | **`looks` + `look_items`**, name, garment IDs, pins; no planner. | The casting journey needs a saved set. |
| T17 | Search | **Server pagination + client-side text.** | Small wardrobes; no search service. |
| T18 | Visual baseline | **Solid platform surfaces; glass only on floating controls.** | Legibility and platform fidelity. |
| T19 | Validation | **24 photos, 35 garments, 12 walkers, 2 reviewers, 8–10 usability participants.** | Feasible for one term. |
| T20 | Build/release | **GitHub Actions; one release workflow; signed APK; Windows installer and zip; assets on GitHub Releases.** | Reproducible, examiner-friendly, and atomic: both clients land in one release. |

## 5.1 System context

```text
Android (Kotlin / Compose)        Windows (Tauri 2 / React / Rust)
  Mode-aware repositories           Mode-aware repositories
    ├─ Local: Room/private files       ├─ Local: managed Python/FastAPI
    │  Kotlin + ORT + MediaPipe        │  loopback + per-user SQLite/files
    └─ Hosted: HTTPS client ──┐        └─ Hosted: HTTPS client ──┐
                               └──── Existing FastAPI ◄─────────┘
                                     SQLite/files + ML
  Mirror and 3D device-local          Mirror and 3D device-local
```

**Boundary rule.** Camera frames never cross the API. In Local mode no personal media or derived results leave the device; Hosted sends intentionally submitted garment photos and runway clips to the configured service. See [accepted operating modes](OPERATING-MODES.md).

## 5.2 Platforms and runtimes

| Component | Choice | Version / constraint |
|---|---|---|
| Android language | Kotlin + Jetpack Compose | Kotlin 2.x, Compose BOM current at build |
| Android min SDK | Current build **29** (Android 10); broader support subject to SDK/ABI audit | Historical API 26 proposal is not implemented; verify pinned native SDKs before changing minimum |
| Android target SDK | Current stable at build | Test compatible OS/ABI/page sizes; record actual builds and delegates, including older and recent Android devices |
| Camera | CameraX `Preview` + `ImageAnalysis` | 1.7.0+ for zero-copy; `STRATEGY_KEEP_ONLY_LATEST` |
| Pose / segmentation | MediaPipe Tasks | `pose_landmarker_lite`, `selfie_multiclass_256x256` |
| Render | OpenGL ES 3.0 | External OES texture + RGBA garment + R8UI mask |
| Networking | Retrofit + OkHttp | HTTPS only; bearer token |
| Android persistence | Room + private app files | Local canonical store; separate Hosted cache |
| Windows | Tauri 2 + Rust + WebView2 | Windows 10 x64 with WebView2; i5-4310U is the target |
| Windows camera | WebView2 getUserMedia with fixed overlay; local inference pending | Device gate before enablement |
| Standalone 3D | GLB templates; Android native viewer / Three.js example viewer | Select renderer after benchmarks; no physical simulation |
| Backend | Python 3.13 + FastAPI | Single uvicorn worker |
| Database | SQLite | WAL mode; one writer |
| Media | FFmpeg / ffprobe | Sampling and probe |
| Models | rembg 2.0.93, MediaPipe 1.4.0, ONNX Runtime | Pinned in `backend/requirements.txt` |

**Android hardware reality.** Target broadly compatible Android devices. Vivo Y50 (Snapdragon 665 / Adreno 610) and Vivo Y30 (Helio P35 / PowerVR GE8320) are available test examples, not a fixed floor or primary target. Expand testing across available entry-level, midrange, higher-capability, diverse GPU and supported OS/ABI/page-size cohorts. Use measured runtime/model readiness, memory, throughput, quality and thermal capability for each feature; one device failure does not establish global support. See [Android local challenge protocol](../research/shared/ANDROID-LOCAL-CHALLENGES.md).

**Windows hardware reality.** The i5-4310U is a 2-core/4-thread Haswell CPU with Intel HD Graphics 4400 and 12 GB RAM. Windows 11 is not officially supported on this CPU; assume Windows 10 64-bit. Windows Mirror has a fixed placement preview. Full tracking remains pending and must pass its independent measurement gate. The 3D renderer and preparation pipeline also require separate benchmarks.

## 5.3 Model registry

| Model | Size | Task | Runtime | Used by | Licence note |
|---|---|---|---|---|---|
| `pose_landmarker_lite.task` | 5.6 MB | 33 landmarks | MediaPipe Tasks | Mirror, runway | MediaPipe model terms; attribute |
| `selfie_multiclass_256x256.tflite` | ~16 MB | 6-class person segmentation | MediaPipe Tasks | Mirror | Model card terms; attribute |
| `u2net.onnx` | 168 MB | salient object | rembg / ONNX | Flat-lay extraction | U²-Net licence; attribute |
| `u2net_cloth_seg.onnx` | 169 MB | clothing parsing (upper/lower/full) | rembg / ONNX | Worn extraction | MIT repository; weights separate |
| `mobilenetv2-7.onnx` | 14 MB | ImageNet classification | ONNX Runtime | Category suggestion | Apache-2.0; attribute |

**Rules.**

- Pin versions in code and in the container image.
- Never download a model during a demo; bake it into the image or pre-cache it on the device.
- Record the model hash with every measurement.
- Do not redistribute weights without checking their terms; a BCA demo is research use, not a commercial release.

## 5.4 Mirror pipeline

### 5.4.1 Frame path

```text
CameraX
  ├─ Preview surface ──────────────────────────────► display
  └─ ImageAnalysis (keep-only-latest)
        └─ 500 px upright input
              ├─ Pose Landmarker Lite
              └─ Selfie Multiclass
                    │
              join by capture id
                    │
              six person-space anchors
                    │
              1€ smoothing
                    │
              TPS person → texture
                    │
              mesh 20 × 28
                    │
              GLES 3 draw + one blend
                    │
                 display
```

### 5.4.2 Frame identity

Every captured frame carries:

- `session_id`
- `capture_ts_ns` (sensor or CameraX timestamp)
- `arrival_ts_ns` (monotonic app clock)
- `crop`, `rotation`, `mirror`, `analysis_size`
- `pose_ts_ms`, `mask_ts_ms` (task timestamps)

Join pose and mask by `capture_id`, not by wall clock. A late result from a previous session is discarded. Never let an older result overwrite a newer one.

### 5.4.3 Anchors

- Person anchors: landmarks 11, 12 (shoulders), 23, 24 (hips), and interpolated hem points below the hips.
- Garment anchors: the six stored points, normalised to the texture.
- If any required landmark has visibility <0.5, the frame is incomplete; keep the last good garment state but mark it stale.

### 5.4.4 Warp

- Fit TPS **person → texture** (forward evaluation, no inverse).
- Kernel `U(r) = r² log r²` on squared distance.
- Solve the `n + 3` block matrix with Gauss-Jordan and partial pivoting.
- Sample a 20 × 28 grid; triangulate two triangles per cell.
- Reject non-finite coordinates and reversed visible triangles; fade rather than draw a fold.

### 5.4.5 Compositing

- Draw the camera as the opaque base.
- Draw the garment only where `garment_alpha × torso_support × clothing_label` is non-zero.
- Preserve skin and hair by label. **No second restoration pass.**
- Use one blend: `out = camera × (1 − a) + garment × a`.
- Do not interpolate class IDs; use nearest or integer texel access.
- A sleeve crossing the chest is a known failure; reduce the overlay locally when ordering is uncertain.

### 5.4.6 Queue policy

- One analysis job in flight; one replaceable waiting frame.
- Drop superseded results.
- Target: youngest complete result, not maximum throughput.
- If no result is younger than the age budget, fade the garment and keep the camera live.

### 5.4.7 Degradation

| Level | Analysis | Target | Trigger |
|---|---|---|---|
| Full | 500 px | 30 fps | Default |
| Reduced | 500 px, lower mask rate | 30 fps | p95 age >100 ms |
| Low | 400 px | 24 fps | Thermal moderate |
| Minimum | 320 px | 20 fps | Thermal severe |
| Still | Last good frame + **Paused** badge | — | <15 fps |

Never freeze silently. The camera image keeps moving.

### 5.4.8 Device capability gate

The mirror is enabled per device, not per product. On first open, the app runs a 2-second warm-up: 30 pose + segmentation frames on the same 500 px input, discard the first 5, and take the median of the remaining 25.

| Median frame time | Tier | Behaviour |
|---|---|---|
| <40 ms | Full | 500 px, 30 fps target |
| 40–66 ms | Reduced | 500 px, lower mask rate, 30 fps target |
| 66–100 ms | Low | 400 px, 24 fps target |
| >100 ms | Disabled | No live mirror; "This phone can't run the live mirror"; Wardrobe + Runway remain |

- Cache the result with the device model and app version; re-run after an OS or app update.
- Show the tier once, in plain language: "This phone runs the preview at reduced quality."
- The gate is measurement-based, not an allowlist. A device that improves with a software update can move up.
- The gate never overrides the safety rules: if tracking is lost or the overlay is stale, fade the garment regardless of tier.
- Log the tier, median, model, and delegate in the Step 7 trace.

## 5.5 Runway pipeline

```text
POST /runway/analyze
  │
  ├─ ffprobe: duration, dimensions, fps
  ├─ reject >120 s, no video stream, unreadable
  ├─ ffmpeg: 15 fps, max width 960, rgb24
  ├─ MediaPipe Pose Landmarker Lite (VIDEO mode, one tracker per clip)
  ├─ features (7 channels, NaN where unavailable)
  ├─ phases (strongest lateral reversal)
  ├─ compare:
  │    self: median ± 2σ within the clip
  │    earlier take/DTW: legacy research, deferred from v1 UI
  ├─ events: thresholded runs ≥8 frames
  ├─ drop events inside the turn ±1.0 s
  └─ result: ok / abstained
```

### 5.5.1 Feature definitions

| API name | Definition | Unit | Limitation |
|---|---|---|---|
| `lean` | shoulder midpoint x − hip midpoint x, ÷ torso length | ratio | image-space; camera roll affects it |
| `sway` | shoulder midpoint x − ankle midpoint x, ÷ torso length | ratio | visible sway proxy |
| `ankle_gap` | distance between ankles ÷ shoulder width | ratio | includes depth; **not stride** |
| `ankle_lateral_gap` | absolute x difference between ankles ÷ shoulder width | ratio | unsigned; cannot tell which foot crossed |
| `arm_swing` | left wrist y − right wrist y, ÷ torso length | ratio | occlusion and foreshortening |
| `counter_rotation` | shoulder tilt − pelvis tilt | ratio | needs both shoulders and hips |
| `head_roll` | ear tilt − shoulder tilt | ratio | needs both ears |

**Naming rule.** The API and UI use `ankle_gap` and `ankle_lateral_gap`. The old names `stride` and `crossing` are removed to stop the UI implying a measurement the code does not make.

### 5.5.2 Phases

- Smooth the lean channel with a 9-frame window.
- Find the strongest mean change over a 0.4 s window.
- If |change| < 0.02 or the phase is shorter than 1.0 s, return `whole`.
- Otherwise return `approach`, `turn`, `return`.
- Label the turn **Detected change of direction** in the UI.
- Allow a manual mark; a torso shift can trigger the heuristic.

### 5.5.3 Alignment (deferred comparison research)

- Banded DTW with a 0.25 band.
- Cost is the mean absolute difference over shared, non-NaN channels.
- A completely missing row makes a match impossible there.
- Cost grows with path length; never present raw cost as a grade.
- If no path exists, abstain with `no_alignment`.

### 5.5.4 Events and thresholds

| Metric | Threshold | Basis |
|---|---|---|
| `lean` | 0.07 | 3σ of 1.4° trunk obliquity (Chung 2010) |
| `sway` | 0.10 | 3σ of 1.7 cm head sway over a 47 cm torso (Murray 1964) |
| `ankle_gap` | 0.18 | provisional |
| `ankle_lateral_gap` | 0.15 | provisional |
| `arm_swing` | 0.15 | provisional |
| `counter_rotation` | 0.12 | provisional |
| `head_roll` | 0.10 | provisional |

- Events require ≥8 consecutive frames over threshold.
- The turn filter drops events whose range overlaps `turn ±1.0 s`.
- `confidence` remains in the response for diagnostics only; the client does not render it.
- All thresholds are provisional until annotated clips exist.

### 5.5.5 Abstention

| Reason | When |
|---|---|
| `too_short` | <30 frames |
| `insufficient_visibility` | core valid fraction <0.60 |
| `reference_insufficient_visibility` | earlier take below floor |
| `no_alignment` | DTW finds no path |
| `analysis_failed` | unexpected error |

An abstention is a successful response with `status: "abstained"`, not an HTTP error.

## 5.6 Backend architecture

The following routes serve Hosted and the planned Windows managed local worker. Android Local implements equivalent domain operations natively, not by running this API. See [operating modes](OPERATING-MODES.md).

```text
FastAPI
├── /healthz
├── /fixture
├── /garments
│   ├── POST /            upload + extract
│   ├── GET  /            list + pagination
│   ├── GET  /{id}
│   ├── PATCH/{id}
│   ├── DELETE/{id}
│   ├── GET  /{id}/texture
│   ├── GET  /{id}/original
│   └── POST /{id}/erase
├── /looks
│   ├── GET  /
│   ├── POST /
│   ├── GET  /{id}
│   ├── PATCH/{id}
│   └── DELETE/{id}
└── /runway
    ├── POST /analyze
    ├── GET  /{id}
    ├── GET  /{id}/video
    └── DELETE/{id}
```

- **Single uvicorn worker.** SQLite with one writer; multiple workers contend.
- **CORS** from `WARDROBE_ALLOWED_ORIGINS`; native clients are not subject to CORS.
- **Static fixtures** at `/fixtures` for client renderer development.
- **No browser client.** `/` is not served.
- **Model loading** is lazy per process; the Docker image preloads them.

## 5.7 Data model

### 5.7.1 Tables

**`garments`**

| Column | Type | Notes |
|---|---|---|
| `id` | TEXT PK | UUID hex |
| `category` | TEXT | enum: `tops`, `bottoms`, `outerwear`, `dresses`, `shoes`, `other`, `uncategorized` |
| `texture_path` | TEXT | API path |
| `original_path` | TEXT | API path |
| `anchors` | TEXT | JSON, six points |
| `anchors_verified` | INTEGER | 0/1 |
| `colour` | TEXT NULL | manual tag in v1 |
| `mirror_ready` | INTEGER | derived: category + verified anchors |
| `created_at` | TEXT | ISO-8601 |
| `updated_at` | TEXT | ISO-8601 |

**`looks`**

| Column | Type | Notes |
|---|---|---|
| `id` | TEXT PK | UUID hex |
| `name` | TEXT | user-provided |
| `brief` | TEXT NULL | optional |
| `created_at` | TEXT | |
| `updated_at` | TEXT | |

**`look_items`**

| Column | Type | Notes |
|---|---|---|
| `look_id` | TEXT | FK → looks |
| `garment_id` | TEXT | FK → garments |
| `slot` | TEXT | top/bottom/shoes/outerwear |
| `pinned` | INTEGER | 0/1 |
| `position` | TEXT NULL | JSON x/y/scale |
| PK | (`look_id`, `garment_id`) | |

**`runway_runs`**

| Column | Type | Notes |
|---|---|---|
| `id` | TEXT PK | UUID hex |
| `status` | TEXT | `ok`/`abstained`/`failed` |
| `mode` | TEXT | `self`/`reference` |
| `query_path` | TEXT | private file |
| `reference_path` | TEXT NULL | private file |
| `result_json` | TEXT | full response |
| `created_at` | TEXT | |
| `expires_at` | TEXT | created + 7 days |
| `deleted_at` | TEXT NULL | tombstone |

**`cleanup_jobs`**

| Column | Type | Notes |
|---|---|---|
| `id` | INTEGER PK | autoincrement |
| `path` | TEXT | file to remove |
| `kind` | TEXT | garment/run |
| `attempts` | INTEGER | |
| `last_error` | TEXT NULL | |
| `created_at` | TEXT | |

### 5.7.2 Rules

- Foreign keys on, verified per connection.
- Every lookup is scoped to the single owner in v1; add `owner_id` before multi-user.
- Deleting a garment tombstones the row, enqueues file cleanup, and leaves the look item as a missing piece.
- Deleting a run tombstones the row and enqueues the clip cleanup.
- `expires_at` drives a scheduled cleanup; a missing file is success.
- Never copy a live SQLite file between devices.

## 5.8 API contract

The contract below is the **target** state after T8. The current service differs in the status codes noted in §5.8.4; the code changes before the client is built.

### 5.8.1 Conventions

- JSON in/out except uploads and media.
- Errors: `{"error": {"code": "...", "message": "..."}}`.
- IDs opaque.
- Runway times in seconds.
- Bearer token: `Authorization: Bearer <token>` on every route except `/healthz`.

### 5.8.2 Endpoints

| Method | Path | Request | Response | Statuses |
|---|---|---|---|---|
| GET | `/healthz` | — | `{"status":"ok","db":"ok"}` | 200 |
| GET | `/fixture` | — | `Garment` | 200 |
| GET | `/fixtures/garment.png` | — | PNG | 200 |
| GET | `/garments` | `category?`, `needs_anchors?`, `limit?`, `offset?` | `Garment[]` | 200 |
| POST | `/garments` | multipart `file`, `mode`, `category?` | `UploadResult` | 201, 400, 413, 415, 422, 503 |
| GET | `/garments/{id}` | — | `Garment` | 200, 404 |
| PATCH | `/garments/{id}` | `{category?, anchors?, anchors_verified?}` | `Garment` | 200, 404, 422 |
| DELETE | `/garments/{id}` | — | — | 204, 404 |
| GET | `/garments/{id}/texture` | — | PNG | 200, 404 |
| GET | `/garments/{id}/original` | — | PNG | 200, 404 |
| POST | `/garments/{id}/erase` | `{rects:[{x,y,width,height}]}` | `Garment` | 200, 404, 422 |
| GET | `/looks` | — | `Look[]` | 200 |
| POST | `/looks` | `{name, brief?, items:[{garment_id, slot, pinned?}]}` | `Look` | 201, 404, 422 |
| GET | `/looks/{id}` | — | `Look` | 200, 404 |
| PATCH | `/looks/{id}` | `{name?, items?}` | `Look` | 200, 404, 422 |
| DELETE | `/looks/{id}` | — | — | 204, 404 |
| POST | `/runway/analyze` | multipart `file`, `reference?` | `RunwayResult` | 200, 413, 415, 422, 503 |
| GET | `/runway/{id}` | — | `RunwayResult` | 200, 404 |
| GET | `/runway/{id}/video` | — | MP4 | 200, 404 |
| DELETE | `/runway/{id}` | — | — | 204, 404 |

### 5.8.3 Payloads

**Garment**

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

**UploadResult**

```json
{
  "garment": { "...": "Garment" },
  "flags": ["touches_edge"],
  "removed_skin_fraction": 0.04,
  "suggested_category": "tops",
  "suggested_confidence": 0.72
}
```

`flags` are diagnostic strings: `mask_covers_frame`, `subject_too_small`, `skin_removed`. `suggested_confidence` is for diagnostics; the client does not render it.

**RunwayResult**

```json
{
  "id": "run_id",
  "status": "ok",
  "mode": "self",
  "duration": 18.4,
  "frames": 276,
  "valid_fraction": 0.996,
  "phases": [
    {"name": "approach", "start": 0.0, "end": 16.7},
    {"name": "turn", "start": 16.7, "end": 17.1},
    {"name": "return", "start": 17.1, "end": 18.3}
  ],
  "summary": {
    "lean": {"mean": 0.02, "spread": 0.01},
    "ankle_gap": {"mean": 0.25, "spread": 0.04, "tightest": 0.03}
  },
  "events": [
    {
      "metric": "arm_swing",
      "start": 6.4,
      "end": 7.1,
      "direction": "above",
      "magnitude": 0.18
    }
  ],
  "video_url": "/runway/run_id/video"
}
```

### 5.8.4 Error codes (target)

| Code | Status | Meaning |
|---|---|---|
| `empty_upload` | 400 | zero-byte file |
| `file_too_large` | 413 | over the limit |
| `image_too_large` | 413 | decoded pixels over the limit |
| `unsupported_format` | 415 | not JPEG/PNG/WebP |
| `unreadable_image` | 422 | not decodable |
| `image_too_small` | 422 | below minimum dimensions |
| `extraction_failed` | 422 | no garment found |
| `erase_emptied_cutout` | 422 | erase removed everything |
| `garment_not_found` | 404 | unknown id |
| `texture_missing` | 404 | record exists, file does not |
| `original_missing` | 404 | record exists, file does not |
| `look_not_found` | 404 | unknown look |
| `run_not_found` | 404 | unknown run |
| `unreadable_video` | 422 | not decodable |
| `no_video_stream` | 422 | container without video |
| `duration_out_of_range` | 422 | <0 or >120 s |
| `analysis_failed` | 422 | analyzer raised |
| `pose_model_missing` | 503 | model unavailable |
| `unauthorized` | 401 | missing/invalid token |

**Migration from the current code.** `unreadable_image`, `unreadable_video`, and `no_video_stream` move from 415 to 422; `texture_missing` and `original_missing` move from 410 to 404. The client is written against the target, and the code changes in Step 4.

### 5.8.5 New UI-driven requirements (not running endpoints)

Before implementation, reconcile these requirements against the running [API contract](../API-CONTRACT.md). Extend only as needed: garment name/photo replacement preserving ID and invalidating anchors/3D; job cancellation and cleanup for garment/3D/runway (no late-result resurrection); runway library/status and settings bulk deletion; missing-look repair with transactional replacement/removal; 3D asset provenance, source revision, template ID, format/version and lifecycle if persistence is necessary. Confirm exact schemas/error codes, write tests and update the running contract only after implementation. Existing comparison capability does not require a v1 UI.

### 5.8.6 3D and Windows webcam integration boundaries

Use the [3D research plan](../research/wardrobe/GARMENT-3D-PLAN.md) and [step plan](PLAN.md). Baseline: original/licensed UV-authored templates, photo alignment, compact GLB and local rendering; label approximation and unknown surfaces. Separate preparation from rendering performance. Keep the source photo available, invalidate derived assets when the photo changes and clean up local/server assets on deletion. No fit simulation or deep reconstruction promise.

Windows webcam capture, pose/segmentation, TPS warping and rendering must stay local; evaluate native interop and WebView2 candidates on the target hardware. Request permission only on entry, select the webcam, calibrate and stop/release it when leaving. Do not transmit frames. Unsupported/slow devices get clear fallback states, not frozen overlays.

## 5.9 Storage, caching, offline

### Server

```text
/data
├── wardrobe.sqlite3
├── originals/<garment_id>.png
├── textures/<garment_id>.png
├── runway/<run_id>/query
├── runway/<run_id>/reference
└── cleanup/            # queued deletions
```

- Originals and textures are private; served only through the API.
- Runway files are private; the video endpoint streams the query clip.
- A scheduled job removes `expires_at` runs and retries cleanup jobs.

### Device

| Asset | Where | Eviction |
|---|---|---|
| Garment texture | Room + app files | Least-recently-used above 200 MB |
| Anchors | Room | With the garment |
| Pose / segmentation models | App files | Never during a session |
| Last grid page | Room | On refresh |
| Last runway result | Room | On delete/expiry |

- The mirror starts offline if the selected garment and models are cached.
- The table above describes cache behavior for Hosted. Local canonical files are not disposable caches: persist until explicit deletion or retention expiry. Use Room/private files on Android and per-user SQLite/files for the future Windows worker. Tauri manual Local uses IndexedDB within the application WebView2 profile. Rust owns authenticated network access. The separate review and development identities have isolated storage and credential scopes.
- Local inference runs offline when needed model packs are installed and the feature has passed validation; Hosted imports/analysis require connection.
- No sync in v1; datasets are isolated by mode and endpoint as well as by device.

## 5.10 Performance and memory budgets

### Arithmetic

| Item | Size | At 30 fps |
|---|---|---|
| 1280 × 720 RGBA8 | 3.52 MiB | 105.47 MiB/s per copy |
| 500 × 334 RGB | 0.48 MiB | 14.3 MiB/s per copy |
| 500 × 334 byte mask | 167 KiB | 5.0 MiB/s |
| 6 × float32 confidence maps at 500 × 334 | 4.0 MiB | 120 MiB/s if read every frame |

### Budgets

| Budget | Target | Notes |
|---|---|---|
| Android mirror — full profile | ≥24 fps; p95 age ≤100 ms; no hold >150 ms | Any validated device; Step 7 gate |
| Android mirror — reduced profile | ≥15 fps on the ladder; p95 age ≤150 ms | Any validated device; if missed, disable Mirror on that device |
| Android memory | <250 MB above baseline | Models + textures + buffers |
| Android thermal | No recurring stall in 10 min | Step down before throttling |
| Windows | Cold start/API latency; webcam and 3D frame time, latency, memory and recovery measured independently; no FPS promise | i5-4310U / HD 4400 |
| Backend extraction | <2 s warm on the demo host | 512 × 768 fixture measured 1.19 s via HTTP |
| Backend runway | <15 s for a 20 s clip | 15 fps sampling |
| API p95 | <300 ms excluding model work | Single user |

**Rule.** A budget is a target until measured on the named device. The docs must say which.

## 5.11 Security and privacy

- **Transport.** External Hosted URLs require HTTPS. Android Local has no HTTP service. Windows Local confines any cleartext exception to its authenticated, verified managed loopback worker; development loopback is separate. No public binding.
- **Auth.** Bearer token from `FASHYY_API_TOKEN`. Stored in Android EncryptedSharedPreferences and Windows Credential Manager under the application identifier and normalized server URL. Rotated per demo.
- **No camera upload.** The mirror never calls the API. Verify with a network trace in Step 8.
- **Data minimisation.** Garment photos and runway clips only. No face templates, no contact data.
- **Retention.** Runway clips delete after 7 days; users can delete immediately. Garments persist until deleted.
- **Deletion.** Tombstone + cleanup queue; a second delete returns 404; files are retried.
- **Logs.** No image bytes, no tokens, no full URLs with credentials. Log request ids, status, and timings.
- **Consent.** The app explains upload before the first garment and the first runway clip. Research recordings need separate consent.
- **Model licences.** Attribute in Settings; do not redistribute weights without review.

## 5.12 Build, CI/CD, release

### Workflows

| Workflow | Trigger | Runner | Output |
|---|---|---|---|
| `backend-ci.yml` | PR, push to main | `ubuntu-latest` | `pytest` |
| `release.yml` | tag `v*`; manual test run | `ubuntu-latest` + `windows-latest` | signed APK, Windows installer and zip, `SHA256SUMS.txt` |
| `backend-image.yml` | tag `v*` | `ubuntu-latest` | Docker image (optional) |

### Release assets

- `Fashyy-<version>.apk`
- `Fashyy-Setup-x64.exe`
- `Fashyy-Windows-x64.zip`
- `SHA256SUMS.txt`

The separate `tauri-windows.yml` workflow publishes review artifacts with demo tools. Legacy `windows-ci.yml` covers WinUI maintenance. Both clients are mandatory. Build jobs upload workflow artifacts; one publish
job creates the GitHub Release after both builds pass.

### Android signing

- Keystore stored as base64 in `ANDROID_KEYSTORE_BASE64`.
- Passwords in `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`.
- The workflow decodes to a temporary file, builds `assembleRelease`, and deletes the file.
- No keystore in the repository; no unsigned release APK.

### Windows packaging

- Build the Windows x64 Rust application with the locked dependencies in `apps/desktop-tauri`. The tag version feeds the frontend and Tauri bundle. The production identity is `com.fashyy.windows`.
- The NSIS installer uses per-user installation with WebView2 bootstrapper support. The ZIP contains the same `Fashyy.exe` with embedded frontend assets. Portable users need WebView2 installed.
- Verify startup, installed payload hash, shortcuts, uninstall and preservation of data on a disposable Windows runner. Physical upgrade, camera, DPI and GPU validation remain separate.
- Step 6A adds a managed bundled Python/FastAPI worker, FFmpeg and model readiness after validation.

### Permissions and hygiene

- `permissions: contents: write` only on the publish job; build jobs use read
  access.
- Pin actions to a major version or SHA.
- Upload workflow artifacts, then attach both clients to one GitHub Release.
- Fail the release if tests fail, either client is missing, or the APK is
  unsigned.

## 5.13 Observability

- **Mirror.** Local trace CSV: `frame_id`, `capture_ts`, `pose_ts`, `mask_ts`, `draw_ts`, `present_ts`, `dropped`, `level`. No images.
- **Runway.** Server log: run id, duration, frames, valid fraction, status, elapsed. No clip bytes.
- **Backend.** Structured JSON logs with request id, route, status, elapsed.
- **No telemetry in v1.** Export is manual for the validation study.

## 5.14 Risks and mitigations

| Risk | Mitigation |
|---|---|
| Device cannot sustain reduced mirror | Disable Mirror for that profile; retain other validated features |
| Device misses full Mirror profile | Try validated reduced profile; independent capability decision, not a global release blocker |
| MediaPipe segmentation is the bottleneck | Separate mask rate; reduce analysis size; fade when stale |
| Windows runtime parity | Tauri 2 shell; local webcam preview, independent gate; disable unsupported feature |
| Delete orphans files | Tombstone + cleanup queue |
| Runway events disagree with reviewers | Descriptive output; **Unseen**; validation study |
| SQLite contention | Single worker; WAL; short transactions |
| Token leakage | Encrypted storage; rotate; no logs |
| Model licence constraints | Attribute; research use; review before distribution |

## 5.15 Architecture decision records

| ADR | Decision | Status |
|---|---|---|
| ADR-001 | Depth-based occlusion is rejected for the front camera | Accepted |
| ADR-002 | The mirror is a warp, not a generative synthesis | Accepted |
| ADR-003 | The mirror view is a native surface, not a framework canvas | Accepted |
| ADR-004 | One-blend compositor; no second restoration pass | Accepted |
| ADR-005 | No score or numeric confidence in the runway UI | Accepted |
| ADR-006 | The API contract is generated from the code | Accepted |
| ADR-007 | Android reference client; Windows desktop adaptation; both are release artifacts | Accepted |
| ADR-008 | Windows local Mirror and cross-platform 3D are v1 targets, independently benchmarked | Scope accepted; runtime/renderer selection pending |
| ADR-009 | Standalone runway analysis; comparison deferred | Accepted |
| ADR-008 | Hosted single-user service; no sync in v1 | No-sync retained; hosted-only superseded by ADR-011 |
| ADR-009 | One GitHub Actions release workflow publishes both clients | Accepted |
| ADR-010 | Minimal Looks, not a planner | Accepted |
| ADR-011 | [Dual operating modes](OPERATING-MODES.md): Android native Local, Windows bundled managed Python/FastAPI Local, existing shared Hosted contract | Accepted; implementation and validation pending; supersedes hosted-only data topology |
| ADR-012 | [Windows Tauri promotion](../../apps/desktop-tauri/README.md) | Accepted. Separate production, preview and development identities. Legacy WinUI stays available. |

---

# Appendix A — Current service vs target

| Area | Current | Target |
|---|---|---|
| Garments | CRUD + texture/original/erase | + pagination, colour, mirror_ready |
| Categories | tops/bottoms/outerwear/dresses/other/uncategorized | + shoes |
| Looks | None | `looks` + `look_items` |
| Runway | analyze + video | + status, delete, retention |
| Delete | Row first, then files | Tombstone + cleanup queue |
| Auth | None | Bearer token |
| Status codes | 415/410 in places | 422/404 per §5.8.4 |
| Search | Category + anchors | + pagination; client text |
| Retention | Forever | 7 days |

# Appendix B — Build commands

```bash
# Backend
cd backend
pip install -r requirements-dev.txt
uvicorn app.main:app --reload --port 8000
pytest -q

# Container
docker compose up --build

# Android (after the project exists)
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease

# Windows
# GitHub Actions only. Dispatch release.yml on main with publish=false.
```

# Appendix C — Glossary

- **Step 7** — Android mirror feasibility gate (legacy label M0).
- **TPS** — thin-plate spline.
- **R8UI** — an 8-bit unsigned integer texture used for class labels.
- **Keep-only-latest** — CameraX backpressure strategy that drops queued frames.
- **Tombstone** — a deleted record kept long enough to drive file cleanup.
- **Bearer token** — the single-user API credential in v1.
