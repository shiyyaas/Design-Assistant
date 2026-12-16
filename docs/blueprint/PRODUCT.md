# Fashyy — Product Blueprint

**Status:** v1.0 for approval · **Date:** 16 December 2026
**Companion documents:** [DESIGN.md](DESIGN.md) · [ARCHITECTURE.md](ARCHITECTURE.md) · [Research library](../research/README.md)

Fashyy is a private wardrobe, a live placement preview, and a timestamped walk review for models preparing for castings. This document covers the product vision, feature specification, user journeys, roadmap, and validation plan. UI and screen behaviour live in [DESIGN.md](DESIGN.md). Platforms, models, data, and API contracts live in [ARCHITECTURE.md](ARCHITECTURE.md).

## 0. Locked product decisions

| Area | Decision |
|---|---|
| Platform order | Android v1; Windows v1.1 |
| Mirror | Included, gated by Milestone 0 |
| Looks | Minimal Looks in v1 (name, garment IDs, pins; no planner) |
| Wardrobe home | Closet-first grid |
| Look building | Pin-and-tray |
| Mirror guidance | Ghost body outline |
| Runway review | Timeline + event chips |
| Runway comparison | The user's own earlier take of the same brief |
| Retention | 7-day auto-delete, surfaced as a banner with **Delete now** |
| Abstention | Inline card with any valid partial observations |
| Visual direction | Solid native baseline; glass only on floating controls |
| Product name | **Fashyy** |
| Distribution | Android APK and Windows download built in GitHub Actions, published to release assets |

Evidence labels follow the research library: **Measured**, **Simulated**, **Arithmetic**, **Source review**, **Decision**.

---

# 1. Product Vision

## 1.1 One sentence

Fashyy helps a model turn the clothes she already owns into a casting-ready look, preview the silhouette privately on her phone, and review the exact moments in her walk that changed.

## 1.2 Target user

**Primary persona — Aisha, 22, aspiring runway model.**

- Final-year student, preparing for agency castings and student shows.
- Android phones: **Vivo Y50** (Snapdragon 665, Adreno 610, 8 GB RAM) as the primary target; **Vivo Y30** (MediaTek Helio P35, PowerVR GE8320, 4–6 GB RAM, Android 10 / API 29) as the minimum floor and stress-test device.
- Owns 40–120 garments. Most exist only as camera-roll photos or in a pile.
- Receives briefs by WhatsApp or Instagram: "black trousers, plain top, closed shoes."
- Practices her walk in a hallway or a rented studio, films on her phone, and reviews by scrubbing the video.
- Will not upload body photos to an unknown website. Privacy is a condition of use, not a feature.
- Budget: free.

**Secondary persona — a runway coach** reviewing a walker's clip. The coach needs timestamps and uncertainty, not a grade.

## 1.3 Jobs to be done

1. **Retrieve.** "When I get a casting brief, help me find the required pieces in my own wardrobe so I don't buy or borrow unnecessarily."
2. **Decide.** "When I'm choosing between tops, let me see the silhouette on my body before I change, so I can decide quickly."
3. **Rehearse.** "When I practise my walk, show me the exact moment that changed, so I can fix one thing next time."

## 1.4 Value proposition

| Claim | What it means | Evidence and limit |
|---|---|---|
| **Your clothes, not a generated picture.** | The wardrobe keeps the actual garment cutout; the mirror warps that photograph. | The mirror is a composite, not a synthesis. It conveys placement and appearance, not drape, fit, or lighting. |
| **Private by default.** | The mirror runs on the phone. No camera frame is uploaded. Wardrobe and runway uploads are explicit and deletable. | The backend receives garment photos and runway clips; those need consent, retention, and deletion. |
| **Evidence, not a grade.** | Runway feedback is a timestamp and an observation, with **Unseen** when the camera cannot tell. | `confidence` is not calibrated. No score is shown. |

## 1.5 v1 scope

| Area | In v1 | Out of v1 |
|---|---|---|
| Platform | Android app + hosted FastAPI service | Windows app (v1.1) |
| Wardrobe | One garment per photo; flat-lay or worn; extraction; category suggestion with confirmation; six anchors; browse, search, filter; delete | Outfit-photo import with many candidates; colour extraction; embedding-based duplicate detection; bags and accessories taxonomy |
| Looks | Minimal Looks: name, garment IDs, pins, reopen | Planner, calendar, availability, loans, wear history, cost per wear, recommendations |
| Mirror | Tops and fitted outerwear; verified anchors; ghost outline; live composite; switch; stop; degradation | Dresses, lower body, loose coats, side views, multiple people, depth occlusion, generative preview |
| Runway | Upload ≤120 s; self-review against an earlier take; phases; events; timeline; **Unseen**; retention banner; delete | Reference comparison, live camera coaching, scoring, audio analysis, 3D measurement |
| Privacy | Bearer token; 7-day clip retention; delete | Accounts, multi-user tenancy, cloud sync |
| Build | APK and Windows download via GitHub Actions release assets | Play Store, MSIX store listing |

## 1.6 Non-goals (hard)

1. Fashyy does not estimate size, fit, drape, or whether a garment suits the wearer.
2. Fashyy does not generate a photorealistic image of the wearer in v1.
3. Fashyy does not score a walk out of 100 or assign a fashion grade.
4. Fashyy does not analyse several people in one frame.
5. Fashyy does not measure three-dimensional movement from one camera.
6. Fashyy does not replace a coach, an instructor, or a casting director.
7. Fashyy does not upload camera frames from the mirror.
8. Fashyy does not promise a frame rate on hardware it has not measured.
9. Fashyy does not keep runway clips indefinitely.
10. Fashyy does not merge two garments without the owner's confirmation.

## 1.7 Success metrics

| Metric | Target | How measured | Gate |
|---|---|---|---|
| Garment import success | ≥80% of 24 consented photos | Pilot, per-photo pass/fail | M1 |
| Category coverage / precision | ≥60% answered; ≥90% correct when answered | 35 labelled garments | M1 |
| Anchor acceptance | ≥70% saved without moving a handle | Pilot, edit distance | M1 |
| Time to a saved look | ≤3 min for 8/10 participants | Task timing | M4 |
| Mirror frame rate | ≥24 fps median on the Vivo Y50; the Vivo Y30 must reach ≥15 fps on the degradation ladder or the mirror is disabled on that device | Macrobenchmark + external 240 fps | M0 |
| Mirror overlay age | p95 ≤100 ms; no hold >150 ms | Frame-ID trace | M0 |
| Mirror hand coverage | Correct layer order in 8/10 hand-over-logo trials | Blind review | M0 |
| Runway event timing | Within 0.5 s of a reviewer's mark | 2 reviewers, 12 walkers | M3 |
| Runway abstention | Refuses waist-up and feet-out clips | 6 degraded clips | M3 |
| Usability | 8/10 complete the casting task unaided; SEQ ≥5.5/7 | Moderated sessions | M4 |
| Privacy | 0 camera frames leave the device; delete verified | Network trace + API check | M2 |

## 1.8 Positioning

> For models who prepare alone, **Fashyy** is a private wardrobe, placement preview, and timestamped walk review. Unlike generative try-on apps, it keeps your actual clothes and never invents fit.

---

# 2. Feature Specification

## 2.0 Shared conventions

- **Garment contract.** `id`, `category`, `texture_path`, six anchors (`shoulder_left`, `shoulder_right`, `waist_left`, `waist_right`, `hem_left`, `hem_right`), `anchors_verified`. Anchor coordinates are normalised to the texture's own bounds, origin top-left.
- **IDs** are opaque hex strings. Clients must not parse them.
- **Runway times** are seconds into the clip. No wall-clock timestamps are returned.
- **Error envelope.** `{"error": {"code": "...", "message": "..."}}`. Clients show `message` verbatim.
- **Evidence vocabulary.** `clear`, `uncertain`, `unseen`. Never a percentage.
- **Status vocabulary.** `ok`, `abstained`, `failed`.
- **No numeric confidence** in the UI. The API may return it for diagnostics; the client does not render it.
- **Categories in v1.** `tops`, `bottoms`, `outerwear`, `dresses`, `shoes`, `other`, `uncategorized`. Bags and accessories are deferred. Shoes are a wardrobe category for Looks; the mirror does not preview them.
- **Mirror eligibility.** `category ∈ {tops, outerwear}` and `anchors_verified = true`.

## 2.1 Wardrobe

### F-W1 — Add a garment

**Purpose.** Turn one photo into a saved garment with a cutout, a confirmed category, and six anchors.

**Entry points.** Wardrobe **+ Add**; empty state **Add your first garment**.

**Flow.**

1. **Source.** Camera or photo library. Copy explains why a photo is needed: "A plain background and the whole garment in frame give the best cutout."
2. **Mode.** Flat-lay · Worn — upper body · Worn — lower body · Dress or jumpsuit. The choice selects the extraction model; it is not optional in practice.
3. **Upload.** Show progress and allow cancel. Validate format, size, and dimensions before sending.
4. **Review.** See F-W2.
5. **Save.** Store the original and the texture; return to the grid with the new garment highlighted.

**Inputs → outputs.** Image, `mode`, optional `category` → `UploadResult` (garment, flags, `removed_skin_fraction`, `suggested_category`).

**Edge cases.**

| Case | Behaviour |
|---|---|
| Empty file | 400 `empty_upload` |
| Over 20 MB | 413 `file_too_large` |
| Over 40 MP | 413 `image_too_large` |
| Not JPEG/PNG/WebP | 415 `unsupported_format` |
| Undecodable | 422 `unreadable_image` |
| Smaller than 64 px | 422 `image_too_small` |
| No garment found | 422 `extraction_failed` with a retry suggestion |
| Mask covers the frame | Review flag `mask_covers_frame`; ask for a plainer background |
| Subject too small | Review flag `subject_too_small`; ask for a closer photo |
| Skin removed | Review flag `skin_removed`; show removed pixels and allow restore |
| Network failure | Keep the local photo; offer retry; do not lose the draft |

**Acceptance.** 201; texture and original retrievable; anchors inside bounds; category editable; flags rendered as guidance, not errors.

### F-W2 — Import review

**Purpose.** Let the user verify the cutout, category, and anchors before saving.

**Behaviour.**

- Show the cutout on a light and a dark backdrop, with a toggle to the original photo.
- Show diagnostic flags as plain-language notes.
- Suggest a category; require one confirmation tap. Options: accept, change, **Not sure** (stores `uncategorized`).
- Show six anchor handles. Auto-suggested anchors are a starting point; the user may drag them.
- Offer **Erase** rectangles for stray background or a retained forearm. Erasing re-crops the texture and re-suggests anchors, so `anchors_verified` returns to false.
- Keep **Save** visible while the review changes.

**Edge cases.** Erase removes everything → 422 `erase_emptied_cutout`, keep the previous texture. Re-crop invalidates anchors → show a warning. Missing file → 404 `texture_missing`.

**Acceptance.** Saved garment has a confirmed category and anchors; unverified anchors are clearly marked; the user can reach the grid without a second dialog.

### F-W3 — Garment detail

**Purpose.** Inspect and manage one garment.

**Behaviour.**

- Large texture on a neutral surface; toggle to the original.
- Category, anchor status, created date.
- **Style this** (opens Look builder), **Edit category**, **Edit anchors**, **Erase**, **Delete**.
- Delete asks for confirmation, states that the original and cutout are removed, and returns to the grid.

**Edge cases.** Missing texture or original → show a broken-asset state with **Delete record**. Delete failure → keep the record visible and offer retry.

**Acceptance.** Delete removes the record and both files; a second delete returns 404; no orphan row.

### F-W4 — Browse, search, filter

**Purpose.** Find a garment quickly.

**Behaviour.**

- Three-column grid on phone; more columns on wide screens.
- Category chips: All, Tops, Bottoms, Outerwear, Dresses, Shoes, Other, Uncategorized.
- Filter: **Needs anchors**.
- Search field: item name, category, colour tag (client-side over the loaded page set).
- Sort: newest first.
- Pull to refresh; server pagination.

**States.**

| State | What the user sees |
|---|---|
| Loading | Skeleton tiles, no spinner-only screen |
| Empty | One action: **Add your first garment**; explain the photo |
| Populated | Grid, search, filters, Add |
| No results | Active filters shown; **Clear filters**; query preserved |
| Error | Error message, **Retry**, and the last cached grid if available |

**Acceptance.** Search and filters compose; clearing restores the full grid; the scroll position survives a detail visit.

### F-W5 — Minimal Look

**Purpose.** Save a named set of garments for a casting brief.

**Behaviour.**

- Start from **Style this** on a garment, or **New look** in the Looks tab.
- Board with slots: top, bottom, shoes, outerwear (optional). Slots are suggestions, not enforced.
- **Pin** a required piece; pinned pieces cannot be replaced by the tray.
- Tray shows garments in the selected slot's category; tapping replaces only that slot.
- **Save** asks for a name. **Undo** reverses the last swap.
- Reopen, rename, or delete a look. No planner, calendar, availability, or wear history.

**Edge cases.** No garments in a slot → explain what is missing and allow a partial look. Duplicate name → allow, but distinguish by date. Garment deleted → show a missing-piece placeholder and ask for a replacement.

**Acceptance.** A look survives app restart; pinned pieces stay fixed across swaps; deleting a garment does not silently delete the look.

## 2.2 Mirror

### F-M1 — Session

**Purpose.** Show a selected top on the wearer in the live front camera.

**Entry points.** Garment detail **Preview**; Mirror tab with a garment selected.

**Eligibility.** Category tops or outerwear; `anchors_verified = true`. Otherwise show **This top needs anchors first** with **Review anchors**.

**Flow.**

1. Explain the camera use and the on-device processing.
2. Request permission. Denied → return to the garment with **Open settings**.
3. Start the front camera; show the ghost outline.
4. Fade the garment in when shoulders and hips are inside the guide.
5. Garment strip below the torso: switch top, **Stop**.
6. Exit or background → release the camera; require an explicit restart.

**Outputs.** Live preview only. No recording, no upload, no saved image in v1.

**Edge cases.**

| Case | Behaviour |
|---|---|
| Permission denied | Return to garment; settings link |
| Unverified anchors | Block; open anchor editor |
| Unsupported category | Explain; offer another garment |
| Tracking lost | Fade garment; keep camera; **Step back until both shoulders are visible** |
| Multiple people | Suspend overlay; **One person in frame** |
| Low light | Keep preview; show **More light helps the cutout** |
| Rotation | Recompute guide; do not mirror twice |
| Thermal pressure | Step down quality (F-M3) |
| App background | Release camera; clear session |

### F-M2 — Composite

**Purpose.** Replace the worn top with the selected garment, with foreground skin and hair preserved.

**Pipeline.** CameraX frame → 500 px analysis input → Pose Landmarker Lite + Selfie Multiclass → six person-space anchors → temporal smoothing → TPS fitted person→texture → 20 × 28 mesh → OpenGL ES 3 draw → one blend over the opaque camera frame → display.

**Rules.**

- Draw the camera as the opaque base.
- Draw the garment only inside its alpha, the torso support, and the visible clothing label.
- Preserve skin and hair by label. Do not run a second restoration pass.
- Treat a sleeve crossing the chest as a separate, known failure; reduce the overlay locally when ordering is uncertain.
- Never interpolate class IDs; use nearest or integer texel access.
- Label the view **Placement preview**; state that size and physical fit are unknown.

**Acceptance.** Hand over a printed logo: correct layer order in 8/10 trials. Collar drift <5% of shoulder width during a slow turn. No frozen garment over a moving body.

### F-M3 — Degradation

**Purpose.** Keep the preview honest when the device cannot sustain quality.

| Level | Trigger | Behaviour |
|---|---|---|
| Full | Default | Lite pose + multiclass, 500 px analysis, 30 fps target |
| Reduced | p95 age >100 ms for 3 s | Lower analysis rate; keep display smooth |
| Low | Thermal status moderate | 400 px analysis; 24 fps target; disable shadow adjustment |
| Minimum | Thermal status severe | 320 px; 20 fps; garment fades between updates |
| Still | Cannot sustain 15 fps | Freeze the last good frame only with a visible **Paused** badge; offer **Try again** |

Never silently freeze the last pose. The camera image must keep moving.

### F-M4 — Exit and recovery

- Stop the camera, release the GL context, clear pending callbacks.
- A late callback from a previous session must never paint a garment on the next wearer.
- Reload the garment texture from the local cache after a context loss.
- Return to the previous screen with search, scroll, and selection intact.

## 2.3 Runway

### F-R1 — Upload a clip

**Purpose.** Give the analyzer a clip it can actually assess.

**Constraints.** ≤120 s, ≤200 MB, MP4/MOV, one person, full body, fixed camera, visible floor.

**Flow.**

1. Show a short guidance card with a good and a bad example: full body, feet visible, plain background, one person.
2. Pick from camera or files.
3. Upload with progress and cancel.
4. On success, go to analysis progress.

**Edge cases.** Too short → 422 `too_short` result (not an upload error). Too long → 422 `duration_out_of_range`. No video stream → 415 `no_video_stream`. Undecodable → 415 `unreadable_video`. Multiple people → analysis may abstain; explain why.

### F-R2 — Analyse

**Purpose.** Produce timestamped observations, or an honest refusal.

**Modes.** Self-review against the user's own earlier take of the same brief. Reference comparison is deferred to v1.1.

**Progress stages.** Uploading → reading clip → sampling frames → locating pose → comparing → done. Each stage has a plain-language label and a cancel action.

**Result.**

| Field | Meaning |
|---|---|
| `status` | `ok` or `abstained` |
| `mode` | `self` (v1) |
| `duration`, `frames`, `valid_fraction` | Clip facts |
| `phases` | `approach`, `turn`, `return`, or `whole` |
| `summary` | Per-feature mean and spread; `ankle_gap` includes `tightest` |
| `events` | Timestamped observations: metric, start, end, direction, magnitude; the UI derives the evidence state |

**Event labels.** `lean`, `sway`, `ankle_gap`, `ankle_lateral_gap`, `arm_swing`, `counter_rotation`, `head_roll`. No `stride`, no `crossing`, no `confidence` in the UI. The UI derives **clear / uncertain / unseen** from the valid fraction and landmark visibility; the API does not claim a calibrated probability.

**Abstention reasons.** `too_short`, `insufficient_visibility`, `reference_insufficient_visibility`, `no_alignment`, `analysis_failed`. Each has a human message and one suggested fix.

### F-R3 — Review

**Purpose.** Let the user see the moment and decide what to change.

**Layout.** Video at the top; timeline with event chips; observation panel below. Tapping a chip seeks and highlights the row. **Replay** loops the event. **Mark unseen** records that the evidence is insufficient.

**Rules.**

- No score, no grade, no percentage confidence.
- The turn is labelled **Detected change of direction**, not "your turn was wrong."
- Hidden feet → **Unseen — feet out of view**; do not infer.
- Self-comparison names the earlier take and date.
- Notes are optional and stored with the run.
- **Delete now** and the 7-day retention banner are visible.

**Edge cases.** Clip ends at the turn → show only the approach; mark the turn unseen. Multiple people → abstain with a reason. Low light → keep valid upper-body observations, mark feet unseen.

### F-R4 — Retention

- Banner: **Clips delete after 7 days · Delete now.**
- Delete confirmation: "This removes the clip and its analysis. Notes you exported are not affected."
- After deletion, the video URL returns 404; the run disappears from the library.
- A scheduled job removes expired runs and their files.
- Settings → Privacy explains retention and offers **Delete all runway clips**.

## 2.4 Cross-module contracts

| From → To | Data passed | Trigger | Failure |
|---|---|---|---|
| Wardrobe → Mirror | `garment_id`, texture URL, anchors, `anchors_verified`, category | **Preview** | Unverified anchors → anchor editor |
| Wardrobe → Look | Garment IDs, pins | **Style this** / **New look** | Missing category → explain |
| Look → Mirror | Selected garment ID | **Preview this piece** | Unsupported category → message |
| Runway → Library | `run_id`, `video_url`, result JSON | Analysis complete | Abstained → inline card |
| Runway → Wardrobe | None in v1 | — | Garment class is declared, not inferred |

## 2.5 MoSCoW

| Priority | Features |
|---|---|
| **Must** | F-W1, F-W2, F-W3, F-W4, F-W5, F-M1, F-M2, F-M3, F-M4, F-R1, F-R2, F-R3, F-R4 |
| **Should** | None; the must set is v1 |
| **Could** | Reference comparison (v1.1), colour extraction, duplicate detection, export |
| **Won't (v1)** | Generation, scoring, sync, accounts, planner, availability, wear history |

## 2.6 Feature acceptance checklist

- [ ] Every feature has an empty, loading, error, and success state.
- [ ] Every destructive action has a confirmation and an undo or a clear consequence.
- [ ] Every API error code maps to a human message.
- [ ] Every screen works at 200% text size.
- [ ] Every camera exit releases the camera.
- [ ] Every runway result either shows evidence or states why it cannot.

---

# 3. User Journeys & Module Interaction

## 3.1 Journey map

| Stage | User goal | Screen | System | Success signal |
|---|---|---|---|---|
| Discover | Understand the app | First run | Explains wardrobe, mirror, runway | Taps **Add** |
| Capture | Add a garment | Add → Review | Extract, suggest, anchor | Saves |
| Retrieve | Find a piece | Wardrobe grid | Search/filter | Opens detail |
| Assemble | Build a look | Look builder | Pin, swap, save | Saves a look |
| Preview | See the top | Mirror | Camera, pose, warp | Says "that's the one" |
| Rehearse | Review a walk | Runway review | Analyse, timeline | Replays one event |
| Return | Reuse | Wardrobe / Runway | Cached look, history | Opens saved look |

## 3.2 J1 — First run

1. Launch → empty Wardrobe with one action: **Add your first garment**.
2. Tap → choose **Photos** → pick a flat-lay.
3. Choose **Flat-lay** → upload.
4. Review cutout → accept category **Tops** → nudge the left shoulder handle → **Save**.
5. Grid shows the garment; a tip points to **Mirror** and **Runway**.

**State passed.** None. **Failure.** Extraction fails → keep the photo, offer **Try another photo** or **Enter manually**.

## 3.3 J2 — Casting look

1. Brief: black trousers, plain top, closed shoes.
2. Search "black" → open trousers → **Style this** → trousers pinned.
3. Tray shows tops → choose ivory shirt → tray shows shoes → choose loafers.
4. **Save** → name "Casting — Tuesday" → look appears in Looks.
5. Open look → **Preview this piece** on the top → mirror.

**State passed.** Garment IDs and pins → look; selected garment → mirror. **Failure.** No closed shoes → "Add closed shoes to complete this look"; allow a partial look.

## 3.4 J3 — Mirror

1. From look or garment → **Preview**.
2. Permission → camera → ghost outline.
3. Step back until **Alignment: good**; garment fades in.
4. Raise a hand over the print → hand stays in front.
5. Switch top from the strip → garment changes.
6. Walk out of frame → garment fades; **Step back** cue.
7. **Stop** → camera released → return to the look.

**State passed.** Garment texture + anchors. **Failure.** Unverified anchors → anchor editor; unsupported category → message; permission denied → settings.

## 3.5 J4 — Runway

1. Runway tab → **Upload a clip** → guidance card → pick a clip.
2. Upload → progress → analysis.
3. Result: 3 events; timeline chips.
4. Tap 00:06.4 → video seeks; observation: "More lateral movement than your take on 12 Dec."
5. **Replay** → loop; **Mark unseen** on a foot event.
6. **Delete now** or leave; banner says clips delete after 7 days.

**State passed.** `run_id`, `video_url`, result. **Failure.** Abstained → inline card with reason and a tip; no events invented.

## 3.6 J5 — Failure and recovery

| Failure | User sees | Recovery |
|---|---|---|
| No network, wardrobe | Cached grid; upload disabled; banner | Retry when online |
| No network, mirror | Mirror still works if the garment is cached | Switch only cached garments |
| No network, runway | Upload queued? No — show **Needs connection** | Retry |
| Extraction failed | Photo kept; **Try another photo** / **Enter manually** | Retry |
| Analysis abstained | Reason + tip | Re-record |
| Camera permission denied | Explanation + **Open settings** | Settings |
| App backgrounded in mirror | Camera released | Explicit restart |
| Delete failed | Record still visible; **Retry** | Retry |

## 3.7 J6 — Return visit

- Wardrobe opens on the last filter and scroll position.
- "Today's look" card appears only if a look exists; dismissible.
- Runway library shows the last run and its expiry date.
- Needs-anchors queue is one tap away.

## 3.8 State passing

| Object | Fields | Producer | Consumer | Cache |
|---|---|---|---|---|
| Garment | id, category, texture URL, anchors, verified | Wardrobe | Grid, detail, mirror, look | Texture + anchors on device |
| Look | id, name, garment IDs, pins | Look builder | Wardrobe, mirror | Local list |
| Run | id, video URL, result JSON, expires_at | Runway | Review | Last result only |
| Session | camera id, frame ids, timestamps | Mirror | Renderer | In memory only |

## 3.9 Failure matrix

| Module | Network | Permission | Model | Low evidence | Thermal |
|---|---|---|---|---|---|
| Wardrobe | Retry; cached grid | Camera/gallery | Extraction failed → manual | Flags | n/a |
| Mirror | Works offline if cached | Blocked → settings | Fallback CPU | Fade + cue | Degrade |
| Runway | Upload fails → retry | n/a | Abstain | **Unseen** | n/a |

## 3.10 Offline and online

- **Mirror:** on-device after the garment texture and models are cached. No network required.
- **Wardrobe:** online for upload, extraction, and category suggestion; the last grid is cached for browsing.
- **Runway:** online for upload and analysis; results are cached for the session.
- **No sync in v1.** A garment added on the phone is not on the desktop.

## 3.11 Sequence — mirror frame

```text
CameraX ──frame(id,t)──► Analysis(500px) ──► Pose ──┐
                                      └────► Seg ───┤
                                                     ▼
                                             Join by frame id
                                                     │
                                     anchors ◄───────┘
                                        │
                                   Smooth (1€)
                                        │
                                   TPS person→texture
                                        │
                                   Mesh 20×28
                                        │
                                   GLES draw + blend
                                        │
                                     Display
```

## 3.12 Sequence — runway analysis

```text
Client ──POST /runway/analyze──► API
                                  │ probe (ffprobe)
                                  │ sample 15 fps (ffmpeg)
                                  │ landmarks (MediaPipe)
                                  │ features (7 channels)
                                  │ phases (reversal)
                                  │ compare (self/earlier)
                                  ▼
Client ◄── result (ok/abstained) ──┘
   │
   └── GET /runway/{id}/video for playback
```

---

# 6. Development Roadmap

## 6.1 Milestone 0 — Mirror spike (2 weeks)

**Why first.** The mirror is the only feature whose feasibility is unproven, and the two Android phones span two hardware tiers. The gate is a measurement, not an opinion.

**Goal.** A throwaway Android build that measures the mirror on both phones and decides the v1 mirror policy per device.

**Devices.**

| Role | Device | Spec | Why |
|---|---|---|---|
| **Primary target** | **Vivo Y50** | Snapdragon 665, Adreno 610, 8 GB RAM | The phone the product is designed for |
| **Minimum floor** | **Vivo Y30** | Helio P35, PowerVR GE8320, 4–6 GB RAM, Android 10 | The stress-test floor; below the research's budget row |

**Scope.**

- CameraX preview + analysis, keep-only-latest.
- Pose Landmarker Lite + Selfie Multiclass at 500 px.
- Six anchors from landmarks; TPS 20 × 28; GLES 3 draw; one blend.
- One cached garment; switch between two.
- Frame-ID trace: capture, pose, mask, draw, present.
- Device banner: model, Android build, delegate actually used.

**Pass criteria.**

| Criterion | Vivo Y50 (primary) | Vivo Y30 (floor) |
|---|---|---|
| Median frame rate | ≥24 fps | ≥15 fps on the degradation ladder |
| p95 overlay age | ≤100 ms | ≤150 ms |
| Longest hold | ≤150 ms | ≤250 ms |
| Hand over logo | 8/10 correct | 6/10 correct |
| Collar drift | <5% shoulder width | <8% shoulder width |
| Thermal | No recurring stall in 10 min | No crash; degradation allowed |
| Crash-free | Rotation, background, camera switch | Rotation, background, camera switch |

**Decision logic.**

1. **Both pass** → ship the mirror on both phones, with the Y30 starting on the reduced ladder.
2. **Y50 passes, Y30 falls short** → ship the mirror **gated by device capability**. The Y50 gets full quality. The Y30 gets the degradation ladder; if it still cannot reach 15 fps, the Mirror tab shows "This phone can't run the live mirror" and the user keeps Wardrobe + Runway. Do not drop the mirror from the product.
3. **Y50 fails** → move the mirror to v1.1; v1 ships Wardrobe + Runway on both phones.
4. **Never** ship a mirror that freezes, paints the old shirt over the new one, or claims a frame rate the device cannot hold.

**Device capability gate.** On first mirror open, run a 2-second warm-up (30 pose + segmentation frames) and cache the median frame time. Start at Full below 40 ms, Reduced at 40–66 ms, Low at 66–100 ms, and disable the live mirror above 100 ms. The gate is measurement-based, not an allowlist. The result is shown once: "This phone runs the preview at reduced quality." The gate is specified in [ARCHITECTURE.md](ARCHITECTURE.md) §5.4.8.

**Fail response.** Publish the measured result as the reason. A phone that cannot hold the budget keeps the wardrobe and runway; the mirror is not pretended.

**Deliverables.** A one-page measurement report per phone, a trace CSV per phone, and a go/no-go decision for each tier.

## 6.2 M1 — Contract, backend hardening, Android wardrobe (3 weeks)

- Correct the API contract to the code; add pagination, runway status/delete, and retention.
- Fix delete atomicity (tombstone + cleanup queue).
- Add `looks` / `look_items` schema and endpoints.
- Android: project skeleton, API client, wardrobe grid, add, review, detail, anchor editor.
- GitHub Actions: backend tests on PR; signed APK on tag.

**DoD.** 24+ tests pass; a garment can be added, corrected, searched, and deleted on both the Vivo Y50 and Vivo Y30; the contract document matches the running service.

## 6.3 M2 — Mirror alpha (3 weeks)

- Integrate the M0 pipeline into the app.
- Ghost outline, alignment pill, garment strip, switch, stop.
- Degradation ladder and thermal handling.
- Offline cache for textures and models.
- Privacy trace: no camera frames leave the device.

**DoD.** M0 criteria still pass in the app; unsupported garments blocked; camera released on exit; no regression in wardrobe.

## 6.4 M3 — Runway (2 weeks)

- Upload, guidance, progress, result, timeline, chips, **Unseen**, notes.
- Self-comparison against an earlier take.
- Retention banner and delete.
- Abstention card.

**DoD.** A full-body clip produces events that seek correctly; a waist-up clip abstains; delete removes the clip and the URL 404s.

## 6.5 M4 — Looks and polish (2 weeks)

- Look builder, pins, tray, save/reopen/delete.
- Empty/error/loading states; accessibility; large text.
- Usability pilot (8–10 participants).

**DoD.** 8/10 complete the casting task; SEQ ≥5.5; no P1 usability defect.

## 6.6 M5 — Windows v1.1 (4 weeks, after submission)

- WinUI 3 + C++/WinRT + native MediaPipe, or WebView2 fallback.
- Wardrobe + Runway first; mirror only if the i5-4310U can sustain a usable preview.
- GitHub Actions `windows-latest` build; zip or MSIX to release assets.

**Hardware note.** The i5-4310U (2C/4T, HD 4400, 12 GB) is a 2014 ultrabook CPU. Native CPU inference may be too slow for a live mirror. Windows v1.1 is a companion for wardrobe and runway review; the mirror is optional and measured separately.

## 6.7 Dependencies

- Vivo Y50 (primary) and Vivo Y30 (floor) with USB debugging; record the exact Android build on each.
- Windows 10 laptop for v1.1.
- Model files: pose lite, selfie multiclass, u2net, u2net_cloth_seg, MobileNetV2.
- 24 consented garment photos; 12 consented walkers; 2 reviewers.
- GitHub repository with Actions enabled and release permissions.

## 6.8 Definition of Done

A slice is done when:

1. The behaviour matches this document.
2. Empty, loading, error, and success states exist.
3. Tests cover the new logic and pass in CI.
4. The API contract is updated.
5. It runs on the target device without a crash.
6. Accessibility checks pass at 200% text.
7. A measured result or a labelled limitation is recorded.
8. No regression in the previous slices.

## 6.9 Risk register

| Risk | Likelihood | Impact | Mitigation |
|---|---|---|---|
| Vivo Y30 cannot sustain the mirror | High | Medium | Device-gated mirror; degradation ladder; Y30 keeps Wardrobe + Runway |
| Vivo Y50 misses 24 fps | Medium | High | M0 gate; mirror moves to v1.1; v1 = Wardrobe + Runway |
| Windows runtime parity | Medium | Medium | WinUI native first; WebView2 fallback |
| Extraction quality on real photos | Medium | High | Review step; erase; manual category |
| Runway events disagree with reviewers | High | Medium | Descriptive output; **Unseen**; validation study |
| Scope creep into planner/social | High | Medium | Hard non-goals; v1.1 list |
| Privacy incident | Low | High | No frame upload; retention; delete; bearer token |
| Model licence constraints | Medium | Medium | Attribute; no commercial distribution without review |
| GitHub Actions secrets misconfigured | Medium | Medium | Documented secrets; signed APK check |

## 6.10 Timeline

| Week | Milestone |
|---|---|
| 1–2 | M0 mirror spike; go/no-go |
| 3–5 | M1 contract, backend, Android wardrobe |
| 6–8 | M2 mirror alpha |
| 9–10 | M3 runway |
| 11–12 | M4 looks, polish, usability pilot |
| 13–16 | M5 Windows v1.1 (post-submission) |

Two weeks of buffer are assumed. If the deadline is tighter, M5 is the first cut, then Looks.

## 6.11 Release pipeline

- **`backend-ci.yml`** on every PR: Python 3.13, install, `pytest`.
- **`android-release.yml`** on tag `v*`: JDK 17, Gradle, decode keystore from secrets, `assembleRelease`, upload `Fashyy-<version>.apk` and SHA-256 to the GitHub Release.
- **`windows-release.yml`** on tag `v*`: `windows-latest`, .NET 8, build unpackaged self-contained x64, zip `Fashyy-Windows-x64.zip`, upload to the release.
- **`backend-image.yml`** on tag: build and push the Docker image (optional for the demo).
- **Permissions:** `contents: write` for release uploads.
- **Secrets:** `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`.
- **Rule:** no keystore or token in the repository; no unsigned release APK.

---

# 7. Validation Plan

## 7.1 Questions

1. Does extraction preserve the actual garment well enough to reuse it in the mirror?
2. Does category suggestion save time without adding retained errors?
3. Does the mirror keep alignment and foreground hands on the target phone?
4. Do runway events agree with an independent reviewer, and does the system abstain when it cannot see?
5. Do users trust the preview enough to use it before a casting?

## 7.2 Model accuracy

### Extraction

- 24 consented photos: 6 flat-lays, 6 separates, 6 layered, 6 with arm occlusion.
- Hand-label each visible garment; mark obscured anchors unknown.
- Metrics: mask IoU, fabric lost after skin cleanup, unwanted arm pixels retained, acceptance rate, correction time.
- Pass: median IoU ≥0.80 on flat-lays; no more than 1 in 6 requiring a retake.

### Category

- 35 garments, 5 per proposed category; flat and worn views.
- Metrics: coverage (answered / total), precision (correct / answered), abstention rate, time to correct save.
- Pass: coverage ≥60%, precision ≥90% when answered.

### Anchors

- Same 24 photos.
- Metrics: percentage saved without moving a handle; median correction distance as a share of shoulder width.
- Pass: ≥70% accepted without edit; no anchor outside the texture.

### Mirror

- Vivo Y50 (primary) and Vivo Y30 (floor) are mandatory; add a third device if available.
- 20 hand-over-logo events, 10 slow turns, 5 exits and re-entries.
- Metrics: layer-order errors, collar drift, recovery time, frame age p50/p95, fps, thermal drift.
- Pass on the Y50: 8/10 hand events correct; collar drift <5%; p95 age ≤100 ms; no hold >150 ms. On the Y30: ≥15 fps with the ladder, or the mirror is disabled.

### Runway

- 12 walkers × 4 briefs × 3 takes = 144 performances; 2 reviewers.
- Metrics: event precision/recall, timestamp error, agreement on "unseen", abstention on degraded clips.
- Pass: event timestamps within 0.5 s; no unsupported foot claim when feet are hidden; abstention on 6/6 degraded clips.

## 7.3 Performance

### Android

- Macrobenchmark + Perfetto FrameTimeline; frame-ID trace.
- Report cold start, first aligned garment, p50/p95 frame age, fps, dropped captures, memory, battery, thermal status over 10 minutes.
- Devices: Vivo Y50 (primary) and Vivo Y30 (floor). Record exact variant, Android build, and delegate actually used on each.

### Windows v1.1

- PresentMon + external 240 fps camera.
- Report capture-to-display delay, dropped presents, GPU/CPU usage, thermal.
- Device: i5-4310U, 12 GB, Windows 10. Do not claim a frame rate before measuring.

### Backend

- Time extraction, category suggestion, runway analysis, and delete.
- Report per model, per input size, cold vs warm.

## 7.4 Usability

- 8–10 participants matching the persona.
- Tasks: add a garment, find black trousers, build a look, preview a top, review a walk, delete a clip.
- Metrics: task success, time, errors, SEQ, trust/privacy interview.
- Pass: 8/10 complete the casting task; SEQ ≥5.5; no participant believes the preview guarantees fit.

## 7.5 Acceptance criteria

| Area | Criterion | Pass |
|---|---|---|
| Wardrobe | Import success | ≥80% |
| Wardrobe | Category precision | ≥90% when answered |
| Wardrobe | Anchor acceptance | ≥70% |
| Looks | Time to saved look | ≤3 min for 8/10 |
| Mirror | Frame rate | ≥24 fps median |
| Mirror | Overlay age | p95 ≤100 ms |
| Mirror | Hand coverage | 8/10 |
| Runway | Event timing | ≤0.5 s |
| Runway | Abstention | 6/6 degraded clips |
| Privacy | Camera frames uploaded | 0 |
| Privacy | Delete verified | 100% |
| Usability | Task completion | 8/10 |

## 7.6 Evidence discipline

- Every number is labelled **Measured**, **Simulated**, **Arithmetic**, or **Source review**.
- A simulated result never appears as a device claim.
- A target is written as a target, not a result.
- A failure is reported with the same prominence as a success.
- `docs/RESULTS.md` remains the single place for end-to-end figures.

## 7.7 Ethics, consent, retention

- Consent for every photo and clip; separate consent for publication.
- Recordings stay local during analysis where possible; server copies delete after 7 days.
- No faces or body images in logs.
- Participants can withdraw and request deletion.
- Do not submit research footage to a third-party service without permission for that destination.

## 7.8 Reporting template

| Claim | Value | Kind | Device / input | Sample | Limitation |
|---|---|---|---|---|---|
| Example | 26 fps | Measured | Vivo Y50, 720p | 1 run, 10 min | Single device |

---

# Appendix A — Product decision log

| # | Decision | Choice | Rationale |
|---|---|---|---|
| P1 | Platform order | Android first | Camera product; target device owned |
| P2 | Mirror | Gated by M0 on both phones | Unproven on Y50 and Y30; device-gated if only Y50 passes |
| P3 | Looks | Minimal | Casting journey needs a saved set |
| P4 | Wardrobe home | Closet-first | User knows the piece she needs |
| P5 | Look building | Pin-and-tray | Matches the "keep trousers, change shoes" task |
| P6 | Mirror guidance | Ghost outline | Quiet, continuous, mirror-like |
| P7 | Runway review | Timeline + chips | Precise timestamped evidence |
| P8 | Runway comparison | Earlier take | Answers "did I improve?" |
| P9 | Retention | 7 days + banner | Privacy trust |
| P10 | Abstention | Inline card | Preserves partial value |
| P11 | Visual | Solid baseline | Platform fidelity and legibility |
| P12 | Name | Fashyy | User-selected |

# Appendix B — Glossary

- **Anchor** — one of six control points mapping a garment texture to a body.
- **TPS** — thin-plate spline; the smooth warp between anchor sets.
- **Placement preview** — the mirror's honest label; it shows placement, not fit.
- **Unseen** — evidence the camera cannot supply; not a low score.
- **Look** — a named set of garment IDs with optional pins.
- **Run** — one uploaded runway clip and its analysis.
- **M0** — the mirror feasibility gate.
