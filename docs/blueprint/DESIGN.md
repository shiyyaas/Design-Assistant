# Fashyy — Design Blueprint

**Status:** v1 scope updated · **Date:** 27 December 2026
**Companion documents:** [PRODUCT.md](PRODUCT.md) · [ARCHITECTURE.md](ARCHITECTURE.md) · [Design system](../../Design.md)

This document covers Android and Windows. The [Stitch inventory](UI-INVENTORY.md) records the supplied 25 mobile and 26 desktop frames. The scope is approved; detailed visual QA and export/token extraction remain pending. The existing wireframes below are behavioral references, not exact replicas of the Stitch screens.

The visual direction is a **solid native baseline**: a quiet neutral canvas, opaque sheets, and platform controls. Glass is optional and only on floating control groups where the OS supports it. The garment photography carries the colour.

---

# 4. UI/UX Planning

## 4.1 Principles

1. **Give the clothes the clearest part of the screen.** Chrome recedes; the garment or the walk is the content.
2. **One decision per screen.** Add, review, preview, or review a walk — not several at once.
3. **Show evidence, not judgement.** A timestamp, a visible body part, and **Unseen** beat a score.
4. **Never imply fit.** The mirror is a **Placement preview**; size, drape, and physical fit are unknown.
5. **Privacy is visible.** The mirror says **Processed on this device**; runway says when a clip will be deleted.
6. **A labelled control for every gesture.** Swipe and drag are shortcuts, not the only path.
7. **Fail honestly.** An abstention, a missing file, or a bad cutout is a designed state, not an error dialog.

## 4.2 Information architecture

```text
Fashyy
├── Wardrobe
│   ├── Clothes (grid)
│   ├── Looks (saved sets)
│   └── Needs anchors (filter)
├── Mirror
│   ├── Garment picker
│   └── Live preview
└── Runway
    ├── Library
    ├── Upload
    ├── Progress
    └── Review

Modal flows
├── Add garment
│   ├── Source
│   ├── Mode
│   └── Review (cutout, category, anchors)
├── Garment detail
├── Anchor editor
├── Look builder
└── Settings
    ├── Privacy
    ├── Retention
    └── Licences
```

**Rules.**

- Three persistent destinations: **Wardrobe**, **Mirror**, **Runway**.
- Wardrobe contains Clothes, Looks, and the Needs-anchors filter.
- Add is a modal flow, not a fourth tab.
- Android uses a floating rounded capsule; hide it during focused editing, processing and live/fullscreen viewing.
- Windows uses a collapsible sidebar: Wardrobe, Mirror, Runway, with Settings anchored separately at the far bottom. On focused tasks provide a clear return/stop action.
- 3D is reached from Garment Detail; no extra primary tab.
- Back restores the previous search, scroll position, and selection.

## 4.3 Navigation map

```text
[Wardrobe] ──► [Garment detail] ──► [Style this] ──► [Look builder]
     │                │
     │                └──► [Anchor editor]
     │
     ├──► [Add garment] ──► [Review] ──► [Wardrobe]
     │
     └──► [Looks] ──► [Look builder]

[Mirror] ──► [Garment picker] ──► [Live preview] ──► [Stop] ──► [Previous]

[Runway] ──► [Upload] ──► [Progress] ──► [Review] ──► [Library]
```

**Phone.** Floating labelled navigation above the safe area. **Wide screen.** Collapsible leading sidebar (Wardrobe, Mirror, Runway; Settings far bottom); selected item in a neighbouring pane. **Focused task** (import review, anchor editor, live mirror, runway review): replace navigation with task controls and a clear return action.

## 4.4 Screen inventory

The earlier logical flow table below is supplemented by the authoritative [51-frame Stitch inventory](UI-INVENTORY.md), including separate permission, processing, editing, 3D, saved-look repair and system state boards.

| # | Screen | Purpose | States | Primary actions |
|---|---|---|---|---|
| 1 | Wardrobe grid | Browse and find garments | loading, empty, populated, no results, error | Add, search, filter, open |
| 2 | Add garment — source | Choose camera or photos | idle, permission denied | Camera, Photos, Cancel |
| 3 | Add garment — mode | Choose flat/worn | idle | Flat-lay, Worn upper, Worn lower, Dress, Back |
| 4 | Import review | Verify cutout, category, anchors | processing, ready, flagged, failed | Save, Retake, Erase, Edit anchors |
| 5 | Garment detail | Inspect and manage | ready, missing file, deleting | Style this, Edit, Delete |
| 6 | Anchor editor | Correct six points | ready, invalid, saving | Save, Reset, Cancel |
| 7 | Look builder | Assemble and pin | empty, partial, complete, conflict | Add piece, Replace, Pin, Save |
| 8 | Mirror — picker | Choose a previewable garment | empty, eligible, ineligible | Preview, Review anchors |
| 9 | Mirror — live | Live placement preview | permission, aligning, live, tracking lost, unsupported, stopped | Switch, Stop, Review anchors |
| 10 | Runway library | Choose or upload a clip | empty, uploading, error, populated | Upload, Open, Delete |
| 11 | Runway progress | Show analysis stages | queued, running, failed, cancelled | Cancel, Back |
| 12 | Runway review | Timestamped review | ok, abstained, error | Play, Seek, Replay, Mark unseen, Delete now |
| 13 | Settings | Privacy and licences | — | Retention, Delete all clips, Licences, About |

## 4.5 Screen specifications

### 4.5.1 Wardrobe grid (closet-first)

```text
┌─────────────────────────────────────┐
│ Wardrobe                      + Add │
│ ┌─────────────────────────────────┐ │
│ │ Search by item, colour or tag   │ │
│ └─────────────────────────────────┘ │
│ All  Tops  Bottoms  Outerwear  Shoes …│
│                                     │
│ ┌───────┐  ┌───────┐  ┌───────┐     │
│ │       │  │       │  │       │     │
│ │Blazer │  │Trousers│ │Loafers│     │
│ └───────┘  └───────┘  └───────┘     │
│ ┌───────┐  ┌───────┐  ┌───────┐     │
│ │ Knit  │  │ Shirt │  │ Boots │     │
│ └───────┘  └───────┘  └───────┘     │
│                                     │
│   ( Wardrobe   Mirror   Runway )    │
└─────────────────────────────────────┘
```

- **Layout.** Three equal columns on phone. Two when text grows or names are long. More columns on wide screens, with a detail pane once three comfortable columns remain.
- **Today's look.** A dismissible card above the grid, only when a look exists. It never pushes the grid off-screen on first run.
- **Search.** Client-side over the loaded page set; a server query follows the same field names. Keep the query visible when filters change.
- **Filters.** Category chips and **Needs anchors**. Show the active filter count.
- **Tile.** 4:5 frame, 8% breathing room, name below, a small badge for unverified anchors.
- **Tap.** Open detail. Long-press is not required for any action.

**States.**

| State | Content |
|---|---|
| Loading | Six skeleton tiles; no full-screen spinner |
| Empty | Illustration of a garment on a hanger; **Add your first garment**; one sentence on why a photo is needed |
| Populated | Grid; Add; search; filters |
| No results | "No garments match ‘black’." Active filters; **Clear filters**; query preserved |
| Error | "Couldn't load your wardrobe." **Retry**; cached grid if available |

### 4.5.2 Add garment — source and mode

```text
┌─────────────────────────────────────┐
│ Cancel          Add garment         │
│                                     │
│  ┌─────────────┐  ┌─────────────┐   │
│  │   Camera    │  │   Photos    │   │
│  └─────────────┘  └─────────────┘   │
│                                     │
│  A plain background and the whole   │
│  garment in frame give the best     │
│  cutout.                            │
└─────────────────────────────────────┘
```

- **Camera** opens the in-app camera with a garment frame guide.
- **Photos** opens the system picker.
- After the image is chosen, a bottom sheet asks **How was this photographed?** with four options:
  - **Flat-lay** — the garment alone on a surface.
  - **Worn — upper body** — a top on a person.
  - **Worn — lower body** — trousers or a skirt on a person.
  - **Dress or jumpsuit** — a one-piece garment.
- The choice is explained in one line each. Default: **Flat-lay**.
- **Permission denied** on camera → an inline explanation and **Open settings**; Photos remains available.

### 4.5.3 Import review

```text
┌─────────────────────────────────────┐
│ Back            Review         Save │
│                                     │
│        ┌───────────────────┐        │
│        │                   │        │
│        │     cutout        │        │
│        │                   │        │
│        └───────────────────┘        │
│  [ Light ] [ Dark ]   [ Original ]  │
│                                     │
│  ⚠ Background may still be visible  │
│                                     │
│  Category                           │
│  [ Tops ▾ ]   Not sure              │
│                                     │
│  Anchors                            │
│  [ Edit anchors ]   Not verified    │
│                                     │
│  [ Erase ]  [ Retake ]              │
└─────────────────────────────────────┘
```

- **Cutout.** Centred, 4:5, on a light or dark backdrop. The toggle does not recolour the garment.
- **Flags.** Plain language, not codes:
  - "The cutout may include the background." → **Retake** or **Erase**.
  - "The garment is small in the frame." → **Retake closer**.
  - "Some skin-toned pixels were removed." → **Show removed** / **Restore**.
- **Category.** Suggested value preselected; one tap to change. **Not sure** stores `uncategorized`. No confidence number.
- **Anchors.** A six-handle summary with **Edit anchors**. **Not verified** is a visible chip. The mirror will block until verified.
- **Erase.** Draw rectangles; the cutout re-crops and anchors reset to unverified. Show a confirmation before applying.
- **Save.** Always visible. If the cutout is flagged, allow save but keep the flag in the detail view.
- **Retake.** Returns to the source step, preserving the chosen mode.

**States.** Processing (skeleton over the image, "Finding the garment…"), ready, flagged, failed ("We couldn't find a garment. Try a plainer background."), network error (draft kept).

### 4.5.4 Garment detail

```text
┌─────────────────────────────────────┐
│ Back                              ⋯ │
│        ┌───────────────────┐        │
│        │                   │        │
│        │     texture       │        │
│        │                   │        │
│        └───────────────────┘        │
│  Black wool blazer                  │
│  Outerwear · Added 12 Dec           │
│  Anchors: Verified ✓                │
│                                     │
│  [ Style this ]                     │
│  [ Preview ]   [ Edit category ]    │
│  [ Edit anchors ]  [ Erase ]        │
│  [ Delete ]                         │
└─────────────────────────────────────┘
```

- **Texture** is primary; **Original** is a toggle in the overflow or a segmented control.
- **Edit garment** includes name/category, replace photo, anchors and delete; replacement invalidates anchors and 3D. Warn before discarding unsaved changes.
- **Create/View in 3D** opens setup or a valid cached viewer.
- **Preview** is disabled with an explanation when the category is unsupported or anchors are unverified.
- **Delete** opens a confirmation sheet: "This removes the original photo and the cutout. It cannot be undone." Primary action is destructive.
- **Missing file** state: a neutral placeholder, "The cutout is missing," **Delete record**.

### 4.5.5 Anchor editor

```text
┌─────────────────────────────────────┐
│ Cancel        Anchors         Save  │
│                                     │
│        ┌───────────────────┐        │
│        │  ●─────────────●  │        │
│        │  │   shoulder  │  │        │
│        │  ●─────────────●  │        │
│        │  │    waist    │  │        │
│        │  ●─────────────●  │        │
│        │  │     hem     │  │        │
│        └───────────────────┘        │
│                                     │
│  Drag each point to the seam.       │
│  Shoulders often sit at the sleeve  │
│  tip on a sleeved garment.          │
│                                     │
│  [ Reset to suggested ]             │
└─────────────────────────────────────┘
```

- Six handles, labelled; left/right are anatomical, not screen order.
- A zoomed loupe appears above the finger while dragging.
- **Reset to suggested** restores the automatic positions.
- **Save** sets `anchors_verified = true`.
- Invalid layout (crossed points, out of bounds) → inline warning and disabled Save.

### 4.5.6 Look builder (pin-and-tray)

```text
┌─────────────────────────────────────┐
│ Back         Casting look     Save  │
│ Black trousers · Closed shoes       │
│                                     │
│  ┌───────────────────────────────┐  │
│  │          [ivory shirt]        │  │
│  │                  [jacket]     │  │
│  │       [trousers 🔒]           │  │
│  │                     [loafers] │  │
│  └───────────────────────────────┘  │
│                                     │
│ Shoes                  Replace  Undo│
│ [loafers]  [boots]  [lace-ups]      │
│                                     │
│ [ Pin trousers ]  [ Save look ]     │
└─────────────────────────────────────┘
```

- **Board.** Free placement within a fixed frame. Pieces can overlap; the selected piece has a two-tone outline.
- **Pins.** A pin icon on the piece and a labelled **Pinned** chip. A pinned piece is excluded from replacement.
- **Tray.** Horizontal, category-filtered, searchable. Tapping replaces only the selected slot.
- **Undo.** Reverses the last swap, pin, or move.
- **Save.** Asks for a name; suggests the brief if one was entered.
- **Missing slot.** "No closed shoes in your wardrobe. Add a pair or save a partial look."
- **Conflict.** "The pinned trousers conflict with the brief's ‘black’ requirement." Offer **Change pin** or **Change brief**.

### 4.5.7 Mirror — picker

```text
┌─────────────────────────────────────┐
│ Back            Mirror              │
│                                     │
│  Ready to preview                   │
│  [ Blazer ]  [ Shirt ]  [ Knit ]    │
│                                     │
│  Needs anchors                      │
│  [ Jacket ]  → Review anchors       │
│                                     │
│  Not supported yet                  │
│  [ Dress ]   → Choose another       │
└─────────────────────────────────────┘
```

- Group garments by eligibility: **Ready**, **Needs anchors**, **Not supported yet**.
- Tapping a ready garment opens the live view.
- Tapping an ineligible one explains why and offers the next action.

### 4.5.8 Mirror — live

```text
┌─────────────────────────────────────┐
│ ‹ Back                 Processed on │
│                        this device  │
│                                     │
│          ╭─────────────╮            │
│          │   ghost     │  Alignment │
│          │   body      │  good      │
│          ╰─────────────╯            │
│                                     │
│   [top]   [top]   [top]             │
│                                     │
│   [ Switch ]              [ Stop ]  │
└─────────────────────────────────────┘
```

- **Ghost outline.** A faint body guide; the garment fades in when shoulders and hips are inside.
- **Alignment pill.** **Alignment: good** / **Step back** / **Move into frame**. One message at a time.
- **Garment strip.** Horizontal thumbnails; the selected one has a check. Switch is instant if the texture is cached.
- **Stop** is always visible. **Back** also stops.
- **Placement preview** label appears on first use and in the overflow.
- **Tracking lost.** Garment fades to 0; camera stays live; cue **Step back until both shoulders are visible**; **Review anchors** if it persists.
- **Multiple people.** Overlay suspends; **One person in frame**.
- **Unsupported.** "This garment isn't supported yet. Try a fitted top." **Choose another**.
- **Permission denied.** Leave the camera; return to the picker with **Open settings**.
- **Thermal.** A small **Reduced quality** chip; no modal.
- **Device gate.** If the 2-second warm-up cannot hold 15 fps, show **This phone can't run the live mirror** with **Wardrobe** and **Runway** actions. If it can run only at reduced quality, show the **Reduced quality** chip and keep the camera live. Never leave a frozen preview on screen.

### 4.5.9 Runway library

```text
┌─────────────────────────────────────┐
│ Runway                      Upload  │
│                                     │
│  Last review                        │
│  ┌───────────────────────────────┐  │
│  │ 12 Dec · 18.4 s · 3 moments   │  │
│  │ Deletes in 6 days             │  │
│  └───────────────────────────────┘  │
│                                     │
│  Earlier takes                      │
│  [ 10 Dec ]  [ 8 Dec ]              │
│                                     │
│  ( Wardrobe   Mirror   Runway )     │
└─────────────────────────────────────┘
```

- **Upload** opens the guidance card first, then the picker.
- Each run shows date, duration, event count, and expiry.
- Swipe or menu **Delete**; confirmation states what is removed.
- Empty: "No runway clips yet. Record a full-body walk and upload it here."

### 4.5.10 Runway progress

```text
┌─────────────────────────────────────┐
│ Back            Analysing           │
│                                     │
│  ✓ Uploaded                         │
│  ✓ Read the clip                    │
│  ● Locating the body                │
│  ○ Analysing movement            │
│                                     │
│  This usually takes 10–30 seconds.  │
│                                     │
│  [ Cancel ]                         │
└─────────────────────────────────────┘
```

- Stages are plain language, not percentages.
- Cancel returns to the library and cleans up partial work; if backend cancellation is not yet supported, implement and verify the contract before enabling the control.
- Failure: "We couldn't read that clip." **Try another**; keep the file.

### 4.5.11 Runway review (timeline + chips)

```text
┌─────────────────────────────────────┐
│ Back            Runway         ⋯    │
│                                     │
│  ┌───────────────────────────────┐  │
│  │            video              │  │
│  └───────────────────────────────┘  │
│  00:00 ──●──────●────────●── 00:18  │
│          arm    lean     turn       │
│                                     │
│  00:06.4–00:07.1                    │
│  Lateral movement increased in      │
│  this part of the clip.                    │
│                                     │
│  [ Replay ]   [ Mark unseen ]       │
│                                     │
│  Clips delete after 7 days · Delete │
└─────────────────────────────────────┘
```

- **Video** gets the largest uninterrupted area.
- **Timeline** shows event chips and a playhead. Tapping a chip seeks and highlights.
- **Observation panel** shows the selected event, its time range, and one sentence.
- **Replay** loops the event three times at normal speed.
- **Mark unseen** records that the evidence is insufficient; the chip turns neutral.
- **Turn** is labelled **Detected change of direction**, not a fault.
- **No score, no confidence, no grade.**
- **Retention banner** at the bottom, with **Delete now**.
- **Abstained** replaces the timeline with an inline card: reason, what was visible, and a tip. Valid upper-body observations remain below.
- **Empty/error** states are explicit; no blank player.

**Implementation note.** Android uses Media3 ExoPlayer and Windows uses
`MediaPlayerElement` to play the stored clip. Event chips or buttons seek to the
event start. A custom-drawn playhead, **Replay**, and **Mark unseen** remain
design targets.

### 4.5.12 Settings

- **Privacy.** "Camera frames stay on this device." "Wardrobe photos and runway clips are uploaded to your Fashyy service."
- **Retention.** "Runway clips delete after 7 days." **Delete all runway clips**.
- **Data.** **Delete all garments** (typed confirmation).
- **Licences.** Model and library attributions.
- **About.** Version, build, support link.

### 4.5.13 3D garment setup, processing and viewer

From detail, select a supported template, align the source photo and optionally add a back photo when supported. Allow cancellation/retry. The viewer supports orbit/zoom/pan, front/back/side presets, reset, fullscreen and original photo. Label approximate geometry and unseen surfaces; no physical fit claims. If generation fails or the device is unsupported, retain access to the original photo. Validate asset cleanup.

### 4.5.14 Saved look repair

Both clients show a missing-item alert with affected slots and options to replace, remove or resolve the whole set. Confirm before persisting; keep unaffected items and pins unless the user explicitly changes them. Windows supports repair, not a full Look Builder.

## 4.6 Component states

| Component | Loading | Empty | Error | Success | Partial |
|---|---|---|---|---|---|
| Grid | Skeleton tiles | One action + explanation | Message + Retry | Grid | Cached grid + banner |
| Cutout | Blurred placeholder | "No garment found" | "Couldn't process" + Retry | Image | Flagged image + notes |
| Category | "Checking…" | "Not sure" | Manual picker | Selected chip | Suggested but unconfirmed |
| Anchors | Skeleton handles | "Add a clearer photo" | "Couldn't suggest" + manual | Six handles | Suggested, not verified |
| Look | Skeleton board | "Add a top to start" | "Couldn't save" + Retry | Board + Save | Missing slot + explanation |
| Mirror | "Starting camera…" | "Choose a garment" | Permission/unsupported | Live preview | Reduced quality chip |
| Runway | Stage list | "No clips yet" | "Couldn't read" + Retry | Timeline + chips | Abstained card + partial observations |

**Rules.**

- A loading state never shows a blank white screen.
- An empty state always has one action.
- An error always says what happened, what to do, and keeps the user's work.
- A success state confirms the outcome in one line; no confetti.
- A partial state names what is missing.

## 4.7 Interaction rules

- **Touch targets** ≥48 × 48 dp; 8 dp minimum gap.
- **One glass group per control cluster.** Do not stack blur.
- **Selected state** uses icon + label + filled indicator, not colour alone.
- **Destructive actions** use danger colour and explicit wording; confirmation for delete.
- **Motion.** 150 ms for selection, 250 ms for sheets. Respect reduced motion with a fade.
- **Camera.** Stop on back, background, or navigation away. Never keep the camera warm in the background.
- **Keyboard.** Every action reachable; focus order follows visual order; Escape closes sheets.
- **Text.** Dynamic type to 200%; labels wrap; no truncated critical text.
- **Numbers.** Tabular digits for timestamps. No percentages for confidence.
- **Copy.** "Placement preview", "Unseen", "Detected change of direction", "Clips delete after 7 days".

## 4.8 Visual system

### Colour

Use the palette extracted from the final Stitch exports when available. The existing palette in [Design.md](../../Design.md) is a provisional fallback; do not assume it matches the new designs. Light is the default; dark follows the system setting. Never recolour a garment for dark mode.

| Role | Light | Dark |
|---|---|---|
| Canvas / surface | `#F7F7F5` / `#FFFFFF` | `#101211` / `#1E2220` |
| Ink / secondary | `#191B1A` / `#555C58` | `#F6F8F7` / `#B5BEB9` |
| Accent / on-accent | `#145C46` / `#FFFFFF` | `#91E4C0` / `#10271E` |
| Danger | `#A12630` | `#FFAAA9` |

### Type

| Role | Size / line height | Weight |
|---|---|---|
| Large title | 32 / 38 | Bold |
| Section | 22 / 28 | Semibold |
| Body | 17 / 24 | Regular |
| Control | 15 / 20 | Semibold |
| Supporting | 13 / 18 | Regular |

Extract approved typography from the final exports; use platform system fonts as fallback. Android: `sp` for type, `dp` for layout. Desktop: logical pixels and display scaling.

### Spacing and shape

- Steps: 4, 8, 12, 16, 24, 32.
- Outer padding: 16 on phone, 24 on wide screens.
- Corner radius: 12 for images, 20 for sheets, capsule for compact controls.
- Grid: 3 columns on phone; 2 when text grows; more on desktop.

### Glass

- Baseline: opaque surface with a contrasting outline.
- Optional: regular glass on floating navigation, compact toolbars, and playback controls.
- Never sample or blur the full camera frame to decorate a control.
- Reduced transparency or increased contrast → opaque surfaces with identical geometry.

## 4.9 Accessibility

- **Contrast.** 4.5:1 for normal text; 3:1 for large text and essential boundaries.
- **Screen reader.** Every image has a name; anchors have "left shoulder, 31 percent from left"; timeline chips announce time and metric.
- **Motor.** All gestures have a labelled alternative; drag handles have nudge buttons.
- **Cognitive.** One primary action per screen; no timed dialogs.
- **Motion.** Reduce motion respected; no autoplay of the runway clip.
- **Colour.** Never the only signal; pair with text or icon.
- **Camera.** A text cue accompanies every alignment state.

## 4.10 Desktop adaptation (Windows companion)

- **Sidebar** with Wardrobe, Mirror, Runway in that order; Settings anchored far bottom. Collapsible with labels/tooltips and accessible focus. Selected item in a neighbouring pane.
- **Desktop reference** 1440 px wide (provided frames mostly 1024 px high); adapt to resizable windows, scaling and smaller widths.
- **Mirror** webcam selection/permissions, body calibration, live camera workspace with contextual garment picker, stop and reduced-quality/unsupported states. Never start camera until explicit entry/permission; release on exit.
- **3D** large inspection viewport with mouse and keyboard controls, collapsible details, original-photo fallback.
- **Wardrobe** grid expands; detail pane opens beside it.
- **Look builder** remains Android-only; Windows has saved looks and scoped missing-item repair.
- **Runway review** places the event list beside the player.
- **Keyboard.** Arrow keys switch garments; Space plays/pauses; `[` and `]` step frames; `Esc` closes the active dialog.
- **Window resize** must preserve text wrapping and image aspect ratio.
- **No hover-only actions.**

## 4.11 Content and tone

- Plain, specific, calm. No exclamation marks in errors.
- Say what is visible: "Your right hand stopped moving on the last two steps."
- Say what is unknown: "The exit is outside the frame."
- Never say "perfect", "flattering", "your best look", or "7/10".
- Never imply fit: "Placement preview — size and physical fit are unknown."
- Privacy: "Processed on this device" for the mirror; "Deletes after 7 days" for runway.

## 4.12 Prototype review checklist

- [ ] Import one garment, resolve a flagged cutout, and save.
- [ ] Pin trousers, replace shoes, undo, and confirm the other pieces keep their positions.
- [ ] Preview a verified top; raise a hand over the print; step out of frame; stop.
- [ ] Open an ineligible garment and confirm the explanation and next action.
- [ ] Analyse a full-body clip; tap an event; replay; mark unseen.
- [ ] Analyse a waist-up clip; confirm the abstention card and partial observations.
- [ ] Delete a clip; confirm the video URL is gone and the banner updates.
- [ ] Complete every task with a keyboard and a screen reader.
- [ ] Check both themes and 200% text.
- [ ] Confirm the camera is released on back, background, and navigation.

## 4.13 Handoff notes

- The Stitch export is the target visual source. [Design.md](../../Design.md) contains provisional tokens; update after export and accessibility review.
- The API contract is in [ARCHITECTURE.md](ARCHITECTURE.md) §5.8. Any UI state that depends on an error code must use the code, not the message.
- The mirror's ghost outline and alignment pill are driven by pose confidence and framing; the thresholds are in ARCHITECTURE §5.4.
- The runway timeline uses event `start`/`end` seconds directly; no client-side re-timing.
- No screen may introduce a score, a percentage confidence, or a fit claim.
