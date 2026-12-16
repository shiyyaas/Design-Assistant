# Plan

Three features: the **Wardrobe**, the **Mirror**, and the **Runway Analyzer**. Work happens in three phases.

| Phase | Content | Why in this order |
| --- | --- | --- |
| **1** | Wardrobe and Runway Analyzer, built and measured | Both are well understood. When they are done the project is complete and demonstrable, whatever happens later. The wardrobe also produces the textures and anchors the Mirror consumes. |
| **2** | Mirror | The hardest feature and the one most likely to disappoint. It gets its own time, after the project can already stand on its own. |
| **3** | Review, evaluation and report | Everything is exercised together, defects are found and fixed, and the write-up is built from measurements taken in phases 1 and 2 rather than from intentions. |

All three phases build in one codebase. Phase 1 and phase 2 add features to the same application, one after the other; there is no separate Mirror project to merge at the end, and no integration step between them. One person builds all of this, and every unit below names what it produces and how it is verified, so nothing is "done" because it was written.

## Status

State as of the last commit. "Built" means the code path exists and its own
tests pass. "Verified" means the unit's stated verification step was actually
run. Where those differ, the gap is named rather than hidden.

| Unit | State | Gap |
| --- | --- | --- |
| W1 | Verified | — |
| W2 | Verified | — |
| W3 | Built | EXIF rotation handled; no rotated test fixture |
| W4 | Built | Verified on the fixture only; ten real garments outstanding |
| W5 | Built | Skin exclusion and erase brush exist; the forearm frame was not available to re-test |
| W6 | Built | Editor verified in a browser; correction distance not logged |
| W7 | Verified, different method | Uses an ImageNet classifier with an abstain floor, not a frozen embedding. On 8 held-out synthetic items: answered 3, all correct, abstained 5. Too small a set for an accuracy claim |
| W8 | Verified | — |
| W9 | Verified | Upload, correct and delete all confirmed in a browser |
| W10 | Built | Harness produces the table; mask IoU and annotation need hand labels |
| R1 | Built | Constant-rate by construction; not compared against playback |
| R2 | Verified | 33 landmarks per frame with confidence; full visibility on a real full-body stock clip |
| R3 | Partial | Torso normalisation and invalid masking done; pelvis-centred coordinates and gap interpolation are not |
| R4 | Built | Seven features, each declaring availability. Centre-line crossing added and shoulder tilt replaced by shoulder-against-pelvis after the research pass; thresholds for lean and sway now scaled from published gait norms |
| R5 | Verified | Turn found at 16.7 s on a real runway clip, matching the footage. Not yet checked against annotations |
| R6 | Built | Not cross-checked against tslearn, which is not installed |
| R7 | Built | Fired only inside the turn on real footage until a filter was added; residue after the turn remains |
| R8 | Built | Click-to-seek wired; seek accuracy not measured |
| R9 | Verified | A waist-up clip is refused at 22% visibility |
| R10 | Partial | Timing harness done; precision and recall need annotations, and there is still no human ground truth |
| Gate | Not run | The mirror spike needs a real device |
| M1 | Built | No track teardown on exit |
| M2 | Partial | Inference runs on the main thread, not in a worker |
| M3 | Built | Mesh warp verified numerically; not yet composited onto a still for seam review |
| M4 | Built | — |
| M5 | Built | Exponential smoothing only; jitter not measured, parameters not tuned |
| M6 | Built | Notice and raw-video fallback after repeated failures |
| M7 | Partial | Overlay implemented; no device measurement |
| M8 | Partial | fps and worst-frame recorded live; jitter and plausibility ratings absent |
| H1 | Written | Checklist exists; not run twice |
| H2 | Partial | Harness exists; annotation and plausibility sessions not held |
| H3 | Written | Script exists; recorded fallback not made |
| H4 | Verified | Dockerfile, compose, Caddy and the environment table are written |

The units that remain unverified need material rather than code: real garment
photographs, a full-body walk, a phone, and human annotators. They are listed
here so that the difference between "written" and "proven" stays visible.

## Research base

[The runway walk research](research/WALK-RESEARCH.md) records what a runway walk is, how
it is judged, and which criteria a camera can actually see. It is the evidence
behind the feature set, and it identifies two gaps in the current analyzer:
centre-line foot crossing, which is missing, and `shoulder_roll`, which is
formulated in a way that fires on normal gait.

## How to read the units

Each unit is sized **S**, **M** or **L** — rough effort bands, not dates. A unit is complete when its verification step passes, and several units have a verification step that produces a number for the report. Those numbers are the deliverable as much as the code.

## Baseline measurements

Taken before planning, on a 4-core container with 15 GB RAM, using a 1268×714 frame of a person wearing a t-shirt:

| Step | Time | Note |
| --- | --- | --- |
| `u2net` person cutout | 0.74 s | usable for offline preparation |
| `u2net_cloth_seg` worn-garment cutout | 4.22 s | 768×768 input, four output channels |
| Model download, first use | 176 MB each | must be cached before any demo |

The worn-garment cutout included the wearer's dark forearm, which the parser classified as clothing. This is recorded as a known defect with a planned fix in **W5**, not as a surprise later.

## Phase 1 — Wardrobe and Runway Analyzer

### Wardrobe

| Unit | Work | Size | Verified by |
| --- | --- | --- | --- |
| **W1** | FastAPI application, configuration, SQLite schema, private storage directories, error envelope, health endpoint | S | Server starts from a clean checkout and the health endpoint answers |
| **W2** | Garment contract, repository layer, and a fixture record with a fixture PNG | S | The fixture is returned by an endpoint and matches the contract |
| **W3** | Upload validation: format sniffing, decode, file-size and pixel-count limits, orientation normalisation, metadata stripping | S | A malformed, oversized, and EXIF-rotated file are each rejected or corrected correctly |
| **W4** | Flat-lay extraction: `u2net` or `isnet-general-use`, crop to alpha bounds, suspicious-mask flags for near-empty and near-full results | S | Ten flat-lay garments produce clean cutouts; the flags fire on a deliberately bad photo |
| **W5** | Worn-photo extraction: `u2net_cloth_seg` with upper, lower or full selection, then a skin-exclusion pass and a manual erase brush for the defects the parser leaves behind | M | The forearm defect from the baseline measurement is removed on the same test frame |
| **W6** | Anchor suggestion from the alpha silhouette, plus the placement UI for six draggable points with a verified flag | M | Anchors are placeable on a phone screen without zooming; correction distance is logged |
| **W7** | Category suggestion from a frozen embedding against labelled examples, with an abstain path to `uncategorized` | M | Accuracy and abstention rate recorded on held-out garments |
| **W8** | Storage CRUD: list, filter, correct category, re-place anchors, delete original and derived assets | S | Deleting a garment removes both the original and the cutout from disk |
| **W9** | Wardrobe interface: grid, category filter, detail view, correction and deletion flows | M | A garment can be uploaded, corrected and deleted without leaving the page |
| **W10** | Measurement harness: mask IoU against hand-labelled masks, acceptance rate, category accuracy, anchor correction distance, median processing time | M | A results table is produced from the harness, not by hand |

### Runway Analyzer

| Unit | Work | Size | Verified by |
| --- | --- | --- | --- |
| **R1** | Video ingest: upload, validation, duration and resolution caps, and a source time map verified against playback | M | The time map matches playback at three sampled timestamps |
| **R2** | Landmark extraction with MediaPipe in video mode, using monotonically increasing timestamps and retaining per-landmark confidence | S | Landmarks are produced for every frame of a test clip, with confidence recorded |
| **R3** | Preprocessing: smoothing, masking invalid samples, pelvis-centred coordinates, torso-length normalisation, short-gap interpolation only | M | Leading and trailing missing intervals are preserved, not interpolated away |
| **R4** | Per-dimension features: posture, stride, balance, arm movement, turns | L | Each dimension produces a feature series and declares when it is unavailable |
| **R5** | Phase segmentation into approach, turn and return, from a marked interval or verified trajectory cues | M | Phase boundaries are correct on the annotated test clips |
| **R6** | Multivariate DTW with per-feature costs, masked dimensions, a Sakoe–Chiba band and backtracking, cross-checked against tslearn on complete sequences | L | Identical alignment to tslearn on complete inputs; explicit rejection on insufficient overlap |
| **R7** | Event aggregation across consecutive samples, mapped back to original upload timestamps, with direction and confidence | M | Every reported event seeks the correct moment in the source clip |
| **R8** | Feedback interface: clip playback, a feedback list, click-to-seek | M | Clicking a feedback row seeks the clip to within the declared tolerance |
| **R9** | Abstention rules for framing, coverage and ambiguity | S | Deliberately bad clips are refused with a stated reason instead of scored |
| **R10** | Evaluation harness: annotation workflow, precision and recall against human events within a tolerance | M | A results table with agreement between two annotators |

### Phase 1 exit criteria

- Ten real garments processed end to end through both extraction paths, with the measurement table produced by **W10**.
- The worn-garment defect is fixed and demonstrated on the frame that exposed it.
- Five to eight runway clips analysed, with precision and recall reported and abstention demonstrated on degraded clips.
- Both features usable without a developer present.

### Mirror feasibility spike — gate at the end of phase 1

Before phase 2 begins, a time-boxed spike answers one question: do the two browser models run fast enough on the target device to be worth building on?

- Load the segmenter and the pose model in a worker.
- Run both per frame on a live camera feed at 256 px input.
- Record update rate and stall duration on the laptop and the phone.

If the phone cannot hold 10 fps, the phone is dropped from the claim and the feature is scoped to the laptop. The spike costs a day and prevents a month spent building on a false assumption.

## Phase 2 — Mirror

| Unit | Work | Size | Verified by |
| --- | --- | --- | --- |
| **M1** | Camera session: `getUserMedia`, permission states, track teardown, and one documented mirroring convention | S | Permission denial produces an explanation, not a dead view; tracks stop on exit |
| **M2** | Worker pipeline: both models loaded once, per-frame inference, results transferred without blocking the interface | M | The interface stays responsive while inference runs |
| **M3** | Thin-plate-spline warp rendered as a triangle mesh, composited onto a still photograph before any camera work | M | Three garments warped onto a still, side by side with the source, so the seams can be judged |
| **M4** | Erasure of the clothing class, garment composite, restoration of body-skin and hair in front of the fabric, edge feathering | L | Arms and hands read as in front of the garment rather than swallowed by it |
| **M5** | Adaptive smoothing on landmarks and on the transform, with the two parameters tuned by the documented procedure | S | Static subject jitter measured over ten seconds |
| **M6** | Landmark loss and reframing: fade the garment, prompt the user, recover | S | Walking out of frame and back does not leave a frozen garment |
| **M7** | Performance: input resolution, GPU delegate, CPU fallback, frame throttling | M | Update rate and stall duration recorded on both named devices |
| **M8** | Measurement and failure catalogue: latency, update rate, stall duration, jitter, blind plausibility ratings, and the conditions that break it | M | A results table plus a written catalogue of failures, including the ugly ones |

### Phase 2 exit criteria

- Live replacement running on the laptop and, if the spike allowed, the phone.
- Update rate, stall duration and jitter measured, not estimated.
- Plausibility rated by at least three independent reviewers on a fixed clip set.
- A failure catalogue naming the conditions that break the preview.

## Phase 3 — Review, evaluation and report

Nothing new is built here. Every feature is exercised together in one running application, the defects that only appear where features meet are found and fixed, and the report is assembled from measurements already taken.

| Unit | Work | Verified by |
| --- | --- | --- |
| **H1** | End-to-end review: wardrobe, mirror and analyzer exercised in one session, defects logged and fixed | A written checklist run twice with no new defect found |
| **H2** | Evaluation: annotation sessions, plausibility ratings, agreement between annotators, all results tables | Every number in the report traces to a harness run |
| **H3** | Report, demo script, and a recorded fallback of the demo | The demo runs twice without a live fix |
| **H4** | Deployment, written as `docs/DEPLOYMENT.md`: Dockerfile, compose file, Caddy for HTTPS, and the Oracle Always Free setup steps | The documented steps work on a machine that has never seen the repository |

## Build order and dependencies

```
W1 → W2 → W3 → W4 → W5 → W6 → W7 → W8 → W9 → W10
                                              ↓
R1 → R2 → R3 → R4 → R5 → R6 → R7 → R8 → R9 → R10
                                              ↓
                                    mirror feasibility spike
                                              ↓
M1 → M2 → M3 → M4 → M5 → M6 → M7 → M8
                                              ↓
                                    H1 → H2 → H3 → H4
```

Hard dependencies: **W2** blocks **W6** and **M3**; **W4** and **W5** block **M3**, because the mirror needs finished textures; **W2** blocks the whole of phase 2. **R6** is the only unit with an external correctness check, so it should not be rushed.

## What I need from you

1. **The phone model.** Still unknown. The mirror spike and every performance number depend on it.
2. **Five to ten real garment photos**, a mix of flat-lay and worn, including at least one patterned or light-on-light garment so the extraction failure cases are represented.
3. **A runway clip of you**, plus a decision on the reference: either a permitted professional clip, or a second consented recording made for the project and described honestly as such.
4. **Confirmation that your face can appear in the repo and the report.** The existing clip is already public.
5. **Whether MongoDB is required** by the course. Defaulting to SQLite until told otherwise.

Nothing else is blocking. The build can start on W1 without any of these.

## Provisional targets

| Measure | Target | Source |
| --- | --- | --- |
| Cutout mask IoU, contrasting background | 0.85 or better | W10 |
| Cutout accepted without retake | 80% or better | W10 |
| Category accuracy / abstention | 75% or better / 25% or lower | W10 |
| Anchor correction, median drag | 5% of garment width or less | W10 |
| Extraction time, worn photograph | 4 s or less | W10, baseline 4.22 s |
| Preview update rate | 15 fps laptop, 10 fps phone | M7 |
| Stall during continuous motion | none longer than 100 ms | M8 |
| Anchor jitter, 10 s static subject | 2 px standard deviation or less | M5 |
| Plausibility, fitted tops, three raters | median 3 of 5 or better | M8 |
| Analyzer event precision and recall | 0.7 or better within ±0.5 s | R10 |
| Abstention on degraded clips | 90% or better | R9 |

Targets are placeholders until measured. Record the measured value beside each, and report misses rather than moving the target afterwards.

The stall target is the one worth defending in a viva. A hosted generative service cannot meet it because every frame crosses the network; the reference recording shows stalls of up to roughly 0.3 s. It is the clearest honest advantage of an on-device design.

## Risks

| Risk | Likelihood | Response |
| --- | --- | --- |
| The Mirror looks wrong whenever the stored garment's silhouette differs from what is worn | high | Support fitted upper garments only; publish the failure catalogue; consider a translucent ghost render instead of an opaque paste |
| Browser inference is too slow on the phone | medium | The phase 1 spike decides this before phase 2 is built; drop the phone from the claim rather than ship a stall |
| The clothing class erases trousers as well as the shirt | medium | Restrict erasure to the torso box bounded by shoulder and hip landmarks; whole-body erasure only for dresses |
| The worn-photo extraction keeps skin or other garments | observed | Skin exclusion plus a manual erase brush in **W5**; prefer flat-lay uploads and say so in the interface |
| No permitted professional reference clip | medium | Ask early; fall back to a consented recording made for the project and describe it accurately |
| Phase 1 overruns and phase 2 never starts | medium | The phase 1 exit criteria are deliberately modest; two working features is a complete project |
| Solo build, no second reader | medium | Every unit's verification step is written down so failures are visible rather than assumed away |

## Out of scope

Generative try-on and any per-image cost. Several people in frame. Side and rear views as supported cases. Three-dimensional reconstruction, size recommendation and fit estimation. Multi-user accounts and authentication beyond owner-scoped asset access. Training any model. Native mobile applications.
