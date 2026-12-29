# Fashyy — Product Blueprint

**Status:** v1 scope updated · **Date:** 27 December 2026
**Companion documents:** [DESIGN.md](DESIGN.md) · [ARCHITECTURE.md](ARCHITECTURE.md) · [Research library](../research/README.md)

Fashyy is a private wardrobe, an approximate 3D garment viewer, a live placement preview, and a timestamped walk review for models preparing for castings. This document covers the product vision, feature specification, user journeys, roadmap, and validation plan. UI and screen behaviour live in [DESIGN.md](DESIGN.md). Platforms, models, data, and API contracts live in [ARCHITECTURE.md](ARCHITECTURE.md).

## 0. Locked product decisions

| Area | Decision |
|---|---|
| Operating modes | **Accepted:** Local and Hosted on Android and Windows. Android local is native Kotlin; Windows local reuses an app-managed bundled Python/FastAPI worker. No mandatory account, automatic cloud fallback or sync. See [operating modes decision](OPERATING-MODES.md). |
| Platform order | Android UI first; Windows desktop UI adapted from Android. Both are required release artifacts. |
| Mirror | V1 target on Android and Windows (webcam); independently capability-gated. |
| Looks | Saved looks on both; Android-only full Look Builder; missing pieces can be replaced, removed, or the whole set resolved. No planner. |
| 3D garment viewer | V1 on Android and Windows; approximate template-based GLB baseline; fallback to original photo, subject to validation. |
| Wardrobe home | Closet-first grid |
| Look building | Pin-and-tray |
| Mirror guidance | Ghost body outline |
| Runway review | Timeline + event chips |
| Runway comparison | Deferred; v1 reviews one clip with evidence and timestamps. |
| Retention | 7-day auto-delete, surfaced as a banner with **Delete now** |
| Abstention | Inline card with any valid partial observations |
| Visual direction | Existing Stitch visual identity; Android floating capsule navigation; Windows collapsible sidebar (Wardrobe, Mirror, Runway; Settings anchored at bottom). Tokens to be extracted from exports. |
| Product name | **Fashyy** |
| Distribution | Android APK and Windows download built in GitHub Actions, published to release assets |

Evidence labels follow the research library: **Measured**, **Simulated**, **Arithmetic**, **Source review**, **Decision**.

---

# 1. Product Vision

## 1.1 One sentence

Fashyy helps a model turn the clothes she already owns into a casting-ready look, preview the silhouette privately on her phone or webcam, and review the exact moments in her walk that changed.

## 1.2 Target user

**Primary persona — Aisha, 22, aspiring runway model.**

- Final-year student, preparing for agency castings and student shows.
- Android phones across supported hardware and OS tiers. The Vivo Y50 (Snapdragon 665/Adreno 610) and Vivo Y30 (Helio P35/PowerVR GE8320) are available test examples, not the primary/floor product requirements or the only test devices. Recruit additional devices as available. See [Android challenge and capability protocol](../research/shared/ANDROID-LOCAL-CHALLENGES.md).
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
| **Private by default.** | The mirror runs on the phone or Windows PC. No camera frame is uploaded. Wardrobe and runway uploads are explicit and deletable. | The backend receives garment photos and runway clips; those need consent, retention, and deletion. |
| **Evidence, not a grade.** | Runway feedback is a timestamp and an observation, with **Unseen** when the camera cannot tell. | `confidence` is not calibrated. No score is shown. |

## 1.5 v1 scope

| Area | In v1 | Out of v1 |
|---|---|---|
| Platform | Android + Windows native apps + hosted FastAPI service | Other platforms |
| Wardrobe | One garment per photo; flat-lay or worn; extraction; category suggestion with confirmation; six anchors; browse, search, filter; edit name/category, replace photo, delete; cancellation | Outfit-photo import with many candidates; colour extraction; embedding-based duplicate detection; bags and accessories taxonomy |
| Looks | Minimal Looks: name, garment IDs, pins, reopen, missing-item replacement/removal or whole-set resolution; full builder on Android only | Planner, calendar, availability, loans, wear history, cost per wear, recommendations |
| 3D | Inspect supported garments (initial shirt/trousers templates); setup, generation/cancel, orbit/zoom/pan/reset, original photo, approximate/unseen surface labels | Accurate reconstruction, fit/drape/size prediction, cloth simulation |
| Mirror | Android camera and Windows webcam; tops and fitted outerwear; verified anchors; ghost outline; live composite; switch; stop; degradation | Dresses, lower body, loose coats, side views, multiple people, depth occlusion, generative preview |
| Runway | Upload ≤120 s; standalone clip review; phases; events; timeline; **Unseen**; retention banner; cancellation/delete | Session comparison (including earlier take and professional reference), live coaching, scoring, audio analysis, 3D measurement |
| Privacy | Bearer token; 7-day clip retention; delete | Accounts, multi-user tenancy, cloud sync |
| Build | APK and Windows download via GitHub Actions release assets | Play Store, MSIX store listing |

## 1.6 Non-goals (hard)

1. Fashyy does not estimate size, fit, drape, or whether a garment suits the wearer.
2. Fashyy does not generate a photorealistic image of the wearer in v1.
3. Fashyy does not score a walk out of 100 or assign a fashion grade.
4. Fashyy does not analyse several people in one frame.
5. Fashyy does not measure three-dimensional movement from one camera.
6. Fashyy does not replace a coach, an instructor, or a casting director.
7. Fashyy does not upload camera frames from either platform's mirror.
8. Fashyy does not promise a frame rate on hardware it has not measured.
9. Fashyy does not keep runway clips indefinitely.
10. Fashyy does not merge two garments without the owner's confirmation.

## 1.7 Success metrics

| Metric | Target | How measured | Gate |
|---|---|---|---|
| Garment import success | ≥80% of 24 consented photos | Pilot, per-photo pass/fail | Step 5 |
| Category coverage / precision | ≥60% answered; ≥90% correct when answered | 35 labelled garments | Step 5 |
| Anchor acceptance | ≥70% saved without moving a handle | Pilot, edit distance | Step 5 |
| Time to a saved look | ≤3 min for 8/10 participants | Task timing | Step 11 |
| Mirror frame rate | ≥24 fps median for full mode; ≥15 fps on the degradation ladder with safe alignment/frame freshness, otherwise disable Mirror on that device | Macrobenchmark + external 240 fps | Step 7 |
| Mirror overlay age | p95 ≤100 ms; no hold >150 ms | Frame-ID trace | Step 7 |
| Mirror hand coverage | Correct layer order in 8/10 hand-over-logo trials | Blind review | Step 7 |
| Runway event timing | Within 0.5 s of a reviewer's mark | 2 reviewers, 12 walkers | Step 9 |
| Runway abstention | Refuses waist-up and feet-out clips | 6 degraded clips | Step 9 |
| Usability | 8/10 complete the casting task unaided; SEQ ≥5.5/7 | Moderated sessions | Step 11 |
| Privacy | 0 camera frames leave the device; delete verified | Network trace + API check | Step 8 |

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
- **Style this** (Android Look Builder), **Edit garment** (name/category, replace photo, anchors), **Erase**, **Create/View in 3D**, **Delete**. Replacing a photo invalidates anchors and any 3D asset; confirm and regenerate rather than displaying stale data.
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

**Edge cases.** No garments in a slot → explain what is missing and allow a partial look. Duplicate name → allow, but distinguish by date. Garment deleted/unavailable → retain the saved look, show an explicit alert and missing slot; offer replace item, remove missing item, or resolve the full set. On Windows these are scoped repairs of existing looks, not a full Look Builder. Preserve unaffected pieces; confirm changes.

**Acceptance.** A look survives app restart; pinned pieces stay fixed across swaps; deleting a garment does not silently delete the look.

### F-W6 — Standalone 3D garment inspection

**Purpose.** Inspect a shirt, trousers or another supported garment independently of the body. V1 target on both platforms; research and performance gates remain open.

- Garment Detail → 3D Setup → 3D Processing → 3D Viewer. No primary navigation tab.
- Select a compatible licensed/original UV template, align the source photo, optionally add a back photo when supported, and create a compact GLB.
- Drag/orbit, zoom, pan, preset front/back/side, reset and return to original photograph; keyboard/mouse and touch alternatives.
- Clearly label approximate geometry and unseen surfaces; never imply measured dimensions, physical fit, fabric physics or accurate unseen artwork.
- Support cancel, retry, unsupported categories, missing/stale assets and offline cached viewing; keep original image available in every failure. Replace or delete the source invalidates/removes associated generated assets.
- Use a template baseline rather than assuming GPU-heavy reconstruction; see [research](../research/wardrobe/GARMENT-3D-PLAN.md). Renderer, asset lifecycle and fidelity must pass evidence gates before enablement.

**Acceptance.** A supported garment can be prepared, rotated and inspected on each validated target without losing the original. Unknown surfaces are disclosed and deletion/cache cleanup is verified.

## 2.2 Mirror

### F-M1 — Session

**Purpose.** Show a selected supported top on the wearer using the Android front camera or Windows laptop/external webcam.

**Entry points.** Garment detail **Preview**; Mirror tab with a garment selected.

**Eligibility.** Category tops or outerwear; `anchors_verified = true`. Otherwise show **This top needs anchors first** with **Review anchors**.

**Flow.**

1. Explain the camera use and the on-device processing.
2. Request permission. Denied → return to the garment with **Open settings**.
3. Start the front camera or explicitly selected Windows webcam; show the ghost outline and calibration guidance.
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

**Mode.** Standalone self-review of the uploaded clip. Earlier-take and professional reference comparison are deferred; legacy backend comparison functionality is not a v1 UI requirement.

**Progress stages.** Uploading → reading clip → sampling frames → locating pose → analysing → done. Each stage has a plain-language label and a cancel action.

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

**Implemented and shipped in v0.1.2.** Both clients play the stored clip and seek to a flagged moment. The custom playhead, **Replay**, and **Mark unseen** are still design targets.

**Rules.**

- No score, no grade, no percentage confidence.
- The turn is labelled **Detected change of direction**, not "your turn was wrong."
- Hidden feet → **Unseen — feet out of view**; do not infer.
- Observations describe the current clip, not improvement against a previous session.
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
| Wardrobe → 3D | Garment ID, source image/revision, template and alignment | Create/View in 3D | Unsupported or stale asset → original photo / regenerate |
| Wardrobe → Mirror | `garment_id`, texture URL, anchors, `anchors_verified`, category | **Preview** | Unverified anchors → anchor editor |
| Wardrobe → Look | Garment IDs, pins | **Style this** / **New look** | Missing category → explain |
| Look → Mirror | Selected garment ID | **Preview this piece** | Unsupported category → message |
| Runway → Library | `run_id`, `video_url`, result JSON | Analysis complete | Abstained → inline card |
| Runway → Wardrobe | None in v1 | — | Garment class is declared, not inferred |

## 2.5 MoSCoW

| Priority | Features |
|---|---|
| **Must** | F-W1, F-W2, F-W3, F-W4, F-W5, F-W6, F-M1, F-M2, F-M3, F-M4, F-R1, F-R2, F-R3, F-R4 |
| **Should** | None; the must set is v1 |
| **Could** | Earlier-take/professional reference comparison (later), colour extraction, duplicate detection, export |
| **Won't (v1)** | Generative try-on, scoring, session comparison, sync, accounts, planner, availability, wear history |

## 2.6 Feature acceptance checklist

- [ ] Every feature has an empty, loading, error, and success state.
- [ ] Every destructive action has a confirmation and an undo or a clear consequence.
- [ ] Every API error code maps to a human message.
- [ ] Every screen works at 200% text size.
- [ ] Every camera exit releases the camera on both platforms.
- [ ] Cancel garment, 3D and runway jobs safely; no late result can reappear after cancellation.
- [ ] Verify missing-look repairs and photo replacement invalidate dependent assets as required.
- [ ] Inspect 3D with disclosed approximations and 2D fallback.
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

1. First launch → select **Local** or **Connect to server** → model/storage setup or connection test → empty Wardrobe with **Add your first garment**.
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
4. Tap 00:06.4 → video seeks; observation: "Lateral movement increased during this part of the clip."
5. **Replay** → loop; **Mark unseen** on a foot event.
6. **Delete now** or leave; banner says clips delete after 7 days.

**State passed.** `run_id`, `video_url`, result. **Failure.** Abstained → inline card with reason and a tip; no events invented.

## 3.6 J5 — Failure and recovery

| Failure | User sees | Recovery |
|---|---|---|
| No network, wardrobe | Local continues; Hosted cached grid and import unavailable | Install local model packs when needed or reconnect Hosted |
| No network, mirror | Mirror still works if the garment is cached | Switch only cached garments |
| No network, runway | Local validated analysis continues; Hosted shows **Needs connection** | Retry when connected or explicitly choose Local (separate data) |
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
| Wardrobe | Local continues; Hosted retry/cached grid | Camera/gallery | Extraction failed → manual | Flags | n/a |
| Mirror | Works offline if cached | Blocked → settings | Fallback CPU | Fade + cue | Degrade |
| Runway | Local continues if ready; Hosted fails → retry | n/a | Abstain | **Unseen** | n/a |

## 3.10 Offline and online

- **Mirror:** on-device after the garment texture and models are cached. No network required.
- **Local mode:** Android uses native storage and AI; Windows automatically manages a bundled loopback service. Wardrobe and Runway operate offline once required model packs are installed and capabilities validated. Manual catalogue remains usable when AI is unavailable.
- **Hosted mode:** Wardrobe import and Runway analysis use the chosen server; cached items may remain available offline. No silent fallback or automatic data transfer.
- Mode and setup details: [Operating modes](OPERATING-MODES.md).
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

Hosted and Windows local worker use the API path below. Android Local invokes equivalent native decode/pose/analysis functions through the repository contract, without HTTP. Both return compatible results.

```text
Client ──POST /runway/analyze──► API
                                  │ probe (ffprobe)
                                  │ sample 15 fps (ffmpeg)
                                  │ landmarks (MediaPipe)
                                  │ features (7 channels)
                                  │ phases (reversal)
                                  │ assess within clip
                                  ▼
Client ◄── result (ok/abstained) ──┘
   │
   └── GET /runway/{id}/video for playback
```

---

# 6. Development Plan

The step-based plan is [PLAN.md](PLAN.md). It replaces the earlier roadmap.
Progress is measured by completed steps and evidence, not by calendar time.

## 6.1 Non-negotiable release requirement

Every `v*` tag must build and publish both clients:

- `Fashyy-<version>.apk` — signed Android APK.
- `Fashyy-Windows-x64.zip` — Windows x64 app containing `Fashyy.exe` with embedded assets and a WebView2 prerequisite.
- `SHA256SUMS.txt` — checksums covering both assets.

A release with only one client is incomplete. The Windows build may not be
deferred to a later milestone; it is part of the same release plan as Android.

## 6.2 Step summary

| Step | Outcome |
| --- | --- |
| 1 | Baseline recorded; API contract drift listed |
| 2 | Historical WinUI walking skeleton builds and smoke-tests in CI. Tauri is now the official Windows client. |
| 3 | One release workflow builds Android and Windows and publishes both |
| 4 | Backend contract hardened; tests green |
| 4A | Shared mode/provider contracts and onboarding |
| 5A | Android native Local processing validated |
| 6A | Windows bundled Local service validated |
| 5 | Android production shell and wardrobe work on the tested device cohort |
| 6 | Windows wardrobe performs CRUD against the same API |
| 7 | Android mirror measured across available devices/cohorts; per-feature capability decision recorded |
| 8 | Android mirror alpha ships only where measurement passes |
| 9 | Android runway works end to end |
| 10 | Windows runway works end to end |
| 7W–8W | Windows webcam measurement and device-gated Mirror |
| 10A–10B | 3D baseline research/validation, then 3D integration on both clients |
| 11 | Android Look Builder, saved-look repairs on both, polish and accessibility |
| 12 | Release candidate passes on named hardware |
| 13 | Final release contains both clients and checksums |

The full step details, dependencies, gates, verification matrix, risks, and
Definition of Done live in [PLAN.md](PLAN.md).

## 6.3 Legacy milestone mapping

The rest of this document still uses the old milestone labels:

| Old label | Step plan |
| --- | --- |
| M0 | Step 7 — Android mirror measurement gate |
| M1 | Steps 4–5 — contract, backend, Android wardrobe |
| M2 | Step 8 — Android mirror alpha |
| M3 | Step 9 — Android runway |
| M4 | Step 11 — looks, polish, accessibility |
| M5 | Steps 2, 6, and 10 — Windows skeleton, wardrobe, runway |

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

- Test across available entry-level, mid-range, higher-capability and compatibility cohorts. Vivo Y50/Y30 are optional available samples; add more as available. Report uncovered cohorts.
- 20 hand-over-logo events, 10 slow turns, 5 exits and re-entries.
- Metrics: layer-order errors, collar drift, recovery time, frame age p50/p95, fps, thermal drift.
- Full profile: ≥24 fps median, 8/10 hand events correct, collar drift <5%, p95 age ≤100 ms, no hold >150 ms. Reduced profile: ≥15 fps with the existing degradation ladder and validated freshness/occlusion; if missed, disable Mirror on that device. Test each independently; never decide product-wide support from one phone.

### Runway

- 12 walkers × 4 briefs × 3 takes = 144 performances; 2 reviewers.
- Metrics: event precision/recall, timestamp error, agreement on "unseen", abstention on degraded clips.
- Pass: event timestamps within 0.5 s; no unsupported foot claim when feet are hidden; abstention on 6/6 degraded clips.

## 7.3 Performance

### Android

- Macrobenchmark + Perfetto FrameTimeline; frame-ID trace.
- Report cold start, first aligned garment, p50/p95 frame age, fps, dropped captures, memory, battery, thermal status over 10 minutes.
- Devices: growing test cohort across OS, SoC/GPU, RAM and ABI. Vivo Y50/Y30 are examples only. Record exact variant, actual runtime/delegate and support outcome per feature.

### Windows companion

- Measure cold start, API request latency, memory, and UI frame rate on the target laptop.
- Report the hosted API and network path; independently benchmark webcam capture, on-device inference, rendering and camera release before enabling Mirror.
- Device: i5-4310U, HD 4400, 12 GB, Windows 10. Do not claim a camera frame rate without measurement. Validate 3D rendering and preparation separately on all targets.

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
| P1 | Platform order | Android first; Windows desktop adaptation | Both are required release artifacts |
| P2 | Mirror | Android and Windows, independently gated | Unproven on the available Android cohort and target laptop |
| P3 | Looks | Minimal | Casting journey needs a saved set |
| P4 | Wardrobe home | Closet-first | User knows the piece she needs |
| P5 | Look building | Pin-and-tray | Matches the "keep trousers, change shoes" task |
| P6 | Mirror guidance | Ghost outline | Quiet, continuous, mirror-like |
| P7 | Runway review | Timeline + chips | Precise timestamped evidence |
| P8 | Runway comparison | Deferred | V1 uses timestamped evidence within a single clip |
| P9 | Retention | 7 days + banner | Privacy trust |
| P10 | Abstention | Inline card | Preserves partial value |
| P11 | Visual | Solid baseline | Platform fidelity and legibility |
| P12 | Name | Fashyy | User-selected |
| P13 | 3D | Android + Windows v1 target | Approximate inspection; research and validation required |
| P14 | Navigation | Android floating capsule; Windows Wardrobe/Mirror/Runway, Settings bottom | Approved desktop navigation change |
| P15 | Saved looks | Missing alert, replace/remove or resolve set; full builder Android only | Preserve look and avoid silently deleting pieces |
| P16 | Cancellation | Cancel garment/3D/runway processing with safe cleanup | No orphaned assets or misleading completion |

# Appendix B — Glossary

- **Anchor** — one of six control points mapping a garment texture to a body.
- **TPS** — thin-plate spline; the smooth warp between anchor sets.
- **Placement preview** — the mirror's honest label; it shows placement, not fit.
- **Unseen** — evidence the camera cannot supply; not a low score.
- **Look** — a named set of garment IDs with optional pins.
- **Run** — one uploaded runway clip and its analysis.
- **Step 7** — the Android mirror feasibility gate (legacy label M0).
