# Plan

This is the working plan. It sequences the build, names the gates, and records what is deliberately left out. It carries no dates: the project runs to gates, and a gate is passed when its exit criteria are measured, not when a week ends.

## Definition of done

A demo that runs on one laptop and one phone, plus the numbers to defend it:

1. A wardrobe that accepts flat-lay and worn garment photographs, extracts the garment, places six anchors, and stores it.
2. A live preview that replaces the garment the user is wearing, continuously, with no network round trip.
3. A runway analyzer that compares an uploaded clip against a permitted reference and returns timestamped feedback.
4. Measured results for cutout quality, preview latency and stability, and analyzer agreement, including where each fails.

## Constraints

- No paid services. Every model runs locally or in the browser.
- One named laptop and one named phone are the supported targets. Other devices are best effort and must not be claimed.
- Two workstreams: the compositor is yours, the wardrobe and analyzer are mine. The seam between them is the garment contract in `backend/app/models.py`.
- Model weights and media stay out of Git.

## Workstreams

| | Owner | Scope |
| --- | --- | --- |
| **A. Wardrobe** | me | Upload, validation, both extraction paths, anchor placement, category suggestion, storage, deletion, API |
| **B. Compositor** | you | Camera session, per-frame inference, erasure, warp, occlusion restore, smoothing, failure handling |
| **C. Runway analyzer** | me | Ingest, landmarks, features, DTW alignment, timestamped feedback |
| **D. Evaluation and report** | both | Annotation, measurements, failure catalogue, write-up |

A and B start in parallel. B does not wait for A: build against the fixture described below.

## The seam

The compositor consumes one record per garment:

```json
{
  "id": "uuid",
  "category": "tops",
  "texture_path": "/assets/{id}.png",
  "anchors": {
    "shoulder_left":  [0.31, 0.18],
    "shoulder_right": [0.69, 0.18],
    "waist_left":     [0.34, 0.55],
    "waist_right":    [0.66, 0.55],
    "hem_left":       [0.33, 0.92],
    "hem_right":      [0.67, 0.92]
  },
  "anchors_verified": true
}
```

Rules: the texture is RGBA cropped to the garment's alpha bounds, so its edges are the garment's edges. Anchors are normalised to those bounds. Untrusted anchors carry `anchors_verified: false`. Any change to this shape is agreed before either side builds against it.

## Milestones

Each milestone has an exit criterion that is measured, not asserted.

### M0 — Scaffold and fixture

Both workstreams start here.

- Repo scaffold, pinned dependencies, `.gitignore`, private storage directories.
- A fixture garment: one PNG matching the contract, plus a JSON record with plausible anchors.
- Exit: the compositor draws a rectangle anchored to the shoulders in a live camera feed at 15 fps or better. The wardrobe returns the fixture record from an endpoint.

### M1 — Wardrobe vertical slice

- Upload with format, size and pixel-count validation; orientation normalised; metadata stripped.
- Flat-lay extraction via Rembg, worn-photo extraction via `u2net_cloth_seg`, both cropped to alpha bounds with a suspicious-mask flag.
- Anchor placement UI with silhouette-based suggestion and manual correction.
- Category suggestion with an abstain path.
- SQLite storage, list, filter, correction, deletion of original and derived assets.
- Exit: ten real garments processed end to end. Cutout acceptance, category accuracy and abstention recorded. Anchors placeable on a phone screen without zooming.

### M2 — Warp on a still image

- Load a real texture and its six anchors.
- Thin-plate-spline warp rendered as a triangle mesh.
- Composite onto a still photograph before touching the camera.
- Exit: three garments warped onto a still photo, side by side with the source, and the seams visible enough to judge.

### M3 — Live replacement

- Camera session with permission handling and track teardown.
- Per-frame pose and segmentation in a worker.
- Erase the clothing class, warp, restore body-skin and hair, feather.
- Adaptive smoothing on landmarks.
- Exit: recorded clips on the named laptop and phone, front, side and turning. Latency, update rate, stall duration and jitter measured and written down. A failure catalogue listing the conditions that break it.

### M4 — Runway analyzer

- Ingest with a verified time map; constant frame rate first.
- View-specific features, masked and normalised.
- Masked DTW with a band, validated against tslearn on complete sequences.
- Timestamped feedback UI that seeks the source video.
- Exit: agreement with two annotators on five to eight clips, precision and recall within a declared tolerance, and correct abstention on deliberately degraded clips.

### M5 — Evaluation and report

- Blind plausibility ratings from independent reviewers on a fixed clip set.
- Results tables, including every failure.
- Report, and a demo that runs twice without a live fix, plus a recorded fallback.

## Provisional targets

Targets are placeholders until measured. Record the measured value beside each one, and report misses rather than adjusting the target afterwards.

| Measure | Target |
| --- | --- |
| Cutout mask IoU, contrasting background | 0.85 or better |
| Cutout accepted without retake | 80% or better |
| Category accuracy / abstention rate | 75% or better / 25% or lower |
| Anchor correction, median drag | 5% of garment width or less |
| Preview update rate | 15 fps laptop, 10 fps phone |
| Stall during continuous motion | none longer than 100 ms |
| Anchor jitter, 10 s static subject | 2 px standard deviation or less |
| Plausibility, fitted tops, three raters | median 3 of 5 or better |
| Analyzer event precision and recall | 0.7 or better within ±0.5 s |
| Abstention on degraded clips | 90% or better |

The stall target is the one worth defending. A hosted generative service cannot meet it, because every frame crosses the network. It is the clearest honest advantage of the on-device design.

## Risks

| Risk | Likelihood | Response |
| --- | --- | --- |
| Compositing looks wrong whenever the garment's silhouette differs from what is worn | high | Restrict support to fitted upper garments; publish the failure catalogue; consider a translucent ghost render instead of an opaque paste |
| Browser inference is too slow on the phone | medium | 256 px inputs, worker, GPU delegate, CPU fallback; if it still fails, drop the phone from the claim rather than shipping a stall |
| The clothing class erases trousers as well as the shirt | medium | Restrict erasure to the torso box bounded by shoulder and hip landmarks; use dresses when whole-body erasure is wanted |
| No permission-cleared professional reference clip for the analyzer | medium | Start acquisition now; fall back to a consented recording made for the project, and say so |
| Scope exceeds the time available | medium | The analyzer is the first thing cut, to design-only; the wardrobe and compositor are the demo |

## Out of scope

Generative try-on and any per-image cost. Several people in frame. Side and rear views as supported cases. Three-dimensional reconstruction, size recommendation and fit estimation. Multi-user accounts and authentication beyond owner-scoped asset access. Training any model.

## Critical path

M0 → M1 → M2 → M3 is the demo. M4 runs beside it and is the first thing sacrificed. M5 cannot start until M3 and M4 have numbers, because the report is built from measurements, not intentions.
